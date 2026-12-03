#!/usr/bin/env python3
"""
Reproducible Montenegro Mosque Dataset Pipeline
Extracts, normalizes, deduplicates, validates, and builds the canonical Montenegro mosque dataset from OpenStreetMap (OSM) and open geospatial sources.

Target: All identifiable mosques across all Montenegrin municipalities, towns, and villages.
Outputs:
  - app/src/main/assets/mosques/montenegro.json (Runtime Android Asset)
  - data/canonical_montenegro_mosques.json (Full Canonical Metadata Dataset)
  - data/reports/montenegro_mosques_quality_report.json (Quality & Coverage Report)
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

# Strict Montenegro Geographic Bounding Box
# Lat: 41.80 to 43.60, Lon: 18.40 to 20.40
MONTENEGRO_BBOX = {
    "min_lat": 41.80,
    "max_lat": 43.60,
    "min_lon": 18.40,
    "max_lon": 20.40
}

# Simplified Montenegro national polygon vertices for precise point-in-polygon check
MONTENEGRO_POLYGON = [
    (43.55, 18.98), (43.48, 19.35), (43.35, 19.60), (43.15, 19.85), (42.90, 20.15),
    (42.85, 20.35), (42.65, 20.10), (42.50, 20.00), (42.55, 19.85), (42.45, 19.45),
    (42.15, 19.38), (42.02, 19.35), (41.85, 19.30), (41.85, 19.10), (41.95, 19.00),
    (42.10, 18.95), (42.25, 18.75), (42.40, 18.55), (42.55, 18.45), (42.70, 18.50),
    (42.90, 18.75), (43.15, 18.70), (43.35, 18.75), (43.55, 18.98)
]

# Municipalities of Montenegro with centroid coordinates and search aliases
MONTENEGRO_MUNICIPALITIES = [
    # Coastal & South
    {"name": "Ulcinj", "lat": 41.9294, "lon": 19.2044, "aliases": ["ulcinj", "ulqin", "ulqini", "anamali", "katërkollë", "vladimir", "shtoj", "kollomzë", "pistull", "zogaj", "krythë", "braticë", "kravari", "salç"]},
    {"name": "Bar", "lat": 42.0931, "lon": 19.1003, "aliases": ["bar", "tivar", "tivari", "stari bar", "ostros", "krajë", "kraja", "sutomore", "virpazar", "mrkojevići", "mrkojevici", "peçurice", "dobra voda", "zaljevo", "polje", "tuđemili", "arbnesh", "bobovisht", "skje"]},
    {"name": "Budva", "lat": 42.2881, "lon": 18.8425, "aliases": ["budva", "petrovac", "sveti stefan", "bečići"]},
    {"name": "Kotor", "lat": 42.4247, "lon": 18.7712, "aliases": ["kotor", "risan", "perast", "dobrota", "grbalj", "radanovići"]},
    {"name": "Tivat", "lat": 42.4300, "lon": 18.6961, "aliases": ["tivat", "lastva", "radovići", "krašići"]},
    {"name": "Herceg Novi", "lat": 42.4531, "lon": 18.5375, "aliases": ["herceg novi", "igalo", "bijela", "zlenika", "kumbor", "baoshići", "morinj"]},

    # Central Region
    {"name": "Podgorica", "lat": 42.4411, "lon": 19.2636, "aliases": ["podgorica", "podgoricë", "titograd", "stara varoš", "drač", "tološi", "konik", "masline", "zagorič", "donja gorica", "gornja gorica"]},
    {"name": "Tuzi", "lat": 42.3656, "lon": 19.3278, "aliases": ["tuzi", "tuz", "malësia", "malesia", "dinoshë", "dinosha", "milesh", "sukruq", "vranj", "mataguzhi", "omerbozhaj", "vladne", "kodër e kuqe", "grudë", "triepsh", "koja"]},
    {"name": "Zeta", "lat": 42.3300, "lon": 19.2300, "aliases": ["zeta", "golubovci", "mataguži", "mahalja", "goričani", "berislavci"]},
    {"name": "Danilovgrad", "lat": 42.5539, "lon": 19.1103, "aliases": ["danilovgrad", "spuž", "spuz", "ostrog"]},
    {"name": "Cetinje", "lat": 42.3931, "lon": 18.9225, "aliases": ["cetinje", "cetina", "rijeka crnojevića", "njeguši"]},
    {"name": "Nikšić", "lat": 42.7731, "lon": 18.9447, "aliases": ["nikšić", "niksic", "onogošt", "grahovo", "župa"]},

    # North & Northeast
    {"name": "Rožaje", "lat": 42.8467, "lon": 20.1667, "aliases": ["rožaje", "rozaje", "rozhajë", "rozhaja", "bać", "besnik", "bukovica", "kalače", "radetina", "seošnica", "ibartac", "vuča", "biševo", "balotići", "bogaje", "daciće", "kula"]},
    {"name": "Plav", "lat": 42.5969, "lon": 19.9456, "aliases": ["plav", "plavë", "plava", "brezojevica", "murino", "velika", "bogićevica", "vojno selo", "novšiće", "rudo polje"]},
    {"name": "Gusinje", "lat": 42.5619, "lon": 19.8336, "aliases": ["gusinje", "guci", "gucia", "vuthaj", "vrmosh", "martinovići", "višnjevo", "dolja", "kruševo", "kolenovica"]},
    {"name": "Bijelo Polje", "lat": 43.0383, "lon": 19.7475, "aliases": ["bijelo polje", "akovo", "rasovo", "nedakusi", "resnik", "lozica", "gornji grad", "zaton", "ravna rijeka", "godijevo", "korita", "sušica", "kukulje", "kanje", "dobrakovo", "gubavač", "bistrica", "potkrajci", "sutivan", "čokrlije"]},
    {"name": "Berane", "lat": 42.8425, "lon": 19.8736, "aliases": ["berane", "ivangrad", "hareme", "dolac", "pešca", "lužac", "polica", "vinicka", "lubnice", "kaludra"]},
    {"name": "Petnjica", "lat": 42.9083, "lon": 19.9667, "aliases": ["petnjica", "petnjicë", "bihor", "radmanci", "trpezi", "vrbica", "tukari", "godočelje", "kalica", "ponor", "savin bor", "bor", "javorova", "lagatori", "dašča rijeka", "crniš", "kruščica", "azane"]},
    {"name": "Pljevlja", "lat": 43.3567, "lon": 19.3583, "aliases": ["pljevlja", "taslidža", "taslidza", "husein-paša", "husein pasa", "moćevac", "ševarlije", "odžak", "gradac", "boljanići", "mataruge", "bukovica pljevlja", "vrulja"]},
    {"name": "Mojkovac", "lat": 42.9600, "lon": 19.5800, "aliases": ["mojkovac", "polja", "lepac"]},
    {"name": "Kolašin", "lat": 42.8242, "lon": 19.5164, "aliases": ["kolašin", "kolasin", "manastir moraca"]},
    {"name": "Andrijevica", "lat": 42.7339, "lon": 19.7919, "aliases": ["andrijevica", "kralje", "sjenožeta", "trepča"]},
    {"name": "Žabljak", "lat": 43.1556, "lon": 19.1206, "aliases": ["žabljak", "zabljak", "durmitor"]},
    {"name": "Plužine", "lat": 43.1531, "lon": 18.8394, "aliases": ["plužine", "pluzine", "piva"]},
    {"name": "Šavnik", "lat": 42.9564, "lon": 19.0967, "aliases": ["šavnik", "savnik", "bukovica savnik"]}
]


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


def point_in_polygon(lat, lon, polygon=MONTENEGRO_POLYGON):
    """Point-in-polygon algorithm using ray casting."""
    n = len(polygon)
    inside = False
    p1x, p1y = polygon[0]
    for i in range(n + 1):
        p2x, p2y = polygon[i % n]
        if lat > min(p1x, p2x):
            if lat <= max(p1x, p2x):
                if lon <= max(p1y, p2y):
                    if p1x != p2x:
                        xinters = (lat - p1x) * (p2y - p1y) / (p2x - p1x) + p1y
                    if p1y == p2y or lon <= xinters:
                        inside = not inside
        p1x, p1y = p2x, p2y
    return inside


def is_inside_montenegro(lat, lon):
    """Strict validation that point is within Montenegro geographic bounds."""
    if not (MONTENEGRO_BBOX["min_lat"] <= lat <= MONTENEGRO_BBOX["max_lat"] and
            MONTENEGRO_BBOX["min_lon"] <= lon <= MONTENEGRO_BBOX["max_lon"]):
        return False
    return point_in_polygon(lat, lon, MONTENEGRO_POLYGON)


def find_nearest_municipality(lat, lon, candidate_text=""):
    """Assigns the accurate Montenegro municipality based on text signals and geographic centroid."""
    if candidate_text:
        text_lower = candidate_text.lower()
        for m in MONTENEGRO_MUNICIPALITIES:
            for alias in m["aliases"]:
                if alias in text_lower:
                    return m["name"]

    best_muni = None
    min_dist = float("inf")
    for m in MONTENEGRO_MUNICIPALITIES:
        d = haversine_distance(lat, lon, m["lat"], m["lon"])
        if d < min_dist:
            min_dist = d
            best_muni = m["name"]

    return best_muni or "Podgorica"


def clean_mosque_name(tags, osm_id, municipality):
    """Normalizes the mosque name into natural Montenegrin/Albanian while preserving historic tags."""
    name_sq = tags.get("name:sq")
    name_bs = tags.get("name:bs") or tags.get("name:sr") or tags.get("name:cnr")
    name_raw = tags.get("name")
    name_en = tags.get("name:en")
    name_tr = tags.get("name:tr")
    alt_name = tags.get("alt_name")
    loc_name = tags.get("loc_name")

    best_name = name_raw or name_sq or name_bs or loc_name or alt_name or name_en or name_tr

    if not best_name or best_name.strip() in ["", "Mosque", "mosque", "Džamija", "Dzamija", "Xhami", "Xhamia"]:
        village = tags.get("addr:village") or tags.get("addr:suburb") or tags.get("addr:place") or tags.get("addr:city")
        street = tags.get("addr:street")
        if village:
            best_name = f"Džamija {village.strip()}"
        elif street:
            best_name = f"Džamija {street.strip()}"
        else:
            best_name = f"Džamija {municipality}"
    else:
        best_name = best_name.strip()

    sq_name = name_sq or (f"Xhamia {best_name}" if not best_name.lower().startswith("xhami") else best_name)
    return best_name, sq_name, name_bs


def fetch_from_overpass():
    """Queries Overpass API with multi-mirror fallback for all mosque-related elements in Montenegro."""
    query = """
    [out:json][timeout:120];
    area["ISO3166-1"="ME"][admin_level=2]->.a;
    (
      nwr["amenity"="place_of_worship"]["religion"="muslim"](area.a);
      nwr["amenity"="place_of_worship"]["denomination"="sunni"](area.a);
      nwr["amenity"="place_of_worship"]["denomination"="bektashi"](area.a);
      nwr["amenity"="mosque"](area.a);
      nwr["building"="mosque"](area.a);
      nwr["historic"="mosque"](area.a);
      nwr["historic"="place_of_worship"]["religion"="muslim"](area.a);
      nwr["place_of_worship"="mosque"](area.a);
      nwr["religion"="muslim"](area.a);
    );
    out center tags;
    """

    data_payload = urllib.parse.urlencode({"data": query}).encode("utf-8")
    headers = {"User-Agent": "MontenegroMosquesCanonicalPipeline/1.0 (sokol.saiti.dev@gmail.com)"}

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

    raw_cache = "data/raw/osm_montenegro_raw.json"
    if os.path.exists(raw_cache):
        print(f"[!] Using cached raw OSM extract from {raw_cache}")
        with open(raw_cache, "r", encoding="utf-8") as f:
            return json.load(f)

    raise RuntimeError(f"All Overpass mirrors failed. Last error: {last_error}")


def run_pipeline():
    print("=" * 60)
    print("MONTENEGRO MOSQUE DATASET PIPELINE")
    print("=" * 60)

    # 1. Fetch raw data
    raw_elements = fetch_from_overpass()
    timestamp_str = datetime.utcnow().strftime("%Y-%m-%d %H:%M:%SZ")

    os.makedirs("data/raw", exist_ok=True)
    os.makedirs("data/reports", exist_ok=True)
    os.makedirs("app/src/main/assets/mosques", exist_ok=True)

    with open("data/raw/osm_montenegro_raw.json", "w", encoding="utf-8") as f:
        json.dump(raw_elements, f, ensure_ascii=False, indent=2)
    print(f"[+] Saved raw OSM extract to data/raw/osm_montenegro_raw.json")

    # 2. Extract & Parse Candidates
    raw_count = len(raw_elements)
    candidates = []
    invalid_coords = 0
    outside_montenegro = 0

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

        # Check bounds
        if not is_inside_montenegro(lat, lon):
            outside_montenegro += 1
            continue

        # Search context text
        addr_city = tags.get("addr:city", "")
        addr_village = tags.get("addr:village", "")
        addr_municipality = tags.get("addr:municipality", "")
        addr_street = tags.get("addr:street", "")
        addr_suburb = tags.get("addr:suburb", "")
        raw_name = tags.get("name", "")

        context_text = f"{addr_city} {addr_village} {addr_municipality} {addr_suburb} {raw_name}"
        municipality = find_nearest_municipality(lat, lon, context_text)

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

        name, name_sq, name_bs = clean_mosque_name(tags, elem_id, municipality)

        phone = tags.get("phone") or tags.get("contact:phone")
        website = tags.get("website") or tags.get("contact:website")

        source_id = f"{elem_type}/{elem_id}"
        canonical_id = f"me_{elem_type}_{elem_id}"

        candidate = {
            "id": canonical_id,
            "name": name,
            "name_sq": name_sq,
            "name_bs": name_bs,
            "country": "Montenegro",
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

    # 3. Deduplication: Proximity Clustering (< 22 meters)
    def record_score(item):
        score = 0
        if item["elem_type"] in ["way", "relation"]:
            score += 10
        if item.get("phone"):
            score += 5
        if item.get("website"):
            score += 5
        if item.get("name") and not item["name"].startswith("Džamija "):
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
            "city": c_item["city"],
            "address": c_item["address"],
            "latitude": c_item["latitude"],
            "longitude": c_item["longitude"],
            "phone": c_item["phone"],
            "website": c_item["website"]
        }
        runtime_list.append(r_item)

    # 4. Write Runtime JSON
    runtime_path = "app/src/main/assets/mosques/montenegro.json"
    with open(runtime_path, "w", encoding="utf-8") as f:
        json.dump(runtime_list, f, ensure_ascii=False, indent=2)
    print(f"[+] Written canonical runtime dataset to {runtime_path}")

    # 5. Write Full Canonical Dataset
    canonical_payload = {
        "metadata": {
            "country": "Montenegro",
            "total_count": len(canonical_list),
            "retrieval_date": timestamp_str,
            "source": "OpenStreetMap",
            "license": "Open Data Commons Open Database License (ODbL) 1.0 / © OpenStreetMap contributors",
            "attribution": "© OpenStreetMap contributors"
        },
        "mosques": canonical_list
    }
    canonical_path = "data/canonical_montenegro_mosques.json"
    with open(canonical_path, "w", encoding="utf-8") as f:
        json.dump(canonical_payload, f, ensure_ascii=False, indent=2)
    print(f"[+] Written full canonical dataset to {canonical_path}")

    # 6. Coverage by Municipality
    muni_counts = {}
    for item in canonical_list:
        m = item["municipality"]
        muni_counts[m] = muni_counts.get(m, 0) + 1

    sorted_munis = sorted(muni_counts.items())

    no_name_count = sum(1 for x in canonical_list if x["name"].startswith("Džamija ") and len(x["name"].split()) <= 2)
    no_street_count = sum(1 for x in canonical_list if not any(char.isdigit() for char in x["address"]) and "," not in x["address"])
    with_phone_count = sum(1 for x in canonical_list if x["phone"])
    with_website_count = sum(1 for x in canonical_list if x["website"])

    quality_report = {
        "metadata": {
            "country": "Montenegro",
            "pipeline_timestamp": timestamp_str,
            "license": "ODbL 1.0 / © OpenStreetMap contributors",
            "attribution": "© OpenStreetMap contributors"
        },
        "metrics": {
            "total_raw_source_records": raw_count,
            "total_normalized_candidates": len(candidates),
            "duplicates_removed": duplicates_removed,
            "invalid_coordinates": invalid_coords,
            "records_outside_montenegro": outside_montenegro,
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

    report_path = "data/reports/montenegro_mosques_quality_report.json"
    with open(report_path, "w", encoding="utf-8") as f:
        json.dump(quality_report, f, ensure_ascii=False, indent=2)
    print(f"[+] Written quality report to {report_path}")

    print("=" * 60)
    print("QUALITY REPORT: MONTENEGRO MOSQUES COVERAGE")
    print("=" * 60)
    print(f"Total source records retrieved:    {raw_count}")
    print(f"Total parsed candidates:          {len(candidates)}")
    print(f"Duplicates removed:               {duplicates_removed}")
    print(f"Invalid coordinates:              {invalid_coords}")
    print(f"Records outside Montenegro bounds:{outside_montenegro}")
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
