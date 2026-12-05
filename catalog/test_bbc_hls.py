#!/usr/bin/env python3
"""Test of BBC HLS-streams echte audio leveren: playlist -> segment -> magic bytes."""
import json
import re
import subprocess
import sys

sys.path.insert(0, "/home/henkie/apps/radiomuziek/catalog")
from verify_streams import sniff

CAND = "/home/henkie/apps/radiomuziek/catalog/candidates.json"
WANT = re.compile(r"bbc (radio (1|2|3|4|5|6)|world service|6 music)", re.I)


def sniff2(head: bytes, ctype: str):
    """Als sniff(), plus HLS-segmentformaten (fMP4/MPEG-TS/ADTS)."""
    base = sniff(head, ctype)
    if base:
        return base
    if len(head) >= 8 and head[4:8] in (b"ftyp", b"styp"):
        return "mp4"
    if len(head) >= 1 and head[0] == 0x47:
        return "mpegts"
    return None


def curl(url, timeout=15):
    """Haal bytes op (sommige 'playlist'-URL's blijken direct audio te zijn)."""
    r = subprocess.run(
        ["curl", "-sL", "--max-time", str(timeout), "-A",
         "Mozilla/5.0 (Linux; Android 15) hermes-check/1.0", url],
        capture_output=True, timeout=timeout + 8,
    )
    return r.stdout.decode("utf-8", "replace")


def main():
    cands = [c for c in json.load(open(CAND)) if WANT.search(c["name"])]
    # dedupe op url
    seen, rows = set(), []
    for c in cands:
        if c["url"] in seen:
            continue
        seen.add(c["url"])
        rows.append(c)
    print(f"BBC-kandidaten: {len(rows)}\n")
    for c in rows:
        pl = curl(c["url"])
        if "#EXTM3U" not in pl:
            print(f"-- {c['name'][:34]:34} geen playlist")
            continue
        # eerste echte segment-URL (relatief of absoluut)
        seg = next((l.strip() for l in pl.splitlines()
                    if l.strip() and not l.startswith("#")), None)
        if not seg:
            print(f"-- {c['name'][:34]:34} playlist zonder segmenten")
            continue
        if not seg.startswith("http"):
            base = c["url"].rsplit("/", 1)[0]
            seg = base + "/" + seg.lstrip("/")
        subprocess.run(["curl", "-sL", "--max-time", "12", "-o", "/tmp/seg.bin", seg],
                       capture_output=True, timeout=20)
        head = open("/tmp/seg.bin", "rb").read(16)
        kind = sniff2(head, "video/mp2t")
        size = len(open("/tmp/seg.bin", "rb").read())
        print(f"{'OK ' if kind else '   '}{c['name'][:34]:34} seg={size:>7}B "
              f"kind={kind or '?'} head={head[:4]!r}")
        if kind:
            print(f"     URL: {c['url']}")


if __name__ == "__main__":
    main()
