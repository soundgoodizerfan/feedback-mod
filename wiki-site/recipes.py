#!/usr/bin/env python3
# Copyright (C) 2026 soundgoodizerfan
# SPDX-License-Identifier: GPL-3.0-or-later
"""For whoever writes the wiki: which recipe ids to put in a `recipe` block, and whether any page still types one.

    python3 wiki-site/recipes.py find "mold" feedback:anvil     recipes making what matches (name or id), with their grids
    python3 wiki-site/recipes.py find -u "shaft"                recipes using it
    python3 wiki-site/recipes.py check [page.md ...]            typed recipes, and recipe blocks naming nothing
"""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DATA = ROOT / "wiki-data/recipes.json"
FENCE = re.compile(r"^[ \t]*```(\w*)[^\n]*\n(.*?)^[ \t]*```", re.M | re.S)
# A row of a typed grid: single letters (or # . -) apart, or two or three of them run together.
ROW = re.compile(r"(?:^|\s)[A-Z#][ \t]+[A-Z#.](?:\s|$)|^[A-Z#. ]{2,3}$", re.M)
# Any other bare fence that reads as ingredients: one letter in either case apart, names parted by bars, or a name repeated.
LOOSE = re.compile(r"^\s*[A-Za-z#](?: +[A-Za-z#.]){1,2}\s*$|\S +\| +\S|^\s*([A-Z][a-z]+(?: [A-Z][a-z]+)*) {2,}\1\s*$", re.M)
# A grid one column wide: nothing but lines of one letter.
COLUMN = re.compile(r"\A(?:[ \t]*[A-Z#.][ \t]*\n){1,3}\Z")
PROSE = re.compile(r"^(?:[-*] )?\**(?:Crafting|Recipe)\**:.*\+|\(shapeless\)|\bshapeless\b.*\+|->", re.M | re.I)


def load():
    return json.loads(DATA.read_text()) if DATA.exists() else None


def find(data, query, used):
    icons, wanted = data["icons"], query.lower()
    made = "input" if used else "output"
    exact = {i for i, x in enumerate(icons) if wanted in (x["id"].lower(), x["name"].lower())}
    hits = exact or {i for i, x in enumerate(icons) if wanted in x["id"].lower() or wanted in x["name"].lower()}
    found = [(rid, r) for rid, r in data["recipes"].items()
             if r["category"] not in ("feedback:material_stats", "feedback:magic_stats")
             and any(s["role"] == made and any(i in hits for i, _ in s["items"]) for s in r["slots"])]
    # Making recipes first.
    found.sort(key=lambda p: (p[1]["category"] not in ("minecraft:crafting", "feedback:engineering"), p[1]["category"], p[0]))
    print(f"== {query}: {len(found)} recipes" + (", first 12" if len(found) > 12 else ""))

    def names(slot):
        first = icons[slot["items"][0][0]]["name"]
        amount = slot["items"][0][1]
        more = len(slot["items"]) - 1
        return first + (f" x{amount}" if amount > 1 else "") + (f" (or {more} more)" if more else "")

    print("   write the made item's id in the block; item@category for a category other than crafting or engineering")
    for rid, r in found[:12]:
        outputs = [s for s in r["slots"] if s["role"] == "output"]
        makes = sorted({icons[i]["id"] for s in outputs for i, _ in s["items"]})
        print(f"{rid}  [{r['category']}]  makes {', '.join(makes[:3])}")
        rows = {}
        for s in sorted(r["slots"], key=lambda s: (s["y"], s["x"])):
            if s["role"] != "output":
                rows.setdefault(s["y"], []).append(f"@{s['x']}: {names(s)}")
        for row in rows.values():
            print("    " + " | ".join(row))
        for s in outputs[:2]:
            print("    -> " + names(s))


def check(data, pages):
    known = set()
    if data:
        known = set(data["recipes"])
        for r in data["recipes"].values():
            for s in r["slots"]:
                if s["role"] == "output":
                    for i, _ in s["items"]:
                        item = data["icons"][i]["id"]
                        known |= {item, f"{item}@{r['category']}"}
    failures = 0
    for page in pages or sorted((ROOT / "wiki").glob("*.md")):
        text = Path(page).read_text()

        def report(at, what):
            nonlocal failures
            failures += 1
            print(f"{Path(page).name}:{text.count(chr(10), 0, at) + 1}: {what}")

        for block in FENCE.finditer(text):
            language, body = block.group(1), block.group(2)
            if language == "recipe":
                if not block.group(0).startswith("```"):
                    report(block.start(), "recipe block must start at the left margin")
                for line in body.split():
                    if data and line not in known:
                        report(block.start(), f"recipe block names nothing: {line}")
            elif ROW.search(body) or COLUMN.match(body) or not language and LOOSE.search(body):
                report(block.start(), "typed recipe grid: use a recipe block")
        # Fences blanked, so their insides are not read twice.
        bare = FENCE.sub(lambda m: re.sub(r"[^\n]", " ", m.group(0)), text)
        for line in PROSE.finditer(bare):
            if "->" in line.group(0) and "+" not in bare[bare.rfind("\n", 0, line.start()) + 1:line.start()]:
                continue
            report(line.start(), "typed recipe in words: use a recipe block")
    print(f"{failures} problem(s)")
    return 1 if failures else 0


if __name__ == "__main__":
    command, rest = (sys.argv[1], sys.argv[2:]) if len(sys.argv) > 1 else ("", [])
    if command == "check":
        sys.exit(check(load(), rest))
    if command != "find" or not rest:
        sys.exit(__doc__)
    book = load()
    if not book:
        sys.exit("no wiki-data/recipes.json: run scripts/wiki_export.sh --no-upload")
    uses = rest[0] == "-u"
    for q in rest[1 if uses else 0:]:
        find(book, q, uses)
