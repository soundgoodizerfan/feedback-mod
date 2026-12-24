# Enchanting Table

## What vanilla does

You put an item and some lapis lazuli in the table, spend experience levels and pick one of three offered enchantments. The offers are random, set by the level you spend and a hidden roll, and bookshelves around the table raise them. The enchantment sits on the whole item.

## What Feedback does

Feedback **replaces** the Enchanting Table with its own. It is crafted the same way (a Book, two Diamonds and four Obsidian) and looks the same, with the same low shape (three quarters of a block high). The vanilla table has no recipe. Any vanilla table that appears in the world, in a village or a generated structure or placed by command, turns into Feedback's at once.

You choose the effect and write it yourself. Bookshelves around the table lower the cost and widen the margin for error, and a chiseled bookshelf among them holds a **rite** (see [Rites](#rites)). An enchantment is called an **attunement**: a coupling laid onto a single **part**, a pickaxe head, a handle, a chestplate's plate, by writing its name into the part with a pen of light. What it does depends on **which part it sits in** and **what the part is made of**. Some pairings harm you: Heat on a sword blade sets what you hit alight, but on a handle it sets *you* alight.

Every attunement is one axis with two sides. The written side and its **mirror** are the same effect turned the other way, and each part that takes one side takes the other. Either side can be the bad one: a burning blade is good and a burning handle is not. Writing the mirror takes the rite's word reversed, which the pad shows once a mirror effect is picked (see [The result](#the-result)). Chromatic has only its mirror side.

## The screen

Put one part in the slot: a shaped part, or raw stock that some tool takes as a part (a rod, a grip, a bone). Any part can be attuned, hot or cold. A part you have just heated in a [furnace](Furnaces.md) or the [Hearth](Hearth.md) and carried over costs less experience, but it cools while you write and the window closes; a cold part costs full price and takes as long as it needs.

The left page holds the **picker**: seven columns of bars, one per [element](#elements-and-capacity), in the order Ember, Brine, Loam, Zephyr, Fulgur, Anima, Moros. Each column has the written side's bar over the mirror side's bar, each in its own color. A bar fills by how much of the seated part's [capacity](#elements-and-capacity) is loaded, and is red past capacity. A rim in the bar's color means an effect with a rite at the table can be written on that side for this part; the side being listed has a pale rim. Click a bar to list its side. Hover a bar to read the side's name, *used* and *held*, and how many effects act on this part with and without a rite.

Under the picker are the listed side's name and its effects, sorted by name. With a part seated, only effects that act on it are listed, harmful ones included; with none seated, all are. Effects with no rite at the table are folded into one row, *N unknown*. On a mirror side, effects go by their mirror's name (Blunt, not Edge). A dimmed row finds no room on the part, and a gold pip marks an effect the part already has. See [Reading the effect tooltip](#reading-the-effect-tooltip) for what a row's tooltip shows. The table's purple background shifts hue toward the picked effect's element color (the mirror side's color for a mirror effect), staying dark and fading smoothly between effects. With nothing picked it is the usual enchanting table purple.

Pick an effect by clicking its row. The four starters (Edge, Ward, Yield and Free) work at level 1 without a rite. Picking an effect from a mirror side makes the pad show the word reversed.

Then press **Begin**. Attuning costs **30 experience points** for a cold part (about three levels from the start), and down to 12 for a part at its attuning point or hotter, spent whatever the result. The room around the table (see [Rites](#rites)) takes up to 40% off, and writing with the part's [grain](#grain) takes up to a quarter off more; writing against it costs more. A Creative XP source touching the table pays instead, and Creative players pay nothing. The part stays on the table's pad when you close the screen, cooling on its own while it sits, and drops when the table is broken. Take it out of the slot to carry it away.

Some effects name a potion as a reagent (their tooltip says which: Heat takes a potion of fire, Ward a potion of resistance). A bottle of that potion in your inventory is burned with the session, whatever the result, and the empty bottle returns. A fresh potion saves up to half of the experience cost; a faded one saves less.

The button names what is missing (*Seat a part*, *Pick an effect*, *No room for this element*) and, when ready, the price, as in *Begin: 36 XPu*. Its tooltip gives the discount the room takes off. While you write, it reads **Commit**. Begin works even when your own experience falls short, since an [XP run](Experience.md#drawing-from-a-run) touching the table, if it stands high enough, or a Creative XP source may pay.

When an effect is picked, the pad shows its word and one sentence on what it does on this part; hover the row for all entries. One line under the pad reads the best level and the [grain](#grain), as in *Best level 3, with the grain*, limited by the shelved rite and by what the seated part takes, or *You hold less than this costs* when your own experience is short.

The right page holds the seated part and its socket, the **pad** and the part's heat bar.

- **The pad:** the effect's name is written in the table's script, the same alphabet vanilla's enchanting table floats over its book. One letter shows at a time as a constellation of glowing stars. Hold the left mouse button over the pad and drag the pen through the stars to light them; lift the pen for a moment and the letter is finished, shrinks into the margin (gold when it was written well) and the next letter appears. The pen trails the mouse, and the part's material decides how: a stiff stock drags and rounds corners, a hard stock only marks under a firm, fast hand, and a forgiving stock lets a stroke stray and still count. A bar of **ink** at the pad's edge runs down as the pen marks, and with none left the pen marks nothing. The result lands as a stamp, and the written word stays until the next Begin.
- **Heat:** hover the bar to read whether the part is hot (cheaper, timed) or cold (full price, no rush). A hot part cools while you write, about 30 Tu a second. The gold stretch is its **attuning window**. The pen only marks while the part is inside it. Above it nothing happens yet; below it (the lock) the part locks and the result is judged as it stands. Press **Commit** to stop early. A session lasts at most 20 seconds.

### How the pen answers

Each material has its own attuning point, lock, coercive field, loop width and lag, so iron and gold write differently. The lag is the pen's inertia. The coercive field is how fast the pen must move to leave a mark. The loop width is how far from a star a mark still counts. There is always a little tremor in the pen, and more of it while the part is hotter. A letter is graded on how many of its stars the marks reach and how much of the ink went near a star, so scribbling over the whole pad lights every star but spoils the letter.

### Hot or cold

A cold part is held: the window stays open, the pen is steady, and it costs the full 30. A hot part is cheaper, but it cools as you write; the hotter it starts, the cheaper it is, and the more the pen shakes at the hot end. When it cools to its lock the session ends and the word is judged as far as you got. Reheating an attuned part past its attuning point erases what you wrote.

## The result

The written word is graded on how well it matches the effect's name, letter by letter. Each effect has a **band** (how far from a perfect word still counts; narrower is stronger). The room around the table widens the band by up to 50%. Writing with the part's [grain](#grain) widens it by up to half again, and writing against the grain narrows it by up to half.

| How the word reads | Result |
| --- | --- |
| Within half a band of perfect | the highest level the rite allows, no flaw |
| Within the band | one level lower |
| Past the band, within one and a half bands | two levels lower, **one flaw** |
| Past that, within two bands | two levels lower, **two flaws** |
| Further, or the pen marked nothing | **nothing**. The part survives, and the experience is spent. |

Flaws make a part weaker, as with [forging](Hammer.md). Some effects also add a flaw per level, or take one away, as part of what they do. The level is then lowered if the part has no [room](#writing-past-capacity) for it.

A word written **reversed** that fits better than the normal one is judged as the mirror and gives the effect's **mirror**: the same coupling reversed (Bane's mirror is Kin, attraction to the undead). An effect with no mirror takes nothing there. The Water, Nature, Wind and Lightning [wards](Armor.md#written-wards) work only as the mirror and take nothing written normally.

A successful inscription flares the book with a warm flash, thumps the panel and rings a rising chime that climbs with the level taken.

## Elements and capacity

Every effect belongs to one of seven **elements**, and each element is a pair of sides. The effect itself is the **written side** of its element and its mirror is the **mirror side**. The written side goes by the element's name and the mirror side has a name of its own. A mirror side works against its element; it is the same effect turned the other way. Stasis, for one, holds more than cold, and Moros and Thelema are fate and will.

| Element | Mirror side | Effects |
| --- | --- | --- |
| Ember | Stasis | Heat, Gleam, Fury, Yield, Rile, Frost Ward (mirror: Fire Ward) |
| Brine | Oleum | Tide, Cling, Blend, Adapt, Water Ward (mirror only) |
| Loam | Plastos | Edge, Ward, Stand, Nature Ward (mirror only) |
| Zephyr | Desmos | Free, Scatter, Snap, Impulse, Momentum, Wind Ward (mirror only) |
| Fulgur | Obex | Charge, Conduct, Piezo, Ring, Lightning Ward (mirror only) |
| Anima | Eidolon | Mend, Bane, Hunger, Bloom, Bait, Soul Ward (mirror: Life Ward) |
| Moros | Thelema | Echo, Anchor, Mark, Pack, Wager, Felling, Forget, Spill, Chromatic (mirror only), Arcane Ward (mirror: Decay Ward) |

A part's material holds a **capacity** for each element on each side ([capacities](Materials.md#attunement-capacity)). Each level of an effect puts a **load of 10** on its side. A part takes as many effects as its capacities carry. Attuning an effect the part already has, on either side, replaces it.

The highest level you can write comes from the rite (see [Rites](#rites)), up to 5.

### Attuned glint

A stack with attunements shows an enchantment glint in the colors of its elements: modular tools, weapons, armor items, curios, parts and attuned raw stock. The glint is the average of the colors of the element sides acting on it, each weighted by its acting level, and a mirror side counts in its own color. One level of Ember glints Ember orange; Ember and Loam together glint a mix of the two. It shows in the inventory, in the hand, on the ground and in item frames. Armor on the body keeps the plain glint.

### Grain

A part's **grain** for a side is how readily that side's magic changes its material (see [Attunement capacity](Materials.md#attunement-capacity)). A part with grain for a side holds up to **55** of it; a part against the grain holds less, down to **0** at the full opposite.

- A part with enough grain for the side an effect acts on (at least half) acts at **one level higher**, and can reach level 6, the only way past 5. A part against it by as much acts at one level lower, never below 1. The tooltip marks the level *(with the grain)* or *(against the grain)*.
- Writing with the grain widens the sigil band (up to half again as wide) and takes up to a quarter off the experience price. Writing against it narrows the band (down to half) and raises the price.
- The room past capacity that a part may be written to shrinks against the grain, to half at the full opposite. A part wholly opposed to a side can take level 1 on it with a flaw, and a part null for the element takes nothing.

### Writing past capacity

Load past capacity gives the part **one flaw for each started 10** over. The table writes up to **20 past capacity** on a side. A word that earns a higher level than fits is written at the highest level that does. If even level 1 does not fit, nothing takes, and the experience and any potion reagent are spent. **Begin** is refused when level 1 fits neither side of the effect.

### Opposite sides

A part loaded on both sides of one element has the two cancel in part: each side's load drops by half of the smaller load, and every effect of that element on the part acts at three quarters of its level (rounded, at least 1).

### Leaking

In an assembled thing, a written effect **leaks** into each touching part at up to **half** its level, rounded, scaled by how well both materials carry the element. Parts touch when they sit side by side in the item's recipe layout, or are joined on its build board; a part with no place in either touches the main part. Two parts of the same kind do not leak into each other.

| Element | A material carries it well when it |
| --- | --- |
| Ember | conducts heat |
| Brine | corrodes easily |
| Loam | is tough |
| Zephyr | is light |
| Fulgur | conducts electricity |
| Anima | is living matter |
| Moros | is a crystal, or less well a glass |

- A leak comes only from what is written on a part; leaked effects do not leak onward.
- It counts only where the effect does something on the receiving part.
- Written and leaked levels of an effect add up, opposite sides subtracting, to at most 5.
- A leaked level loads the receiving part like a written one, so it can cancel against the opposite side or push the part past capacity.
- Dishes do not leak. A suit module fitted in a suit piece leaks within itself only.

Raw stock, a cutter head and a loose part have nothing to leak into.

### Reading the effect tooltip

Hover an effect row to read its tooltip. It shows one entry at a time: the effect's name, the [element](#elements-and-capacity) it loads (*Loads X.*), one line that names a group of things (jewel, weapon, tool, armor and worn gear, machine, vehicle, container, electrical part, bed, meal, or anything) with what the effect does there, and a marker such as *< 2/5 >*. The tooltip shows the entries of the side being listed. Hold `Shift` to show the other side's entries instead. An effect with both sides shows a *Shift: mirror side* hint while `Shift` is up and *Shift: plain side* while it is held, and an effect with one side shows that side either way. Press the left and right arrow keys to step through the shown side's entries: the effect's groups first, then any lines for machine heads. The marker counts the entries of the shown side. A potion reagent is named on the written side's entries.

Hold `Ctrl` to replace the group with the exact part roles the entry covers. For a cast, `Ctrl` also adds a cost line: a cast costs experience, wears the curio and rearms in time, and curios with the same cast are charges (see [Casts](#on-a-ring-or-bangle)). A cast entry reads *Ring: <aimed cast>. Bangle: <burst>.*

### Reading capacities

A shaped part, a cutter head or attuned stock lists in its tooltip each element side it holds **35** or more of, or has loaded, as in *Ember 55* and *Oleum 40*. Hold `Ctrl` for all fourteen. A finished item lists its written effects at the level they act at, with the grain mark where it moved the level, then each leak as *Leaked from <part>: <effect> <level>*.

## Effects

An effect acts according to the **role** (the part's place in the thing) it sits in, and a role with no entry for it does nothing. The tooltip on a finished item names what each effect does in its role. A **mirror** is the same coupling reversed. Each column below is a kind of thing that can be attuned, and a dash means the effect does nothing there. In the armor column, a cell that names no part covers the plate, lining, studs and suit modules. Where a plate, stud, suit module or pack shell effect acts on whoever hits you, it needs a blow by hand: arrows and bullets do not trigger it. Impulse returns a share of any blow, and Edge, Blunt, Scatter and Lode deal with projectiles themselves.

| Effect | Tools and weapons | Armor and suit modules | Machines | Pack | Food container | Vial and charge casing | Gun | Bed |
|---|---|---|---|---|---|---|---|---|
| **Heat** | Head, blade, tip: sets what it strikes alight. Handle, grip, haft, foregrip, stock, butt, pommel, rod: burns whoever holds it, as hot as the material burns | Plate, suit modules: sets whoever hits you alight. Lining: burns you steadily, as hot as the material burns; the [protection against hot items](Hazards.md#protection) stops it | Compressor Rotor, Core, Machine Winding: runs hotter and loses more of its power as heat. [Crucible](Crucible.md#wall-heat) Shell: heats the pot for experience | Sets whoever hits you alight. Warm liner: burns you steadily, as hot as the material burns | The food rots faster; held, it burns you | Burns the hand that holds it | Barrel: sets the target alight. Grip, foregrip, stock: burns whoever holds it. Relief Vent, Barrel Shroud, Thermal Sleeve: each shot puts more heat into the barrel | Mattress: the bed keeps more heat in, for more warmth in cold country and frost that thaws sooner |
| **Cold (Heat mirror)** | Head, blade, tip: stacks freezing on the target. Handle, grip, haft, foregrip, stock, butt, pommel, rod: chills whoever holds it, keeping them part frozen (it hurts from level 2; clothing that stops freezing blocks it), and turns some fire damage away | Plate, suit modules: stacks freezing on whoever hits you; boots also turn lava underfoot to obsidian. Lining: turns fire damage away and chills you, hurting from level 2; the coldest worn piece decides, and worn leather keeps the chill out | Compressor Rotor, Core, Machine Winding: runs colder and loses less as heat. Lagging, Housing: sheds less of its heat | Stacks freezing on whoever hits you. Warm liner: turns fire damage away and chills you | Insulates, so the food rots slower | Held: turns fire damage away | Barrel: stacks freezing on the target. Grip, foregrip, stock: chills whoever holds it and turns some fire damage away. Relief Vent, Barrel Shroud, Thermal Sleeve: the barrel sheds heat faster between shots | Mattress: less warmth, but waking puts out fire on you and leaves you fire resistant a while |
| **Gleam** | Head, blade, tip, handle, grip, haft, foregrip, stock, butt, pommel, rod: carries a light that moves with you | Plate, studs, suit modules: whoever hits you glows, seen through walls, for 3 s per level. Lining: carries a light that moves with you | Lamp Filament: gives its light on less current | Shell, hard liner, strap, frame, hip belt, buckle: whoever hits you glows, seen through walls. Warm liner: carries a light that moves with you | Light kills what grows, so the food rots slower; held, it carries a light | Held: carries a light | Barrel, sight, lit reticle, muzzle brake: held, carries a light | Mattress: you wake with night vision |
| **Shade (Gleam mirror)** | Head, blade, tip, handle, grip, haft, foregrip, stock, butt, pommel, rod: distant hostile mobs do not target you in low light | Plate, studs, suit modules: whoever hits you is blinded, 1.5 s per level, and a mob drops its target. Lining: distant hostile mobs do not target you in low light | Lamp Filament: runs cooler and burns out later | Shell, hard liner, strap, frame, hip belt, buckle: whoever hits you is blinded, and a mob drops its target. Warm liner: distant hostile mobs do not target you in low light | Held: dims the light around you | Held: dims the light around you | Barrel, sight, lit reticle, muzzle brake: the same, held | Mattress: after waking, distant hostile mobs do not target you in low light for a while |
| **Fury** | Head, blade, tip: each blow lands harder and costs you a little health, stopping at the last point | – | Cutter head, wheel, bit: cuts deeper and loads the machine more | – | – | – | – | – |
| **Temper (Fury mirror)** | Head, blade, tip: each blow lands softer and mends you a little | – | Cutter head, wheel, bit: cuts shallower and loads the machine less | – | – | – | – | – |
| **Yield** | Head, blade, tip: more from what it breaks or kills | – | [Pivot Mast](Pivot_Mast.md) head: doubles the loot of the blocks it breaks | – | Eaten: sometimes fills more food points | – | Barrel: more from what it kills | Mattress: a night sometimes leaves the bed unworn |
| **Intact (Yield mirror)** | Head, blade, tip: breaks blocks out whole | – | Pivot Mast head: breaks blocks out whole | – | Eaten: the dish sometimes stays in your hand uneaten | – | Barrel: breaks out whole | Mattress: a night never wears the bed |
| **Rile** | Head, blade, tip: what it strikes moves and strikes faster for a while; a struck mount runs the faster for it. Handle, grip, haft, foregrip, stock, butt, pommel, rod: the holder works faster (Haste) and tires faster | Plate, studs, suit modules: whoever hits you moves and strikes faster for a moment. Lining: a hit you take gives you a short burst of speed | – | Shell, hard liner, strap, frame, hip belt, buckle: whoever hits you moves and strikes faster for a moment. Warm liner: a hit you take gives you a short burst of speed | – | – | Barrel: what it hits moves and strikes faster for a while. Grip, foregrip, stock: the holder works faster and tires faster | – |
| **Lull (Rile mirror)** | Head, blade, tip: what it strikes is slowed and calmed for a while, and drops its target. Handle, grip, haft, foregrip, stock, butt, pommel, rod: the holder is slowed and knocked back less | Plate, studs, suit modules: whoever hits you is slowed and weakened for a moment, and a mob drops its target, for half as long as from a blade. Lining: a hit you take knocks you back less and slows you for a moment | – | Shell, hard liner, strap, frame, hip belt, buckle: whoever hits you is slowed and weakened for a moment, and a mob drops its target. Warm liner: a hit you take knocks you back less and slows you for a moment | – | – | Barrel: what it hits is slowed and calmed for a while, and drops its target. Grip, foregrip, stock: the holder is slowed and knocked back less | – |
| **Tide** | Head, blade, tip: puts out fire on what it strikes, hurts what water hurts and digs under water unslowed. Handle, grip, haft, foregrip, stock, butt, pommel, rod: puts out fire on the holder, who freezes faster in powder snow and thaws slower | Plate, studs, suit modules: puts out the fire of whoever hits you and hurts them if water hurts them. Boots (plate): less wading drag. Lining: puts out fire on you | Compressor Rotor: runs cooler. Pump Impeller: drives through liquid with less load. Jar Glass, Outer Sleeve: the jar leaks more charge | Shell, hard liner, strap, frame, hip belt, buckle: puts out the fire of whoever hits you and hurts them if water hurts them. Warm liner: puts out fire on you | Held: puts out fire | Held: puts out fire | Barrel: the bullet keeps its speed through water | Mattress: waking puts out fire on you and leaves you fire resistant a while |
| **Bead (Tide mirror)** | Head, blade, tip: a fire on what it strikes burns on, and it digs worse under water. Held in the main hand, it also pushes water and lava back from around you, up to 3 blocks by level; a displaced source returns when you move away. Handle, grip, haft, foregrip, stock, butt, pommel, rod: keeps the holder dry, so they thaw faster, but water and rain do not put out fire on them | Plate, studs, suit modules: fire on whoever hits you burns on. Boots (plate): push water and lava back from around you like a Bead tool, and you wade more slowly. Lining: seals out water, so breath lasts longer | Compressor Rotor: runs hotter. Pump Impeller: drives through liquid with more load. Jar Glass, Outer Sleeve: the jar leaks less charge | Shell, hard liner, strap, frame, hip belt, buckle: the pack stays dry in rain and water, even when it is cloth; fire on whoever hits you burns on | Seals the lid, so the food rots slower | Held: digs worse under water | Barrel: the bullet loses part of its damage on a target that is not in water | Mattress: waking keeps water out of you, so you can breathe under water for a while |
| **Cling** | Head, blade, tip: a blow sticks to the target and slows it. Handle, grip, haft, foregrip, stock, butt, pommel, rod: the tool cannot be dropped, knocked or pulled out of your hand | Plate, studs, suit modules: slows whoever hits you. Boots (plate): brake a slide on slippery ground when you are not pushing | Cleat: the belt grips cargo harder. Flywheel Disc, Centrifuge Rotor: drags more in the air and on its bearings | Shell, hard liner, strap, frame, hip belt, buckle: slows whoever hits you | Eaten: more saturation | – | Barrel: a hit slows the target. Grip, foregrip, stock: the gun cannot leave your hand; when recoil strain is too much it throws you instead | Mattress, frame: a placed bed slows the hostile creatures beside it |
| **Glaze (Cling mirror)** | Head, blade, tip: a blow knocks further. Handle, grip, haft, foregrip, stock, butt, pommel, rod: a blow may slip the tool out of your hand | Plate, studs, suit modules: slides whoever hits you back the way they came. Boots (plate): skate on any ground and stop poorly | Flywheel Disc, Centrifuge Rotor: drags less in the air and on its bearings | Shell, hard liner, strap, frame, hip belt, buckle: slides whoever hits you back the way they came | Eaten: less saturation | – | Barrel: a hit knocks further | Mattress, frame: a placed bed throws off the hostile creatures beside it |
| **Blend** | Head, blade, tip: a blow passes a share of your longest potion effect onto the target. Handle, grip, haft, foregrip, stock, butt, pommel, rod: all your potion effects run out sooner | Plate, studs, suit modules: passes your longest potion effect to whoever hits you. Lining: the potion effects of whoever strikes you rub a share onto you | – | Shell, hard liner, strap, frame, hip belt, buckle: passes your longest potion effect to whoever hits you. Warm liner: the potion effects of whoever strikes you rub a share onto you | – | – | – | – |
| **Sift (Blend mirror)** | Head, blade, tip: a blow strips the target's longest potion effect, one for each level. Handle, grip, haft, foregrip, stock, butt, pommel, rod: only harmful potion effects run out sooner | Plate, studs, suit modules: strips the longest potion effect of whoever hits you, one for each level. Lining: harmful potion effects wear off you faster | – | Shell, hard liner, strap, frame, hip belt, buckle: strips the longest potion effect of whoever hits you. Warm liner: harmful potion effects wear off you faster | – | – | – | – |
| **Adapt** | – | Plate, lining, studs, suit modules, and a raised shield: a hit of the same damage type as the last one hurts less, and a hit of a new type hurts more | – | A hit of the same damage type as the last one hurts less, and a new type hurts more | – | – | – | – |
| **Aloof (Adapt mirror)** | – | Plate, lining, studs, suit modules, and a raised shield: a hit of a new damage type is cut, and a repeat of the last type hurts more | – | A hit of a new damage type is cut, and a repeat of the last type hurts more | – | – | – | – |
| **Edge** | Head, blade, tip: cuts deeper (brittle), and digs hard blocks faster and soft ones slower. Handle, grip, haft, foregrip, stock, butt, pommel, rod: each blow you land and each block you break costs you a little health, never the last half heart | Plate, studs, suit modules: turns projectiles aside, the harder the better, and cuts whoever strikes you by hand | Pump Impeller, Compressor Rotor: moves more per turn and takes more to turn. Cutting Head: cuts faster. Hammer and press heads: hits 25% harder per level | Shell, hard liner, strap, frame, hip belt, buckle: turns projectiles aside, the harder the better, and cuts whoever strikes you by hand | Eaten: you hit harder for a while | – | Barrel: harder hits. Bayonet: the thrust cuts deeper | Mattress, frame: a placed bed cuts the hostile creatures beside it, and the sleeper has less comfort |
| **Blunt (Edge mirror)** | Head, blade, tip: turns damage into stagger, and digs soft blocks faster and hard ones slower. Handle, grip, haft, foregrip, stock, butt, pommel, rod: your blows are slightly weaker | Plate, studs, suit modules: catches projectiles: they bury in the plate, you take up to 60% less, the plate wears and the arrow is handed back | The Edge parts, reversed: less per turn and less to turn, a slower cut, a gentler stroke | Shell, hard liner, strap, frame, hip belt, buckle: catches projectiles: they bury in the part, you take less, the part wears and the arrow is handed back | Eaten: a padding of absorption | – | Barrel: turns damage into stagger. Bayonet: the thrust does less damage. Grip, foregrip, stock: less recoil strain on the hand | Mattress, frame: softer, so a night's rest heals more |
| **Ward** | Any part: turns away some of each use's wear. With 3 or more levels across heads, blades and tips, the tool keeps its full speed and damage until it is spent | Plate, suit modules: resists fracture. Lining, studs, suit module plating: turns away some of each use's wear. With 3 or more levels across plates, studs and linings, the piece keeps its full strength until it is spent | Any part that wears from misuse: slows that wear | Shell: resists fracture. Other parts: turns away some wear from overload and scorching | – | – | Any part: turns away part of the gun's wear (each level leaves one share in levels + 1) | Mattress, frame: turns away some of the night's wear |
| **Give (Ward mirror)** | Any part: wears faster. With 3 or more levels across heads, blades and tips, the tool weakens sooner but bends and keeps working instead of breaking | Plate, lining, studs, suit modules: wears faster and takes up to half of each blow off you, wearing for it. With 3 or more levels across plates, studs and linings, the piece weakens sooner but bends and keeps working instead of breaking | Any part that wears from misuse: wears faster | Shell, hard liner, strap, frame, hip belt, buckle: wears faster and takes a share of each blow off you | – | – | Any part: the gun wears faster | Mattress, frame: wears faster |
| **[Elemental wards](Armor.md#written-wards)** | Shield face: wards one element's damage while raised | Plate: wards one element's damage | – | – | – | – | – | – |
| **Stand** | – | Plate, studs, lining: blows knock you back less, none at all from a few levels, and hurt as much as ever | – | Shell, hard liner: blows knock you back less, none at all from a few levels | – | – | – | – |
| **Roll (Stand mirror)** | – | Plate, studs, lining: blows knock you back further and hurt up to 60% less | – | Shell, hard liner: blows knock you back further and hurt less | – | – | – | – |
| **Free** | Head, blade, tip: may shake the held item out of the target's hand, 5% a level. Handle, grip, haft, foregrip, stock, butt, pommel, rod, binding: swings faster and lands lighter | Plate, studs, suit modules: may shake the held item out of the hand of whoever strikes you, 5% a level. Lining: crouching is quicker | Frame: carries less torque and turns some misuse wear into slipping | Shell, hard liner: may shake the held item out of the hand of whoever strikes you. Strap, frame, hip belt, buckle: carries less; the strap wears slower | The food rots faster | – | Grip, stock, foregrip: more of each shot's kick reaches the hand | Frame: lets you slide about, so a night's rest heals less |
| **Hold (Free mirror)** | Head, blade, tip: stops the target in place for a moment; the same body is held again after 3 s. Handle, grip, haft, foregrip, stock, butt, pommel, rod, binding: swings slower and lands heavier | Plate, studs, suit modules: stops whoever strikes you in place for a moment, the same body at most every 3 s. Lining: crouching is slower | Flywheel Bearing: holds the rim to a higher speed. Frame: carries more torque | Shell, hard liner: stops whoever strikes you in place for a moment. Strap, frame, hip belt, buckle: carries more weight before the pack slows you | The food rots slower | Charge casing: keeps the gas in longer, so the blast is stronger | Grip, stock, foregrip: less of each shot's kick reaches the hand | Frame: holds you snug, so a night's rest heals more |
| **Scatter** | Head, blade, tip: flings a kill's drops away. Handle, grip, haft, foregrip, stock, butt, pommel, rod: pushes loose items near you away. Tip held in the main hand: a [dowsing needle](#the-dowsing-needle) that leans away | Plate, studs, suit modules: turns aside arrows and tridents with metal in them. Lining: pushes loose items near you away | Magnet Core: throws the magnetic items it would draw, and reaches further. Frame, Bearing, Crankshaft, Flywheel Bearing, Crank Arm, Rim Ring, bit: a needle that leans away, shown in Jade | Shell, hard liner, strap, frame, hip belt, buckle: turns aside arrows and tridents with metal in them. Warm liner: pushes loose items near you away | Eaten: items lying near are flung away | – | Barrel: bends the bullet away from heavily armored creatures ahead | Frame: items lying near are flung away as you wake |
| **Lode (Scatter mirror)** | Head, blade, tip: a kill's drops fly to you (dead above the Curie point). Handle, grip, haft, foregrip, stock, butt, pommel, rod: draws loose items near you to you. Tip held in the main hand: a [dowsing needle](#the-dowsing-needle) that points toward | Plate, studs, suit modules: bends arrows and tridents with metal in them in toward you. Lining: draws loose items near you to you (dead above the Curie point) | Magnet Core: the electromagnet reaches further. Frame, Bearing, Crankshaft, Flywheel Bearing, Crank Arm, Rim Ring, bit: a needle that points toward, shown in Jade | Shell, hard liner, strap, frame, hip belt, buckle: bends arrows and tridents with metal in them in toward you. Warm liner: draws loose items near you to you | Eaten: items lying near are drawn to you | – | Barrel: bends the bullet toward the nearest heavily armored creature ahead (dead above the Curie point) | Frame: items lying near are drawn to you as you wake |
| **Snap** | Head, blade, tip: drives a target in the air down, so it lands harder; a target on the ground is unaffected. Handle, grip, haft, foregrip, stock, butt, pommel, rod: your landings hurt more. String, limbs, prod: lets go sooner, so the draw takes less time | Plate, studs, suit modules: drives whoever strikes you down, if they are in the air. Lining: your landings hurt more | Store Core: the wall gives its heat up sooner. Housing, Case, Volute, Gearbox Case: what lands on the machine takes the fall in full and more | Shell, hard liner, strap, frame, hip belt, buckle: drives whoever strikes you down, if they are in the air. Warm liner: your landings hurt more | Eaten: it throws you up | – | Launcher seat: a spring is cocked in less time | Mattress: whoever lands on the bed takes the fall in full and more |
| **Spring (Snap mirror)** | Head, blade, tip: tosses the target up. Handle, grip, haft, foregrip, stock, butt, pommel, rod: a landed blow hops you up. Limbs, prod, string: store more draw energy | Plate, studs, suit modules: tosses whoever strikes you up. Lining on legs or boots: hold sneak, then jump to launch | Store Core: a thermal store's wall holds more heat. Housing, Case, Volute, Gearbox Case: whatever falls onto the machine takes no fall damage and is thrown back up, higher the further it fell | Shell, hard liner, strap, frame, hip belt, buckle: tosses whoever strikes you up. Warm liner: hold sneak, then jump to launch | Eaten: you jump higher for a while | – | [Launcher](Launcher.md) seat: stores more energy for the same size | Mattress: whoever lands on the bed takes no fall damage and is thrown back up |
| **Impulse** | Head, blade, tip: throws targets back. Handle, grip, haft, foregrip, butt, pommel, rod: recoils on you. Crossbow stock: a shot throws you back along its line and the target the other way | Plate, studs, suit modules: returns part of each blow. Lining: a blow by hand throws you further | Thruster Nozzle: more thrust. Wheel Rim: more push from the flow | Shell, hard liner, strap, frame, hip belt, buckle: returns part of each blow. Warm liner: a blow by hand throws you further | Eaten: hostile creatures near you are thrown back | Charge casing: the blast throws what it reaches away | Barrel: knocks the target back. Grip: the gun stays in your hand against hard recoil, and every shot, hit or miss, throws you away from where it is aimed | Frame: waking throws you up off the bed |
| **Pull (Impulse mirror)** | Head, blade, tip: draws targets in. Handle, grip, haft, foregrip, butt, pommel, rod: a blow pulls you in after it. Crossbow stock: a shot pulls you after it and the target back toward you | Plate, studs, suit modules: whoever strikes you is pulled in toward you. Lining: a blow by hand drags you toward whoever struck | Pump Impeller: lifts higher. Vessel Shell, Boiler Shell, Tank Shell, Reinforcing Bands: a burst blows less hard | Shell, hard liner, strap, frame, hip belt, buckle: whoever strikes you is pulled in toward you. Warm liner: a blow by hand drags you toward whoever struck | Eaten: hostile creatures near you are drawn in | Charge casing: the blast draws what it reaches in | Barrel: draws the target in | Frame: a placed bed draws in the hostile creatures beside it. Mattress: takes a share off the fall of whatever lands on it |
| **Momentum** | Head, blade, tip: hits harder and knocks further the longer you ran straight first | Plate, lining, studs on legs or boots: you run faster the longer you run straight | Flywheel Disc, Crank Flywheel, Wheel Rim: carries more momentum | You run faster the longer you run straight | Eaten: you run faster for a while | – | Stock: shots fired on the run hit harder the longer you ran straight | Mattress: you wake quicker on your feet for a while |
| **Stance (Momentum mirror)** | Head, blade, tip: hits harder the longer you stood still | Less damage taken the longer you stand still | Flywheel Disc: the rim holds to a higher speed before it lets go | Less damage taken the longer you stand still | Eaten: you take less from blows for a while | – | Stock: tighter spread after standing still a moment | Mattress: you wake with resistance to blows for a while |
| **Charge** | Head, blade, tip: blows build charge, released on a sneak-use blow; too much arcs through you unless the grip insulates or earths you. Handle, grip, haft, foregrip, stock, butt, pommel, rod: charge gathers in you with each blow and you hit harder the more you hold, half a damage a point; past about 10 it shocks you and is gone, and what you hold leaks away 10 seconds after your last blow | Plate, suit modules: damage you take fills the charge bar of a Charge tool in hand. Lining: you and a Charge tool in hand hold more charge | Plates, Case, Foil, Jar Glass, Outer Sleeve, Cell Anode: the battery, jar or galvanic cell holds more charge. Housing, Volute, Engine Block, the three shells, Gearbox Case: takes a blast that would break it, with a chance per level, and gives the damage back to the nearest hostile creature within a few blocks | Shell, hard liner, strap, frame, hip belt, buckle: damage you take fills the charge bar of a Charge tool in hand. Warm liner: you and a Charge tool in hand hold more charge | Eaten: you dig faster for a while | Charge casing: the blast shocks everything it reaches | Barrel: each hit fills the gun's charge bar; aiming while sneaking spends it. [Electric Gun](Electric_Gun.md) seat: holds a bigger pulse | Mattress: waking leaves static, and every Charge tool you carry takes some charge. Frame: a placed bed takes a blast as a machine housing does |
| **Drain (Charge mirror)** | Head, blade, tip: sheds charge each blow, so the tool does not arc through you. Handle, grip, haft, foregrip, stock, butt, pommel, rod: earths you, so no charge gathers in you and a tool holding too much does not arc through you | Plate, suit modules: whoever strikes you by hand is weakened and loses some of the charge they carry. Lining: you and a Charge tool in hand hold less charge and are not shocked by it | Plates, Case, Foil, Jar Glass, Outer Sleeve, Cell Anode: the battery, jar or galvanic cell holds less charge. Housing, Volute, Engine Block, the three shells, Gearbox Case: takes a blast that would break it, with a chance per level, and sheds it | Shell, hard liner, strap, frame, hip belt, buckle: whoever strikes you by hand is weakened and loses some of the charge they carry. Warm liner: you and a Charge tool in hand hold less charge and are not shocked by it | Eaten: settles the stomach, so poison, nausea, weakness and hunger leave you | Charge casing: the blast carries no charge | Grip: bleeds charge, so it does not arc through you. [Electric Gun](Electric_Gun.md) seat: holds a smaller pulse | Mattress: waking earths you, and every Charge tool you carry bleeds some charge. Frame: a placed bed takes a blast and sheds it |
| **Conduct** | Head, blade, tip: in a storm under open sky, calls a bolt on what it hits; a charged tool's blow also jumps to a second enemy within 4 blocks. Handle, grip, haft, foregrip, stock, butt, pommel, rod: any shock from the tool reaches you, whatever the grip is made of, and in a storm under open sky lightning strikes you and every Charge tool you carry takes the charge | Plate, suit modules: whoever strikes you by hand is shocked with the charge you hold. Lining: in a storm under open sky lightning strikes you, and every Charge tool you carry takes the charge | Machine Winding: loses less to resistance. Foil: the jar carries a harder discharge. Housing, Case, Gearbox Case, Outer Sleeve, Yoke: a storm's lightning from some blocks off is drawn onto the machine | Shell, hard liner, strap, frame, hip belt, buckle: whoever strikes you by hand is shocked with the charge you hold. Warm liner: in a storm under open sky lightning strikes you, and every Charge tool you carry takes the charge | Cures the food with a field, so it rots slower | – | Barrel: arcs a share of each hit to a nearby wet or heavily armored creature; calls lightning on a sky-exposed target in a thunderstorm | Frame: a storm's lightning from some blocks off is drawn onto a placed bed under open sky |
| **Baffle (Conduct mirror)** | Head, blade, tip: the tool's charge does not reach the target, so it cannot be released, and a plate that arcs or shocks does not reach you. Handle, grip, haft, foregrip, stock, butt, pommel, rod: no shock and no lightning reaches you | Plate, suit modules: electric blows do 25% less for each level, over everything worn, and at least a fifth gets through. Lining: sheds lightning's damage and fire | Housing, Case, Gearbox Case, Outer Sleeve, Yoke: lightning striking within a few blocks does no harm and starts no fire. Machine Winding, Foil: loses more to resistance, and the jar carries a softer discharge | Shell, hard liner, strap, frame, hip belt, buckle: electric blows do 25% less for each level, over everything worn, and at least a fifth gets through. Warm liner: sheds lightning's damage and fire | Stirs the food with a field, so it rots faster | – | Barrel: the target takes a share less damage | Frame: grounds lightning near a placed bed |
| **Piezo** | Head, blade, tip: strikes charge a Leyden jar by hand, up to a fifth of what it holds, and each blow puts a little charge in a Charge tool you carry. Handle, grip, haft, foregrip, stock, butt, pommel, rod: blows make charge in a Charge tool you carry but land 10% weaker for each level | Plate, suit modules: a blow by hand arcs onto whoever struck you, at a band that rises with the hit. Lining: falls and hits you take charge a Charge tool you carry | Seated heads, Pistons: each stroke or knock beat charges a Leyden jar or battery beside the machine a little | Shell, hard liner, strap, frame, hip belt, buckle: a blow by hand arcs onto whoever struck you. Warm liner: falls and hits you take charge a Charge tool you carry | Eaten: a battery or Leyden jar beside you is charged | – | Bayonet: butt-striking a Leyden jar with the gun charges it a little | Frame: waking charges a battery or Leyden jar beside the bed |
| **Motor (Piezo mirror)** | Head, blade, tip: each blow spends charge for a harder blow. Handle, grip, haft, foregrip, stock, butt, pommel, rod: you swing 10% faster for each level while you hold charge, and each blow spends a little | Plate, suit modules: a blow by hand spends charge to shove whoever struck you off. Lining: sprinting spends charge you hold and is 10% faster for each level | Seated heads, Pistons: each stroke draws on a Leyden jar or battery beside the machine for more strength | Shell, hard liner, strap, frame, hip belt, buckle: a blow by hand spends charge to shove whoever struck you off. Warm liner: sprinting spends charge you hold and is 10% faster for each level | Eaten: spends charge from a Charge tool you carry, and you are strong for a while | – | Bayonet: each blow spends charge and lands harder | Frame: waking spends charge from a Charge tool you carry, and you wake strong for a while |
| **Ring** | Head, blade, tip: the target rings, and the nearest hostile mobs, two for each level, bosses excepted, turn on it. Handle, grip, haft, foregrip, stock, butt, pommel, rod: your steps, blows and the hits you take ring, so sculk and hostile mobs notice you | Plate, suit modules: whoever strikes you by hand rings, and hostile mobs near turn on them. Lining: your steps, blows and the hits you take ring | Flywheel Disc, Pistons, Pump Impeller, Compressor Rotor: a vibration every few seconds that sculk and wandering hostile mobs notice | Shell, hard liner, strap, frame, hip belt, buckle: whoever strikes you by hand rings, and hostile mobs near turn on them. Warm liner: your steps, blows and the hits you take ring | Eaten: rings out, and wandering hostiles come to see | – | Muzzle brake, suppressor: your steps, blows and the hits you take ring | Frame: a vibration every few seconds from a placed bed |
| **Hush (Ring mirror)** | Head, blade, tip: a silent blow, and for 5 seconds the target cannot call others to help, zombified piglins included. Handle, grip, haft, foregrip, stock, butt, pommel, rod: your steps, blows and the hits you take are silent to sculk | Plate, suit modules: a blow by hand on you is silent. Lining: your steps, blows and the hits you take are silent to sculk | The Ring parts: silences the vibrations made near the machine | Shell, hard liner, strap, frame, hip belt, buckle: a blow by hand on you is silent. Warm liner: your steps, blows and the hits you take are silent to sculk | – | – | Muzzle brake, suppressor: your steps, blows and the hits you take are silent to sculk | Frame: silences vibrations near a placed bed |
| **Mend** | Any part: repairs itself, paid in your experience | Any part: repairs itself, paid in your experience | Any part Ward takes: closes wear, paid from a [reservoir](#paying-for-attunements) | Any part: repairs itself, paid in your experience | Eaten: repairs the gear you wear | – | Any part: drinks experience to close the gun's wear | Mattress: what you wear is repaired while you sleep |
| **Tithe (Mend mirror)** | Any part: pays experience on kills, wearing a little per kill | Any part: pays experience on kills, wearing a little per kill | Vessel Shell, Boiler Shell, Tank Shell, Reinforcing Bands: pays experience orbs for the wear the shell takes | Pays experience on kills, wearing a little per kill | Eaten: pays out experience | – | Any part: pays experience per kill and wears the gun | Mattress: waking drops experience for the wear the night took |
| **Bane** | Head, blade, tip: cuts deeper into undead and arthropods | Blunts blows from undead and arthropods | Cutting Head, Flywheel Disc, Pistons, Wheel Rim: cuts undead and arthropods within a few blocks | Blunts blows from undead and arthropods | Keeps pests off, so the food rots slower | – | Barrel: cuts deeper into undead and arthropods | Mattress, frame: cuts undead and arthropods near a placed bed |
| **Kin (Bane mirror)** | Head, blade, tip: undead struck lose interest for a while, but hit harder | Undead notice you from less far, but hit harder when they do | The Bane parts: undead within a few blocks lose interest | Undead notice you from less far, but hit harder when they do | Draws pests, so the food rots faster | – | Barrel: undead struck lose interest for a while, but hit harder | Mattress, frame: undead near a placed bed lose interest |
| **Hunger** | Head, blade, tip: restores food on a kill, costs hunger per blow | Sprinting and fighting burn less hunger | Seated heads: a working machine feeds the saturation of players within a few blocks | Sprinting and fighting burn less hunger | Eaten: the meal fills more food points | – | Barrel: restores food on a kill, costs hunger per hit | Mattress: you wake with more food points |
| **Famine (Hunger mirror)** | Head, blade, tip: drains food from a player hit, weakens a mob | Whoever hits you loses food if a player, or is weakened if a mob | Seated heads: a working machine takes strength from players within a few blocks and weakens hostile mobs there | Whoever hits you loses food if a player, or is weakened if a mob | Eaten: the meal fills fewer food points | – | Barrel: drains food from a player hit, weakens a mob | Mattress: you wake with fewer food points |
| **Bloom** | Head: a swing at the ground grows crops and grass | Boots (plate, lining): walking grows crops and grass | Pump Impeller, Wheel Rim: crops beside the machine take a bone-meal step | Shell, hard liner: walking spills seed and grows crops underfoot every few blocks | Eaten: you regenerate for a while | – | Barrel: a bullet landing on a growing crop bone-meals it | Mattress, frame: grows crops beside a placed bed |
| **Reap (Bloom mirror)** | Head: a swing at the ground harvests and replants ripe crops | Boots (plate, lining): walking harvests and replants ripe crops | Pump Impeller, Wheel Rim: ripe crops beside the machine are harvested and replanted | Shell, hard liner: harvests and replants as you walk | Eaten: you grow hungry for a while | – | Barrel: a bullet landing on a ripe crop harvests it | Mattress, frame: harvests and replants beside a placed bed |
| **Bait** | Handle, grip: draws passive animals toward you | Draws passive animals toward you | Frame, Bearing, Crankshaft, Flywheel Bearing, Crank Arm, Rim Ring: animals nearby walk toward the machine | Draws animals toward you | Held: draws animals toward you | Draws animals toward you | Grip: draws animals toward you | Mattress, frame: animals walk toward a placed bed |
| **Spook (Bait mirror)** | Handle, grip: animals and weak hostiles keep away | Animals and weak hostiles keep away | The Bait parts: animals keep away from the machine | Animals and weak hostiles keep away | Held: keeps animals away | Keeps animals away | Grip: animals and weak hostiles keep away | Mattress, frame: animals keep away from a placed bed |
| **Echo** | Head, blade, tip: repeats each blow a beat later at a share of damage | Plate, studs, suit modules: a hit you take comes again a beat later at a share of its damage | Hammer and press heads: each stroke repeats a beat later at a share of its strength | A hit you take comes again a beat later at a share of its damage | Eaten: the effects you have run longer | – | Barrel: repeats each hit a beat later at a share of damage | Mattress: a night's rest heals more |
| **Lag (Echo mirror)** | Head, blade, tip: each swing lands a few seconds after it is struck | Plate, studs, suit modules: delays part of each hit over the next few seconds | Hammer and press heads: each stroke lands one stroke late; a stroke held too long is lost | Delays part of each hit over the next few seconds | Eaten: the effects you have run shorter | – | Barrel: each shot's blow lands late | Mattress: a night's rest heals in parts, a second apart |
| **Anchor** | Head, tip: a thrown weapon plants the target | Plate, lining, studs, suit modules: ender pearls, chorus fruit and fishing hooks cannot move you | – | Ender pearls, chorus fruit and fishing hooks cannot move you | – | – | Receiver: a hit plants the target for a short time | Frame: a placed bed is slow to break |
| **Recall (Anchor mirror)** | Head, tip: a magnetic head pulls the weapon back to the thrower | Plate, lining, studs, suit modules: sneak-use snaps you back to where you stood a few seconds ago | Seated heads: the head goes to whoever breaks the machine, or the nearest player when it is blown up | Sneak-use snaps you back to where you stood a few seconds ago | – | – | Receiver: a magnetic receiver sometimes puts the spent round back in the magazine | Frame: a placed bed goes to your inventory when you break it |
| **Mark** | Head, blade, tip: marks the target; the next blow on it from anyone does extra | Plate, lining, studs, suit modules: whoever strikes you glows, and the next blow on them does extra | Cutting Head, Flywheel Disc, Pistons, Wheel Rim: marks hostile mobs within a few blocks | Whoever strikes you glows, and the next blow on them does extra | Eaten: hostile creatures near glow | – | Sight, lit reticle: marks the target | Mattress, frame: marks hostile mobs near a placed bed |
| **Decoy (Mark mirror)** | Head, blade, tip: each blow marks you: you glow, take more from the next blow, and hostile mobs nearby turn on you | Plate, lining, studs, suit modules: hostile mobs nearby turn on you (brittle) | Cutting Head, Flywheel Disc, Pistons, Wheel Rim: hostile mobs nearby are drawn to the machine | Hostile mobs nearby turn on you (brittle) | Eaten: hostile creatures near turn on you | – | Sight, lit reticle: each shot marks you, as a blow does | Mattress, frame: hostile mobs are drawn to a placed bed |
| **Pack** | Head, blade, tip: hits harder for each ally nearby | Turns away more of a hit for each ally nearby | Hammer and press heads: a stroke hits harder for each other attuned machine within a few blocks | Turns away more of a hit for each ally nearby | Eaten: players near you are fed too | – | Sight, lit reticle: hits harder for each ally nearby | Mattress: a night's rest heals more for each ally near the bed (team, tamed by you, or a village guardian) |
| **Lone (Pack mirror)** | Head, blade, tip: hits harder when no ally is near | Turns away more of a hit when no ally is near | Hammer and press heads: a stroke hits harder when no other attuned machine stands near | Turns away more of a hit when no ally is near | Eaten with no other player near: fills more food points | – | Sight, lit reticle: hits harder when no ally is near | Mattress: heals more when no ally is near |
| **Wager** | Head, blade, tip: flips a coin on each blow: double damage, or it heals the target | Plate, studs, suit modules: flips a coin on each hit you take: double damage, or none | Hammer and press heads: each stroke is double or does nothing | Flips a coin on each hit you take: double damage, or none | Eaten: fills more food points half the time | – | Trigger: each shot is double damage or heals the target | Mattress: a night's rest heals double or nothing |
| **Hedge (Wager mirror)** | Head, blade, tip: each blow does a little more damage, every time | Plate, studs, suit modules: every hit you take does a little less | Hammer and press heads: each stroke does a little more | Every hit you take does a little less | Eaten: feeds a little extra, every time | – | Trigger: each shot does a little more damage, every time | Mattress: a night's rest heals a little more, every time |
| **Felling** | Head: a log it cuts brings down the logs joined to it, each costing a point of wear | – | Cutter head, wheel, bit: the same | – | – | – | – | – |
| **Prune (Felling mirror)** | Head: a log it cuts comes down alone, and the cut costs no wear | – | Cutter head, wheel, bit: cuts less and loads the machine less | – | – | – | – | – |
| **Forget** | Head, blade, tip: what it kills and the ore it breaks drop less experience | Plate, lining, studs, suit modules: every experience orb you pick up is worth less | – | Every experience orb you pick up is worth less | – | – | – | – |
| **Lore (Forget mirror)** | Head, blade, tip: what it kills and the ore it breaks drop more experience, up to double | Plate, lining, studs, suit modules: adds a share to every experience orb you pick up | – | Adds a share to every experience orb you pick up | – | – | – | – |
| **Spill** | Handle, grip, binding, pommel: experience orbs you pick up while holding it are worth more | Plate, lining, suit modules: experience orbs you pick up are worth more | Housing, Case, Volute, Engine Block, vessel, boiler and tank shells: experience orbs drifting near are worth more | Experience orbs you pick up are worth more | – | – | – | – |
| **Reservoir (Spill mirror)** | Handle, grip, binding, pommel: [holds experience](#reservoir) | Plate, lining, suit modules: holds experience | Housing, Case, Volute, Engine Block, vessel, boiler and tank shells: holds experience; draws in orbs drifting near, Tithe fills it first, Mend draws on it before any player | Holds experience | Held: stores experience | Vial: holds more experience. Charge casing: stores experience | Grip, stock: holds experience | Mattress: a placed bed holds experience |
| **Chromatic** | Head, blade, tip, handle, grip: the part's name cycles through colors | Plate, lining, studs: the name cycles through colors | – | – | – | – | Barrel: the name cycles through colors | – |

Some effects need the material to be right: **Heat** on a handle is only as hot as the material burns, and **Scatter** and **Lode**, and their needle when it seeks magnetic blocks, die when the part is heated past its Curie point.

### The dowsing needle

A Scatter or Lode **tip** held in the main hand is a dowsing needle. It shows an arrow in the action bar, relative to where you face, toward (Lode) or away from (Scatter) the nearest block that has what the tip's own material is strongest in. A material is measured against iron for magnetism (**magnetic**), copper for conductivity (**conductive**) and lead for density (**dense**); a material that burns seeks **flammable** blocks. A tip with none of these shows nothing. A magnetic needle goes dead once the tip is heated past its Curie point. The needle reads nothing but direction. The tip still throws or draws a kill's drops.

A drill bit and a machine's frame, bearing and shafts carry the needle too, in the machine's [Jade](Mod_Jade.md) tooltip, in compass words. A crystal with the [Dowse reach](Mod_Occultism.md) perk reaches further.

### Reservoir

A **Reservoir** attunement holds experience points, 60 per level of the effect, at a level set by the part's material. Sneak-use in the air moves up to 20 points from whoever stands at the higher level to whoever stands at the lower, and a Creative XP source fills it up to the source's level. Seated in a Crystal Holder it joins the [XP network](Experience.md).

## Parts that take effects like another part

Every shaped part of every modular tool, weapon, machine, instrument and suit takes each effect the way its nearest relative among the parts above does. Fuses, primers, spark plugs, respirator filters and raw stock parts are consumables or plain stock and take none.

- **Tip-like:** bits (drill bit, hand drill, lathe bit, pry bar, screwdriver), a note block's noisemakers and a spoon's bowl.
- **Head-like:** abrasive wheels, rolls, wire dies and welding dies.
- **Plate-like:** a glove's body. Its metacarpal acts like reinforcing bands.
- **Shell-like:** a crucible shell (like a vessel shell), a caster tank (like a tank shell), a respirator face piece (like a shell) and a piston cylinder (like a cylinder).
- **Crankshaft-like:** a piston rod and a caster drive.
- **Winding-like:** a heating coil element, a linear motor winding, thermocouple wire, a thermoelectric leg, a resonator electrode and a robot radio.
- **Casing-like:** the suit module roles (like the module casing), a jet nozzle, a robot head and a burner nozzle.
- **Frame-like:** a robot chassis, a lattice frame and a tray deck.
- **Housing-like:** a robot loader, a note body, and a vacuum tube plate.
- **Gearbox-case-like:** a robot drive.
- **Sight-like:** a robot sensor.
- **Core-like:** a lattice body.
- **Optics:** telescope lenses act like a beam lens and its body tube like a tube.
- **Compressor-rotor-like:** a jet compressor. A centrifuge rotor acts like a flywheel disc.
- **Lamp-filament-like:** a vacuum tube cathode and grid, a resonator crystal and a caster pilot. The tube envelope acts like jar glass.
- **Muzzle-brake-like:** a caster nozzle. A caster valve acts like a lock.

## On a machine

A machine's parts are attuned at the table like a tool's, and a built machine's tooltip lists them. Each part has a place in the machine: a **working face** (what does the work: a head, rotor, impeller, winding), a **housing** (shells, cases, linings) or a **mount** (frames, bearings, shafts). The effect list at the table offers an effect on a part only where the machine does something with it, and each of its rows shows which parts take it. Heads named in the machine column are the heads seated in a [Mechanical Hammer](Mechanical_Hammer.md), [Mechanical Press](Mechanical_Press.md), [Power Cutter](Power_Cutter.md) (a cutting head) or [Pivot Mast](Pivot_Mast.md).

### Wear and repair

- **Ward** slows the wear that misuse causes, on every part named on the machine's page. About 1 in (levels + 1) of the wear gets through: one level halves it, two levels leave a third. It turns away the wear of a [Pressure Vessel](Pressure_Vessel.md), [Boiler](Boiler.md) or [Gas Tank](Gas_Tank.md) held past its danger line, of a [Pump](Pump.md) running dry or against a closed line, of a [Water Wheel](Water_Wheel.md) held still in flowing water, of a [Flywheel](Flywheel.md) past its rim speed, of a [Transmission](Transmission.md) shifted at speed, of a [Propeller](Propeller.md) past its blade-tip limit, of a [Conveyor Belt](Conveyor_Belt.md) carrying hot cargo, of a Mechanical Hammer or Mechanical Press stroke that achieves nothing, and the overload, knock, surge and thermal-shock wear of a [Dynamotor](Dynamotor.md), [Battery](Battery.md), [Engine](Engine.md), [Gas Compressor](Gas_Compressor.md), [Heat Exchanger](Heat_Exchanger.md), [Electromagnet](Electromagnet.md) and [Lamp](Lamp.md).
- On hammer and press heads and the parts of a motor, dynamo, battery or engine, **Ward** also turns away some of each use's wear.
- Each step of **Mend** costs 1 experience point, about every 2 seconds, paid from a reservoir. With none, the machine stays worn.
- A worn pressure vessel, boiler or gas tank shell bursts at a lower pressure: a shell worn to its floor lets go at 60% of its rated pressure. Shell wear only accrues above the danger line.

### Paying for attunements

Mend, Bait, Spook, Bloom, Reap, Ring, Bane and Heat on a crucible wall cost experience, drawn from a reservoir: first a **Reservoir** attunement on the machine itself, then any [XP wire, Crystal Holder or Crystal Bank run](Experience.md#drawing-from-a-run) touching the machine. Each effect needs the run to stand at a minimum level, shown here by effect:

| Effect | Run level |
| --- | --- |
| Mend | 5 |
| Bait, Spook, Bloom, Reap, Ring, Bane | 10 |
| Heat (Crucible Shell) | 15 |

Below that level, or with the run empty, the attunement is quiet and nothing is lost. A draw shows as a soft green glyph particle and a chime. Jade on the machine reads *Attunement drawing*, *Attunement quiet: no experience reaches it* or *Attunement quiet: the run stands too low*. Effects that only change a machine's figures cost nothing.

An attuned machine on a moving [vehicle](Vehicles.md) body (an engine, a propeller and the like) works the same way: it draws from a Crystal Holder, Crystal Bank or XP wire riding on that vehicle, and the effects that act on the world (Bait, Spook, Bloom, Reap, Ring, Bane, wall Heat) act where the vehicle is.

### Around the machine

Effects that act on the world near a machine do so every 2 seconds or so. A machine that wears acts only while it runs; Mend, Reservoir, Charge and Drain work either way.

## On a pack

A worn [Backpack](Backpack.md) reads attunements like armor, on its **shell**, **hard liner**, **strap**, **frame**, **hip belt** and **quick-release buckle**. Every effect that reads what you wear counts the pack too.

## On a pendant, circlet or mask

A worn [pendant](Accessories.md#pendant) takes attunements on its **stone**, a [circlet](Accessories.md#circlet) on its **stone** and a [mask](Accessories.md#mask) on its **shell**. They read the armor effects: the stone of a pendant acts as a lining or plate, and the stone of a circlet and the shell of a mask act as a helmet's face piece. Every armor effect that works on those parts works on them too, except Heat, Edge and Cling. Each effect acts at **half its level**, rounded up, so a single level still acts. A jewel whose material is [null](Materials.md#null-materials) for an element wards that element's spells at half the share of a piece of armor. Gleam and Shade on a pendant stone, a circlet stone or a mask shell, and Rile and Lull on a pendant stone, act on you as on a lining. Every effect that reads what you wear counts the jewels: oxygen seals, written wards, Mend and the meal and bed effects that read your gear.

## On a ring or bangle

A worn [ring](Accessories.md#ring) takes attunements on its **stone**, and a [bangle](Accessories.md#bangle) on its **inlay**. Most attunements, on either side, grant a **cast** while the curio is worn: the ring an aimed cast, fired at the creature or block you look at, the bangle a burst round you. [Ring and bangle casts](Accessories.md#ring-and-bangle-casts) lists what each does. If the stone holds several attunements, only the highest level one grants a cast. The cast goes in one of the five cast slots, fires from the cast keys and the radial like any technique, and is listed in the Worn gear panel of the [skill screen](Skills.md#the-skill-screen) while the curio is worn.

A cast costs experience: the stone's own experience store pays first if its material has one, then yours. A higher level and a bigger stone cost more. Each cast also wears the curio, less on a wider band. Each **overload** flaw on the stone adds one point of wear per cast, and with three or more a burst also hurts you. Nothing is paid when the effect finds nothing to act on.

After a cast the technique rearms after a cooldown that grows with its cost. Several worn curios granting the same cast are charges: each use spends one, and the cooldown starts when the last is spent. A partly spent pool refills after 30 seconds unused. The cast HUD and the radial show the pooled charges as xN.

## On spectacles

A worn pair of [spectacles](Accessories.md#spectacles) takes attunements on its **stone**. An attunement with a cast grants the ring's aimed cast as a held cast: [Spectacles](Accessories.md#spectacles) describes charging and channeling. Cost, wear, cooldown and charges are those of [a ring or bangle](#on-a-ring-or-bangle).

## On a food container

A dish, soup, pie, bread, skewer or wrap takes an attunement on its container. It acts on the food inside, and most effects act when the food is eaten.

## On a vial or charge casing

The vial is an [XP Container](Experience.md) vial. The charge casing is the casing round a [Demolition Charge](Demolition_Charge.md).

## On a gun

Every bullet that hits carries the attunements of the gun's parts, in the part's role. The second barrel acts as the barrel does. See [Guns](Guns.md#handling) for the strain an Impulse grip changes: it throws you up and down as well as sideways, so firing straight down launches you up.

## On a bed

A [Bed](Bed.md) takes effects on its **mattress** and its **frame**. A placed bed and a bedroll both read them when you wake. Some also act on the surroundings of a placed bed, as a machine's do (see [Around the machine](#around-the-machine)).

## On a suit module

A suit module's parts, its **casing**, **plating** and **wiring** among them, take the armor effects, read while the piece that carries the module is worn. The module's casing and the [Exosuit](Exosuit.md) it sits in count with your armor for every effect that reads what you wear.

## Worn Mend

Mend on any worn piece is paid first by that piece's own Reservoir, then by a Reservoir attunement on any other piece you wear (a suit's XP reservoir, for one), then by your own experience.

## Twists

A word written with a **twist** acts only while a condition holds. A twist is picked in the two small sockets to the right of the picked word, **Momentum** (first letter M) and **Stance** (first letter S); clicking a socket sets the twist and clicking it again takes it off. Writing a twist costs no rite, ink or experience beyond the word, and it loads the part like one more level of the word.

- **Momentum twist:** the word does nothing at rest and grows the further you run in a straight line, acting at double its level after 16 blocks.
- **Stance twist:** the word does nothing while you move and grows the longer you stand still, acting at double its level after 10 seconds.

Heat, Cold, Gleam, Shade, Rile and Lull take twists, and only on held or worn parts: a socket is dim on a machine, bed, food container or cast, on a part nobody holds or wears, and on a word that takes none, and its tooltip says which. The Momentum and Stance twists are separate from the Momentum and Stance words in the table above. Writing the word again replaces its twist, removing the word removes the twist, and an Extraction tome gives back the word's rite only. The item's tooltip shows the twist after the word.

## Attunements on parts

Attunements live on the **part**. Set an attuned part into a tool and it carries across. **Reheating a part past its attuning point erases its attunements**, so keep the part out of a furnace, crucible or Hearth once it is attuned. A finished tool heated past a part's attuning point loses that part's attunements the same way, judged against each part's own material.

Vanilla enchanted tools that convert into modular gear have their enchantments turned into attunements on the best-fitting parts (Fire Aspect on the blade) that hold level 1 within capacity. Each is written at the vanilla level, up to 5, lowered to fit within capacity; one that no part can hold is left off. An enchantment that would hurt the holder is not placed on a handle, grip or other part the holder grips. The vanilla enchantments are removed.

## Rites

A **Rite** names one attunement and carries a quality: **guessed**, **rough**, **fair**, **clean** or **exact**. Keep it in a **chiseled bookshelf** standing where a bookshelf would go around the table (the vanilla ring, two blocks out, with the gap between left clear). A shelved rite makes its attunement available at that table, and stays on the shelf.

The rite's quality sets the highest level you can write:

| Quality | Highest level |
| --- | --- |
| Guessed | 1 |
| Rough | 2 |
| Fair | 3 |
| Clean | 4 |
| Exact | 5 |

The word's grade can still lower the result (see [The result](#the-result)). The four starter effects (Edge, Ward, Yield and Free) work at level 1 with no rite.

Any block that gives vanilla enchanting power around the table counts, as in vanilla, up to 15. That power takes up to 40% off the 30 experience points and widens how far the written word may miss by up to 50%.

Ways to get a rite:

- **Research it.** At the [Research Table](Research_Table.md#attunements), the Rites tab lists the effects, and any can be researched again and again; the [elemental wards](Research_Table.md#elemental-wards) come from Ward's entry. Give it an offering, an optional reagent potion and a [Blank Rite](Research_Table.md#blank-rite); the grade of the purify game becomes the rite's quality.
- **Buy one.** A cleric sells a rite a day (see [Villagers](Villagers.md#goods)).
- **Find an enchanted book.** A vanilla enchanted book found anywhere converts to one rite, of the rarest effect by vanilla rarity (ties by highest level), at middling quality. Which enchantment gives which effect:

| Enchantment | Effect |
|---|---|
| Sharpness | Edge |
| Smite, Bane of Arthropods | Bane |
| Fortune, Looting | Yield |
| Protection, Projectile Protection, Blast Protection, Fire Protection, Feather Falling, Unbreaking | Ward |
| Mending | Mend |
| Fire Aspect, Flame | Heat |
| Knockback, Punch, Thorns | Impulse |
| Loyalty | Recall (Anchor's mirror) |
| Lure, Luck of the Sea | Bait |
| Depth Strider, Riptide | Tide |
| Sweeping Edge, Efficiency | Momentum |
| Power, Impaling | Charge |
| Infinity | Reservoir (Spill's mirror) |
| Channeling | Conduct |
| Silk Touch | Intact (Yield's mirror) |

In Creative, the Knowledge tab holds an exact rite for every attunement.
