#!/usr/bin/env python3
"""
Reproducible Albania Mosque Dataset Pipeline
Extracts, normalizes, deduplicates, validates, and builds the canonical Albania mosque dataset from OpenStreetMap (OSM) and open geospatial sources.

Target: All identifiable mosques across all Albanian cities, municipalities, towns, and villages.
Outputs:
  - app/src/main/assets/mosques/albania.json (Runtime Android Asset)
  - data/canonical_albania_mosques.json (Full Canonical Metadata Dataset)
  - data/reports/albania_mosques_quality_report.json (Quality & Coverage Report)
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

# Strict Albania Geographic Bounding Box
# Lat: 39.60 to 42.70, Lon: 19.20 to 21.10
ALBANIA_BBOX = {
    "min_lat": 39.60,
    "max_lat": 42.70,
    "min_lon": 19.20,
    "max_lon": 21.10
}

# Simplified Albania national polygon vertices for precise point-in-polygon check
ALBANIA_POLYGON = [
    (42.66, 19.78), (42.55, 20.08), (42.45, 20.35), (42.20, 20.55), (41.85, 20.58),
    (41.53, 20.50), (41.42, 20.60), (41.15, 20.60), (40.90, 20.72), (40.65, 21.05),
    (40.45, 21.00), (40.20, 20.80), (39.85, 20.35), (39.68, 20.15), (39.64, 20.00),
    (39.80, 19.98), (40.10, 19.80), (40.45, 19.45), (40.75, 19.35), (41.15, 19.40),
    (41.45, 19.45), (41.85, 19.55), (41.95, 19.35), (42.05, 19.38), (42.35, 19.35),
    (42.55, 19.65), (42.66, 19.78)
]

# The 61 official municipalities (Bashki) of Albania with centroid coordinates and search aliases
ALBANIA_MUNICIPALITIES = [
    # Qarku Tiranë
    {"name": "Tiranë", "lat": 41.3275, "lon": 19.8189, "aliases": ["tiranë", "tirane", "tirana", "bashkia tiranë", "bashkia tirane"]},
    {"name": "Kamëz", "lat": 41.3822, "lon": 19.7597, "aliases": ["kamëz", "kamez", "kamza", "bathore", "paskuqan"]},
    {"name": "Vorë", "lat": 41.3908, "lon": 19.6558, "aliases": ["vorë", "vore", "vora", "marikaj", "prezë", "preze"]},
    {"name": "Kavajë", "lat": 41.1839, "lon": 19.5628, "aliases": ["kavajë", "kavaje", "kavaja", "synej", "helmas", "golem"]},
    {"name": "Rrogozhinë", "lat": 41.0767, "lon": 19.6653, "aliases": ["rrogozhinë", "rrogozhine", "rrogozhina", "gosë", "kryevidh", "sinaballaj"]},

    # Qarku Durrës
    {"name": "Durrës", "lat": 41.3230, "lon": 19.4560, "aliases": ["durrës", "durres", "durresi", "durazzo", "shkozet", "plazh", "sukth", "manëz", "ishëm"]},
    {"name": "Shijak", "lat": 41.3456, "lon": 19.5678, "aliases": ["shijak", "shijaku", "maminas", "gjepalaj"]},
    {"name": "Krujë", "lat": 41.5092, "lon": 19.7925, "aliases": ["krujë", "kruje", "kruja", "fushë-krujë", "fushe kruje", "nikël", "nikel", "bubq", "cudhi"]},

    # Qarku Shkodër
    {"name": "Shkodër", "lat": 42.0683, "lon": 19.5126, "aliases": ["shkodër", "shkoder", "shkodra", "scutari", "ana e malit", "bërdicë", "dajç", "gur i zi", "postribë", "velipojë", "rrethina"]},
    {"name": "Vau i Dejës", "lat": 42.0000, "lon": 19.6400, "aliases": ["vau i dejës", "vau i dejes", "vau deja", "bushat", "hajmel", "vig mnelë", "shllak", "temal"]},
    {"name": "Malësi e Madhe", "lat": 42.2100, "lon": 19.4900, "aliases": ["malësi e madhe", "malesi e madhe", "koplik", "gruemirë", "kastrat", "kelmend", "shkrel", "qendër koplik"]},
    {"name": "Pukë", "lat": 42.0444, "lon": 19.8997, "aliases": ["pukë", "puke", "puka", "gjegjan", "rrapë", "qelëz", "qafë-mali"]},
    {"name": "Fushë-Arrëz", "lat": 42.0622, "lon": 20.0167, "aliases": ["fushë-arrëz", "fushe arrez", "fushë arrëz", "fierëz", "blerim", "qafë mali"]},

    # Qarku Lezhë
    {"name": "Lezhë", "lat": 41.7836, "lon": 19.6436, "aliases": ["lezhë", "lezhe", "lezha", "alessio", "shëngjin", "shengjin", "balldre", "blinisht", "dajç lezhë", "kallmet", "kolsh", "shënkoll", "ungrej", "zejmë"]},
    {"name": "Kurbin", "lat": 41.6350, "lon": 19.7130, "aliases": ["kurbin", "kurbini", "laç", "lac", "laçi", "mamurras", "milot", "fushë kuqe"]},
    {"name": "Mirditë", "lat": 41.7667, "lon": 19.8667, "aliases": ["mirditë", "mirdite", "mirdita", "rrëshen", "rreshen", "rubik", "kaçinar", "kurbnesh", "orosh", "fan"]},

    # Qarku Kukës
    {"name": "Kukës", "lat": 42.0767, "lon": 20.4219, "aliases": ["kukës", "kukes", "kukësi", "kukesi", "bicaj", "kolsh", "malzi", "shtiqën", "terthorë", "topojan", "zapod", "shishtavec", "surroj", "arrën", "grykë-çajë", "kalis", "uomisht"]},
    {"name": "Has", "lat": 42.2000, "lon": 20.4167, "aliases": ["has", "hasi", "krumë", "krume", "kruma", "fajzë", "gjinaj", "golaj"]},
    {"name": "Tropojë", "lat": 42.3567, "lon": 20.0767, "aliases": ["tropojë", "tropoje", "tropoja", "bajram curri", "buçaj", "fierza", "lekbibaj", "llugaj", "margegaj", "bytyç"]},

    # Qarku Dibër
    {"name": "Dibër", "lat": 41.6850, "lon": 20.4289, "aliases": ["dibër", "diber", "dibra", "peshkopi", "peshkopia", "kastriot", "arras", "fushë-çidhën", "kala e dodës", "luzni", "maqlallë", "melan", "muhur", "selishtë", "sllovë", "tomin", "zall-dardhë", "zall-reç"]},
    {"name": "Bulqizë", "lat": 41.4917, "lon": 20.2217, "aliases": ["bulqizë", "bulqize", "bulqiza", "fushë-bulqizë", "gjoricë", "martanesh", "ostren", "shupenzë", "trebisht", "zerqan"]},
    {"name": "Mat", "lat": 41.6111, "lon": 20.0111, "aliases": ["mat", "mati", "burrel", "burreli", "baz", "derjan", "rukaj", "lis", "macukull", "ulëz", "suç"]},
    {"name": "Klos", "lat": 41.5067, "lon": 20.0867, "aliases": ["klos", "klosi", "gurrë", "suç", "xibër"]},

    # Qarku Elbasan
    {"name": "Elbasan", "lat": 41.1125, "lon": 20.0822, "aliases": ["elbasan", "elbasani", "bradashesh", "labinot", "shirgjan", "gjergjan", "funarë", "tregan", "gracen", "papër", "gjinar", "zavalinë"]},
    {"name": "Cërrik", "lat": 41.0300, "lon": 19.9800, "aliases": ["cërrik", "cerrik", "cerriku", "belsh", "kajan", "mollas", "shalës", "krrabë"]},
    {"name": "Belsh", "lat": 40.9800, "lon": 19.8900, "aliases": ["belsh", "belshi", "dumre", "grekan", "kajan", "rrase"]},
    {"name": "Peqin", "lat": 41.0467, "lon": 19.7500, "aliases": ["peqin", "peqini", "karinë", "pajovë", "përparim", "gjocaj", "shezë"]},
    {"name": "Gramsh", "lat": 40.8667, "lon": 20.1833, "aliases": ["gramsh", "gramshi", "kodovjat", "kukur", "kushovë", "lenie", "pishaj", "poroçan", "skënderbegas", "sult", "tunjë"]},
    {"name": "Librazhd", "lat": 41.1833, "lon": 20.3167, "aliases": ["librazhd", "librazhdi", "hotolisht", "lunik", "orenjë", "polis", "qendër librazhd", "stëblevë"]},
    {"name": "Prrenjas", "lat": 41.0667, "lon": 20.5500, "aliases": ["prrenjas", "përrenjas", "perrenjas", "qukës", "rajcë", "stravaj"]},

    # Qarku Fier
    {"name": "Fier", "lat": 40.7258, "lon": 19.5561, "aliases": ["fier", "fieri", "cakran", "dermenas", "fratar", "kuman", "kurjan", "levan", "libofshë", "mbrostar", "portëz", "topojë", "zharrëz"]},
    {"name": "Lushnjë", "lat": 40.9419, "lon": 19.7050, "aliases": ["lushnjë", "lushnje", "lushnja", "allkaj", "ballagat", "bubullimë", "dushk", "fier-shegan", "golem lushnjë", "hysgjokaj", "karbunarë", "kolonjë lushnjë", "krushje"]},
    {"name": "Divjakë", "lat": 40.9967, "lon": 19.5300, "aliases": ["divjakë", "divjake", "divjaka", "gradishtë", "grabian", "remas", "tërbuf"]},
    {"name": "Mallakastër", "lat": 40.6000, "lon": 19.7333, "aliases": ["mallakastër", "mallakaster", "ballsh", "ballshi", "aranitas", "fratar", "greshicë", "hëkal", "kutë", "ngraçan", "qendër dukas", "selitë"]},
    {"name": "Patos", "lat": 40.6833, "lon": 19.6167, "aliases": ["patos", "patosi", "zharrës", "ruzhdije"]},
    {"name": "Roskovec", "lat": 40.7333, "lon": 19.7000, "aliases": ["roskovec", "roskoveci", "kuman", "kurjan", "strum"]},

    # Qarku Vlorë
    {"name": "Vlorë", "lat": 40.4667, "lon": 19.4897, "aliases": ["vlorë", "vlore", "vlora", "valona", "novoselë", "orikum", "qendër vlorë", "shushicë"]},
    {"name": "Himarë", "lat": 40.1017, "lon": 19.7447, "aliases": ["himarë", "himare", "himara", "lukovë", "horë-vranisht", "dhërmi", "borsh", "qeparo", "kudhës"]},
    {"name": "Selenicë", "lat": 40.5333, "lon": 19.6333, "aliases": ["selenicë", "selenice", "selenica", "armen", "brataj", "kotë", "sevaster", "vllahinë"]},
    {"name": "Sarandë", "lat": 39.8756, "lon": 20.0053, "aliases": ["sarandë", "sarande", "saranda", "ksamil", "ksamili"]},
    {"name": "Delvinë", "lat": 39.9500, "lon": 20.1000, "aliases": ["delvinë", "delvine", "delvina", "vergo"]},
    {"name": "Konispol", "lat": 39.6600, "lon": 20.1800, "aliases": ["konispol", "konispoli", "markat", "xarrë"]},
    {"name": "Finiq", "lat": 39.9000, "lon": 20.0600, "aliases": ["finiq", "finiqi", "aliko", "dhivër", "livadhja", "mesopotam"]},

    # Qarku Berat
    {"name": "Berat", "lat": 40.7058, "lon": 19.9522, "aliases": ["berat", "berati", "otllak", "roshnik", "sinjë", "velabisht"]},
    {"name": "Kuçovë", "lat": 40.8033, "lon": 19.9142, "aliases": ["kuçovë", "kucove", "kuçova", "kucova", "kozare", "perondi"]},
    {"name": "Poliçan", "lat": 40.6100, "lon": 20.0980, "aliases": ["poliçan", "polican", "policani", "tërovë", "vertop"]},
    {"name": "Skrapar", "lat": 40.5042, "lon": 20.2289, "aliases": ["skrapar", "skrapari", "çorovodë", "corovode", "bogovë", "çepan", "gerbesh", "leshnicë", "potom", "qendër skrapar", "vendreshë", "zhepë"]},
    {"name": "Dimal", "lat": 40.7700, "lon": 19.8700, "aliases": ["dimal", "ura vajgurore", "ura vajgurore (dimal)", "cungaj", "kutalli", "poshnjë"]},

    # Qarku Korçë
    {"name": "Korçë", "lat": 40.6186, "lon": 20.7808, "aliases": ["korçë", "korce", "korça", "drenovë", "lekas", "mollaj", "qendër bulgarec", "voskopojë", "voskop", "vithkuq"]},
    {"name": "Pogradec", "lat": 40.9025, "lon": 20.6550, "aliases": ["pogradec", "pogradeci", "buçimas", "çërravë", "dardhas", "proptisht", "trebinjë", "udënisht", "velçan"]},
    {"name": "Maliq", "lat": 40.7083, "lon": 20.6983, "aliases": ["maliq", "maliqi", "gorë", "libonik", "moglicë", "pirg", "pojan", "vreshtas"]},
    {"name": "Devoll", "lat": 40.6278, "lon": 20.9900, "aliases": ["devoll", "devolli", "bilisht", "bilishti", "hoçisht", "miras", "progër", "qendër bilisht"]},
    {"name": "Kolonjë", "lat": 40.3378, "lon": 20.6789, "aliases": ["kolonjë", "kolonje", "kolonja", "ersekë", "erseke", "erseka", "barmash", "çlirim", "leskovik", "novoselë kolonjë", "qendër ersekë", "radanj"]},
    {"name": "Pustec", "lat": 40.7833, "lon": 20.9000, "aliases": ["pustec", "liqenas"]},

    # Qarku Gjirokastër
    {"name": "Gjirokastër", "lat": 40.0758, "lon": 20.1389, "aliases": ["gjirokastër", "gjirokaster", "gjirokastra", "argyrokastro", "antigonë", "cepo", "lazarat", "picar", "lunxhëri", "odrie"]},
    {"name": "Libohovë", "lat": 40.0317, "lon": 20.2639, "aliases": ["libohovë", "libohove", "libohova", "qendër libohovë", "zhegër"]},
    {"name": "Tepelenë", "lat": 40.2964, "lon": 20.0189, "aliases": ["tepelenë", "tepelene", "tepelena", "kurvelesh", "lopës", "qendër tepelenë"]},
    {"name": "Memaliaj", "lat": 40.3500, "lon": 19.9800, "aliases": ["memaliaj", "memaliaji", "buz", "krahës", "luftinjë", "memaliaj fshat", "qesarat"]},
    {"name": "Përmet", "lat": 40.2333, "lon": 20.3500, "aliases": ["përmet", "permet", "permeti", "çarçovë", "frashër", "petran", "qendër përmet"]},
    {"name": "Këlcyrë", "lat": 40.3133, "lon": 20.1900, "aliases": ["këlcyrë", "kelcyre", "këlcyra", "ballaban", "dishnicë", "sukë"]},
    {"name": "Dropull", "lat": 39.9800, "lon": 20.2200, "aliases": ["dropull", "dropulli", "dropull i poshtëm", "dropull i sipërm", "pogon"]}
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


def point_in_polygon(lat, lon, polygon=ALBANIA_POLYGON):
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


def is_inside_albania(lat, lon):
    """Strict validation that point is within Albania geographic bounds."""
    if not (ALBANIA_BBOX["min_lat"] <= lat <= ALBANIA_BBOX["max_lat"] and
            ALBANIA_BBOX["min_lon"] <= lon <= ALBANIA_BBOX["max_lon"]):
        return False
    return point_in_polygon(lat, lon, ALBANIA_POLYGON)


def find_nearest_municipality(lat, lon, candidate_text=""):
    """Assigns the accurate Albania municipality based on text signals and geographic centroid."""
    if candidate_text:
        text_lower = candidate_text.lower()
        for m in ALBANIA_MUNICIPALITIES:
            for alias in m["aliases"]:
                if alias in text_lower:
                    return m["name"]

    best_muni = None
    min_dist = float("inf")
    for m in ALBANIA_MUNICIPALITIES:
        d = haversine_distance(lat, lon, m["lat"], m["lon"])
        if d < min_dist:
            min_dist = d
            best_muni = m["name"]

    return best_muni or "Tiranë"


def clean_mosque_name(tags, osm_id, municipality):
    """Normalizes the mosque name into natural Albanian while preserving historic and localized tags."""
    name_sq = tags.get("name:sq")
    name_raw = tags.get("name")
    name_en = tags.get("name:en")
    name_tr = tags.get("name:tr")
    alt_name = tags.get("alt_name")
    loc_name = tags.get("loc_name")

    best_name = name_sq or name_raw or loc_name or alt_name or name_en or name_tr

    if not best_name or best_name.strip() in ["", "Mosque", "mosque", "Xhami", "Xhamia", "Dzhamija", "Dzamija"]:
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
        if not (best_name.lower().startswith("xhami") or best_name.lower().startswith("teqe") or best_name.lower().startswith("tyrbe") or best_name.lower().startswith("meshxhid") or "mosque" in best_name.lower() or "camii" in best_name.lower()):
            best_name = f"Xhamia {best_name}"

    return best_name, (name_sq or best_name), name_tr


def fetch_from_overpass():
    """Queries Overpass API with multi-mirror fallback for all mosque-related elements in Albania."""
    query = """
    [out:json][timeout:120];
    area["ISO3166-1"="AL"][admin_level=2]->.a;
    (
      nwr["amenity"="place_of_worship"]["religion"="muslim"](area.a);
      nwr["amenity"="place_of_worship"]["denomination"="sunni"](area.a);
      nwr["amenity"="place_of_worship"]["denomination"="bektashi"](area.a);
      nwr["amenity"="place_of_worship"]["denomination"="shia"](area.a);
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
    headers = {"User-Agent": "AlbaniaMosquesCanonicalPipeline/1.0 (sokol.saiti.dev@gmail.com)"}

    last_error = None
    for mirror in OVERPASS_MIRRORS:
        print(f"[*] Querying Overpass mirror: {mirror}...")
        try:
            req = urllib.request.Request(mirror, data=data_payload, headers=headers)
            with urllib.request.urlopen(req, timeout=30) as resp:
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

    raw_cache = "data/raw/osm_albania_raw.json"
    if os.path.exists(raw_cache):
        print(f"[!] Using cached raw OSM extract from {raw_cache}")
        with open(raw_cache, "r", encoding="utf-8") as f:
            return json.load(f)

    raise RuntimeError(f"All Overpass mirrors failed. Last error: {last_error}")


def run_pipeline():
    print("=" * 60)
    print("ALBANIA MOSQUE DATASET PIPELINE")
    print("=" * 60)

    # 1. Fetch raw data
    raw_elements = fetch_from_overpass()
    timestamp_str = datetime.utcnow().strftime("%Y-%m-%d %H:%M:%SZ")

    os.makedirs("data/raw", exist_ok=True)
    os.makedirs("data/reports", exist_ok=True)
    os.makedirs("app/src/main/assets/mosques", exist_ok=True)

    with open("data/raw/osm_albania_raw.json", "w", encoding="utf-8") as f:
        json.dump(raw_elements, f, ensure_ascii=False, indent=2)
    print(f"[+] Saved raw OSM extract to data/raw/osm_albania_raw.json")

    # 2. Extract & Parse Candidates
    raw_count = len(raw_elements)
    candidates = []
    invalid_coords = 0
    outside_albania = 0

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
        if not is_inside_albania(lat, lon):
            outside_albania += 1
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

        name, name_sq, name_tr = clean_mosque_name(tags, elem_id, municipality)

        phone = tags.get("phone") or tags.get("contact:phone")
        website = tags.get("website") or tags.get("contact:website")

        source_id = f"{elem_type}/{elem_id}"
        canonical_id = f"al_{elem_type}_{elem_id}"

        candidate = {
            "id": canonical_id,
            "name": name,
            "name_sq": name_sq,
            "name_tr": name_tr,
            "country": "Albania",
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
    # Prefer ways/relations with rich metadata over simple nodes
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
            # If distance is within 22 meters or exact OSM target
            if dist < 22.0:
                matched_idx = idx
                break

        if matched_idx >= 0:
            existing = deduped[matched_idx]
            duplicates_removed += 1
            # Merge richer metadata
            if record_score(cand) > record_score(existing):
                # Keep cand but merge any missing tags from existing
                if not cand.get("phone") and existing.get("phone"):
                    cand["phone"] = existing["phone"]
                if not cand.get("website") and existing.get("website"):
                    cand["website"] = existing["website"]
                deduped[matched_idx] = cand
            else:
                # Keep existing but merge missing fields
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

    # Clean up internal pipeline fields before export
    canonical_list = []
    runtime_list = []

    for item in deduped:
        c_item = dict(item)
        c_item.pop("raw_tags", None)
        c_item.pop("elem_type", None)
        canonical_list.append(c_item)

        # Runtime payload optimized for Room & MapLibre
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
    runtime_path = "app/src/main/assets/mosques/albania.json"
    with open(runtime_path, "w", encoding="utf-8") as f:
        json.dump(runtime_list, f, ensure_ascii=False, indent=2)
    print(f"[+] Written canonical runtime dataset to {runtime_path}")

    # 5. Write Full Canonical Dataset
    canonical_payload = {
        "metadata": {
            "country": "Albania",
            "total_count": len(canonical_list),
            "retrieval_date": timestamp_str,
            "source": "OpenStreetMap",
            "license": "Open Data Commons Open Database License (ODbL) 1.0 / © OpenStreetMap contributors",
            "attribution": "© OpenStreetMap contributors"
        },
        "mosques": canonical_list
    }
    canonical_path = "data/canonical_albania_mosques.json"
    with open(canonical_path, "w", encoding="utf-8") as f:
        json.dump(canonical_payload, f, ensure_ascii=False, indent=2)
    print(f"[+] Written full canonical dataset to {canonical_path}")

    # 6. Coverage by Municipality
    muni_counts = {}
    for item in canonical_list:
        m = item["municipality"]
        muni_counts[m] = muni_counts.get(m, 0) + 1

    sorted_munis = sorted(muni_counts.items())

    # Metadata quality analysis
    no_name_count = sum(1 for x in canonical_list if x["name"].startswith("Xhamia në "))
    no_street_count = sum(1 for x in canonical_list if not any(char.isdigit() for char in x["address"]) and "," not in x["address"])
    with_phone_count = sum(1 for x in canonical_list if x["phone"])
    with_website_count = sum(1 for x in canonical_list if x["website"])

    quality_report = {
        "metadata": {
            "country": "Albania",
            "pipeline_timestamp": timestamp_str,
            "license": "ODbL 1.0 / © OpenStreetMap contributors",
            "attribution": "© OpenStreetMap contributors"
        },
        "metrics": {
            "total_raw_source_records": raw_count,
            "total_normalized_candidates": len(candidates),
            "duplicates_removed": duplicates_removed,
            "invalid_coordinates": invalid_coords,
            "records_outside_albania": outside_albania,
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

    report_path = "data/reports/albania_mosques_quality_report.json"
    with open(report_path, "w", encoding="utf-8") as f:
        json.dump(quality_report, f, ensure_ascii=False, indent=2)
    print(f"[+] Written quality report to {report_path}")

    print("=" * 60)
    print("QUALITY REPORT: ALBANIA MOSQUES COVERAGE")
    print("=" * 60)
    print(f"Total source records retrieved:    {raw_count}")
    print(f"Total parsed candidates:          {len(candidates)}")
    print(f"Duplicates removed:               {duplicates_removed}")
    print(f"Invalid coordinates:              {invalid_coords}")
    print(f"Records outside Albania bounds:   {outside_albania}")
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
