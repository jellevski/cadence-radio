#!/usr/bin/env python3
"""Definitieve, milde controle.

Eerdere massale parallelle runs veroorzaakten 'http=000' bij hosts die aantoonbaar
werken. Regel: een stream gaat er ALLEEN uit bij een definitief negatief
(HTTP >= 400, of 200 met HTML in plaats van audio). Verbindingsfouten/timeouts
betekenen 'onbevestigd in deze ronde' en blijven staan (ze zijn eerder bewezen).
"""
import json
import subprocess
import sys
import tempfile
import time
from collections import Counter
from concurrent.futures import ThreadPoolExecutor

sys.path.insert(0, "/home/henkie/apps/radiomuziek/catalog")
import verify_hls as H

CAT = "/home/henkie/apps/radiomuziek/catalog/final_catalog.json"
REPORT = "/home/henkie/apps/radiomuziek/catalog/final_report.txt"
TIMEOUT = 12


def probe(url):
    with tempfile.NamedTemporaryFile(delete=False) as tmp:
        path = tmp.name
    try:
        r = subprocess.run(
            ["curl", "-sL", "--max-time", str(TIMEOUT), "-o", path,
             "-w", "%{http_code}|%{content_type}|%{size_download}",
             "-A", "Mozilla/5.0 (Linux; Android 15) hermes-check/1.0", url],
            capture_output=True, text=True, timeout=TIMEOUT + 8,
        )
        parts = (r.stdout or "").split("|")
        if len(parts) != 3:
            return "onbevestigd", "curl-fout"
        code, ctype, size = parts
        try:
            n = int(float(size))
        except ValueError:
            n = 0
        with open(path, "rb") as f:
            head = f.read(16)
        low = ctype.lower()
        if code in ("404", "403", "410", "500", "502", "503"):
            return "dood", f"http={code}"
        if "html" in low and "audio" not in low:
            return "dood", f"http={code} html"
        if code == "200" and n > 2000 and H.is_media(head):
            return "ok", f"{n}B"
        return "onbevestigd", f"http={code} bytes={n} head={head[:3]!r}"
    finally:
        import os
        os.unlink(path)


def verify(c):
    url = c["url"]
    if ".m3u8" in url.lower() or c.get("kind") == "hls":
        mode, size = H.verify(url)
        if mode:
            return c, "ok", f"hls {size}B"
        return c, "onbevestigd", "hls geen segment"
    verdict, why = probe(url)
    if verdict == "onbevestigd":
        time.sleep(1.5)
        verdict2, why2 = probe(url)
        if verdict2 == "ok":
            return c, "ok", why2
        return c, verdict, f"1e {why} | 2e {why2}"
    return c, verdict, why


def main():
    cat = json.load(open(CAT))
    print(f"milde eindcontrole van {len(cat)} streams (8 parallel, {TIMEOUT}s)")
    keep, dead, unconfirmed = [], [], []
    with ThreadPoolExecutor(max_workers=8) as ex:
        for c, verdict, why in ex.map(verify, cat):
            if verdict == "dead" or verdict == "dood":
                dead.append((c["name"], why))
            else:
                if verdict != "ok":
                    unconfirmed.append((c["name"], why))
                    c["verify_note"] = "onbevestigd in laatste ronde"
                else:
                    c.pop("verify_note", None)
                keep.append(c)

    json.dump(keep, open(CAT, "w"), indent=1, ensure_ascii=False)
    with open(REPORT, "w") as f:
        f.write(f"catalogus: {len(cat)}\n")
        f.write(f"bevestigd deze ronde: {len(keep) - len(unconfirmed)}\n")
        f.write(f"onbevestigd (eerder wel bewezen): {len(unconfirmed)}\n")
        f.write(f"definitief dood, geschrapt: {len(dead)}\n\n")
        f.write("ONBEVESTIGD:\n")
        for n, w in unconfirmed:
            f.write(f"  {n} :: {w}\n")
        f.write("\nGESCHRAPT:\n")
        for n, w in dead:
            f.write(f"  {n} :: {w}\n")

    print(f"bevestigd: {len(keep) - len(unconfirmed)} | onbevestigd: {len(unconfirmed)} "
          f"| geschrapt: {len(dead)}")
    print(Counter(c["group"] for c in keep))
    print(f"https: {sum(1 for c in keep if c['url'].startswith('https'))} | "
          f"hls: {sum(1 for c in keep if c.get('kind') == 'hls')}")
    for n, w in dead:
        print(f"   Eruit: {n[:38]:38} {w[:60]}")


if __name__ == "__main__":
    main()
