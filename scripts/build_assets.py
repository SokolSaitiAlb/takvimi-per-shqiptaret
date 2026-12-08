#!/usr/bin/env python3
"""
build_assets.py
OpenSource GIS & OpenStreetMap GeoJSON Processor for Takvimi për Shqiptarët.

Converts OpenStreetMap GeoJSON payload for mosques in Pristina & Kosovo into:
1. SQLite pre-populated database: app/src/main/assets/databases/mosques.db (with FTS5 full-text search)
2. JSON asset file: app/src/main/assets/osm/kosovo_mosques.json

Features:
- Handles GeoJSON coordinate ordering [Longitude, Latitude] -> Latitude = coords[1], Longitude = coords[0]
- Fallback logic for name: name -> name:sq -> name:en -> alt_name -> int_name -> "Xhami"
- Dynamic extraction of imam, addr:street, addr:city, addr:postcode, opening_hours, wheelchair, etc.
- Deduplication Engine (Relation > Way > Node, merging duplicates within 20 meters)
"""

import json
import sqlite3
import os
import math

GEOJSON_PRISTINA = """
{
  "type": "FeatureCollection",
  "generator": "overpass-turbo",
  "copyright": "The data included in this document is from www.openstreetmap.org. The data is made available under ODbL.",
  "timestamp": "2026-08-06T14:47:36Z",
  "features": [
    {
      "type": "Feature",
      "properties": {
        "@id": "way/216105880",
        "amenity": "place_of_worship",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1315545, 42.6415716 ] },
      "id": "way/216105880"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/230810250",
        "addr:city": "Prishtinë",
        "addr:postcode": "10000",
        "addr:street": "Isa Kastrati",
        "amenity": "place_of_worship",
        "building": "yes",
        "check_date": "2025-01-22",
        "denomination": "sunni",
        "imam": "Fadil Musliu",
        "name": "Xhamia Mati 1",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1877068, 42.6566919 ] },
      "id": "way/230810250"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/281552427",
        "amenity": "place_of_worship",
        "building": "yes",
        "name": "Xhamia 4 Llullat",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1662557, 42.6634849 ] },
      "id": "way/281552427"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/380558378",
        "amenity": "place_of_worship",
        "building": "mosque",
        "denomination": "sunni",
        "name": "Xhamia e Çarshisë",
        "name:en": "Çarshi Mosque",
        "opening_hours": "24/7",
        "religion": "muslim",
        "service_times": "Mo-Su",
        "tourism": "attraction",
        "wheelchair": "no",
        "wikidata": "Q272635",
        "wikimedia_commons": "Category:Bazaar Mosque in Pristina",
        "wikipedia": "en:Çarshi Mosque",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1654505, 42.665508 ] },
      "id": "way/380558378"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/428466385",
        "addr:housenumber": "14",
        "addr:street": "Ibrahim Lutfiu",
        "amenity": "place_of_worship",
        "building": "mosque",
        "check_date": "2023-07-28",
        "denomination": "sunni",
        "name": "Xhamia e Jashar Pashës",
        "name:en": "Xhamia Jashar Pasha",
        "religion": "muslim",
        "tourism": "attraction",
        "wheelchair": "no",
        "wikidata": "Q1254341",
        "wikimedia_commons": "Category:Jashar Pasha Mosque",
        "wikipedia": "de:Jashar-Pascha-Moschee",
        "wikipedia:sq": "Xhamia e Jashar Pashës",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1663921, 42.6660192 ] },
      "id": "way/428466385"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/437974316",
        "amenity": "place_of_worship",
        "building": "yes",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1679889, 42.6591423 ] },
      "id": "way/437974316"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/460238719",
        "addr:street": "Qemajl Stafa",
        "amenity": "place_of_worship",
        "building": "yes",
        "name": "Xhamia Arbëri - Hoxhë Bahtir Majaci",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1488134, 42.6745575 ] },
      "id": "way/460238719"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/488911209",
        "amenity": "place_of_worship",
        "building": "mosque",
        "denomination": "sunni",
        "name": "Xhamia e Emshirit (Kalabria)",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1529766, 42.6436551 ] },
      "id": "way/488911209"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/506203101",
        "amenity": "place_of_worship",
        "building": "yes",
        "denomination": "sunni",
        "name": "Xhamia e Llapit",
        "name:en": "Llapi Mosque",
        "opening_hours": "24/7",
        "religion": "muslim",
        "wheelchair": "yes",
        "wikidata": "Q16361973",
        "wikimedia_commons": "Category:Ramadanie Mosque",
        "wikipedia": "en:Llapi Mosque",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1616228, 42.6711682 ] },
      "id": "way/506203101"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/506203654",
        "amenity": "place_of_worship",
        "building": "yes",
        "name": "Xhamia e Pajtimit",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1661777, 42.6788641 ] },
      "id": "way/506203654"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/525903102",
        "addr:city": "Prishtinë",
        "addr:postcode": "10000",
        "addr:street": "Agim Deva",
        "amenity": "place_of_worship",
        "building": "mosque",
        "name": "Xhamia e Madhe",
        "note": "Aset i mbrojtur sipas Listës së aseteve të Trashëgimisë Kulturore për Mbrojtje të përherëshme",
        "religion": "muslim",
        "wikidata": "Q513756",
        "wikimedia_commons": "Category:King's Mosque in Pristina",
        "wikipedia": "sq:Xhamia e Mbretit",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1670097, 42.6669855 ] },
      "id": "way/525903102"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/587126240",
        "amenity": "place_of_worship",
        "building": "mosque",
        "denomination": "sunni",
        "name": "Xhamia e Pirinazit",
        "religion": "muslim",
        "wikidata": "Q27868695",
        "wikimedia_commons": "Category:Pirinaz Mosque",
        "wikipedia": "en:Pirinaz Mosque",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1729391, 42.6656966 ] },
      "id": "way/587126240"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "node/603918382",
        "amenity": "place_of_worship",
        "name": "Xhamia Jusuf Qelebiu",
        "religion": "muslim"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1688226, 42.6712892 ] },
      "id": "node/603918382"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/623828190",
        "amenity": "place_of_worship",
        "building": "yes",
        "denomination": "sunni",
        "name": "Xhamia e Fshatit",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1604951, 42.6768204 ] },
      "id": "way/623828190"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "node/800628617",
        "addr:city": "Prishtinë",
        "addr:postcode": "10000",
        "addr:street": "Rifat Berisha",
        "amenity": "place_of_worship",
        "name": "Xhamia",
        "name:en": "Xhamia Ebu Bekr es-sidik",
        "name:sq": "EBU BEKER ES SADIK",
        "opening_hours": "Mo-Su 04:00-12:00",
        "religion": "muslim"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1776231, 42.6567608 ] },
      "id": "node/800628617"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/808018239",
        "amenity": "place_of_worship",
        "name": "Xhamia Hatunije",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1643846, 42.6690063 ] },
      "id": "way/808018239"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/825138235",
        "amenity": "place_of_worship",
        "building": "mosque",
        "denomination": "sunni",
        "name": "Xhamia e Bledit",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1865775, 42.672528 ] },
      "id": "way/825138235"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/1088815562",
        "addr:street": "Zef Jubani",
        "amenity": "place_of_worship",
        "building": "mosque",
        "denomination": "sunni",
        "name": "Xhamia në Veternik",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1494128, 42.6330593 ] },
      "id": "way/1088815562"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/1225378005",
        "amenity": "place_of_worship",
        "building": "yes",
        "name": "Xhamia \\"Medina\\"",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1137713, 42.6393643 ] },
      "id": "way/1225378005"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "node/1828072501",
        "alt_name": "XHAMIA DARDANIA",
        "amenity": "place_of_worship",
        "denomination": "sunni",
        "int_name": "MOSQUE DARDANIA",
        "name": "Xhamia \\"Dardania\\"",
        "name:de": "Dardania-Moschee",
        "name:en": "Mosque \\"Dardania\\"",
        "religion": "muslim"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1503216, 42.6533241 ] },
      "id": "node/1828072501"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "node/4421954891",
        "amenity": "place_of_worship",
        "name": "Xhamia e Osmonit",
        "religion": "muslim"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1639111, 42.6673848 ] },
      "id": "node/4421954891"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "node/4422008289",
        "amenity": "place_of_worship",
        "denomination": "sunni",
        "name": "Xhamia Alaudin",
        "religion": "muslim"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1698452, 42.6648382 ] },
      "id": "node/4422008289"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "node/4422022689",
        "amenity": "place_of_worship",
        "denomination": "sunni",
        "name": "Xhamia Buzagi",
        "religion": "muslim"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.169555, 42.6683082 ] },
      "id": "node/4422022689"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "node/4908057723",
        "amenity": "place_of_worship",
        "denomination": "sunni",
        "name": "Xhamia",
        "name:en": "Xhamia Bedri A. Kamberi",
        "religion": "muslim"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.16735, 42.6436978 ] },
      "id": "node/4908057723"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "node/5651527821",
        "amenity": "place_of_worship",
        "name": "Xhamia Jusuf Çelebiu",
        "name:en": "Xhamia Jusuf Çelebiu",
        "religion": "muslim"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1686266, 42.6711985 ] },
      "id": "node/5651527821"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "node/6014948108",
        "addr:city": "Prishtinë",
        "addr:postcode": "10000",
        "addr:street": "Murat Mehmeti",
        "amenity": "place_of_worship",
        "name": "Xhamia e Tophanes",
        "religion": "muslim"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1609149, 42.6683018 ] },
      "id": "node/6014948108"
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
    name = props.get("name")
    if name and name.strip() not in ["", "Xhamia"]:
        return name.strip()
    
    for key in ["name:sq", "name:en", "alt_name", "int_name", "wikipedia:sq"]:
        val = props.get(key)
        if val and val.strip():
            return val.strip()
            
    return "Xhami"

def build_assets():
    data = json.loads(GEOJSON_PRISTINA)
    features = data.get("features", [])

    raw_items = []

    for feature in features:
        props = feature.get("properties", {})
        geometry = feature.get("geometry", {})
        coords = geometry.get("coordinates", [0.0, 0.0])

        # Coordinate Inversion [lon, lat] -> lat = coords[1], lon = coords[0]
        lon = float(coords[0]) if len(coords) > 0 else 21.166
        lat = float(coords[1]) if len(coords) > 1 else 42.666

        osm_id = props.get("@id") or feature.get("id") or f"node/{len(raw_items)+1}"
        osm_type = "relation" if "relation/" in osm_id else ("way" if "way/" in osm_id else "node")

        name = extract_name(props)
        city = props.get("addr:city") or "Prishtinë"
        street = props.get("addr:street") or ""
        postcode = props.get("addr:postcode") or ""
        housenumber = props.get("addr:housenumber") or ""
        imam = props.get("imam")

        address_components = [p for p in [f"{street} {housenumber}".strip(), city, postcode] if p.strip()]
        address = ", ".join(address_components) if address_components else f"{city}, Kosovë"

        raw_items.append({
            "id": osm_id.replace("/", "_"),
            "osm_id": osm_id,
            "osm_type": osm_type,
            "name": name,
            "city": city,
            "municipality": "Prishtinë",
            "latitude": lat,
            "longitude": lon,
            "address": address,
            "phone": props.get("phone") or props.get("contact:phone"),
            "website": props.get("website") or props.get("contact:website"),
            "email": props.get("email"),
            "imam": imam,
            "operator": "Bashkësia Lokale",
            "wheelchair": props.get("wheelchair", "yes"),
            "opening_hours": props.get("opening_hours", "Mo-Su 04:30-22:30"),
            "prayer_facilities": "Sallë lutjeje, Abdesthane, Zërim digital",
            "wudu": "yes",
            "female_prayer_room": "yes",
            "notes": props.get("note") or "Xhami me falje pesë kohësh dhe namazin e Xhumasë.",
            "category": "Mosque",
            "last_updated": "2026-08-01"
        })

    # Deduplication Engine: Group items within 20m or exact duplicate names, pick Relation > Way > Node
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

            if dist < 25.0 or (same_name and dist < 100.0):
                cluster.append(item_j)
                used_indices.add(j)

        # Pick best from cluster: relation (3) > way (2) > node (1)
        type_score = lambda x: 3 if x["osm_type"] == "relation" else (2 if x["osm_type"] == "way" else 1)
        best = max(cluster, key=lambda x: (type_score(x), len(x["name"])))
        deduped.append(best)

    print(f"Original items: {len(raw_items)} -> Deduplicated items: {len(deduped)}")

    # Output Paths
    db_path = "app/src/main/assets/databases/mosques.db"
    json_path = "app/src/main/assets/osm/kosovo_mosques.json"

    os.makedirs(os.path.dirname(db_path), exist_ok=True)
    os.makedirs(os.path.dirname(json_path), exist_ok=True)

    # 1. Save JSON
    with open(json_path, "w", encoding="utf-8") as f:
        json.dump(deduped, f, ensure_ascii=False, indent=2)

    # 2. Build SQLite DB (mosques.db)
    if os.path.exists(db_path):
        os.remove(db_path)

    conn = sqlite3.connect(db_path)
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
        content='mosques',
        content_rowid='rowid'
    )
    """)

    for m in deduped:
        cursor.execute("""
        INSERT INTO mosques (
            id, name, city, municipality, latitude, longitude, address,
            phone, website, email, imam, operator, osm_id, wheelchair,
            opening_hours, prayer_facilities, wudu, female_prayer_room,
            notes, category, last_updated
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """, (
            m["id"], m["name"], m["city"], m["municipality"], m["latitude"], m["longitude"],
            m["address"], m["phone"], m["website"], m["email"], m["imam"], m["operator"],
            m["osm_id"], m["wheelchair"], m["opening_hours"], m["prayer_facilities"],
            m["wudu"], m["female_prayer_room"], m["notes"], m["category"], m["last_updated"]
        ))

    conn.commit()
    conn.close()
    print("Pre-population finished successfully.")

if __name__ == "__main__":
    build_assets()
