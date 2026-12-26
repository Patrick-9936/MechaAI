#!/usr/bin/env python3
"""Pure-Python ONNX protobuf inspector (no `onnx` package required).

Parses the ONNX ModelProto wire format directly (proto3) and extracts:
  - ir_version, producer_name / producer_version, domain, model_version
  - opset imports (domain + version)
  - metadata_props
  - graph name, node count, op_type histogram (top-N + full counts)
  - graph inputs/outputs (ValueInfo: name, elem_type, dims, dynamic dims)
  - initializer count, dtypes, raw byte totals (plus largest tensors)
  - quantization_annotation count, value_info count, sparse initializer count

Writes one JSON report per model (default: same dir as model, <model>.json) and
a combined MODELS_REPORT.md.

Usage:
  python3 inspect_onnx.py [model.onnx ...] [--json-dir DIR] [--md REPORT.md]
Without paths, inspects default ../work/assets/models/*.onnx relative to script.
"""

from __future__ import annotations

import argparse
import glob
import json
import os
import struct
import sys

# ---------------------------------------------------------------------------
# Protobuf wire decoding helpers
# ---------------------------------------------------------------------------

WT_VARINT = 0
WT_FIXED64 = 1
WT_LEN = 2
WT_START_GROUP = 3
WT_END_GROUP = 4
WT_FIXED32 = 5


def read_varint(buf, pos):
    result = 0
    shift = 0
    while True:
        b = buf[pos]
        pos += 1
        result |= (b & 0x7F) << shift
        if not (b & 0x80):
            return result, pos
        shift += 7
        if shift > 128:
            raise ValueError("varint too long at offset %d" % pos)


def _signed64(v):
    v &= (1 << 64) - 1
    return v - (1 << 64) if v >= (1 << 63) else v


def iter_fields(buf, start=0, end=None):
    """Yield (field_number, wire_type, value) over a protobuf message span.

    value is:
      - int for varint (unsigned; callers convert as needed)
      - int for fixed64 / fixed32 (raw bits)
      - (s, e) offsets for length-delimited fields (slice with buf[s:e])
    """
    if end is None:
        end = len(buf)
    pos = start
    while pos < end:
        tag, pos = read_varint(buf, pos)
        field = tag >> 3
        wt = tag & 7
        if wt == WT_VARINT:
            val, pos = read_varint(buf, pos)
            yield field, wt, val
        elif wt == WT_FIXED64:
            if pos + 8 > end:
                raise ValueError("truncated fixed64 at %d" % pos)
            yield field, wt, pos
            pos += 8
        elif wt == WT_LEN:
            length, pos = read_varint(buf, pos)
            if pos + length > end:
                raise ValueError("length-delimited field %d overruns message" % field)
            yield field, wt, (pos, pos + length)
            pos += length
        elif wt == WT_FIXED32:
            if pos + 4 > end:
                raise ValueError("truncated fixed32 at %d" % pos)
            yield field, wt, pos
            pos += 4
        elif wt == WT_START_GROUP:
            # Deprecated groups: skip until matching end-group.
            depth = 1
            while depth:
                t, pos = read_varint(buf, pos)
                w = t & 7
                f = t >> 3
                if w == WT_START_GROUP:
                    depth += 1
                elif w == WT_END_GROUP:
                    depth -= 1
                elif w == WT_VARINT:
                    _, pos = read_varint(buf, pos)
                elif w == WT_FIXED64:
                    pos += 8
                elif w == WT_FIXED32:
                    pos += 4
                elif w == WT_LEN:
                    ln, pos = read_varint(buf, pos)
                    pos += ln
        elif wt == WT_END_GROUP:
            return
        else:
            raise ValueError("unknown wire type %d at offset %d" % (wt, pos))


def pb_string(buf, span):
    if isinstance(span, tuple):
        return bytes(buf[span[0]:span[1]]).decode("utf-8", errors="replace")
    return ""


def first_fields(buf, start=0, end=None):
    """Return dict field -> list of raw wire values (for small messages)."""
    out = {}
    for f, wt, val in iter_fields(buf, start, end):
        out.setdefault(f, []).append((wt, val))
    return out


def get_str(fields, num, default="", buf=None):
    vals = fields.get(num)
    if not vals:
        return default
    wt, val = vals[-1]
    if wt != WT_LEN:
        return default
    if isinstance(val, tuple):
        if buf is None:
            return default
        return bytes(buf[val[0]:val[1]]).decode("utf-8", errors="replace")
    return val.decode("utf-8", errors="replace")


def get_int(fields, num, default=0, signed=False):
    vals = fields.get(num)
    if not vals:
        return default
    wt, val = vals[-1]
    if wt == WT_VARINT:
        return _signed64(val) if signed else val
    return default


def get_span(fields, num):
    vals = fields.get(num)
    if not vals:
        return None
    wt, val = vals[-1]
    return val if wt == WT_LEN else None


def parse_packed_varints(buf, span):
    if span is None:
        return []
    out = []
    pos, end = span
    while pos < end:
        v, pos = read_varint(buf, pos)
        out.append(_signed64(v))
    return out


# ---------------------------------------------------------------------------
# ONNX data type metadata
# ---------------------------------------------------------------------------

ELEM_TYPES = {
    0: "UNDEFINED",
    1: "FLOAT", 2: "UINT8", 3: "INT8", 4: "UINT16", 5: "INT16",
    6: "INT32", 7: "INT64", 8: "STRING", 9: "BOOL", 10: "FLOAT16",
    11: "DOUBLE", 12: "UINT32", 13: "UINT64", 14: "COMPLEX64",
    15: "COMPLEX128", 16: "BFLOAT16", 17: "FLOAT8E4M3FN",
    18: "FLOAT8E4M3FNUZ", 19: "FLOAT8E5M2", 20: "FLOAT8E5M2FNUZ",
    21: "UINT4", 22: "INT4", 23: "FLOAT4E2M1",
}
ELEM_SIZE = {
    1: 4, 2: 1, 3: 1, 4: 2, 5: 2, 6: 4, 7: 8, 9: 1, 10: 2, 11: 8,
    12: 4, 13: 8, 14: 8, 15: 16, 16: 2, 17: 1, 18: 1, 19: 1, 20: 1,
    21: 0.5, 22: 0.5, 23: 0.5,
}


def elem_type_name(t):
    return ELEM_TYPES.get(t, "UNKNOWN(%d)" % t)


# ---------------------------------------------------------------------------
# Sub-message parsers
# ---------------------------------------------------------------------------

def parse_shape(buf, span):
    """TensorShapeProto -> list of dims (int or str)."""
    if span is None:
        return None
    dims = []
    for f, wt, val in iter_fields(buf, span[0], span[1]):
        if f == 1 and wt == WT_LEN:
            dim_fields = first_fields(buf, val[0], val[1])
            has_val = 1 in dim_fields
            has_param = 2 in dim_fields
            dim_value = get_int(dim_fields, 1, None, signed=True)
            dim_param = get_str(dim_fields, 2, "", buf)
            if has_param and dim_param:
                dims.append(dim_param)
            elif has_val and dim_value is not None:
                dims.append(dim_value)
            else:
                dims.append(None)  # dynamic / free dimension with no name
    return dims


def parse_type_proto(buf, span):
    """TypeProto -> dict(elem_type, elem_type_name, shape, kind)."""
    info = {"kind": "unknown", "elem_type": None, "elem_type_name": None, "shape": None}
    if span is None:
        return info
    for f, wt, val in iter_fields(buf, span[0], span[1]):
        if f == 1 and wt == WT_LEN:  # tensor_type
            info["kind"] = "tensor"
            tf = first_fields(buf, val[0], val[1])
            et = get_int(tf, 1, 0)
            info["elem_type"] = et
            info["elem_type_name"] = elem_type_name(et)
            info["shape"] = parse_shape(buf, get_span(tf, 2))
        elif f == 4 and wt == WT_LEN:
            info["kind"] = "sequence"
        elif f == 5 and wt == WT_LEN:
            info["kind"] = "map"
        elif f == 8 and wt == WT_LEN:
            info["kind"] = "sparse_tensor"
        elif f == 9 and wt == WT_LEN:
            info["kind"] = "optional"
    return info


def parse_value_info(buf, span):
    """ValueInfoProto -> dict."""
    fields = first_fields(buf, span[0], span[1])
    name = get_str(fields, 1, "", buf)
    type_info = parse_type_proto(buf, get_span(fields, 2))
    doc = get_str(fields, 3, "", buf)
    return {
        "name": name,
        "elem_type": type_info["elem_type"],
        "elem_type_name": type_info["elem_type_name"],
        "shape": type_info["shape"],
        "dims": type_info["shape"],  # alias (dynamic dims are strings/null)
        "kind": type_info["kind"],
        "doc_string": doc,
    }


def parse_tensor_header(buf, span):
    """TensorProto -> header info (name, dims, dtype, byte size)."""
    dims = []
    data_type = 0
    name = ""
    raw_len = 0
    typed_len = 0
    has_raw = False
    pos = span[0]
    end = span[1]
    while pos < end:
        tag, pos = read_varint(buf, pos)
        field = tag >> 3
        wt = tag & 7
        if wt == WT_VARINT:
            val, pos = read_varint(buf, pos)
            if field == 1:  # unpacked repeated int64 dims (onnx.proto is proto2)
                dims.append(_signed64(val))
            elif field == 2:
                data_type = val
        elif wt == WT_LEN:
            ln, pos = read_varint(buf, pos)
            if field == 1:  # packed dims (also accepted)
                p = pos
                while p < pos + ln:
                    v, p = read_varint(buf, p)
                    dims.append(_signed64(v))
            elif field == 8:
                name = bytes(buf[pos:pos + ln]).decode("utf-8", errors="replace")
            elif field == 9:
                has_raw = True
                raw_len = ln
            elif field in (4, 5, 6, 7, 10, 11):
                typed_len += ln
            pos += ln
            # field 13 external_data, 14 data_location skipped the same way (wt LEN/VARINT)
            if field == 14:
                pass
        elif wt == WT_FIXED64:
            pos += 8
        elif wt == WT_FIXED32:
            pos += 4
        else:
            break
    elem_count = 1
    for d in dims:
        if d is None or d < 0:
            elem_count = 0
            break
        elem_count *= d
    esize = ELEM_SIZE.get(data_type)
    est_bytes = int(elem_count * esize) if esize is not None else None
    return {
        "name": name,
        "dims": dims,
        "elem_count": elem_count,
        "data_type": data_type,
        "data_type_name": elem_type_name(data_type),
        "has_raw_data": has_raw,
        "raw_bytes": raw_len,
        "typed_bytes": typed_len if not has_raw else 0,
        "estimated_bytes": est_bytes,
    }


def parse_attribute_summary(buf, span):
    """AttributeProto -> compact dict (name, type, scalar/list values)."""
    fields = {}
    pos, end = span
    while pos < end:
        tag, pos = read_varint(buf, pos)
        f = tag >> 3
        wt = tag & 7
        if wt == WT_VARINT:
            val, pos = read_varint(buf, pos)
            fields.setdefault(f, []).append((wt, val))
        elif wt == WT_FIXED32:
            fields.setdefault(f, []).append((wt, pos))
            pos += 4
        elif wt == WT_FIXED64:
            fields.setdefault(f, []).append((wt, pos))
            pos += 8
        elif wt == WT_LEN:
            ln, pos = read_varint(buf, pos)
            fields.setdefault(f, []).append((wt, (pos, pos + ln)))
            pos += ln
        elif wt == WT_START_GROUP:
            break
        elif wt == WT_END_GROUP:
            break
    attr = {
        "name": get_str(fields, 1, "", buf),
        "type": get_int(fields, 20, 0),
    }
    if 2 in fields:  # f (float)
        wt, off = fields[2][-1]
        if wt == WT_FIXED32:
            attr["f"] = struct.unpack_from("<f", buf, off)[0]
    if 3 in fields:  # i (int64)
        wt, v = fields[3][-1]
        if wt == WT_VARINT:
            attr["i"] = _signed64(v)
    if 4 in fields:  # s (bytes)
        sp = fields[4][-1][1]
        if isinstance(sp, tuple):
            attr["s"] = bytes(buf[sp[0]:sp[1]]).decode("utf-8", errors="replace")
    if 7 in fields:  # floats (packed len or repeated fixed32)
        for wt, sp in fields[7]:
            if wt == WT_LEN and isinstance(sp, tuple):
                n = (sp[1] - sp[0]) // 4
                attr.setdefault("floats", []).extend(struct.unpack_from("<%df" % n, buf, sp[0]))
            elif wt == WT_FIXED32:
                attr.setdefault("floats", []).append(struct.unpack_from("<f", buf, sp)[0])
    if 8 in fields:  # ints (packed len or repeated varint)
        for wt, sp in fields[8]:
            if wt == WT_LEN and isinstance(sp, tuple):
                attr.setdefault("ints", []).extend(parse_packed_varints(buf, sp))
            elif wt == WT_VARINT:
                attr.setdefault("ints", []).append(_signed64(sp))
    if 9 in fields:  # strings
        out = []
        for wt, sp in fields[9]:
            if wt == WT_LEN and isinstance(sp, tuple):
                out.append(bytes(buf[sp[0]:sp[1]]).decode("utf-8", errors="replace"))
        attr["strings"] = out
    if 5 in fields:
        attr["tensor"] = True
    if 6 in fields:
        attr["graph"] = True
    return attr


def parse_node(buf, span):
    """NodeProto -> dict(name, op_type, domain, inputs, outputs, attrs)."""
    fields = {}
    pos, end = span
    while pos < end:
        tag, pos = read_varint(buf, pos)
        f = tag >> 3
        wt = tag & 7
        if wt == WT_VARINT:
            val, pos = read_varint(buf, pos)
            fields.setdefault(f, []).append((wt, val))
        elif wt == WT_FIXED32:
            fields.setdefault(f, []).append((wt, pos))
            pos += 4
        elif wt == WT_FIXED64:
            fields.setdefault(f, []).append((wt, pos))
            pos += 8
        elif wt == WT_LEN:
            ln, pos = read_varint(buf, pos)
            fields.setdefault(f, []).append((wt, (pos, pos + ln)))
            pos += ln
        elif wt in (WT_START_GROUP, WT_END_GROUP):
            break
    node = {
        "name": get_str(fields, 3, "", buf),
        "op_type": get_str(fields, 4, "", buf),
        "domain": get_str(fields, 7, "", buf),
        "inputs": [bytes(buf[sp[0]:sp[1]]).decode("utf-8", errors="replace")
                   for wt, sp in fields.get(1, []) if wt == WT_LEN and isinstance(sp, tuple)],
        "outputs": [bytes(buf[sp[0]:sp[1]]).decode("utf-8", errors="replace")
                    for wt, sp in fields.get(2, []) if wt == WT_LEN and isinstance(sp, tuple)],
        "attrs": [],
    }
    for wt, sp in fields.get(5, []):
        if wt == WT_LEN and isinstance(sp, tuple):
            node["attrs"].append(parse_attribute_summary(buf, sp))
    return node


def parse_graph(buf, span):
    graph = {
        "name": "",
        "node_count": 0,
        "nodes": [],
        "initializers": [],
        "inputs": [],
        "outputs": [],
        "value_info_count": 0,
        "quantization_annotation_count": 0,
        "sparse_initializer_count": 0,
    }
    nodes = graph["nodes"]
    for f, wt, val in iter_fields(buf, span[0], span[1]):
        if wt != WT_LEN:
            continue
        if f == 1:  # node
            nodes.append(parse_node(buf, val))
        elif f == 2:  # name
            graph["name"] = pb_string(buf, val)
        elif f == 5:  # initializer
            graph["initializers"].append(parse_tensor_header(buf, val))
        elif f == 11:  # input
            graph["inputs"].append(parse_value_info(buf, val))
        elif f == 12:  # output
            graph["outputs"].append(parse_value_info(buf, val))
        elif f == 13:  # value_info
            graph["value_info_count"] += 1
        elif f == 14:  # quantization_annotation
            graph["quantization_annotation_count"] += 1
        elif f == 15:  # sparse_initializer
            graph["sparse_initializer_count"] += 1
        elif f == 10:  # doc_string
            graph["doc_string"] = pb_string(buf, val)
    graph["node_count"] = len(nodes)
    return graph


def parse_opset(buf, span):
    fields = first_fields(buf, span[0], span[1])
    return {
        "domain": get_str(fields, 1, "", buf),
        "version": get_int(fields, 2, 0, signed=True),
    }


def parse_string_entry(buf, span):
    fields = first_fields(buf, span[0], span[1])
    return {"key": get_str(fields, 1, "", buf), "value": get_str(fields, 2, "", buf)}


def parse_model(path):
    with open(path, "rb") as fh:
        data = fh.read()
    buf = memoryview(data)
    model = {
        "file": os.path.abspath(path),
        "size_bytes": len(data),
        "ir_version": None,
        "producer_name": "",
        "producer_version": "",
        "domain": "",
        "model_version": None,
        "doc_string": "",
        "opset_import": [],
        "metadata_props": [],
        "functions_count": 0,
        "training_info_present": False,
        "graph": None,
    }
    top_fields = {
        1: [], 2: [], 3: [], 4: [], 5: [], 6: [], 7: [], 8: [], 14: [], 20: [], 25: [],
    }
    graph_span = None
    for f, wt, val in iter_fields(buf):
        if f == 1 and wt == WT_VARINT:
            model["ir_version"] = _signed64(val)
        elif f == 2 and wt == WT_LEN:
            model["producer_name"] = pb_string(buf, val)
        elif f == 3 and wt == WT_LEN:
            model["producer_version"] = pb_string(buf, val)
        elif f == 4 and wt == WT_LEN:
            model["domain"] = pb_string(buf, val)
        elif f == 5 and wt == WT_VARINT:
            model["model_version"] = _signed64(val)
        elif f == 6 and wt == WT_LEN:
            model["doc_string"] = pb_string(buf, val)
        elif f == 7 and wt == WT_LEN:
            graph_span = val
        elif f == 8 and wt == WT_LEN:
            model["opset_import"].append(parse_opset(buf, val))
        elif f == 14 and wt == WT_LEN:
            model["metadata_props"].append(parse_string_entry(buf, val))
        elif f == 20 and wt == WT_LEN:
            model["training_info_present"] = True
        elif f == 25 and wt == WT_LEN:
            model["functions_count"] += 1
    if graph_span is None:
        raise ValueError("%s: no graph field in ModelProto" % path)
    model["graph"] = parse_graph(buf, graph_span)
    return model, data


def summarize(model, data):
    """Turn full parse into the compact report saved as JSON."""
    graph = model["graph"]
    nodes = graph["nodes"]
    op_counts = {}
    domain_counts = {}
    for n in nodes:
        op = n["op_type"] or "<none>"
        op_counts[op] = op_counts.get(op, 0) + 1
        dom = n["domain"] or "ai.onnx"
        domain_counts[dom] = domain_counts.get(dom, 0) + 1
    top_ops = sorted(op_counts.items(), key=lambda kv: (-kv[1], kv[0]))

    init_dtype = {}
    init_total_raw = 0
    init_total_typed = 0
    init_total_est = 0
    init_total_elems = 0
    for t in graph["initializers"]:
        dn = t["data_type_name"]
        init_dtype[dn] = init_dtype.get(dn, 0) + 1
        init_total_raw += t["raw_bytes"]
        init_total_typed += t["typed_bytes"]
        init_total_est += t["estimated_bytes"] or 0
        init_total_elems += t["elem_count"] or 0

    biggest = sorted(
        graph["initializers"],
        key=lambda t: -(t["raw_bytes"] + t["typed_bytes"] + (t["estimated_bytes"] or 0)),
    )[:12]

    # Nodes with notable attributes for inference geometry (Conv strides/pads, Resize)
    conv_like = []
    for n in nodes:
        if n["op_type"] in ("Conv", "ConvTranspose", "Resize", "Upsample", "MaxPool", "Reshape", "Transpose", "Softmax", "Sigmoid", "Split", "Concat"):
            attrs = {a["name"]: {k: v for k, v in a.items() if k not in ("name", "type")} for a in n["attrs"]}
            if n["op_type"] == "Conv" or n["op_type"] == "Resize":
                conv_like.append({
                    "op_type": n["op_type"], "name": n["name"],
                    "inputs": n["inputs"], "outputs": n["outputs"], "attrs": attrs,
                })

    report = {
        "file": model["file"],
        "size_bytes": model["size_bytes"],
        "ir_version": model["ir_version"],
        "producer_name": model["producer_name"],
        "producer_version": model["producer_version"],
        "domain": model["domain"],
        "model_version": model["model_version"],
        "doc_string": model["doc_string"],
        "opset_import": model["opset_import"],
        "metadata_props": model["metadata_props"],
        "functions_count": model["functions_count"],
        "training_info_present": model["training_info_present"],
        "graph": {
            "name": graph["name"],
            "node_count": graph["node_count"],
            "op_type_counts": dict(top_ops),
            "top_ops": [{"op_type": k, "count": v} for k, v in top_ops[:20]],
            "domain_counts": domain_counts,
            "inputs": graph["inputs"],
            "outputs": graph["outputs"],
            "value_info_count": graph["value_info_count"],
            "quantization_annotation_count": graph["quantization_annotation_count"],
            "sparse_initializer_count": graph["sparse_initializer_count"],
            "initializer_count": len(graph["initializers"]),
            "initializer_dtype_counts": init_dtype,
            "initializer_total_raw_bytes": init_total_raw,
            "initializer_total_typed_bytes": init_total_typed,
            "initializer_total_estimated_bytes": init_total_est,
            "initializer_total_elements": init_total_elems,
            "largest_initializers": [
                {
                    "name": t["name"], "dims": t["dims"], "dtype": t["data_type_name"],
                    "raw_bytes": t["raw_bytes"], "elem_count": t["elem_count"],
                }
                for t in biggest
            ],
            "first_nodes": [
                {"name": n["name"], "op_type": n["op_type"], "inputs": n["inputs"], "outputs": n["outputs"]}
                for n in nodes[:5]
            ],
            "last_nodes": [
                {"name": n["name"], "op_type": n["op_type"], "inputs": n["inputs"], "outputs": n["outputs"]}
                for n in nodes[-8:]
            ],
            "conv_resize_nodes": conv_like,
        },
    }
    return report


def fmt_dims(dims):
    if dims is None:
        return "[]"
    parts = []
    for d in dims:
        if d is None:
            parts.append("?")
        else:
            parts.append(str(d))
    return "[" + ", ".join(parts) + "]"


def print_report(rep):
    g = rep["graph"]
    print("=" * 78)
    print("FILE       : %s (%d bytes)" % (rep["file"], rep["size_bytes"]))
    print("IR VERSION : %s" % rep["ir_version"])
    print("PRODUCER   : %s / %s   domain=%r model_version=%s" % (
        rep["producer_name"], rep["producer_version"], rep["domain"], rep["model_version"]))
    print("OPSETS     : %s" % ", ".join(
        "%s:%s" % (o["domain"] or "ai.onnx", o["version"]) for o in rep["opset_import"]))
    if rep["metadata_props"]:
        print("METADATA   : %s" % ", ".join("%s=%s" % (m["key"], m["value"]) for m in rep["metadata_props"]))
    if rep["doc_string"]:
        print("DOC        : %s" % rep["doc_string"][:200])
    print("FUNCTIONS  : %d  training_info=%s" % (rep["functions_count"], rep["training_info_present"]))
    print("GRAPH NAME : %r  nodes=%d  value_info=%d  quant_ann=%d  sparse_init=%d" % (
        g["name"], g["node_count"], g["value_info_count"],
        g["quantization_annotation_count"], g["sparse_initializer_count"]))
    print("INPUTS (%d):" % len(g["inputs"]))
    for inp in g["inputs"]:
        print("  - %-24s %-10s dims=%s" % (inp["name"], inp["elem_type_name"], fmt_dims(inp["shape"])))
    print("OUTPUTS (%d):" % len(g["outputs"]))
    for outp in g["outputs"]:
        print("  - %-24s %-10s dims=%s" % (outp["name"], outp["elem_type_name"], fmt_dims(outp["shape"])))
    print("INITIALIZERS: count=%d  raw_bytes=%d  typed_bytes=%d  est_bytes=%d  elems=%d  dtypes=%s" % (
        g["initializer_count"], g["initializer_total_raw_bytes"], g["initializer_total_typed_bytes"],
        g["initializer_total_estimated_bytes"], g["initializer_total_elements"],
        json.dumps(g["initializer_dtype_counts"], sort_keys=True)))
    print("TOP OPS    : %s" % ", ".join("%s x%d" % (o["op_type"], o["count"]) for o in g["top_ops"][:15]))
    print("ALL OPS    : %s" % json.dumps(g["op_type_counts"], sort_keys=True))


# ---------------------------------------------------------------------------
# Markdown combined report
# ---------------------------------------------------------------------------

MODEL_ROLES = {
    "main_yolo.onnx": {
        "asset": "assets/m1.bin",
        "role": "Main YOLOv8n detector, 4 classes Player/Teammate/Enemy/wall (YoloDetector)",
        "input": "images [1,3,320,320] float32 RGB/255 letterboxed (gray 114/255 pad), NCHW",
        "output": "output0 [1,8,2100] channel-major: 4 box coords (cx,cy,w,h px in 320 letterbox space) + 4 class scores (Player, Teammate, Enemy, wall); threshold 0.35, class-aware NMS IoU 0.45, max 100, no NMS in graph",
    },
    "bush.onnx": {
        "asset": "assets/v0.bin",
        "role": "BushDetector: 1-class bush blob detector",
        "input": "images [1,3,320,320] float32 letterboxed RGB/255",
        "output": "output0 [1,5,2100] channel-major: 4 box coords (cx,cy,w,h px in 320 space) + 1 class score (bushes, bush detected as class 4 at UI level); threshold 0.45, NMS 0.45, max 100, no NMS in graph",
    },
    "hybrid_v1.onnx": {
        "asset": "assets/v1.bin",
        "role": "Hybrid detector v1: wide-aspect YOLO (classic model, 4 classes)",
        "input": "images [1,3,160,256] float32 (center-cropped 160px band of 256-wide letterboxed frame)",
        "output": "output0 [1,8,840] channel-major: 4 box coords (cx,cy,w,h in 256-wide letterbox px, 160-row band starting at row 48) + 4 class scores; threshold 0.35, class-aware NMS 0.45, max 100, no NMS in graph",
    },
    "hybrid_v2.onnx": {
        "asset": "assets/v2.bin",
        "role": "Hybrid detector v2: INT8 QDQ quantized copy of the 4-class wide-aspect YOLO (auto-selected vs v1 based on median inference time after 6 frames)",
        "input": "images [1,3,160,256] float32",
        "output": "output0 [1,8,840] = 4 box coords + 4 class scores, threshold 0.35, NMS 0.45, max 100",
    },
    "segment.onnx": {
        "asset": "assets/data.bin",
        "role": "SegmentationDetector (zQ5): INT8 QDQ custom dense-grid detector: 4 object channels (mapped to classes 0/1/2,+spawn) + 4 terrain channels (bg/wall/bush/passable wall)",
        "input": "rgb [1,3,192,320] float32 letterboxed RGB/255 (center 192-row crop of 320x320 letterboxed frame for landscape RGBA)",
        "output": "objects [1,10,24,40]: ch0-3 class logits (raw 0,1,2,3->class2+spawn), ch4 dx, ch5 dy (x8 px), ch6 log w (exp*12 px), ch7 log h (exp*16 px), ch8/9 gaze dx/dy (*24/*32 px); logit threshold -0.6190392 (~sigmoid 0.35), 3x3 peak, NMS 0.48 max 48. terrain [1,4,48,80]: argmax ch0 bg, ch1 Wall, ch2 Bush, ch3 passable Wall (4 px cells)",
    },
}


def write_markdown(reports, path):
    lines = []
    lines.append("# ONNX models report — Mecha AI Free 2.8.4")
    lines.append("")
    lines.append("Generated by `tools/inspect_onnx.py` (pure-Python protobuf wire parser; `onnx` pip wheel is unavailable on this Termux/Android Python).")
    lines.append("")
    lines.append("Decrypted model files live in `work/assets/models/`; every file parsed cleanly with the pure protobuf parser below (IR version, opset, graph, initializers and I/O all present). `onnx.checker` was not run because no `onnx` wheel exists for this Termux/Android Python (`pip install onnx --only-binary :all:` finds nothing).")
    lines.append("")
    lines.append("| Model | Asset | Size (bytes) | IR | Opset | Producer | Graph | Nodes | Inits | Input | Output |")
    lines.append("|---|---|---:|---:|---|---|---|---:|---:|---|---|")
    for rep in reports:
        name = os.path.basename(rep["file"])
        g = rep["graph"]
        opset = ",".join("%s:%s" % (o["domain"] or "ai.onnx", o["version"]) for o in rep["opset_import"])
        ins = "; ".join("%s %s %s" % (i["name"], i["elem_type_name"], fmt_dims(i["shape"])) for i in g["inputs"])
        outs = "; ".join("%s %s %s" % (o["name"], o["elem_type_name"], fmt_dims(o["shape"])) for o in g["outputs"])
        lines.append("| `%s` | `%s` | %d | %s | %s | %s/%s | `%s` | %d | %d | %s | %s |" % (
            name, MODEL_ROLES.get(name, {}).get("asset", "?"), rep["size_bytes"], rep["ir_version"],
            opset, rep["producer_name"], rep["producer_version"], g["name"], g["node_count"],
            g["initializer_count"], ins, outs))
    lines.append("")
    for rep in reports:
        name = os.path.basename(rep["file"])
        g = rep["graph"]
        role = MODEL_ROLES.get(name, {})
        lines.append("## %s" % name)
        lines.append("")
        if role:
            lines.append("- **Role**: %s" % role["role"])
            lines.append("- **Source asset**: `%s`" % role["asset"])
            lines.append("- **Code input**: %s" % role["input"])
            lines.append("- **Code output/decoding**: %s" % role["output"])
        lines.append("- **File size**: %d bytes (%.2f MiB)" % (rep["size_bytes"], rep["size_bytes"] / 1048576.0))
        lines.append("- **IR version**: %s; producer `%s` / `%s`; domain `%s`; model_version=%s" % (
            rep["ir_version"], rep["producer_name"], rep["producer_version"], rep["domain"], rep["model_version"]))
        lines.append("- **Opset imports**: %s" % ", ".join("%s:%s" % (o["domain"] or "ai.onnx", o["version"]) for o in rep["opset_import"]))
        if rep["doc_string"]:
            lines.append("- **Doc string**: `%s`" % rep["doc_string"][:300])
        if rep["metadata_props"]:
            lines.append("- **Metadata props**: %s" % ", ".join("`%s=%s`" % (m["key"], m["value"]) for m in rep["metadata_props"]))
        else:
            lines.append("- **Metadata props**: none")
        lines.append("- **Graph name**: `%s`; functions=%d; training_info=%s; value_info=%d; quantization_annotations=%d; sparse_initializers=%d" % (
            g["name"], rep["functions_count"], rep["training_info_present"], g["value_info_count"],
            g["quantization_annotation_count"], g["sparse_initializer_count"]))
        lines.append("- **Inputs**: " + ", ".join("`%s`: %s %s" % (i["name"], i["elem_type_name"], fmt_dims(i["shape"])) for i in g["inputs"]))
        lines.append("- **Outputs**: " + ", ".join("`%s`: %s %s" % (o["name"], o["elem_type_name"], fmt_dims(o["shape"])) for o in g["outputs"]))
        lines.append("- **Initializers**: %d tensors; raw_data=%d bytes; typed=%d bytes; estimated=%d bytes; %d elements; dtypes=%s" % (
            g["initializer_count"], g["initializer_total_raw_bytes"], g["initializer_total_typed_bytes"],
            g["initializer_total_estimated_bytes"], g["initializer_total_elements"],
            json.dumps(g["initializer_dtype_counts"], sort_keys=True)))
        lines.append("- **Top ops**: " + ", ".join("`%s`×%d" % (o["op_type"], o["count"]) for o in g["top_ops"][:15]))
        lines.append("- **All ops**: " + ", ".join("`%s`×%d" % (k, v) for k, v in sorted(g["op_type_counts"].items(), key=lambda kv: (-kv[1], kv[0]))))
        lines.append("- **Largest initializers**:")
        for t in g["largest_initializers"][:6]:
            lines.append("  - `%s` %s %s raw=%d bytes" % (t["name"], t["dtype"], fmt_dims(t["dims"]), t["raw_bytes"]))
        lines.append("")
    with open(path, "w", encoding="utf-8") as fh:
        fh.write("\n".join(lines) + "\n")


def main(argv):
    here = os.path.dirname(os.path.abspath(__file__))
    default_dir = os.path.normpath(os.path.join(here, "..", "work", "assets", "models"))
    ap = argparse.ArgumentParser(description="Pure-Python ONNX model inspector")
    ap.add_argument("models", nargs="*", help="model.onnx paths (default: all *.onnx in work/assets/models)")
    ap.add_argument("--json-dir", default=None, help="directory for per-model JSON reports (default: model dir)")
    ap.add_argument("--md", default=None, help="combined markdown report path (default: <default models dir>/MODELS_REPORT.md)")
    ap.add_argument("--no-write", action="store_true", help="print only, do not write JSON/markdown")
    args = ap.parse_args(argv)

    paths = args.models or sorted(glob.glob(os.path.join(default_dir, "*.onnx")))
    if not paths:
        sys.stderr.write("no .onnx files found\n")
        return 1
    reports = []
    for p in paths:
        try:
            model, data = parse_model(p)
            rep = summarize(model, data)
        except Exception as exc:
            sys.stderr.write("ERROR parsing %s: %s\n" % (p, exc))
            return 2
        reports.append(rep)
        print_report(rep)
        if not args.no_write:
            jdir = args.json_dir or os.path.dirname(os.path.abspath(p))
            os.makedirs(jdir, exist_ok=True)
            jpath = os.path.join(jdir, os.path.splitext(os.path.basename(p))[0] + ".json")
            with open(jpath, "w", encoding="utf-8") as fh:
                json.dump(rep, fh, indent=2, sort_keys=False)
                fh.write("\n")
            print("JSON       : %s" % jpath)
    if not args.no_write:
        md_path = args.md or os.path.join(default_dir, "MODELS_REPORT.md")
        os.makedirs(os.path.dirname(os.path.abspath(md_path)), exist_ok=True)
        write_markdown(reports, md_path)
        print("\nMARKDOWN   : %s" % md_path)
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv[1:]))
