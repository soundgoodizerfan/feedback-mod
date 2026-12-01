# Copyright (C) 2026 soundgoodizerfan
# SPDX-License-Identifier: GPL-3.0-or-later
"""Builds two web fonts from Minecraft's own bitmap font sheets, for the wiki's vanilla theme:
minecraft-extra (the characters minecraft-regular lacks, same spacing as the game) and minecraft-mono (every
character one width, for code blocks). Run with fontTools and Pillow: python make_fonts.py <client resources jar>."""
import io
import json
import sys
import zipfile
from pathlib import Path

from fontTools.fontBuilder import FontBuilder
from fontTools.pens.ttGlyphPen import TTGlyphPen
from PIL import Image

PIXEL, CELL = 100, 6  # font units a game pixel; a mono character's width in pixels
OUT = Path(__file__).resolve().parent / "fonts"


def sheets(jar):
    """Each character's opaque pixels as (column, row above the baseline), from the game's providers."""
    glyphs = {}
    for provider in json.loads(jar.read("assets/minecraft/font/include/default.json"))["providers"]:
        if provider["type"] != "bitmap":
            continue
        name = provider["file"].split(":")[-1]
        sheet = Image.open(io.BytesIO(jar.read(f"assets/minecraft/textures/{name}"))).convert("RGBA")
        rows = provider["chars"]
        width, height = sheet.width // len(rows[0]), sheet.height // len(rows)
        alpha = sheet.getchannel("A")
        for r, row in enumerate(rows):
            for c, char in enumerate(row):
                if char in "\0 " or char in glyphs:
                    continue
                glyphs[char] = [(x, provider["ascent"] - y - 1) for y in range(height) for x in range(width)
                                if alpha.getpixel((c * width + x, r * height + y)) > 127]
    return glyphs


def build(glyphs, family, mono, target):
    order, outlines, metrics, cmap = [".notdef"], {".notdef": TTGlyphPen(None).glyph()}, {".notdef": (CELL * PIXEL, 0)}, {}
    for char, pixels in [(" ", [])] + sorted(glyphs.items()):
        name = f"u{ord(char):04X}"
        wide = max((x for x, _ in pixels), default=2 if not mono else -1) + 1
        shift = max(0, (CELL - 1 - wide) // 2) if mono else 0
        pen = TTGlyphPen(None)
        for x, y in pixels:
            left, bottom = (x + shift) * PIXEL, y * PIXEL
            pen.moveTo((left, bottom))
            pen.lineTo((left, bottom + PIXEL))
            pen.lineTo((left + PIXEL, bottom + PIXEL))
            pen.lineTo((left + PIXEL, bottom))
            pen.closePath()
        order.append(name)
        outlines[name] = pen.glyph()
        metrics[name] = (CELL * PIXEL if mono else (wide + 1) * PIXEL, min((x + shift for x, _ in pixels), default=0) * PIXEL)
        cmap[ord(char)] = name
    font = FontBuilder(1000, isTTF=True)
    font.setupGlyphOrder(order)
    font.setupCharacterMap(cmap)
    font.setupGlyf(outlines)
    font.setupHorizontalMetrics(metrics)
    # The same line box as minecraft-regular, so a borrowed character sits on the same line.
    font.setupHorizontalHeader(ascent=1000, descent=-200)
    font.setupNameTable({"familyName": family, "styleName": "Regular"})
    font.setupOS2(sTypoAscender=1000, sTypoDescender=-200, usWinAscent=1000, usWinDescent=200)
    font.setupPost()
    font.save(target)
    print(target.name, len(cmap), "characters")


if __name__ == "__main__":
    with zipfile.ZipFile(sys.argv[1]) as jar:
        found = sheets(jar)
    build(found, "Minecraft Extra", False, OUT / "minecraft-extra.ttf")
    build(found, "Minecraft Mono", True, OUT / "minecraft-mono.ttf")
