# Research Table

The Research Table writes a [Blank Treatise](Treatise.md#blank-treatise) into a treatise volume, writes a [Rite](Enchanting_Table.md#rites) for an attunement, or writes a blob onto a blank Floppy Disk. A treatise is worked out by playing rows of concept cards for a score on a notebook page, an attunement by purifying a grid of murk, and a blob by breaking into a terminal.

## Crafting

```recipe
feedback:research_table
```

## Using it

The screen is an open book. The left page is a list with three tabs, **Treatises**, **Rites** and **Blobs**; each entry has a spinning icon. Click an entry to pick it. The right page shows the picked entry's two-line blurb, what it asks for, its slots and the **Research** button, which costs 40 experience points. It opens the notebook page for a treatise, the purify grid for an attunement and the terminal for a blob.

A volume has a slot for one Blank Treatise. It needs the volume before it held, in your pack or on a [Treatise Shelf](Treatise.md#treatise-binder-and-shelf) beside the table, and 40 experience points. An attunement has a slot for an **offering**, a slot for a **reagent** and a slot for a **Blank Rite**. The text on the right page says what is missing.

Some volumes also need volumes of other schools held before they can be researched; the list is under [Treatise](Treatise.md#study-prerequisites).

### Attunements

The Rites tab lists the attunements, and any of them can be researched again and again. The [elemental wards](#elemental-wards) are reached through Ward's entry. Each attunement is about one material property: hardness, toughness, strength, weight, lightness, heat resistance, conduction or heat capacity. Its power sets a bar. The **offering** is any stock of a material, and it must rank at least that far up the property among the solid materials (fluids are not counted); the screen calls the bar modest, good, fine or exceptional. The further the offering is over the bar, the more ink it gives, up to 4 extra. **Mend** is about toughness and asks for an offering in the top tenth of materials by toughness.

The **reagent** is an optional brewed potion.

### Elemental wards

Ward's entry takes two kinds of offering. One that meets its toughness bar writes **Ward**. A material that holds **40** or more [capacity](Materials.md#attunement-capacity) on a side in the table below writes an [elemental ward](Armor.md#written-wards) rite. When an offering qualifies in more than one way, the one it is strongest in wins. The screen reads *"This offering writes ..."* with the name of the rite. Capacity further over 40 gives more ink, up to 4 extra. A potion of resistance with no qualifying offering writes Ward.

| Material holds 40 or more of | Rite | Wards it can write |
|---|---|---|
| Ember or Stasis | Frost Ward | Frost Ward, or Fire Ward from the mirror side |
| Oleum | Water Ward | Water Ward, from the mirror side |
| Plastos | Nature Ward | Nature Ward, from the mirror side |
| Desmos | Wind Ward | Wind Ward, from the mirror side |
| Obex | Lightning Ward | Lightning Ward, from the mirror side |
| Anima or Eidolon | Soul Ward | Soul Ward, or Life Ward from the mirror side |
| Moros or Thelema | Arcane Ward | Arcane Ward, or Decay Ward from the mirror side |

### Blobs

The Blobs tab lists every blob a [Computer](Computer.md#blobs) can run from a disk. A blob has a slot for a **disk**, a blank [Floppy Disk](Programming.md#media) with no program and no blob on it, and a slot for **About**, the thing the blob is about: a spyglass for Scope, a compass for Link Map, a book for Notes, a clock for Converter, redstone for Calculator, a redstone lamp for Power, a note block for Arcade, a stone button for Cabinet, a barrel for Puzzle Hall, green carpet for Card Table, paper for Blueprint, an Ender Pearl or Synthetic Pearl for Network, and a Lectern for the Desktop, Edutainment, KOBALD Desktop, KED Plaster Desktop, Honeycrisp Desktop and Portholez EXP Desktop blobs, the Viz Editor and Edmac Editor, and the Dusk Commander, Porthole'z Exploder and Seeker file managers.

The **Research** button opens a green phosphor terminal. A column of hex addresses sits beside a dump of junk characters, two columns of 16 rows. Hidden in the dump are 8 to 12 words of equal length, all from the blob's own vocabulary (Arcade: ARCADE, SCORES, TOKENS and the like). One of them is the answer. The longer and more alike the words, the harder the blob. A log column at the right records what you try, and pips show the tries left.

Click a word to try it. The terminal answers **LIKENESS=n**, how many of its letters match the answer in the same place, and spends a try. A wrong word gives ENTRY DENIED. Use the likeness to narrow the words down. Finding the answer writes the blob onto the disk with a long tone; the About item is only studied and stays in its slot. Running out of tries locks the terminal: the 40 experience points are spent and the disk stays blank.

A matched pair of brackets on one row, such as `( )`, `[ ]`, `{ }` or `< >`, can be clicked as a **hack**, once per pair. Three times in four it removes a wrong word, shown as dots. One time in four it refills the tries. A stamp grades the notes by whether the answer was found, the tries left and the hacks unused.

A plain run has 3 tries and 5 bracket pairs. Each ink above the base of seven adds a try, up to 6, and every 2 ink above the base adds another bracket pair. Extra ink comes from having done the matching deed enough times:

| Blob | Done before | Extra ink |
| --- | --- | --- |
| Arcade | crafted 8 note blocks | 2 |
| Blueprint | crafted 32 paper | 2 |
| Cabinet | crafted 8 stone buttons | 2 |
| Card Table | crafted 8 green carpets | 2 |
| Edutainment | crafted 8 lecterns | 2 |
| Calculator | crafted 8 repeaters | 2 |
| Converter | crafted 2 clocks | 3 |
| Link Map | crafted 2 compasses | 2 |
| Network | used 8 ender pearls | 3 |
| Notes | crafted 4 books | 2 |
| Power | crafted 4 redstone lamps | 2 |
| Puzzle Hall | crafted 8 barrels | 2 |
| Scope | crafted 1 spyglass | 3 |

A three-step guide shows over the terminal the first time you play it in a game session; click to dismiss it, and the **?** button in the top right corner brings it back.

Keys, a low buzz on a denied word, a rising tone on a hack and the long tone on success sound as you play.

### Blank Rite

```recipe
feedback:blank_rite
```

A Blank Rite is used up when the research writes the rite.

Some attunements, Heat and Ward among them, name a potion. A brewed potion carrying the named effect, still potent, qualifies by itself, gives the rite game 3 ink and leans its tray (see [Purifying a rite](#purifying-a-rite)). If the offering is not enough, the screen says it needs an offering that is good enough, or the potion it names.

One offering is used up per run, and the potion with it.

## Treatise research

Each volume has its own story, goal concept, concepts and traits. The notebook page shows the volume's goal, the hands and discards left, and your score against the **target score**. Below lies a hand of 5 concept cards, each showing its **traits** under its name, such as force, thin, hard or pressure. Two concepts link when they share a trait. Hover a card to see its traits and whether it is raised by a treatise you hold or by the goal.

Click cards to lay a row of 1 to 5, then press **Play row**. The page shows what the row is worth as you build it, as chips times a multiplier, and the row is judged as a set:

- A card that shares a trait with another card of the row scores. A lone card is safe and scores as a single.
- The most cards sharing one trait name the **combo**: single, pair, triple, quad or five. A bigger combo has more base chips and a bigger multiplier.
- Each scoring card adds chips.
- A row of 3 or more cards that links card to card in the order laid adds a **chain** bonus to chips and multiplier, so the order of the row matters.
- A scoring card that carries a trait of the goal adds to the multiplier. A green pip marks it.
- Other treatise volumes you hold act as **jokers**. Each lends the traits of its school, and a scoring card carrying one of those traits adds more to the multiplier, once for each such volume. A gold pip marks it. A volume counts when it is in your pack, in a binder or on a shelf touching the table (see [Treatise](Treatise.md#using-it)); the volume being researched and the one before it do not.

Reaching the target score ends the run. The page then replays what was found, asks one closing question, and a stamp grades the notes.

A card that shares nothing with the rest of a row of 2 or more **burns**: it counts as a bad play and scores nothing. Burned, played and discarded cards come back on the next reshuffle. A run that spends its hands before the target is reached still gives notes, at a low grade.

A run has 4 hands and 2 discards. A discard throws chosen cards back for fresh ones and costs no hand.

A three-step protocol window shows over the notebook page the first time you play it in a game session; click to dismiss it, and the **?** button in the top right corner brings it back.

### Target and deals

The volume's number sets the target score: 160 for volume 1, plus 50 per volume after. It also sets how many linking cards each deal is guaranteed to hold: 2 in volume 1, 1 in volume 2, none after.

### Ink

A run starts with a base of seven ink. A volume adds a bonus if you have already done the real thing a good number of times: fired a crossbow many times before researching guns, or forged with a hammer before Materials I. Each ink above the base adds a discard, and every 3 ink above the base adds a hand.

### Grade

The notes' quality adds up from four parts:

- 0.35 for reaching the target,
- up to 0.3 for the score over the target,
- up to 0.15 for hands and discards left,
- 0.2 for the closing answer.

A run that does not reach the target gives 0.05 to 0.25 by how close the score came.

## Purifying a rite

The Rites tab's **Research** button opens a 5 by 5 grid. Its cells are **murk**, the raw effect, each of one of six colors, drawn as its own tile. The six are the two sides of three [element pairs](Enchanting_Table.md#elements-and-capacity): the effect's own pair, and two more picked by the offering's two strongest elements and by the reagent potion. A side and its mirror side, such as Ember and Stasis, are opposites. A few **anchors**, cells of the effect's own side, sit in the grid. Anchors stay in the grid, and they count as filled when a line is checked.

Under the grid is a tray of 3 pieces, each of a single element and 1 to 4 cells. Press a piece and drag it: it lifts onto the pointer at full size. Release it over the grid to set it on the nearest cells where it fits, centered on the pointer. While you hold it, the cells it would cover show green where it fits and red where it does not, and any row or column it would complete glows. Released elsewhere, or where it does not fit, the piece flies back to its tray slot (with a shake if it was over the grid). Clicking a cell places nothing. Pieces do not rotate.

When a row or column is full, it clears and your own pieces in it vanish. A murk cell in the line is cleansed only if the line also holds the other side of that murk's pair, in any cell, anchors and other murk included. A full line without it clears your pieces and leaves the murk.

A grid is done when all its murk is gone. A rite takes 1 to 3 grids depending on the attunement, and each grid is thicker than the one before.

A three-step guide shows over the grid the first time you play it in a game session; click to dismiss it, and the **?** button in the top right corner brings it back.

- **Draw again** costs 1 ink and deals a whole new tray of pieces that fit the grid as it stands. The ink comes from the base, the offering and the reagent, as for a treatise.
- **Take the residue** ends the run at once with what has been cleansed, at a lower grade. It is taken for you when no piece in the tray fits and no ink is left.

The grade is the purity (the grids cleansed, plus the share of the one in hand) times a bonus for few pieces and few redraws.

The **offering** shapes the grids. The further its property ranks over the attunement's bar, the thinner the murk and the tidier the pieces. A **reagent** potion leans the tray toward the element that cleanses the thickest murk.

## What comes out

A blob is the same at every grade. A treatise carries the quality as its notes. An attunement gives a [Rite](Enchanting_Table.md#rites) whose quality is the quality of the purify game. The experience is spent either way, and even a scrawl turns the Blank Treatise into the volume. Pressing Esc before closing the notebook spends nothing.

## See also

- [Treatise](Treatise.md): the volumes and the other ways to get one.
- [Enchanting Table](Enchanting_Table.md#rites): shelving a rite to write its attunement.
- [Engineering Table](Engineering_Table.md#treatise-tab): taking a specimen apart for a volume.
