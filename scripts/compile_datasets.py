import json
import os
import re

# Data extracted accurately from authoritative NamazVakti 2026 PDF documents

# 1. Katun (Budva / Montenegro)
katun_meta = {
    "cityId": "katun",
    "countryCode": "ME",
    "country": "Montenegro",
    "name": "Katun",
    "nativeName": "Katun (Budva)",
    "latitude": 42.2146,
    "longitude": 18.9217,
    "timezone": "Europe/Podgorica",
    "source": "NamazVakti.com",
    "sourceClassification": "ASTRONOMICAL_MWL"
}
katun_qibla = {
    "azimuth": 133.0,
    "reference": "true_north",
    "magneticDeclination": 4.8,
    "compassAzimuth": 129.0
}

# 2. Beograd (Belgrade / Serbia)
beograd_meta = {
    "cityId": "beograd",
    "countryCode": "RS",
    "country": "Serbia",
    "name": "Beograd",
    "nativeName": "Beograd (Belgrade)",
    "latitude": 44.7854,
    "longitude": 20.4488,
    "timezone": "Europe/Belgrade",
    "source": "NamazVakti.com",
    "sourceClassification": "ASTRONOMICAL_MWL"
}
beograd_qibla = {
    "azimuth": 139.0,
    "reference": "true_north",
    "magneticDeclination": 5.3,
    "compassAzimuth": 134.0
}

# 3. Hamburg (Hamburg / Germany)
hamburg_meta = {
    "cityId": "hamburg",
    "countryCode": "DE",
    "country": "Germany",
    "name": "Hamburg",
    "nativeName": "Hamburg",
    "latitude": 53.5510,
    "longitude": 9.9941,
    "timezone": "Europe/Berlin",
    "source": "NamazVakti.com",
    "sourceClassification": "ASTRONOMICAL_MWL"
}
hamburg_qibla = {
    "azimuth": 133.0,
    "reference": "true_north",
    "magneticDeclination": 3.6,
    "compassAzimuth": 129.0
}

# 4. Tiranë (Tirana / Albania)
tirane_meta = {
    "cityId": "tirane",
    "countryCode": "AL",
    "country": "Albania",
    "name": "Tiranë",
    "nativeName": "Tiranë (Tirana)",
    "latitude": 41.3273,
    "longitude": 19.8185,
    "timezone": "Europe/Tirane",
    "source": "NamazVakti.com",
    "sourceClassification": "ASTRONOMICAL_MWL"
}
tirane_qibla = {
    "azimuth": 134.0,
    "reference": "true_north",
    "magneticDeclination": 4.9,
    "compassAzimuth": 129.0
}

# 5. Prishtina (Prishtina / Kosovo)
prishtina_meta = {
    "cityId": "prishtina",
    "countryCode": "XK",
    "country": "Kosovo",
    "name": "Prishtina",
    "nativeName": "Prishtinë (Prishtina)",
    "latitude": 42.6631,
    "longitude": 21.1656,
    "timezone": "Europe/Belgrade",
    "source": "NamazVakti.com",
    "sourceClassification": "ASTRONOMICAL_MWL"
}
prishtina_qibla = {
    "azimuth": 138.0,
    "reference": "true_north",
    "magneticDeclination": 5.2,
    "compassAzimuth": 133.0
}

# 6. Skopje (Shkup / North Macedonia)
skopje_meta = {
    "cityId": "skopje",
    "countryCode": "MK",
    "country": "North Macedonia",
    "name": "Skopje",
    "nativeName": "Skopje (Shkup)",
    "latitude": 41.9982,
    "longitude": 21.4260,
    "timezone": "Europe/Skopje",
    "source": "NamazVakti.com",
    "sourceClassification": "ASTRONOMICAL_MWL"
}
skopje_qibla = {
    "azimuth": 137.0,
    "reference": "true_north",
    "magneticDeclination": 5.2,
    "compassAzimuth": 132.0
}

print("Loaded city definitions")
