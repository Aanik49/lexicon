"""Merge data_parts/<id>_N.json into app/src/main/assets/<id>.json (dedupe, sort, validate)."""
import glob, json, os, sys
root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
subjects = [s["id"] for s in json.load(open(f"{root}/app/src/main/assets/subjects.json", encoding="utf-8"))]
bad = False
for sid in subjects:
    seen, out = set(), []
    for f in sorted(glob.glob(f"{root}/data_parts/{sid}_*.json")):
        for e in json.load(open(f, encoding="utf-8")):
            t, m = e["term"].strip(), e["meaning"].strip()
            if t and m and t.lower() not in seen:
                seen.add(t.lower()); out.append({"term": t, "meaning": m})
    out.sort(key=lambda e: e["term"].lower())
    json.dump(out, open(f"{root}/app/src/main/assets/{sid}.json", "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    print(f"{sid}: {len(out)}")
    bad |= len(out) < 495
sys.exit(1 if bad else 0)
