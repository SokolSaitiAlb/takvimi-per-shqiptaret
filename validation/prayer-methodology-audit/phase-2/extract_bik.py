import re, json, subprocess, os

base = "validation/prayer-methodology-audit/phase-2"
src = {
  2025: os.path.join(base, "sources", "takvimi2025.pdf"),
  2026: os.path.join(base, "sources", "takvimi2026vaktet.pdf"),
}

month_map = {
 "JANAR": 1, "SHKURT": 2, "MARS": 3, "PRILL": 4, "MAJ": 5, "QERSHOR": 6,
 "KORRIK": 7, "GUSHT": 8, "SHTATOR": 9, "TETOR": 10, "NËNTOR": 11, "DHJETOR": 12,
}

def page_text(pdf, p):
    return subprocess.check_output(["pdftotext", "-layout", "-f", str(p), "-l", str(p), pdf, "-"], text=True)

def parse_year(year, pdf):
    records = []
    for p in range(1, 32):
        text = page_text(pdf, p)
        # find month heading
        month = None
        for line in text.splitlines():
            m = re.search(r"\b([A-ZËÇ]+)\s+(I|II|III|IV|V|VI|VII|VIII|IX|X|XI|XII)\s*/\s*(\d{4})", line)
            if m and m.group(3) == str(year):
                name = m.group(1)
                if name in month_map:
                    month = month_map[name]
                    break
        if month is None:
            continue
        for line in text.splitlines():
            m = re.match(r"^\s*(\d{1,2})\s+e\s+\w+\*?\s+((?:\d{1,2}[:.]\d{2}\s+){7})(\d{1,2}[:.]\d{2})\s*$", line)
            if not m:
                continue
            day = int(m.group(1))
            times = [t.replace(".", ":") for t in m.group(2).split()]
            daylen = m.group(3).replace(".", ":")
            if len(times) != 7:
                continue
            # validate date
            import datetime
            try:
                d = datetime.date(year, month, day)
            except ValueError:
                continue
            rec = {
                "year": year,
                "month": month,
                "day": day,
                "date": d.isoformat(),
                "imsak": times[0],
                "sabah": times[1],
                "sunrise": times[2],
                "dhuhr": times[3],
                "asr": times[4],
                "maghrib": times[5],
                "isha": times[6],
                "day_length": daylen,
                "pdf_page": p,
                "source_url": "https://dituriaislame.com/wp-content/uploads/{}/01/takvimi{}.pdf".format(year, year if year==2025 else "2026vaktet"),
                "city_reference": "Kosovo base table (reference coordinate 42.5N, 21.0E; city offsets apply)",
            }
            records.append(rec)
    return records

for year, pdf in src.items():
    recs = parse_year(year, pdf)
    out = os.path.join(base, "extracted", f"bik_{year}_kosovo.json")
    with open(out, "w", encoding="utf-8") as f:
        json.dump({"year": year, "source": "BIK Takvim", "records": recs}, f, ensure_ascii=False, indent=2)
    print(year, "records:", len(recs))
