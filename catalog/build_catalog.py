#!/usr/bin/env python3
"""Bouw de definitieve zendercatalogus uit: webapi-curatie + eigen verificatie."""
import json
import re
import unicodedata

BASE = "/home/henkie/apps/radiomuziek/catalog"

# Officiele endpoints die ik als eerste zelf heb geverifieerd (MP3-audio bewezen).
OFFICIAL = [
    ("NPO Radio 1 (NOS)", "https://icecast.omroep.nl/radio1-bb-mp3", "NL", 192,
     "Nieuws, achtergronden en sport"),
    ("NPO Radio 2", "https://icecast.omroep.nl/radio2-bb-mp3", "NL", 192,
     "Er is maar een NPO Radio 2"),
    ("Radio 538", "https://playerservices.streamtheworld.com/api/livestream-redirect/RADIO538.mp3",
     "NL", 128, "De beste hits en entertainment"),
    ("Sky Radio", "https://playerservices.streamtheworld.com/api/livestream-redirect/SKYRADIO.mp3",
     "NL", 128, "Feel good muziek, non-stop"),
    ("Qmusic", "https://playerservices.streamtheworld.com/api/livestream-redirect/QMUSIC.mp3",
     "NL", 128, "Q klinkt beter met jou"),
]

# Verplichte NL-merken (aanvulling op de webapi-curatie); sleutel = exacte naam in de bron.
MUST_NL = [
    "100% NL", "BNR Nieuwsradio", "Sky Radio", "Sublime - Live", "Radio Veronica",
    "Grand Prix Radio", "NPO Sterren NL", "NPO 3FM", "NPO Klassiek", "KINK",
    "NPO FunX NL", "Arrow Classic Rock", "Radio 10", "SLAM!", "Qmusic",
    "Radio 538", "Concertzender Baroque", "Pinguin Radio", "Radio Rijnmond",
    "L1 Radio", "RTV Noord Holland (NH Radio)", "Radio M Utrecht", "Tukker FM",
    "Radio Decibel", "KINK CLASSICS", "Slam! Mixmarathon", "Joe 70s & 80s",
]

# Feitelijke NL-omschrijvingen voor zenders die de webapi-curatie niet dekte.
EXTRA_DESC = {
    "100% NL": "Nederlandstalige pop en hits",
    "BNR Nieuwsradio": "Zakelijk nieuws en actualiteit",
    "Sky Radio": "Feel good muziek, non-stop",
    "Sublime - Live": "Jazz, soul en funk",
    "Radio Veronica": "Klassieke rock en hits",
    "Grand Prix Radio": "Formule 1 en motorsport",
    "NPO Sterren NL": "Nederlandstalige muziek",
    "NPO 3FM": "Alternative pop en nieuwe muziek",
    "NPO Klassiek": "Klassieke muziek",
    "KINK": "Alternatieve rock en indie",
    "NPO FunX NL": "Urban en Nederlands talent",
    "Arrow Classic Rock": "Klassieke rock",
    "Radio 10": "Grootste hits aller tijden",
    "SLAM!": "Dance en hits",
    "Qmusic": "Hits en entertainment",
    "Radio 538": "Hits en entertainment",
    "Concertzender Baroque": "Barokmuziek",
    "Pinguin Radio": "Indie en alternative",
    "Radio Rijnmond": "Regionale omroep Rotterdam",
    "L1 Radio": "Regionale omroep Limburg",
    "RTV Noord Holland (NH Radio)": "Regionale omroep Noord-Holland",
    "Radio M Utrecht": "Regionale omroep Utrecht",
    "Tukker FM": "Regionale muziek Twente",
    "Radio Decibel": "Dance en eurodance",
    "KINK CLASSICS": "Klassieke alternatieve rock",
    "Slam! Mixmarathon": "Non-stop dancemixen",
    "Joe 70s & 80s": "Hits uit de jaren 70 en 80",
}


def slug(name: str) -> str:
    s = unicodedata.normalize("NFKD", name).encode("ascii", "ignore").decode()
    s = re.sub(r"[^a-z0-9]+", "-", s.lower()).strip("-")
    return s[:48] or "zender"


def norm(name: str) -> str:
    """Normaliseer naam voor ontdubbeling (accenten, 'radio', spaties)."""
    s = unicodedata.normalize("NFKD", name).encode("ascii", "ignore").decode().lower()
    s = re.sub(r"[^a-z0-9]+", " ", s)
    return re.sub(r"\s+", " ", s).strip()


def urlkey(url: str) -> str:
    """Dedupe-sleutel: scheme en trailing slash negeren, host lowercase."""
    u = re.sub(r"^https?://", "", url.strip().lower())
    return u.rstrip("/")


# Aliassen die hetzelfde station zijn als een canonieke naam (radio-browser kent
# meerdere labels voor exact dezelfde stream).
ALIASES = {
    "npo radio 1 nos": "npo radio 1",
    "npo 3fm serious radio": "npo 3fm",
    "sky radio 101 fm": "sky radio",
    "kink 192k mp3": "kink",
    "sublime live": "sublime live",
}

# Alleen progressive audio; HLS vereist media3-exoplayer-hls en is hier niet nodig.
DROP_KINDS = {"hls"}


def main():
    rows = [s for s in json.load(open(f"{BASE}/verified.json")) if s["ok"]]
    rows += [s for s in json.load(open(f"{BASE}/nl_extra.json")) if s["ok"]]
    rows = [s for s in rows if s.get("kind") not in DROP_KINDS
            and (s.get("codec") or "").upper() not in ("UNKNOWN", "")]
    curation = json.load(open(f"{BASE}/curation.json"))

    chosen = []          # (naam, url, groep, bitrate, codec, beschrijving)
    seen_urls, seen_keys = set(), set()

    def key_of(name: str) -> str:
        n = norm(name)
        return ALIASES.get(n, n)

    # 1. officiele endpoints eerst
    for name, url, grp, br, desc in OFFICIAL:
        seen_urls.add(urlkey(url))
        seen_keys.add(key_of(name))
        chosen.append(dict(name=name, url=url, group=grp, bitrate=br, codec="mp3", description=desc))

    # 2. webapi-curatie
    desc_by_name = {}
    for grp, items in curation.items():
        for it in items:
            desc_by_name[(grp, it["name"])] = it["description"]
    pool = {s["url"]: s for s in rows}
    for grp, items in curation.items():
        for it in items:
            name = it["name"]
            cands = [s for s in rows if s["name"] == name and s["group"] == grp]
            if not cands:
                continue
            best = max(cands, key=lambda s: (s["bitrate"] or 0, s["votes"]))
            if urlkey(best["url"]) in seen_urls or key_of(name) in seen_keys:
                continue
            seen_urls.add(urlkey(best["url"]))
            seen_keys.add(key_of(name))
            chosen.append(dict(name=name, url=best["url"], group=grp,
                               bitrate=best["bitrate"], codec=best["codec"],
                               description=it["description"]))

    # 3. verplichte NL-merken (aanvulling)
    for name in MUST_NL:
        cands = [s for s in rows if s["name"] == name and s["group"] == "NL"]
        if not cands:
            print(f"  ! verplichte zender niet gevonden: {name}")
            continue
        best = max(cands, key=lambda s: (s["bitrate"] or 0, s["votes"]))
        if urlkey(best["url"]) in seen_urls or key_of(name) in seen_keys:
            continue
        seen_urls.add(urlkey(best["url"]))
        seen_keys.add(key_of(name))
        chosen.append(dict(name=name, url=best["url"], group="NL",
                           bitrate=best["bitrate"], codec=best["codec"],
                           description=EXTRA_DESC.get(name, "Nederlandse radiozender")))

    # 3b. kerstzenders die in de NL-lijst zaten ook in de kerstgroep aanbieden
    for extra in ("Sky Radio Christmas",):
        src = next((c for c in chosen if c["name"] == extra), None)
        if src and not any(c["name"] == extra and c["group"] == "XMAS" for c in chosen):
            dup = dict(src)
            dup["group"] = "XMAS"
            dup["id"] = slug(extra) + "-kerst"
            chosen.append(dup)

    # id's, sortering binnen groep op naam
    for c in chosen:
        c["id"] = slug(c["name"])
    order = {"NL": 0, "GB": 1, "US": 2, "XMAS": 3}
    chosen.sort(key=lambda c: (order.get(c["group"], 9), c["name"].lower()))

    # id-collisies oplossen
    used = {}
    for c in chosen:
        base = c["id"]
        if base in used:
            used[base] += 1
            c["id"] = f"{base}-{used[base]}"
        else:
            used[base] = 1

    json.dump(chosen, open(f"{BASE}/final_catalog.json", "w"), indent=1, ensure_ascii=False)
    print(f"TOTAAL: {len(chosen)} zenders")
    for g, label in (("NL", "Nederland"), ("GB", "Verenigd Koninkrijk"),
                     ("US", "Verenigde Staten"), ("XMAS", "Kerst")):
        sel = [c for c in chosen if c["group"] == g]
        print(f"\n== {label} ({len(sel)}) ==")
        for c in sel:
            print(f"   {c['name'][:40]:40} {c['codec']:5} {c['bitrate']:>4}  {c['description'][:38]}")


if __name__ == "__main__":
    main()
