#!/usr/bin/env python3
"""Verifieer elke kandidaat-stream echt: curl (volgt redirects) + audio-magic-bytes."""
import json
import subprocess
import tempfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

SRC = "/home/henkie/apps/radiomuziek/catalog/candidates.json"
OUT = "/home/henkie/apps/radiomuziek/catalog/verified.json"
TIMEOUT = 9


def sniff(head: bytes, ctype: str):
    if head.startswith(b"ID3"):
        return "mp3"
    if len(head) > 1 and head[0] == 0xFF and (head[1] & 0xE0) == 0xE0:
        # MPEG audio sync: laag/versie bepaalt of het ADTS-AAC of MP3 is
        layer = (head[1] >> 1) & 0x03
        return "aac" if layer == 0 else "mp3"
    if head.startswith(b"OggS"):
        return "ogg"
    if head.startswith(b"fLaC"):
        return "flac"
    if head.lstrip().startswith(b"#EXTM3U"):
        return "hls"
    if "mpegurl" in ctype or "audio/aac" in ctype:
        return "hls" if "mpegurl" in ctype else "aac"
    if "audio" in ctype:
        return "audio?:" + ctype
    return None


def check(st):
    url = st["url"]
    with tempfile.NamedTemporaryFile(delete=True) as tmp:
        r = subprocess.run(
            [
                "curl", "-sL", "--max-time", str(TIMEOUT), "-o", tmp.name,
                "-w", "%{http_code}|%{content_type}|%{size_download}|%{url_effective}",
                "-A", "Mozilla/5.0 (Linux; Android 15) hermes-check/1.0",
                url,
            ],
            capture_output=True,
            text=True,
            timeout=TIMEOUT + 6,
        )
        meta = (r.stdout or "").strip().split("|")
        if len(meta) != 4:
            return {**st, "ok": False, "why": "curl-fout"}
        code, ctype, size, eff = meta
        try:
            size_i = int(float(size))
        except ValueError:
            size_i = 0
        head = Path(tmp.name).read_bytes()[:16]
        kind = sniff(head, ctype)
        ok = code == "200" and size_i > 2000 and kind is not None
        return {
            **st,
            "ok": ok,
            "why": "" if ok else f"http={code} type={ctype} bytes={size_i} head={head[:4]!r}",
            "kind": kind or "",
            "http": code,
            "ctype": ctype,
            "bytes": size_i,
            "effective": eff,
        }


def main():
    data = json.load(open(SRC))
    with ThreadPoolExecutor(max_workers=32) as ex:
        out = list(ex.map(check, data))
    json.dump(out, open(OUT, "w"), indent=1)
    ok = [s for s in out if s["ok"]]
    print(f"gecontroleerd: {len(out)}  |  werkend: {len(ok)}")
    for g in ("NL", "GB", "US", "XMAS"):
        t = [s for s in out if s["group"] == g]
        w = [s for s in t if s["ok"]]
        print(f"  {g}: {len(w)}/{len(t)} werkend")
    print("\n-- voorbeeld mislukt --")
    for s in [x for x in out if not x["ok"]][:8]:
        print(f"  {s['name'][:35]:35} {s['why'][:70]}")


if __name__ == "__main__":
    main()
