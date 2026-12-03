# Staff

A modular [Iron's Spells](Mod_Irons_Spells_n_Spellbooks.md) casting staff of a focus, a rod, a grip and an optional butt. Its rod length makes it a **wand**, a **staff** or a **greatstaff** ([bands](Designations.md#bands)).

## Crafting

Shape a **Staff Focus**, a **Staff Rod** and, if wanted, a **Staff Butt** as [composed parts](Composed_Parts.md). Lay them with a grip (a stick, rod or bone) in a [Crafting Table](Crafting_Table.md).

| Part | Stock |
| --- | --- |
| Focus | gem, block, ingot or lens |
| Rod | ingot, rod or turned rod |
| Butt (optional) | ingot, rod or gem |

```recipe
feedback:staff_focus
feedback:staff_rod
feedback:staff_butt
feedback:staff
```

## What the parts do

- **Focus and rod** lend spell power to each school whose [element](Spell_Guns.md#the-bullet) their material holds above 15 [attunement capacity](Materials.md#attunement-capacity): 0.4% per point for the focus, half that for the rod.
- **Rod material.** A material that absorbs neutrons, such as cobalt, shortens spell cooldowns, by up to 30%.
- **Weight.** A heavier staff strikes harder, up to a limit. It swings once a second and wears with each blow.

## Rod length

The rod is 40 to 180 cm long, in steps of 10 cm. A longer rod takes more stock. Each centimeter over 120 cm does the following, and each centimeter under it does the reverse:

| Per cm over 120 cm | Change |
| --- | --- |
| School power lent by focus and rod | 0.25% more of itself |
| Cast time reduction | -0.2% |
| Melee reach | +0.006 m |

## Focus heads

The head is chosen when the focus is shaped. A Fin Head takes the most stock.

| Head | Effect |
| --- | --- |
| Block Head | the standard head |
| Cage Head | +15% mana regeneration; the focus lends a quarter less school power |
| Braced Head | the focus lends a quarter more school power; -10% mana regeneration |
| Pronged Head | +2 melee damage; -30 max mana |
| Fin Head | +12% cast time reduction |

## Butt

A staff takes one butt, in one of two shapes. The Counterweight takes more stock.

| Butt | Effect |
| --- | --- |
| Ferrule | +1.5 melee damage |
| Counterweight | +0.4 swings a second |

## Appearance

A staff is drawn in 3D in a slot, in the hand and in the world. Its shaft follows the rod's length, its head follows the focus, and each piece takes the look of its material. A loose Staff Rod, Staff Focus or Staff Butt is also drawn in 3D.
