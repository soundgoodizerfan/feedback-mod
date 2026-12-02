# Enchanting Table

## What vanilla does

You put an item and some lapis lazuli in the table, spend experience levels and pick one of three offered enchantments. The offers are random, set by the level you spend and a hidden roll, and bookshelves around the table raise them. The enchantment sits on the whole item.

## What Feedback does

Feedback **replaces** the Enchanting Table with its own. It is crafted the same way (a Book, two Diamonds and four Obsidian) and looks the same, with the same low shape (three quarters of a block high). The vanilla table has no recipe. Any vanilla table that appears in the world, in a village or a generated structure or placed by command, turns into Feedback's at once.

You choose the effect and write it yourself. Bookshelves around the table lower the cost and widen the margin for error, and a chiseled bookshelf among them holds a **rite** (see [Rites](#rites)). An enchantment is called an **attunement**: a coupling laid onto a single **part**, a pickaxe head, a handle, a chestplate's plate, by writing its name into the part with a pen of light. What it does depends on **which part it sits in** and **what the part is made of**. Some pairings harm you: Heat on a sword blade sets what you hit alight, but on a handle it sets *you* alight.

## The screen

Put one part in the slot: a shaped part, or raw stock that some tool takes as a part (a rod, a grip, a bone). Any part can be attuned, hot or cold. A part you have just heated in a [furnace](Furnaces.md) or the [Hearth](Hearth.md) and carried over costs less experience, but it cools while you write and the window closes; a cold part costs full price and takes as long as it needs.

Pick an effect from the list on the left; an effect with no rite shelved at the table shows as **???**, except the four starters (Edge, Ward, Yield and Hold), which work at level 1 without one. Each row shows what the effect does on the part's role in its tooltip; a dimmed row does nothing on this part or finds no room on it, and a gold pip marks an effect the part already has. Each row's tooltip also names the [element](#elements-and-capacity) it loads.

Seven narrow **columns** show the seated part's [capacity](#elements-and-capacity), one per element, in the order Ember, Brine, Loam, Zephyr, Fulgur, Anima, Umbra. Each has a written-side bar over a mirror-side bar, filled by how much of the capacity is used and red when the load is past it. The picked effect's column is outlined. Hover a column to read *used* and *held* for both sides.

Then press **Begin**. Attuning costs **30 experience points** for a cold part (about three levels from the start), and down to 12 for a part at its attuning point or hotter, spent whatever the result. The room around the table (see [Rites](#rites)) takes up to 40% off. A Creative XP source touching the table pays instead, and Creative players pay nothing. The part stays on the table's pad when you close the screen, cooling on its own while it sits, and drops when the table is broken. Take it out of the slot to carry it away.

Some effects name a potion as a reagent (their tooltip says which: Heat takes a potion of fire, Ward a potion of resistance). A bottle of that potion in your inventory is burned with the session, whatever the result, and the empty bottle returns. A fresh potion saves up to half of the experience cost; a faded one saves less.

Four lamps under the pad say what stands between you and Begin: a part seated, whether the part is hot (lit: cheaper but timed; dark: full price, no rush), an effect picked with room for its element and a rite shelved for it (the four starters need none), and experience to pay (from an [XP run](Experience.md#drawing-from-a-run) touching the table if it stands high enough, else from you). Hover a lamp to read what it means.

A line on the screen reads **Cost -N%**, the discount the room gives. With a known effect picked it adds **Best +x / -y**: the highest level you can get on the written side and on the mirror side, limited by the shelved rite and by what the seated part takes. An effect with no mirror shows one figure.

On the right of the screen is the **pad**, with the part's heat beside it.

- **The pad:** the effect's name is written in the table's script, the same alphabet vanilla's enchanting table floats over its book. One letter shows at a time as a constellation of glowing stars. Hold the left mouse button over the pad and drag the pen through the stars to light them; lift the pen for a moment and the letter is finished, shrinks into the margin (gold when it was written well) and the next letter appears. The pen trails the mouse, and the part's material decides how: a stiff stock drags and rounds corners, a hard stock only marks under a firm, fast hand, and a forgiving stock lets a stroke stray and still count. A bar of **ink** at the pad's edge runs down as the pen marks, and with none left the pen marks nothing. Effects with a mirror show a **Flip** box: tick it to write the word reversed. The result lands as a stamp, and the written word stays until the next Begin.
- **Heat:** a hot part cools while you write, about 30 Tu a second. The gold stretch is its **attuning window**. The pen only marks while the part is inside it. Above it nothing happens yet; below it (the lock) the part locks and the result is judged as it stands. Press **Commit** to stop early. A session lasts at most 20 seconds.

### How the pen answers

Each material has its own attuning point, lock, coercive field, loop width and lag, so iron and gold write differently. The lag is the pen's inertia. The coercive field is how fast the pen must move to leave a mark. The loop width is how far from a star a mark still counts. There is always a little tremor in the pen, and more of it while the part is hotter. A letter is graded on how many of its stars the marks reach and how much of the ink went near a star, so scribbling over the whole pad lights every star but spoils the letter.

### Hot or cold

A cold part is held: the window stays open, the pen is steady, and it costs the full 30. A hot part is cheaper, but it cools as you write; the hotter it starts, the cheaper it is, and the more the pen shakes at the hot end. When it cools to its lock the session ends and the word is judged as far as you got. Reheating an attuned part past its attuning point erases what you wrote.

## The result

The written word is graded on how well it matches the effect's name, letter by letter. Each effect has a **band** (how far from a perfect word still counts; narrower is stronger). The room around the table widens the band by up to 50%.

| How the word reads | Result |
| --- | --- |
| Within half a band of perfect | the highest level the rite allows, no flaw |
| Within the band | one level lower |
| Past the band, within one and a half bands | two levels lower, **one flaw** |
| Past that, within two bands | two levels lower, **two flaws** |
| Further, or the pen marked nothing | **nothing**. The part survives, and the experience is spent. |

Flaws make a part weaker, as with [forging](Hammer.md). Some effects also add a flaw per level, or take one away, as part of what they do. The level is then lowered if the part has no [room](#writing-past-capacity) for it.

A word written **reversed** (Flip) that fits better than the normal one is judged as the mirror and gives the effect's **mirror**: the same coupling reversed (Bane's mirror is Kin, attraction to the undead). An effect with no mirror takes nothing there.

A successful inscription flares the book with a warm flash, thumps the panel and rings a rising chime that climbs with the level taken.

## Elements and capacity

Every effect belongs to one of seven **elements**. The effect itself is the **written side** of its element and its mirror is the **mirror side**.

| Element | Effects |
| --- | --- |
| Ember | Heat, Gleam |
| Brine | Tide, Cling |
| Loam | Edge, Hold, Ward |
| Zephyr | Impulse, Momentum, Spring, Ring |
| Fulgur | Charge, Grudge, Conduct, Piezo, Lode |
| Anima | Mend, Bane, Hunger, Bloom, Bait, Yield, Reservoir |
| Umbra | Echo, Recall, Mark, Pack, Wager, the four Dowse effects |

A part's material holds a **capacity** for each element on each side ([capacities](Materials.md#attunement-capacity)). Each level of an effect puts a **load of 10** on its side. A part takes as many effects as its capacities carry. Attuning an effect the part already has, on either side, replaces it.

The highest level you can write comes from the rite (see [Rites](#rites)), up to 5.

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
| Umbra | is a crystal, or less well a glass |

- A leak comes only from what is written on a part; leaked effects do not leak onward.
- It counts only where the effect does something on the receiving part.
- Written and leaked levels of an effect add up, opposite sides subtracting, to at most 5.
- A leaked level loads the receiving part like a written one, so it can cancel against the opposite side or push the part past capacity.
- Dishes do not leak. A suit module fitted in a suit piece leaks within itself only.

Raw stock, a cutter head and a loose part have nothing to leak into.

### Reading capacities

A shaped part, a cutter head or attuned stock lists in its tooltip each element side it holds **30** or more of, or has loaded, as in *Ember 70* and *Ember (mirror) 40*. Hold `Shift` for all fourteen. A finished item lists its written effects at the level they act at, then each leak as *Leaked from <part>: <effect> <level>*.

## Effects

Each effect does something different on a different **role** (the part's place in the tool), and a role an effect has no entry for does nothing. The tooltip on a finished tool names what each effect does in its role. The **+** side is the first landing; the **mirror** is the same coupling reversed.

| Effect | + side | Mirror |
| --- | --- | --- |
| **Heat** | head or blade: sets what it strikes alight. Handle: burns *you*, as hot as the material burns. Plate: sets whoever hits you alight | **Cold**: head or blade stacks freezing on the target; lining turns fire damage away |
| **Edge** | head or blade: cuts deeper (brittle). On the head of a [Mechanical Hammer](Mechanical_Hammer.md) or [Mechanical Press](Mechanical_Press.md): a harder blow | **Spread**: head or blade turns damage into stagger; plate deflects projectiles |
| **Ward** | plate resists fracture; elsewhere, and on hammer and press heads and the parts of a motor, dynamo, battery or engine, turns away some of each use's wear | none |
| **Bane** | cuts deeper into undead and arthropods; on armor blunts their blows | **Kin**: undead struck lose interest, but hit harder; armor hides you from them |
| **Hold** | handle clamps to the hand, so it can't be dropped | **Free**: lining makes crouching less slow; handle may slip but gives under force |
| **Impulse** | head throws targets back; handle recoils on you; plate returns part of each blow | **Pull**: head draws targets in; plate soaks explosions and falls |
| **Momentum** | hits harder the longer you ran first; legs run faster the longer you run | **Stance**: hits harder the longer you stood still; armor takes less damage |
| **Pack** | hits harder, and armor turns away more, for each ally nearby | **Lone**: the same when no ally is near |
| **Mark** | marks the target; the next blow from anyone does extra | **Decoy**: armor draws hostile mobs onto you (brittle) |
| **Mend** | repairs itself, paid for in your experience | **Tithe**: pays out experience on kills, wearing a little per kill |
| **Yield** | more from what it breaks or kills; armor adds to experience orbs | **Intact**: breaks blocks out whole |
| **Hunger** | restores food on a kill, costs hunger per blow; armor cuts hunger burn | **Famine**: drains food from a player hit, weakens a mob |
| **Echo** | repeats each blow a beat later at a share of damage | **Lag**: each swing lands a few seconds after it is struck; armor delays part of each hit |
| **Charge** | blows build charge, released on a sneak-use blow; too much arcs through you unless the handle insulates | **Drain**: handle bleeds charge, so it does not arc through you |
| **Grudge** | damage you take is stored as charge | **Calm**: it bleeds charge away |
| **Reservoir** | holds experience points: 60 per level of the effect, at a level set by the part's material (sneak-use in the air moves up to 20 points from whoever stands at the higher level to whoever stands at the lower; a Creative XP source fills it up to the source's level; seated in a Crystal Holder it joins the [XP network](Experience.md)) | none |
| **Bloom** | a swing at the ground grows crops and grass; boots do it as you walk | **Reap**: harvests and replants ripe crops |
| **Tide** | head puts out fire and hurts blazes; boots cool lava to obsidian | **Slip**: lining seals out water; plate cuts wading drag; head works under water |
| **Conduct** | head draws lightning in a storm and calls a bolt on what it hits | **Ground**: plate sheds lightning's damage and fire |
| **Lode** | head sends a kill's drops flying to you; armor pulls loose items to you (dead above the Curie point) | **Scatter**: head flings a kill's drops away; armor turns aside metal-tipped arrows |
| **Piezo** | strikes charge a Leyden jar by hand, up to a fifth of what it holds; plate arcs a hit onto the attacker, at a band that rises with the hit | **Gauge**: tells you how hard each blow landed; plate turns away tool wear |
| **Spring** | limbs and prod store more draw energy; boots launch you on a jump | **Snap**: the string lets go sooner |
| **Recall** | a magnetic head pulls the weapon back to the thrower; armor snaps you back a few seconds | **Anchor**: a thrown weapon plants the target |
| **Cling** | a blow sticks to the target and slows it; boots stop a slide | **Glaze**: a blow knocks further; boots let you skate faster |
| **Gleam** | carries a light that moves with you | **Murk**: distant hostile mobs don't target you in low light |
| **Ring** | a blow rings, so sculk and hostile mobs notice it | **Hush**: no vibration for sculk to feel |
| **Bait** | draws passive animals toward you | **Spook**: animals and weak hostiles keep away |
| **Wager** | flips a coin on each blow: double damage, or it heals the target; armor flips on each hit you take | none |
| **Dowse** | a needle orbits the crosshair and points toward the nearest magnetic, dense, conductive or flammable block (four separate effects), in eighths relative to where you face; *"Right over it"* when you stand directly over or under it | **Shun**: it leans away |
| **Lore** | head, blade or tip: what it kills and the ore it breaks drop more experience, up to double | none |
| **Fury** | head, blade, tip, and a machine's cutter head, wheel or bit: each blow lands harder and costs the holder a little health, stopping at the last point; on a machine it cuts deeper and loads the machine more | none |
| **Felling** | head, and a machine's cutter head, wheel or bit: a log it cuts brings down the logs joined to it, each costing a point of wear | none |
| **Chromatic** | any part's name cycles through colors; nothing else changes | none |

Some effects need the material to be right: **Heat** on a handle is only as hot as the material burns, **Lode** and the magnetic **Dowse** die when the part is heated past its Curie point, and **Impulse** on a crossbow's stock recoils the shooter. **Impulse** on a gun's grip locks it in the hand against hard recoil and throws the shooter back instead (see [Guns](Guns.md#handling)); every shot also throws the shooter away from where it is aimed, up and down as well as sideways, whether or not it hits, so firing straight down launches you up.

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

A machine's parts are attuned at the table like a tool's, and a built machine's tooltip lists them. Each part has a place in the machine: a **working face** (what does the work: a head, rotor, impeller, winding), a **housing** (shells, cases, linings) or a **mount** (frames, bearings, shafts). The table lists an effect on a part only where the machine does something with it.

### Wear and repair

- **Ward** slows the wear that misuse causes, on every part named on the machine's page. About 1 in (levels + 1) of the wear gets through: one level halves it, two levels leave a third. It turns away the wear of a [Pressure Vessel](Pressure_Vessel.md), [Boiler](Boiler.md) or [Gas Tank](Gas_Tank.md) held past its danger line, of a [Pump](Pump.md) running dry or against a closed line, of a [Water Wheel](Water_Wheel.md) held still in flowing water, of a [Flywheel](Flywheel.md) past its rim speed, of a [Transmission](Transmission.md) shifted at speed, of a [Propeller](Propeller.md) past its blade-tip limit, of a [Conveyor Belt](Conveyor_Belt.md) carrying hot cargo, of a [Mechanical Hammer](Mechanical_Hammer.md) or [Mechanical Press](Mechanical_Press.md) stroke that achieves nothing, and the overload, knock, surge and thermal-shock wear of a [Dynamotor](Dynamotor.md), [Battery](Battery.md), [Engine](Engine.md), [Gas Compressor](Gas_Compressor.md), [Heat Exchanger](Heat_Exchanger.md), [Electromagnet](Electromagnet.md) and [Lamp](Lamp.md).
- **Mend** closes a machine's wear on any part Ward takes. Each step costs 1 experience point, about every 2 seconds, paid from a reservoir (see [Paying for attunements](#paying-for-attunements)). With none, the machine stays worn.
- **Tithe** (Mend's mirror) on a vessel, boiler or tank shell or its reinforcing bands pays out experience orbs for the wear the shell takes.
- A worn pressure vessel, boiler or gas tank shell bursts at a lower pressure: a shell worn to its floor lets go at 60% of its rated pressure. Shell wear only accrues above the danger line.
- **Slip** (Hold's mirror) on a frame turns some misuse wear into slipping, at the price of torque.

### Working parts

| Effect | In a machine | Parts |
| --- | --- | --- |
| **Edge** | The face moves more per turn and takes more to turn; a saw or plasma head cuts faster; a hammer or press head hits 25% harder per level | Pump Impeller, Compressor Rotor, Cutting Head, hammer and press heads |
| **Spread** | The same reversed: less per turn, less to turn, a gentler stroke, a slower cut | the same parts |
| **Heat** | The face runs hotter and loses more of its power as heat; on a [Crucible](Crucible.md#wall-heat) wall it heats the pot for experience | Compressor Rotor, Core, Machine Winding, Crucible Shell |
| **Cold** | The face runs colder and loses less as heat; a lagging or housing sheds less of its heat | the same, plus Lagging and Housing |
| **Charge** | A battery, jar or galvanic cell holds more charge | Plates, Case, Foil, Jar Glass, Outer Sleeve, Cell Anode |
| **Conduct** | A winding loses less to resistance; a jar's foil carries a harder discharge | Machine Winding, Foil |
| **Impulse** | A nozzle or water wheel pushes harder: more thrust, more push from the flow | Thruster Nozzle, Wheel Rim |
| **Pull** | A pump lifts higher; on a vessel, boiler or tank shell a burst blows less hard | Pump Impeller; Vessel Shell, Boiler Shell, Tank Shell, Reinforcing Bands |
| **Momentum** | A flywheel or water wheel carries more momentum | Flywheel Disc, Crank Flywheel, Wheel Rim |
| **Stance** | A flywheel's rim holds to a higher speed before it lets go | Flywheel Disc |
| **Hold** | A flywheel bearing holds its rim to a higher speed; a frame carries more torque | Flywheel Bearing, Frame |
| **Cling** | A belt's cleat grips cargo harder | Cleat |
| **Glaze** | A flywheel drags less in the air and on its bearings | Flywheel Disc |
| **Tide** | A compressor rotor runs cooler | Compressor Rotor |
| **Slip** | A pump drives through liquid with less load; a jar leaks less charge | Pump Impeller; Jar Glass, Outer Sleeve |
| **Gleam** | A lamp filament gives its light on less current | Lamp Filament |
| **Murk** | The filament runs cooler and burns out later | Lamp Filament |
| **Lode** | An electromagnet's core reaches further | Magnet Core |
| **Scatter** | The core throws the magnetic items it would draw, and reaches further | Magnet Core |
| **Spring** | A thermal store's wall holds more heat | Store Core |
| **Snap** | The wall gives its heat up sooner | Store Core |
| **Echo** | Each stroke of a hammer or press repeats a beat later at a share of its strength | hammer and press heads |
| **Lag** | Each stroke lands one stroke late; a stroke held too long is lost | the same heads |
| **Wager** | Each stroke is double or does nothing | the same heads |
| **Pack** / **Lone** | A stroke hits harder for each other attuned machine within a few blocks (Pack) or when none stands near (Lone) | the same heads |
| **Piezo** | Each stroke of a seated head, and each knock beat of an engine, charges a Leyden jar or battery beside the machine a little | the same heads, Pistons |
| **Gauge** | Tells whoever stands near, in words, how hard each stroke landed | the same heads, Pistons |
| **Yield** | With Yield, a pivot mast head doubles the loot of the blocks it breaks; with Intact, it breaks them out whole | [Pivot Mast](Pivot_Mast.md) head |
| **Recall** | A seated head goes to whoever breaks the machine, or the nearest player when it is blown up | hammer, press and mast heads |
| **Hunger** | A working machine feeds the saturation of players within a few blocks | seated heads |
| **Famine** | A working machine takes strength from players within a few blocks and weakens hostile mobs there | seated heads |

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

These act on the world near a running machine, every 2 seconds or so. A machine that wears acts only while it runs; Mend, Reservoir and Grudge work either way.

| Effect | In a machine | Parts |
| --- | --- | --- |
| **Bait** / **Spook** | Animals nearby walk toward the machine (Bait) or keep away (Spook) | Frame, Bearing, Crankshaft, Flywheel Bearing, Crank Arm, Rim Ring |
| **Bloom** / **Reap** | Crops beside the machine take a bone-meal step (Bloom), or ripe ones are harvested and replanted (Reap) | Pump Impeller, Wheel Rim |
| **Bane** | Undead and arthropods within a few blocks are cut | Cutting Head, Flywheel Disc, Pistons, Wheel Rim |
| **Kin** | Undead within a few blocks lose interest | the same parts |
| **Mark** | Hostile mobs within a few blocks are marked | the same parts |
| **Ring** | A vibration every few seconds that sculk and wandering hostile mobs notice | Flywheel Disc, Pistons, Pump Impeller, Compressor Rotor |
| **Hush** | Silences the vibrations made near the machine | the same parts |
| **Dowse** | The machine's Jade tooltip carries the needle, in compass words, toward (or away from, with Shun) the nearest magnetic, dense, conductive or flammable block | Frame, Bearing, Crankshaft, Flywheel Bearing, Crank Arm, Rim Ring |
| **Ground** | A lightning strike within a few blocks of the machine is grounded: no harm, no fire | Housing, Case, Gearbox Case, Outer Sleeve, Yoke |
| **Spring** | Whatever falls onto the machine takes no fall damage and is thrown back up, higher the further it fell | Housing, Case, Volute, Gearbox Case |
| **Reservoir** | Holds experience points: orbs drifting near are drawn in, Tithe fills it first, and Mend draws on it before any player | Housing, Case, Volute, Engine Block, vessel, boiler and tank shells |
| **Grudge** | A blast that would break the housing is taken, with a chance per level, and the damage kept, then given back to the nearest hostile creature within a few blocks | Housing, Case, Volute, Engine Block, the three shells, Gearbox Case, Outer Sleeve |
| **Calm** | The same blast is taken and shed | the same parts |

Heads named here are the heads seated in a Mechanical Hammer, Mechanical Press, [Power Cutter](Power_Cutter.md) (a cutting head) or Pivot Mast. Which effects a given part takes is shown on its row in the effect list at the table.

## On a pack

A worn [Backpack](Backpack.md) reads attunements like armor. Its **shell** takes the plate effects, its **hard liner** the lining effects, and its **strap**, **frame**, **hip belt** and **quick-release buckle** the handle-style effects. Every effect that reads what you wear (Impulse, Bait, Dowse, Gleam and the rest) counts the pack too.

- **Hold** on a mount: **Hold** carries more weight before the pack slows you; **Free** carries less, and the strap wears slower.
- **Ward** on the mounts and liner turns away part of the wear from overload and scorching.
- **Slip** on the shell or liner keeps the pack from soaking in rain or water, even when it is cloth.
- **Tide** on the shell puts out a burning wearer.
- **Bait** and **Spook** on the pack draw animals toward you or keep them away.
- **Bloom** on the pack: walking spills seed and grows crops underfoot every few blocks; **Reap** harvests and replants as you walk.

## On a food container

A dish, soup, pie, bread, skewer or wrap takes an attunement on its container. It acts on the food inside, and most effects act when the food is eaten.

| Effect | + side | Mirror |
| --- | --- | --- |
| **Bane** | keeps pests off, so the food rots slower | **Kin**: draws pests, so it rots faster |
| **Conduct** | cures the food with a field, so it rots slower | none |
| **Gleam** | light kills what grows, so the food rots slower; held, it carries a light | **Murk**: held, dims the light around you |
| **Heat** | a hot container makes the food rot faster; held, it burns you | **Cold**: insulates, so the food rots slower |
| **Tide** | held, puts out fire | **Slip**: seals the lid, so the food rots slower |
| **Hunger** | the meal fills more food points | **Famine**: it fills fewer |
| **Mend** | eaten, repairs the gear you wear | **Tithe**: eaten, pays out experience |
| **Bait** | held, draws animals toward you | **Spook**: held, keeps animals away |
| **Reservoir** | held, stores experience | none |
| **Bloom** | eaten, you regenerate for a while | **Reap**: eaten, you grow hungry for a while |
| **Cling** | eaten, it clings: more saturation | **Glaze**: less saturation |
| **Echo** | eaten, the effects you have run longer | **Lag**: they run shorter |
| **Edge** | eaten, you hit harder for a while | **Spread**: eaten, you take on a padding of absorption |
| **Grudge** | eaten, you dig faster for a while | **Calm**: poison, nausea, weakness and hunger leave you |
| **Lode** | eaten, items lying near are drawn to you | **Scatter**: they are flung away |
| **Mark** | eaten, hostile creatures near glow | **Decoy**: hostile creatures near turn on you |
| **Momentum** | eaten, you run faster for a while | **Stance**: you take less from blows for a while |
| **Pack** | eaten, players near you are fed too | **Lone**: eaten with no other player near, it fills more food points |
| **Piezo** | eaten, a battery or Leyden jar beside you is charged | **Gauge**: eaten, it tells you in words how heavy the meal was (a light, fair or heavy meal) |
| **Ring** | eaten, it rings out and wandering hostiles come to see | none |
| **Spring** | eaten, you jump higher for a while | **Snap**: eaten, it throws you up |
| **Wager** | eaten, it fills more food points half the time | none |
| **Yield** | eaten, it sometimes fills more food points | **Intact**: eaten, the dish sometimes stays in your hand uneaten |
| **Hold** | the food in it rots slower | **Free**: the food in it rots faster |
| **Impulse** | eaten, hostile creatures near you are thrown back | **Pull**: eaten, hostile creatures near you are drawn in |

## On a vial or charge casing

An [XP Container](Experience.md) vial and a Charge Casing take held effects: **Reservoir** stores experience, **Bait** and **Spook** draw animals or keep them away, **Gleam** and **Murk** carry or dim a light, **Tide** puts out fire, and **Heat** burns the hand that holds it.

- **Charge** on a vial holds more experience, like a capacitor's plates around the same store.
- On the casing round a [Demolition Charge](Demolition_Charge.md), **Charge** makes the blast give everything it reaches an electric shock, **Impulse** throws what the blast reaches away from it, **Pull** draws it in, and **Hold** keeps the gas in longer so the blast is stronger.

## On a gun

Every bullet that hits carries the attunements of the gun's parts, in the part's role:

| Part | Effects |
|---|---|
| **Barrel**, second barrel | **Edge** (harder hits; mirror **Spread**), **Bane** (mirror **Kin**), **Heat** (sets the target alight; mirror **Cold**), **Impulse** (knocks the target back; mirror **Pull**), **Yield** (mirror **Intact**), **Hunger** (mirror **Famine**), **Cling** (mirror **Glaze**), **Echo** (mirror **Lag**), **Charge** (each hit that lands fills the gun's charge bar; aiming while sneaking spends it), **Gleam** (held, carries a light; mirror **Murk**), **Gauge** (the mirror of **Piezo**: tells you in words how hard each hit landed) |
| **Sight**, lit reticle | **Mark** (the next hit on the target does more), **Pack** (mirror **Lone**), **Gleam** (held, carries a light; mirror **Murk**) |
| **Trigger** | **Wager**: each shot is double damage or heals the target |
| **Muzzle brake**, suppressor | **Ring** (the shot is heard; mirror **Hush**). The brake also takes **Gleam** (mirror **Murk**) |
| **Receiver** | **Grudge**: damage you take fills the gun's charge bar; mirror **Calm**: it drains the bar |
| **Grip**, stock | the handle effects above (**Impulse**, **Hold**, **Reservoir**, **Heat** burning you) |
| **Stock** | **Grudge** and **Calm** as on the receiver. **Piezo**: butt-striking a Leyden jar with the gun charges it a little. **Dowse** (mirror **Shun**): a needle toward (or away from) the nearest magnetic, dense, conductive or flammable block, one effect per kind. **Hold**: the gun clamps to your hand and cannot be knocked away; mirror **Free**: the gun may slip from your hand when it is struck, and the stock gives under force |
| **Foregrip** | **Hold** and **Free** as on the stock |
| **Bayonet** | **Edge**: the thrust cuts deeper; mirror **Spread**: it does less damage. **Grudge** and **Calm** as on the receiver; **Piezo** as on the stock. **Ward**, **Mend** and **Tithe** as on any part |
| **Seat** of a [Launcher](Launcher.md) | **Spring**: the seat stores more energy for the same size; mirror **Snap**: a spring is cocked in less time |
| **Seat** of an [Electric Gun](Electric_Gun.md) | **Charge**: the seat holds a bigger pulse |
| **Any part** | **Ward** turns away part of the gun's wear (each level leaves one share in levels + 1); **Mend** drinks experience to close the gun's wear; its mirror **Tithe** pays experience per kill and wears the gun |

## On a bed

A [Bed](Bed.md) takes effects on its **mattress** and its **frame**. A placed bed and a bedroll both read them when you wake.

| Effect | Mattress or frame | Mirror |
| --- | --- | --- |
| **Heat** | mattress: the bed keeps more heat in, for more warmth in cold country and frost that thaws sooner | **Cold**: less warmth, but waking puts out fire on you and leaves you fire resistant a while |
| **Edge** | frame: a placed bed cuts the hostile creatures beside it, and the sleeper has less comfort | **Spread**: mattress is softer, so a night's rest heals more |
| **Hold** | frame holds you snug, so a night's rest heals more | **Free**: the frame lets you slide about, so it heals less |
| **Echo** | mattress: a night's rest heals more | **Lag**: mattress: a night's rest heals in parts, a second apart |
| **Wager** | mattress: a night's rest heals double or nothing | none |
| **Yield** | mattress: a night sometimes leaves the bed unworn | none |
| **Hunger** | mattress: you wake with more food points | **Famine**: with fewer |
| **Mend** | mattress: what you wear is repaired while you sleep | **Tithe**: waking drops experience for the wear the night took |
| **Gleam** | mattress: you wake with night vision | **Murk**: mattress: after waking, distant hostile mobs do not target you in low light for a while |
| **Momentum** | mattress: you wake quicker on your feet for a while | **Stance**: you wake with resistance to blows for a while |
| **Tide** | mattress: waking puts out fire on you and leaves you fire resistant a while | none |
| **Piezo** | frame: your weight charges a battery or Leyden jar beside the bed when you wake | none |
| **Lode** | frame: items lying near are drawn to you as you wake | **Scatter**: they are flung away |
| **Impulse** | frame: waking throws you up off the bed | **Pull**: frame: a placed bed draws the hostile creatures beside it in; mattress: it takes a share off the fall of whatever lands on it |
| **Spring** | mattress: whoever lands on the bed takes no fall damage and is thrown back up | none |
| **Ward** | turns away some of the night's wear | none |
| **Charge** | mattress: waking leaves static in the bed, and every Charge tool you carry takes some charge | **Drain**: mattress: waking earths you, and every Charge tool you carry bleeds some charge |
| **Cling** | mattress or frame: a placed bed slows the hostile creatures beside it | **Glaze**: a placed bed throws them off |
| **Pack** | mattress: a night's rest heals more for each ally near the bed (team, tamed by you, or a village guardian) | **Lone**: it heals more when no ally is near |
| **Recall** | frame: a placed bed goes to your inventory when you break it | **Anchor**: frame: a placed bed is slow to break |

The frame also acts on its surroundings like a machine's frame: **Bait** and **Spook**, **Bane** and **Kin**, **Mark**, **Ring** and **Hush**, **Bloom** and **Reap**, **Grudge** and **Calm**, **Ground** and **Dowse** (see [Around the machine](#around-the-machine)). Bait, Bane, Mark, Bloom and Grudge also work from the mattress.

## Worn Mend

Mend on any worn piece is paid first by that piece's own Reservoir, then by a Reservoir attunement on any other piece you wear (a suit's XP reservoir, for one), then by your own experience.

## On a suit module

A suit module's **casing**, **plating** and **wiring** take the armor effects, read while the piece that carries the module is worn: Heat on the plating sets attackers alight, Bane blunts undead and arthropod blows, Pack and Lone turn blows away by allies near or absent, Hunger spares or drains your food, and the rest as listed for armor above. The module's casing and the [Exosuit](Exosuit.md) it sits in count with your armor for every effect that reads what you wear.

## Attunements on parts

Attunements live on the **part**. Set an attuned part into a tool and it carries across. **Reheating a part past its attuning point erases its attunements**, so keep the part out of a furnace, crucible or Hearth once it is attuned. A finished tool heated past a part's attuning point loses that part's attunements the same way, judged against each part's own material.

Vanilla enchanted tools that convert into modular gear have their enchantments turned into attunements on the best-fitting parts (Fire Aspect on the blade) that hold level 1 within capacity. Each is written at the vanilla level, up to 5, lowered to fit within capacity; one that no part can hold is left off. The vanilla enchantments are removed.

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

The word's grade can still lower the result (see [The result](#the-result)). The four starter effects (Edge, Ward, Yield and Hold) work at level 1 with no rite.

Any block that gives vanilla enchanting power around the table counts, as in vanilla, up to 15. That power takes up to 40% off the 30 experience points and widens how far the written word may miss by up to 50%.

Ways to get a rite:

- **Research it.** At the [Research Table](Research_Table.md#attunements), the Rites tab lists every effect, and it can be done again and again. Give it an offering, an optional reagent potion and a [Blank Rite](Research_Table.md#blank-rite); the grade of the purify game becomes the rite's quality.
- **Buy one.** A cleric sells a rite a day (see [Villagers](Villagers.md#goods)).
- **Find an enchanted book.** A vanilla enchanted book found anywhere converts to one rite, of the rarest effect by vanilla rarity (ties by highest level), at middling quality. Which enchantment gives which effect:

| Enchantment | Effect |
|---|---|
| Sharpness | Edge |
| Smite, Bane of Arthropods | Bane |
| Fortune, Looting | Yield |
| Protection, Projectile Protection, Blast Protection, Fire Protection, Feather Falling | Ward |
| Unbreaking | Hold |
| Mending | Mend |
| Fire Aspect, Flame | Heat |
| Knockback, Punch | Impulse |
| Loyalty | Recall |
| Lure, Luck of the Sea | Bait |
| Depth Strider, Riptide | Tide |
| Sweeping Edge, Efficiency | Momentum |
| Power, Impaling | Charge |
| Thorns | Grudge |
| Infinity | Reservoir |
| Channeling | Conduct |
| Silk Touch | Lode |

In Creative, the Knowledge tab holds an exact rite for every attunement.
