# Copyright (C) 2026 soundgoodizerfan
# SPDX-License-Identifier: GPL-3.0-or-later
"""MkDocs hook: draws the mod's recipes on wiki pages from wiki-data/ (written by the game's recipe export).

A fenced block places panels; each line is a recipe id, or an item id for every recipe that makes it:

    ```recipe
    feedback:anvil
    ```

A page with no such block whose title is an item's name gets a "Recipes" section of what makes that item.
Flat material items are tinted here from their form sprite and the material file's colour. Only the pictures
a page uses are put in the site.
"""
import html
import json
import logging
import re
import shutil
from pathlib import Path

from mkdocs.structure.files import File
from mkdocs.utils import get_relative_url
from PIL import Image, ImageChops

log = logging.getLogger("mkdocs.hooks.recipes")

ROOT = Path(__file__).resolve().parent.parent
SITE = Path(__file__).resolve().parent
DATA = ROOT / "wiki-data"
RESOURCES = ROOT / "src/main/resources"
PREFIX = "recipe-data"
# CSS pixels per GUI pixel.
ZOOM = 2
# Panels a section shows before the rest fold away, and the most it holds at all.
SHOWN, MOST = 4, 24
# GUI pixels: a panel's bottom frame, the blank kept under the content, and how far a slot's frame reaches past it.
FRAME, PAD, SLOT_FRAME = 4, 6, 6
# Auto sections list making before reference cards.
FIRST = ["minecraft:crafting", "feedback:engineering"]
BLOCK = re.compile(r"^```recipe[ \t]*\n(.*?)^```[ \t]*$", re.M | re.S)

state = {}


def on_config(config):
    path = DATA / "recipes.json"
    data = json.loads(path.read_text()) if path.exists() else {"categories": {}, "icons": [], "recipes": {}}
    if not path.exists():
        log.warning("no wiki-data/recipes.json: pages build without recipes")
    by_output, ids_by_name = {}, {}
    for rid, recipe in data["recipes"].items():
        made = {data["icons"][i]["id"] for s in recipe["slots"] if s["role"] == "output" for i, _ in s["items"]}
        for item in made:
            by_output.setdefault(item, []).append(rid)
    for icon in data["icons"]:
        ids_by_name.setdefault(icon["name"].lower(), set()).add(icon["id"])
    state.clear()
    state.update(data=data, by_output=by_output, ids_by_name=ids_by_name, colours={}, used={}, pages={}, trims={})
    config["extra_css"].append(f"{PREFIX}/recipes.css")
    config["extra_javascript"].append(f"{PREFIX}/recipes.js")
    return config


def on_files(files, config):
    for name in ("recipes.css", "recipes.js"):
        files.append(File.generated(config, f"{PREFIX}/{name}", abs_src_path=str(SITE / name)))
    # Item name to the page titled after it, for slot links.
    for file in files.documentation_pages():
        title = heading(Path(file.abs_src_path).read_text()) if file.abs_src_path else None
        if title:
            state["pages"].setdefault(title.lower(), file.url)
    return files


def heading(markdown):
    found = re.search(r"^# (.+?)\s*$", markdown, re.M)
    return found.group(1) if found else None


def material_colour(material, fallback):
    """The material file's colour, so a recolour reaches the wiki without a new export."""
    if material not in state["colours"]:
        colour = None
        if material:
            namespace, _, name = material.partition(":")
            file = RESOURCES / "data" / namespace / "material" / f"{name}.json"
            if file.exists():
                colour = json.loads(file.read_text()).get("color")
        state["colours"][material] = colour
    return state["colours"][material] or fallback


def picture(index):
    """The site path of an ingredient's picture, noting it for the build to write."""
    icon = state["data"]["icons"][index]
    if "form" in icon:
        colour = material_colour(icon.get("material"), icon["colour"]).lstrip("#").lower()
        name = f"{PREFIX}/tinted/{icon['form']}_{colour}.png"
        state["used"][name] = ("tint", icon["form"], colour)
    else:
        name = f"{PREFIX}/icons/{icon['icon']}"
        state["used"][name] = ("copy", DATA / "icons" / icon["icon"])
    return name


def trimmed(recipe):
    """The panel cut to its content. The game gives every card of a kind the height of the longest; a page need not.
    Returns the picture's name and height."""
    name = recipe["panel"]
    if name not in state["trims"]:
        source = DATA / "panels" / name
        height, out = recipe["h"], None
        if source.exists():
            image = Image.open(source).convert("RGBA")
            row = lambda y: image.crop((0, y, image.width, y + 1)).tobytes()
            # The bottom frame is the rows under the last one that matches the blank body.
            end = image.height - FRAME
            blank = row(end - 1)
            start = end
            while start > 0 and row(start - 1) == blank:
                start -= 1
            floor = max((s["y"] + s["h"] + SLOT_FRAME for s in recipe["slots"]), default=0)
            keep = max(start + PAD, floor)
            if keep < end:
                height = keep + FRAME
                out = Image.new("RGBA", (image.width, height))
                out.paste(image.crop((0, 0, image.width, keep)), (0, 0))
                out.paste(image.crop((0, end, image.width, image.height)), (0, keep))
        state["trims"][name] = (out, height)
    out, height = state["trims"][name]
    if out is None:
        target = f"{PREFIX}/panels/{name}"
        state["used"][target] = ("copy", DATA / "panels" / name)
    else:
        target = f"{PREFIX}/panels/trim_{height}_{name}"
        state["used"][target] = ("image", out)
    return target, height


def panel(rid, page):
    recipe = state["data"]["recipes"][rid]
    category = state["data"]["categories"].get(recipe["category"], recipe["category"])
    background, tall = trimmed(recipe)

    def url(target):
        return html.escape(get_relative_url(target, page.url))

    slots = []
    for slot in recipe["slots"]:
        alternatives = []
        for index, amount in slot["items"]:
            icon = state["data"]["icons"][index]
            target = state["pages"].get(icon["name"].lower())
            link = get_relative_url(target, page.url) if target is not None and target != page.url else ""
            alternatives.append([icon["name"], get_relative_url(picture(index), page.url), link, amount])
        name, source, link, amount = alternatives[0]
        style = ";".join(f"{css}:{slot[key] * ZOOM}px" for css, key in
                         (("left", "x"), ("top", "y"), ("width", "w"), ("height", "h")))
        href = f' href="{html.escape(link)}"' if link else ""
        packed = html.escape(json.dumps(alternatives, separators=(",", ":"), ensure_ascii=False), quote=True)
        count = amount if amount > 1 else ""
        slots.append(f'<a class="mcr-slot"{href} style="{style}" data-alts="{packed}">'
                     f'<img src="{html.escape(source)}" alt="{html.escape(name)}" loading="lazy"><span>{count}</span></a>')
    width, height = recipe["w"] * ZOOM, tall * ZOOM
    return (f'<figure class="mcr"><figcaption>{html.escape(category)}</figcaption><div class="mcr-scroll">'
            f'<div class="mcr-panel" style="width:{width}px;height:{height}px">'
            f'<img class="mcr-back" src="{url(background)}" alt="" loading="lazy">{"".join(slots)}</div></div></figure>')


def section(ids, page):
    ids = ids[:MOST]
    shown = "".join(panel(i, page) for i in ids[:SHOWN])
    rest = ids[SHOWN:]
    if rest:
        more = "".join(panel(i, page) for i in rest)
        shown += f'<details class="mcr-more"><summary>{len(rest)} more</summary><div class="mcr-list">{more}</div></details>'
    return f'\n<div class="mcr-list">{shown}</div>\n'


def ordered(ids):
    recipes = state["data"]["recipes"]

    def key(rid):
        category = recipes[rid]["category"]
        return (FIRST.index(category) if category in FIRST else len(FIRST), category, rid)

    return sorted(set(ids), key=key)


def on_page_markdown(markdown, page, config, files):
    if not state["data"]["recipes"]:
        return markdown
    placed = False

    def place(match):
        nonlocal placed
        placed = True
        ids = []
        for line in match.group(1).split():
            found = [line] if line in state["data"]["recipes"] else ordered(state["by_output"].get(line, []))
            if not found:
                log.warning("%s: no recipe or made item '%s'", page.file.src_uri, line)
            ids.extend(i for i in found if i not in ids)
        return section(ids, page) if ids else ""

    markdown = BLOCK.sub(place, markdown)
    if placed:
        return markdown
    title = heading(markdown)
    items = state["ids_by_name"].get(title.lower(), set()) if title else set()
    # The mod's own item wins a name vanilla shares.
    own = {i for i in items if i.startswith("feedback:")}
    ids = ordered(rid for item in (own or items) for rid in state["by_output"].get(item, []))
    return markdown + "\n\n## Recipes\n" + section(ids, page) if ids else markdown


def on_post_build(config):
    out = Path(config["site_dir"])
    for name, job in state["used"].items():
        target = out / name
        target.parent.mkdir(parents=True, exist_ok=True)
        if job[0] == "copy":
            if job[1].exists():
                shutil.copyfile(job[1], target)
            else:
                log.warning("missing picture %s", job[1])
            continue
        if job[0] == "image":
            job[1].save(target)
            continue
        _, form, colour = job
        source = RESOURCES / "assets/feedback/textures/item/form" / f"{form}.png"
        if not source.exists():
            log.warning("missing form sprite %s", source)
            continue
        sprite = Image.open(source).convert("RGBA")
        # An animated sprite is a strip of square frames: the first stands for it.
        sprite = sprite.crop((0, 0, sprite.width, min(sprite.width, sprite.height)))
        rgb = tuple(int(colour[i:i + 2], 16) for i in (0, 2, 4))
        ImageChops.multiply(sprite, Image.new("RGBA", sprite.size, rgb + (255,))).save(target)
