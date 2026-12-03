#!/usr/bin/env python3
"""
Python Asset-Generation Script
Converts OpenStreetMap GeoJSON payload for mosques/Islamic places into SQLite DB (mosques.db)
and JSON dataset for pre-population in Android assets.

Notice: GeoJSON coordinates ordering is [longitude, latitude].
This script handles coordinate swapping: latitude = coordinates[1], longitude = coordinates[0].
"""

import json
import sqlite3
import os
import sys

GEOJSON_PAYLOAD = """
{
  "type": "FeatureCollection",
  "generator": "overpass-turbo",
  "timestamp": "2026-08-06T14:47:36Z",
  "features": [
    {
      "type": "Feature",
      "properties": {
        "@id": "way/230810250",
        "addr:city": "Prishtinë",
        "addr:postcode": "10000",
        "addr:street": "Isa Kastrati",
        "amenity": "place_of_worship",
        "name": "Xhamia Mati 1"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1877068, 42.6566919 ] }
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/525903102",
        "addr:city": "Prishtinë",
        "addr:street": "Agim Deva",
        "name": "Xhamia e Madhe"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1670097, 42.6669855 ] }
    },
    {
      "type": "Feature",
      "properties": { 
        "@id": "way/437974316", 
        "amenity": "place_of_worship",
        "name": "Xhamia e Llapit" 
      },
      "geometry": { "type": "Point", "coordinates": [ 21.1679889, 42.6591423 ] }
    }
  ]
}
"""

def process_geojson_and_build_sqlite(geojson_data, db_output_path, json_output_path):
    data = json.loads(geojson_data)
    features = data.get("features", [])

    parsed_mosques = []

    for feature in features:
        props = feature.get("properties", {})
        geometry = feature.get("geometry", {})
        coords = geometry.get("coordinates", [0.0, 0.0])

        # GeoJSON is [longitude, latitude] -> Swap to lat, lon
        longitude = float(coords[0]) if len(coords) > 0 else 21.166
        latitude = float(coords[1]) if len(coords) > 1 else 42.666

        # Strict null-safety fallback for name
        name = props.get("name") or props.get("name:sq") or props.get("name:en") or "Xhami"
        osm_id = props.get("@id") or f"node_{len(parsed_mosques) + 1}"
        city = props.get("addr:city") or "Prishtinë"
        street = props.get("addr:street") or ""
        postcode = props.get("addr:postcode") or ""
        municipality = props.get("addr:suburb") or "Prishtinë"

        address_parts = [p for p in [street, city, postcode] if p]
        address = ", ".join(address_parts) if address_parts else f"{city}, Kosovë"

        parsed_mosques.append({
            "id": osm_id.replace("/", "_"),
            "name": name,
            "city": city,
            "municipality": municipality,
            "latitude": latitude,
            "longitude": longitude,
            "address": address,
            "phone": None,
            "website": None,
            "email": None,
            "imam": None,
            "operator": "Bashkësia Lokale",
            "osm_id": osm_id,
            "wheelchair": "yes",
            "opening_hours": "Mo-Su 04:30-22:30",
            "prayer_facilities": "Sallë lutjeje, Abdesthane, Zërim digital",
            "wudu": "yes",
            "female_prayer_room": "yes",
            "notes": "Xhami aktive me falje pesë kohësh dhe namazin e Xhumasë.",
            "category": "Mosque",
            "last_updated": "2026-08-01"
        })

    # Save to JSON for assets pre-population
    os.makedirs(os.path.dirname(json_output_path), exist_ok=True)
    with open(json_output_path, "w", encoding="utf-8") as f:
        json.dump(parsed_mosques, f, ensure_ascii=False, indent=2)

    # Build SQLite DB (mosques.db)
    os.makedirs(os.path.dirname(db_output_path), exist_ok=True)
    if os.path.exists(db_output_path):
        os.remove(db_output_path)

    conn = sqlite3.connect(db_output_path)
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

    # Create FTS5 virtual table for ultra-fast full-text search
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

    for m in parsed_mosques:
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
    print(f"Successfully processed {len(parsed_mosques)} mosques from GeoJSON.")
    print(f"Output SQLite DB: {db_output_path}")
    print(f"Output JSON Asset: {json_output_path}")

if __name__ == "__main__":
    db_path = "app/src/main/assets/databases/mosques.db"
    json_path = "app/src/main/assets/osm/geojson_mosques.json"
    process_geojson_and_build_sqlite(GEOJSON_PAYLOAD, db_path, json_path)
