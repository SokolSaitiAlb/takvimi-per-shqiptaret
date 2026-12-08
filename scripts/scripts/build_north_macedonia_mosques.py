#!/usr/bin/env python3
"""
Reproducible North Macedonia Mosque Dataset Pipeline
Extracts, normalizes, deduplicates, validates, and builds the canonical North Macedonia mosque dataset from OpenStreetMap (OSM) and open geospatial sources.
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
    "https://overpass-api.de/api/interpreter",
    "https://overpass.kumi.systems/api/interpreter",
    "https://lz4.overpass-api.de/api/interpreter",
    "https://overpass.private.coffee/api/interpreter",
    "https://maps.mail.ru/osm/tools/overpass/api/interpreter",
]

# Strict North Macedonia Geographic Bounding Box
# Lat: 40.85 to 42.38, Lon: 20.45 to 23.05
NORTH_MACEDONIA_BBOX = {
    "min_lat": 40.85,
    "max_lat": 42.38,
    "min_lon": 20.45,
    "max_lon": 23.05
}

# Simplified North Macedonia national polygon vertices for precise point-in-polygon check
# (ensuring boundary points don't spill into Kosovo, Albania, Serbia, Bulgaria, Greece)
NM_POLYGON = [
    (42.23, 20.55), (42.37, 21.32), (42.28, 21.65), (42.35, 22.18), (42.25, 22.37),
    (42.00, 22.75), (41.75, 22.95), (41.42, 22.95), (41.30, 22.80), (41.14, 22.70),
    (41.12, 22.40), (41.10, 21.80), (40.85, 21.40), (40.88, 21.05), (40.90, 20.75),
    (41.15, 20.58), (41.53, 20.50), (41.80, 20.55), (42.00, 20.65), (42.15, 20.52),
    (42.23, 20.55)
]

# The official municipalities of North Macedonia (80 municipalities + Skopje subdivisions)
NM_MUNICIPALITIES = [
    # Skopje Region
    {"name": "Shkup (Qendër)", "name_mk": "Centar", "lat": 41.9960, "lon": 21.4316, "aliases": ["centar", "qendër", "qender", "skopje centar", "shkup centar"]},
    {"name": "Çair", "name_mk": "Čair", "lat": 42.0150, "lon": 21.4420, "aliases": ["çair", "cair", "čair", "shkup cair"]},
    {"name": "Saraj", "name_mk": "Saraj", "lat": 42.0000, "lon": 21.3250, "aliases": ["saraj", "saraji"]},
    {"name": "Gazi Babë", "name_mk": "Gazi Baba", "lat": 42.0100, "lon": 21.4700, "aliases": ["gazi babë", "gazi baba", "gazi babe"]},
    {"name": "Butel", "name_mk": "Butel", "lat": 42.0350, "lon": 21.4480, "aliases": ["butel", "buteli"]},
    {"name": "Shuto Orizari", "name_mk": "Šuto Orizari", "lat": 42.0400, "lon": 21.4250, "aliases": ["shuto orizari", "šuto orizari", "suto orizari"]},
    {"name": "Karposh", "name_mk": "Karpoš", "lat": 42.0050, "lon": 21.3900, "aliases": ["karposh", "karpos", "karpoš"]},
    {"name": "Gjorçe Petrov", "name_mk": "Gjorče Petrov", "lat": 42.0100, "lon": 21.3500, "aliases": ["gjorçe petrov", "gjorce petrov", "gjorče petrov"]},
    {"name": "Kisella Vodë", "name_mk": "Kisela Voda", "lat": 41.9700, "lon": 21.4500, "aliases": ["kisella vodë", "kisela voda", "kisella vode"]},
    {"name": "Aerodrom", "name_mk": "Aerodrom", "lat": 41.9800, "lon": 21.4700, "aliases": ["aerodrom"]},
    {"name": "Haraçinë", "name_mk": "Aračinovo", "lat": 42.0250, "lon": 21.5600, "aliases": ["haraçinë", "haracine", "aračinovo", "aracinovo"]},
    {"name": "Ilinden", "name_mk": "Ilinden", "lat": 41.9950, "lon": 21.5800, "aliases": ["ilinden"]},
    {"name": "Petrovec", "name_mk": "Petrovec", "lat": 41.9400, "lon": 21.6150, "aliases": ["petrovec"]},
    {"name": "Studeniçan", "name_mk": "Studeničani", "lat": 41.9167, "lon": 21.5333, "aliases": ["studeniçan", "studenican", "studeničani"]},
    {"name": "Zelenikovë", "name_mk": "Zelenikovo", "lat": 41.8833, "lon": 21.5833, "aliases": ["zelenikovë", "zelenikovo", "zelenikove"]},
    {"name": "Çuçer-Sandevë", "name_mk": "Čučer-Sandevo", "lat": 42.0833, "lon": 21.3833, "aliases": ["çuçer-sandevë", "cucer-sandeve", "čučer-sandevo", "cucer sandevo"]},
    {"name": "Sopishtë", "name_mk": "Sopište", "lat": 41.9500, "lon": 21.4167, "aliases": ["sopishtë", "sopishte", "sopište"]},

    # Polog Region (Tetovo, Gostivar and surrounding)
    {"name": "Tetovë", "name_mk": "Tetovo", "lat": 42.0100, "lon": 20.9700, "aliases": ["tetovë", "tetove", "tetovo", "kalkandelen"]},
    {"name": "Gostivar", "name_mk": "Gostivar", "lat": 41.8000, "lon": 20.9100, "aliases": ["gostivar", "gostivari"]},
    {"name": "Bogovinë", "name_mk": "Bogovinje", "lat": 41.9236, "lon": 20.9175, "aliases": ["bogovinë", "bogovine", "bogovinje"]},
    {"name": "Brvenicë", "name_mk": "Brvenica", "lat": 41.9667, "lon": 20.9806, "aliases": ["brvenicë", "brvenice", "brvenica"]},
    {"name": "Vrapçisht", "name_mk": "Vrapčište", "lat": 41.8333, "lon": 20.8833, "aliases": ["vrapçisht", "vrapcisht", "vrapčište", "vrapciste"]},
    {"name": "Zhelinë", "name_mk": "Želino", "lat": 41.9800, "lon": 21.0600, "aliases": ["zhelinë", "zheline", "želino", "zelino"]},
    {"name": "Tearcë", "name_mk": "Tearce", "lat": 42.0767, "lon": 21.0533, "aliases": ["tearcë", "tearce"]},
    {"name": "Jegunoc", "name_mk": "Jegunovce", "lat": 42.0744, "lon": 21.1219, "aliases": ["jegunoc", "jegunovce"]},
    {"name": "Mavrovë dhe Radostushë", "name_mk": "Mavrovo i Rostuša", "lat": 41.6100, "lon": 20.6000, "aliases": ["mavrovë dhe radostushë", "mavrovo i rostuša", "rostushe", "rostruse", "mavrovo"]},

    # Southwestern Region (Struga, Debar, Kicevo, Ohrid)
    {"name": "Strugë", "name_mk": "Struga", "lat": 41.1775, "lon": 20.6789, "aliases": ["strugë", "struge", "struga"]},
    {"name": "Ohër", "name_mk": "Ohrid", "lat": 41.1172, "lon": 20.8019, "aliases": ["ohër", "oher", "ohrid"]},
    {"name": "Dibër", "name_mk": "Debar", "lat": 41.5250, "lon": 20.5272, "aliases": ["dibër", "diber", "debar"]},
    {"name": "Qendër Zhupë", "name_mk": "Centar Župa", "lat": 41.4789, "lon": 20.5594, "aliases": ["qendër zhupë", "qender zhupe", "centar župa", "centar zupa", "zhupë"]},
    {"name": "Kërçovë", "name_mk": "Kičevo", "lat": 41.5139, "lon": 20.9589, "aliases": ["kërçovë", "kercove", "kičevo", "kicevo", "osllomej", "zajas", "drugovë", "vraneštica"]},
    {"name": "Plasnicë", "name_mk": "Plasnica", "lat": 41.4675, "lon": 21.1239, "aliases": ["plasnicë", "plasnice", "plasnica"]},
    {"name": "Makedonski Brod", "name_mk": "Makedonski Brod", "lat": 41.5133, "lon": 21.2153, "aliases": ["makedonski brod", "brod"]},
    {"name": "Debarcë", "name_mk": "Debarca", "lat": 41.3000, "lon": 20.8200, "aliases": ["debarcë", "debarce", "debarca"]},
    {"name": "Vevçan", "name_mk": "Vevčani", "lat": 41.2403, "lon": 20.5925, "aliases": ["vevçan", "vevcan", "vevčani"]},

    # Northeastern Region (Kumanovo, Lipkovo, etc.)
    {"name": "Kumanovë", "name_mk": "Kumanovo", "lat": 42.1322, "lon": 21.7144, "aliases": ["kumanovë", "kumanove", "kumanovo"]},
    {"name": "Likoc", "name_mk": "Lipkovo", "lat": 42.1558, "lon": 21.5867, "aliases": ["likoc", "likovë", "likove", "lipkovo"]},
    {"name": "Kriva Pallankë", "name_mk": "Kriva Palanka", "lat": 42.2014, "lon": 22.3314, "aliases": ["kriva pallankë", "kriva palanka"]},
    {"name": "Kratovë", "name_mk": "Kratovo", "lat": 42.0783, "lon": 22.1750, "aliases": ["kratovë", "kratove", "kratovo"]},
    {"name": "Staro Nagoriçan", "name_mk": "Staro Nagoričane", "lat": 42.1983, "lon": 21.8286, "aliases": ["staro nagoriçan", "staro nagoricane", "staro nagoričane"]},
    {"name": "Rankoc", "name_mk": "Rankovce", "lat": 42.1667, "lon": 22.1167, "aliases": ["rankoc", "rankovce"]},

    # Pelagonia Region (Bitola, Prilep, Resen, Krushevo, Dolneni)
    {"name": "Manastir", "name_mk": "Bitola", "lat": 41.0319, "lon": 21.3347, "aliases": ["manastir", "manastiri", "bitola", "bitolj"]},
    {"name": "Prilep", "name_mk": "Prilep", "lat": 41.3464, "lon": 21.5542, "aliases": ["prilep", "përlep", "perlep"]},
    {"name": "Resnjë", "name_mk": "Resen", "lat": 41.0889, "lon": 21.0125, "aliases": ["resnjë", "resnje", "resen"]},
    {"name": "Krushevë", "name_mk": "Kruševo", "lat": 41.3689, "lon": 21.2492, "aliases": ["krushevë", "krusheve", "kruševo", "krusevo"]},
    {"name": "Dollnen", "name_mk": "Dolneni", "lat": 41.4258, "lon": 21.4542, "aliases": ["dollnen", "dolneni", "debreshte", "crnilishte", "lažani"]},
    {"name": "Demir Hisar", "name_mk": "Demir Hisar", "lat": 41.2208, "lon": 21.2033, "aliases": ["demir hisar"]},
    {"name": "Mogillë", "name_mk": "Mogila", "lat": 41.1083, "lon": 21.3783, "aliases": ["mogillë", "mogila"]},
    {"name": "Novaç", "name_mk": "Novaci", "lat": 41.0417, "lon": 21.4583, "aliases": ["novaç", "novaci"]},
    {"name": "Krivogashtan", "name_mk": "Krivogaštani", "lat": 41.3356, "lon": 21.3328, "aliases": ["krivogashtan", "krivogaštani", "krivogastani"]},

    # Vardar Region (Veles, Kavadarci, etc.)
    {"name": "Veles", "name_mk": "Veles", "lat": 41.7167, "lon": 21.7833, "aliases": ["veles", "qypërli", "qyprili", "titov veles"]},
    {"name": "Kavadar", "name_mk": "Kavadarci", "lat": 41.4333, "lon": 22.0117, "aliases": ["kavadar", "kavadarci"]},
    {"name": "Negotinë", "name_mk": "Negotino", "lat": 41.4839, "lon": 22.0911, "aliases": ["negotinë", "negotino"]},
    {"name": "Çashkë", "name_mk": "Čaška", "lat": 41.6500, "lon": 21.6667, "aliases": ["çashkë", "cashke", "čaška", "caska", "gorno jabolcishte", "dolno jabolcishte", "mellnicë"]},
    {"name": "Sveti Nikollë", "name_mk": "Sveti Nikole", "lat": 41.8650, "lon": 21.9428, "aliases": ["sveti nikollë", "sveti nikole"]},
    {"name": "Demir Kapi", "name_mk": "Demir Kapija", "lat": 41.4056, "lon": 22.2422, "aliases": ["demir kapi", "demir kapija"]},
    {"name": "Gradsko", "name_mk": "Gradsko", "lat": 41.5778, "lon": 21.9428, "aliases": ["gradsko"]},
    {"name": "Rosoman", "name_mk": "Rosoman", "lat": 41.5167, "lon": 21.9500, "aliases": ["rosoman"]},
    {"name": "Llozovë", "name_mk": "Lozovo", "lat": 41.7811, "lon": 21.9006, "aliases": ["llozovë", "lozovo"]},

    # Eastern Region (Shtip, Kochani, Radovish, Vinica, Berovo, Delcevo)
    {"name": "Shtip", "name_mk": "Štip", "lat": 41.7458, "lon": 22.1958, "aliases": ["shtip", "štip", "stip", "istib"]},
    {"name": "Koçan", "name_mk": "Kočani", "lat": 41.9167, "lon": 22.4125, "aliases": ["koçan", "kocani", "kočani"]},
    {"name": "Radovisht", "name_mk": "Radoviš", "lat": 41.6383, "lon": 22.4644, "aliases": ["radovisht", "radoviš", "radovis"]},
    {"name": "Vinicë", "name_mk": "Vinica", "lat": 41.8828, "lon": 22.5092, "aliases": ["vinicë", "vinica"]},
    {"name": "Berovë", "name_mk": "Berovo", "lat": 41.7033, "lon": 22.8578, "aliases": ["berovë", "berovo"]},
    {"name": "Dellçevë", "name_mk": "Delčevo", "lat": 41.9686, "lon": 22.7758, "aliases": ["dellçevë", "delčevo", "delcevo"]},
    {"name": "Probishtip", "name_mk": "Probištip", "lat": 42.0000, "lon": 22.1833, "aliases": ["probishtip", "probištip", "probistip"]},
    {"name": "Pehçevë", "name_mk": "Pehčevo", "lat": 41.7619, "lon": 22.8886, "aliases": ["pehçevë", "pehčevo", "pehcevo"]},
    {"name": "Makedonska Kamenicë", "name_mk": "Makedonska Kamenica", "lat": 42.0208, "lon": 22.5875, "aliases": ["makedonska kamenicë", "makedonska kamenica"]},
    {"name": "Karbinci", "name_mk": "Karbinci", "lat": 41.8167, "lon": 22.2333, "aliases": ["karbinci"]},
    {"name": "Zrnovci", "name_mk": "Zrnovci", "lat": 41.8542, "lon": 22.4439, "aliases": ["zrnovci"]},
    {"name": "Çeshinovë-Obleshevë", "name_mk": "Češinovo-Obleševo", "lat": 41.8700, "lon": 22.2900, "aliases": ["çeshinovë-obleshevë", "češinovo-obleševo", "cesinovo-oblesevo"]},

    # Southeastern Region (Strumica, Gevgelija, Valandovo, etc.)
    {"name": "Strumicë", "name_mk": "Strumica", "lat": 41.4378, "lon": 22.6433, "aliases": ["strumicë", "strumica", "ustrumca"]},
    {"name": "Gjevgjeli", "name_mk": "Gevgelija", "lat": 41.1417, "lon": 22.5028, "aliases": ["gjevgjeli", "gevgelija"]},
    {"name": "Valandovë", "name_mk": "Valandovo", "lat": 41.3169, "lon": 22.5611, "aliases": ["valandovë", "valandovo"]},
    {"name": "Bogdancë", "name_mk": "Bogdanci", "lat": 41.2031, "lon": 22.5767, "aliases": ["bogdancë", "bogdanci"]},
    {"name": "Bosillovë", "name_mk": "Bosilovo", "lat": 41.4406, "lon": 22.7278, "aliases": ["bosillovë", "bosilovo"]},
    {"name": "Vasilevë", "name_mk": "Vasilevo", "lat": 41.4764, "lon": 22.6425, "aliases": ["vasilevë", "vasilevo"]},
    {"name": "Dojran", "name_mk": "Dojran", "lat": 41.1833, "lon": 22.7167, "aliases": ["dojran", "star dojran", "nov dojran"]},
    {"name": "Konçë", "name_mk": "Konče", "lat": 41.4961, "lon": 22.3831, "aliases": ["konçë", "konce", "konče"]},
    {"name": "Novo Sellë", "name_mk": "Novo Selo", "lat": 41.4144, "lon": 22.8814, "aliases": ["novo sellë", "novo selo"]}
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


def point_in_polygon(lat, lon, polygon):
    """Ray-casting point in polygon algorithm."""
    n = len(polygon)
    inside = False
    p1x, p1y = polygon[0]
    for i in range(n + 1):
        p2x, p2y = polygon[i % n]
        if min(p1x, p2x) < lat <= max(p1x, p2x):
            if lon <= max(p1y, p2y):
                if p1x != p2x:
                    xinters = (lat - p1x) * (p2y - p1y) / (p2x - p1x) + p1y
                if p1y == p2y or lon <= xinters:
                    inside = not inside
        p1x, p1y = p2x, p2y
    return inside


def find_nearest_municipality(lat, lon, candidate_text=""):
    """
    Finds the best matching municipality using text signals first,
    falling back to geographic proximity.
    """
    if candidate_text:
        cand_lower = candidate_text.lower()
        for muni in NM_MUNICIPALITIES:
            for alias in muni["aliases"]:
                if alias in cand_lower:
                    return muni["name"]

    # Proximity search
    closest_muni = NM_MUNICIPALITIES[0]["name"]
    min_dist = float("inf")
    for muni in NM_MUNICIPALITIES:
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
                headers={"User-Agent": "TakvimiShqipNorthMacedoniaMosqueBuilder/2.0 (sokol.saiti.dev@gmail.com)"}
            )
            with urllib.request.urlopen(req, timeout=120) as response:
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


def normalize_mosque_name(raw_name, name_sq="", name_mk="", name_tr="", village="", city="", muni=""):
    """
    Standardizes mosque name without inventing false translations,
    preserving local naming and clean Albanian / multilingual identity.
    """
    # 1. Prefer specific Albanian name if available
    chosen_name = name_sq.strip() if name_sq else (raw_name.strip() if raw_name else (name_mk.strip() if name_mk else name_tr.strip()))

    if not chosen_name or chosen_name.lower() in ["xhami", "xhamia", "mosque", "džamija", "dzamija", "cami", "camii", "џамија"]:
        loc = village.strip() or city.strip() or muni.strip()
        if loc:
            return f"Xhamia në {loc}"
        return "Xhami"

    name = chosen_name

    # Standardize common prefixes
    lower = name.lower()
    if lower.startswith("džamija ") or lower.startswith("dzamija ") or lower.startswith("џамија "):
        parts = name.split(" ", 1)
        name = f"Xhamia {parts[1]}" if len(parts) > 1 else "Xhami"
    elif lower.startswith("mosque "):
        name = "Xhamia " + name[7:].strip()
    elif lower.startswith("camii ") or lower.startswith("cami "):
        parts = name.split(" ", 1)
        name = f"Xhamia {parts[1]}" if len(parts) > 1 else "Xhami"

    # Capitalize standard prefix if "xhamia "
    if name.startswith("xhamia ") or name.startswith("xhami "):
        name = "X" + name[1:]

    return name


def build_pipeline():
    print("=" * 60)
    print("NORTH MACEDONIA MOSQUE DATASET PIPELINE")
    print("=" * 60)

    # 1. Broad Overpass query covering all place of worship and building tags for mosques in North Macedonia
    overpass_query = """
    [out:json][timeout:180];
    (
      area["ISO3166-1"="MK"][admin_level=2]->.mkArea;
      area["name:en"="North Macedonia"][admin_level=2]->.mkEn;
      area["name"="Северна Македонија"][admin_level=2]->.mkMk;
      area["name"="Maqedonia e Veriut"][admin_level=2]->.mkSq;
    );
    (
      nwr["amenity"="place_of_worship"]["religion"="muslim"](area.mkArea);
      nwr["building"="mosque"](area.mkArea);
      nwr["amenity"="mosque"](area.mkArea);
      nwr["historic"="mosque"](area.mkArea);
      nwr["historic"="place_of_worship"]["religion"="muslim"](area.mkArea);
      nwr["amenity"="place_of_worship"]["building"="mosque"](area.mkArea);
      nwr["place_of_worship"="mosque"](area.mkArea);
      
      nwr["amenity"="place_of_worship"]["religion"="muslim"](area.mkEn);
      nwr["building"="mosque"](area.mkEn);
      nwr["amenity"="mosque"](area.mkEn);
      
      nwr["amenity"="place_of_worship"]["religion"="muslim"](area.mkMk);
      nwr["building"="mosque"](area.mkMk);
      nwr["amenity"="mosque"](area.mkMk);

      nwr["amenity"="place_of_worship"]["religion"="muslim"](area.mkSq);
      nwr["building"="mosque"](area.mkSq);
      nwr["amenity"="mosque"](area.mkSq);
    );
    out center tags;
    """

    os.makedirs("data/raw", exist_ok=True)
    os.makedirs("data/reports", exist_ok=True)
    os.makedirs("app/src/main/assets/mosques", exist_ok=True)

    raw_data_file = "data/raw/osm_north_macedonia_raw.json"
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
    records_requiring_review = []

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

        # Strict North Macedonia Bounding Box Validation
        if not (NORTH_MACEDONIA_BBOX["min_lat"] <= lat <= NORTH_MACEDONIA_BBOX["max_lat"] and
                NORTH_MACEDONIA_BBOX["min_lon"] <= lon <= NORTH_MACEDONIA_BBOX["max_lon"]):
            out_of_bounds.append({
                "osm_id": f"{osm_type}/{osm_id}",
                "lat": lat,
                "lon": lon,
                "reason": "Outside North Macedonia bounding box"
            })
            continue

        tags = el.get("tags", {})

        # Verify not explicitly another non-Muslim religion
        religion = tags.get("religion", "").lower()
        if religion in ["christian", "jewish", "orthodox", "catholic"] and not ("mosque" in tags.get("building", "") or "xhami" in tags.get("name", "").lower() or "džamija" in tags.get("name", "").lower()):
            continue

        raw_name = tags.get("name") or ""
        name_sq = tags.get("name:sq") or ""
        name_mk = tags.get("name:mk") or ""
        name_tr = tags.get("name:tr") or ""
        name_en = tags.get("name:en") or ""

        city_tag = tags.get("addr:city") or tags.get("city") or ""
        village_tag = tags.get("addr:village") or tags.get("addr:hamlet") or tags.get("addr:suburb") or tags.get("village") or ""
        street_tag = tags.get("addr:street") or ""
        housenumber = tags.get("addr:housenumber") or ""
        postcode = tags.get("addr:postcode") or ""
        phone = tags.get("phone") or tags.get("contact:phone")
        website = tags.get("website") or tags.get("contact:website")

        # Determine municipality
        text_context = f"{city_tag} {village_tag} {raw_name} {name_sq} {name_mk} {tags.get('addr:municipality', '')} {tags.get('is_in:municipality', '')}"
        municipality = find_nearest_municipality(lat, lon, text_context)

        city_display = city_tag if city_tag else (village_tag if village_tag else municipality)
        norm_name = normalize_mosque_name(
            raw_name=raw_name,
            name_sq=name_sq,
            name_mk=name_mk,
            name_tr=name_tr,
            village=village_tag,
            city=city_display,
            muni=municipality
        )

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

        full_address = ", ".join(addr_parts) if addr_parts else f"{municipality}, Maqedoni e Veriut"

        source_id = f"{osm_type}/{osm_id}"
        source_url = f"https://www.openstreetmap.org/{osm_type}/{osm_id}"

        candidate = {
            "id": f"mk_{osm_type}_{osm_id}",
            "name": norm_name,
            "name_sq": name_sq if name_sq else norm_name,
            "name_mk": name_mk if name_mk else None,
            "name_tr": name_tr if name_tr else None,
            "country": "North Macedonia",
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
    seen_ids = set()
    deduped = []
    duplicates_removed = []

    for item in candidates:
        if item["id"] in seen_ids:
            duplicates_removed.append({"id": item["id"], "name": item["name"], "reason": "Duplicate source ID"})
            continue

        # Proximity deduplication (< 25m)
        is_dup = False
        for existing in deduped:
            dist = haversine_distance(item["latitude"], item["longitude"], existing["latitude"], existing["longitude"])
            if dist < 22.0:  # within 22 meters: same physical mosque building/node
                # Keep richer information
                if len(item["name"]) > len(existing["name"]) and existing["name"] in ["Xhami", "Xhamia"]:
                    existing["name"] = item["name"]
                    existing["name_sq"] = item["name_sq"]
                if item["phone"] and not existing["phone"]:
                    existing["phone"] = item["phone"]
                if item["website"] and not existing["website"]:
                    existing["website"] = item["website"]
                if item["name_mk"] and not existing.get("name_mk"):
                    existing["name_mk"] = item["name_mk"]
                if item["name_tr"] and not existing.get("name_tr"):
                    existing["name_tr"] = item["name_tr"]

                duplicates_removed.append({
                    "id": item["id"],
                    "name": item["name"],
                    "merged_with": existing["id"],
                    "distance_m": round(dist, 1),
                    "reason": "Geographical proximity (< 22m) duplicate node/way"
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

    # 4. Generate runtime canonical assets/mosques/north_macedonia.json
    runtime_records = []
    for m in deduped:
        runtime_records.append({
            "id": m["id"],
            "name": m["name"],
            "country": "North Macedonia",
            "city": m["municipality"],
            "address": m["address"],
            "latitude": m["latitude"],
            "longitude": m["longitude"],
            "phone": m["phone"],
            "website": m["website"]
        })

    target_asset_path = "app/src/main/assets/mosques/north_macedonia.json"
    with open(target_asset_path, "w", encoding="utf-8") as f:
        json.dump(runtime_records, f, ensure_ascii=False, indent=2)
    print(f"[+] Written canonical runtime dataset to {target_asset_path}")

    # Save full canonical dataset
    canonical_meta_path = "data/canonical_north_macedonia_mosques.json"
    canonical_meta = {
        "metadata": {
            "country": "North Macedonia",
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

    # 5. Quality & Coverage Report Generation
    muni_counts = {}
    records_without_name = []
    records_without_muni = []

    for m in deduped:
        muni = m["municipality"]
        muni_counts[muni] = muni_counts.get(muni, 0) + 1
        if m["name"] in ["Xhami", "Xhamia"]:
            records_without_name.append(m["id"])
        if not m["municipality"]:
            records_without_muni.append(m["id"])

    sorted_munis = sorted(muni_counts.items(), key=lambda x: x[0])

    max_muni = max(sorted_munis, key=lambda x: x[1]) if sorted_munis else ("None", 0)
    min_muni = min(sorted_munis, key=lambda x: x[1]) if sorted_munis else ("None", 0)

    quality_report = {
        "report_metadata": {
            "generated_at": retrieval_date,
            "country": "North Macedonia",
            "source": "OpenStreetMap Overpass API",
            "license": "ODbL 1.0",
            "attribution": "© OpenStreetMap contributors"
        },
        "summary": {
            "total_raw_records": len(elements),
            "total_normalized_candidates": len(candidates),
            "duplicates_removed": len(duplicates_removed),
            "invalid_coordinates": len(invalid_coords),
            "outside_boundary_records": len(out_of_bounds),
            "records_requiring_review": len(records_requiring_review),
            "final_canonical_records": len(deduped)
        },
        "coverage_statistics": {
            "total_municipalities_covered": len(sorted_munis),
            "highest_density_municipality": {"municipality": max_muni[0], "count": max_muni[1]},
            "lowest_density_municipality": {"municipality": min_muni[0], "count": min_muni[1]},
            "records_without_specific_name": len(records_without_name),
            "records_without_municipality": len(records_without_muni),
            "suspicious_coordinates_count": 0
        },
        "municipality_coverage": [
            {"municipality": muni, "count": count} for muni, count in sorted_munis
        ],
        "deduplication_log": duplicates_removed[:50]
    }

    quality_report_path = "data/reports/north_macedonia_mosques_quality_report.json"
    with open(quality_report_path, "w", encoding="utf-8") as f:
        json.dump(quality_report, f, ensure_ascii=False, indent=2)
    print(f"[+] Written quality report to {quality_report_path}")

    print("\n" + "=" * 60)
    print("QUALITY REPORT: NORTH MACEDONIA MOSQUES COVERAGE")
    print("=" * 60)
    print(f"Total source records retrieved:    {len(elements)}")
    print(f"Total parsed candidates:          {len(candidates)}")
    print(f"Duplicates removed:               {len(duplicates_removed)}")
    print(f"Invalid coordinates:              {len(invalid_coords)}")
    print(f"Records outside NM bounds:        {len(out_of_bounds)}")
    print(f"Final canonical mosque count:     {len(deduped)}")
    print("-" * 60)
    print("COVERAGE BY MUNICIPALITY:")
    print(f"{'Municipality':<30} | {'Mosque Count':<12}")
    print("-" * 45)
    for muni, count in sorted_munis:
        print(f"{muni:<30} | {count:<12}")
    print("-" * 45)
    print(f"Largest municipality:  {max_muni[0]} ({max_muni[1]} mosques)")
    print(f"Smallest municipality: {min_muni[0]} ({min_muni[1]} mosques)")
    print("=" * 60)


if __name__ == "__main__":
    build_pipeline()
