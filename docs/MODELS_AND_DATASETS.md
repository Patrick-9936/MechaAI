# Models and datasets — Mecha AI Free 2.8.4

Everything packaged under `assets/` in `com.projectvoid.botsim` 2.8.4 (versionCode 62),
what it is, how the app consumes it, and how to retrain/replace it.

Working copies of the decrypted models are in `work/assets/models/`; per-model JSON
reports (`*.json`), `MODELS_REPORT.md`, and `decryption_manifest.json` sit next to them.

Tools:
```sh
# decrypt the 5 models from the original APK into work/assets/models/ and verify SHA-256
python3 tools/decrypt_assets.py [APK] [OUT_DIR]

# pure-Python ONNX protobuf inspector (no onnx package needed); writes *.json + MODELS_REPORT.md
python3 tools/inspect_onnx.py
```
`onnx` cannot be pip-installed on this Termux/Android Python (`pip install onnx --only-binary :all:`
finds no wheel), so `inspect_onnx.py` decodes the ONNX ModelProto wire format directly
(fields: ir_version, opset_import, producer, metadata_props, graph node/op histogram,
ValueInfo inputs/outputs, TensorProto initializer headers/raw byte totals). All five files
parse cleanly and match the shapes the Java code expects.

## 1. Model summary

| Final asset path | Plain ONNX | Original APK asset | Size (bytes) | SHA-256 | IR / opset | Producer |
|---|---|---|---:|---|---|---|
| `models/main_yolo.onnx` | `work/assets/models/main_yolo.onnx` | `assets/m1.bin` (XOR) | 12,650,027 | `bd9e4b81620f452a9e7b049772233fbf24495e2e1e7220fc91b95df9b7f86061` | 8 / ai.onnx 18 | pytorch 2.11.0 (Ultralytics 8.4.175) |
| `models/bush.onnx` | `work/assets/models/bush.onnx` | `assets/v0.bin` (AES-GCM #0) | 12,620,144 | `8079150e8c04b326d990ef26d4e1ae18b9452c56443623090438af8747731ad7` | 7 / ai.onnx 12 | pytorch 2.15.0 (Ultralytics 8.4.241) |
| `models/hybrid_v1.onnx` | `work/assets/models/hybrid_v1.onnx` | `assets/v1.bin` (AES-GCM #1) | 12,595,835 | `7f8c44059f89c519ba19b85a1aac13e37f9bc942f5f45f7bca6df0c0c016fe91` | 8 / ai.onnx 18 | pytorch 2.11.0 (Ultralytics 8.4.175) |
| `models/hybrid_v2.onnx` | `work/assets/models/hybrid_v2.onnx` | `assets/v2.bin` (AES-GCM #2) | 3,423,656 | `d2ce7d21b7b5192f9d6691c1f4a9c72eb6bca69a71985bfd509fac2a8497f01a` | 8 / ai.onnx 18 | onnx.quantize 0.1.0 (INT8 QDQ of v1) |
| `models/segment.onnx` | `work/assets/models/segment.onnx` | `assets/data.bin` (AES-GCM data key) | 408,548 | `4903f62ed00fccd8f9f93d25f8627b07ade73c1f3e85b83bd82a8beea8ccc2a5` | 8 / ai.onnx 17 (+ custom domain imports) | pytorch 2.13.0 (custom INT8 QDQ) |

All graphs have a single `main_graph`; none embeds NMS (detection decoders do NMS in Java).
`hybrid_v2` and `segment` use `QuantizeLinear`/`DequantizeLinear` (QDQ, INT8 weights,
UINT8 zero-points) and keep float32 inputs/outputs, which ORT Android executes directly.

### 1.1 `main_yolo.onnx` — main detector (`YoloDetector.java`)

* **Input**: `images` FLOAT `[1, 3, 320, 320]` — NCHW, RGB planar, letterboxed, values byte × (1/255f),
  pad fill `0.44705883f` (114/255).
* **Output**: `output0` FLOAT `[1, 8, 2100]` — channel-major over 2100 anchors
  (40×40 + 20×20 + 10×10, stride 8/16/32 = 1600+400+100):
  * ch 0: `cx`, ch 1: `cy`, ch 2: `w`, ch 3: `h` — pixel coordinates in the 320×320 letterboxed input
  * ch 4..7: class scores (already sigmoid): **0 = Player, 1 = Teammate, 2 = Enemy, 3 = wall**
    (metadata `names={0: 'Player', 1: 'Teammate', 2: 'Enemy', 3: 'wall'}`; UI label table
    `zQ17.t = {"Player","Teammate","Enemy","Wall","Bush"}`, bush = class 4 from BushDetector)
* **Decode** (`YoloDetector.b/c/e`): best class score ≥ **0.35**; box corners
  `(cx - w/2 - padX)/scale`, `(cy - h/2 - padY)/scale`, `(cx + w/2 - padX)/scale`, `(cy + h/2 - padY)/scale`,
  clamp to `[0,width-1]×[0,height-1]`; discard empty boxes; sort by score desc;
  **class-aware NMS IoU 0.45**, cap 100.
* **Graph**: 233 nodes, 144 initializers (132 FLOAT + 12 INT64), 12,575,964 raw weight bytes
  (3,143,966 params), outputs: yes (Ultralytics YOLOv8n detect head).
* **Metadata**: Ultralytics 8.4.175, `task=detect`, `stride=32`, `imgsz=[320, 320]`,
  `date=2026-10-11T23:04:29Z`, license AGPL-3.0, trained on `/content/dataset.yaml`.
* **Session**: `OrtSession.SessionOptions`: `intraOpNumThreads=min(4, cores)`,
  `session.intra_op.allow_spinning=0`, `OptimizationLevel.ALL_OPT`, `createSession(byte[])`
  from memory. First input name is used as the input key.

### 1.2 `bush.onnx` — bush detector (`BushDetector.java`)

* **Input**: `images` FLOAT `[1, 3, 320, 320]` (same letterbox RGB/255 preprocessing; receives a
  320×320 `FloatBuffer` prepared by `Hybrid.d` / caller).
* **Output**: `output0` FLOAT `[1, 5, 2100]`: ch 0..3 box `cx,cy,w,h`, ch 4 bush score.
* **Decode**: score ≥ **0.45**, inverse letterbox with the passed image width/height,
  single-class **NMS IoU 0.45**, cap 100. Returns `List<float[]>{x1,y1,x2,y2,score}`.
* **Metadata**: Ultralytics 8.4.241, `names={0: 'bushes'}`, `imgsz=[320,320]`,
  date 2026-12-16, description `bushes_YOLOv8n_320_best model trained on /root/yolo_ds/data.yaml`,
  `task=detect`, `nms=False`, opset 12, `simplify=False`.
* **Graph**: 262 nodes (includes dynamic Shape/Slice/Gather/Constant ops from non-simplified export),
  127 float initializers, 12,530,828 weight bytes, 3,132,707 params.

### 1.3 `hybrid_v1.onnx` / `hybrid_v2.onnx` — wide-aspect detectors (`Hybrid.java`, `vX6.java`)

* **Input**: `images` FLOAT `[1, 3, 160, 256]` — the central 160 rows (rows 48..207) of a
  256×256 letterboxed frame, planar CHW RGB/255.
* **Output**: `output0` FLOAT `[1, 8, 840]` — 840 anchors = 20×32 + 10×16 + 5×8 (strides 8/16/32 on 160×256):
  ch 0..3 `cx,cy,w,h` in 256-wide letterbox pixel space; ch 4..7 class scores, same 4 classes
  (`Player, Teammate, Enemy, wall`).
* **Decode** (`Hybrid.c`): threshold **0.35**; `scale = width / 256.0f`;
  `rowShift = ((256 - round(height / scale)) / 2) - 48`;
  `x = cx * scale`, `y = (cy - rowShift) * scale`, half-size `w*scale/2`, `h*scale/2`;
  clamp to frame; **class-aware NMS IoU 0.45**, cap 100.
* **Activation**: only in landscape (`width >= height`), `width*160 >= height*256`
  (aspect ≥ 1.6), and only when `zQ5` segmentation returned null.
* **Model selection**: `v1` loads first; after 2 calls `v2` is instantiated lazily; after
  each model has ≥ 6 runs, `v2` (median inference time of first 5 runs `b()`) is selected
  permanently if `v2.median < v1.median * 0.93`, otherwise `v1` stays. `v2` is the INT8
  QDQ quantized version of the same 4-class weights (3.4 MB vs 12.6 MB).
* **Graph**: v1 233 nodes / 144 inits / 12,550,764 weight bytes / 3,137,666 params.
  v2 606 nodes (250 DequantizeLinear + 123 QuantizeLinear + 64 Conv + rest identical),
  644 inits (INT8/UINT8/UINT8/INT32/FLOAT/INT64), 3.21 MB raw + 28 KB typed.
  Metadata copied from v1 still says `imgsz=[320,320]` even though the graph input is
  `[1,3,160,256]`; ignore metadata, trust the graph shapes.

### 1.4 `segment.onnx` — segmentation/terrain detector (`zQ5.java`, `zQ3`, `zQ2`, `zQ4`, `zQ1`, `zQb`)

* **Input**: `rgb` FLOAT `[1, 3, 192, 320]` — planar CHW RGB/255, letterboxed/cropped.
  * Landscape RGBA frames: build a 320×320 letterboxed buffer with `Hybrid.prepare(..., 320)`
    and take the center 192 rows (offset `64*320` per channel).
  * Portrait or non-zero plane `position`: slow Java path with
    `scale = min(320/w, 192/h)`, `padX=(320-round(w*scale))/2`, `padY=(192-round(h*scale))/2`,
    pad `0.44705883f`.
* **Outputs**:
  * `objects` FLOAT `[1, 10, 24, 40]` (960 grid cells, 8-px cell stride):
    | ch | meaning in `zQ5.d` |
    |---:|---|
    | 0..3 | class logits for 4 raw object channels. Decoded class: `i7==3 ? 2 : i7`; channel 3 also sets `spawn=true`. So raw ch0→class 0, ch1→class 1, ch2→class 2, ch3→class 2 + spawn. |
    | 4 | `dx` offset (grid units): `cx = ((col + 0.5 + ch4) * 8 - padX) / scale` |
    | 5 | `dy` offset: `cy = ((row + 0.5 + ch5) * 8 - padY) / scale` |
    | 6 | `log(w)`: `w = exp(ch6) * 12 / scale` |
    | 7 | `log(h)`: `h = exp(ch7) * 16 / scale` |
    | 8 | gaze/aim point x offset: `gx = cx + ch8 * 24 / scale` (used if inside box) |
    | 9 | gaze/aim point y offset: `gy = cy + ch9 * 32 / scale` |
    Decoding: skip logits ≤ **-0.6190392** (sigmoid ≈ 0.35), require 3×3 local maximum on the
    24×40 grid, `conf = sigmoid(logit)`, box centred at `(cx,cy)` half-size `w/2,h/2`, clamp
    to frame; raw classes 2 & 3 pass `zQ4.a` gating (wall/bush checks using terrain channel 1
    and RGB pixel heuristics; spawn threshold 0.65, walls etc.); sort by conf desc,
    **NMS IoU 0.48**, cap 48, at most one class-0 box. Class ids in `Detection.a`:
    0 (player), 1 (teammate), 2 (enemy — the one `zQ5.j` targets), 3 wall, 4 bush.
  * `terrain` FLOAT `[1, 4, 48, 80]` (3840 cells at 4 px per cell, 2× object resolution).
    `zQ1` takes argmax over channels per cell (ties keep lower channel):
    | ch | label | use in code |
    |---:|---|---|
    | 0 | background | ignored |
    | 1 | **Wall** (solid) | `C0535fc(3, 0.9f, rect)` with `passShot=false` → blocks shots/paths; `zQ4.f` tests ch1 as the wall test |
    | 2 | **Bush** | collected separately (`zQ1.e`) and drawn as class 4 "Bush" in the debug overlay |
    | 3 | **passable Wall** | `C0535fc(3, 0.9f, rect)` with `passShot=true` |
    Connected components of same label become rectangles via `cell*4 - pad / scale`.
* **Preprocessing/decoding code**: `zQ2` (preprocessor), `zQ3` (ORT session + named tensors
  `rgb`/`objects`/`terrain`), `zQ5.d` (objects decode), `zQ1` (terrain regions), `zQ4`
  (temporal/visibility filter), `zQb` (AES-GCM decrypt of `data.bin`).
* **Graph**: 101 nodes: DequantizeLinear×49, Conv×17, QuantizeLinear×16, Clip×15, Concat×2,
  Resize×2; 102 initializers (FLOAT 39, INT32 13, INT8 34, UINT8 16), 384,662 raw bytes,
  378,266 params. Custom PyTorch multi-head architecture (internal names `/det`, `/deep`, `/mix`),
  no metadata_props. Opset import list is noisy (ai.onnx 17 plus com.microsoft,
  com.microsoft.nchwc, ai.onnx.ml 5, ai.onnx.training, ai.onnx.preview, org.pytorch.aten),
  graph only uses standard/qdq ops.

## 2. Datasets and other assets

### 2.1 `brawlers_info.json` (111 brawlers)

JSON object: key = lowercase simplified brawler id (`shelly`, `colt`, ..., `8bit`, `elprimo`,
`mrp`, `larrylawrie`, `jaeyong`, `starrnova`, ...), value = stat block. Full key list:

```
shelly colt bull brock rico spike barley jessie nita dynamike elprimo mortis crow poco bo
piper pam tara darryl penny frank tick leon rosa carl bibi 8bit sandy bea emz mrp max jacky
gale nani sprout surge colette amber lou byron edgar stu belle squeak grom buzz griff ash meg
lola fang eve janet bonnie otis gus buster chester gray mandy rt willow maisie hank cordelius
doug pearl chuck charlie mico kit melodie angelo draco lily berry clancy sam moe gene ruffs
juju shade larrylawrie kenji ollie meeple finx lumi alli kaze jaeyong trunk ziggy mina gigi
pierce glowy sirius najia damian bolt starrnova nori wendy cosmo vince thunderfrogs rey ruby
```

Core fields present on all 111 entries:

| field | type | stats / meaning |
|---|---|---|
| `safe_range` | number (90 float, 21 int) | px at 1920×1080 reference; min 0, max 393, mean 241.1, median 301 |
| `attack_range` | number (91 float, 20 int) | min 128, max 999, mean 459.1, median 512 |
| `super_range` | int | min 0, max 2560, mean 444.7, median 469 |
| `super_type` | string | `damage` 44, `other` 21, `charge` 20, `spawnable` 14, `other_target` 11, `dash` 1 |
| `ignore_walls_for_attacks` | bool | true ×19 |
| `ignore_walls_for_supers` | bool | true ×77 |
| `hold_attack` | int | 0 ×109; 3 for `hank` and `angelo` |

Optional fields (newer/experimental entries):
* `actual_name` (8): `elprimo`→"El Primo", `8bit`→"8-Bit", `mrp`→"Mr. P", `rt`→"R-T",
  `larrylawrie`→"Larry & Lawrie", `jaeyong`→"Jae-Yong", `starrnova`→"Starr Nova",
  `thunderfrogs`→"Thunder Frogs".
* `rarity` (6: wendy/cosmo/vince/rey/ruby = "Mythic", thunderfrogs = "Legendary"),
  `speed` (6, px), `attack_projectile_radius` (6), `attack_projectile_speed` (6),
  `super_projectile_radius` (6, null for thunderfrogs), `super_projectile_speed` (6, null
  for thunderfrogs) — present on `wendy`, `cosmo`, `vince`, `thunderfrogs`, `rey`, `ruby`.

**Purpose / consumer**: loaded once in `C0613h5` (`BotEngine`) constructor from
`assets/brawlers_info.json` into static `Y1.b` (`JSONObject`), with default
`Y1.a = X1(301, 490, 490, "damage", false, true, 0)` (Shelly). When the OCR sees a brawler
name, `C0613h5` looks it up by `name.toLowerCase()` then by normalized key
(`replaceAll("[^a-z0-9]","")`), builds `X1(safe_range, attack_range, super_range,
super_type, ignore_walls_attacks, ignore_walls_supers, hold_attack)` and scales ranges by
`frameWidth / 1920.0f`. `C1285v8.a(X1)` classifies play style: `LOBS` if
ignore_walls_for_attacks, `ASSASSIN` if attack≤256, `TANK` if safe==0 && attack≤350,
`SNIPER` if ≥600, else `RANGED`; aiming/movement logic uses the ranges and wall flags.

### 2.2 `brawl_ball_maps.json` (88 maps)

JSON object: map name → array of **33 row strings × 21 chars** (693 tiles per map; 60,984
tiles total; every map is exactly 33×21). Names are display names, e.g. "Back Pocket",
"Backnet Bonanza", "Pool Party", "Center Field", ... (88 sorted names in the file).
Tile histogram over all maps:

| char | count | inferred meaning (Brawl Stars map grid) |
|---|---:|---|
| `.` | 36,656 | floor / empty |
| `#` | 9,814 | wall / obstacle |
| `B` | 7,400 | bush |
| `W` | 5,898 | water |
| `S` | 248 | spawn points (3 per map in most maps) |
| `X` | 240 | special marker (3 per map in 80 maps) |
| `E` | 240 | enemy spawn marker (3 per map in 80 maps) |
| `O` | 240 | objective/goal marker (3 per map in 80 maps) |
| `~` | 104 | special tile (2 maps: Pool Party, Puddle Splash) |
| `*` | 54 | centre/ball spawn (54 maps) |
| `1`, `6`, `5` | 44 / 6 / 6 | numeric special tile codes (5 maps: Extra Bouncy, Full Tilt, High Score, Make it Bounce, Ping Pong) |
| `L` | 34 | special tile (34 maps) |

**Usage**: no string `brawl_ball_maps` exists in any of the 7 dex files and no code opens
it — it is bundled but currently unused by the app (likely a planned Brawl Ball map
recognition dataset). Preserve it under `assets/` for the rebuild.

### 2.3 `license.txt`

UTF-8 with BOM, 1,318 bytes. Title: `Mecha AI Free (DEV build) — third-party components /
Сторонние компоненты`. Lists:
* Shizuku API (`dev.rikka.shizuku:api`, `:provider`) — Apache 2.0, RikkaApps.
* ONNX Runtime (Microsoft) — MIT.
* ML Kit Text Recognition (Google) — Apache 2.0.
* `Battle model best(3).onnx trained with Ultralytics YOLOv8 — AGPL-3.0`.
* Footer: "NOTE: this license.txt is packaged in the DEV/debug APK only."
It is informational; no code reads it. `MainActivity`/manifest carry creator metadata
`tg @mechabrawl_ai`.

### 2.4 `ui/icons_brawlers/` — 112 icons (9,558,338 bytes total)

* **Actual formats**: 104 WebP, 7 PNG, 1 JPEG — **extensions are mostly wrong**:
  100 files named `.png`, 11 `.webp`, 1 `.jpg`; 93 of the `.png` files are WebP, only
  7 are real PNG (`Brawl_Buzz.png`, `Brawl_Charlie.png`, `Brawl_Kenji.png`,
  `Brawl_Larry_&_Lawrie.png`, `Brawl_Moe.png`, `Brawl_Najia.png`, `Chromatic_Fang.png`),
  and `cosmo.jpg` is real JPEG. `cosmo.png` is actually WebP (1024×1024). `BitmapFactory`
  sniffs content so it works, but keep that in mind when processing them.
* **Dimensions**: 105 non-square, 7 square (Portrait_Brock_New 313×313, Portrait_Colt
  800×800, Portrait_Lola 216×216, berry 400×400, cosmo.png 1024×1024, rey 170×170,
  ruby 170×170); 68 distinct sizes; most common 555×401 (×32), 2400×1602 (×4), 600×400 (×4);
  widths 170..2794, heights 154..1602; per-file 4.7 KB..732 KB (median 60 KB).
* **Naming variants**:
  * `Brawl_<Name>.png` — 62 files (e.g. `Brawl_Alli.png`, `Brawl_Amber.png`, `Brawl_Larry_&_Lawrie.png`)
  * `BS-Brawler-Nori.png` — 1
  * lowercase simple names — 48 files such as `shelly.png`, `angelo.png`, `berry.webp`,
    `doug.png`, `elprimo.png`, `hank.png`, `lou.png`, `meg.png`, `ruffs.webp`,
    `sirius.webp`, `vince.png`, `thunderfrogs.png`, `rey.png`, `ruby.png`, ...
  * rarity prefixes — `Epic_*`, `Legendary_*`, `Mythic_*`, `Super_Rare_*`, `Chromatic_*`
    (e.g. `Epic_Bea.png`, `Legendary_Chester.png`, `Super_Rare_8Bit.png`, `Chromatic_Fang.png`)
  * `Portrait_*` — `Portrait_Brock_New.webp`, `Portrait_Colt.webp`, `Portrait_Lola.webp`,
    `Ollie_Portrait.webp`
  * duplicates/aliases/typos: `collete.png` (for colette), `starr_nova.webp`,
    `cosmo.jpg` + `cosmo.png`, `r_t` handled by alias list.
* **How the app resolves icons** (`AbstractC0678ib.c(context, brawler)`): lists
  `ui/icons_brawlers`, normalizes each filename with
  `toLowerCase().replaceAll("[^a-z0-9]","")`, normalizes the brawler name the same way,
  and picks the first icon whose normalized name *contains* an alias candidate. Alias table:
  `bo`→`epicbo`; `larrylawrie`→itself; `starrnova`→itself; `glowbert`/`glowy`→`glowbert`/`glowy`;
  `wendy`, `nori`→itself; `rt`→`brawlrt`/`rtskindefault`/`r_t`/`rt`; `8bit`,`elprimo`,`mrp`→themselves;
  `colette`→`colette`/`collete`; `najia`→`najia`. Verified: all **111/111** brawler keys find
  an icon; one icon (`cosmo.png`, superseded by `cosmo.jpg` in alphabetical order) is unused.
* **`ui/font/Nougat-ExtraBlack.ttf`** — 27,704-byte display typeface loaded by
  `AbstractC0678ib.e` for overlay/title text.
* `mlkit-google-ocr-models/` — bundled ML Kit OCR TFLite models (leave untouched).
* `dexopt/baseline.prof` + `.profm` — baseline profiles (leave or drop safely).

## 3. Preprocessing reference (from code)

Let `W,H` be the frame size; the capture pipeline uses `ImageReader.newInstance(w, h, 1, 2)`
— format `1` is **RGBA_8888** (`pixelStride = 4`, `rowStride = w*4` typically), so bytes
`0,1,2` of each pixel are R,G,B. The preprocessors reproduce this exact mapping:

```
# YoloDetector / BushDetector / Hybrid (letterbox to S×S, S=320 or 256/320)
scale = min(S / W, S / H)
rw = max(1, (int)(W * scale + 0.5f));  rh = max(1, (int)(H * scale + 0.5f))
padX = (S - rw) / 2;                   padY = (S - rh) / 2
fill all 3*S*S floats with 0.44705883f          # 114/255
for y in [padY, padY+rh):
  sy = clamp((int)(((y-padY)+0.5f) * (1/scale)), 0, H-1)   # native uses invScale multiply
  for x in [padX, padX+rw):
    sx = clamp((int)(((x-padX)+0.5f) * (1/scale)), 0, W-1)
    idx = offset + sy*rowStride + sx*pixelStride
    if idx+2 >= capacity: leave gray
    else:
      out[0*S*S + y*S + x] = (src[idx]   & 255) * (1.0f/255.0f)   # native; fallback uses /255.0f
      out[1*S*S + y*S + x] = (src[idx+1] & 255) * (1.0f/255.0f)
      out[2*S*S + y*S + x] = (src[idx+2] & 255) * (1.0f/255.0f)

# Hybrid 160×256: first letterbox 256×256, then copy rows 48..207 (center band):
for c in 0..2: dst[c*160*256 .. ] = src256[c*256*256 + 48*256 .. + 160*256]

# Segment 192×320: letterbox 320×320, then copy rows 64..255 (center 192 rows) per channel;
# portrait / buffer.position()!=0 uses direct 320×192 letterbox with padY=(192-rh)/2.
```
No mean/std normalisation, no BGR swap. Native version details and bit-exact Java helper:
see `docs/NATIVE_SHIELD.md` §6 and `work/native/NativeShieldRemoved.java`.

## 4. Retraining / exporting and plugging back

Clean build loads plain ONNX from `assets/models/<name>.onnx`; no encryption needed.
`tools/protect_assets.py` re-encrypts the same five files into `assets/protected/`
(`m1/v0/v1/v2/data.bin`, original formats) if the optional protection layer
(`ProtectionConfig.ENABLED = true`) is ever enabled. **Note:** the earlier draft of
`protect_assets.py` and `MechaAI/.../protection/AssetCrypto.java` carried transcription
typos from `BRIEFING.md` in the three `vX9` AES keys; `tools/protect_assets.py` is fixed
in this workspace (see §5). Use the corrected keys below.

### 4.1 Ultralytics YOLO models (main, bush, hybrid v1)

Class order is fixed by the decoders:
* main_yolo: `names: {0: Player, 1: Teammate, 2: Enemy, 3: wall}` (case matters only as a
  label; order matters).
* bush: single class `bushes` (index 0).
* hybrid v1/v2: same 4-class order as main_yolo.

```python
# train (Ultralytics YOLOv8n; any YOLOv8 detect checkpoint works)
from ultralytics import YOLO
m = YOLO("yolov8n.pt")
m.train(data="dataset.yaml", imgsz=320, epochs=100, batch=16, project="runs")

# export main_yolo.onnx: input [1,3,320,320] -> output0 [1,8,2100]
m = YOLO("runs/detect/train/weights/best.pt")
m.export(format="onnx", imgsz=320, opset=18, simplify=True, dynamic=False, nms=False, half=False)

# export bush.onnx: input [1,3,320,320] -> output0 [1,5,2100]
# (train with 1 class "bushes"; same export args, opset 12 or 18 both work in ORT)

# export hybrid_v1.onnx: input [1,3,160,256] -> output0 [1,8,840]
m.export(format="onnx", imgsz=(160, 256), opset=18, simplify=True, dynamic=False, nms=False, half=False)
```
After export check `images` is the input name and shapes match the table in §1. Do **not**
use `nms=True`/`end2end=True` — the Java decoders expect raw `[1, C, A]` output with
box + class channels. The OCR/metadata props are optional; ORT only needs the graph.
Copy the file to `MechaAI/app/src/main/assets/models/` under the final name (`main_yolo.onnx`,
`bush.onnx`, `hybrid_v1.onnx`).

### 4.2 `hybrid_v2.onnx` (INT8 QDQ quantized v1)

```python
from onnxruntime.quantization import quantize_dynamic, QuantFormat, QuantType
quantize_dynamic(
    model_input="hybrid_v1.onnx",
    model_output="hybrid_v2.onnx",
    weight_type=QuantType.QInt8,
    quant_format=QuantFormat.QDQ,
    per_channel=True,
    op_types_to_quantize=["Conv", "MatMul"],
)
```
Expected result: ~3.4 MB, 606 nodes with `QuantizeLinear`/`DequantizeLinear`, float32 I/O
`images [1,3,160,256]` → `output0 [1,8,840]`. The Java `Hybrid` selector treats v2 as a
faster alternative and only chooses it if its median time is < 93% of v1, so a slower
quantized export is harmless (v1 stays selected). Verify with `python3 tools/inspect_onnx.py`.

### 4.3 `segment.onnx` (custom architecture)

The network is a small custom multi-head CNN (`/det`, `/deep`, `/mix` blocks, 17 Conv, 4
output planes), not an Ultralytics export; retraining means reconstructing/reusing that
architecture in PyTorch and matching the output semantics:

```python
import torch
# model: input (1,3,192,320) -> (objects (1,10,24,40), terrain (1,4,48,80))
torch.onnx.export(
    model, torch.randn(1, 3, 192, 320), "segment.onnx",
    input_names=["rgb"], output_names=["objects", "terrain"],
    opset_version=17, do_constant_folding=True, dynamic_axes=None,
)
# optional INT8 QDQ quantisation (static with calibration frames or dynamic)
```
Channel definitions in §1.4 are the contract with `zQ5.d`/`zQ1`: 10 object channels
(4 logits, dx/dy, log w/h, gaze dx/dy) and 4 terrain channels (bg/wall/bush/passable wall).
If you only want to swap weights, keep exactly the same graph input/output names/shapes.
Verify with `inspect_onnx.py` and an ORT Android run; copy to `assets/models/segment.onnx`.

### 4.4 Optional protection re-encryption

If building with the original protection layer enabled:
```sh
python3 tools/protect_assets.py     # needs plain models in MechaAI/app/src/main/assets/models/,
                                    # writes assets/protected/{m1,v0,v1,v2,data}.bin
# then set ProtectionConfig.ENABLED = true (MechaAI/.../protection/ProtectionConfig.java)
```
The clean default (`ProtectionConfig.ENABLED = false`) uses the plain models directly and
needs no native library or signature match.

## 5. Decryption keys and corrections (reference)

Original APK asset encryption (confirmed by decrypting the APK successfully):
* `m1.bin`: 4-byte header `de ad be ef` + repeating-32-byte XOR, effective key
  `5ae317c9428b6fd12e9408b673fa3561a93f71c258e40b962df7641ab3804cd5`
  (= `KeyA ^ KeyB`, `KeyA=1fa2773b…2a9751c0`, `KeyB=454160f2…99171d15`).
* `v0.bin`: AES-256-GCM, IV 12 B prefix, tag 16 B suffix, AAD `b"\x00"`, key = `vX9.a(0)`:
  `2c161f2607d62d0f7b9570fecf0ba74d5919a9091c47e01e3ab64fa1a27fe09a`
* `v1.bin`: AES-256-GCM, AAD `b"\x01"`, key = `vX9.a(1)`:
  `25a7b4a49ed6cf1772dd3bf0d84363ae164ddfc86725bfdcd4f227710dee1e80`
* `v2.bin`: AES-256-GCM, AAD `b"\x02"`, key = `vX9.a(2)`:
  `11c66e2b43be9726c5d4b3a1b6eaecfae26f2182a4e1fe7a0d11b2a28ed681a3`
* `data.bin`: AES-256-GCM, no AAD, key = `zQb`:
  `1993e430f9be3d245768bca64b49e346d8500384b90ec7cf34f7b6ae223070e5`

The hex strings for `vX9[0..2]` in `BRIEFING.md` have single-nibble transcription
errors (vX9[0] byte 18, vX9[1] byte 23, vX9[2] bytes 6/15/19) and fail GCM tag
verification. The values above come from the signed `byte[]` literals in `vX9.java`
and are what `tools/decrypt_assets.py` and the fixed `tools/protect_assets.py` use.
`decryption_manifest.json` in `work/assets/models/` records SHA-256 of both encrypted
and plaintext files.
