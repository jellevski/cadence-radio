#!/usr/bin/env python3
"""Dump de ECHTE programmaschema-structuur per platform (voor een exacte spec)."""
import json
import re
import subprocess


def fetch(url, timeout=25):
    r = subprocess.run(
        ["curl", "-sL", "--max-time", str(timeout), "-A", "Mozilla/5.0 (Linux; Android 15)", url],
        capture_output=True, timeout=timeout + 8,
    )
    return r.stdout.decode("utf-8", "replace")


def next_data(html):
    m = re.search(r'id="__NEXT_DATA__"[^>]*>(.*?)</script>', html, re.S)
    return json.loads(m.group(1)) if m else None


def show(name, url, path=None):
    html = fetch(url)
    data = next_data(html)
    print(f"\n{'=' * 70}\n{name}: {url}")
    if not data:
        print("  geen __NEXT_DATA__")
        return
    pp = data.get("props", {}).get("pageProps", {})
    print(f"  pageProps-sleutels: {sorted(pp.keys())}")
    for key in ("initialSchedule", "schedule", "programs", "programmering", "days", "broadcasts"):
        if key in pp:
            val = pp[key]
            print(f"  -> {key}: type={type(val).__name__} len={len(val) if hasattr(val, '__len__') else '-'}")
            sample = val[0] if isinstance(val, list) and val else val
            if isinstance(sample, dict):
                print(f"     eerste item sleutels: {sorted(sample.keys())}")
                if "items" in sample and sample["items"]:
                    print(f"     eerste programma-item: {json.dumps(sample['items'][0], ensure_ascii=False)[:400]}")
                else:
                    print(f"     {json.dumps(sample, ensure_ascii=False)[:400]}")
    # diep zoeken naar lijsten met startTime
    def walk(o, p="", d=0):
        if d > 10:
            return
        if isinstance(o, list) and o and isinstance(o[0], dict):
            k = set(o[0])
            if {"startTime", "endTime"} & k and k - {"startTime", "endTime", "id", "slug", "isLive",
                                                      "broadcastDate", "day", "dayShort", "showTime",
                                                      "thumbnailUrl"}:
                print(f"  diep: {p} n={len(o)} sleutels={sorted(k)}")
        if isinstance(o, dict):
            for kk, vv in o.items():
                walk(vv, f"{p}.{kk}", d + 1)
        elif isinstance(o, list):
            for i, vv in enumerate(o[:3]):
                walk(vv, f"{p}[{i}]", d + 1)
    walk(pp, "pageProps")


TARGETS = [
    ("Radio 538", "https://www.538.nl/programmering"),
    ("Sky Radio", "https://www.skyradio.nl/programmering"),
    ("Radio Veronica", "https://www.radioveronica.nl/programmering"),
    ("NPO Radio 2", "https://www.nporadio2.nl/programmering"),
]

for n, u in TARGETS:
    show(n, u)
