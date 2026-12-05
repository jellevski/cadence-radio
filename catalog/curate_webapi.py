#!/usr/bin/env python3
"""Laat de gemini-web-api (router 8094) de werkende streams cureren + labelen.

Belangrijk: het model krijgt ALLEEN namen te zien, geen URLs. Het antwoord wordt
daarna door ons op de eigen, geverifieerde URL-lijst gemapt, zodat er nooit een
model-verzonnen stream in de app belandt.
"""
import json
import urllib.request

VERIFIED = "/home/henkie/apps/radiomuziek/catalog/verified.json"
OUT = "/home/henkie/apps/radiomuziek/catalog/curation.json"
ROUTER = "http://127.0.0.1:8094/openai/v1/chat/completions"

GROUPS = {"NL": "Nederland", "GB": "Verenigd Koninkrijk", "US": "Verenigde Staten",
          "XMAS": "Kerst"}


def main():
    rows = [s for s in json.load(open(VERIFIED)) if s["ok"]]
    listing = {}
    for g in GROUPS:
        names = []
        for s in sorted([x for x in rows if x["group"] == g], key=lambda x: -x["votes"]):
            if s["name"] not in names:
                names.append(s["name"])
        listing[g] = names

    body = {
        "model": "gemini-pro",
        "temperature": 0.2,
        "messages": [
            {
                "role": "system",
                "content": (
                    "Je cureert een radiolijst voor een Android-app. Antwoord met "
                    "ALLEEN geldige JSON, geen uitleg, geen markdown-fences."
                ),
            },
            {"role": "user", "content": prompt(listing)},
        ],
    }
    req = urllib.request.Request(
        ROUTER,
        data=json.dumps(body).encode(),
        headers={"Content-Type": "application/json", "Authorization": "Bearer router"},
    )
    with urllib.request.urlopen(req, timeout=280) as r:
        resp = json.load(r)
    text = resp["choices"][0]["message"]["content"].strip()
    if text.startswith("```"):
        text = text.split("```")[1]
        text = text.split("\n", 1)[1] if "\n" in text else text
    data = json.loads(text)
    json.dump(data, open(OUT, "w"), indent=1, ensure_ascii=False)
    for g, items in data.items():
        print(f"{g}: {len(items)} gekozen")
    print(json.dumps(data, indent=1, ensure_ascii=False)[:1500])


def prompt(listing):
    parts = [
        "Kies uit onderstaande werkende radiostreams een aantrekkelijke, brede lijst.",
        "Eisen:",
        "- NL: ALLE Nederlandse zenders die ertussen staan (nationaal + groot regionaal),"
        " dus niet een selectie. Laat alleen duplicaten en niet-Nederlandse zenders weg.",
        "- UK: de 20 leukste/bekendste Britse zenders (BBC, Classic FM, Capital, Heart,"
        " LBC, Smooth, Gold, Radio X, Radio Caroline, jazz/comedy waar aanwezig).",
        "- US: de 25 leukste Amerikaanse zenders (NPR/publieke radio, Radio Paradise,"
        " SomaFM-varianten, klassieke rock, jazz, old-time radio, 181.FM-klassiekers).",
        "- Kerst: de 20 leukste kerstzenders (Engelstalig/Europees, plus sfeer en klassiek).",
        "Geef per zender een korte, FEITELIJKE Nederlandse beschrijving van maximaal 6 woorden.",
        "Gebruik UITSLUITEND namen die letterlijk in de lijst staan; verzin niets.",
        "Antwoordformaat (exact, geen extra tekst):",
        '{"NL":[{"name":"...","description":"..."}],"GB":[...],"US":[...],"XMAS":[...]}',
        "",
    ]
    for g, names in listing.items():
        parts.append(f"### {g} ({GROUPS[g]})")
        parts.append(" | ".join(names))
        parts.append("")
    return "\n".join(parts)


if __name__ == "__main__":
    main()
