# Data Provenance Policy & Dataset Registry

**Project:** Takvimi për Shqiptarët  
**Phase:** P3 — Independent Prayer Engine, Asset Provenance & Licensing Audit  
**Classification System:**
- `INDEPENDENT_ASTRONOMICAL_CALCULATION`
- `ORIGINAL_PROJECT_DATA`
- `LICENSED_THIRD_PARTY_DATA`
- `USER_PROVIDED_DATA`
- `SYNTHETIC_TEST_DATA`
- `UNVERIFIED_LEGACY_DATA`

---

## 1. Dataset Classification & Inventory

| File Path | Purpose | Origin / Generation | License | Provenance Classification | Production Role | Action |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `app/src/main/assets/datasets/*/prayers_2026.json` | Annual pre-computed timetable for legacy fallback | Scraped / generated from historical timetables and offline MWL scripts | Unverified origin | `SYNTHETIC_TEST_DATA` / `UNVERIFIED_LEGACY_DATA` | **RETIRED FROM PRODUCTION PIPELINE**. Never used as source of truth. | Isolate to test fixtures; runtime engine computes dynamically. |
| `app/src/main/assets/datasets/index.json` | Registry of supported municipalities, coordinates, timezones | Authored for Takvimi based on official municipality geographic coordinates | Project Proprietary / Open Data | `ORIGINAL_PROJECT_DATA` | Active (provides city coordinates for astronomical calculations) | Keep & verify coordinates against official survey data. |
| `app/src/main/assets/datasets/*/metadata.json` | Municipal metadata (lat, lon, timezone, profile) | Curated project metadata | Project Proprietary | `ORIGINAL_PROJECT_DATA` | Active (metadata resolution) | Keep. |
| `app/src/main/assets/datasets/*/manifest.json` | Manifest of city datasets | Project build script output | Project Proprietary | `ORIGINAL_PROJECT_DATA` | Informational | Keep. |
| `app/src/main/assets/datasets/*/qibla.json` | Qibla azimuth calculation for city center | Computed via Great Circle formula to Kaaba (21.4225° N, 39.8262° E) | Mathematical derivation | `INDEPENDENT_ASTRONOMICAL_CALCULATION` | Active (Compass calibration) | Keep. |
| `app/src/main/assets/2026.json` | Gregorian-Hijri calendar mapping & astronomical moon phases | Mathematical lunar phase computation and Hijri calendar tabular algorithm | Public Domain / Original Project derivation | `ORIGINAL_PROJECT_DATA` | Active (Calendar navigation) | Keep. |
| `app/src/main/assets/daily_content.json` | Daily inspirational verses, hadiths, reminders | Curated religious literature with Albanian translation | Public Domain / Original compilation | `ORIGINAL_PROJECT_DATA` | Active (Daily view) | Keep. |
| `app/src/main/assets/dhikr.json` | Tasbih counter categories and authentic adhkar | Authentic Sunnah supplications with Albanian phonetic transliterations and translations | Public Domain / Authentic Sunnah | `ORIGINAL_PROJECT_DATA` | Active (Dhikr counter) | Keep. |
| `app/src/main/assets/duas.json` | Collection of authentic Quranic and Prophetic supplications | Authentic Islamic religious texts | Public Domain | `ORIGINAL_PROJECT_DATA` | Active (Duas screen) | Keep. |
| `app/src/main/assets/events_definitions.json` | Islamic holidays definitions (Bajram, Laylat al-Qadr, Mawlid, etc.) | Standard Islamic calendar milestones | Public Domain | `ORIGINAL_PROJECT_DATA` | Active (Calendar markers) | Keep. |
| `app/src/main/assets/hadithe.json` | 40 Hadiths of Imam Nawawi & Riyad as-Salihin selections in Albanian | Classical Hadith compilations | Public Domain | `ORIGINAL_PROJECT_DATA` | Active (Hadith reader) | Keep. |
| `app/src/main/assets/osm/*` | Points of interest, mosques, halal places | OpenStreetMap project exports | ODbL 1.0 (© OpenStreetMap contributors) | `LICENSED_THIRD_PARTY_DATA` | Active (Mosque locator) | Keep with ODbL attribution. |
| `app/src/main/assets/mosques/*` | GeoJSON & JSON mosque directories for Balkan countries | Processed from OSM overpass queries | ODbL 1.0 | `LICENSED_THIRD_PARTY_DATA` | Active (Nearby mosques) | Keep with ODbL attribution. |
| `app/src/main/assets/quran/*` | Complete Arabic Quran, Albanian translations, Tafsir & word-by-word | Tanzil.net verified Uthmani script; classical Albanian translations (Sherif Ahmeti / Feti Mehdiu) | Public Domain / Permission granted for religious study | `LICENSED_THIRD_PARTY_DATA` / `ORIGINAL_PROJECT_DATA` | Active (Quran reader) | Keep with source attribution. |
| `app/src/main/assets/library/*` | Comprehensive Islamic educational library (Aqidah, Fiqh, Prophets) | Original educational Albanian texts written for the application | Project Copyright | `ORIGINAL_PROJECT_DATA` | Active (Library screen) | Keep. |
| `app/src/main/assets/timezone/timezone_boundaries.tzbin` | Offline IANA timezone boundary index used to resolve live GPS coordinates | timezone-boundary-builder 2026f (land zones), simplified offline (Douglas–Peucker ε = 0.002) | ODbL 1.0 (data); MIT (generator tooling) | `LICENSED_THIRD_PARTY_DATA` | Active (live-location timezone resolution) | Keep with attribution in `app/src/main/assets/timezone/NOTICE.txt`. |

---

## 2. Policy on Prayer Timetable Datasets

1. **No External Table as Ground Truth:**
   The application strictly refrains from scraping, downloading, or mirroring institutional annual prayer timetables as its runtime source of truth.
2. **Dynamic Astronomical Generation:**
   All prayer times displayed to the user (`imsak`, `fajr`, `sunrise`, `dhuhr`, `asr`, `maghrib`, `isha`) are generated dynamically by `AstronomicalPrayerProvider` based on:
   - Latitude and Longitude of the user's location or selected municipality
   - Precise Date and local TimeZone (with automatic Daylight Saving Time handling)
   - Configured or selected `PrayerCalculationProfile` (e.g., Muslim World League, Regional Reference, Shafi/Hanafi Asr)
3. **Legacy Datasets:**
   Packaged `prayers_2026.json` files are classified as `SYNTHETIC_TEST_DATA`. They are isolated from the production calculation flow and must never be quietly substituted for mathematical calculations.

---

## 3. Quran Content Provenance (QUL)

The application incorporates Quranic content from the Quranic Universal Library (QUL) and other sources.

| Resource | Source | Provenance Classification | License Status | Attribution |
|---|---|---|---|---|
| Uthmani Arabic Quran text (word-by-word) | QUL | LICENSED_THIRD_PARTY_DATA | Owner-confirmed permitted (OWNER.DECISION.RELIGIOUS.QUL.01) | Required — pending implementation |
| Quran metadata (surah, ayah, juz, hizb, rub, sajda) | QUL | LICENSED_THIRD_PARTY_DATA | Owner-confirmed permitted | Required — pending implementation |
| Word morphology and root data | QUL | LICENSED_THIRD_PARTY_DATA | Owner-confirmed permitted | Required — pending implementation |
| Quranic audio recitation segments | QUL | LICENSED_THIRD_PARTY_DATA | Owner-confirmed permitted | Required — pending implementation |
| Albanian translations (Hasan Efendi Nahi, Sherif Ahmeti) | Various | LICENSED_THIRD_PARTY_DATA / ORIGINAL_PROJECT_DATA | Owner-confirmed permitted (QUL) | Required — pending implementation |
| Tafsir (As-Saadi Albanian) | Tafsir Center | LICENSED_THIRD_PARTY_DATA | UNCONFIRMED (separate from QUL) | TBD |
| Word-by-word Quran (existing) | Tanzil.net (Uthmani script) | LICENSED_THIRD_PARTY_DATA | Permission granted for religious study | Keep with source attribution |
| Quran Reader Arabic text (details.json) | Existing assets | ORIGINAL_PROJECT_DATA / LICENSED_THIRD_PARTY_DATA | Pre-existing | Keep with source attribution |

### Policy

1. **QUL resources:** Owner-confirmed as permitted for use and redistribution, subject to attribution (OWNER.DECISION.RELIGIOUS.QUL.01, 2026-12-26). This is an owner-provided confirmation, not an independent legal audit. Resource-specific license verification has not been performed.

2. **Attribution:** Mandatory at the relevant point of use in the application and in third-party notices. Specific attribution text must be established from the actual resource inventory and license evidence.

3. **Unreviewed religious content:** Content without completed qualified review must retain NOT_VERIFIED status. The application must not claim scholarly certification or religious approval for unreviewed content.

4. **Tafsir content:** The As-Saadi Albanian Tafsir is from a separate source (Tafsir Center) and is NOT covered by the QUL owner decision. Its licensing status remains UNCONFIRMED.

5. **Historical audit:** QUL.LIC.01 (2026-12-13) recorded UNCONFIRMED - NOT CLEARED FOR REDISTRIBUTION. The owner decision (2026-12-26) supersedes this for release-gating purposes. Historical findings remain accurate as records of the state at the time of audit.

6. **Translation provenance (PROVENANCE_UNRESOLVED):** The current asset-loading path references `Quran/al-hasan-efendi-inline-footnotes Kurani.json` (Hasan Efendi Nahi), while historical documentation references "Sherif Ahmeti / Feti Mehdiu." This discrepancy remains unresolved. The asset filename alone does not establish definitive authorship, licensing, or redistribution rights. The source must not be presented as independently verified until provenance evidence is obtained.
