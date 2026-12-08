import json, re, datetime, os
base="validation/prayer-methodology-audit/phase-2"
for year in [2025,2026]:
    data=json.load(open(os.path.join(base,"extracted",f"bik_{year}_kosovo.json"),encoding="utf-8"))
    recs=data["records"]
    dates=[r["date"] for r in recs]
    print(f"=== {year} ===")
    print("records:", len(recs))
    print("unique dates:", len(set(dates)))
    exp=set()
    d0=datetime.date(year,1,1)
    for i in range(366 if (year%4==0 and (year%100!=0 or year%400==0)) else 365):
        exp.add((d0+datetime.timedelta(days=i)).isoformat())
    missing=sorted(exp-set(dates))
    extra=sorted(set(dates)-exp)
    ok=True
    for r in recs:
        d=datetime.date.fromisoformat(r["date"])
        if d.year != year: ok=False
        for k in ["imsak","sabah","sunrise","dhuhr","asr","maghrib","isha","day_length"]:
            if not re.fullmatch(r"\d{1,2}:\d{2}", r[k]): ok=False
    bad=0
    for r in recs:
        t=[r["imsak"],r["sabah"],r["sunrise"],r["dhuhr"],r["asr"],r["maghrib"],r["isha"]]
        mins=[int(x.split(':')[0])*60+int(x.split(':')[1]) for x in t]
        if mins != sorted(mins): bad+=1
    print("expected days:", len(exp))
    print("all dates valid & times well-formed:", ok)
    print("missing dates:", len(missing), missing[:5])
    print("extra dates:", len(extra), extra[:5])
    print("rows with non-monotonic times:", bad)
    print("pdf pages used:", sorted(set(r["pdf_page"] for r in recs)))
    print("first:", recs[0]["date"], recs[0]["imsak"], recs[0]["sabah"], recs[0]["sunrise"], recs[0]["dhuhr"], recs[0]["asr"], recs[0]["maghrib"], recs[0]["isha"])
    print("last:", recs[-1]["date"], recs[-1]["imsak"], recs[-1]["sabah"], recs[-1]["sunrise"], recs[-1]["dhuhr"], recs[-1]["asr"], recs[-1]["maghrib"], recs[-1]["isha"])
