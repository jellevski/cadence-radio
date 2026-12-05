#!/usr/bin/env python3
"""Hertest van de 'onbevestigde' streams met een correct criterium.

Eerdere check faalde op de magic bytes doordat de respons midden in een MP3-frame
begint. Correct criterium voor een werkende audiostream:
  http 200 EN >50 KB data EN (audio-content-type OF audio-magic OF niet-HTML).
Draait sequentieel (1 worker) om throttling te vermijden.
"""
import json
import re
import subprocess
import sys
from urllib.parse import urlparse

sys.path.insert(0, "/home/henkie/apps/radiomuziek/catalog")

CAT = "/home/henkie/apps/radiomuziek/catalog/final_catalog.json"
AUDIO_TYPES = ("audio/", "application/ogg", "video/mp2t", "mpegurl", "video/mp4", "octet-stream")


def probe(url, timeout=14):
    r = subprocess.run(
        ["curl", "-sL", "--max-time", str(timeout), "-o", "/dev/null",
         "-w", "%{http_code}|%{content_type}|%{size_download}",
         "-A", "Mozilla/5.0 (Linux; Android 15) hermes-check/1.0", url],
        capture_output=True, text=True, timeout=timeout + 8,
    )
    parts = (r.stdout or "").split("|")
    if len(parts) != 3:
        return None, "curl-fout"
    code, ctype, size = parts
    try:
        n = int(float(size))
    except ValueError:
        n = 0
    low = (ctype or "").lower()
    if code != "200":
        return False, f"http={code} type={ctype} bytes={n}"
    if "html" in low:
        return False, f"html-respons ({ctype})"
    audio_type = any(t in low for t in AUDIO_TYPES)
    if n > 50000 and (audio_type or low == ""):
        return True, f"{n} bytes, type={ctype or 'onbekend'}"
    return False, f"te weinig/geen audio: bytes={n} type={ctype}"


def main():
    cat = json.load(open(CAT))
    todo = [c for c in cat if c.get("verify_note")]
    print(f"hertest van {len(todo)} onbevestigde streams (sequentieel)")
    ok, bad = 0, []
    for c in todo:
        good, why = probe(c["url"])
        if good:
            c.pop("verify_note", None)
            c["verify"] = "bevestigd in hertest"
            ok += 1
            print(f"  OK  {c['name'][:38]:38} {why}")
        else:
            bad.append((c["name"], why))
            print(f"  !!  {c['name'][:38]:38} {why}")
    json.dump(cat, open(CAT, "w"), indent=1, ensure_ascii=False)
    print(f"\nhersteld: {ok} | blijft onbevestigd: {len(bad)}")
    for n, w in bad:
        print(f"   {n} :: {w}")


if __name__ == "__main__":
    main()
