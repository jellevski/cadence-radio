#!/usr/bin/env python3
"""Bepaal welke werkende NL-streams ECHT nieuw zijn (geen duplicaat op bitrate).

Duplicaat = zelfde genormaliseerde stationsnaam als iets dat al in de catalogus staat,
of zelfde URL. Alleen nieuwe, onderscheiden kanalen blijven over.
"""
import json
import re
import sys
import unicodedata

sys.path.insert(0, "/home/henkie/apps/radiomuziek/catalog")
from build_catalog import urlkey

CAT = "/home/henkie/apps/radiomuziek/catalog/final_catalog.json"
EXTRA = "/home/henkie/apps/radiomuziek/catalog/nl_extra.json"
OUT = "/home/henkie/apps/radiomuziek/catalog/nl_new_channels.json"


def norm(name: str) -> str:
    s = unicodedata.normalize("NFKD", name).encode("ascii", "ignore").decode().lower()
    s = re.sub(r"\(.*?\)", " ", s)                      # (128k), (HQ) weg
    s = re.sub(r"\b\d+\s*k(bit|bps)?\b", " ", s)        # 192k weg
    s = re.sub(r"[-_]\s*http\b", " ", s)                # "- http" weg
    s = re.sub(r"[^a-z0-9]+", " ", s)
    return re.sub(r"\s+", " ", s).strip()


def main():
    cat = json.load(open(CAT))
    have_names = {norm(c["name"]) for c in cat if c["group"] == "NL"}
    have_urls = {urlkey(c["url"]) for c in cat}

    new = []
    seen = set()
    for s in json.load(open(EXTRA)):
        if not s.get("ok"):
            continue
        n = norm(s["name"])
        u = urlkey(s["url"])
        if n in have_names or u in have_urls or n in seen:
            continue
        seen.add(n)
        new.append({
            "group": "NL", "name": s["name"], "url": s["url"],
            "description": "", "bitrate": s.get("bitrate", 0),
            "codec": s.get("codec", ""), "kind": s.get("kind", ""),
            "votes": s.get("votes", 0),
            "id": re.sub(r"[^a-z0-9]+", "-", s["name"].lower()).strip("-"),
        })
    new.sort(key=lambda x: -x["votes"])
    json.dump(new, open(OUT, "w"), indent=1, ensure_ascii=False)
    print(f"echt nieuwe NL-kanalen: {len(new)}")
    for s in new:
        print(f"  {s['votes']:5} {s['name'][:38]:38} {s['codec']:6} {s['bitrate']:>4} {s['url'][:58]}")


if __name__ == "__main__":
    main()
