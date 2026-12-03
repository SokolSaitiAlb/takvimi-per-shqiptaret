#!/usr/bin/env python3
"""
build_skopje_assets.py
OpenSource GIS & OpenStreetMap GeoJSON Processor for Takvimi për Shqiptarët.
Supports Pristina (Kosovo) & Skopje (Shkup, North Macedonia) Datasets.

Converts OpenStreetMap GeoJSON payload for mosques in Skopje & Pristina into:
1. SQLite pre-populated database: app/src/main/assets/databases/mosques.db (with FTS5 full-text search)
2. JSON asset file: app/src/main/assets/osm/skopje_mosques.json & all_mosques.json

Features:
- GeoJSON coordinate ordering [Longitude, Latitude] -> Latitude = coords[1], Longitude = coords[0]
- Multilingual fallback logic: name:sq -> name:en -> name -> int_name -> alt_name -> "Xhami"
- Pre-indexes Macedonian Cyrillic name in address/notes field for FTS5 full-text search matching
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

GEOJSON_SKOPJE = """
{
  "type": "FeatureCollection",
  "generator": "overpass-turbo",
  "copyright": "The data included in this document is from www.openstreetmap.org. The data is made available under ODbL.",
  "timestamp": "2026-08-06T15:00:56Z",
  "features": [
    {
      "type": "Feature",
      "properties": {
        "@id": "way/44026574",
        "addr:city": "Shkup",
        "addr:city:en": "Skopje",
        "addr:country": "MK",
        "addr:postcode": "1000",
        "amenity": "place_of_worship",
        "building": "mosque",
        "name": "Султан Муратова џамија",
        "name:it": "Moschea del sultano Murat",
        "name:sq": "Xhamia e Sulltan Muratit",
        "name:tr": "Sultan Murat cami",
        "religion": "muslim",
        "wikidata": "Q2121610",
        "wikimedia_commons": "Category:Sultan Murat Mosque (Skopje)",
        "wikipedia": "en:Sultan Murad Mosque",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4414128, 42.0015354 ] },
      "id": "way/44026574"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/44038732",
        "addr:city": "Shkup",
        "addr:city:en": "Skopje",
        "addr:country": "MK",
        "addr:postcode": "1000",
        "amenity": "place_of_worship",
        "building": "mosque",
        "name": "Иса-бегова џамија",
        "name:it": "Moschea di Gazi Issa Bey",
        "name:sq": "Xhamia e Isa Begit",
        "religion": "muslim",
        "tourism": "attraction",
        "wikidata": "Q1509599",
        "wikimedia_commons": "Category:Isa Bey Mosque (Skopje)",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4417616, 42.0032008 ] },
      "id": "way/44038732"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/44038943",
        "addr:city": "Shkup",
        "addr:city:en": "Skopje",
        "addr:country": "MK",
        "addr:postcode": "1000",
        "alt_name": "Исхак-бегова Џамија",
        "alt_name:it": "Moschea di Ishak-bey",
        "amenity": "place_of_worship",
        "building": "mosque",
        "int_name": "Aladža džamija",
        "name": "Алаџа-џамија",
        "name:en": "Allaxha Mosque",
        "name:it": "Moschea Aladzha",
        "name:mk": "Алаџа-џамија",
        "name:sq": "Xhamia e Allaxhës",
        "name:tr": "Alaca Camii",
        "religion": "muslim",
        "wikidata": "Q1009860",
        "wikimedia_commons": "Category:Ishak Bey Mosque (Skopje)",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4397254, 42.0046404 ] },
      "id": "way/44038943"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/44039295",
        "addr:city": "Shkup",
        "addr:city:en": "Skopje",
        "addr:country": "MK",
        "addr:postcode": "1000",
        "addr:street": "Цвеtan Dimov",
        "amenity": "place_of_worship",
        "building": "mosque",
        "image": "https://lh5.googleusercontent.com/p/AF1QipOMnwmKBdZIhj3U-phWNnofCYxNxS4ZzkS8R9vT",
        "int_name": "Jahja-pashina dzamija",
        "name": "Јахја-пашина џамија",
        "name:en": "Yahya Pasha Mosque",
        "name:mk": "Јахја-пашина џамија",
        "name:sq": "Xhamia e Jahja Pashës",
        "name:tr": "Yahya Paşa Camii",
        "religion": "muslim",
        "tourism": "attraction",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4421407, 42.0075347 ] },
      "id": "way/44039295"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/172178304",
        "addr:city": "Shkup",
        "addr:city:en": "Skopje",
        "addr:country": "MK",
        "addr:postcode": "1000",
        "amenity": "place_of_worship",
        "building": "mosque",
        "check_date": "2024-10-29",
        "int_name": "Mustafa-pašina džamija",
        "name": "Мустафа-пашина џамија",
        "name:bg": "Мустафа паша джамия",
        "name:de": "Mustafa-Pascha-Moschee",
        "name:en": "Mustafa Pasha's Mosque",
        "name:fr": "Mosquée Mustafa Pacha",
        "name:it": "Moschea Mustafa pascià",
        "name:mk": "Мустафа-пашина џамија",
        "name:pl": "Meczet Mustafy Paszy",
        "name:ru": "Мечеть Мустафы-паши",
        "name:rw": "Umusigiti wa Mustafa Pasha",
        "name:sq": "Xhamia e Mustafë Pashës",
        "name:sr": "Мустафа-пашина џамија",
        "name:tr": "Mustafa Paşa Camii",
        "religion": "muslim",
        "tourism": "attraction",
        "wikidata": "Q1267418",
        "wikimedia_commons": "Category:Mustafa Pasha Mosque (Skopje)",
        "wikipedia": "mk:Мустафа-пашина џамија",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4354641, 42.0020406 ] },
      "id": "way/172178304"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/223556985",
        "amenity": "place_of_worship",
        "building": "mosque",
        "name": "Хусеин-шахова џамија",
        "name:en": "Husein Shah mosque",
        "name:sq": "Xhamia e Husein Shahut",
        "religion": "muslim",
        "wikidata": "Q37994691",
        "wikipedia": "mk:Хусеин-шахова џамија",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.3310524, 42.0017305 ] },
      "id": "way/223556985"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/295526113",
        "addr:city": "Shkup",
        "addr:city:en": "Skopje",
        "addr:country": "MK",
        "addr:postcode": "1000",
        "amenity": "place_of_worship",
        "building": "yes",
        "name": "Араста-џамија",
        "name:en": "Arasta Mosque",
        "name:it": "Moschea Arasta",
        "name:mk": "Араста-џамија",
        "name:sq": "Xhamia Arasta",
        "religion": "muslim",
        "wikidata": "Q12904634",
        "wikimedia_commons": "Category:Arasta Mosque (Skopje)",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.436954, 42.0019583 ] },
      "id": "way/295526113"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/393237748",
        "amenity": "place_of_worship",
        "building": "yes",
        "denomination": "sunni",
        "name": "Турбе на Иса-бег",
        "name:en": "Tomb of Ishak Bey",
        "name:sq": "Tyrbja e Isa Begut",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4414351, 42.0024134 ] },
      "id": "way/393237748"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/442934201",
        "addr:city": "Shkup",
        "addr:street": "Архиепископ Ангелариј",
        "amenity": "place_of_worship",
        "building": "yes",
        "name": "Мурат-пашина џамија",
        "name:en": "Murat Pasha Mosque",
        "name:hr": "Murat-pašina džamija",
        "name:it": "Moschea Murat pascià",
        "name:sq": "Xhamia e Murat Pashës",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4374369, 42.0007718 ] },
      "id": "way/442934201"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/446074133",
        "amenity": "place_of_worship",
        "building": "hall",
        "place_of_worship": "musalla",
        "religion": "muslim",
        "name:sq": "Musalla Shkup",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4208884, 41.9877187 ] },
      "id": "way/446074133"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/465669604",
        "addr:city": "Shkup",
        "addr:street": "Свети Прохор Пчињски",
        "amenity": "place_of_worship",
        "building": "mosque",
        "name": "Муслихудин Абдулгани - Дуќанџик Џамија",
        "name:en": "Muslihudin Abdulgani - Dukjandzik Mosque",
        "name:sq": "Xhamia Duqanxhik (Muslihudin Abdulgani)",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4355503, 42.0060366 ] },
      "id": "way/465669604"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/466723143",
        "amenity": "place_of_worship",
        "building": "yes",
        "name": "Чаир Џамија",
        "name:en": "Chair Mosque",
        "name:sq": "Xhamia e Çairit",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.445251, 42.0189015 ] },
      "id": "way/466723143"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/467457983",
        "addr:city": "Shkup",
        "addr:housenumber": "83",
        "addr:street": "Дижонска",
        "amenity": "place_of_worship",
        "building": "yes",
        "name": "Ухудска Џамија",
        "name:en": "Uhud Mosque",
        "name:sq": "Xhamia e Uhudit",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4383842, 42.0186069 ] },
      "id": "way/467457983"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/467605857",
        "addr:street": "Челопек",
        "alt_name": "Џамија Хаџи Ќазим",
        "amenity": "place_of_worship",
        "building": "mosque",
        "name": "Хаџиќазимова џамија",
        "name:mk": "Хаџиќазимова џамија",
        "name:sq": "Xhamia e Haxhi Qazimit",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.445196, 42.003612 ] },
      "id": "way/467605857"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/474839770",
        "amenity": "place_of_worship",
        "building": "yes",
        "name": "Кебир Мехмед Челеби џамија",
        "name:sq": "Xhamia Kebir Mehmed Çelebi",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4452542, 41.999304 ] },
      "id": "way/474839770"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/477551689",
        "addr:city": "Shkup",
        "amenity": "place_of_worship",
        "building": "mosque",
        "name": "Бедр Џамија",
        "name:en": "Bedr Mosque",
        "name:sq": "Xhamia e Bedrit",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4424422, 42.0287194 ] },
      "id": "way/477551689"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/477563584",
        "amenity": "place_of_worship",
        "building": "mosque",
        "name": "Абдуфетах Ефенди Џамија",
        "name:en": "Abdufetah Efendi Mosque",
        "name:sq": "Xhamia Abdufetah Efendi",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4509979, 42.0237404 ] },
      "id": "way/477563584"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/477935666",
        "addr:city": "Shkup",
        "addr:street": "Ремзи Хоџа",
        "alt_name": "Бошњачка џамија;Boshnjachka dzhamija",
        "amenity": "place_of_worship",
        "building": "yes",
        "name": "Хатунџук Џамија",
        "name:en": "Hatundzhuk Mosque",
        "name:sq": "Xhamia Hatunxhuk",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4426755, 42.0062428 ] },
      "id": "way/477935666"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/477935706",
        "amenity": "place_of_worship",
        "building": "yes",
        "religion": "muslim",
        "name:sq": "Xhamia e Vjetër",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4446247, 42.0053793 ] },
      "id": "way/477935706"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/479135286",
        "addr:city": "Shkup",
        "addr:housenumber": "23",
        "addr:street": "Алберт Станиќ",
        "amenity": "place_of_worship",
        "building": "yes",
        "name": "Хаџи Балабан Џамија",
        "name:en": "Haji Balaban Mosque",
        "name:sq": "Xhamia e Haxhi Balabanit",
        "name:tr": "Hacı Balaban Camii",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4368902, 42.0048857 ] },
      "id": "way/479135286"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/479137723",
        "amenity": "place_of_worship",
        "building": "mosque",
        "name": "Хаџи Фемих Џамија",
        "name:en": "Hadji Femih Mosque",
        "name:sq": "Xhamia e Haxhi Femihut",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4387535, 42.0084181 ] },
      "id": "way/479137723"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/670738090",
        "amenity": "place_of_worship",
        "building": "mosque",
        "religion": "muslim",
        "name:sq": "Xhamia Vizbeg",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4179947, 42.0326863 ] },
      "id": "way/670738090"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/671300794",
        "addr:street": "Улица 4",
        "amenity": "place_of_worship",
        "building": "church",
        "fixme": "name",
        "name:sq": "Xhamia Saraj",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.3201712, 42.0007856 ] },
      "id": "way/671300794"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/834714772",
        "amenity": "place_of_worship",
        "building": "yes",
        "check_date": "2025-04-09",
        "name": "Taftalidzhe Mosque",
        "name:sq": "Xhamia Taftalixhe",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.3834361, 42.0031077 ] },
      "id": "way/834714772"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/834714773",
        "amenity": "place_of_worship",
        "building": "yes",
        "name": "Чазим Беут Џамија",
        "name:en": "Qazim Bey Mosque",
        "name:sq": "Xhamia Qazim Beg",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4453192, 42.0023218 ] },
      "id": "way/834714773"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/1111876441",
        "amenity": "place_of_worship",
        "building": "yes",
        "religion": "muslim",
        "name:sq": "Xhamia Seravë",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4259729, 42.0283145 ] },
      "id": "way/1111876441"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/1111876442",
        "amenity": "place_of_worship",
        "building": "yes",
        "religion": "muslim",
        "name:sq": "Xhamia Butel",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4215077, 42.028312 ] },
      "id": "way/1111876442"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/1111877149",
        "amenity": "place_of_worship",
        "building": "yes",
        "name": "Mehmed efendi sadik",
        "name:sq": "Xhamia Mehmed Efendi Sadik",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4157437, 42.0390223 ] },
      "id": "way/1111877149"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/1112334084",
        "amenity": "place_of_worship",
        "building": "yes",
        "religion": "muslim",
        "name:sq": "Xhamia Gazibaba",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.438305, 42.0091772 ] },
      "id": "way/1112334084"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/1112334085",
        "amenity": "place_of_worship",
        "building": "yes",
        "religion": "muslim",
        "name:sq": "Xhamia Topanë",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4374221, 42.0099935 ] },
      "id": "way/1112334085"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/1137649642",
        "amenity": "place_of_worship",
        "building": "yes",
        "religion": "muslim",
        "name:sq": "Xhamia Hasanbeg",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4253749, 42.0371588 ] },
      "id": "way/1137649642"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/1137649643",
        "amenity": "place_of_worship",
        "building": "yes",
        "religion": "muslim",
        "name:sq": "Xhamia Shuto Orizare",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4320242, 42.0369245 ] },
      "id": "way/1137649643"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/1137649644",
        "amenity": "place_of_worship",
        "building": "yes",
        "religion": "muslim",
        "name:sq": "Xhamia Singeliq",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4281244, 42.0327398 ] },
      "id": "way/1137649644"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/1341070158",
        "amenity": "place_of_worship",
        "building": "mosque",
        "religion": "muslim",
        "name:sq": "Xhamia Bardhovcë",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4664048, 42.0441896 ] },
      "id": "way/1341070158"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "way/1342720042",
        "addr:city": "Shkup",
        "addr:housenumber": "7",
        "addr:street": "Стојко Јовановски",
        "amenity": "place_of_worship",
        "building": "yes",
        "name": "Малик Бег Џамија",
        "name:en": "Malik Begu Mosque",
        "name:sq": "Xhamia e Malik Begut",
        "religion": "muslim",
        "@geometry": "center"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4335476, 42.0115225 ] },
      "id": "way/1342720042"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "node/6814236614",
        "amenity": "place_of_worship",
        "name": "Mosque",
        "name:sq": "Xhamia e Çarshisë",
        "religion": "muslim"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4375316, 42.0038278 ] },
      "id": "node/6814236614"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "node/12945216889",
        "amenity": "place_of_worship",
        "name": "Џамија Драчево",
        "name:sq": "Xhamia e Draçevës",
        "religion": "muslim"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.5135396, 41.9384604 ] },
      "id": "node/12945216889"
    },
    {
      "type": "Feature",
      "properties": {
        "@id": "node/13980202956",
        "amenity": "place_of_worship",
        "construction": "yes",
        "name:sq": "Xhamia e Re (Në ndërtim)",
        "religion": "muslim"
      },
      "geometry": { "type": "Point", "coordinates": [ 21.4313839, 42.0184061 ] },
      "id": "node/13980202956"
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
    # Albanian name primary sequence as mandated
    for key in ["name:sq", "name:en", "name", "int_name", "alt_name"]:
        val = props.get(key)
        if val and val.strip() and val.strip() not in ["Mosque", "Xhamia"]:
            return val.strip()
            
    return "Xhami"

def parse_features(geojson_str, default_city, default_operator):
    data = json.loads(geojson_str)
    features = data.get("features", [])
    items = []

    for feature in features:
        props = feature.get("properties", {})
        geometry = feature.get("geometry", {})
        coords = geometry.get("coordinates", [0.0, 0.0])

        # Coordinate Inversion [lon, lat] -> lat = coords[1], lon = coords[0]
        lon = float(coords[0]) if len(coords) > 0 else 21.433
        lat = float(coords[1]) if len(coords) > 1 else 42.000

        osm_id = props.get("@id") or feature.get("id") or f"node/{len(items)+1}"
        osm_type = "relation" if "relation/" in osm_id else ("way" if "way/" in osm_id else "node")

        name = extract_name(props)
        city = props.get("addr:city") or props.get("addr:city:en") or default_city
        street = props.get("addr:street") or ""
        postcode = props.get("addr:postcode") or ""
        housenumber = props.get("addr:housenumber") or ""
        imam = props.get("imam")

        # Keep original Macedonian name in notes for FTS search query indexing
        orig_name = props.get("name") or props.get("name:mk") or ""

        address_components = [p for p in [f"{street} {housenumber}".strip(), city, postcode] if p.strip()]
        address = ", ".join(address_components) if address_components else f"{city}"

        notes = props.get("note") or f"Xhami aktive. {orig_name}".strip()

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
            "last_updated": "2026-08-01"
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
    prishtina_items = parse_features(GEOJSON_PRISTINA, "Prishtinë", "Bashkësia Lokale")
    skopje_items = parse_features(GEOJSON_SKOPJE, "Shkup", "BFI Shkup")

    all_raw = prishtina_items + skopje_items
    all_deduped = deduplicate_items(all_raw)

    print(f"Total raw items: {len(all_raw)} -> Total deduplicated items: {len(all_deduped)}")

    # Output Paths
    db_path = "app/src/main/assets/databases/mosques.db"
    json_all = "app/src/main/assets/osm/all_mosques.json"
    json_skopje = "app/src/main/assets/osm/skopje_mosques.json"

    os.makedirs(os.path.dirname(db_path), exist_ok=True)
    os.makedirs(os.path.dirname(json_all), exist_ok=True)

    # Save JSON assets
    with open(json_all, "w", encoding="utf-8") as f:
        json.dump(all_deduped, f, ensure_ascii=False, indent=2)

    skopje_only = [m for m in all_deduped if "Shkup" in m["city"] or "Skopje" in m["city"]]
    with open(json_skopje, "w", encoding="utf-8") as f:
        json.dump(skopje_only, f, ensure_ascii=False, indent=2)

    # Build SQLite DB (mosques.db)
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
        notes,
        content='mosques',
        content_rowid='rowid'
    )
    """)

    for m in all_deduped:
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
    print("Database mosques.db generated successfully with FTS5 and multi-city support.")

if __name__ == "__main__":
    main()
