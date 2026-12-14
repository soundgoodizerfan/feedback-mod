# Spellbook

A modular [Iron's Spells](Mod_Irons_Spells_n_Spellbooks.md) spellbook, worn in the spellbook slot. A worn book hangs on the right hip.

## Crafting

Shape a **Spellbook Cover** and **Spellbook Pages**, and any of the optional parts, as [composed parts](Composed_Parts.md), and lay them in a [Crafting Table](Crafting_Table.md).

| Part | Stock |
| --- | --- |
| Cover | plate, sheet, skin or block |
| Pages | sheet or skin |
| Clasp (optional) | ingot, wire or gem |
| Ribbon Markers (optional) | cord, skin or sheet |
| Spine Inlay (optional) | ingot, wire, plate or gem |

```recipe
feedback:spellbook_cover
feedback:spellbook_pages
feedback:spellbook_clasp
feedback:spellbook_ribbons
feedback:spellbook_inlay
feedback:spellbook
```

## Spell slots

Spell slots are a setting on the pages, from 1 up to the most their material holds. That most runs from 4 to 12 and rises with the material's average [lean](Materials.md#attunement-capacity) across the seven element pairs: 8 for cloth and paper, 9 for leather, and 10 for wool and gold.

Each slot set below the most gives +3% general spell power. A book that already holds spells keeps at least enough slots to reach its highest filled one, and its spell power counts the slots it has.

## Page writings

The writing is chosen when the pages are shaped.

| Writing | Effect |
| --- | --- |
| Codex | the standard pages |
| Grimoire | +10% spell power, -10% cast time reduction |
| Primer | +12% cast time reduction, -8% spell power |
| Concordance | +10% cooldown reduction, -30 max mana |
| Breviary | +15% mana regeneration, -8% cooldown reduction |
| Bestiary | +20% summon damage, -8% spell power |

## Covers

- The cover's material lends spell power to each school whose [element](Spell_Guns.md#the-bullet) it holds above 25 attunement capacity, 0.4% per point.
- It gives 25 max mana plus 2 per point of the material's [mana capacity](Mod_Irons_Spells_n_Spellbooks.md#mana-capacity-and-flow).
- A uranium glass cover lends nuclear power and is faintly [radioactive](Radiation.md) to carry.

The shape is chosen when the cover is shaped, and names the book. A Box Case takes the most stock and a Limp Wrap the least.

| Cover | Book name | Effect |
| --- | --- | --- |
| Bound Boards | Spellbook | the standard cover |
| Limp Wrap | Limp-Wrap Spellbook | +20% movement speed while casting, -8% spell resistance |
| Box Case | Box-Case Spellbook | +10% spell resistance, -15% movement speed while casting |

## Optional parts

- **Clasp.** +0.3% mana regeneration per point of its material's [mana flow](Mod_Irons_Spells_n_Spellbooks.md#mana-capacity-and-flow).
- **Ribbon Markers.** +8% cooldown reduction, -20 max mana.
- **Spine Inlay.** Turns the book's general spell power (from unused slots and the page writing) into school power. The one school the inlay material conducts best gets 1.2 times that amount, and each other school loses half that amount. The general spell power is removed. A book with no general spell power, or a negative amount, is unaffected by the inlay.
