#!/usr/bin/env python3
"""Outils de traduction de Faso Launcher (aucune dépendance externe).

  export <code> [fichier.csv]  Tableau pour les traducteurs : clé, contexte, texte français,
                               variables à conserver, traduction existante (colonne à remplir).
  import <code> fichier.csv    Écrit app/src/main/res/values-<dossier>/strings.xml depuis le tableau.
  check                        Vérifie toutes les traductions présentes (utilisé par la CI) :
                               aucune clé inconnue, mêmes variables (%1$s, %d…) que le français,
                               code de langue cohérent, apostrophes et balises valides.
  status                       Avancement de chaque traduction.

Codes : mos (mooré), dyu (dioula), ff (fulfulde)… Dossier Android : values-b+<code>.
Règle du projet : une langue n'est livrée que complète et relue par deux locuteurs natifs.
"""
import csv, pathlib, re, sys, xml.etree.ElementTree as ET

RES = pathlib.Path(__file__).resolve().parents[2] / "app/src/main/res"
DEFAULT = RES / "values/strings.xml"
PLACEHOLDER = re.compile(r"%(?:\d+\$)?[sdf]|%%")
QUANTITIES = ["zero", "one", "two", "few", "many", "other"]


def folder(code):
    return RES / f"values-b+{code.replace('-', '+')}"


def text_of(el):
    return "".join(el.itertext())


def load(path):
    """{clé: texte} pour les chaînes, {clé#quantité: texte} pour les pluriels ; + commentaires."""
    entries, comments, notrans = {}, {}, set()
    parser = ET.XMLParser(target=ET.TreeBuilder(insert_comments=True))
    root = ET.parse(path, parser).getroot()
    # Contexte : titre de section (commentaire court, valable jusqu'au suivant) et note propre à
    # l'élément qui suit immédiatement (commentaire long).
    section, note = "", ""
    for el in root:
        if el.tag is ET.Comment:
            text = " ".join(el.text.split())
            if len(text) <= 60:
                section, note = text, ""
            else:
                note = text
            continue
        name = el.get("name")
        if el.tag == "string":
            entries[name] = text_of(el)
            if el.get("translatable") == "false":
                notrans.add(name)
        elif el.tag == "plurals":
            for item in el:
                if item.tag == "item":
                    entries[f"{name}#{item.get('quantity')}"] = text_of(item)
        comments[name.split("#")[0]] = " — ".join(x for x in (section, note) if x)
        note = ""
    return entries, comments, notrans


def placeholders(text):
    return sorted(PLACEHOLDER.findall(text))


def translatable():
    entries, comments, notrans = load(DEFAULT)
    return {k: v for k, v in entries.items() if k.split("#")[0] not in notrans}, comments


def export(code, out):
    src, comments = translatable()
    existing = {}
    target = folder(code) / "strings.xml"
    if target.exists():
        existing = load(target)[0]
    with open(out, "w", newline="", encoding="utf-8") as f:
        w = csv.writer(f)
        w.writerow(["cle", "contexte", "francais", "variables_a_conserver", "traduction"])
        for k, v in src.items():
            w.writerow([k, comments.get(k.split("#")[0], ""), v, " ".join(placeholders(v)), existing.get(k, "")])
    print(f"{len(src)} textes exportés vers {out}")


def escape(text):
    text = text.replace("\\", "\\\\").replace("'", "\\'").replace('"', '\\"')
    return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")


def import_csv(code, path):
    src, _ = translatable()
    rows = {}
    with open(path, encoding="utf-8") as f:
        for r in csv.DictReader(f):
            t = (r.get("traduction") or "").strip()
            if t and r["cle"] in src:
                rows[r["cle"]] = t
    rows["app_locale_tag"] = code
    lines = ['<?xml version="1.0" encoding="utf-8"?>', f'<!-- Traduction « {code} » générée par tools/i18n/i18n.py import ; relue par des locuteurs natifs. -->', "<resources>"]
    done = set()
    for k in src:
        base = k.split("#")[0]
        if base in done:
            continue
        if "#" in k:
            items = [q for q in QUANTITIES if f"{base}#{q}" in rows]
            if items:
                lines.append(f'    <plurals name="{base}">')
                lines += [f'        <item quantity="{q}">{escape(rows[f"{base}#{q}"])}</item>' for q in items]
                lines.append("    </plurals>")
        elif k in rows:
            lines.append(f'    <string name="{k}">{escape(rows[k])}</string>')
        done.add(base)
    lines.append("</resources>")
    target = folder(code) / "strings.xml"
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"{len(rows)} textes écrits dans {target.relative_to(RES.parents[2])}")


def translations():
    return sorted(p for p in RES.glob("values-b+*/strings.xml"))


def check():
    src, _ = translatable()
    errors = []
    for path in translations():
        code = path.parent.name.removeprefix("values-b+").replace("+", "-")
        try:
            entries = load(path)[0]
        except ET.ParseError as e:
            errors.append(f"{path.parent.name} : XML invalide ({e})")
            continue
        if entries.get("app_locale_tag") != code:
            errors.append(f"{path.parent.name} : app_locale_tag doit valoir « {code} »")
        for k, v in entries.items():
            base = k.split("#")[0]
            if "#" in k:
                if not any(s.startswith(base + "#") for s in src):
                    errors.append(f"{code} : pluriel inconnu {base}")
                    continue
                ref = src.get(f"{base}#other", "")
            elif k not in src:
                errors.append(f"{code} : clé inconnue {k}")
                continue
            else:
                ref = src[k]
            if k != "app_locale_tag" and placeholders(v) != placeholders(ref) and not (
                "#" in k and set(placeholders(v)) <= set(placeholders(ref))
            ):
                errors.append(f"{code} : variables différentes pour {k} : {placeholders(v)} au lieu de {placeholders(ref)}")
            if re.search(r"(?<!\\)'", v):
                errors.append(f"{code} : apostrophe droite non échappée dans {k} (utiliser ’)")
    for e in errors:
        print("ERREUR", e)
    print(f"{len(translations())} traduction(s) vérifiée(s), {len(errors)} erreur(s)")
    return not errors


def status():
    src, _ = translatable()
    if not translations():
        print("Aucune traduction : seul le français est livré.")
    for path in translations():
        entries = load(path)[0]
        n = sum(1 for k in src if k in entries)
        print(f"{path.parent.name} : {n}/{len(src)} ({100 * n // len(src)} %)")


if __name__ == "__main__":
    a = sys.argv[1:]
    if a[:1] == ["export"] and len(a) >= 2:
        export(a[1], a[2] if len(a) > 2 else f"traduction-{a[1]}.csv")
    elif a[:1] == ["import"] and len(a) == 3:
        import_csv(a[1], a[2])
    elif a[:1] == ["check"]:
        sys.exit(0 if check() else 1)
    elif a[:1] == ["status"]:
        status()
    else:
        print(__doc__)
        sys.exit(2)
