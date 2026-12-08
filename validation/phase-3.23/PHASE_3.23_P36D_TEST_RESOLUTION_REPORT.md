# Phase 3.23 — P36D Test Resolution & Full Suite Validation Report

Date: 2026-12-03
Scope: resolve the pre-existing `P36DLocationTransitionTest` hang and obtain a complete,
authoritative `testDebugUnitTest` result. Test correctness, timezone provenance semantics, and
regression validation. No prayer formula, methodology, location schema, or unrelated feature change.

Classification legend: **VERIFIED BY AUTOMATED TEST** · **VERIFIED ON PHYSICAL DEVICE** ·
**NOT TESTED** · **BLOCKED**.

---

## 1. Reproduced Root Cause

### Reproduction command
```
JAVA_HOME=/usr/lib/jvm/java-21-openjdk ANDROID_HOME=/home/alb/Android/Sdk \
  bash ./gradlew --offline testDebugUnitTest \
  --tests "com.example.data.repository.P36DLocationTransitionTest.a failed resolution keeps the previous zone instead of guessing" \
  --console=plain
```

### Observed result
The task never completed. Thread dump (captured at ~55 s, saved to
`/tmp/opencode/p323-threaddump.txt`) showed the Robolectric "SDK 36 Main Thread" parked in
`BlockingCoroutine.joinBlocking` at `P36DLocationTransitionTest.kt:148`, i.e. the `runBlocking`
wrapping the unbounded wait:
```
val settings = repository.locationSettings.first { it.timezone == "Europe/London" }
```
StateFlow collector state: the repository is **scope-less** (no collector owner), so
`locationSettings` is a `MutableStateFlow` updated only by explicit `refreshSettings()`. After the
second (null-timezone) write, the persisted override was **removed**, and the re-read applied
`defaultTimezoneFor("gb")`.

### Actual persisted timezone and source
Raw DataStore after the second write: `TIMEZONE` removed (absent), `TIMEZONE_SOURCE` removed (absent).
Effective value surfaced by `preferencesFlow`: `Europe/Belgrade` (the global fallback, because
`"gb"` was absent from `DEFAULT_TIMEZONE_BY_COUNTRY`).

### Expected vs actual emitted values
- Expected by the test: `Europe/London` (preserved previous zone).
- Actual emitted: `Europe/Belgrade` (country/global fallback).
- The unbounded `.first { it.timezone == "Europe/London" }` therefore never matched → infinite wait.

The previously documented diagnosis (Phase 3.20 §7) was confirmed against the current code, with the
additional finding that the country-to-timezone default map lacked an entry for `gb`.

---

## 2. Final Timezone Semantics & Rationale

Answers to the six semantic questions:

1. **Does a null-timezone update mean preserve the last valid timezone?**  
   Yes, **when the location (coordinates + country) is unchanged**. A failed resolution at the same
   position must not discard a zone that is still valid for that position.
2. **Does it mean explicitly remove the timezone override?**  
   No. Null means "no new resolution available", not "delete". Removal is reserved for a **changed**
   location whose previous zone was GPS-derived (stale-zone protection).
3. **Does behavior differ between live GPS fixes and mode-only preference updates?**  
   Yes. A live (AUTO) null-tz write is a failed resolution at (possibly new) coordinates. A
   mode-only write (`setUseGPS`) carries the current resolved zone explicitly and never enters the
   null branch, so it always preserves.
4. **Should timezone provenance be retained when coordinates and region are unchanged?**  
   Yes. The last GPS-resolved (or manual) zone and its source survive a failed resolution at the same
   place.
5. **What should happen when country and timezone are inconsistent?**  
   The resolved/manual override is a fact about coordinates and is kept; the country default is used
   only when no override exists. No auto-correction from country alone is performed (multi-tz
   countries are never guessed).
6. **Is `Europe/Belgrade` a legitimate fallback for `gb`?**  
   No. The United Kingdom is a single civil-timezone country (`Europe/London`). `Europe/Belgrade` is
   the **global configuration fallback** for unknown/multi-timezone countries only. `gb` now maps to
   `Europe/London` in both `TimezoneDefaults` and `CanonicalPrayerContext.defaultZoneForCountry`, so
   the two stay coherent (required by `TimezoneDefaultsTest.defaultsAgreeWithTheCanonicalContextResolution`).

**Final contract (preserving the distinction GPS-resolved / manually selected / country default /
global fallback):**

- A live write with an explicit valid zone persists it with source `AUTO`.
- A live write with `timezone=null` **preserves** the stored zone+source when coordinates and country
  are unchanged; when the location changed and the previous source was GPS-derived, it removes the
  stale override (falling back to the country/global default). A manually selected zone (source
  `MANUAL`) is **always** preserved.
- A manual write with `timezone=null` never removes an existing override.
- Mode-only writes carry the current zone explicitly.
- Country/global defaults apply only when no override exists; country defaults are used only for
  single-civil-timezone countries; otherwise the global fallback.
- Coordinate-based resolution (`BundledTimezoneResolver`) remains the authoritative GPS path.

This is the smallest change consistent with the established product contract; no frozen schema
migration or product decision beyond the `gb` default mapping was required.

---

## 3. Files Changed

| File | Change |
|---|---|
| `data/preferences/LocationPreferencesManager.kt` | null-tz live branch now compares against the **previously persisted** country/lat/lng (captured before overwrite) and preserves the zone+source when the location is unchanged; removes only stale GPS-derived zones on a changed location. |
| `data/preferences/TimezoneDefaults.kt` | Added `"gb" to "Europe/London"` (single-civil-zone country; was incorrectly falling to the global Belgrade fallback). |
| `engine/CanonicalPrayerContext.kt` | `defaultZoneForCountry`: added `"gb" -> "Europe/London"` for coherence with `TimezoneDefaults`. |
| `test/…/P36DLocationTransitionTest.kt` | Hanging method rewritten with a **bounded** `withTimeout(5_000)` wait, provenance assertions on raw `TIMEZONE`/`TIMEZONE_SOURCE` (GPS `AUTO` retained, not removed/re-defaulted), and an explicit `LocationPreferencesManager`/`TimezoneSource` capture. The other unbounded wait in the same class was also bounded. |
| `test/…/TimezoneProvenanceRegressionTest.kt` (new) | 12 regression tests (see §4). |
| `test/…/SupporterOnboardingUnitTest.kt` | `runBlocking` → `runBlocking(Dispatchers.IO)` to avoid a main-thread DataStore deadlock in the full suite. |
| `test/…/SupporterBillingLifecycleUnitTest.kt` | `test16` `runBlocking` → `runBlocking(Dispatchers.IO)` (same deadlock). |

No prayer formula, methodology, location schema key, or unrelated feature was modified.

---

## 4. Test Fixture Changes & Regression Coverage

Focused P36D result: **4 tests, 0 failures, 0 errors, 0 skipped** (completed in 6.755 s; previously
hung indefinitely).

New `TimezoneProvenanceRegressionTest` (12 tests), all green:
- null-tz live write preserves the zone when coordinates are unchanged (GPS provenance `AUTO` retained)
- null-tz live write removes a stale zone when coordinates change (source removed; country default applied, valid IANA)
- null-tz live write preserves a manually selected zone regardless of coordinates (`MANUAL` provenance)
- explicit timezone replacement overwrites zone + source
- mode-only write preserves the resolved zone + provenance
- country fallback: `gb → Europe/London`, `us/""/null → Europe/Belgrade`
- GPS provenance recorded for a live write with a resolved zone
- manual preference preservation survives a null-tz live write at the same place
- scoped vs scope-less repositories converge on the persisted zone
- cold start reloads persisted zone + source from DataStore
- null-tz live write at unchanged coordinates leaves a valid IANA zone

Existing timezone coverage retained and green: `LiveLocationTimezoneTest` (8), `TimezoneDefaultsTest`,
`P36DLocationTransitionTest` (4), `LocationInitializationRecoveryTest` (17).

---

## 5. Focused Results

| Suite | tests | failures | errors | skipped |
|---|---|---|---|---|
| `P36DLocationTransitionTest` | 4 | 0 | 0 | 0 |
| `TimezoneProvenanceRegressionTest` | 12 | 0 | 0 | 0 |
| `LiveLocationTimezoneTest` | 8 | 0 | 0 | 0 |
| `LocationInitializationRecoveryTest` | 17 | 0 | 0 | 0 |
| `LocationInitializationStateTest` | 4 | 0 | 0 | 0 |

---

## 6. Full-Suite Result

**Command:**
```
JAVA_HOME=/usr/lib/jvm/java-21-openjdk ANDROID_HOME=/home/alb/Android/Sdk \
  bash ./gradlew --offline --rerun-tasks testDebugUnitTest --console=plain
```

**Result: BUILD SUCCESSFUL** (32 tasks executed).

**Exact counts: 75 test classes, 501 tests, 0 failures, 0 errors, 0 skipped.**

This is the first complete, authoritative full-suite result for the project; the previously blocking
hangs (P36D unbounded wait; SupporterOnboarding DataStore main-thread deadlock) are both resolved.

---

## 7. Build Result

`bash ./gradlew --offline assembleDebug` → **BUILD SUCCESSFUL**.

---

## 8. Persistence Compatibility

- Frozen `location_settings` schema unchanged (same 11 keys, same store name, no migration).
- `prayer_settings` schema unchanged (3 keys).
- No new keys added to existing stores; provenance still uses the existing `TIMEZONE` /
  `TIMEZONE_SOURCE` keys. The `gb` default change only affects the in-memory country-default map,
  not any persisted key.
- A previously persisted GPS-resolved zone for `gb` is now preserved instead of being dropped to a
  Belgrade fallback; raw persisted tz/source remain valid IANA + `AUTO`.

---

## 9. Protected-Boundary Confirmation

- No prayer formula, angle, methodology, Asr/Imsak/high-latitude algorithm change.
- No Qibla / compass / calibration algorithm change.
- No regional profile methodology change.
- No frozen schema change (no new/removed/renamed keys, no migration).
- No Phase 3.22 behavior change beyond the two DataStore test-fixture dispatcher adjustments.
- No unauthorized dataset or licensing change.

---

## 10. Remaining Limitations

- `gb` coordinate resolution still relies on `BundledTimezoneResolver` for the authoritative zone; the
  country default (`Europe/London`) applies only when no override exists.
- Multi-timezone countries (e.g. `us`) intentionally fall back to the global `Europe/Belgrade` default;
  coordinate-based resolution remains required for an accurate zone.
- The Phase 3.20 `setUseGPS` mode-only path carries the current zone explicitly; a future caller
  requesting a true mode-only null-tz write would still preserve (per the new contract).
- No device validation was performed this phase (test/build focus only).

**Outcome:** the P36D hang is resolved with a bounded, provenance-verified assertion; the full suite
completes successfully (75 classes / 501 tests / 0 failures); no protected boundary was crossed.