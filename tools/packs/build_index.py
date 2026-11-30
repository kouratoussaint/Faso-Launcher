#!/usr/bin/env python3
"""Valide les packs de packs/icons/ et packs/wallpapers/ et (ré)écrit packs/index.json
(empreintes SHA-256, tailles).

Usage : python3 tools/packs/build_index.py [--check]
--check : n'écrit rien, échoue si l'index n'est pas à jour (utilisé en revue de PR).
Règles identiques à PackValidator (application) : identifiant dl_…, couleurs opaques,
contraste du glyphe >= 3:1 sur les deux teintes du fond, taille <= 16 Ko ; fonds d'écran :
1 à 12 recettes, identifiants uniques, style connu, nombre de couleurs adapté, couleurs opaques.
"""
import hashlib, json, pathlib, re, sys

ROOT = pathlib.Path(__file__).resolve().parents[2] / "packs"
ID = re.compile(r"^dl_[a-z0-9_]{2,30}$")
COLOR = re.compile(r"^#([0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})$")
RECIPE_ID = re.compile(r"^[a-z0-9_]{2,20}$")
# Styles connus de l'application (RecipeStyle) et nombre minimal de couleurs.
STYLES = {"gradient": 2, "waves": 3, "rays": 3, "rhombus": 2, "stars": 3}

def argb(v):
    if not COLOR.match(v): raise ValueError(f"couleur invalide : {v}")
    h = v[1:]
    if len(h) == 8:
        if h[:2].upper() != "FF": raise ValueError(f"couleur non opaque : {v}")
        h = h[2:]
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))

def luminance(rgb):
    def ch(c):
        s = c / 255
        return s / 12.92 if s <= 0.04045 else ((s + 0.055) / 1.055) ** 2.4
    r, g, b = (ch(c) for c in rgb)
    return 0.2126 * r + 0.7152 * g + 0.0722 * b

def ratio(a, b):
    la, lb = luminance(a), luminance(b)
    return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)

def main():
    check = "--check" in sys.argv
    entries = []
    for f in sorted((ROOT / "icons").glob("*.json")):
        raw = f.read_bytes()
        if len(raw) > 16 * 1024: raise SystemExit(f"{f.name} : plus de 16 Ko")
        p = json.loads(raw)
        assert p["format"] == "faso-launcher-pack" and p["type"] == "icons" and p["schemaVersion"] == 1, f.name
        assert ID.match(p["id"]) and f.name == p["id"][3:] + ".json", f"{f.name} : identifiant/nom de fichier"
        glyph = argb(p["glyph"]); argb(p["border"])
        for bg in ("backgroundTop", "backgroundBottom"):
            r = ratio(glyph, argb(p[bg]))
            if r < 3.0: raise SystemExit(f"{f.name} : contraste glyphe/{bg} {r:.2f} < 3")
        entries.append({
            "id": p["id"], "type": "icons", "name": p["name"], "description": p.get("description", ""),
            "version": p["version"], "file": f"icons/{f.name}", "sha256": hashlib.sha256(raw).hexdigest(),
            "size": len(raw), "author": p.get("author", ""), "license": p.get("license", ""),
        })
    for f in sorted((ROOT / "wallpapers").glob("*.json")):
        raw = f.read_bytes()
        if len(raw) > 16 * 1024: raise SystemExit(f"{f.name} : plus de 16 Ko")
        p = json.loads(raw)
        assert p["format"] == "faso-launcher-pack" and p["type"] == "wallpapers" and p["schemaVersion"] == 1, f.name
        assert ID.match(p["id"]) and f.name == p["id"][3:] + ".json", f"{f.name} : identifiant/nom de fichier"
        walls = p["wallpapers"]
        if not 1 <= len(walls) <= 12: raise SystemExit(f"{f.name} : 1 à 12 fonds")
        if len({w["id"] for w in walls}) != len(walls): raise SystemExit(f"{f.name} : fonds en double")
        for w in walls:
            if not RECIPE_ID.match(w["id"]) or not w["name"].strip(): raise SystemExit(f"{f.name} : fond invalide {w['id']}")
            if w["style"] not in STYLES: raise SystemExit(f"{f.name} : style inconnu {w['style']}")
            if not STYLES[w["style"]] <= len(w["colors"]) <= 6: raise SystemExit(f"{f.name} : couleurs de {w['id']}")
            for c in w["colors"]: argb(c)
        entries.append({
            "id": p["id"], "type": "wallpapers", "name": p["name"], "description": p.get("description", ""),
            "version": p["version"], "file": f"wallpapers/{f.name}", "sha256": hashlib.sha256(raw).hexdigest(),
            "size": len(raw), "author": p.get("author", ""), "license": p.get("license", ""),
        })
    index = {"format": "faso-launcher-packs", "schemaVersion": 1, "packs": entries}
    text = json.dumps(index, ensure_ascii=False, indent=2) + "\n"
    target = ROOT / "index.json"
    if check:
        if not target.exists() or target.read_text(encoding="utf-8") != text: raise SystemExit("packs/index.json n'est pas à jour")
        print(f"index à jour : {len(entries)} pack(s)")
    else:
        target.write_text(text, encoding="utf-8")
        print(f"index écrit : {len(entries)} pack(s)")

if __name__ == "__main__":
    main()
