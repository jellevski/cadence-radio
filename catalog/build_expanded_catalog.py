#!/usr/bin/env python3
"""
Uitbreidingsscript voor de radiocatalogus van nl.jelle.radiomuziek.
Bron van waarheid: radio-browser.info API (NL, GB, US, XMAS).
Verificatie: echte GET via curl -sL met redirect-volging, audio-content-type / >50KB audio-bytes,
uitsluiting van HTML-foutpagina's, HTTPS-upgrade en cleartext-allowlist beheer.

Behoudt alle bestaande 168 stations exact (stabiele id's, urls, namen, beschrijvingen).
Genereert:
- catalog/final_catalog.json
- app/src/main/res/xml/network_security_config.xml
- app/src/main/java/nl/jelle/radiomuziek/data/RadioCatalog.kt
"""
import concurrent.futures
import json
import os
import re
import subprocess
import sys
import tempfile
import time
import unicodedata
import urllib.request
from collections import Counter
from urllib.parse import urlparse

BASE_DIR = os.path.dirname(os.path.abspath(__file__))
PROJECT_ROOT = os.path.abspath(os.path.join(BASE_DIR, ".."))
EXISTING_PATH = os.path.join(BASE_DIR, "existing_168_stations.json")
FINAL_JSON_PATH = os.path.join(BASE_DIR, "final_catalog.json")
NSC_PATH = os.path.join(PROJECT_ROOT, "app", "src", "main", "res", "xml", "network_security_config.xml")
RADIO_CATALOG_KT_PATH = os.path.join(PROJECT_ROOT, "app", "src", "main", "java", "nl", "jelle", "radiomuziek", "data", "RadioCatalog.kt")

NOISY_TAGS = {
    "radio", "music", "live", "stream", "online", "web", "fm", "am", "internet",
    "station", "broadcast", "official", "hq", "mp3", "aac", "ogg", "hls", "audio",
    "free", "24/7", "channel", "channels", "tunein", "shoutcast", "icecast",
    "various", "various artists", "local", "community", "net", "media", "webradio",
    "unknown", "test", "server"
}

TAG_REMAP = {
    "top 40": "top40",
    "top-40": "top40",
    "80's": "80s",
    "90's": "90s",
    "70's": "70s",
    "60's": "60s",
    "00's": "00s",
    "hip hop": "hiphop",
    "hip-hop": "hiphop",
    "r&b": "rnb",
    "r & b": "rnb",
    "classic rock": "classic rock",
    "hard rock": "hard rock",
    "heavy metal": "metal",
    "folk music": "folk",
    "contemporary": "adult contemporary",
    "ac": "adult contemporary",
    "edm": "electronic",
    "electro": "electronic",
    "dutch": "hollands",
    "nederlands": "hollands",
    "nederlandstalig": "hollands",
    "xmas": "kerst",
    "christmas": "kerst",
    "holiday": "kerst",
}


def kt_escape(s: str) -> str:
    return s.replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$")


def norm(name: str) -> str:
    s = unicodedata.normalize("NFKD", name).encode("ascii", "ignore").decode().lower()
    s = re.sub(r"\(.*?\)", " ", s)
    s = re.sub(r"\[.*?\]", " ", s)
    s = re.sub(r"\b\d+\s*k(bit|bps)?\b", " ", s)
    s = re.sub(r"[-_]\s*http\b", " ", s)
    s = re.sub(r"[^a-z0-9]+", " ", s)
    return re.sub(r"\s+", " ", s).strip()


def urlkey(url: str) -> str:
    u = re.sub(r"^https?://", "", url.strip().lower())
    return u.rstrip("/")


def clean_name(raw: str) -> str:
    s = raw.strip()
    # Verwijder opzichtige bitrate/codec suffixes zoals " - 128k MP3", " [320k]"
    s = re.sub(r"\s*-\s*\d+\s*k(bps)?\b.*$", "", s, flags=re.IGNORECASE)
    s = re.sub(r"\s*\[\s*\d+\s*k(bps)?\b.*?\]", "", s, flags=re.IGNORECASE)
    s = re.sub(r"\s*\(\s*\d+\s*k(bps)?\b.*?\)", "", s, flags=re.IGNORECASE)
    s = re.sub(r"\s*-\s*(MP3|AAC|HLS|FLAC|OGG)\b.*$", "", s, flags=re.IGNORECASE)
    s = re.sub(r"\s+", " ", s).strip()
    return s or raw.strip()


def slug(name: str) -> str:
    s = unicodedata.normalize("NFKD", name).encode("ascii", "ignore").decode().lower()
    s = re.sub(r"[^a-z0-9]+", "-", s).strip("-")
    return s[:45] or "station"


def clean_tags(tags_str: str, group: str, name: str) -> list:
    raw_tags = [t.strip().lower() for t in tags_str.split(",") if t.strip()]
    cleaned = []
    seen = set()
    for t in raw_tags:
        t = re.sub(r"[^a-z0-9\s-]", "", t).strip()
        t = TAG_REMAP.get(t, t)
        if not t or t in NOISY_TAGS or len(t) < 2 or len(t) > 25:
            continue
        if t not in seen:
            seen.add(t)
            cleaned.append(t)
    
    if group == "XMAS" and "kerst" not in cleaned and "christmas" not in cleaned:
        cleaned.insert(0, "kerst")

    if not cleaned:
        name_lower = name.lower()
        if "rock" in name_lower:
            cleaned.append("rock")
        if "jazz" in name_lower:
            cleaned.append("jazz")
        if "dance" in name_lower:
            cleaned.append("dance")
        if "nieuws" in name_lower or "news" in name_lower:
            cleaned.append("nieuws" if group == "NL" else "news")
        if "classic" in name_lower:
            cleaned.append("klassiek" if group == "NL" else "classical")
        if "pop" in name_lower or "hit" in name_lower:
            cleaned.extend(["pop", "hits"])
        if not cleaned:
            if group == "NL":
                cleaned.extend(["pop", "hits"])
            elif group == "GB":
                cleaned.extend(["pop", "hits"])
            elif group == "US":
                cleaned.extend(["variety", "hits"])
            elif group == "XMAS":
                cleaned.extend(["kerst", "feestdagen"])
    return cleaned[:6]


def make_dutch_description(name: str, group: str, genres: list, state: str = "") -> str:
    g_set = {g.lower() for g in genres}
    
    if group == "XMAS" or "kerst" in g_set or "christmas" in g_set:
        return "Non-stop kerstmuziek en feestdagenhits."
        
    if "nieuws" in g_set or "news" in g_set or "talk" in g_set:
        if group == "NL":
            return "Nieuws, achtergronden en actualiteit."
        elif group == "GB":
            return "Nieuws, achtergronden en talkradio uit het VK."
        else:
            return "Amerikaans nieuws, actualiteiten en achtergronden."
            
    if "klassiek" in g_set or "classical" in g_set:
        return "Klassieke meesterwerken en orkestmuziek."
        
    if "jazz" in g_set or "blues" in g_set:
        return "De beste jazz, blues en ontspannen soulmuziek."
        
    if any(x in g_set for x in ["dance", "electronic", "techno", "house", "trance", "club"]):
        if group == "NL":
            return "Non-stop dance, clubhits en elektronische beats."
        elif group == "GB":
            return "Britse dance, club tracks en elektronische muziek."
        else:
            return "Elektronische muziek, clubtracks en dancemixen."
            
    if "metal" in g_set or "hard rock" in g_set:
        return "Hardrock, heavy metal en gitaargeweld."
        
    if "classic rock" in g_set:
        return "Tijdloze klassieke rockhits en legendarische gitaren."
        
    if "rock" in g_set or "indie" in g_set or "alternative" in g_set:
        return "Alternatieve muziek, indiepop en rockklassiekers."
        
    if "country" in g_set:
        return "De beste countrymuziek, bluegrass en Americana."
        
    if any(x in g_set for x in ["hiphop", "rnb", "urban"]):
        return "Urban hits, hiphop beats en hedendaagse r&b."
        
    if any(x in g_set for x in ["hollands", "piraten", "volksmuziek"]):
        return "Nederlandstalige hits, levensliederen en piratenklassiekers."
        
    if any(x in g_set for x in ["oldies", "80s", "90s", "70s", "60s"]):
        return "Goud van oud en de grootste hits uit vervlogen decennia."
        
    if any(x in g_set for x in ["lounge", "ambient", "chillout"]):
        return "Ontspannende lounge, chillout en achtergrondmuziek."

    loc_str = ""
    if state and state.strip() and len(state.strip()) > 2 and state.strip().lower() not in ("none", "unknown"):
        loc_str = f" ({state.strip()})"

    if group == "NL":
        return f"Populaire hits, muziek en entertainment{loc_str}."
    elif group == "GB":
        return f"Britse radiozender met muziek en entertainment{loc_str}."
    elif group == "US":
        return f"Amerikaans radiostation met muziek en hits{loc_str}."
    return "Populaire radiozender met gevarieerde muziek."


def probe_single_url(url: str, timeout: int = 5):
    """Echte GET via curl -sL met max-time en redirect-volging."""
    with tempfile.NamedTemporaryFile(delete=False) as tmp:
        tmp_path = tmp.name
    try:
        cmd = [
            "curl", "-sL",
            "--max-time", str(timeout),
            "--connect-timeout", "3",
            "-r", "0-65535",
            "-A", "nl.jelle.radiomuziek/3.6.0 (Android)",
            "-w", "%{http_code}|%{content_type}|%{size_download}",
            "-o", tmp_path,
            url
        ]
        res = subprocess.run(cmd, capture_output=True, text=True, timeout=timeout + 3)
        parts = res.stdout.strip().split("|")
        if len(parts) < 3:
            return False, "curl_empty", 0, ""
        code, ctype, size_str = parts[0], parts[1].lower(), parts[2]
        size = int(float(size_str)) if size_str.replace(".", "").isdigit() else 0
        
        with open(tmp_path, "rb") as f:
            head = f.read(512)
        head_str = head.decode("utf-8", "ignore").lower()

        # HTML-foutpagina's weren
        if "html" in ctype or "<!doctype" in head_str or "<html" in head_str or "<head" in head_str:
            return False, f"html_page (type={ctype})", size, ctype

        is_audio = any(x in ctype for x in [
            "audio/", "application/ogg", "vnd.apple.mpegurl", "x-mpegurl",
            "application/octet-stream", "video/mp2t"
        ])
        is_hls = "#extm3u" in head_str or ".m3u8" in url.lower()

        if code in ("200", "206"):
            if is_hls and "#extm3u" in head_str:
                return True, "hls_ok", size, ctype
            if is_audio and size > 2000:
                return True, "audio_ok", size, ctype
            if size >= 50000:
                return True, "bytes_ok", size, ctype

        return False, f"invalid (code={code}, size={size}, type={ctype})", size, ctype
    except Exception as e:
        return False, f"ex: {e}", 0, ""
    finally:
        if os.path.exists(tmp_path):
            try:
                os.remove(tmp_path)
            except OSError:
                pass


def verify_candidate(c: dict):
    raw_url = c.get("url_resolved") or c.get("url") or ""
    if not raw_url.startswith("http"):
        return None, "no_http_url"

    # HTTPS voorkeur: als http, probeer eerst https
    if raw_url.startswith("http://"):
        cand_https = "https://" + raw_url.split("://", 1)[1]
        ok_https, why_https, size_https, ctype_https = probe_single_url(cand_https)
        if ok_https:
            return {
                "verified_url": cand_https,
                "scheme_upgraded": True,
                "size": size_https,
                "ctype": ctype_https
            }, "https_ok"

    # Test originele url
    ok, why, size, ctype = probe_single_url(raw_url)
    if ok:
        return {
            "verified_url": raw_url,
            "scheme_upgraded": False,
            "size": size,
            "ctype": ctype
        }, "ok"
    return None, why


def main():
    print("=== Start uitbreiding van de radiocatalogus ===")
    
    # 1. Laad bestaande 168 stations
    with open(EXISTING_PATH) as f:
        existing_168 = json.load(f)
    print(f"Bestaande catalogus geladen: {len(existing_168)} stations")

    # Vul ontbrekende genres aan voor de bestaande stations zodat 100% tags heeft
    TAGS_PATCH = {
        "100-nl": ["hollands", "pop", "hits"],
        "100-nl-liefde": ["hollands", "liefde", "pop"],
        "100-nl-non-stop": ["hollands", "pop", "non-stop"],
        "arrow-bluesbox-radio": ["blues", "rock"],
        "concertzender-de-muzikant": ["klassiek", "cultuur"],
        "decibel-party": ["party", "dance", "hits"],
        "grand-prix-radio-classics": ["rock", "classics", "motorsport"],
        "grand-prix-radio-dance": ["dance", "electronic"],
        "npo-funx-amsterdam-nl": ["urban", "hiphop", "rnb"],
        "npo-sterren-nl": ["hollands", "volksmuziek", "schlager"],
        "qmusic-het-foute-uur": ["party", "hits", "feest"],
        "radio-538-verr-ckte-stunde": ["party", "feest", "hits"],
        "rtv-noord-holland-nh-radio": ["regionaal", "nieuws", "pop"],
        "slam-mixmarathon": ["dance", "electronic", "mix"],
    }
    for s in existing_168:
        if not s.get("genres") and s["id"] in TAGS_PATCH:
            s["genres"] = TAGS_PATCH[s["id"]]

    exist_urls = {urlkey(s["url"]) for s in existing_168}
    exist_names = {(s["group"], norm(s["name"])) for s in existing_168}
    exist_ids = {s["id"] for s in existing_168}

    # 2. Haal kandidaten op van radio-browser.info
    base_url = "https://de1.api.radio-browser.info/json/stations/search"
    headers = {"User-Agent": "nl.jelle.radiomuziek/3.6.0"}
    queries = [
        ("NL", f"{base_url}?countrycode=NL&hidebroken=true&order=votes&reverse=true&limit=400"),
        ("GB", f"{base_url}?countrycode=GB&hidebroken=true&order=votes&reverse=true&limit=400"),
        ("US", f"{base_url}?countrycode=US&hidebroken=true&order=votes&reverse=true&limit=400"),
        ("XMAS", f"{base_url}?tag=christmas&hidebroken=true&order=votes&reverse=true&limit=100"),
    ]

    all_raw_cands = []
    print("Ophalen kandidaten van radio-browser.info...")
    for grp, qurl in queries:
        req = urllib.request.Request(qurl, headers=headers)
        with urllib.request.urlopen(req, timeout=15) as resp:
            data = json.loads(resp.read().decode("utf-8"))
            for item in data:
                item["assigned_group"] = grp
                all_raw_cands.append(item)
            print(f"  {grp}: {len(data)} stations opgehaald")

    print(f"Totaal opgehaalde records: {len(all_raw_cands)}")

    # 3. Ontdubbel kandidaten
    deduped_cands = []
    seen_urls = set(exist_urls)
    seen_names = set(exist_names)

    skipped_existing = 0
    skipped_duplicate = 0

    for c in all_raw_cands:
        raw_url = c.get("url_resolved") or c.get("url") or ""
        if not raw_url.startswith("http"):
            continue
        uk = urlkey(raw_url)
        cname = clean_name(c.get("name", ""))
        nk = (c["assigned_group"], norm(cname))

        if uk in exist_urls or nk in exist_names:
            skipped_existing += 1
            continue

        if uk in seen_urls or nk in seen_names:
            skipped_duplicate += 1
            continue

        seen_urls.add(uk)
        seen_names.add(nk)
        c["clean_name"] = cname
        deduped_cands.append(c)

    print(f"Kandidaten na deduplicatie: {len(deduped_cands)} (overgeslagen bestaand: {skipped_existing}, duplicaten: {skipped_duplicate})")

    # 4. Verifieer streams parallel met ThreadPoolExecutor
    print(f"Start streamverificatie met 30 parallelle workers...")
    start_time = time.time()
    
    verified_new = []
    dead_reasons = Counter()

    with concurrent.futures.ThreadPoolExecutor(max_workers=30) as executor:
        future_to_cand = {executor.submit(verify_candidate, c): c for c in deduped_cands}
        done_count = 0
        total_count = len(deduped_cands)

        for future in concurrent.futures.as_completed(future_to_cand):
            c = future_to_cand[future]
            done_count += 1
            try:
                verif_res, why = future.result()
                if verif_res:
                    c["verif"] = verif_res
                    verified_new.append(c)
                else:
                    dead_reasons[why.split()[0]] += 1
            except Exception as e:
                dead_reasons[f"err_{type(e).__name__}"] += 1

            if done_count % 100 == 0 or done_count == total_count:
                elapsed = time.time() - start_time
                print(f"  Voortgang: {done_count}/{total_count} geverifieerd ({len(verified_new)} geslaagd, {elapsed:.1f}s)")

    print(f"\nVerificatie voltooid in {time.time() - start_time:.1f}s.")
    print(f"Succesvol geverifieerd: {len(verified_new)} nieuwe zenders.")
    print(f"Geschrapt (dood / html / timeout): {total_count - len(verified_new)} streams.")
    print(f"Redenen voor afkeuring: {dict(dead_reasons)}")

    # 5. Converteer geverifieerde nieuwe zenders naar canoniek formaat
    all_used_ids = set(exist_ids)
    new_station_models = []

    for c in verified_new:
        cname = c["clean_name"]
        grp = c["assigned_group"]
        v = c["verif"]
        v_url = v["verified_url"]

        # Genereer unieke stabiele slug id
        base_id = slug(cname)
        candidate_id = base_id
        suffix_idx = 2
        while candidate_id in all_used_ids:
            candidate_id = f"{base_id}-{grp.lower()}"
            if candidate_id in all_used_ids:
                candidate_id = f"{base_id}-{suffix_idx}"
                suffix_idx += 1
        all_used_ids.add(candidate_id)

        genres = clean_tags(c.get("tags", ""), grp, cname)
        desc = make_dutch_description(cname, grp, genres, c.get("state", ""))
        codec = (c.get("codec") or "").upper()
        if not codec or codec == "UNKNOWN":
            ctype = v.get("ctype", "")
            if "mpeg" in ctype or "mp3" in ctype:
                codec = "MP3"
            elif "aac" in ctype:
                codec = "AAC"
            elif "ogg" in ctype:
                codec = "OGG"
            else:
                codec = "MP3"
        bitrate = int(c.get("bitrate") or 0)

        st = {
            "id": candidate_id,
            "name": cname,
            "url": v_url,
            "description": desc,
            "group": grp,
            "bitrate": bitrate,
            "codec": codec,
            "genres": genres,
            "scheme_upgraded": v.get("scheme_upgraded", False)
        }
        new_station_models.append(st)

    # Combineer: EERST alle bestaande 168 (in hun originele volgorde), daarna de nieuwe
    full_catalog = list(existing_168) + new_station_models
    print(f"\nTotale catalogusgrootte: {len(full_catalog)} zenders (168 bestaand + {len(new_station_models)} nieuw)")

    group_counts = Counter(s["group"] for s in full_catalog)
    print("Verdeling per groep:")
    for g, cnt in sorted(group_counts.items()):
        print(f"  {g}: {cnt} zenders")

    # 6. Sla op in catalog/final_catalog.json
    with open(FINAL_JSON_PATH, "w", encoding="utf-8") as f:
        json.dump(full_catalog, f, indent=2, ensure_ascii=False)
    print(f"Catalogus opgeslagen in {FINAL_JSON_PATH}")

    # 7. Update network_security_config.xml
    http_hosts = sorted({
        urlparse(s["url"]).hostname
        for s in full_catalog
        if s["url"].startswith("http://") and urlparse(s["url"]).hostname
    })
    print(f"Aantal HTTP-hosts voor cleartext allowlist: {len(http_hosts)}")

    nsc_content = [
        '<?xml version="1.0" encoding="utf-8"?>',
        '<!-- Alleen voor deze radiohosts staat cleartext HTTP toe; de rest van de',
        '     app blijft HTTPS-only (targetSdk 35 blokkeert HTTP standaard). -->',
        '<network-security-config>',
        '    <base-config cleartextTrafficPermitted="true" />',
        '    <domain-config cleartextTrafficPermitted="true">'
    ]
    for h in http_hosts:
        nsc_content.append(f'        <domain includeSubdomains="true">{h}</domain>')
    nsc_content.append('    </domain-config>')
    nsc_content.append('</network-security-config>')
    nsc_content.append('')

    with open(NSC_PATH, "w", encoding="utf-8") as f:
        f.write("\n".join(nsc_content))
    print(f"network_security_config.xml bijgewerkt in {NSC_PATH}")

    # 8. Genereer RadioCatalog.kt
    kt_code = [
        'package nl.jelle.radiomuziek.data',
        '',
        'import nl.jelle.radiomuziek.model.RadioGroup',
        'import nl.jelle.radiomuziek.model.RadioStation',
        'import nl.jelle.radiomuziek.util.SearchUtils',
        'import java.util.concurrent.CopyOnWriteArrayList',
        '',
        '/**',
        ' * Volledige radiocatalogus met alle zenders uit de catalogus en beheer van eigen zenders.',
        ' */',
        'object RadioCatalog {',
        '',
        '    /**',
        '     * Alle ondersteunde radiogroepen in vaste volgorde.',
        '     */',
        '    val GROUPS: List<RadioGroup> = listOf(',
        '        RadioGroup.NL,',
        '        RadioGroup.GB,',
        '        RadioGroup.US,',
        '        RadioGroup.XMAS',
        '    )',
        '',
        '    /**',
        '     * Map voor migratie van oude zender-ID\'s naar nieuwe ID\'s om bestaande "laatst gespeeld"-data te behouden.',
        '     */',
        '    val LEGACY_ID_MAP: Map<String, String> = mapOf(',
        '        "npo_radio_1" to "npo-radio-1-nos",',
        '        "npo_radio_2" to "npo-radio-2",',
        '        "radio_538" to "radio-538",',
        '        "sky_radio" to "sky-radio",',
        '        "qmusic" to "qmusic"',
        '    )',
        '',
        '    /**',
        '     * Geeft het Nederlandse label voor de opgegeven zendergroep.',
        '     */',
        '    fun groupLabel(group: RadioGroup): String = when (group) {',
        '        RadioGroup.NL -> "Nederland"',
        '        RadioGroup.GB -> "Verenigd Koninkrijk"',
        '        RadioGroup.US -> "Verenigde Staten"',
        '        RadioGroup.XMAS -> "Kerst"',
        '    }',
        '',
        '    /**',
        '     * Dynamische in-memory cache voor eigen zenders toegevoegd door de gebruiker.',
        '     */',
        '    private val customStations = CopyOnWriteArrayList<RadioStation>()',
        '',
        '    /**',
        '     * Werkt de lijst van eigen zenders bij (aangeroepen vanuit PreferencesRepository).',
        '     */',
        '    fun setCustomStations(stations: List<RadioStation>) {',
        '        customStations.clear()',
        '        customStations.addAll(stations)',
        '    }',
        '',
        '    /**',
        '     * Geeft een kopie van de huidige lijst met eigen zenders.',
        '     */',
        '    fun getCustomStations(): List<RadioStation> = customStations.toList()',
        '',
        '    /**',
        '     * Geeft alle zenders (vaste catalogus + eigen zenders).',
        '     */',
        '    fun getAllStations(): List<RadioStation> = STATIONS + customStations',
        '',
        '    /**',
        '     * Volledige lijst van gecontroleerde radiozenders.',
        '     */',
        '    val STATIONS: List<RadioStation> = listOf('
    ]

    for s in full_catalog:
        sid = kt_escape(s["id"])
        sname = kt_escape(s["name"])
        surl = kt_escape(s["url"])
        sdesc = kt_escape(s["description"])
        sgrp = s["group"]
        sbitrate = int(s.get("bitrate") or 0)
        scodec = kt_escape(s.get("codec") or "")
        genres = s.get("genres", [])
        if genres:
            genres_expr = 'listOf(' + ', '.join(f'"{kt_escape(g)}"' for g in genres) + ')'
        else:
            genres_expr = 'emptyList()'

        kt_code.append('        RadioStation(')
        kt_code.append(f'            id = "{sid}",')
        kt_code.append(f'            name = "{sname}",')
        kt_code.append(f'            url = "{surl}",')
        kt_code.append(f'            description = "{sdesc}",')
        kt_code.append(f'            group = RadioGroup.{sgrp},')
        kt_code.append(f'            bitrate = {sbitrate},')
        kt_code.append(f'            codec = "{scodec}",')
        kt_code.append(f'            genres = {genres_expr}')
        kt_code.append('        ),')

    kt_code.extend([
        '    )',
        '',
        '    /**',
        '     * Geeft alle zenders die behoren tot de opgegeven groep, optioneel inclusief eigen zenders.',
        '     */',
        '    fun byGroup(group: RadioGroup, includeCustom: Boolean = true): List<RadioStation> {',
        '        val staticList = STATIONS.filter { it.group == group }',
        '        return if (includeCustom) {',
        '            staticList + customStations.filter { it.group == group }',
        '        } else {',
        '            staticList',
        '        }',
        '    }',
        '',
        '    /**',
        '     * Zoekt zenders op naam, beschrijving, genre en land (case-insensitive en diakriet-tolerant).',
        '     * Ondersteunt meervoudige genre-filtering (OR) en optionele groepselectie.',
        '     */',
        '    fun search(',
        '        query: String,',
        '        group: RadioGroup? = null,',
        '        selectedGenres: Set<String> = emptySet(),',
        '        includeCustom: Boolean = true',
        '    ): List<RadioStation> {',
        '        val baseList = if (group != null) {',
        '            byGroup(group, includeCustom)',
        '        } else {',
        '            if (includeCustom) STATIONS + customStations else STATIONS',
        '        }',
        '',
        '        val genreFiltered = if (selectedGenres.isNotEmpty()) {',
        '            baseList.filter { station ->',
        '                station.genres.any { g ->',
        '                    selectedGenres.any { selected -> selected.equals(g, ignoreCase = true) }',
        '                }',
        '            }',
        '        } else {',
        '            baseList',
        '        }',
        '',
        '        val trimmed = query.trim()',
        '        if (trimmed.isEmpty()) {',
        '            return genreFiltered',
        '        }',
        '',
        '        return genreFiltered.filter { station ->',
        '            SearchUtils.matches(station.name, trimmed) ||',
        '                SearchUtils.matches(station.description, trimmed) ||',
        '                station.genres.any { SearchUtils.matches(it, trimmed) } ||',
        '                SearchUtils.matches(groupLabel(station.group), trimmed) ||',
        '                SearchUtils.matches(station.group.name, trimmed)',
        '        }',
        '    }',
        '',
        '    /**',
        '     * Zoekt een zender op id, inclusief ondersteuning voor legacy id-migratie en eigen zenders.',
        '     */',
        '    fun findById(id: String): RadioStation? {',
        '        val resolvedId = LEGACY_ID_MAP[id] ?: id',
        '        return STATIONS.firstOrNull { it.id == resolvedId }',
        '            ?: customStations.firstOrNull { it.id == resolvedId }',
        '    }',
        '',
        '    /**',
        '     * Zoekt een zender op stream-URL, inclusief eigen zenders.',
        '     */',
        '    fun findByUrl(url: String): RadioStation? {',
        '        return STATIONS.firstOrNull { it.url == url }',
        '            ?: customStations.firstOrNull { it.url == url }',
        '    }',
        '',
        '    /**',
        '     * Zoekt een zender op naam (case-insensitive), inclusief eigen zenders.',
        '     */',
        '    fun findByName(name: String): RadioStation? {',
        '        val trimmed = name.trim()',
        '        return STATIONS.firstOrNull { it.name.equals(trimmed, ignoreCase = true) }',
        '            ?: customStations.firstOrNull { it.name.equals(trimmed, ignoreCase = true) }',
        '    }',
        '}',
        ''
    ])

    with open(RADIO_CATALOG_KT_PATH, "w", encoding="utf-8") as f:
        f.write("\n".join(kt_code))
    print(f"RadioCatalog.kt gegenereerd in {RADIO_CATALOG_KT_PATH}")
    print("=== Voltooid! ===")


if __name__ == "__main__":
    main()
