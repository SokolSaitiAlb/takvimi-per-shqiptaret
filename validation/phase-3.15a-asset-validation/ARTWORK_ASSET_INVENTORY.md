# Artwork Asset Inventory — Phase 3.15A Asset Validation

## Scope
Inventory of imported Kaaba Doors artwork.

## Findings
All five expected files were found in `~/Downloads` and copied to `validation/phase-3.15a-assets-inbox/`.

| File | SHA-256 | Dimensions | Format | Mode | Size |
|---|---|---|---|---|---|
| 01-entrance-background.png | 735dd89effa908367bcdf71aa3aa09630040330dcd6e42e7a1749a421ace3e4d | 941x1672 | PNG | RGB | 3009400 |
| 02-doors-closed.png | ca05ca21309b22f153723d0bd0c6a4049568a5c3f01279afc55ee6d83cb14ea3 | 941x1672 | PNG | RGB | 3046960 |
| 03-doors-half-open.png | 305e0c7c699f8f669be42ddd6cf83b08417fb05f3a52e771a6d9d472b48136c6 | 941x1672 | PNG | RGB | 2894845 |
| 04-doors-fully-open.png | c99748cfbe90754c148ed836d56af3a0aabe896a57bf334d1e05502cd97c1cb0 | 941x1672 | PNG | RGB | 2898110 |
| 05-transition-background.png | 4a38cb3f8ad7a3c363031f02fd7c4af04b7d830b7280fa922b49345906ea5e1c | 941x1672 | PNG | RGB | 2621568 |

All five files decode successfully. SHA-256 matches the source files in ~/Downloads.

## Conclusion
All five expected assets are available and technically valid. Aspect ratio is approximately 9:16 (941:1672). No transparency (RGB mode).