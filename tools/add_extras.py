"""Merge data_parts/extras/<id>.json ({"term": ["ipa", "example"]}) into app/src/main/assets/<id>.json.
Keeps term and meaning untouched; adds "phonetic" and "example" when present and non-empty."""
import json, os, sys
root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
assets = f"{root}/app/src/main/assets"
bad = False
for s in json.load(open(f"{assets}/subjects.json", encoding="utf-8")):
    sid = s["id"]
    path = f"{root}/data_parts/extras/{sid}.json"
    if not os.path.exists(path):
        print(f"{sid}: MISSING extras"); bad = True; continue
    extra = json.load(open(path, encoding="utf-8"))
    entries = json.load(open(f"{assets}/{sid}.json", encoding="utf-8"))
    hit = 0
    for e in entries:
        x = extra.get(e["term"])
        if not x or len(x) != 2: continue
        ipa, ex = x[0].strip().strip("/"), x[1].strip()
        if ipa: e["phonetic"] = ipa
        if ex: e["example"] = ex
        hit += bool(ipa and ex)
    json.dump(entries, open(f"{assets}/{sid}.json", "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    print(f"{sid}: {hit}/{len(entries)} complete")
    bad |= hit < len(entries) * 0.95
sys.exit(1 if bad else 0)
