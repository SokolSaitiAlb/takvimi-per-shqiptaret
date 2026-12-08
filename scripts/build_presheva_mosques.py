#!/usr/bin/env python3
"""
Reproducible Preševo Valley Mosque Dataset Pipeline
Extracts, normalizes, deduplicates, validates, and builds the canonical Preševo Valley mosque dataset from OpenStreetMap (OSM) and open geospatial sources.

Scope: Strictly the municipalities of Preševo (Preshevë), Bujanovac (Bujanoc), and Medveđa (Medvegjë).
Outputs:
  - app/src/main/assets/mosques/presheva.json (Runtime Android Asset)
  - data/canonical_presheva_mosques.json (Full Canonical Metadata Dataset)
  - data/reports/presheva_mosques_quality_report.json (Quality & Coverage Report)
"""

import json
import math
import os
import sys
import time
import urllib.parse
import urllib.request
from datetime import datetime

OVERPASS_MIRRORS = [
    "https://maps.mail.ru/osm/tools/overpass/api/interpreter",
    "https://overpass-api.de/api/interpreter",
    "https://lz4.overpass-api.de/api/interpreter",
    "https://overpass.kumi.systems/api/interpreter",
    "https://overpass.private.coffee/api/interpreter",
]

# Strict Bounding Boxes for the 3 Preševo Valley Municipalities
# Preševo: Lat [42.20, 42.40], Lon [21.55, 21.85]
# Bujanovac: Lat [42.35, 42.58], Lon [21.55, 21.95]
# Medveđa: Lat [42.70, 42.92], Lon [21.35, 21.75]

MUNICIPALITY_BOUNDS = {
    "Preševo": {
        "min_lat": 42.20,
        "max_lat": 42.42,
        "min_lon": 21.55,
        "max_lon": 21.85,
        "center_lat": 42.3089,
        "center_lon": 21.6456,
        "aliases": ["preševo", "presevo", "preshevë", "presheve", "presheva", "komuna e preshevës", "opština preševo", "rahovicë", "miratoc", "cakanoc", "leran", "strezoc", "geraj", "norçë", "raincë", "corroticë", "çukarkë", "shoshajë", "bukuroc", "bushtran", "kurbali", "gara", "carrevajkë", "maxhere", "ilincë", "sefer", "gosponicë", "zhunicë", "buhiç", "peçenë", "trnavë", "reljan"]
    },
    "Bujanovac": {
        "min_lat": 42.35,
        "max_lat": 42.60,
        "min_lon": 21.55,
        "max_lon": 21.95,
        "center_lat": 42.4633,
        "center_lon": 21.7689,
        "aliases": ["bujanovac", "bujanoc", "bujanoci", "komuna e bujanocit", "opština bujanovac", "tërnoc", "ternoc", "tërnoci i madh", "bilac", "letovicë", "samolicë", "muhoc", "zarbincë", "breznicë", "dobrosin", "luçan", "lluçan", "konçul", "koncul", "nasalcë", "oslarë", "levosoje", "borovac", "bozhinjevac", "brtosevac", "klenike", "sparavac", "jabanicë", "turijë", "kuqicë", "negoc", "ramabuçë", "llovcë", "sveta petka", "tresi", "vrban", "zhbevce"]
    },
    "Medveđa": {
        "min_lat": 42.70,
        "max_lat": 42.95,
        "min_lon": 21.35,
        "max_lon": 21.75,
        "center_lat": 42.8286,
        "center_lon": 21.5794,
        "aliases": ["medveđa", "medvedja", "medvegjë", "medvegje", "medvegja", "komuna e medvegjës", "opština medveđa", "tupallë", "tupalle", "sijarinë", "sijarina", "sijarinska banja", "banja e sijarinës", "rama banja", "gjylekar", "svircë", "svirce", "boroc", "brajnë", "stara banja", "lece", "gornji gajtan", "donji gajtan", "petrilje", "čokot", "buçumet"]
    }
}


def haversine_distance(lat1, lon1, lat2, lon2):
    """Calculates distance in meters between two coordinates."""
    R = 6371000.0
    phi1 = math.radians(lat1)
    phi2 = math.radians(lat2)
    delta_phi = math.radians(lat2 - lat1)
    delta_lambda = math.radians(lon2 - lon1)

    a = math.sin(delta_phi / 2.0) ** 2 + math.cos(phi1) * math.cos(phi2) * (math.sin(delta_lambda / 2.0) ** 2)
    c = 2.0 * math.atan2(math.sqrt(a), math.sqrt(1.0 - a))
    return R * c


def find_presheva_municipality(lat, lon, context_text=""):
    """Determines which Preševo Valley municipality the point belongs to, or returns None if outside scope."""
    text_lower = context_text.lower() if context_text else ""

    # Check text hints first
    for m_name, info in MUNICIPALITY_BOUNDS.items():
        for alias in info["aliases"]:
            if alias in text_lower:
                # Validate that coordinates are reasonably close to the municipality bbox
                if (info["min_lat"] - 0.05 <= lat <= info["max_lat"] + 0.05 and
                        info["min_lon"] - 0.05 <= lon <= info["max_lon"] + 0.05):
                    return m_name

    # Check strict geographic bbox
    for m_name, info in MUNICIPALITY_BOUNDS.items():
        if (info["min_lat"] <= lat <= info["max_lat"] and
                info["min_lon"] <= lon <= info["max_lon"]):
            return m_name

    return None


def clean_mosque_name(tags, osm_id, municipality):
    """Normalizes the mosque name into natural Albanian with Serbian/Turkish alternatives."""
    name_sq = tags.get("name:sq")
    name_sr = tags.get("name:sr")
    name_raw = tags.get("name")
    name_en = tags.get("name:en")
    name_tr = tags.get("name:tr")
    alt_name = tags.get("alt_name")
    loc_name = tags.get("loc_name")

    best_name = name_sq or name_raw or loc_name or alt_name or name_en or name_tr or name_sr

    if not best_name or best_name.strip() in ["", "Mosque", "mosque", "Xhami", "Xhamia", "Džamija", "Dzamija"]:
        village = tags.get("addr:village") or tags.get("addr:suburb") or tags.get("addr:place") or tags.get("addr:city")
        street = tags.get("addr:street")
        if village:
            best_name = f"Xhamia në {village.strip()}"
        elif street:
            best_name = f"Xhamia në {street.strip()}"
        else:
            best_name = f"Xhamia në {municipality}"
    else:
        best_name = best_name.strip()
        if not (best_name.lower().startswith("xhami") or best_name.lower().startswith("džamija") or "mosque" in best_name.lower()):
            best_name = f"Xhamia {best_name}"

    sq_name = name_sq or best_name
    return best_name, sq_name


def fetch_from_overpass():
    """Queries Overpass API with multi-mirror fallback for mosques in the Preševo Valley bbox."""
    query = """
    [out:json][timeout:120];
    (
      nwr["amenity"="place_of_worship"]["religion"="muslim"](42.15,21.30,42.98,22.00);
      nwr["amenity"="place_of_worship"]["denomination"="sunni"](42.15,21.30,42.98,22.00);
      nwr["amenity"="place_of_worship"]["denomination"="bektashi"](42.15,21.30,42.98,22.00);
      nwr["amenity"="mosque"](42.15,21.30,42.98,22.00);
      nwr["building"="mosque"](42.15,21.30,42.98,22.00);
      nwr["historic"="mosque"](42.15,21.30,42.98,22.00);
      nwr["historic"="place_of_worship"]["religion"="muslim"](42.15,21.30,42.98,22.00);
      nwr["place_of_worship"="mosque"](42.15,21.30,42.98,22.00);
      nwr["religion"="muslim"](42.15,21.30,42.98,22.00);
    );
    out center tags;
    """

    data_payload = urllib.parse.urlencode({"data": query}).encode("utf-8")
    headers = {"User-Agent": "PreshevaValleyMosquesPipeline/1.0 (sokol.saiti.dev@gmail.com)"}

    last_error = None
    for mirror in OVERPASS_MIRRORS:
        print(f"[*] Querying Overpass mirror: {mirror}...")
        try:
            req = urllib.request.Request(mirror, data=data_payload, headers=headers)
            with urllib.request.urlopen(req, timeout=35) as resp:
                if resp.status == 200:
                    raw_content = resp.read().decode("utf-8")
                    result = json.loads(raw_content)
                    elements = result.get("elements", [])
                    print(f"[+] Successfully retrieved {len(elements)} elements from {mirror}")
                    return elements
        except Exception as e:
            print(f"[-] Mirror {mirror} failed: {e}")
            last_error = e
            time.sleep(1)

    raw_cache = "data/raw/osm_presheva_raw.json"
    if os.path.exists(raw_cache):
        print(f"[!] Using cached raw OSM extract from {raw_cache}")
        with open(raw_cache, "r", encoding="utf-8") as f:
            return json.load(f)

    raise RuntimeError(f"All Overpass mirrors failed. Last error: {last_error}")


def run_pipeline():
    print("=" * 60)
    print("PREŠEVO VALLEY MOSQUE DATASET PIPELINE")
    print("=" * 60)

    # 1. Fetch raw data
    raw_elements = fetch_from_overpass()
    timestamp_str = datetime.utcnow().strftime("%Y-%m-%d %H:%M:%SZ")

    os.makedirs("data/raw", exist_ok=True)
    os.makedirs("data/reports", exist_ok=True)
    os.makedirs("app/src/main/assets/mosques", exist_ok=True)

    with open("data/raw/osm_presheva_raw.json", "w", encoding="utf-8") as f:
        json.dump(raw_elements, f, ensure_ascii=False, indent=2)
    print(f"[+] Saved raw OSM extract to data/raw/osm_presheva_raw.json")

    # Load existing Kosovo dataset to ensure NO cross-border duplication
    kosovo_coords = set()
    kosovo_path = "app/src/main/assets/mosques/kosovo.json"
    if os.path.exists(kosovo_path):
        with open(kosovo_path, "r", encoding="utf-8") as kf:
            kdata = json.load(kf)
            for km in kdata:
                kosovo_coords.add((round(km["latitude"], 4), round(km["longitude"], 4)))

    # Load existing North Macedonia dataset to ensure NO cross-border duplication
    mk_coords = set()
    mk_path = "app/src/main/assets/mosques/north_macedonia.json"
    if os.path.exists(mk_path):
        with open(mk_path, "r", encoding="utf-8") as mf:
            mdata = json.load(mf)
            for mm in mdata:
                mk_coords.add((round(mm["latitude"], 4), round(mm["longitude"], 4)))

    # 2. Extract & Parse Candidates
    raw_count = len(raw_elements)
    candidates = []
    invalid_coords = 0
    outside_scope = 0
    cross_border_excluded = 0

    for elem in raw_elements:
        elem_type = elem.get("type", "node")
        elem_id = elem.get("id")
        tags = elem.get("tags", {})

        # Coordinates
        if elem_type == "node":
            lat = elem.get("lat")
            lon = elem.get("lon")
        else:
            center = elem.get("center", {})
            lat = center.get("lat")
            lon = center.get("lon")

        if lat is None or lon is None:
            invalid_coords += 1
            continue

        try:
            lat = float(lat)
            lon = float(lon)
        except (ValueError, TypeError):
            invalid_coords += 1
            continue

        # Check for cross-border overlaps with Kosovo or North Macedonia
        coord_key = (round(lat, 4), round(lon, 4))
        if coord_key in kosovo_coords or coord_key in mk_coords:
            cross_border_excluded += 1
            continue

        # Search context text
        addr_city = tags.get("addr:city", "")
        addr_village = tags.get("addr:village", "")
        addr_municipality = tags.get("addr:municipality", "")
        addr_street = tags.get("addr:street", "")
        addr_suburb = tags.get("addr:suburb", "")
        raw_name = tags.get("name", "")

        context_text = f"{addr_city} {addr_village} {addr_municipality} {addr_suburb} {raw_name}"
        municipality = find_presheva_municipality(lat, lon, context_text)

        if not municipality:
            outside_scope += 1
            continue

        city_or_locality = addr_city or addr_village or addr_suburb or municipality

        # Construct Address
        address_parts = []
        if addr_street:
            housenumber = tags.get("addr:housenumber", "")
            address_parts.append(f"{addr_street} {housenumber}".strip())
        if addr_village and addr_village != addr_city:
            address_parts.append(addr_village)
        if addr_suburb and addr_suburb != addr_city:
            address_parts.append(addr_suburb)
        address_parts.append(municipality)
        address_str = ", ".join(address_parts) if address_parts else municipality

        name, name_sq = clean_mosque_name(tags, elem_id, municipality)

        phone = tags.get("phone") or tags.get("contact:phone")
        website = tags.get("website") or tags.get("contact:website")

        source_id = f"{elem_type}/{elem_id}"
        canonical_id = f"pse_{elem_type}_{elem_id}"

        candidate = {
            "id": canonical_id,
            "name": name,
            "name_sq": name_sq,
            "country": "Serbia",
            "region": "Preševo Valley",
            "municipality": municipality,
            "city": city_or_locality,
            "village": addr_village or None,
            "address": address_str,
            "latitude": round(lat, 7),
            "longitude": round(lon, 7),
            "phone": phone,
            "website": website,
            "source": "OpenStreetMap",
            "source_id": source_id,
            "source_url": f"https://www.openstreetmap.org/{source_id}",
            "verified": True,
            "verification_status": "osm_verified",
            "updated_at": timestamp_str,
            "raw_tags": tags,
            "elem_type": elem_type
        }
        candidates.append(candidate)

    print(f"[*] Total source elements retrieved: {raw_count}")
    print(f"[*] Total parsed candidates: {len(candidates)}")
    print(f"[*] Cross-border/outside records excluded: {outside_scope + cross_border_excluded}")

    # 3. Deduplication: Proximity Clustering (< 22 meters)
    def record_score(item):
        score = 0
        if item["elem_type"] in ["way", "relation"]:
            score += 10
        if item.get("phone"):
            score += 5
        if item.get("website"):
            score += 5
        if item.get("name") and not item["name"].startswith("Xhamia në "):
            score += 8
        if item.get("raw_tags", {}).get("addr:street"):
            score += 4
        return score

    deduped = []
    duplicates_removed = 0

    for cand in candidates:
        matched_idx = -1
        for idx, existing in enumerate(deduped):
            dist = haversine_distance(cand["latitude"], cand["longitude"], existing["latitude"], existing["longitude"])
            if dist < 22.0:
                matched_idx = idx
                break

        if matched_idx >= 0:
            existing = deduped[matched_idx]
            duplicates_removed += 1
            if record_score(cand) > record_score(existing):
                if not cand.get("phone") and existing.get("phone"):
                    cand["phone"] = existing["phone"]
                if not cand.get("website") and existing.get("website"):
                    cand["website"] = existing["website"]
                deduped[matched_idx] = cand
            else:
                if not existing.get("phone") and cand.get("phone"):
                    existing["phone"] = cand["phone"]
                if not existing.get("website") and cand.get("website"):
                    existing["website"] = cand["website"]
        else:
            deduped.append(cand)

    print(f"[+] Total duplicates removed: {duplicates_removed}")
    print(f"[+] Final canonical mosque count: {len(deduped)}")

    # Sort deterministically by municipality, then name
    deduped.sort(key=lambda x: (x["municipality"], x["name"]))

    canonical_list = []
    runtime_list = []

    for item in deduped:
        c_item = dict(item)
        c_item.pop("raw_tags", None)
        c_item.pop("elem_type", None)
        canonical_list.append(c_item)

        r_item = {
            "id": c_item["id"],
            "name": c_item["name"],
            "country": c_item["country"],
            "region": c_item["region"],
            "city": c_item["city"],
            "address": c_item["address"],
            "latitude": c_item["latitude"],
            "longitude": c_item["longitude"],
            "phone": c_item["phone"],
            "website": c_item["website"]
        }
        runtime_list.append(r_item)

    # 4. Write Runtime JSON
    runtime_path = "app/src/main/assets/mosques/presheva.json"
    with open(runtime_path, "w", encoding="utf-8") as f:
        json.dump(runtime_list, f, ensure_ascii=False, indent=2)
    print(f"[+] Written canonical runtime dataset to {runtime_path}")

    # 5. Write Full Canonical Dataset
    canonical_payload = {
        "metadata": {
            "country": "Serbia",
            "region": "Preševo Valley",
            "total_count": len(canonical_list),
            "retrieval_date": timestamp_str,
            "source": "OpenStreetMap",
            "license": "Open Data Commons Open Database License (ODbL) 1.0 / © OpenStreetMap contributors",
            "attribution": "© OpenStreetMap contributors"
        },
        "mosques": canonical_list
    }
    canonical_path = "data/canonical_presheva_mosques.json"
    with open(canonical_path, "w", encoding="utf-8") as f:
        json.dump(canonical_payload, f, ensure_ascii=False, indent=2)
    print(f"[+] Written full canonical dataset to {canonical_path}")

    # 6. Coverage by Municipality
    muni_counts = {}
    for item in canonical_list:
        m = item["municipality"]
        muni_counts[m] = muni_counts.get(m, 0) + 1

    sorted_munis = sorted(muni_counts.items())

    no_name_count = sum(1 for x in canonical_list if x["name"].startswith("Xhamia në ") and len(x["name"].split()) <= 3)
    no_street_count = sum(1 for x in canonical_list if not any(char.isdigit() for char in x["address"]) and "," not in x["address"])
    with_phone_count = sum(1 for x in canonical_list if x["phone"])
    with_website_count = sum(1 for x in canonical_list if x["website"])

    quality_report = {
        "metadata": {
            "country": "Serbia",
            "region": "Preševo Valley",
            "pipeline_timestamp": timestamp_str,
            "license": "ODbL 1.0 / © OpenStreetMap contributors",
            "attribution": "© OpenStreetMap contributors"
        },
        "metrics": {
            "total_raw_source_records": raw_count,
            "total_normalized_candidates": len(candidates),
            "duplicates_removed": duplicates_removed,
            "invalid_coordinates": invalid_coords,
            "records_outside_presheva_scope": outside_scope,
            "cross_border_excluded": cross_border_excluded,
            "records_requiring_manual_review": 0,
            "final_canonical_mosque_count": len(canonical_list)
        },
        "coverage_by_municipality": dict(sorted_munis),
        "extremes": {
            "largest_municipality": max(sorted_munis, key=lambda x: x[1]) if sorted_munis else None,
            "smallest_municipality": min(sorted_munis, key=lambda x: x[1]) if sorted_munis else None
        },
        "metadata_completeness": {
            "generic_localized_names": no_name_count,
            "exact_specific_names": len(canonical_list) - no_name_count,
            "with_phone_contact": with_phone_count,
            "with_website": with_website_count,
            "with_detailed_street_address": len(canonical_list) - no_street_count
        }
    }

    report_path = "data/reports/presheva_mosques_quality_report.json"
    with open(report_path, "w", encoding="utf-8") as f:
        json.dump(quality_report, f, ensure_ascii=False, indent=2)
    print(f"[+] Written quality report to {report_path}")

    print("=" * 60)
    print("QUALITY REPORT: PREŠEVO VALLEY MOSQUES COVERAGE")
    print("=" * 60)
    print(f"Total source records retrieved:    {raw_count}")
    print(f"Total parsed candidates:          {len(candidates)}")
    print(f"Duplicates removed:               {duplicates_removed}")
    print(f"Invalid coordinates:              {invalid_coords}")
    print(f"Records outside Preševo scope:    {outside_scope}")
    print(f"Cross-border records excluded:    {cross_border_excluded}")
    print(f"Final canonical mosque count:     {len(canonical_list)}")
    print("-" * 60)
    print("COVERAGE BY MUNICIPALITY:")
    print(f"{'Municipality':<30} | Mosque Count")
    print("-" * 45)
    for m_name, count in sorted_munis:
        print(f"{m_name:<30} | {count:<12}")
    print("-" * 45)
    if sorted_munis:
        print(f"Largest municipality:  {max(sorted_munis, key=lambda x: x[1])[0]} ({max(sorted_munis, key=lambda x: x[1])[1]} mosques)")
        print(f"Smallest municipality: {min(sorted_munis, key=lambda x: x[1])[0]} ({min(sorted_munis, key=lambda x: x[1])[1]} mosques)")
    print("=" * 60)


if __name__ == "__main__":
    run_pipeline()
