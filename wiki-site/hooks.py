# Copyright (C) 2026 soundgoodizerfan
# SPDX-License-Identifier: GPL-3.0-or-later
"""MkDocs hook: the wiki's sidebar from Home.md's groups, and from wiki-data/ (written by the game's export) recipe
panels, item icons beside links, an item's side box and its block's screen picture.

A fenced block places panels; each line is a recipe id, an item id (how it is crafted, else every recipe that
makes it) or item@category:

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
import posixpath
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
# Page titles that share an item's name but are about another item: Lead is the metal, and "Lead" in game is the leash.
STANDS_FOR = {"lead": "lead ingot"}

# A page about a material rather than one item carries this comment; its side box shows the material's forms.
MATERIAL = re.compile(r"<!--\s*material:\s*([a-z0-9_.:-]+)\s*-->")
# Forms a side box shows, the first present one large.
FORMS = ["ingot", "gem", "crystal", "dust", "raw", "nugget", "plate", "rod", "wire", "block", "ore"]

state = {}


def on_config(config):
    path = DATA / "recipes.json"
    data = json.loads(path.read_text()) if path.exists() else {"categories": {}, "icons": [], "recipes": {}}
    if not path.exists():
        log.warning("no wiki-data/recipes.json: pages build without recipes")
    # An export from before hover areas: every card one look with none.
    if "areas" not in data:
        data.update(tips=[], areas=[[]])
        for recipe in data["recipes"].values():
            recipe.update(views=[[recipe["panel"], 0]], seq=[[0]])
    by_output, ids_by_name = {}, {}
    for rid, recipe in data["recipes"].items():
        made = {data["icons"][i]["id"] for s in recipe["slots"] if s["role"] == "output" for i, _ in s["items"]}
        for item in made:
            by_output.setdefault(item, []).append(rid)
    for icon in data["icons"]:
        ids_by_name.setdefault(icon["name"].lower(), set()).add(icon["id"])
    state.clear()
    state.update(data=data, by_output=by_output, ids_by_name=ids_by_name, colours={}, used={}, pages={}, trims={})
    state.update(groups={}, titles={})
    state["used"][f"{PREFIX}/tips.json"] = ("json", {"tips": data["tips"], "areas": data["areas"]})
    config["nav"] = navigation(Path(config["docs_dir"]))
    config["theme"]["logo"] = f"{PREFIX}/brand/logo.png"
    config["theme"]["favicon"] = f"{PREFIX}/brand/favicon.png"
    config["extra_css"].append(f"{PREFIX}/recipes.css")
    config["extra_css"].append(f"{PREFIX}/theme.css")
    # The wiki's own fonts only: nothing is fetched from a font service.
    config["theme"]["font"] = False
    config["extra_javascript"].append(f"{PREFIX}/recipes.js")
    return config


# Home.md's sections that make the sidebar, in its order. A section in GROUPED is split by its bold group names, and a group named
# "Group / Subgroup" nests under its group.
SECTIONS = ["Guides", "Systems", "Materials", "Life, food and magic", "Blocks and items", "Mod integrations", "Mod compats"]
GROUPED = ["Materials", "Blocks and items", "Mod integrations", "Mod compats"]
LINK = re.compile(r"\]\(([A-Za-z0-9_()%'-]+\.md)\)")


def navigation(docs):
    """The sidebar: each page once, under the narrowest Home group that links it."""
    home = (docs / "Home.md").read_text()
    parts = re.split(r"^## (.+?)\s*$", home, flags=re.M)
    sections = dict(zip(parts[1::2], parts[2::2]))
    taken = {"Home.md", "index.md"}

    def pages(text, group):
        found = []
        for name in LINK.findall(text):
            if name not in taken and (docs / name).exists():
                taken.add(name)
                found.append(name)
                state["groups"][name] = group
        return sorted(found)

    def grouped(section):
        """The section's pages under its bold groups, subgroups nested, in Home's order. A line with no group name lists its pages bare."""
        found, parents = [], {}
        for line in sections.get(section, "").splitlines():
            named = re.match(r"\*\*(.+?):?\*\*", line)
            if not named:
                found.extend(pages(line, section))
                continue
            label = named.group(1).rstrip(":")
            group, _, sub = (part.strip() for part in label.partition("/"))
            listed = pages(line, label)
            if not listed:
                continue
            # One entry per group name: a bare "Group" line and its "Group / Subgroup" lines share it.
            if group not in parents:
                parents[group] = []
                found.append({group: parents[group]})
            if sub:
                parents[group].append({sub: listed})
            else:
                parents[group].extend(listed)
        return found

    groups = {}
    # Mod pages, guides, living things and the item groups claim their pages first; "Systems" takes what is left.
    for name in ("Mod integrations", "Mod compats", "Guides", "Materials", "Life, food and magic", "Blocks and items", "Systems"):
        groups[name] = grouped(name) if name in GROUPED else pages(sections.get(name, ""), name)
    nav = [{"Home": "index.md" if (docs / "index.md").exists() else "Home.md"}]
    nav += [{name: groups[name]} for name in SECTIONS if groups.get(name)]
    other = sorted(f.name for f in docs.glob("*.md") if f.name not in taken)
    if other:
        nav.append({"Other": other})
    return nav


def on_files(files, config):
    for name in ("recipes.css", "recipes.js"):
        files.append(File.generated(config, f"{PREFIX}/{name}", abs_src_path=str(SITE / name)))
    for asset in sorted((SITE / "brand").iterdir()):
        files.append(File.generated(config, f"{PREFIX}/brand/{asset.name}", abs_src_path=str(asset)))
    files.append(File.generated(config, f"{PREFIX}/theme.css", abs_src_path=str(SITE / "theme.css")))
    for folder in ("fonts", "backgrounds"):
        for asset in sorted((SITE / folder).iterdir()):
            files.append(File.generated(config, f"{PREFIX}/{folder}/{asset.name}", abs_src_path=str(asset)))
    # Item name to the page titled after it, for slot and text links.
    for file in files.documentation_pages():
        title = heading(Path(file.abs_src_path).read_text()) if file.abs_src_path else None
        if title:
            state["pages"].setdefault(item_name(title), file.url)
            state["titles"][file.url] = title
    return files


def icon_named(name):
    """The icon index of the item called name, the mod's own before vanilla's, or None."""
    if "named" not in state:
        icons, named = state["data"]["icons"], {}
        for index, icon in enumerate(icons):
            held = named.get(icon["name"].lower())
            if held is None or icon["id"].startswith("feedback:") and not icons[held]["id"].startswith("feedback:"):
                named[icon["name"].lower()] = index
        state["named"] = named
    return state["named"].get(name.lower())


def image(index, page, kind, alt=""):
    source = html.escape(get_relative_url(picture(index), page.url))
    return f'<img class="{kind}" src="{source}" alt="{html.escape(alt)}" loading="lazy">'


def on_page_content(content, page, config, files):
    if not state["data"]["recipes"]:
        return content

    def decorate(match):
        href, text = match.group(1), match.group(2)
        if "<img" in text or "://" in href:
            return match.group(0)
        target = posixpath.normpath(posixpath.join("/", page.url, html.unescape(href))).strip("/")
        title = state["titles"].get(target + "/") if target else None
        index = icon_named(item_name(title)) if title else None
        if index is None:
            return match.group(0)
        return f'<a href="{href}">{image(index, page, "mcr-ico")}{text}</a>'

    # Links to a whole page only; a link to a section keeps its plain words.
    content = re.sub(r'<a href="([^"#]+)">(.*?)</a>', decorate, content, flags=re.S)
    title = state["titles"].get(page.url)
    # A page about another mod is not about the item that happens to share its name.
    if not title or page.file.src_uri.startswith("Mod_"):
        return content
    marked = MATERIAL.search(page.markdown or "")
    material = marked.group(1) if marked else None
    forms = material_icons(material) if material else []
    index = forms[0] if forms else icon_named(item_name(title))
    if index is None:
        return content
    item = state["data"]["icons"][index]["id"]
    rows = []
    group = state["groups"].get(page.file.src_uri)
    if group:
        rows.append(f"<dt>Group</dt><dd>{html.escape(group)}</dd>")
    rows.append(f"<dt>From</dt><dd>{'Feedback' if (material or item).startswith('feedback:') else 'Minecraft'}</dd>")
    others = "".join(f'<span title="{html.escape(state["data"]["icons"][i]["name"])}">'
                     f'{image(i, page, "mcr-ico", state["data"]["icons"][i]["name"])}</span>' for i in forms[1:])
    if others:
        others = f'<div class="mcr-forms">{others}</div>'
    content, figures = lift_figures(content, page)
    jumps = [f'<a href="#{anchor}">{label}</a>' for anchor, label in
             (("crafting", "Crafting"), ("obtaining", "Obtaining"), ("recipes", "Recipes"), ("using-it", "Using it"))
             if f'id="{anchor}"' in content]
    box = (f'<aside class="mcr-box"><strong>{html.escape(title)}</strong>{image(index, page, "mcr-big", title)}{others}'
           f'<dl>{"".join(rows)}</dl>{figures}<nav>{"".join(jumps)}</nav></aside>')
    content = re.sub(r"(</h1>)", lambda m: m.group(1) + box, content, count=1)
    return content if material else screen(content, page, item, title)


def material_icons(material):
    """The icon indexes of a material's forms, in FORMS order, from its file's own ids and the export's tinted items."""
    namespace, _, name = material.partition(":")
    file = RESOURCES / "data" / namespace / "material" / f"{name}.json"
    if not file.exists():
        log.warning("a page names the material %s, which has no file", material)
        return []
    listed = json.loads(file.read_text()).get("forms", {})
    by_id, tinted = {}, {}
    for index, icon in enumerate(state["data"]["icons"]):
        by_id.setdefault(icon["id"], index)
        if icon.get("material") == material and "form" in icon:
            tinted.setdefault(icon["form"], index)
    found = []
    for form in FORMS:
        own = listed.get(form)
        index = by_id.get(own) if isinstance(own, str) else None
        index = tinted.get(form) if index is None else index
        if index is not None and index not in found:
            found.append(index)
    return found


def lift_figures(content, page):
    """The table under "Figures" moved into the side box, folded. A section left empty goes with it, and its contents entry."""
    section = re.search(r'<h2 id="figures">.*?</h2>(.*?)(?=<h2 |\Z)', content, flags=re.S)
    table = re.search(r"<table>.*?</table>", section.group(1), flags=re.S) if section else None
    if not table:
        return content, ""
    rest = section.group(1).replace(table.group(0), "").strip()
    if rest:
        kept = section.group(0).replace(table.group(0), "")
    else:
        kept = ""
        for top in page.toc:
            top.children[:] = [child for child in top.children if child.id != "figures"]
    content = content[:section.start()] + kept + content[section.end():]
    return content, f'<details class="mcr-figures"><summary>Figures</summary>{table.group(0)}</details>'


def screen(content, page, item, title):
    """The block's screen, under "Using it" or else before the first section."""
    name = item.partition(":")[2]
    source = DATA / "screens" / f"{name}_s2.png"
    if not item.startswith("feedback:") or not source.exists():
        return content
    target = f"{PREFIX}/screens/{name}.png"
    state["used"][target] = ("copy", source)
    figure = (f'<figure class="mcr-screen"><img src="{html.escape(get_relative_url(target, page.url))}" alt="{html.escape(title)} screen" '
              f'loading="lazy"><figcaption>The {html.escape(title)} screen</figcaption></figure>')
    placed, count = re.subn(r'(<h2 id="using-it">.*?</h2>)', lambda m: m.group(1) + figure, content, count=1, flags=re.S)
    if count:
        return placed
    placed, count = re.subn(r"(<h2 )", lambda m: figure + m.group(1), content, count=1)
    return placed if count else content + figure


def item_name(title):
    """The lower-case name of the item a page titled so is about."""
    return STANDS_FOR.get(title.lower(), title.lower())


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


def content_start(name):
    """Where a panel picture's blank body starts (its bottom frame is the rows under the last one that matches the body),
    or None when the picture is missing."""
    if name not in state["trims"]:
        source = DATA / "panels" / name
        start = None
        if source.exists():
            image = Image.open(source).convert("RGBA")
            row = lambda y: image.crop((0, y, image.width, y + 1)).tobytes()
            end = image.height - FRAME
            blank = row(end - 1)
            start = end
            while start > 0 and row(start - 1) == blank:
                start -= 1
        state["trims"][name] = start
    return state["trims"][name]


def trimmed(recipe):
    """The card's pictures cut to its content, all to one height (the game gives every card of a kind the height of the
    longest; a page need not). Returns {picture name: file in the site} and the height."""
    names = list(dict.fromkeys(v[0] for v in recipe["views"]))
    floor = max((s["y"] + s["h"] + SLOT_FRAME for s in recipe["slots"]), default=0)
    starts = [content_start(n) for n in names]
    height, keep = recipe["h"], None
    if all(s is not None for s in starts):
        keep = max([s + PAD for s in starts] + [floor])
        if keep < recipe["h"] - FRAME:
            height = keep + FRAME
        else:
            keep = None
    targets = {}
    for name in names:
        if keep is None:
            target = f"{PREFIX}/panels/{name}"
            state["used"][target] = ("copy", DATA / "panels" / name)
        else:
            target = f"{PREFIX}/panels/trim_{height}_{name}"
            if target not in state["used"]:
                image = Image.open(DATA / "panels" / name).convert("RGBA")
                out = Image.new("RGBA", (image.width, height))
                out.paste(image.crop((0, 0, image.width, keep)), (0, 0))
                out.paste(image.crop((0, image.height - FRAME, image.width, image.height)), (0, keep))
                state["used"][target] = ("image", out)
        targets[name] = target
    return targets, height


def tip_text(index):
    """A hover text as plain lines, for the boxes' labels."""
    return "\n".join("".join(r if isinstance(r, str) else r[0] for r in line) for line in state["data"]["tips"][index])


def hot_boxes(area, height):
    """The invisible hover boxes of one hover area list; the script writes the same markup when a picture changes."""
    boxes = []
    for x, y, w, h, tip in state["data"]["areas"][area]:
        if y >= height:
            continue
        style = f"left:{x * ZOOM}px;top:{y * ZOOM}px;width:{w * ZOOM}px;height:{min(h, height - y) * ZOOM}px"
        boxes.append(f'<i class="mcr-hot" role="img" style="{style}" data-t="{tip}" aria-label="{html.escape(tip_text(tip))}"></i>')
    return "".join(boxes)


def panel(rid, page):
    recipe = state["data"]["recipes"][rid]
    category = state["data"]["categories"].get(recipe["category"], recipe["category"])
    backgrounds, tall = trimmed(recipe)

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
        extra = f' data-tip="{slot["tip"]}"' if "tip" in slot else ""
        slots.append(f'<a class="mcr-slot"{href} style="{style}" data-alts="{packed}"{extra}>'
                     f'<img src="{html.escape(source)}" alt="{html.escape(name)}" loading="lazy"><span>{count}</span></a>')
    width, height = recipe["w"] * ZOOM, tall * ZOOM
    views = recipe["views"]
    # The card's looks ([picture, hover areas]), which one shows at each scroll position and cycle step, and where the wheel scrolls.
    looks = json.dumps([[url(backgrounds[name]), area] for name, area in views], separators=(",", ":"))
    seq = json.dumps(recipe["seq"], separators=(",", ":"))
    scroll = f' data-scroll="{",".join(str(v * ZOOM) for v in recipe["scroll"])}"' if "scroll" in recipe else ""
    tips = html.escape(get_relative_url(f"{PREFIX}/tips.json", page.url))
    first = views[recipe["seq"][0][0]]
    return (f'<figure class="mcr"><figcaption>{html.escape(category)}</figcaption><div class="mcr-scroll">'
            f'<div class="mcr-panel" style="width:{width}px;height:{height}px" data-looks="{html.escape(looks)}" '
            f'data-seq="{seq}" data-zoom="{ZOOM}" data-tips="{tips}"{scroll}>'
            f'<img class="mcr-back" src="{url(backgrounds[first[0]])}" alt="" loading="lazy">'
            f'<div class="mcr-hots">{hot_boxes(first[1], tall)}</div>{"".join(slots)}</div></div></figure>')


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


def making(line):
    """What a block's line asks for: an item id gives its crafting and Engineering Table recipes, or every recipe
    that makes it when it has neither; item@category gives that category's."""
    item, _, category = line.partition("@")
    ids = ordered(state["by_output"].get(item, []))
    of = lambda *wanted: [i for i in ids if state["data"]["recipes"][i]["category"] in wanted]
    return of(category) if category else of(*FIRST) or ids


def on_page_markdown(markdown, page, config, files):
    if not state["data"]["recipes"]:
        return markdown
    placed = False

    def place(match):
        nonlocal placed
        placed = True
        ids = []
        for line in match.group(1).split():
            found = [line] if line in state["data"]["recipes"] else making(line)
            if not found:
                log.warning("%s: no recipe or made item '%s'", page.file.src_uri, line)
            ids.extend(i for i in found if i not in ids)
        return section(ids, page) if ids else ""

    markdown = BLOCK.sub(place, markdown)
    if placed:
        return markdown
    title = heading(markdown)
    items = state["ids_by_name"].get(item_name(title), set()) if title else set()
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
        if job[0] == "json":
            target.write_text(json.dumps(job[1], separators=(",", ":"), ensure_ascii=False))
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
