import csv, math, datetime, zoneinfo

def julian_day(y,m,d):
    if m <= 2:
        y -= 1; m += 12
    A = math.floor(y/100)
    B = 2 - A + math.floor(A/4)
    return math.floor(365.25*(y+4716)) + math.floor(30.6001*(m+1)) + d + B - 1524.5

def solar_params(jd):
    T = (jd - 2451545.0)/36525.0
    L0 = 280.46646 + 36000.76983*T + 0.0003032*T*T
    M = 357.52911 + 35999.05029*T - 0.0001537*T*T
    e = 0.016708634 - 0.000042037*T - 0.0000001267*T*T
    C = (1.914602 - 0.004817*T - 0.000014*T*T)*math.sin(math.radians(M)) + (0.019993 - 0.000101*T)*math.sin(math.radians(2*M)) + 0.000289*math.sin(math.radians(3*M))
    true_long = L0 + C
    true_anom = M + C
    rad = math.radians(23.439291 - 0.0130042*T - 0.0000001639*T*T + 0.0000005036*T*T*T)
    ra = math.degrees(math.atan2(math.cos(rad)*math.sin(math.radians(true_long)), math.cos(math.radians(true_long))))
    dec = math.degrees(math.asin(math.sin(rad)*math.sin(math.radians(true_long))))
    # equation of time minutes
    eot = 4*(L0 - ra)  # minutes (approx)
    # normalize
    while eot > 720: eot -= 1440
    while eot < -720: eot += 1440
    return dec, eot

def hour_angle(lat, dec, zenith_deg):
    # cos H = (cos z - sin lat sin dec)/(cos lat cos dec)
    latr = math.radians(lat); decr = math.radians(dec)
    zr = math.radians(zenith_deg)
    cosh = (math.cos(zr) - math.sin(latr)*math.sin(decr))/(math.cos(latr)*math.cos(decr))
    if cosh < -1 or cosh > 1:
        return None
    return math.degrees(math.acos(cosh))

def solar_noon_utc(jd, lon, eot):
    # jd at 0h UT; solar noon UTC hour
    noon = 12.0 - (lon/15.0) - (eot/60.0)
    return noon

def utc_time_to_local(date, utc_hours, tzname):
    # utc_hours may be fractional; construct datetime in UTC
    if utc_hours is None:
        return None
    # handle >24 or <0
    base = datetime.datetime(date.year, date.month, date.day, 0, 0, 0, tzinfo=datetime.timezone.utc)
    dt = base + datetime.timedelta(hours=utc_hours)
    local = dt.astimezone(zoneinfo.ZoneInfo(tzname))
    return local.strftime("%H:%M")

def calc_profile(lat, lon, tzname, date, fajr_ang, isha_ang, madhab, hl_policy):
    jd = julian_day(date.year, date.month, date.day)
    dec, eot = solar_params(jd)
    noon_utc = solar_noon_utc(jd, lon, eot)
    # sunrise/sunset (apparent 90.833)
    ha_sun = hour_angle(lat, dec, 90.833333)
    sunrise_utc = None if ha_sun is None else noon_utc - ha_sun/15.0
    sunset_utc = None if ha_sun is None else noon_utc + ha_sun/15.0
    # fajr
    ha_fajr = hour_angle(lat, dec, 90.0 + fajr_ang)
    fajr_utc = None if ha_fajr is None else noon_utc - ha_fajr/15.0
    # isha
    ha_isha = hour_angle(lat, dec, 90.0 + isha_ang)
    isha_utc = None if ha_isha is None else noon_utc + ha_isha/15.0
    # asr numerical
    alt_noon = math.degrees(math.asin(math.sin(math.radians(lat))*math.sin(math.radians(dec)) + math.cos(math.radians(lat))*math.cos(math.radians(dec))*math.cos(math.radians(0))))
    # cot(alt_noon)
    cot_noon = 1/math.tan(math.radians(alt_noon)) if math.tan(math.radians(alt_noon)) != 0 else float('inf')
    shadow_factor = 2.0 if madhab == "Hanafi" else 1.0
    target_ratio = shadow_factor + cot_noon
    # scan H from 0 to 180
    asr_utc = None
    for i in range(0, 180*60+1):
        H = i/60.0  # degrees
        # altitude at hour angle H
        alt = math.degrees(math.asin(math.sin(math.radians(lat))*math.sin(math.radians(dec)) + math.cos(math.radians(lat))*math.cos(math.radians(dec))*math.cos(math.radians(H))))
        if alt <= 0:
            break
        ratio = 1/math.tan(math.radians(alt))
        if ratio >= target_ratio:
            asr_utc = noon_utc + H/15.0
            break
    # dhuhr = noon
    dhuhr_utc = noon_utc
    # format
    def f(x): 
        return utc_time_to_local(date, x, tzname) if x is not None else "NA"
    return {
        "fajr": f(fajr_utc), "sunrise": f(sunrise_utc), "dhuhr": f(dhuhr_utc),
        "asr": f(asr_utc), "maghrib": f(sunset_utc), "isha": f(isha_utc)
    }

# read adhan results
rows = []
for line in open("validation/phase-3.3/adhan_results.csv"):
    parts=line.strip().split("|")
    if len(parts)<12: continue
    rows.append({"location":parts[0],"zoneId":parts[1],"date":parts[2],"lat":parts[3],"lon":parts[4],"profileId":parts[5],"Fajr":parts[6],"Sunrise":parts[7],"Dhuhr":parts[8],"Asr":parts[9],"Maghrib":parts[10],"Isha":parts[11]})
# map profile id to params
profmap = {
 "MWL_18_17_Hanafi": (18.0,17.0,"Hanafi"),
 "REGIONAL_18_16.5_Hanafi": (18.0,16.5,"Hanafi"),
 "MWL_18_17_Shafi": (18.0,17.0,"Shafi")
}
out_rows=[]
diffs=[]
for r in rows:
    date = datetime.date.fromisoformat(r["date"])
    lat=float(r['lat']); lon=float(r['lon']); tz=r['zoneId']; loc=r['location']
    pid=r['profileId']
    fa,ia,mad = profmap[pid]
    ind = calc_profile(lat,lon,tz,date,fa,ia,mad,"Middle")
    # compare each prayer
    for prayer in ["fajr","sunrise","dhuhr","asr","maghrib","isha"]:
        a = r[prayer.capitalize() if prayer!="maghrib" else "Maghrib"] if False else None
    # adhan columns are capitalized
    adhan = { "fajr": r["Fajr"], "sunrise": r["Sunrise"], "dhuhr": r["Dhuhr"], "asr": r["Asr"], "maghrib": r["Maghrib"], "isha": r["Isha"] }
    for prayer in ["fajr","sunrise","dhuhr","asr","maghrib","isha"]:
        if ind[prayer]=="NA" or adhan[prayer]=="NA":
            diffs.append((loc,date,pid,prayer,ind[prayer],adhan[prayer],None))
            continue
        # minutes diff
        def tomin(s): 
            h,m=s.split(":"); return int(h)*60+int(m)
        d = tomin(ind[prayer]) - tomin(adhan[prayer])
        diffs.append((loc,date,pid,prayer,ind[prayer],adhan[prayer],d))
        out_rows.append((loc,date,pid,prayer,ind[prayer],adhan[prayer],d))

# write comparison csv
import csv
with open("validation/phase-3.3/comparison.csv","w",newline="") as f:
    w=csv.writer(f)
    w.writerow(["location","date","profile","prayer","independent","adhan","diff_minutes"])
    for row in out_rows:
        w.writerow(row)

# summary
from collections import defaultdict
summary=defaultdict(list)
for loc,date,pid,prayer,ind,adh,d in diffs:
    if d is not None:
        summary[(pid,prayer)].append(abs(d))
print("rows:", len(out_rows))
for k,v in sorted(summary.items()):
    print(k, "n=",len(v), "max=",max(v), "mean=",round(sum(v)/len(v),2), "median=",sorted(v)[len(v)//2])
# count failures >60s? (1 min)
fails=[x for x in diffs if x[6] is not None and abs(x[6])>1]
print("diffs >1 min:", len(fails))
for x in fails[:20]: print("FAIL", x)
