# MechaAI tools

Small standalone helpers shipped with the reconstructed project:

| Script | Purpose |
|---|---|
| `decrypt_assets.py` | Decrypt the original APK assets back to plain ONNX (`m1.bin` XOR KeyA^KeyB; `v0/v1/v2.bin` and `data.bin` AES-GCM with the original keys; verifies SHA-256) |
| `inspect_onnx.py` | Pure-Python ONNX parser (no `onnx` package required): prints inputs/outputs/shapes/ops/metadata for every model |
| `protect_assets.py` | Re-encrypt `assets/models/*.onnx` into the original `.bin` layout under `assets/protected/` (requires `cryptography`); m1 output is byte-identical to the original APK |
| `deobfuscation_map.json` | Full old-obfuscated → clean class name map (120 entries, 3 removed protection classes) |

The third-party jar rebuilder (`build_thirdparty_jar.sh`, `dex2jar/`, `relocate/Relocate.java`,
`thirdparty_excludes.txt`, `integrate.py`) lives in the outer reverse workspace
`~/mecha-reverse/tools/`; `app/libs/thirdparty.jar` is already built and checked in.

Model reports (JSON + markdown) are under `docs/models-report/`; cluster-by-cluster
deobfuscation reports are under `docs/reports/`.
