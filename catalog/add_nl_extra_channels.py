#!/usr/bin/env python3
"""Voeg de echte NL-subkanalen toe: vers verifieren -> catalogus -> NSC -> Kotlin.

Alleen kanalen die nu (opnieuw) bewezen audio leveren komen erin. https waar mogelijk.
"""
import json
import re
import subprocess
import sys
from urllib.parse import urlparse

sys.path.insert(0, "/home/henkie/apps/radiomuziek/catalog")
from build_catalog import urlkey

BASE = "/home/henkie/apps/radiomuziek/catalog"
CAT = f"{BASE}/final_catalog.json"
NSC_APP = "/home/henkie/apps/radiomuziek/app/src/main/res/xml/network_security_config.xml"
KT = "/home/henkie/apps/radiomuziek/app/src/main/java/nl/jelle/radiomuziek/data/RadioCatalog.kt"

# naam -> NL-beschrijving (alleen ECHT onderscheiden subkanalen; geen bitrate-duplicaten)
WANTED = {
    "Sky Radio Hits": "Non-stop hits van nu",
    "Sky Radio 90's Hits": "Hits uit de jaren 90",
    "Sky Radio Nice & Easy": "Rustige feel good muziek",
    "Sky Radio Lounge": "Lounge en chillout",
    "Sky Radio Smooth Hits": "Smooth popklassiekers",
    "Radio 538 Nonstop": "Non-stop hits zonder presentatie",
    "Radio 538 Party": "Feestmuziek en partyhits",
    "Radio 538 Hitzone": "De grootste hits van nu",
    "Radio 538 Verr\u00fcckte Stunde": "Duitstalige partyhits",
    "KINK80s": "Alternatieve muziek uit de jaren 80",
    "Kink 90's": "Alternatieve muziek uit de jaren 90",
    "KINK DISTORTION": "Hardere alternatieve rock",
    "KINK DNA": "Hoekige alternatieve rock",
    "Qmusic Non-Stop": "Non-stop hits",
    "QMUSIC THEMA": "Wisselende themakanalen",
    "FunX Slow Jamz": "Rustige r&b en soul",
    "NPO FunX Dance": "Dance en elektronische muziek",
    "NPO FunX Amsterdam NL": "Urban uit Amsterdam",
    "Radio Veronica Live": "Live rock en hits",
    "Arrow CAZ!": "Classic rock en pop",
    "Arrow Bluesbox Radio": "Blues",
    "100% NL Non-Stop": "Non-stop Nederlandstalige muziek",
    "100% NL Liefde": "Nederlandstalige liefdesliedjes",
    "Sublime Jazz": "Jazz en soul",
    "Sublime Soul Classics": "Klassieke soul",
    "Sublime Sunday Chill": "Rustige soul en jazz",
    "BNR Business Beats": "Zakelijk nieuws met muziek",
    "Grand Prix Radio Classics": "Klassieke races en motorsport",
    "Grand Prix Radio Dance": "Dance voor het raceweekend",
    "Decibel Eurodance": "Eurodance uit de jaren 90",
    "Decibel Party!": "Feestmuziek en partyhits",
}


def probe(url, timeout=13):
    r = subprocess.run(
        ["curl", "-sL", "--max-time", str(timeout), "-o", "/dev/null",
         "-w", "%{http_code}|%{content_type}|%{size_download}",
         "-A", "Mozilla/5.0 (Linux; Android 15) hermes-check/1.0", url],
        capture_output=True, text=True, timeout=timeout + 8,
    )
    p = (r.stdout or "").split("|")
    if len(p) != 3:
        return False, "curl-fout"
    code, ctype, size = p
    n = int(float(size)) if size.replace(".", "").isdigit() else 0
    low = (ctype or "").lower()
    if code == "200" and n > 50000 and "html" not in low:
        return True, f"{n}B {ctype}"
    return False, f"http={code} bytes={n} type={ctype}"


def https_variant(url):
    cand = "https://" + url.split("://", 1)[1]
    ok, why = probe(cand)
    return cand if ok else None


def kt_escape(s: str) -> str:
    return s.replace("\\", "\\\\").replace('"', '\\"')


def entry_kt(c: dict) -> str:
    return (
        "        RadioStation(\n"
        f"            id = \"{kt_escape(c['id'])}\",\n"
        f"            name = \"{kt_escape(c['name'])}\",\n"
        f"            url = \"{kt_escape(c['url'])}\",\n"
        f"            description = \"{kt_escape(c['description'])}\",\n"
        f"            group = RadioGroup.{c['group']},\n"
        f"            bitrate = {int(c.get('bitrate') or 0)},\n"
        f"            codec = \"{kt_escape(c.get('codec') or '')}\"\n"
        "        ),\n"
    )


def main():
    cat = json.load(open(CAT))
    have = {urlkey(c["url"]) for c in cat}
    pool = {s["name"]: s for s in json.load(open(f"{BASE}/nl_extra.json")) if s.get("ok")}

    added, rejected = [], []
    for name, desc in WANTED.items():
        s = pool.get(name)
        if s is None:
            rejected.append((name, "niet in bronlijst"))
            continue
        if urlkey(s["url"]) in have:
            rejected.append((name, "staat al in catalogus"))
            continue
        ok, why = probe(s["url"])
        url = s["url"]
        if not ok:
            alt = https_variant(s["url"])
            if alt and probe(alt)[0]:
                url, ok, why = alt, True, "https-variant"
        if not ok:
            rejected.append((name, why))
            continue
        cid = re.sub(r"[^a-z0-9]+", "-", name.lower()).strip("-")
        while any(c["id"] == cid for c in cat):
            cid += "-x"
        added.append({
            "group": "NL", "name": name, "url": url, "description": desc,
            "bitrate": s.get("bitrate", 0), "codec": s.get("codec", ""),
            "kind": s.get("kind", ""), "id": cid,
        })
        have.add(urlkey(url))

    cat += added
    order = {"NL": 0, "GB": 1, "US": 2, "XMAS": 3}
    cat.sort(key=lambda c: (order.get(c["group"], 9), c["name"].lower()))
    json.dump(cat, open(CAT, "w"), indent=1, ensure_ascii=False)

    hosts = sorted({urlparse(c["url"]).hostname for c in cat
                    if c["url"].startswith("http://") and urlparse(c["url"]).hostname})
    with open(NSC_APP, "w") as f:
        f.write('<?xml version="1.0" encoding="utf-8"?>\n')
        f.write('<!-- Alleen voor deze radiohosts staat cleartext HTTP toe; de rest van de\n')
        f.write('     app blijft HTTPS-only (targetSdk 35 blokkeert HTTP standaard). -->\n')
        f.write('<network-security-config>\n')
        f.write('    <base-config cleartextTrafficPermitted="false" />\n')
        f.write('    <domain-config cleartextTrafficPermitted="true">\n')
        for h in hosts:
            f.write(f'        <domain includeSubdomains="true">{h}</domain>\n')
        f.write('    </domain-config>\n')
        f.write('</network-security-config>\n')
    # ook de bronversie in catalog/ gelijk houden
    open(f"{BASE}/network_security_config.xml", "w").write(open(NSC_APP).read())

    # Kotlin-lijst regenereren in dezelfde stijl
    kt = open(KT).read()
    start = kt.index("    val STATIONS: List<RadioStation> = listOf(")
    body_start = start + len("    val STATIONS: List<RadioStation> = listOf(\n")
    end = kt.index("\n    )\n", body_start)
    new_body = "".join(entry_kt(c) for c in cat)
    kt = kt[:body_start] + new_body + kt[end + 1:]
    open(KT, "w").write(kt)

    from collections import Counter
    print(f"toegevoegd: {len(added)}  | afgewezen: {len(rejected)}")
    for n, w in rejected:
        print(f"   afgewezen: {n[:34]:34} {w}")
    print(f"catalogus nu: {len(cat)}  {dict(Counter(c['group'] for c in cat))}")
    print(f"cleartext-hosts: {len(hosts)}")


if __name__ == "__main__":
    main()
