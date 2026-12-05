#!/usr/bin/env python3
"""Upgrade http->https waar mogelijk; anders domein opnemen in cleartext-allowlist."""
import json
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor

sys.path.insert(0, "/home/henkie/apps/radiomuziek/catalog")
from verify_streams import sniff
from urllib.parse import urlparse

CAT = "/home/henkie/apps/radiomuziek/catalog/final_catalog.json"
NSC = "/home/henkie/apps/radiomuziek/catalog/network_security_config.xml"


def try_https(url):
    import tempfile

    cand = "https://" + url.split("://", 1)[1]
    with tempfile.NamedTemporaryFile(delete=False) as tmp:
        path = tmp.name
    try:
        r = subprocess.run(
            ["curl", "-sL", "--max-time", "9", "-o", path,
             "-w", "%{http_code}|%{content_type}|%{size_download}",
             "-A", "Mozilla/5.0 (Linux; Android 15) hermes-check/1.0", cand],
            capture_output=True, text=True, timeout=16,
        )
        parts = (r.stdout or "").split("|")
        if len(parts) != 3:
            return None
        code, ctype, size = parts
        try:
            n = int(float(size))
        except ValueError:
            n = 0
        head = open(path, "rb").read(16)
        if code == "200" and n > 2000 and sniff(head, ctype):
            return cand
        return None
    finally:
        import os

        os.unlink(path)


def main():
    cat = json.load(open(CAT))
    http_rows = [c for c in cat if c["url"].startswith("http://")]
    print(f"http-streams: {len(http_rows)} van {len(cat)}")
    with ThreadPoolExecutor(max_workers=16) as ex:
        upgrades = list(ex.map(lambda c: (c, try_https(c["url"])), http_rows))

    upgraded, cleartext = 0, set()
    for c, new in upgrades:
        if new:
            c["url"] = new
            c["scheme_upgraded"] = True
            upgraded += 1
        else:
            c["needs_cleartext"] = True
            cleartext.add(urlparse(c["url"]).hostname)

    # dubbele streams (zelfde URL, twee namen) opsporen
    seen, dupes = {}, []
    for c in cat:
        k = c["url"].replace("http://", "https://")
        if k in seen:
            dupes.append((seen[k], c["name"], c["url"]))
        else:
            seen[k] = c["name"]

    json.dump(cat, open(CAT, "w"), indent=1, ensure_ascii=False)
    domains = sorted(d for d in cleartext if d)
    with open(NSC, "w") as f:
        f.write('<?xml version="1.0" encoding="utf-8"?>\n')
        f.write('<!-- Alleen voor deze radiohosts staat cleartext HTTP toe; de rest\n')
        f.write('     van de app blijft HTTPS-only (targetSdk 35 blokkeert HTTP). -->\n')
        f.write('<network-security-config>\n')
        f.write('    <base-config cleartextTrafficPermitted="false" />\n')
        f.write('    <domain-config cleartextTrafficPermitted="true">\n')
        for d in domains:
            f.write(f'        <domain includeSubdomains="true">{d}</domain>\n')
        f.write('    </domain-config>\n')
        f.write('</network-security-config>\n')

    print(f"geupgraded naar https: {upgraded}")
    print(f"cleartext nodig voor {len(domains)} hosts -> {NSC}")
    for d in domains:
        print("   ", d)
    print(f"\nDubbele streams (zelfde URL): {len(dupes)}")
    for a, b, u in dupes:
        print(f"   '{a}' == '{b}'  ({u})")


if __name__ == "__main__":
    main()
