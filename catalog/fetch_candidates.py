#!/usr/bin/env python3
"""Haal radiokandidaten op uit radio-browser.info (per land/curatie) -> JSON."""
import json
import sys
import urllib.request

API = "https://de1.api.radio-browser.info/json/stations/search"


def fetch(params, label, attempts=4):
    import time

    q = "&".join(f"{k}={urllib.parse.quote(str(v))}" for k, v in params.items())
    last = None
    for i in range(attempts):
        try:
            req = urllib.request.Request(
                f"{API}?{q}", headers={"User-Agent": "hermes-radio-catalog/1.0"}
            )
            with urllib.request.urlopen(req, timeout=60) as r:
                data = json.load(r)
            print(f"{label}: {len(data)} stations")
            return data
        except Exception as e:  # transiente resets komen voor bij deze API
            last = e
            time.sleep(2 + i * 2)
    print(f"{label}: MISLUKT na {attempts} pogingen ({last})")
    return []


def slim(rows, group):
    out = []
    for s in rows:
        url = (s.get("url_resolved") or s.get("url") or "").strip()
        if not url:
            continue
        out.append(
            {
                "group": group,
                "name": (s.get("name") or "").strip(),
                "url": url,
                "homepage": (s.get("homepage") or "").strip(),
                "tags": (s.get("tags") or "").strip(),
                "country": s.get("countrycode"),
                "votes": s.get("votes", 0),
                "bitrate": s.get("bitrate", 0),
                "codec": s.get("codec", ""),
                "stationuuid": s.get("stationuuid"),
            }
        )
    return out


def main():
    import urllib.parse as up  # noqa: F401  (used via quote above)

    results = []
    common = {"hidebroken": "true", "order": "votes", "reverse": "true", "limit": 150}
    results += slim(fetch({**common, "countrycode": "NL"}, "NL"), "NL")
    results += slim(fetch({**common, "countrycode": "GB"}, "GB"), "GB")
    results += slim(fetch({**common, "countrycode": "US"}, "US"), "US")
    results += slim(fetch({**common, "tag": "christmas", "limit": 120}, "XMAS"), "XMAS")
    results += slim(
        fetch({**common, "tag": "classical", "countrycode": "GB", "limit": 60}, "GB-class"),
        "GB",
    )
    results += slim(
        fetch({**common, "tag": "news", "countrycode": "US", "limit": 60}, "US-news"), "US"
    )

    # dedupe op URL (hoogste votes wint)
    best = {}
    for s in results:
        cur = best.get(s["url"])
        if cur is None or s["votes"] > cur["votes"]:
            best[s["url"]] = s
    out = sorted(best.values(), key=lambda s: (s["group"], -s["votes"]))
    path = "/home/henkie/apps/radiomuziek/catalog/candidates.json"
    with open(path, "w") as f:
        json.dump(out, f, indent=1)
    print(f"TOTAAL uniek: {len(out)} -> {path}")
    for g in ("NL", "GB", "US", "XMAS"):
        print(f"  {g}: {sum(1 for s in out if s['group'] == g)}")


if __name__ == "__main__":
    main()
