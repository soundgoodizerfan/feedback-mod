# Research Table

The Research Table writes a [Rite](Enchanting_Table.md#rites) for an attunement, or a blob onto a blank Floppy Disk. An attunement is worked out by purifying a grid of murk, and a blob by breaking into a terminal.

## Crafting

```recipe
feedback:research_table
```

## Using it

The screen is an open book. The left page is a list with two tabs, **Rites** and **Blobs**; each entry has a spinning icon. Click an entry to pick it. The right page shows the picked entry's two-line blurb, what it asks for, its slots and the **Research** button, which costs 40 experience points. It opens the purify grid for an attunement and the terminal for a blob.

An attunement has a slot for an **offering**, a slot for a **reagent** and a slot for a **Blank Rite**. The text on the right page says what is missing.

### Attunements

The Rites tab lists the attunements, and each except [Reactive](Enchanting_Table.md#reactive) can be researched again and again. The [elemental wards](#elemental-wards) are reached through Ward's entry. Each attunement is about one material property: hardness, toughness, strength, weight, lightness, heat resistance, conduction or heat capacity. Its power sets a bar. The **offering** is any stock of a material, and it must rank at least that far up the property among the solid materials (fluids are not counted); the screen calls the bar modest, good, fine or exceptional. The further the offering is over the bar, the more ink it gives, up to 4 extra. **Mend** is about toughness and asks for an offering in the top tenth of materials by toughness.

The **reagent** is an optional brewed potion.

### Elemental wards

Ward's entry takes two kinds of offering. One that meets its toughness bar writes **Ward**. A material that holds **40** or more [capacity](Materials.md#attunement-capacity) on a side in the table below writes an [elemental ward](Armor.md#written-wards) rite. When an offering qualifies in more than one way, the one it is strongest in wins. The screen reads *"This offering writes ..."* with the name of the rite. Capacity further over 40 gives more ink, up to 4 extra. A potion of Stoneskin with no qualifying offering writes Ward.

| Material holds 40 or more of | Rite | Wards it can write |
|---|---|---|
| Ember or Stasis | Frost Ward | Frost Ward, or Fire Ward from the mirror side |
| Oleum | Water Ward | Water Ward, from the mirror side |
| Plastos | Nature Ward | Nature Ward, from the mirror side |
| Desmos | Wind Ward | Wind Ward, from the mirror side |
| Obex | Lightning Ward | Lightning Ward, from the mirror side |
| Anima or Eidolon | Soul Ward | Soul Ward, or Life Ward from the mirror side |

### Blobs

The Blobs tab lists every blob that comes on a disk, for a [Computer](Computer.md#blobs) or an [Exo Bracer](Exo_Bracer.md#blob-disks). A blob has a slot for a **disk**, a blank [Floppy Disk](Programming.md#media) with no program and no blob on it, and a slot for **About**, the thing the blob is about: a spyglass for Scope, a compass for Link Map, a book for Notes, a clock for Converter, redstone for Calculator, a redstone lamp for Power, a note block for Arcade, a stone button for Cabinet, a barrel for Puzzle Hall, green carpet for Card Table, paper for Blueprint, an Ender Pearl or Synthetic Pearl for Network, a target for Targeting, a bell for Pager, bread for Breadcrumbs, a glistering melon slice for Deadman, and a Lectern for the Desktop, Edutainment, KOBALD Desktop, KED Plaster Desktop, Honeycrisp Desktop and Portholez EXP Desktop blobs, the Viz Editor and Edmac Editor, and the Dusk Commander, Porthole'z Exploder and Seeker file managers.

The **Research** button opens a green phosphor terminal. A column of hex addresses sits beside a dump of junk characters, two columns of 16 rows. Hidden in the dump are 8 to 12 words of equal length, all from the blob's own vocabulary (Arcade: ARCADE, SCORES, TOKENS and the like). One of them is the answer. The longer and more alike the words, the harder the blob. A log column at the right records what you try, and pips show the tries left.

Click a word to try it. The terminal answers **LIKENESS=n**, how many of its letters match the answer in the same place, and spends a try. A wrong word gives ENTRY DENIED. Use the likeness to narrow the words down. Finding the answer writes the blob onto the disk with a long tone; the About item is only studied and stays in its slot. Running out of tries locks the terminal: the 40 experience points are spent and the disk stays blank.

A matched pair of brackets on one row, such as `( )`, `[ ]`, `{ }` or `< >`, can be clicked as a **hack**, once per pair. Three times in four it removes a wrong word, shown as dots. One time in four it refills the tries. A stamp grades the notes by whether the answer was found, the tries left and the hacks unused.

A plain run has 3 tries and 5 bracket pairs. Each ink above the base of seven adds a try, up to 6, and every 2 ink above the base adds another bracket pair. Extra ink comes from having done the matching deed enough times:

| Blob | Done before | Extra ink |
| --- | --- | --- |
| Arcade | crafted 8 note blocks | 2 |
| Blueprint | crafted 32 paper | 2 |
| Breadcrumbs | crafted 8 bread | 2 |
| Cabinet | crafted 8 stone buttons | 2 |
| Card Table | crafted 8 green carpets | 2 |
| Edutainment | crafted 8 lecterns | 2 |
| Calculator | crafted 8 repeaters | 2 |
| Converter | crafted 2 clocks | 3 |
| Deadman | crafted 1 glistering melon slice | 3 |
| Link Map | crafted 2 compasses | 2 |
| Network | used 8 ender pearls | 3 |
| Notes | crafted 4 books | 2 |
| Pager | used 4 bells | 2 |
| Power | crafted 4 redstone lamps | 2 |
| Puzzle Hall | crafted 8 barrels | 2 |
| Scope | crafted 1 spyglass | 3 |
| Targeting | crafted 1 target | 3 |

A three-step guide shows over the terminal the first time you play it in a game session; click to dismiss it, and the **?** button in the top right corner brings it back.

Keys, a low buzz on a denied word, a rising tone on a hack and the long tone on success sound as you play.

The music gains players as you narrow the words down and loses them as the tries run low. A bracket pair that refills the tries brings them back. A [Music Disc](Music_Discs.md) plays it at full length: research a blob successfully with a [Blank Music Disc](Music_Discs.md#blank-music-disc) in your inventory and the blank becomes that disc.

### Blank Rite

```recipe
feedback:blank_rite
```

A Blank Rite is used up when the research writes the rite.

Some attunements, Heat and Ward among them, name a potion. A brewed potion carrying the named effect, still potent, qualifies by itself, gives the rite game 3 ink and leans its tray (see [Purifying a rite](#purifying-a-rite)). If the offering is not enough, the screen says it needs an offering that is good enough, or the potion it names.

One offering is used up per run, and the potion with it.

## Purifying a rite

The Rites tab's **Research** button opens a 5 by 5 grid. Its cells are **murk**, the raw effect, each of one of six colors, drawn as its own tile. The six are the two sides of three [element pairs](Enchanting_Table.md#elements-and-capacity): the effect's own pair, and two more picked by the offering's two strongest elements and by the reagent potion. A side and its mirror side, such as Ember and Stasis, are opposites. A few **anchors**, cells of the effect's own side, sit in the grid. Anchors stay in the grid, and they count as filled when a line is checked.

Under the grid is a tray of 3 pieces, each of a single element and 1 to 4 cells. Press a piece and drag it: it lifts onto the pointer at full size. Release it over the grid to set it on the nearest cells where it fits, centered on the pointer. While you hold it, the cells it would cover show green where it fits and red where it does not, and any row or column it would complete glows. Released elsewhere, or where it does not fit, the piece flies back to its tray slot (with a shake if it was over the grid). Clicking a cell places nothing. Pieces do not rotate.

When a row or column is full, it clears and your own pieces in it vanish. A murk cell in the line is cleansed only if the line also holds the other side of that murk's pair, in any cell, anchors and other murk included. A full line without it clears your pieces and leaves the murk.

A grid is done when all its murk is gone. A rite takes 1 to 3 grids depending on the attunement, and each grid is thicker than the one before.

A three-step guide shows over the grid the first time you play it in a game session; click to dismiss it, and the **?** button in the top right corner brings it back.

- **Draw again** costs 1 ink and deals a whole new tray of pieces that fit the grid as it stands. The ink comes from the base, the offering and the reagent.
- **Take the residue** ends the run at once with what has been cleansed, at a lower grade. It is taken for you when no piece in the tray fits and no ink is left.

The grade is the purity (the grids cleansed, plus the share of the one in hand) times a bonus for few pieces and few redraws.

The **offering** shapes the grids. The further its property ranks over the attunement's bar, the thinner the murk and the tidier the pieces. A **reagent** potion leans the tray toward the element that cleanses the thickest murk.

## Ink

A run starts with a base of seven ink. The offering and the reagent add to it.

## What comes out

A blob is the same at every grade. An attunement gives a [Rite](Enchanting_Table.md#rites) whose quality is the quality of the purify game. The experience is spent either way.

## See also

- [Enchanting Table](Enchanting_Table.md#rites): shelving a rite to write its attunement.
