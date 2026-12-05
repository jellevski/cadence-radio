#!/usr/bin/env python3
"""Controleer de gegenereerde Kotlin-catalogus byte-voor-byte tegen de JSON-bron."""
import json
import os
import re
from urllib.parse import urlparse

BASE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(BASE)

KT = os.path.join(ROOT, "app/src/main/java/nl/jelle/radiomuziek/data/RadioCatalog.kt")
JS = os.path.join(BASE, "final_catalog.json")
NSC = os.path.join(ROOT, "app/src/main/res/xml/network_security_config.xml")

blok = re.compile(
    r"RadioStation\(\s*id\s*=\s*\"([^\"]*)\",\s*"
    r"name\s*=\s*\"((?:[^\"\\]|\\.)*)\",\s*"
    r"url\s*=\s*\"([^\"]*)\",\s*"
    r"description\s*=\s*\"((?:[^\"\\]|\\.)*)\"",
    re.S,
)

kt = open(KT, encoding="utf-8").read()
rows = blok.findall(kt)
src = json.load(open(JS, encoding="utf-8"))
print(f"Kotlin: {len(rows)} stations | JSON: {len(src)}")

src_by_id = {c["id"]: c for c in src}

problems = []
for kid, kname, kurl, kdesc in rows:
    s = src_by_id.get(kid)
    if s is None:
        problems.append(f"onbekende id in Kotlin: {kid} ({kname})")
        continue
    # kt_escape reversal
    kname_unesc = kname.replace('\\"', '"').replace('\\\\', '\\').replace('\\$', '$')
    kdesc_unesc = kdesc.replace('\\"', '"').replace('\\\\', '\\').replace('\\$', '$')
    if s["url"] != kurl:
        problems.append(f"URL wijkt af bij {kname}:\n     kotlin={kurl}\n     bron  ={s['url']}")
    if s["name"] != kname_unesc:
        problems.append(f"naam wijkt af: '{kname_unesc}' vs '{s['name']}'")
    if s["description"] != kdesc_unesc:
        problems.append(f"beschrijving wijkt af bij {kname}: '{kdesc_unesc}' vs '{s['description']}'")

ids_kt = [r[0] for r in rows]
if len(set(ids_kt)) != len(ids_kt):
    problems.append("dubbele id's in Kotlin")

missing = [c["id"] for c in src if c["id"] not in set(ids_kt)]
if missing:
    problems.append(f"ontbrekende id's: {missing[:10]}")

print(f"\nPROBLEMEN: {len(problems)}")
for p in problems[:25]:
    print("  -", p)

# https/cleartext-controle
nsc = open(NSC, encoding="utf-8").read()
allowed = set(re.findall(r"<domain[^>]*>([^<]+)</domain>", nsc))
unsafe = [c["name"] for c in src
          if c["url"].startswith("http://") and urlparse(c["url"]).hostname not in allowed]
print(f"\nhttp-streams zonder cleartext-toestemming: {len(unsafe)} {unsafe[:5]}")
print(f"https-streams: {sum(1 for c in src if c['url'].startswith('https'))} | "
      f"http-streams: {sum(1 for c in src if c['url'].startswith('http://'))}")
