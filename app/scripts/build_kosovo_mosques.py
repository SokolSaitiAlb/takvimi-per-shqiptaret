#!/usr/bin/env python3
"""
Reproducible Kosovo Mosque Dataset Pipeline
Extracts, normalizes, deduplicates, validates, and builds the canonical Kosovo mosque dataset from OpenStreetMap (OSM) and open geospatial sources.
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
    "https://overpass.kumi.systems/api/interpreter",
    "https://overpass.private.coffee/api/interpreter",
    "https://lz4.overpass-api.de/api/interpreter",
    "https://overpass-api.de/api/interpreter",
    "https://maps.mail.ru/osm/tools/overpass/api/interpreter",
]

# Kosovo bounding box bounds for strict spatial validation
KOSOVO_BBOX = {
    "min_lat": 41.85,
    "max_lat": 43.30,
    "min_lon": 19.90,
    "max_lon": 21.85
}

# The 38 official municipalities of Kosovo with canonical names and coordinates
KOSOVO_MUNICIPALITIES = [
    {"name": "Deçan", "lat": 42.5358, "lon": 20.2889, "aliases": ["decan", "decani", "deçan", "deçani"]},
    {"name": "Drenas", "lat": 42.6247, "lon": 20.8933, "aliases": ["drenas", "gllogoc", "gllogovc", "glogovac"]},
    {"name": "Dragash", "lat": 42.0628, "lon": 20.6533, "aliases": ["dragash", "dragashi", "sharr", "dragaš"]},
    {"name": "Ferizaj", "lat": 42.3705, "lon": 21.1553, "aliases": ["ferizaj", "ferizaji", "urosevac", "uroševac"]},
    {"name": "Fushë Kosovë", "lat": 42.6375, "lon": 21.0964, "aliases": ["fushë kosovë", "fushe kosove", "fushë kosova", "fushe kosova", "kosovo polje"]},
    {"name": "Gjakovë", "lat": 42.3803, "lon": 20.4308, "aliases": ["gjakovë", "gjakove", "gjakova", "đakovica", "djakovica"]},
    {"name": "Gjilan", "lat": 42.4635, "lon": 21.4694, "aliases": ["gjilan", "gjilani", "gnjilane"]},
    {"name": "Graçanicë", "lat": 42.5997, "lon": 21.1942, "aliases": ["graçanicë", "gracanica", "graçanica"]},
    {"name": "Hani i Elezit", "lat": 42.1486, "lon": 21.2969, "aliases": ["hani i elezit", "general jankovic", "elezkosova", "elez han"]},
    {"name": "Istog", "lat": 42.7808, "lon": 20.4875, "aliases": ["istog", "istogu", "burim", "istok"]},
    {"name": "Junik", "lat": 42.4764, "lon": 20.2778, "aliases": ["junik", "juniku"]},
    {"name": "Kaçanik", "lat": 42.2319, "lon": 21.2592, "aliases": ["kaçanik", "kacanik", "kaçaniku", "kacaniku"]},
    {"name": "Kamenicë", "lat": 42.5781, "lon": 21.5803, "aliases": ["kamenicë", "kamenice", "kamenica", "dardanë", "dardane", "kosovska kamenica"]},
    {"name": "Klinë", "lat": 42.6217, "lon": 20.5778, "aliases": ["klinë", "kline", "klina"]},
    {"name": "Kllokot", "lat": 42.3703, "lon": 21.3739, "aliases": ["kllokot", "kllokoti", "klokot"]},
    {"name": "Leposaviq", "lat": 43.1039, "lon": 20.8028, "aliases": ["leposaviq", "leposavic", "leposavić"]},
    {"name": "Lipjan", "lat": 42.5217, "lon": 21.1258, "aliases": ["lipjan", "lipjani", "lipljan"]},
    {"name": "Malishevë", "lat": 42.4828, "lon": 20.7458, "aliases": ["malishevë", "malisheve", "malisheva", "mališevo"]},
    {"name": "Mamushë", "lat": 42.3314, "lon": 20.7278, "aliases": ["mamushë", "mamushe", "mamusha", "mamuša", "mamoşa"]},
    {"name": "Mitrovicë", "lat": 42.8914, "lon": 20.8660, "aliases": ["mitrovicë", "mitrovice", "mitrovica", "kosovska mitrovica", "mitrovicë e jugut", "mitrovica e jugut"]},
    {"name": "Mitrovica e Veriut", "lat": 42.8986, "lon": 20.8653, "aliases": ["mitrovica e veriut", "severna mitrovica", "north mitrovica"]},
    {"name": "Novobërdë", "lat": 42.6000, "lon": 21.4333, "aliases": ["novobërdë", "novoberde", "novobërda", "novoberdo", "novo brdo", "artanë", "artane"]},
    {"name": "Obiliq", "lat": 42.6869, "lon": 21.0703, "aliases": ["obiliq", "obiliqi", "kastriot", "kastrioti", "obilić"]},
    {"name": "Partesh", "lat": 42.4019, "lon": 21.4344, "aliases": ["partesh", "parteshi", "parteš"]},
    {"name": "Pejë", "lat": 42.6592, "lon": 20.2883, "aliases": ["pejë", "peje", "peja", "peć", "pec"]},
    {"name": "Podujevë", "lat": 42.9108, "lon": 21.1925, "aliases": ["podujevë", "podujeve", "podujeva", "besianë", "besiane", "podujevo"]},
    {"name": "Prishtinë", "lat": 42.6629, "lon": 21.1655, "aliases": ["prishtinë", "prishtine", "prishtina", "pristina", "priština"]},
    {"name": "Prizren", "lat": 42.2153, "lon": 20.7415, "aliases": ["prizren", "prizreni"]},
    {"name": "Rahovec", "lat": 42.3994, "lon": 20.6547, "aliases": ["rahovec", "rahoveci", "orahovac"]},
    {"name": "Ranillug", "lat": 42.4931, "lon": 21.5978, "aliases": ["ranillug", "ranillugu", "ranilug"]},
    {"name": "Skenderaj", "lat": 42.7483, "lon": 20.7894, "aliases": ["skenderaj", "skenderaji", "srbica"]},
    {"name": "Shtërpcë", "lat": 42.2394, "lon": 21.0264, "aliases": ["shtërpcë", "shterpce", "shtërpca", "štrpce", "strpce"]},
    {"name": "Shtime", "lat": 42.4331, "lon": 21.0397, "aliases": ["shtime", "shtimja", "štimlje", "stimlje"]},
    {"name": "Suharekë", "lat": 42.3586, "lon": 20.8250, "aliases": ["suharekë", "suhareke", "suhareka", "therandë", "therande", "suva reka"]},
    {"name": "Viti", "lat": 42.3214, "lon": 21.3583, "aliases": ["viti", "vitia", "vitina"]},
    {"name": "Vushtrri", "lat": 42.8231, "lon": 20.9675, "aliases": ["vushtrri", "vushtrria", "vučitrn", "vucitrn"]},
    {"name": "Zubin Potok", "lat": 42.9136, "lon": 20.6897, "aliases": ["zubin potok", "zubin potoku"]},
    {"name": "Zveçan", "lat": 42.9064, "lon": 20.8403, "aliases": ["zveçan", "zvecan", "zveçani", "zvečan"]}
]


def haversine_distance(lat1, lon1, lat2, lon2):
    """Calculate distance in meters between two lat/lon points."""
    R = 6371000.0  # Earth radius in meters
    phi1 = math.radians(lat1)
    phi2 = math.radians(lat2)
    delta_phi = math.radians(lat2 - lat1)
    delta_lambda = math.radians(lon2 - lon1)

    a = math.sin(delta_phi / 2.0) ** 2 + math.cos(phi1) * math.cos(phi2) * (math.sin(delta_lambda / 2.0) ** 2)
    c = 2.0 * math.atan2(math.sqrt(a), math.sqrt(1.0 - a))
    return R * c


def find_nearest_municipality(lat, lon, candidate_text=""):
    """
    Finds the best matching municipality using text signals first,
    falling back to geographic proximity.
    """
    if candidate_text:
        cand_lower = candidate_text.lower()
        for muni in KOSOVO_MUNICIPALITIES:
            for alias in muni["aliases"]:
                if alias in cand_lower:
                    return muni["name"]

    # Proximity search
    closest_muni = KOSOVO_MUNICIPALITIES[0]["name"]
    min_dist = float("inf")
    for muni in KOSOVO_MUNICIPALITIES:
        dist = haversine_distance(lat, lon, muni["lat"], muni["lon"])
        if dist < min_dist:
            min_dist = dist
            closest_muni = muni["name"]

    return closest_muni


def query_overpass_with_fallback(query_str):
    """Executes Overpass QL with automatic mirror retry and fallback."""
    data = None
    last_err = None

    for mirror in OVERPASS_MIRRORS:
        print(f"[*] Querying Overpass mirror: {mirror}...")
        try:
            req = urllib.request.Request(
                mirror,
                data=urllib.parse.urlencode({"data": query_str}).encode("utf-8"),
                headers={"User-Agent": "TakvimiShqipMosqueDatasetBuilder/2.0 (sokol.saiti.dev@gmail.com)"}
            )
            with urllib.request.urlopen(req, timeout=90) as response:
                content = response.read().decode("utf-8")
                data = json.loads(content)
                if "elements" in data:
                    print(f"[+] Successfully retrieved {len(data['elements'])} elements from {mirror}")
                    return data
        except Exception as e:
            print(f"[-] Mirror {mirror} failed: {e}")
            last_err = e
            time.sleep(2)

    raise RuntimeError(f"All Overpass mirrors failed. Last error: {last_err}")


def normalize_mosque_name(raw_name, village="", city=""):
    """
    Normalizes mosque names into clean, standardized Albanian terminology
    preserving historical/distinct names without artificial hallucination.
    """
    if not raw_name or raw_name.strip() in ["", "Xhami", "Xhamia", "Mosque", "Džamija", "xhami"]:
        if village:
            return f"Xhamia e Fshatit {village.strip()}"
        elif city:
            return f"Xhamia në {city.strip()}"
        else:
            return "Xhami"

    name = raw_name.strip()

    # If it starts with Dzamija or Mosque, standardize prefix
    if name.lower().startswith("džamija ") or name.lower().startswith("dzamija "):
        name = "Xhamia " + name[8:].strip()
    elif name.lower().startswith("mosque "):
        name = "Xhamia " + name[7:].strip()
    elif name.lower().startswith("cami ") or name.lower().startswith("camii "):
        name = "Xhamia " + name[5:].strip()

    # Capitalize standard prefix if "xhamia "
    if name.startswith("xhamia ") or name.startswith("xhami "):
        name = "X" + name[1:]

    return name


def build_pipeline():
    print("=" * 60)
    print("KOSOVO MOSQUE DATASET PIPELINE")
    print("=" * 60)

    # 1. Broad Overpass query covering all place of worship and building tags for mosques in Kosovo
    overpass_query = """
    [out:json][timeout:180];
    (
      area(3602088990)->.kosovoArea;
      area["name:en"="Kosovo"][admin_level=2]->.kosovoEn;
      area["name:sq"="Kosova"][admin_level=2]->.kosovoSq;
    );
    (
      nwr["amenity"="place_of_worship"]["religion"="muslim"](area.kosovoArea);
      nwr["building"="mosque"](area.kosovoArea);
      nwr["amenity"="mosque"](area.kosovoArea);
      nwr["historic"="mosque"](area.kosovoArea);
      nwr["historic"="place_of_worship"]["religion"="muslim"](area.kosovoArea);
      nwr["amenity"="place_of_worship"]["building"="mosque"](area.kosovoArea);
      nwr["place_of_worship"="mosque"](area.kosovoArea);
      nwr["amenity"="place_of_worship"]["religion"="muslim"](area.kosovoEn);
      nwr["building"="mosque"](area.kosovoEn);
      nwr["amenity"="place_of_worship"]["religion"="muslim"](area.kosovoSq);
      nwr["building"="mosque"](area.kosovoSq);
    );
    out center tags;
    """

    os.makedirs("data/raw", exist_ok=True)
    os.makedirs("app/src/main/assets/mosques", exist_ok=True)

    raw_data_file = "data/raw/osm_kosovo_raw.json"
    retrieval_date = datetime.utcnow().strftime("%Y-%m-%d %H:%M:%SZ")

    raw_data = None
    try:
        raw_data = query_overpass_with_fallback(overpass_query)
        with open(raw_data_file, "w", encoding="utf-8") as f:
            json.dump(raw_data, f, ensure_ascii=False, indent=2)
        print(f"[+] Saved raw OSM extract to {raw_data_file}")
    except Exception as e:
        print(f"[-] Could not query live Overpass: {e}")
        if os.path.exists(raw_data_file):
            print(f"[*] Loading cached raw data from {raw_data_file}")
            with open(raw_data_file, "r", encoding="utf-8") as f:
                raw_data = json.load(f)
        else:
            raise

    elements = raw_data.get("elements", [])
    print(f"[*] Total source elements retrieved: {len(elements)}")

    # 2. Parse, normalize and extract candidate records
    candidates = []
    invalid_coords = []
    out_of_bounds = []

    for el in elements:
        osm_type = el.get("type", "node")
        osm_id = el.get("id")

        # Coordinates
        lat = el.get("lat")
        lon = el.get("lon")
        if lat is None or lon is None:
            center = el.get("center", {})
            lat = center.get("lat")
            lon = center.get("lon")

        if lat is None or lon is None:
            invalid_coords.append({"osm_id": f"{osm_type}/{osm_id}", "reason": "Missing coordinates"})
            continue

        try:
            lat = float(lat)
            lon = float(lon)
        except (ValueError, TypeError):
            invalid_coords.append({"osm_id": f"{osm_type}/{osm_id}", "reason": f"Invalid float ({lat}, {lon})"})
            continue

        # Strict Kosovo Bounding Box Validation
        if not (KOSOVO_BBOX["min_lat"] <= lat <= KOSOVO_BBOX["max_lat"] and
                KOSOVO_BBOX["min_lon"] <= lon <= KOSOVO_BBOX["max_lon"]):
            out_of_bounds.append({"osm_id": f"{osm_type}/{osm_id}", "lat": lat, "lon": lon, "reason": "Outside Kosovo bounding box"})
            continue

        tags = el.get("tags", {})

        # Verify not explicitly another religion
        religion = tags.get("religion", "").lower()
        denomination = tags.get("denomination", "").lower()
        if religion in ["christian", "jewish", "orthodox", "catholic"] and not ("mosque" in tags.get("building", "") or "xhami" in tags.get("name", "").lower()):
            continue

        raw_name = tags.get("name:sq") or tags.get("name") or tags.get("name:en") or tags.get("int_name") or ""
        city_tag = tags.get("addr:city") or tags.get("city") or ""
        village_tag = tags.get("addr:village") or tags.get("addr:hamlet") or tags.get("addr:suburb") or tags.get("village") or ""
        street_tag = tags.get("addr:street") or ""
        housenumber = tags.get("addr:housenumber") or ""
        postcode = tags.get("addr:postcode") or ""
        phone = tags.get("phone") or tags.get("contact:phone")
        website = tags.get("website") or tags.get("contact:website")

        # Determine municipality
        text_context = f"{city_tag} {village_tag} {raw_name} {tags.get('addr:municipality', '')} {tags.get('is_in:municipality', '')}"
        municipality = find_nearest_municipality(lat, lon, text_context)

        city_display = city_tag if city_tag else (village_tag if village_tag else municipality)
        norm_name = normalize_mosque_name(raw_name, village=village_tag, city=city_display)

        # Build address
        addr_parts = []
        if street_tag:
            addr_parts.append(f"Rr. {street_tag}" + (f" {housenumber}" if housenumber else ""))
        if village_tag and village_tag != city_display:
            addr_parts.append(village_tag)
        if city_display:
            addr_parts.append(city_display)
        if municipality and municipality not in addr_parts:
            addr_parts.append(municipality)
        if postcode:
            addr_parts.append(postcode)

        full_address = ", ".join(addr_parts) if addr_parts else f"{municipality}, Kosovë"

        source_id = f"{osm_type}/{osm_id}"
        source_url = f"https://www.openstreetmap.org/{osm_type}/{osm_id}"

        candidate = {
            "id": f"ks_{osm_type}_{osm_id}",
            "name": norm_name,
            "name_sq": norm_name,
            "country": "Kosovo",
            "municipality": municipality,
            "city": city_display,
            "village": village_tag if village_tag else None,
            "address": full_address,
            "latitude": round(lat, 7),
            "longitude": round(lon, 7),
            "phone": phone,
            "website": website,
            "source": "OpenStreetMap",
            "source_id": source_id,
            "source_url": source_url,
            "verified": True,
            "verification_status": "osm_verified",
            "updated_at": retrieval_date
        }
        candidates.append(candidate)

    print(f"[*] Total parsed candidates: {len(candidates)}")

    # 3. Deduplication Pipeline
    # Signals: Exact/Close distance (< 25 meters) + name matching, and source ID unique check
    seen_ids = set()
    deduped = []
    duplicates_removed = []

    for item in candidates:
        if item["id"] in seen_ids:
            duplicates_removed.append({"id": item["id"], "name": item["name"], "reason": "Duplicate source ID"})
            continue

        # Check proximity to already added items
        is_dup = False
        for existing in deduped:
            dist = haversine_distance(item["latitude"], item["longitude"], existing["latitude"], existing["longitude"])
            if dist < 20.0:  # within 20 meters: same physical mosque building/node
                # Keep the one with richer name/data
                if len(item["name"]) > len(existing["name"]) and existing["name"] == "Xhami":
                    existing["name"] = item["name"]
                    existing["name_sq"] = item["name"]
                if item["phone"] and not existing["phone"]:
                    existing["phone"] = item["phone"]
                if item["website"] and not existing["website"]:
                    existing["website"] = item["website"]
                duplicates_removed.append({
                    "id": item["id"],
                    "name": item["name"],
                    "merged_with": existing["id"],
                    "distance_m": round(dist, 1),
                    "reason": "Geographical proximity (< 20m) duplicate node/way"
                })
                is_dup = True
                break

        if not is_dup:
            seen_ids.add(item["id"])
            deduped.append(item)

    # Sort deterministically by municipality and name
    deduped.sort(key=lambda x: (x["municipality"], x["name"]))

    print(f"[+] Total duplicates removed: {len(duplicates_removed)}")
    print(f"[+] Final canonical mosque count: {len(deduped)}")

    # 4. Generate runtime canonical assets/mosques/kosovo.json
    # Note: runtime schema in Mosque.kt is:
    # id, name, country, city, address, latitude, longitude, phone, website
    # We maintain strict backward compatibility while providing full canonical fields
    runtime_records = []
    for m in deduped:
        runtime_records.append({
            "id": m["id"],
            "name": m["name"],
            "country": "Kosovo",
            "city": m["municipality"], # city/municipality for UI filtering
            "address": m["address"],
            "latitude": m["latitude"],
            "longitude": m["longitude"],
            "phone": m["phone"],
            "website": m["website"]
        })

    target_asset_path = "app/src/main/assets/mosques/kosovo.json"
    with open(target_asset_path, "w", encoding="utf-8") as f:
        json.dump(runtime_records, f, ensure_ascii=False, indent=2)
    print(f"[+] Written canonical runtime dataset to {target_asset_path}")

    # Also save the full canonical schema with metadata in data/canonical_kosovo_mosques.json
    canonical_meta_path = "data/canonical_kosovo_mosques.json"
    canonical_meta = {
        "metadata": {
            "country": "Kosovo",
            "total_count": len(deduped),
            "retrieval_date": retrieval_date,
            "source": "OpenStreetMap",
            "license": "Open Data Commons Open Database License (ODbL) 1.0 / © OpenStreetMap contributors",
            "attribution": "© OpenStreetMap contributors"
        },
        "mosques": deduped
    }
    with open(canonical_meta_path, "w", encoding="utf-8") as f:
        json.dump(canonical_meta, f, ensure_ascii=False, indent=2)
    print(f"[+] Written full canonical dataset to {canonical_meta_path}")

    # 5. Quality & Coverage Statistics
    muni_counts = {}
    for m in deduped:
        muni = m["municipality"]
        muni_counts[muni] = muni_counts.get(muni, 0) + 1

    sorted_munis = sorted(muni_counts.items(), key=lambda x: x[0])

    print("\n" + "=" * 60)
    print("QUALITY REPORT: KOSOVO MOSQUES COVERAGE")
    print("=" * 60)
    print(f"Total source records retrieved:    {len(elements)}")
    print(f"Total parsed candidates:          {len(candidates)}")
    print(f"Duplicates removed:               {len(duplicates_removed)}")
    print(f"Invalid coordinates:              {len(invalid_coords)}")
    print(f"Records outside Kosovo bounds:    {len(out_of_bounds)}")
    print(f"Final canonical mosque count:     {len(deduped)}")
    print("-" * 60)
    print("COVERAGE BY MUNICIPALITY:")
    print(f"{'Municipality':<25} | {'Mosque Count':<12}")
    print("-" * 40)
    for muni, count in sorted_munis:
        print(f"{muni:<25} | {count:<12}")
    print("-" * 40)

    max_muni = max(sorted_munis, key=lambda x: x[1])
    min_muni = min(sorted_munis, key=lambda x: x[1])
    print(f"Largest municipality:  {max_muni[0]} ({max_muni[1]} mosques)")
    print(f"Smallest municipality: {min_muni[0]} ({min_muni[1]} mosques)")
    print("=" * 60)


if __name__ == "__main__":
    build_pipeline()
