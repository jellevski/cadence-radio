#!/usr/bin/env python3
"""Ontbrekende grote NL-zenders: zoek (parallel) + verifieer (parallel), incrementeel wegschrijven."""
import json
import sys
import time
import urllib.parse
import urllib.request
from concurrent.futures import ThreadPoolExecutor

sys.path.insert(0, "/home/henkie/apps/radiomuziek/catalog")
from verify_streams import check

API = "https://de1.api.radio-browser.info/json/stations/search"
OUT = "/home/henkie/apps/radiomuziek/catalog/nl_extra.json"
WANTED = [
    "100%NL", "BNL", "BNR", "Sterren NL", "Sky Radio", "Sublime", "Decibel",
    "Grand Prix Radio", "Radio Veronica", "Qmusic", "NPO Radio 2", "NPO Radio 1",
    "KINK", "FunX", "Radio 538", "Radio 10", "Arrow", "NPO Klassiek", "NPO 3FM",
]


def search(term):
    q = urllib.parse.urlencode(
        {"name": term, "hidebroken": "true", "order": "votes", "reverse": "true", "limit": 15}
    )
    for i in range(3):
        try:
            req = urllib.request.Request(
                f"{API}?{q}", headers={"User-Agent": "hermes-radio-catalog/1.0"}
            )
            with urllib.request.urlopen(req, timeout=40) as r:
                return term, json.load(r)
        except Exception:
            time.sleep(2 + i * 2)
    return term, []


def main():
    with ThreadPoolExecutor(max_workers=8) as ex:
        found = list(ex.map(search, WANTED))

    seen, picks = set(), []
    for term, rows in found:
        n = 0
        for s in rows:
            if s.get("countrycode") != "NL":
                continue
            url = (s.get("url_resolved") or "").strip()
            if not url or url in seen:
                continue
            seen.add(url)
            n += 1
            picks.append({
                "group": "NL", "name": (s.get("name") or "").strip(), "url": url,
                "homepage": (s.get("homepage") or "").strip(), "tags": (s.get("tags") or "").strip(),
                "country": "NL", "votes": s.get("votes", 0), "bitrate": s.get("bitrate", 0),
                "codec": s.get("codec", ""), "stationuuid": s.get("stationuuid"), "query": term,
            })
        print(f"  zoek '{term}': {n} nieuwe kandidaten")
    print(f"totaal te verifieren: {len(picks)}")

    done: list = []
    with ThreadPoolExecutor(max_workers=24) as ex:
        for res in ex.map(check, picks):
            done.append(res)
            json.dump(done, open(OUT, "w"), indent=1)  # incrementeel
    ok = [s for s in done if s["ok"]]
    print(f"werkend: {len(ok)}/{len(done)}")
    for s in sorted(ok, key=lambda x: -x["votes"]):
        print(f"  OK {s['votes']:6} {s['name'][:38]:38} {s['kind']:5} {s['bitrate']:>4}  [{s['query']}]")
    for s in [x for x in done if not x["ok"]][:10]:
        print(f"  -- {s['name'][:32]:32} {s['why'][:60]}  [{s['query']}]")


if __name__ == "__main__":
    main()
