#!/usr/bin/env python3
"""
Takvimi për Shqiptarët - Phase 2 Strict Dataset Integrity & Referential Validator
Performs exhaustive schema, referential integrity, astronomical bounds, and chronological
verification on offline prayer datasets. Generates build/VALIDATION_REPORT.json and returns
strict exit codes.
"""

import argparse
import json
import os
import re
import sys
import zoneinfo
from datetime import datetime, date, timedelta
from pathlib import Path
from typing import Dict, List, Any, Optional, Set, Tuple

TIME_REGEX = re.compile(r"^(0[0-9]|1[0-9]|2[0-3]):([0-5][0-9])$")
DATE_REGEX = re.compile(r"^\d{4}-(0[1-9]|1[0-2])-(0[1-9]|[12]\d|3[01])$")

VALID_SOURCE_CLASSIFICATIONS = {
    "ASTRONOMICAL_MWL",
    "ASTRONOMICAL_CALCULATION",
    "PARSED_PUBLISHED_TABLE",
    "OFFICIAL_DIANET",
    "OFFICIAL_BFI",
    "OFFICIAL_KMSH"
}


def time_to_minutes(time_str: str) -> int:
    h, m = map(int, time_str.split(":"))
    return h * 60 + m


def is_leap_year(year: int) -> bool:
    return (year % 4 == 0 and year % 100 != 0) or (year % 400 == 0)


def expected_days_in_year(year: int) -> int:
    return 366 if is_leap_year(year) else 365


def validate_single_city(
    datasets_dir: Path,
    city_summary: Dict[str, Any],
    expected_year: int
) -> Tuple[List[Dict[str, str]], List[Dict[str, str]]]:
    """
    Validates a single city directory against all 20 integrity rules.
    Returns (errors_list, warnings_list) where each entry has {city, file, field, reason}.
    """
    errors: List[Dict[str, str]] = []
    warnings: List[Dict[str, str]] = []

    city_id = str(city_summary.get("id", "")).strip()
    dataset_path = str(city_summary.get("datasetPath", city_id)).strip()
    city_dir = datasets_dir / dataset_path

    def add_err(file_name: str, field_name: str, reason_str: str):
        errors.append({
            "city": city_id,
            "file": file_name,
            "field": field_name,
            "reason": reason_str
        })

    def add_warn(file_name: str, field_name: str, reason_str: str):
        warnings.append({
            "city": city_id,
            "file": file_name,
            "field": field_name,
            "reason": reason_str
        })

    # Rule 4: City ID validity
    if not city_id or not re.match(r"^[a-z0-9_-]+$", city_id):
        add_err("index.json", "id", f"Invalid city ID format: '{city_id}'")

    # Rule 1 & 19: Directory existence
    if not city_dir.exists() or not city_dir.is_dir():
        add_err("index.json", "datasetPath", f"Directory for city does not exist at {city_dir}")
        return errors, warnings

    manifest_path = city_dir / "manifest.json"
    metadata_path = city_dir / "metadata.json"
    qibla_path = city_dir / "qibla.json"
    prayers_path = city_dir / f"prayers_{expected_year}.json"

    # Rule 1: Check required files existence
    for f_path, f_name in [
        (manifest_path, "manifest.json"),
        (metadata_path, "metadata.json"),
        (qibla_path, "qibla.json"),
        (prayers_path, f"prayers_{expected_year}.json")
    ]:
        if not f_path.exists() or not f_path.is_file():
            add_err(f_name, "file", f"Missing required file: {f_name}")

    if errors:
        return errors, warnings

    # Rule 2: JSON Syntax validation
    manifest_data: Dict[str, Any] = {}
    metadata_data: Dict[str, Any] = {}
    qibla_data: Dict[str, Any] = {}
    prayers_data: Dict[str, Any] = {}

    try:
        with open(manifest_path, "r", encoding="utf-8") as f:
            manifest_data = json.load(f)
    except Exception as e:
        add_err("manifest.json", "json", f"JSON parse error: {e}")

    try:
        with open(metadata_path, "r", encoding="utf-8") as f:
            metadata_data = json.load(f)
    except Exception as e:
        add_err("metadata.json", "json", f"JSON parse error: {e}")

    try:
        with open(qibla_path, "r", encoding="utf-8") as f:
            qibla_data = json.load(f)
    except Exception as e:
        add_err("qibla.json", "json", f"JSON parse error: {e}")

    try:
        with open(prayers_path, "r", encoding="utf-8") as f:
            prayers_data = json.load(f)
    except Exception as e:
        add_err(f"prayers_{expected_year}.json", "json", f"JSON parse error: {e}")

    if errors:
        return errors, warnings

    # --- Rule 3 & 5 & 6: Manifest Validation & Referential Integrity ---
    if manifest_data.get("schemaVersion") != 1:
        add_err("manifest.json", "schemaVersion", f"Unsupported schemaVersion: {manifest_data.get('schemaVersion')}")

    manifest_city_id = manifest_data.get("cityId")
    if manifest_city_id != city_id:
        add_err("manifest.json", "cityId", f"Manifest cityId '{manifest_city_id}' mismatch with index id '{city_id}'")

    manifest_year = manifest_data.get("year")
    if manifest_year != expected_year:
        add_err("manifest.json", "year", f"Manifest year {manifest_year} != expected {expected_year}")

    expected_cal_days = expected_days_in_year(expected_year)
    manifest_cal_days = manifest_data.get("calendarDays")
    if manifest_cal_days != expected_cal_days:
        add_err("manifest.json", "calendarDays", f"Manifest calendarDays {manifest_cal_days} != expected {expected_cal_days}")

    files_map = manifest_data.get("files", {})
    if not isinstance(files_map, dict):
        add_err("manifest.json", "files", "Manifest 'files' must be an object")
    else:
        if files_map.get("metadata") != "metadata.json":
            add_err("manifest.json", "files.metadata", f"files.metadata must be 'metadata.json', got '{files_map.get('metadata')}'")
        if files_map.get("qibla") != "qibla.json":
            add_err("manifest.json", "files.qibla", f"files.qibla must be 'qibla.json', got '{files_map.get('qibla')}'")
        if files_map.get("prayers") != f"prayers_{expected_year}.json":
            add_err("manifest.json", "files.prayers", f"files.prayers must be 'prayers_{expected_year}.json', got '{files_map.get('prayers')}'")

    # --- Rule 4 & 6: Metadata Validation ---
    meta_city_id = metadata_data.get("cityId")
    if meta_city_id != city_id:
        add_err("metadata.json", "cityId", f"Metadata cityId '{meta_city_id}' mismatch with city id '{city_id}'")

    # Rule 8: Timezone Validation
    meta_tz = metadata_data.get("timezone", "")
    try:
        zoneinfo.ZoneInfo(meta_tz)
    except Exception:
        add_err("metadata.json", "timezone", f"Invalid IANA timezone: '{meta_tz}'")

    # Timezone referential match across index, manifest, metadata
    manifest_tz = manifest_data.get("timezone")
    if manifest_tz and manifest_tz != meta_tz:
        add_err("manifest.json", "timezone", f"Manifest timezone '{manifest_tz}' != metadata timezone '{meta_tz}'")

    index_tz = city_summary.get("timezone")
    if index_tz and index_tz != meta_tz:
        add_err("index.json", "timezone", f"Index timezone '{index_tz}' != metadata timezone '{meta_tz}'")

    # Rule 9: Coordinates Validation
    lat = metadata_data.get("latitude")
    lng = metadata_data.get("longitude")
    if not isinstance(lat, (int, float)) or not (-90.0 <= lat <= 90.0):
        add_err("metadata.json", "latitude", f"Latitude {lat} out of range [-90, 90]")
    if not isinstance(lng, (int, float)) or not (-180.0 <= lng <= 180.0):
        add_err("metadata.json", "longitude", f"Longitude {lng} out of range [-180, 180]")

    # Rule 18: Source Classification Validation
    meta_source_class = metadata_data.get("sourceClassification", "")
    if meta_source_class not in VALID_SOURCE_CLASSIFICATIONS:
        add_err("metadata.json", "sourceClassification", f"Unsupported sourceClassification '{meta_source_class}'")

    manifest_source_class = manifest_data.get("sourceClassification")
    if manifest_source_class and manifest_source_class != meta_source_class:
        add_err("manifest.json", "sourceClassification", f"Manifest sourceClassification '{manifest_source_class}' != metadata '{meta_source_class}'")

    # --- Rule 7, 10, 11: Qibla Validation ---
    azimuth = qibla_data.get("azimuth")
    if not isinstance(azimuth, (int, float)) or not (0.0 <= azimuth < 360.0):
        add_err("qibla.json", "azimuth", f"Qibla azimuth {azimuth} out of range [0, 360)")

    reference = qibla_data.get("reference")
    if reference != "true_north":
        add_err("qibla.json", "reference", f"Expected reference 'true_north', got '{reference}'")

    if "magneticDeclination" in qibla_data and qibla_data["magneticDeclination"] is not None:
        mag_dec = qibla_data["magneticDeclination"]
        if not isinstance(mag_dec, (int, float)) or not (-180.0 <= mag_dec <= 180.0):
            add_err("qibla.json", "magneticDeclination", f"Magnetic declination {mag_dec} out of physical range [-180, 180]")

    if "compassAzimuth" in qibla_data and qibla_data["compassAzimuth"] is not None:
        comp_az = qibla_data["compassAzimuth"]
        if not isinstance(comp_az, (int, float)) or not (0.0 <= comp_az < 360.0):
            add_err("qibla.json", "compassAzimuth", f"Compass azimuth {comp_az} out of range [0, 360)")

    # --- Rule 12, 13, 14, 15, 16, 17: Prayer Dates & Times Validation ---
    if not isinstance(prayers_data, dict):
        add_err(f"prayers_{expected_year}.json", "root", "Prayer records root must be a JSON object mapping dates to prayer times")
        return errors, warnings

    if len(prayers_data) != expected_cal_days:
        add_err(f"prayers_{expected_year}.json", "dayCount", f"Found {len(prayers_data)} days; expected exactly {expected_cal_days} for year {expected_year}")

    # Verify all days of expected year are present in calendar sequence
    cur_date = date(expected_year, 1, 1)
    end_date = date(expected_year, 12, 31)
    required_dates: Set[str] = set()
    while cur_date <= end_date:
        required_dates.add(cur_date.strftime("%Y-%m-%d"))
        cur_date += timedelta(days=1)

    actual_dates = set(prayers_data.keys())
    missing_dates = required_dates - actual_dates
    extra_dates = actual_dates - required_dates

    if missing_dates:
        sample_missing = sorted(list(missing_dates))[:3]
        add_err(f"prayers_{expected_year}.json", "dates", f"Missing {len(missing_dates)} calendar dates (e.g. {sample_missing})")

    if extra_dates:
        sample_extra = sorted(list(extra_dates))[:3]
        add_err(f"prayers_{expected_year}.json", "dates", f"Unexpected {len(extra_dates)} dates outside year {expected_year} (e.g. {sample_extra})")

    required_prayer_keys = ["fajr", "shuruq", "dhuhr", "asr", "maghrib", "isha"]

    for date_str, times_obj in prayers_data.items():
        if not DATE_REGEX.match(date_str):
            add_err(f"prayers_{expected_year}.json", f"date:{date_str}", f"Invalid date key format: '{date_str}'")
            continue

        if not isinstance(times_obj, dict):
            add_err(f"prayers_{expected_year}.json", f"{date_str}", "Daily prayer times value must be an object")
            continue

        # Rule 12: Prayer time format validation
        valid_times = True
        for p_key in required_prayer_keys:
            val = times_obj.get(p_key)
            if val is None or not isinstance(val, str) or not TIME_REGEX.match(val):
                add_err(f"prayers_{expected_year}.json", f"{date_str}.{p_key}", f"Invalid prayer time format '{val}' (expected HH:mm)")
                valid_times = False

        if not valid_times:
            continue

        # Rule 17: Chronological prayer validation
        f_m = time_to_minutes(times_obj["fajr"])
        s_m = time_to_minutes(times_obj["shuruq"])
        d_m = time_to_minutes(times_obj["dhuhr"])
        a_m = time_to_minutes(times_obj["asr"])
        m_m = time_to_minutes(times_obj["maghrib"])
        i_m = time_to_minutes(times_obj["isha"])

        # In extreme summer high-latitudes, Isha can fall after midnight (i_m < m_m)
        i_m_eff = i_m + (1440 if i_m < m_m else 0)

        if not (f_m < s_m <= d_m <= a_m <= m_m < i_m_eff):
            add_err(
                f"prayers_{expected_year}.json",
                f"{date_str}.chronology",
                f"Prayer chronology violation: Fajr({times_obj['fajr']}) < Shuruq({times_obj['shuruq']}) "
                f"<= Dhuhr({times_obj['dhuhr']}) <= Asr({times_obj['asr']}) <= Maghrib({times_obj['maghrib']}) "
                f"< Isha({times_obj['isha']})"
            )

    return errors, warnings


def validate_dataset_repository(datasets_dir: Path, expected_year: int = 2026) -> Dict[str, Any]:
    print(f"🔍 [Phase 2 Validator] Auditing datasets directory: {datasets_dir.resolve()}")
    all_errors: List[Dict[str, str]] = []
    all_warnings: List[Dict[str, str]] = []

    index_path = datasets_dir / "index.json"
    if not index_path.exists():
        all_errors.append({
            "city": "ROOT",
            "file": "index.json",
            "field": "file",
            "reason": f"Missing root dataset index at {index_path}"
        })
        return {
            "status": "FAIL",
            "citiesChecked": 0,
            "citiesPassed": 0,
            "citiesFailed": 0,
            "errors": all_errors,
            "warnings": all_warnings
        }

    try:
        with open(index_path, "r", encoding="utf-8") as f:
            index_data = json.load(f)
    except Exception as e:
        all_errors.append({
            "city": "ROOT",
            "file": "index.json",
            "field": "json",
            "reason": f"Failed to parse index.json: {e}"
        })
        return {
            "status": "FAIL",
            "citiesChecked": 0,
            "citiesPassed": 0,
            "citiesFailed": 0,
            "errors": all_errors,
            "warnings": all_warnings
        }

    # Validate index schema
    if index_data.get("schemaVersion") != 1:
        all_errors.append({
            "city": "ROOT",
            "file": "index.json",
            "field": "schemaVersion",
            "reason": f"Unsupported index schemaVersion: {index_data.get('schemaVersion')}"
        })

    if not index_data.get("datasetVersion"):
        all_errors.append({
            "city": "ROOT",
            "file": "index.json",
            "field": "datasetVersion",
            "reason": "Missing 'datasetVersion' in index.json"
        })

    gen_at = index_data.get("generatedAt")
    if gen_at:
        try:
            datetime.fromisoformat(gen_at.replace("Z", "+00:00"))
        except Exception:
            all_errors.append({
                "city": "ROOT",
                "file": "index.json",
                "field": "generatedAt",
                "reason": f"Invalid ISO-8601 generatedAt timestamp: '{gen_at}'"
            })

    cities = index_data.get("cities")
    if not isinstance(cities, list) or len(cities) == 0:
        all_errors.append({
            "city": "ROOT",
            "file": "index.json",
            "field": "cities",
            "reason": "index.json 'cities' array is missing or empty"
        })
        return {
            "status": "FAIL",
            "citiesChecked": 0,
            "citiesPassed": 0,
            "citiesFailed": 0,
            "errors": all_errors,
            "warnings": all_warnings
        }

    seen_ids: Set[str] = set()
    seen_paths: Set[str] = set()
    indexed_dataset_dirs: Set[str] = set()

    cities_checked = len(cities)
    cities_passed = 0
    cities_failed = 0

    for city in cities:
        cid = city.get("id")
        dpath = city.get("datasetPath", cid)

        if not cid:
            all_errors.append({"city": "UNKNOWN", "file": "index.json", "field": "id", "reason": "City entry missing 'id'"})
            cities_failed += 1
            continue

        if cid in seen_ids:
            all_errors.append({"city": cid, "file": "index.json", "field": "id", "reason": f"Duplicate city ID '{cid}' in index.json"})
        seen_ids.add(cid)

        if dpath in seen_paths:
            all_errors.append({"city": cid, "file": "index.json", "field": "datasetPath", "reason": f"Duplicate datasetPath '{dpath}' in index.json"})
        seen_paths.add(dpath)

        indexed_dataset_dirs.add(dpath)

        city_errors, city_warnings = validate_single_city(datasets_dir, city, expected_year)
        all_warnings.extend(city_warnings)

        if city_errors:
            cities_failed += 1
            all_errors.extend(city_errors)
            print(f"❌ City '{cid}' FAILED integrity validation ({len(city_errors)} errors)")
            for err in city_errors[:3]:
                print(f"    - [{err['file']}] {err['field']}: {err['reason']}")
        else:
            cities_passed += 1
            print(f"✅ City '{cid}' ({city.get('name')}) PASSED all referential integrity checks")

    # Rule 20: Detect unexpected stray city directories in datasets folder
    for child in datasets_dir.iterdir():
        if child.is_dir() and child.name not in indexed_dataset_dirs and not child.name.startswith("."):
            all_warnings.append({
                "city": child.name,
                "file": child.name,
                "field": "directory",
                "reason": f"Unindexed unexpected directory '{child.name}' found in datasets directory"
            })
            print(f"⚠️ Warning: Unindexed directory detected in datasets root: '{child.name}'")

    status = "PASS" if len(all_errors) == 0 else "FAIL"

    report = {
        "status": status,
        "timestamp": datetime.now(zoneinfo.ZoneInfo("UTC")).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "datasetsDirectory": str(datasets_dir),
        "calendarYear": expected_year,
        "citiesChecked": cities_checked,
        "citiesPassed": cities_passed,
        "citiesFailed": cities_failed,
        "errors": all_errors,
        "warnings": all_warnings
    }

    return report


def main():
    parser = argparse.ArgumentParser(description="Phase 2 Dataset Validation & Referential Integrity Hardening")
    parser.add_argument("--dir", type=str, default="build/datasets", help="Path to datasets directory")
    parser.add_argument("--year", type=int, default=2026, help="Expected calendar year")
    parser.add_argument("--report", type=str, default="build/VALIDATION_REPORT.json", help="Path to output validation report")
    args = parser.parse_args()

    target_dir = Path(args.dir)
    if not target_dir.exists():
        candidate_dirs = [
            Path("build/datasets"),
            Path("app/src/main/assets/datasets"),
            Path("../build/datasets"),
            Path("/app/applet/build/datasets"),
            Path("/app/applet/app/src/main/assets/datasets")
        ]
        for cand in candidate_dirs:
            if cand.exists():
                target_dir = cand
                break

    report_path = Path(args.report)
    report = validate_dataset_repository(target_dir, args.year)

    # Ensure build parent directory exists before writing report
    try:
        report_path.parent.mkdir(parents=True, exist_ok=True)
        with open(report_path, "w", encoding="utf-8") as f:
            json.dump(report, f, indent=2, sort_keys=True, ensure_ascii=False)
        print(f"📄 Validation report written to: {report_path.resolve()}")
    except Exception as e:
        print(f"⚠️ Could not write validation report to {report_path}: {e}", file=sys.stderr)

    print("\n" + "=" * 60)
    print(f"📋 INTEGRITY AUDIT SUMMARY: {report['status']}")
    print(f" - Cities Checked: {report['citiesChecked']}")
    print(f" - Cities Passed:  {report['citiesPassed']}")
    print(f" - Cities Failed:  {report['citiesFailed']}")
    print(f" - Total Errors:   {len(report['errors'])}")
    print(f" - Total Warnings: {len(report['warnings'])}")
    print("=" * 60)

    sys.exit(0 if report["status"] == "PASS" else 1)


if __name__ == "__main__":
    main()
