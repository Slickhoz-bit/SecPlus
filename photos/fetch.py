#!/usr/bin/env python3
"""Fetch freely licensed photos from Wikimedia Commons for the app.

For each id in sources.json, tries the listed files first, then a Commons
search. A photo is kept only if Commons reports a public-domain or CC0/CC BY/
CC BY-SA license (no NC/ND). Writes photos/<id>.jpg (900px wide) and
photos/credits.json with author and license for attribution in the app.
"""
import json, re, html, os, sys, time, urllib.parse, urllib.request

HERE = os.path.dirname(os.path.abspath(__file__))
API = "https://commons.wikimedia.org/w/api.php"
UA = "SecPlusTrainer/1.0 (https://github.com/Slickhoz-bit/SecPlus; study app photo fetch)"
OK = re.compile(r"^(cc0|public domain|pd\b|pd-|cc by(-sa)? \d|cc-by(-sa)?-\d)", re.I)
BAD = re.compile(r"\b(nc|nd)\b|non-?commercial|no ?deriv", re.I)

def get(params):
    params = dict(params, format="json", formatversion="2")
    req = urllib.request.Request(API + "?" + urllib.parse.urlencode(params), headers={"User-Agent": UA})
    with urllib.request.urlopen(req, timeout=30) as r:
        return json.load(r)

def strip(s):
    return re.sub(r"\s+", " ", html.unescape(re.sub(r"<[^>]+>", "", s or ""))).strip()

def info_props():
    return {"prop": "imageinfo", "iiprop": "url|extmetadata|mime|size", "iiurlwidth": "900"}

def acceptable(page):
    ii = (page.get("imageinfo") or [{}])[0]
    if ii.get("mime") not in ("image/jpeg", "image/png"):
        return None
    if (ii.get("width") or 0) < 500:
        return None
    md = ii.get("extmetadata") or {}
    lic = strip((md.get("LicenseShortName") or {}).get("value"))
    if not lic or not OK.search(lic) or BAD.search(lic):
        return None
    author = strip((md.get("Artist") or {}).get("value")) or strip((md.get("Credit") or {}).get("value")) or "Unknown"
    return {
        "file": page["title"],
        "thumb": ii.get("thumburl") or ii.get("url"),
        "author": author[:120],
        "license": lic,
        "licenseUrl": (md.get("LicenseUrl") or {}).get("value", ""),
        "page": ii.get("descriptionurl", ""),
    }

def main():
    src = json.load(open(os.path.join(HERE, "sources.json")))
    credits = {}
    for pid, s in src.items():
        chosen = None
        for f in s.get("files", []):
            try:
                d = get(dict(info_props(), action="query", titles="File:" + f.replace("_", " ")))
                for p in d["query"]["pages"]:
                    chosen = chosen or acceptable(p)
            except Exception as e:
                print(pid, "error", f, e)
            if chosen:
                break
            time.sleep(0.5)
        if not chosen and s.get("q"):
            try:
                d = get(dict(info_props(), action="query", generator="search", gsrsearch=s["q"] + " filetype:bitmap", gsrnamespace="6", gsrlimit="15"))
                pages = sorted(d.get("query", {}).get("pages", []), key=lambda p: p.get("index", 99))
                for p in pages:
                    chosen = acceptable(p)
                    if chosen:
                        break
            except Exception as e:
                print(pid, "search error", e)
        if not chosen:
            print(pid, "-> no acceptable photo")
            continue
        req = urllib.request.Request(chosen["thumb"], headers={"User-Agent": UA})
        with urllib.request.urlopen(req, timeout=60) as r:
            data = r.read()
        ext = ".png" if chosen["thumb"].lower().endswith(".png") else ".jpg"
        open(os.path.join(HERE, pid + ext), "wb").write(data)
        chosen["src"] = "photos/" + pid + ext
        chosen["cap"] = s.get("cap", "")
        del chosen["thumb"]
        credits[pid] = chosen
        print(pid, "->", chosen["file"], "|", chosen["license"], "|", chosen["author"])
        time.sleep(0.5)
    json.dump(credits, open(os.path.join(HERE, "credits.json"), "w"), indent=1, ensure_ascii=False)
    print(len(credits), "photos saved")

if __name__ == "__main__":
    main()
