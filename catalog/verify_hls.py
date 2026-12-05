#!/usr/bin/env python3
"""HLS-streams echt verifieren: master -> variant -> segment (echte TS/fMP4-audio).

Eerdere poging had twee fouten: (a) een variantplaylist werd als 'segment' gezien,
(b) 'text' beginnend met 'G' (0x47) gold als MPEG-TS. Beide hier ondervangen.
"""
import json
import re
import subprocess
import sys
import tempfile

CAT = "/home/henkie/apps/radiomuziek/catalog/candidates.json"
OUT = "/home/henkie/apps/radiomuziek/catalog/bbc_hls_verified.json"


def fetch(url, timeout=14):
    r = subprocess.run(
        ["curl", "-sL", "--max-time", str(timeout),
         "-A", "Mozilla/5.0 (Linux; Android 15) hermes-check/1.0", url],
        capture_output=True, timeout=timeout + 8,
    )
    return r.stdout


def is_ts(data: bytes) -> bool:
    """Echte MPEG-TS: sync-byte 0x47 op offset 0 en 188."""
    return len(data) > 200 and data[0] == 0x47 and data[188] == 0x47


def is_media(data: bytes) -> bool:
    if is_ts(data):
        return True
    head = data[:16]
    return head.startswith(b"ID3") or head.startswith(b"OggS") or \
        head.startswith(b"fLaC") or (len(head) >= 8 and head[4:8] in (b"ftyp", b"styp")) or \
        (len(head) > 1 and head[0] == 0xFF and (head[1] & 0xE0) == 0xE0)


def first_uri(playlist: str, base: str):
    for line in playlist.splitlines():
        line = line.strip()
        if line and not line.startswith("#"):
            return line if line.startswith("http") else base + "/" + line.lstrip("/")
    return None


def verify(url, depth=0):
    """Volg maximaal 2 playlist-niveaus en eis een echt media-segment."""
    data = fetch(url)
    if is_media(data):
        return "direct-audio", len(data)
    text = data.decode("utf-8", "replace")
    if "#EXTM3U" not in text:
        return None, 0
    seg = first_uri(text, url.rsplit("/", 1)[0])
    if seg is None:
        return None, 0
    if seg.endswith(".m3u8") or ".m3u8" in seg:
        if depth >= 2:
            return None, 0
        return verify(seg, depth + 1)
    segdata = fetch(seg)
    if is_media(segdata):
        return "hls-segment", len(segdata)
    return None, 0


def main():
    cands = [c for c in json.load(open(CAT))
             if "bbc" in c["name"].lower() and "hls" in c["url"].lower()]
    seen, rows = set(), []
    for c in cands:
        if c["url"] in seen:
            continue
        seen.add(c["url"])
        rows.append(c)
    print(f"BBC HLS-kandidaten: {len(rows)}")
    ok = []
    for c in rows:
        res, size = verify(c["url"])
        if res:
            # bitrate uit de url halen (audio=320000 / audio%3d128000)
            m = re.search(r"audio(?:=|%3d)(\d+)", c["url"])
            br = int(m.group(1)) // 1000 if m else 0
            print(f"OK  {c['name'][:36]:36} {res:12} {size:>7}B  {br}k")
            ok.append({**c, "kind": "hls", "bitrate": br, "hls_mode": res})
        else:
            print(f"--  {c['name'][:36]:36} onbruikbaar")
    json.dump(ok, open(OUT, "w"), indent=1)
    print(f"\n{len(ok)} BBC-streams bruikbaar -> {OUT}")


if __name__ == "__main__":
    main()
