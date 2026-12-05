#!/usr/bin/env python3
"""Zoek per NL-zenderplatform een ECHTE programmaschema-bron en toon de structuur."""
import json
import re
import subprocess
import sys
from html import unescape


def fetch(url, timeout=25):
    r = subprocess.run(
        ["curl", "-sL", "--max-time", str(timeout), "-A", "Mozilla/5.0 (Linux; Android 15)", url],
        capture_output=True, timeout=timeout + 8,
    )
    return r.stdout.decode("utf-8", "replace")


def next_data(html):
    m = re.search(r'id="__NEXT_DATA__"[^>]*>(.*?)</script>', html, re.S)
    if not m:
        return None
    try:
        return json.loads(m.group(1))
    except json.JSONDecodeError:
        return None


def find_schedules(obj, path="", out=None, depth=0):
    """Zoek lijsten met objecten die een starttijd + titel hebben."""
    if out is None:
        out = []
    if depth > 12:
        return out
    if isinstance(obj, list) and obj and isinstance(obj[0], dict):
        keys = set(obj[0].keys())
        if keys & {"startTime", "startsAt", "start", "start_timestamp"} and \
           keys & {"title", "name", "program"}:
            out.append((path, len(obj), sorted(keys)[:10]))
    if isinstance(obj, dict):
        for k, v in obj.items():
            find_schedules(v, f"{path}.{k}", out, depth + 1)
    elif isinstance(obj, list):
        for i, v in enumerate(obj[:5]):
            find_schedules(v, f"{path}[{i}]", out, depth + 1)
    return out


TARGETS = {
    "Radio 538 (Talpa)": "https://www.538.nl/programmering",
    "Sky Radio (Talpa)": "https://www.skyradio.nl/programmering",
    "Radio 10 (Talpa)": "https://www.radio10.nl/programmering",
    "Radio Veronica (Talpa)": "https://www.radioveronica.nl/programmering",
    "Qmusic (DPG)": "https://www.qmusic.nl/programmering",
    "NPO Radio 2": "https://www.nporadio2.nl/programmering",
    "NPO Radio 1": "https://www.nporadio1.nl/programmering",
    "BNR": "https://www.bnr.nl/programmering",
    "Sublime": "https://www.sublime.nl/programmering",
    "100% NL": "https://www.100p.nl/programmering",
    "KINK": "https://kink.nl/programmering",
    "SLAM!": "https://www.slam.nl/programmering",
}


def main():
    for name, url in TARGETS.items():
        html = fetch(url)
        data = next_data(html)
        found = find_schedules(data) if data else []
        extra = ""
        if not found:
            # sommige sites zetten de data in een window.__-variabele of losse JSON
            for pat in (r"window\.__[A-Z_]+__\s*=\s*(\{.*?\});", r'"programmering"\s*:\s*(\[.*?\])'):
                m = re.search(pat, html, re.S)
                if m:
                    try:
                        js = json.loads(m.group(1))
                        found = find_schedules(js)
                        if found:
                            extra = " (losse JSON-variabele)"
                            break
                    except json.JSONDecodeError:
                        pass
        print(f"\n=== {name}  [{url}]")
        print(f"    html={len(html)}B  __NEXT_DATA__={'ja' if data else 'nee'}{extra}")
        if found:
            for path, n, keys in found[:3]:
                print(f"    schema gevonden: {n} items op {path}")
                print(f"      velden: {keys}")
        else:
            print("    GEEN schema-JSON gevonden")


if __name__ == "__main__":
    main()
