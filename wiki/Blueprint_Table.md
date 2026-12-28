# Blueprint Table

A drafting board for drawing a tool, weapon, shield, bow, piece of armor, [backpack](Backpack.md), [bed](Bed.md), gun, machine or machine part, **reading its figures** and printing it as a **Blueprint**.

## Crafting

```recipe
feedback:blueprint_table
```

## Drawing

Right-click the table to open the board. The window is 496 by 338 pixels and has four areas:

- The **spine** down the left lists the sockets of the drawing: the parts drawn, then the parts that could still be added as **+** rows.
- The **canvas** in the centre shows the drawing ([The drawing](#the-drawing)). Drag to pan and use the wheel to zoom.
- The **focus card** at the right opens while a part is selected.
- The **figures strip** under the drawing is always visible ([Reading the figures](#reading-the-figures)).

### Choosing a type

A fresh sheet opens on the **type picker**, a grid over the whole window with a tile for every type you can draw (pickaxe, chestplate, bow and so on), under category headings (Tools, Weapons, Wearables, Technology). The search box narrows the grid by name. The picker opens as an overlay above the board, so the drawing does not show through it. Click a tile to start that drawing. The **Types** button at the top left brings the picker back. Some types need a [treatise](#treatises).

### Adding parts

- **Required parts.** A type prints only when every part it cannot be made without is drawn. A type lists its sockets: how many of each part it takes and which are optional. A gun needs a receiver, a barrel, a trigger and a grip; a hafted tool needs a head, a handle and a binding. A hammer head, which a machine takes, prints on its own. The list beside the figures names what is missing.
- **Optional parts** (a tip, a guard) are **+** rows on the spine. Click one to add the part. The parts drawn decide which others the type can take, and the number of handles sets how long the haft is ([Tools and Weapons](Tools_and_Weapons.md#what-the-parts-do)).
- **Gun attachments** hang on the part they fit. A part that can take one wears a **+**: click it to fan the attachments out round the part, and click empty canvas to close the fan. An attachment that clashes with a fitted one is grayed out. Attachments can hang on other attachments, such as a reticle on a sight.
- **Swapping.** Where another part could stand in for the selected one, the focus card's title row has a **To** button naming that part (a gun's slide shows **To bolt**). A shape a slot does not allow is not offered: the flintlock's lock offers only the flintlock lock. The chosen material carries over if the new part accepts it.

### Focus card

Click a part on the canvas or a row on the spine to select it; click bare canvas to let go of it. The focus card has a **Shape** tab and a **Material** tab.

**Shape**

- A **Moves** line names the figures that differ between the part's variants. Hafted heads also have tabs for the head kinds.
- The list has one row per variant (a rapier blade, a hatchet head). Click a row to draw it; hover one for its description and the figures it would give.
- The drawn variant's row is open, with its description and the part's **< >** steppers: count, edge and measures such as length, head size or bore. A measure that has bands leads its row with the band word and the value, such as 'Crown: Tall (20 cm)'. A part with more than three measures shows three and scrolls the rest. A gun barrel's bore steps 1 mm at a time from 5 to 20 mm.
- Right-click in the list to shut the open row; right-click again, or click a variant, to open one.
- Each measure has a **slider** under its stepper, spanning the measure's whole range. Drag or click it to set the value; the stepper moves one step at a time.
- Picking a part draws **dimension lines** along the model, one for each measure that visibly changes the part. Drag a line's handle to change that measure.

**Material**

- A part slot starts with a sensible default material: the one the part names for that slot, else the commonest ordinary material that fits. The material you already chose stays when the new shape takes it.
- The **search box** matches a material's name, kind and traits.
- The grid lists only materials the part can be made from in the drawn variant. Hover a swatch for the material's name, kind and the six or fewer figures that change most (green arrow for a gain, red for a loss). A material the part cannot take says so in red.
- Hovering a part's role on the canvas shows **Takes:** (the shapes) and **Needs:** (the properties); hold `Shift` for the thresholds. See [What a Part Slot Takes](What_a_Part_Slot_Takes.md).
- A part made of several materials has a slot picker or **material stepper** for each slot you choose; see [Composed Parts](Composed_Parts.md).

You can also click a part while carrying a material item to paint it, or put an item in the **sample slot** to set the selected part's material once.

### The drawing

Once every required part is drawn, the centre shows a **callout drawing**: the finished item large in the middle, a ringed mark on each part, and a line from each mark to that part's box, with boxes on both sides.

- Hafted tools and types whose item art is split by part show the item's sprite enlarged. Hover a part of the picture to light it and click it to select the part.
- Guns (gun, flintlock, electric gun, launcher, fluid caster) and worn pieces and curios show their 3D model. Drag to turn it and click a part on the model, or its mark, to select the part. Each mark sits on its part as drawn, and a worn piece on the mannequin faces you. A staff, shield or spellbook shows its item model with a mark on each part. A robot shows its model with lines from the part marks to the edge of the picture. Armor and worn [accessories](Accessories.md) (including the [glove](Accessories.md#glove), [Respirator](Respirator.md), [Backpack](Backpack.md) and [Spellbook](Spellbook.md)) appear on a figure with your skin.
- Types whose art is not split by part, and drawings still missing a required part, show the parts as boxes joined by lines. Only this box view has the **Assemble** toggle at the top right of the canvas. It closes the boxes up into the finished item, spinning; drag to turn it.

### Joints and faults

Parts that touch are joined by a **pin** on the drawing, colored by how near the joint is to its limit. A pin past its limit pulses and sounds a low tone, higher the further over. Hover a pin for the percent of its limit it carries.

A fault shows as a pulsing mark on the drawing. Its reason opens on hover, and stays open while one of its parts is selected. A gun shows every failing joint at once, along with clashes such as an action and feed that do not work together, a material that cannot be built into a gun, or two devices on one mounting.

### Inventory dock

A tab beside the hotbar, or the `Tab` key, folds the main inventory out under the board and folds it in again. `Shift`-click moves paper and items between the hotbar and the dock.

### Motion and sound

A rejected part shakes, a fitted part slides in and a changed shape folds. The pitch of the click when a part is placed follows the part's material. Fitting a part ends with a seat sound.

## Reading the figures

The figures for the drawn type are a slim strip of bars under the drawing, laid out in columns, with the selected part's own figures first. Words, ranks and yes/no figures are text rows at the end. Qualities the design earns sit along the bottom edge. [Blueprint Figures](Blueprint_Figures.md) lists what each type shows.

A name beside the type's name appears when the drawing is a recognized build, such as a cuirass, a rapier or a pump shotgun ([Designations](Designations.md)).

| Action | Result |
| --- | --- |
| Look at a row | A mark shows where the first drawing stood, and an arrow shows which way the row has moved. |
| Hold `Shift` | Exact figures with units. |
| Hover a row | The full line, with the parts that moved it lit. The **mass** bar also says what it counts. |
| Hover a swatch, a variant, or a part while carrying a material | Preview of the change. A swatch also puts a ghost mark on each row. |
| Click a row | Sorts the material swatches by that figure for the whole design: highest first, then lowest first, then off. The sort lists only the figures that the selected part changes; other rows are dimmed and do not sort, and neither do part sizes. |
| **Pin** | Keeps the draft, up to three, each with its own colored mark on every row. Click a pinned draft to open it; `Shift`-click to drop it. |

Drawn figures leave out heat and forging flaws and need no instrument. A finished piece's figures are [printed on it](Instruments.md#printing-a-reading) with instruments.

## Round test

Put a cartridge in the **test round slot** (bottom row, between the sample slot and the copy slot) with a gun drawn. The **Round test** plaque works out the exact drawing against that round in ideal conditions. The round is not used up.

| Line | Shows |
| --- | --- |
| **Chamber** | The charge against what the walls hold, with the share asked; red when over. |
| **Muzzle** | Speed in m/s and the Work the shot carries. |
| **Cycle** | Time between shots, and spread. |
| **Mass** | The gun and the projectile. |
| **Kick** | In degrees. |
| **Heat** | What each shot adds to the barrel and what the barrel sheds a second, in Tu. |
| **Damage** | The most one hit can be worth: the muzzle Work at 10 Work per damage with every bit landing. The round's shape and the target take their share. |

A round the gun cannot fire shows the reason in red: a shot charge in a rifled bore, a bore that does not chamber the round, or a round the gun cannot take.

## Saved board

The board keeps the drawing on the sheet (type, parts, materials, shapes and color) and its pinned drafts when you close it, including after restarting the game. Your own game saves them, separately for each world or server; the table block does not hold them. Every Blueprint Table and the Computer's [Blueprint blob](#blueprint-blob-disk) open the same saved board.

## Printing and copying

- **Print** (bottom right) turns paper in the paper slot into a **Blueprint** with the design, its figures and the pinned drafts.
- **Reopening.** Put a Blueprint in the paper slot to draw on it again. It opens on the sheet, and its pinned drafts replace the ones on the board.
- **Copy.** Put a blueprint in the **source slot** and blank paper in the paper slot, then press **Copy**. The paper becomes a copy and the original stays. Copying needs no treatise.
- **Title.** Text in the title field prints on the blueprint with **Designed by** and your name. Copies keep both. An item made to the drawing takes the title as its name and carries the credit; an item that departs from the drawing carries no credit.
- Closing the table returns the paper, source blueprint, samples and test round.

Blueprints stack to sixteen. A blueprint's tooltip names the design, its title and credit and its words (such as *head-heavy*); the figures are on its [card](#recipe-card).

### Blueprints on shelves

Blueprints and Blueprint Books on a [Treatise Shelf](Treatise.md#treatise-shelf) touching the table are listed at the right of the screen. Click one to pick it, and click it again to let it go. With the source slot empty, the pick is the source for **Copy**. With the paper slot empty, the pick opens on the board. The blueprint stays on the shelf.

### Blueprint Blob Disk

A [Computer](Computer.md#blobs) runs the same board with the **Blueprint Blob Disk**. It has no sample slot and cannot print onto paper.

## What a blueprint is for

A blueprint is a **drawn fit**. In the [Engineering Table](Engineering_Table.md)'s blueprint slot, it judges the parts against the drawing's materials and measures; see [Fit and head start](Engineering_Table.md#fit-and-head-start). Parts that match a drawing also make that item when [put together](Tools_and_Weapons.md#putting-one-together) by hand. A blueprint is optional there.

Machine sizes (bore, turns, gauge, wall, area) are set on the drawing, and [complex types](Engineering_Table.md#what-the-crafting-tab-makes) are assembled only at the Engineering Table.

Besides **Print** and **Copy**, blueprints come from [villagers](Villagers.md#blueprints), [chests](Villages.md), and taking a complex item apart on the Engineering Table's [Treatise tab](Engineering_Table.md#treatise-tab) with blank paper in the blank slot.

### Recipe card

Right-click a held blueprint to open its card: the build steps in order, with each part's materials, shapes and measures. A step shows **[x]** when you carry a matching part and **[ ]** when you do not. Point at a step for a tooltip saying whether you carry that part. The mouse wheel scrolls a card too tall for the window.

Below the steps, **Nominal, as drawn** gives the edge, the design's words, its figures and the numbers the board lists for that type. A gun shows its bore, barrel, wall, sight, metal and fittings, then its [spec sheet](Guns.md#tooltip-and-spec-sheet).

### Fine blueprints

A drawing of a machine that [finespace](Finespace.md#machines-in-finespace) can hold has a **Finespace** toggle at the top right of the canvas. Turned on, each part count is divided by 4, rounded up, at least 1, and the print is marked **Fine** (tooltip: "Fine: a quarter of the parts, for finespace"). See [Fine builds](Engineering_Table.md#fine-builds).

## Treatises

Some types, shapes and parts (such as the servos of powered armor and the [Exosuit frames](Exosuit.md#exosuit-frames)) belong to a [treatise](Treatise.md#volumes) volume. They are offered only while you [hold that volume](Treatise.md#using-it); a treatise on a shelf touching the table counts. Pressing **Print** without it names the volume needed. The treatise is kept.

A type that can be built as a [prototype](Treatise.md#prototypes) can be drawn without its volume, to its [one design](Treatise.md#prototype-designs). The sheet's shapes, counts and sizes are fixed, and you choose the materials.

## Blueprint Book

Carries up to sixteen blueprints, the way a bundle carries items.

```recipe
feedback:blueprint_book
```

Click a blueprint onto the book to put it in. Click the book on an empty slot to take a sheet out. In the Engineering Table's blueprint slot, every sheet in the book counts as if it lay in the slot on its own.
