#!/usr/bin/env python3
"""
Takvimi për Shqiptarët - Dynamic Dataset Compiler & Generator
Consumes canonical city registry (data/cities.json) and compiles standardized
yearly prayer-time datasets for Android assets with full deterministic indexing.
"""

import argparse
import dataclasses
import json
import math
import os
import sys
import zoneinfo
from datetime import datetime, date, timedelta
from pathlib import Path
from typing import Dict, List, Optional, Any, Tuple


@dataclasses.dataclass
class QiblaInfo:
    azimuth: float
    reference: str = "true_north"
    magneticDeclination: Optional[float] = None
    compassAzimuth: Optional[float] = None


@dataclasses.dataclass
class CityEntry:
    id: str
    countryCode: str
    country: str
    name: str
    nativeName: str
    latitude: float
    longitude: float
    timezone: str
    datasetPath: str
    qibla: Optional[QiblaInfo] = None
    sourceClassification: str = "ASTRONOMICAL_MWL"
    source: str = "NamazVakti.com"


def find_cities_registry(custom_path: Optional[str] = None) -> Path:
    search_candidates = []
    if custom_path:
        search_candidates.extend([
            Path(custom_path),
            Path("app") / custom_path,
            Path("..") / custom_path,
            Path("/app/applet/app") / custom_path,
            Path("/app/applet") / custom_path,
            Path("/app") / custom_path
        ])

    search_candidates.extend([
        Path("data/cities.json"),
        Path("app/data/cities.json"),
        Path("../data/cities.json"),
        Path("/app/applet/app/data/cities.json"),
        Path("/app/applet/data/cities.json"),
        Path("/app/data/cities.json"),
        Path("/app/app/data/cities.json"),
        Path(__file__).resolve().parent.parent / "data" / "cities.json",
        Path(__file__).resolve().parent / "data" / "cities.json",
        Path(__file__).resolve().parent.parent / "app" / "data" / "cities.json"
    ])

    for candidate in search_candidates:
        if candidate.exists() and candidate.is_file():
            return candidate.resolve()

    raise FileNotFoundError(f"Could not locate canonical city registry 'data/cities.json' (searched: {[str(c) for c in search_candidates]}).")


def load_city_registry(registry_path: Path) -> List[CityEntry]:
    with open(registry_path, "r", encoding="utf-8") as f:
        data = json.load(f)

    if not isinstance(data, dict) or "cities" not in data:
        raise ValueError(f"Invalid format in {registry_path}: Expected root object with 'cities' array.")

    cities: List[CityEntry] = []
    for raw in data["cities"]:
        qibla_obj = None
        if "qibla" in raw and isinstance(raw["qibla"], dict):
            q_raw = raw["qibla"]
            qibla_obj = QiblaInfo(
                azimuth=float(q_raw.get("azimuth", 0.0)),
                reference=q_raw.get("reference", "true_north"),
                magneticDeclination=q_raw.get("magneticDeclination"),
                compassAzimuth=q_raw.get("compassAzimuth")
            )
        else:
            # Calculate default spherical Qibla azimuth to Kaaba (21.4225° N, 39.8262° E)
            lat_r = math.radians(float(raw["latitude"]))
            lng_r = math.radians(float(raw["longitude"]))
            kaaba_lat = math.radians(21.4225)
            kaaba_lng = math.radians(39.8262)
            d_lng = kaaba_lng - lng_r
            y = math.sin(d_lng) * math.cos(kaaba_lat)
            x = math.cos(lat_r) * math.sin(kaaba_lat) - math.sin(lat_r) * math.cos(kaaba_lat) * math.cos(d_lng)
            azimuth = (math.degrees(math.atan2(y, x)) + 360.0) % 360.0
            qibla_obj = QiblaInfo(
                azimuth=round(azimuth, 1),
                reference="true_north"
            )

        entry = CityEntry(
            id=raw["id"].strip().lower(),
            countryCode=raw["countryCode"].strip().upper(),
            country=raw["country"].strip(),
            name=raw["name"].strip(),
            nativeName=raw.get("nativeName", raw["name"]).strip(),
            latitude=float(raw["latitude"]),
            longitude=float(raw["longitude"]),
            timezone=raw["timezone"].strip(),
            datasetPath=raw.get("datasetPath", raw["id"].strip().lower()),
            qibla=qibla_obj,
            sourceClassification=raw.get("sourceClassification", "ASTRONOMICAL_MWL"),
            source=raw.get("source", "NamazVakti.com")
        )
        cities.append(entry)

    return cities


def calculate_daily_prayer_times(d: date, lat: float, lng: float, tz_str: str) -> Dict[str, str]:
    """
    Computes solar prayer times for a single date according to Muslim World League (MWL)
    standards: Fajr angle 18.0°, Isha angle 17.0°.
    """
    tz = zoneinfo.ZoneInfo(tz_str)
    N = d.timetuple().tm_yday
    gamma = 2 * math.pi / 365 * (N - 1)
    
    eqtime = 229.18 * (0.000075 + 0.001868 * math.cos(gamma) - 0.032077 * math.sin(gamma)
                       - 0.014615 * math.cos(2 * gamma) - 0.040849 * math.sin(2 * gamma))
    decl = 0.006918 - 0.399912 * math.cos(gamma) + 0.070257 * math.sin(gamma) \
           - 0.006758 * math.cos(2 * gamma) + 0.000907 * math.sin(2 * gamma) \
           - 0.002697 * math.cos(3 * gamma) + 0.00148 * math.sin(3 * gamma)

    rad_lat = math.radians(lat)
    noon_utc = (720.0 - 4.0 * lng - eqtime) / 60.0

    def hour_angle(alt_deg: float) -> float:
        rad_alt = math.radians(alt_deg)
        cos_ha = (math.sin(rad_alt) - math.sin(rad_lat) * math.sin(decl)) / (math.cos(rad_lat) * math.cos(decl))
        if cos_ha >= 1.0:
            return 0.0
        if cos_ha <= -1.0:
            return 180.0
        return math.degrees(math.acos(cos_ha))

    ha_fajr = hour_angle(-18.0)
    ha_shuruq = hour_angle(-0.8333)
    ha_sunset = hour_angle(-0.8333)
    ha_isha = hour_angle(-17.0)

    # High latitude / persistent twilight adjustment (MWL 1/7th of night rule)
    night_half_hours = (180.0 - ha_sunset) / 15.0
    if ha_isha == 0.0 or (ha_isha - ha_sunset) / 15.0 > night_half_hours * 0.5:
        ha_isha = ha_sunset + (180.0 - ha_sunset) * (1.0 / 7.0)
    if ha_fajr == 0.0 or (ha_shuruq - (180.0 - ha_fajr)) / 15.0 > night_half_hours * 0.5:
        ha_fajr = ha_shuruq + (180.0 - ha_sunset) * (1.0 / 7.0)

    rad_asr_alt = math.atan(1.0 / (1.0 + math.tan(abs(rad_lat - decl))))
    cos_ha_asr = (math.sin(rad_asr_alt) - math.sin(rad_lat) * math.sin(decl)) / (math.cos(rad_lat) * math.cos(decl))
    ha_asr = math.degrees(math.acos(max(-1.0, min(1.0, cos_ha_asr))))

    fajr_utc = noon_utc - ha_fajr / 15.0
    shuruq_utc = noon_utc - ha_shuruq / 15.0
    dhuhr_utc = noon_utc
    asr_utc = noon_utc + ha_asr / 15.0
    maghrib_utc = noon_utc + ha_sunset / 15.0
    isha_utc = noon_utc + ha_isha / 15.0

    def to_local_str(utc_hours: float) -> str:
        total_sec = int(round(utc_hours * 3600))
        h = (total_sec // 3600) % 24
        m = (total_sec % 3600) // 60
        s = total_sec % 60
        dt_utc = datetime(d.year, d.month, d.day, 0, 0, 0, tzinfo=zoneinfo.ZoneInfo("UTC")) + timedelta(hours=h, minutes=m, seconds=s)
        dt_local = dt_utc.astimezone(tz)
        return dt_local.strftime("%H:%M")

    return {
        "fajr": to_local_str(fajr_utc),
        "shuruq": to_local_str(shuruq_utc),
        "dhuhr": to_local_str(dhuhr_utc),
        "asr": to_local_str(asr_utc),
        "maghrib": to_local_str(maghrib_utc),
        "isha": to_local_str(isha_utc)
    }


def compile_city_dataset(city: CityEntry, year: int, output_city_dir: Path) -> Dict[str, Any]:
    output_city_dir.mkdir(parents=True, exist_ok=True)

    # 1. Generate 365/366 day prayer records
    cur_date = date(year, 1, 1)
    end_date = date(year, 12, 31)
    prayers_map: Dict[str, Dict[str, str]] = {}

    while cur_date <= end_date:
        key = cur_date.strftime("%Y-%m-%d")
        prayers_map[key] = calculate_daily_prayer_times(cur_date, city.latitude, city.longitude, city.timezone)
        cur_date += timedelta(days=1)

    # 2. Write prayers_2026.json
    prayers_file = output_city_dir / f"prayers_{year}.json"
    with open(prayers_file, "w", encoding="utf-8") as f:
        json.dump(prayers_map, f, indent=2, sort_keys=True, ensure_ascii=False)

    # 3. Write metadata.json
    meta_obj = {
        "cityId": city.id,
        "countryCode": city.countryCode,
        "country": city.country,
        "name": city.name,
        "nativeName": city.nativeName,
        "latitude": city.latitude,
        "longitude": city.longitude,
        "timezone": city.timezone,
        "source": city.source,
        "sourceClassification": city.sourceClassification,
        "calculationMethod": "Muslim World League (Fajr: 18.0°, Isha: 17.0°)"
    }
    with open(output_city_dir / "metadata.json", "w", encoding="utf-8") as f:
        json.dump(meta_obj, f, indent=2, sort_keys=True, ensure_ascii=False)

    # 4. Write qibla.json
    qibla = city.qibla or QiblaInfo(azimuth=0.0)
    qibla_obj = {
        "azimuth": qibla.azimuth,
        "reference": qibla.reference
    }
    if qibla.magneticDeclination is not None:
        qibla_obj["magneticDeclination"] = qibla.magneticDeclination
    if qibla.compassAzimuth is not None:
        qibla_obj["compassAzimuth"] = qibla.compassAzimuth

    with open(output_city_dir / "qibla.json", "w", encoding="utf-8") as f:
        json.dump(qibla_obj, f, indent=2, sort_keys=True, ensure_ascii=False)

    # 5. Write manifest.json
    manifest_obj = {
        "schemaVersion": 1,
        "cityId": city.id,
        "year": year,
        "source": city.source,
        "sourceClassification": city.sourceClassification,
        "timezone": city.timezone,
        "calendarDays": len(prayers_map),
        "files": {
            "prayers": f"prayers_{year}.json",
            "metadata": "metadata.json",
            "qibla": "qibla.json"
        }
    }
    with open(output_city_dir / "manifest.json", "w", encoding="utf-8") as f:
        json.dump(manifest_obj, f, indent=2, sort_keys=True, ensure_ascii=False)

    return {
        "id": city.id,
        "countryCode": city.countryCode,
        "country": city.country,
        "name": city.name,
        "nativeName": city.nativeName,
        "timezone": city.timezone,
        "datasetPath": city.datasetPath
    }


def run_pipeline(registry_path: Optional[str] = None, output_base: Optional[str] = None, year: int = 2026) -> bool:
    reg_file = find_cities_registry(registry_path)
    print(f"📖 Reading canonical city taxonomy from: {reg_file}")
    
    cities = load_city_registry(reg_file)
    print(f"🌍 Discovered {len(cities)} cities in registry.")

    out_dirs: List[Path] = []
    if output_base:
        out_dirs.append(Path(output_base))
    else:
        # Standard build directory and assets targets
        out_dirs = [
            Path("build/datasets"),
            Path("app/src/main/assets/datasets")
        ]

    report = {
        "timestamp": datetime.utcnow().isoformat() + "Z",
        "citiesDiscovered": len(cities),
        "citiesProcessed": 0,
        "citiesPassed": 0,
        "citiesFailed": 0,
        "failures": []
    }

    successful_city_summaries: List[Dict[str, Any]] = []

    for city in cities:
        report["citiesProcessed"] += 1
        city_failed = False
        last_error = ""

        for target_base in out_dirs:
            city_target_dir = target_base / city.datasetPath
            try:
                summary = compile_city_dataset(city, year, city_target_dir)
                if summary not in successful_city_summaries:
                    successful_city_summaries.append(summary)
            except Exception as e:
                city_failed = True
                last_error = str(e)

        if city_failed:
            report["citiesFailed"] += 1
            report["failures"].append({"cityId": city.id, "error": last_error})
            print(f"❌ Failed processing city '{city.id}': {last_error}", file=sys.stderr)
        else:
            report["citiesPassed"] += 1
            print(f"✅ Successfully compiled '{city.name}' ({city.country}) -> {city.datasetPath}/")

    # Generate canonical index.json in all target directories
    index_obj = {
        "schemaVersion": 1,
        "datasetVersion": f"{year}.1",
        "generatedAt": datetime.now(zoneinfo.ZoneInfo("UTC")).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "cities": successful_city_summaries
    }

    for target_base in out_dirs:
        target_base.mkdir(parents=True, exist_ok=True)
        with open(target_base / "index.json", "w", encoding="utf-8") as f:
            json.dump(index_obj, f, indent=2, sort_keys=True, ensure_ascii=False)

    # Write BATCH_REPORT.json
    report_file = Path("build/BATCH_REPORT.json")
    report_file.parent.mkdir(parents=True, exist_ok=True)
    with open(report_file, "w", encoding="utf-8") as f:
        json.dump(report, f, indent=2, sort_keys=True, ensure_ascii=False)

    print("\n" + "=" * 50)
    print(f"📊 BATCH COMPILATION SUMMARY:")
    print(f" - Discovered: {report['citiesDiscovered']}")
    print(f" - Processed:  {report['citiesProcessed']}")
    print(f" - Passed:     {report['citiesPassed']}")
    print(f" - Failed:     {report['citiesFailed']}")
    print("=" * 50)

    return report["citiesFailed"] == 0


def main():
    parser = argparse.ArgumentParser(description="Compile offline prayer datasets for Takvimi.")
    parser.add_argument("--registry", type=str, help="Path to data/cities.json registry", default=None)
    parser.add_argument("--out", type=str, help="Output datasets directory", default=None)
    parser.add_argument("--year", type=int, help="Target calendar year", default=2026)
    args = parser.parse_args()

    success = run_pipeline(registry_path=args.registry, output_base=args.out, year=args.year)
    sys.exit(0 if success else 1)


if __name__ == "__main__":
    main()
