#!/usr/bin/env python3
"""Voeg de geverifieerde BBC HLS-streams toe aan de catalogus + werk de cleartext-lijst bij."""
import json
import re
import subprocess
import sys
import tempfile
from urllib.parse import urlparse

sys.path.insert(0, "/home/henkie/apps/radiomuziek/catalog")
from fix_scheme import try_https

CAT = "/home/henkie/apps/radiomuziek/catalog/final_catalog.json"
BBC = "/home/henkie/apps/radiomuziek/catalog/bbc_hls_verified.json"
NSC = "/home/henkie/apps/radiomuziek/catalog/network_security_config.xml"

# nette naam -> (weergavenaam, beschrijving)
NAMES = {
    "bbc radio 1": ("BBC Radio 1", "Populaire pop- en hitszender"),
    "bbc radio 1xtra": ("BBC Radio 1Xtra", "Urban, hiphop en grime"),
    "bbc radio 1 dance": ("BBC Radio 1 Dance", "Dance en elektronische muziek"),
    "bbc radio 2": ("BBC Radio 2", "Grootste Britse popzender"),
    "bbc radio 3": ("BBC Radio 3", "Klassieke muziek en cultuur"),
    "bbc radio 3 unwind": ("BBC Radio 3 Unwind", "Rustige klassieke muziek"),
    "bbc radio 4": ("BBC Radio 4", "Nieuws, drama en documentaires"),
    "bbc radio 4 extra": ("BBC Radio 4 Extra", "Archief: hoorspelen en comedy"),
    "bbc radio 5 live": ("BBC Radio 5 Live", "Nieuws en live sport"),
    "bbc radio 6 music": ("BBC Radio 6 Music", "Alternatief en muziekgeschiedenis"),
    "bbc live news": ("BBC News", "Non-stop BBC-nieuws"),
}
# niet meenemen: video-streams en niet-Engelstalige diensten
SKIP = re.compile(r"720p|afrique|arabic|somali|world service", re.I)


def main():
    cat = json.load(open(CAT))
    bbc = json.load(open(BBC))

    best = {}
    for c in bbc:
        if SKIP.search(c["name"]):
            continue
        key = re.sub(r"\s*\(\d+k\)\s*$", "", c["name"]).strip().lower()
        if key not in NAMES:
            continue
        cur = best.get(key)
        if cur is None or (c.get("bitrate") or 0) > (cur.get("bitrate") or 0):
            best[key] = c

    added = 0
    for key, c in sorted(best.items()):
        name, desc = NAMES[key]
        if any(x["name"] == name for x in cat):
            print(f"  bestaat al: {name}")
            continue
        url = try_https(c["url"]) or c["url"]
        entry = {
            "group": "GB",
            "name": name,
            "url": url,
            "description": desc,
            "bitrate": c.get("bitrate") or 0,
            "codec": "HLS/AAC",
            "kind": "hls",
            "id": re.sub(r"[^a-z0-9]+", "-", name.lower()).strip("-"),
            "source": "bbc-hls",
        }
        cat.append(entry)
        added += 1
        print(f"  toegevoegd: {name:22} {entry['bitrate']:>4}k {'https' if url.startswith('https') else 'http'}")

    # id-collisies oplossen
    seen = {}
    for c in cat:
        base = c["id"]
        if base in seen:
            seen[base] += 1
            c["id"] = f"{base}-{seen[base]}"
        else:
            seen[base] = 1

    cat.sort(key=lambda c: ({"NL": 0, "GB": 1, "US": 2, "XMAS": 3}.get(c["group"], 9),
                            c["name"].lower()))
    json.dump(cat, open(CAT, "w"), indent=1, ensure_ascii=False)

    # cleartext-allowlist opnieuw genereren uit de HELE catalogus
    hosts = sorted({urlparse(c["url"]).hostname for c in cat
                    if c["url"].startswith("http://") and urlparse(c["url"]).hostname})
    with open(NSC, "w") as f:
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

    from collections import Counter
    print(f"\n{added} BBC-streams toegevoegd; catalogus nu {len(cat)}")
    print(Counter(c["group"] for c in cat))
    print(f"cleartext-hosts: {len(hosts)}")


if __name__ == "__main__":
    main()
