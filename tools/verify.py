#!/usr/bin/env python3
"""Vérifie chaque question en exécutant réellement le code.

- type "output" : le code est exécuté ; ce qu'il affiche (ou le nom de
  l'exception levée) doit être exactement la bonne réponse, et aucune autre.
- type "blank"  : on remplace ___ par chaque choix ; seul le bon choix doit
  produire "result", tous les autres doivent produire autre chose.

Usage : python3 tools/verify.py
"""
import ast
import builtins
import collections
import contextlib
import math
import re
import io
import json
import sys
import warnings
from pathlib import Path

warnings.simplefilter("ignore")  # ex. `"a" is d` émet un SyntaxWarning sans importance ici
ROOT = Path(__file__).resolve().parent.parent / "questions"


def run(code: str) -> str:
    """Exécute le code et renvoie la sortie, ou le nom de l'exception."""
    buf = io.StringIO()
    try:
        with contextlib.redirect_stdout(buf):
            exec(compile(code, "<question>", "exec"), {})
    except BaseException as e:  # SyntaxError, TypeError, etc.
        return type(e).__name__
    out = buf.getvalue()
    return out[:-1] if out.endswith("\n") else out


def check(q: dict) -> list[str]:
    errors = []
    choices = q["choices"]
    if len(set(choices)) != len(choices):
        errors.append("choix en double")
    if not 0 <= q["answer"] < len(choices):
        return errors + ["answer hors limites"]
    if not q.get("why"):
        errors.append("explication manquante")

    if q["type"] == "output":
        got = run(q["code"])
        if got != choices[q["answer"]]:
            errors.append(f"le code donne {got!r}, la réponse annoncée est {choices[q['answer']]!r}")
        for i, c in enumerate(choices):
            if i != q["answer"] and c == got:
                errors.append(f"le distracteur {c!r} est aussi correct")
    elif q["type"] == "blank":
        if "___" not in q["code"]:
            return errors + ["pas de ___ dans le code"]
        for i, c in enumerate(choices):
            got = run(q["code"].replace("___", c))
            if i == q["answer"] and got != q["result"]:
                errors.append(f"avec {c!r} le code donne {got!r}, attendu {q['result']!r}")
            if i != q["answer"] and got == q["result"]:
                errors.append(f"le distracteur {c!r} donne aussi le bon résultat")
    else:
        errors.append(f"type inconnu : {q['type']}")
    return errors


# Noms réels de Python (pour ignorer les fonctions de l'utilisateur et les noms inventés des mauvais choix)
REAL = set(dir(builtins)) | set(dir(math)) | {"__name__"}
for _t in (str, list, dict, set, tuple, int, collections.Counter, type(iter([]))):
    REAL |= set(dir(_t))


def called_names(code: str) -> set[str]:
    """Fonctions et méthodes réelles de Python utilisées dans le code (hors print et exceptions)."""
    try:
        tree = ast.parse(code)
    except SyntaxError:
        return set()
    defined = {n.name for n in ast.walk(tree) if isinstance(n, ast.FunctionDef)}
    out = set()
    for n in ast.walk(tree):
        if isinstance(n, ast.Call) and isinstance(n.func, ast.Name):
            out.add(n.func.id)
        elif isinstance(n, ast.Attribute):
            out.add(n.attr)
    return {x for x in out - defined - {"print"} if x in REAL and not x.endswith(("Error", "Exception"))}


def check_lessons(theme_file: str, qids: set[str], questions: dict | None = None) -> int:
    """Vérifie les exemples du cours (code exécuté, sortie exacte) et la couverture des questions."""
    path = ROOT.parent / "lessons" / theme_file
    if not path.exists():
        print(f"[{theme_file}] pas de cours")
        return 1
    bad = 0
    covered = []
    first = json.loads(path.read_text())["sections"][0]
    if not first["id"].endswith("-intro"):
        print(f"[{theme_file}] le cours doit commencer par une section d'introduction (id en -intro)")
        bad += 1
    for sec in json.loads(path.read_text())["sections"]:
        for a in sec.get("api", []):
            for field in ("sig", "does", "takes", "returns"):
                if not a.get(field):
                    print(f"[{sec['id']}] fiche {a.get('sig', '?')} : champ manquant {field}")
                    bad += 1
        for field in ("goal", "how", "remember"):
            if not sec.get(field):
                print(f"[{sec['id']}] champ de cours manquant : {field}")
                bad += 1
        for e in sec["examples"]:
            if not e.get("note"):
                print(f"[{sec['id']}] exemple sans commentaire : {e['code']!r}")
                bad += 1
            got = run(e["code"])
            if got != e["out"]:
                print(f"[{sec['id']}] l'exemple {e['code']!r} donne {got!r}, annoncé {e['out']!r}")
                bad += 1
        for qid in sec["questions"]:
            if qid not in qids:
                print(f"[{sec['id']}] question inconnue : {qid}")
                bad += 1
        # une question ne doit utiliser que des fonctions expliquées dans sa section (bloc Rappels compris)
        text = " ".join([sec.get("goal", ""), *sec.get("how", []), *sec.get("reminders", []),
                         *sec.get("pitfalls", []), sec.get("remember", "")]
                        + ["`%s` %s %s %s" % (a["sig"], a["does"], a["takes"], a["returns"]) for a in sec.get("api", [])] + [e.get("note", "") for e in sec["examples"]])
        for qid in sec["questions"]:
            q = (questions or {}).get(qid)
            if not q:
                continue
            codes = [q["code"]] + ([q["code"].replace("___", c) for c in q["choices"]] if q["type"] == "blank" else [])
            for name in sorted(set().union(*map(called_names, codes))):
                if not re.search(r"`[^`]*\b%s\b[^`]*`" % re.escape(name), text):
                    print(f"[{sec['id']}] {qid} utilise `{name}`, jamais expliqué dans cette section (ajouter un rappel)")
                    bad += 1
        covered += sec["questions"]
    for qid in qids - set(covered):
        print(f"[{theme_file}] question sans section de cours : {qid}")
        bad += 1
    for qid in {q for q in covered if covered.count(q) > 1}:
        print(f"[{theme_file}] question rattachée à plusieurs sections : {qid}")
        bad += 1
    return bad


def check_service_worker() -> int:
    """sw.js doit lister exactement les fichiers de contenu : un fichier absent du disque ferait
    échouer l'installation du cache hors ligne, un fichier oublié ne serait pas disponible hors ligne."""
    import re
    base = ROOT.parent
    listed = set(re.findall(r'"((?:questions|lessons)/[^"]+\.json)"', (base / "sw.js").read_text()))
    on_disk = {f"{d}/{p.name}" for d in ("questions", "lessons") for p in (base / d).glob("*.json")}
    bad = 0
    for f in sorted(listed - on_disk):
        print(f"[sw.js] fichier listé mais absent : {f}")
        bad += 1
    for f in sorted(on_disk - listed):
        print(f"[sw.js] fichier non listé (introuvable hors ligne) : {f}")
        bad += 1
    return bad


def main() -> int:
    bad = check_service_worker()
    total = 0
    ids = set()
    for name in json.loads((ROOT / "index.json").read_text()):
        data = json.loads((ROOT / name).read_text())
        bad += check_lessons(name, {q["id"] for q in data["questions"]}, {q["id"]: q for q in data["questions"]})
        for q in data["questions"]:
            total += 1
            if q["id"] in ids:
                print(f"[{q['id']}] id en double")
                bad += 1
            ids.add(q["id"])
            for err in check(q):
                print(f"[{q['id']}] {err}")
                bad += 1
    print(f"{total} questions vérifiées, {bad} problème(s)")
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
