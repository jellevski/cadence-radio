#!/usr/bin/env python3
"""Zoek specifieke ontbrekende NL-zenders op naam en verifieer hun stream."""
import json
import sys
import urllib.parse
import urllib.request

sys.path.insert(0, "/home/henkie/apps/radiomuziek/catalog")
from verify_streams import check  # hergebruik dezelfde echte verificatie

API = "https://de1.api.radio-browser.info/json/stations/search"
WANTED = [
    "100%NL", "BNR", "Sterren NL", "Sky Radio", "Sublime", "Decibel",
    "Grand Prix Radio", "Radio Veronica", "Qmusic", "NPO Radio 2",
    "KINK", "FunX", "Radio 538", "ESPN", "Arrow",
]


def search(term, attempts=4):
    import time
    q = urllib.parse.urlencode(
        {"name": term, "hidebroken": "true", "order": "votes", "reverse": "true", "limit": 12}
    )
    for i in range(attempts):
        try:
            req = urllib.request.Request(
                f"{API}?{q}", headers={"User-Agent": "hermes-radio-catalog/1.0"}
            )
            with urllib.request.urlopen(req, timeout=45) as r:
                return json.load(r)
        except Exception:
            time.sleep(2 + i * 2)
    return []


def main():
    seen, picks = set(), []
    for term in WANTED:
        for s in search(term):
            if s.get("countrycode") != "NL":
                continue
            url = (s.get("url_resolved") or "").strip()
            if not url or url in seen:
                continue
            seen.add(url)
            picks.append(
                {
                    "group": "NL",
                    "name": (s.get("name") or "").strip(),
                    "url": url,
                    "homepage": (s.get("homepage") or "").strip(),
                    "tags": (s.get("tags") or "").strip(),
                    "country": "NL",
                    "votes": s.get("votes", 0),
                    "bitrate": s.get("bitrate", 0),
                    "codec": s.get("codec", ""),
                    "stationuuid": s.get("stationuuid"),
                    "query": term,
                }
            )
    print(f"kandidaten voor ontbrekende NL-zenders: {len(picks)}")
    out = [check(p) for p in picks]
    json.dump(out, open("/home/henkie/apps/radiomuziek/catalog/nl_extra.json", "w"), indent=1)
    for s in sorted(out, key=lambda x: (x["query"], -x["votes"])):
        mark = "OK " if s["ok"] else "   "
        print(f"{mark}{s['query']:18} {s['name'][:40]:40} {s['kind']:5} {s['bitrate']:>4}"
              f" {'' if s['ok'] else s['why'][:50]}")


if __name__ == "__main__":
    main()
