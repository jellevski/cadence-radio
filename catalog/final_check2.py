#!/usr/bin/env python3
"""Voorzichtige eindcontrole: lage concurrency, langere timeout, 2 pogingen.

Eerdere runs gaven 'bytes=0' bij http=200 door throttling van de hosts; een stream
wordt daarom pas geschrapt als hij TWEE keer achter elkaar echt niets teruggeeft.
"""
import json
import subprocess
import sys
import tempfile
import time
from concurrent.futures import ThreadPoolExecutor

sys.path.insert(0, "/home/henkie/apps/radiomuziek/catalog")
from verify_streams import sniff

CAT = "/home/henkie/apps/radiomuziek/catalog/final_catalog.json"
ATTEMPTS = 2
TIMEOUT = 15
WORKERS = 6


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
            return False, "curl-fout", ""
        code, ctype, size = parts
        try:
            n = int(float(size))
        except ValueError:
            n = 0
        with open(path, "rb") as f:
            head = f.read(16)
        kind = sniff(head, ctype)
        if code == "200" and n > 2000 and kind:
            return True, f"{kind} {n}B", kind
        return False, f"http={code} type={ctype} bytes={n} head={head[:3]!r}", ""
    finally:
        import os
        os.unlink(path)


def main():
    cat = json.load(open(CAT))
    print(f"voorzichtige controle van {len(cat)} streams "
          f"({WORKERS} parallel, {ATTEMPTS} pogingen, {TIMEOUT}s)")
    results = []
    with ThreadPoolExecutor(max_workers=WORKERS) as ex:
        futures = {ex.submit(probe, c["url"]): c for c in cat}
        for i, fut in enumerate(futures, 1):
            c = futures[fut]
            ok, why, kind = fut.result()
            if not ok:
                time.sleep(1)
                ok2, why2, kind2 = probe(c["url"])
                if ok2:
                    ok, why, kind = True, why2, kind2
                else:
                    why = f"1e: {why} | 2e: {why2}"
            results.append((c, ok, why, kind))
            if i % 20 == 0:
                print(f"  {i}/{len(cat)} gedaan")

    good, bad = [], []
    for c, ok, why, kind in results:
        if ok:
            c["kind"] = kind
            good.append(c)
        else:
            bad.append((c["name"], why))

    json.dump(good, open(CAT, "w"), indent=1, ensure_ascii=False)
    from collections import Counter
    print(f"\nwerkend: {len(good)} | geschrapt: {len(bad)}")
    print(Counter(c["group"] for c in good))
    for n, w in bad:
        print(f"   Eruit: {n[:38]:38} {w[:90]}")


if __name__ == "__main__":
    main()
