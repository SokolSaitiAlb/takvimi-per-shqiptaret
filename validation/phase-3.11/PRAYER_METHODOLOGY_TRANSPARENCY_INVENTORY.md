# Prayer Methodology Transparency Inventory — Phase 3.11

## Scope
Audit disclosure for all parameters.

## Findings
- Fajr angle: 18.0° hardcoded in Kosovo regional profile; not disclosed in UI.
- Isha angle: 16.5° hardcoded in Kosovo regional profile; not disclosed in UI.
- Asr madhab: configurable, displayed in settings and HomeScreen.
- High-latitude rule: configurable, displayed in settings.
- Imsak: fixed 10-minute offset; not disclosed.
- Sunrise: displayed as "Lindja e Diellit".
- Timezone: IANA identifiers used; not explicitly disclosed in UI.
- Coordinates: used internally; not disclosed.
- Rounding: HH:mm; not disclosed.

## Classification
- Fajr angle: HARDCODED, NOT DISCLOSED.
- Isha angle: HARDCODED, NOT DISCLOSED.
- Asr madhab: CONFIGURABLE BUT NOT DISCLOSED (displayed in settings, not in main UI).
- High-latitude rule: CONFIGURABLE BUT NOT DISCLOSED.
- Imsak offset: HARDCODED, NOT DISCLOSED.
- Sunrise: IMPLEMENTED AND DISCLOSED.
- Timezone: IMPLEMENTED BUT NOT DISCLOSED.
- Coordinates: IMPLEMENTED BUT NOT DISCLOSED.
- Rounding: IMPLEMENTED BUT NOT DISCLOSED.