#!/usr/bin/env python3
"""Eindverificatie van de HELE catalogus: progressive EN HLS, met https-voorkeur.

- Progressive stream: 200 + >2000 bytes met echte audio-magic (2 pogingen).
- HLS (m3u8): master/variant volgen en een echt media-segment eisen.
- http-URL waar https werkt wordt vervangen; anders host in de cleartext-allowlist.
Rapporteert en schrapt alleen wat tweemaal echt niets teruggeeft.
"""
import json
import re
import sys
from collections import Counter
from concurrent.futures import ThreadPoolExecutor
from urllib.parse import urlparse

sys.path.insert(0, "/home/henkie/apps/radiomuziek/catalog")
import final_check2 as P
import verify_hls as H

CAT = "/home/henkie/apps/radiomuziek/catalog/final_catalog.json"
NSC = "/home/henkie/apps/radiomuziek/catalog/network_security_config.xml"


def relaxed_https(url):
    """https-variant testen; playlists zijn klein, dus geen bytes-drempel."""
    cand = "https://" + url.split("://", 1)[1]
    data = H.fetch(cand, timeout=12)
    if not data:
        return None
    text = data.decode("utf-8", "replace")
    if "#EXTM3U" in text or H.is_media(data):
        return cand
    return None


def verify_one(c):
    url = c["url"]
    if url.startswith("http://"):
        new = relaxed_https(url)
        if new:
            url = new
    if ".m3u8" in url.lower() or c.get("kind") == "hls":
        mode, size = H.verify(url)
        if mode:
            return {**c, "url": url}, True, f"hls {size}B", "hls"
        mode2, _ = H.verify(c["url"])
        if mode2:
            return {**c, "url": c["url"]}, True, "hls (http)", "hls"
        return c, False, "hls onbruikbaar", ""
    ok, why, kind = P.probe(url)
    if not ok:
        ok2, why2, kind2 = P.probe(url)
        if ok2:
            ok, why, kind = True, why2, kind2
        else:
            why = f"1e: {why} | 2e: {why2}"
    return {**c, "url": url}, ok, why, kind


def main():
    cat = json.load(open(CAT))
    print(f"eindverificatie van {len(cat)} streams (progressive + HLS)")
    good, bad = [], []
    with ThreadPoolExecutor(max_workers=6) as ex:
        for i, (c2, ok, why, kind) in enumerate(ex.map(verify_one, cat), 1):
            if ok:
                c2["kind"] = kind or c2.get("kind", "")
                good.append(c2)
            else:
                bad.append((c2["name"], why))
            if i % 25 == 0:
                print(f"  {i}/{len(cat)}")

    good.sort(key=lambda c: ({"NL": 0, "GB": 1, "US": 2, "XMAS": 3}.get(c["group"], 9),
                             c["name"].lower()))
    json.dump(good, open(CAT, "w"), indent=1, ensure_ascii=False)

    hosts = sorted({urlparse(c["url"]).hostname for c in good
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

    print(f"\nwerkend: {len(good)} | geschrapt: {len(bad)}")
    print(Counter(c["group"] for c in good))
    print(f"https: {sum(1 for c in good if c['url'].startswith('https'))} | "
          f"http (cleartext-allowlist, {len(hosts)} hosts): "
          f"{sum(1 for c in good if c['url'].startswith('http://'))}")
    print(f"hls-streams: {sum(1 for c in good if c.get('kind') == 'hls')}")
    for n, w in bad:
        print(f"   Eruit: {n[:38]:38} {w[:95]}")


if __name__ == "__main__":
    main()
