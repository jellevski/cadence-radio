#!/usr/bin/env python3
"""Laatste controle: elke URL uit final_catalog.json nogmaals echt testen; doden eruit."""
import json
import sys
from concurrent.futures import ThreadPoolExecutor

sys.path.insert(0, "/home/henkie/apps/radiomuziek/catalog")
from verify_streams import check

CAT = "/home/henkie/apps/radiomuziek/catalog/final_catalog.json"


def main():
    cat = json.load(open(CAT))
    print(f"controleren: {len(cat)} streams")
    with ThreadPoolExecutor(max_workers=24) as ex:
        results = list(ex.map(check, cat))
    good, bad = [], []
    for orig, res in zip(cat, results):
        if res["ok"]:
            orig["kind"] = res["kind"]
            orig["verified_http"] = res["http"]
            good.append(orig)
        else:
            bad.append((orig["name"], res["why"]))
    json.dump(good, open(CAT, "w"), indent=1, ensure_ascii=False)
    print(f"werkend: {len(good)}  |  verwijderd: {len(bad)}")
    for n, w in bad:
        print(f"   Eruit: {n[:40]:40} {w[:70]}")
    from collections import Counter
    print(Counter(c["group"] for c in good))


if __name__ == "__main__":
    main()
