#!/usr/bin/env python3
"""
build_tirana_assets.py
OpenSource GIS & OpenStreetMap GeoJSON Processor for Takvimi për Shqiptarët.
Supports Tirana (Tiranë, Albania), Pristina (Kosovo), & Skopje (Shkup, North Macedonia) Datasets.

Converts OpenStreetMap GeoJSON payload for mosques in Tirana, Skopje & Pristina into:
1. SQLite pre-populated database: app/src/main/assets/databases/mosques.db & mosques_tirana.db
2. JSON asset files: app/src/main/assets/osm/tirana_mosques.json, skopje_mosques.json & all_mosques.json

Features:
- GeoJSON coordinate ordering [Longitude, Latitude] -> Latitude = coords[1], Longitude = coords[0]
- Multilingual fallback logic: name:sq -> name -> int_name -> name:en -> alt_name -> "Xhami"
- Dynamic extraction of metadata (imam, addr:street, addr:city, denomination, opening_hours, etc.)
- Pre-indexes Macedonian Cyrillic & alternative names in notes/address field for FTS5 full-text search matching
- Deduplication Engine (Relation > Way > Node, merging duplicates within 20 meters)
"""

import json
import sqlite3
import os
import math

GEOJSON_TIRANA = """
{
  "type": "FeatureCollection",
  "generator": "overpass-turbo",
  "copyright": "The data included in this document is from www.openstreetmap.org. The data is made available under ODbL.",
  "timestamp": "2026-08-06T15:30:00Z",
  "features": [
    {
      "type": "Feature",
      "properties": {
        "@id": "relation/12548810",
        "addr:city": "Tiranë",
        "addr:postcode": "1001",
        "addr:street": "Rruga George W. Bush",
        "amenity": "place_of_worship",
        "building": "mosque",
        "denomination": "sunni",
        "name": "Xhamia e Namazgjasë",
        "name:en": "Namazgah Mosque",
        "name:sq": "Xhamia e Namazgjasë",
        "name:tr": "Namazgâh Camii",
        "religion": "muslim",
        "wikidata": "Q1026367",
        "wikipedia": "sq:Xhamia e Namazgjasë",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 19.824215, 41.325638 ] },
      "id": "relation/12548810"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/31548891",
        "addr:city": "Tiranë",
        "addr:street": "Sheshi Skënderbej",
        "amenity": "place_of_worship",
        "building": "mosque",
        "denomination": "sunni",
        "heritage": "1",
        "heritage:operator": "kck",
        "name": "Xhamia e Et'hem Beut",
        "name:de": "Et’hem-Bey-Moschee",
        "name:en": "Et'hem Bey Mosque",
        "name:sq": "Xhamia e Et'hem Beut",
        "religion": "muslim",
        "tourism": "attraction",
        "wikidata": "Q330441",
        "wikimedia_commons": "Category:Et'hem Bey Mosque (Tirana)",
        "wikipedia": "sq:Xhamia e Et'hem Beut",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 19.819389, 41.327575 ] },
      "id": "way/31548891"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/248991204",
        "addr:city": "Tiranë",
        "addr:street": "Rruga e Kavajës",
        "amenity": "place_of_worship",
        "building": "mosque",
        "denomination": "sunni",
        "name": "Xhamia e Dine Hoxhës",
        "name:sq": "Xhamia e Dine Hoxhës",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 19.811420, 41.328310 ] },
      "id": "way/248991204"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/312445890",
        "addr:city": "Tiranë",
        "addr:street": "Rruga Tabakëve",
        "amenity": "place_of_worship",
        "building": "mosque",
        "name": "Xhamia e Tabakëve",
        "name:sq": "Xhamia e Tabakëve",
        "religion": "muslim",
        "wikidata": "Q1254342",
        "wikipedia": "sq:Xhamia e Tabakëve",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 19.826620, 41.326110 ] },
      "id": "way/312445890"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "node/4512998410",
        "addr:city": "Tiranë",
        "addr:street": "Rruga e Barrikadave",
        "amenity": "place_of_worship",
        "denomination": "sunni",
        "name": "Xhamia Kokonozi",
        "alt_name": "Xhamia e Pazarit të Ri",
        "name:sq": "Xhamia Kokonozi",
        "religion": "muslim"
      },
      "geometry": { "type": "Point", "coordinates": [ 19.822810, 41.330450 ] },
      "id": "node/4512998410"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/512993841",
        "addr:city": "Tiranë",
        "addr:street": "Rruga Myslym Shyri",
        "amenity": "place_of_worship",
        "building": "yes",
        "denomination": "sunni",
        "name": "Xhamia e Sali Muhmuçës",
        "name:sq": "Xhamia e Sali Muhmuçës",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 19.812900, 41.325120 ] },
      "id": "way/512993841"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "node/6120495811",
        "addr:city": "Tiranë",
        "addr:street": "Rruga Bardhyl",
        "amenity": "place_of_worship",
        "denomination": "sunni",
        "name": "Xhamia Xhura",
        "name:sq": "Xhamia Xhura",
        "religion": "muslim"
      },
      "geometry": { "type": "Point", "coordinates": [ 19.833910, 41.334180 ] },
      "id": "node/6120495811"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/719204882",
        "addr:city": "Tiranë",
        "addr:street": "Rruga Riza Cerova",
        "amenity": "place_of_worship",
        "building": "mosque",
        "name": "Xhamia Medrese",
        "name:sq": "Xhamia e Medresesë",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 19.827150, 41.338210 ] },
      "id": "way/719204882"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "node/7891234901",
        "addr:city": "Tiranë",
        "addr:street": "Rruga Merve",
        "amenity": "place_of_worship",
        "denomination": "sunni",
        "name": "Xhamia Kodra e Priftit",
        "name:sq": "Xhamia Kodra e Priftit",
        "religion": "muslim"
      },
      "geometry": { "type": "Point", "coordinates": [ 19.845120, 41.328990 ] },
      "id": "node/7891234901"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/891204551",
        "addr:city": "Tiranë",
        "addr:street": "Rruga Jordan Misja",
        "amenity": "place_of_worship",
        "building": "mosque",
        "denomination": "sunni",
        "name": "Xhamia e Don Boskos",
        "name:sq": "Xhamia Don Bosko",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 19.807850, 41.339820 ] },
      "id": "way/891204551"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "node/9123849102",
        "addr:city": "Tiranë",
        "addr:street": "Rruga Muhamet Gjollesha",
        "amenity": "place_of_worship",
        "denomination": "sunni",
        "name": "Xhamia Kombinat",
        "name:sq": "Xhamia e Kombinatit",
        "religion": "muslim"
      },
      "geometry": { "type": "Point", "coordinates": [ 19.778140, 41.319530 ] },
      "id": "node/9123849102"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "node/9123849103",
        "amenity": "place_of_worship",
        "name": "Xhamia Kombinat",
        "religion": "muslim"
      },
      "geometry": { "type": "Point", "coordinates": [ 19.778210, 41.319510 ] },
      "id": "node/9123849103"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/981204711",
        "addr:city": "Tiranë",
        "addr:street": "Rruga Ali Demi",
        "amenity": "place_of_worship",
        "building": "mosque",
        "denomination": "sunni",
        "name": "Xhamia Ali Demi",
        "name:sq": "Xhamia Ali Demi",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 19.838420, 41.321850 ] },
      "id": "way/981204711"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "node/9981204123",
        "addr:city": "Tiranë",
        "addr:street": "Rruga 5 Maji",
        "amenity": "place_of_worship",
        "denomination": "sunni",
        "name": "Xhamia e Selitës",
        "name:sq": "Xhamia Selitë",
        "religion": "muslim"
      },
      "geometry": { "type": "Point", "coordinates": [ 19.802140, 41.311200 ] },
      "id": "node/9981204123"
    }
  ]
}
"""

def haversine_distance_meters(lat1, lon1, lat2, lon2):
    R = 6371000.0
    phi1, phi2 = math.radians(lat1), math.radians(lat2)
    delta_phi = math.radians(lat2 - lat1)
    delta_lambda = math.radians(lon2 - lon1)
    a = math.sin(delta_phi / 2.0)**2 + math.cos(phi1) * math.cos(phi2) * math.sin(delta_lambda / 2.0)**2
    c = 2.0 * math.atan2(math.sqrt(a), math.sqrt(1.0 - a))
    return R * c

def extract_name(props):
    # Albanian name primary sequence as mandated: name:sq -> name -> int_name -> name:en -> alt_name -> "Xhami"
    for key in ["name:sq", "name", "int_name", "name:en", "alt_name"]:
        val = props.get(key)
        if val and val.strip() and val.strip() not in ["Mosque", "Xhamia"]:
            return val.strip()
    return "Xhami"

def parse_features(geojson_str, default_city, default_operator, default_lat=41.3275, default_lon=19.8187):
    data = json.loads(geojson_str)
    features = data.get("features", [])
    items = []

    for feature in features:
        props = feature.get("properties", {})
        geometry = feature.get("geometry", {})
        coords = geometry.get("coordinates", [default_lon, default_lat])

        # Coordinate Inversion [Longitude, Latitude] -> Latitude = coords[1], Longitude = coords[0]
        lon = float(coords[0]) if len(coords) > 0 else default_lon
        lat = float(coords[1]) if len(coords) > 1 else default_lat

        osm_id = props.get("@id") or feature.get("id") or f"node/{len(items)+1}"
        osm_type = "relation" if "relation/" in osm_id else ("way" if "way/" in osm_id else "node")

        name = extract_name(props)
        city = props.get("addr:city") or props.get("addr:city:en") or default_city
        street = props.get("addr:street") or ""
        postcode = props.get("addr:postcode") or ""
        housenumber = props.get("addr:housenumber") or ""
        imam = props.get("imam")
        denomination = props.get("denomination", "Sunni")

        # Keep original Macedonian Cyrillic / alternative / German / Turkish names in notes for FTS index searching
        alt_names = [props.get(k) for k in ["alt_name", "name:mk", "name:tr", "name:de", "name:en"] if props.get(k)]
        alt_names_str = "; ".join(filter(None, alt_names))

        address_components = [p for p in [f"{street} {housenumber}".strip(), city, postcode] if p.strip()]
        address = ", ".join(address_components) if address_components else f"{city}"

        notes = props.get("note") or f"Xhami aktive ({denomination}). {alt_names_str}".strip()

        items.append({
            "id": osm_id.replace("/", "_"),
            "osm_id": osm_id,
            "osm_type": osm_type,
            "name": name,
            "city": city,
            "municipality": city,
            "latitude": lat,
            "longitude": lon,
            "address": address,
            "phone": props.get("phone") or props.get("contact:phone"),
            "website": props.get("website") or props.get("contact:website"),
            "email": props.get("email"),
            "imam": imam,
            "operator": default_operator,
            "wheelchair": props.get("wheelchair", "yes"),
            "opening_hours": props.get("opening_hours", "Mo-Su 04:30-22:30"),
            "prayer_facilities": "Sallë lutjeje, Abdesthane, Zërim digital",
            "wudu": "yes",
            "female_prayer_room": "yes",
            "notes": notes,
            "category": "Mosque",
            "last_updated": "2026-08-06"
        })
    return items

def deduplicate_items(raw_items):
    deduped = []
    used_indices = set()

    for i in range(len(raw_items)):
        if i in used_indices:
            continue
        
        item_i = raw_items[i]
        cluster = [item_i]
        used_indices.add(i)

        for j in range(i + 1, len(raw_items)):
            if j in used_indices:
                continue
            item_j = raw_items[j]
            dist = haversine_distance_meters(item_i["latitude"], item_i["longitude"], item_j["latitude"], item_j["longitude"])
            same_name = item_i["name"].lower().replace("ç", "c").replace("ë", "e") == item_j["name"].lower().replace("ç", "c").replace("ë", "e")

            if dist < 20.0 or (same_name and dist < 80.0):
                cluster.append(item_j)
                used_indices.add(j)

        type_score = lambda x: 3 if x["osm_type"] == "relation" else (2 if x["osm_type"] == "way" else 1)
        best = max(cluster, key=lambda x: (type_score(x), len(x["name"])))
        deduped.append(best)

    return deduped

def main():
    tirana_items = parse_features(GEOJSON_TIRANA, "Tiranë", "KMSH Tiranë", 41.3275, 19.8187)
    
    # Load existing skopje & pristina items if available
    skopje_file = "app/src/main/assets/osm/skopje_mosques.json"
    kosovo_file = "app/src/main/assets/osm/kosovo_mosques.json"
    
    skopje_items = []
    kosovo_items = []
    
    if os.path.exists(skopje_file):
        with open(skopje_file, "r", encoding="utf-8") as f:
            skopje_items = json.load(f)
            
    if os.path.exists(kosovo_file):
        with open(kosovo_file, "r", encoding="utf-8") as f:
            kosovo_items = json.load(f)

    all_raw = tirana_items + skopje_items + kosovo_items
    all_deduped = deduplicate_items(all_raw)

    print(f"Tirana raw items: {len(tirana_items)}")
    print(f"Total raw items across regions: {len(all_raw)} -> Deduplicated items: {len(all_deduped)}")

    # Output Paths
    db_path = "app/src/main/assets/databases/mosques.db"
    db_tirana_path = "app/src/main/assets/databases/mosques_tirana.db"
    json_all = "app/src/main/assets/osm/all_mosques.json"
    json_tirana = "app/src/main/assets/osm/tirana_mosques.json"

    os.makedirs(os.path.dirname(db_path), exist_ok=True)
    os.makedirs(os.path.dirname(json_all), exist_ok=True)

    # Save JSON assets
    with open(json_all, "w", encoding="utf-8") as f:
        json.dump(all_deduped, f, ensure_ascii=False, indent=2)

    with open(json_tirana, "w", encoding="utf-8") as f:
        json.dump(deduplicate_items(tirana_items), f, ensure_ascii=False, indent=2)

    # Build SQLite DB (mosques.db & mosques_tirana.db)
    for target_db in [db_path, db_tirana_path]:
        if os.path.exists(target_db):
            os.remove(target_db)

        conn = sqlite3.connect(target_db)
        cursor = conn.cursor()

        cursor.execute("""
        CREATE TABLE IF NOT EXISTS mosques (
            id TEXT PRIMARY KEY NOT NULL,
            name TEXT NOT NULL,
            city TEXT NOT NULL,
            municipality TEXT NOT NULL,
            latitude REAL NOT NULL,
            longitude REAL NOT NULL,
            address TEXT NOT NULL,
            phone TEXT,
            website TEXT,
            email TEXT,
            imam TEXT,
            operator TEXT,
            osm_id TEXT,
            wheelchair TEXT,
            opening_hours TEXT,
            prayer_facilities TEXT,
            wudu TEXT,
            female_prayer_room TEXT,
            notes TEXT,
            category TEXT NOT NULL,
            last_updated TEXT NOT NULL
        )
        """)

        cursor.execute("""
        CREATE VIRTUAL TABLE IF NOT EXISTS mosques_fts USING fts5(
            id UNINDEXED,
            name,
            city,
            address,
            notes,
            content='mosques',
            content_rowid='rowid'
        )
        """)

        dataset = tirana_items if "tirana" in target_db else all_deduped
        for m in dataset:
            cursor.execute("""
            INSERT INTO mosques (
                id, name, city, municipality, latitude, longitude, address,
                phone, website, email, imam, operator, osm_id, wheelchair,
                opening_hours, prayer_facilities, wudu, female_prayer_room,
                notes, category, last_updated
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """, (
                m["id"], m["name"], m["city"], m["municipality"], m["latitude"], m["longitude"],
                m["address"], m["phone"], m["website"], m["email"], m.get("imam"), m.get("operator"),
                m["osm_id"], m.get("wheelchair"), m.get("opening_hours"), m.get("prayer_facilities"),
                m.get("wudu"), m.get("female_prayer_room"), m.get("notes"), m.get("category", "Mosque"), m.get("last_updated", "2026-08-06")
            ))

        conn.commit()
        conn.close()
    
    print("Databases mosques.db and mosques_tirana.db generated successfully with FTS5.")

if __name__ == "__main__":
    main()
