# Overview: Thaumaturge Integration

**Optional.** With the **Thaumaturge** mod installed (a Thaumcraft port with aspects and a Thaumometer for scanning), nearly every Feedback item carries Thaumaturge aspects, so you can scan it with the Thaumometer. Amounts differ from item to item. [Modular items and parts](#scanning-modular-items-and-parts) are scanned build by build.

## Blocks and items

These are made at Thaumaturge's **Arcane Workbench** after their Thaumonomicon research. They are craftable and listed in JEI and the creative tabs only with Thaumaturge installed.

- [Aura Sensor](Aura_Sensor.md): reads a chunk's vis and flux.
- [Essentia Adapter](Essentia_Adapter.md): turns essentia into gas.
- [Essentia Vent](Essentia_Vent.md): bleeds a full essentia store.
- [Taint Glaze](Taint_Glaze.md): keeps one machine from flux rust.
- [Vis Coil](Vis_Coil.md): holds primal vis.
- [Vis Tap](Vis_Tap.md): turns vis into current.

Also from Thaumaturge: the [Scrubbing Bed](Scrubbing_Bed.md), which takes flux out of a chunk, [Wand Caps and Rods](Wand_Caps_and_Rods.md) and [Aspect Alloys](Aspect_Alloys.md).

## Vanilla items and replacements

Vanilla items carry the aspects Thaumaturge gives them. A vanilla item whose vanilla recipe Feedback removes scans with the aspects that recipe gives.

These Feedback items scan exactly as the vanilla thing they replace, whatever they are built from: [Furnace, Smoker and Blast Furnace](Furnaces.md), [Enchanting Table](Enchanting_Table.md), [campfires](Campfire.md), [Smithing Table](Smithing_Table.md), [Stonecutter](Stonecutter.md), [Brewing Stand](Brewing_Stand.md), [Anvil](Anvil.md), [Lamp](Lamp.md), [Hopper](Hopper.md), [Dropper and Dispenser](Dropper_and_Dispenser.md), [Note Block](Note_Block.md), [Piston](Piston.md), Observer, Fill Gauge (as the comparator), [Bed](Bed.md), bow, crossbow, shield and shears.

## Scanning modular items and parts

A [modular item](Tools_and_Weapons.md) or part is a separate scan subject for each combination of materials, part kinds and variants in its part roles. Each combination on a given item can be scanned once, granting its aspects, and shows those aspects once you have scanned it. A hafted tool with a different head, a different head or handle material, or a part in another variant is therefore another thing to scan.

Part counts, stock forms, forging quality and wear make no difference: two items that differ only in these count as the same subject. The [replacements for vanilla items](#vanilla-items-and-replacements) scan once each, whatever they are built from.

## Crafted items

Other crafted Feedback items, [Engineering Table](Engineering_Table.md) ones included, add up the aspects of their ingredients, as Thaumaturge does for vanilla crafting. They also carry the aspects of their [function](#machines-and-hardware): a sensing tool has Sensus (senses).

## Materials

A Feedback form of a material (ingot, dust, block, plate, nugget and the rest) carries aspects worked out from what the material is and how it behaves:

| Property of the material | Aspect |
|---|---|
| Metal | Metallum (metal) |
| Mineral | Terra (earth) |
| Glass and gems | Vitreus (crystal) |
| Fluids | Aqua (water) or Aer (air) |
| Plants | Herba (plant) |
| Animals | Bestia (beast) and Victus (life) |
| Light animal fiber, such as [feather down](Animal_Materials.md#feather-down-and-rabbit-hide) | Volatus (flight) |
| Electrical conductivity | Potentia (energy) |
| High reflectivity | Lux (light) |
| Flammable or burning | Ignis (fire) |
| Toxicity | Mortuus (death) |
| Hardness and alloys | Ordo (order) |
| Magnetism | Motus (motion) |
| Powders | Perditio (entropy) |
| Plastics, rubbers and composites | Fabrico (craft) |
| Insulating plastics and rubbers | Praemunio (ward) |
| Elastic rubber, such as tire rubber | Motus (motion) |
| Bonded composites | Ordo (order) |

Amounts follow the size of the form: a nugget carries less than an ingot, a block more. They also follow the material's figures, so a denser metal carries more Metallum and a better conductor more Potentia. See [Materials](Materials.md) for the properties themselves.

## Thaumaturge items as materials

Thaumaturge items that match a Feedback material are read as that material in every process, as any item tagged as that metal is. Using one opens the material's cards, whose item box lists it.

- Quicksilver and its nuggets are mercury.
- Clusters (iron, gold, copper, tin, silver, lead, cinnabar and quartz) are a cluster form of those metals and minerals.
- Amber and cinnabar ores, blocks and raw items are amber and cinnabar.
- Rare earth is rare earth residue.
- Each essentia crystal is a crystal material of its aspect, from Aer Essentia to Vitium Essentia (see [Essentia and thaumium](#essentia-and-thaumium)). The air, fire, water, earth, order, entropy and flux world crystals are also the essentia of their aspect.
- Thaumium is iron with a little Praecantatio and Terra essentia. Thaumium and void metal exist only with Thaumaturge installed. Their ingot, nugget, plate and block are Thaumaturge's own items, and they melt, cast and work like any other metal's forms.
- Void metal is dense, very hard, brittle and dark (88% osmium, 8% ender pearl, 2% Metallum essentia, 2% Vitium essentia). It remembers a shape: its transition is **80 Tu**, so a coil spring of it opens a [Thermal Valve](Valve.md#thermal-valve) at 80 Tu.
- Thaumaturge's thaumium and void swords, pickaxes, axes, shovels, hoes, helmets, chestplates, leggings and boots are converted on the spot into the modular item of that kind, headed or plated in that metal, like vanilla tools (see [Old vanilla tools](Tools_and_Weapons.md#old-vanilla-tools)). Robes and shields are not converted. Other mods' recipes and JEI pages that ask for one of these items accept the converted item too.
- Greatwood and silverwood logs are wood materials. Greatwood is a dense hardwood that burns long; silverwood is a lighter, pale wood that burns shorter.
- Cinderpearl is a pyrophoric herb: it burns at a low temperature, short and hot, as fuel.
- Fabric is cloth, mirrored glass is mirrored glass and tallow is tallow. These three have no Feedback items; other mods' tallow and animal fat count as tallow.
- Flux Goo, Thaumaturge's fluid, is a corrosive acidic sludge with pH 3.

## Vanilla blocks Feedback replaces

Feedback's version of a [replaced vanilla block](Mod_Compats.md#vanilla-blocks-in-other-mods-recipes) counts wherever Thaumaturge asks for the vanilla one.

- Research that asks for the item accepts Feedback's, and the research page shows it. The Vis Powered Generator's piston is one example.
- Golem components and filters accept it.
- Research that asks for an enchanted book, such as one with Silk Touch, accepts a [Rite](Enchanting_Table.md#rites) of the matching attunement when its quality is high enough for the asked level. The research page shows that rite.
- The golem press multiblock takes Feedback's [Anvil](Anvil.md) and a Feedback [Piston](Piston.md) facing up.

## Heat and air

- Thaumaturge's **Crucible** and **Thaumatorium** work at a rate set by the [temperature](Heat.md#fire-temperature) that reaches them, from any heat source. The Thaumatorium takes the heat that reaches its lower block. At **100 Tu** (water boils) or below, nothing happens. Above that the rate rises evenly with the temperature. It is Thaumaturge's own speed at **760 Tu**, a [Campfire](Campfire.md), and the limit is twice that, reached at **1420 Tu**.
- The Crucible's water takes 10 seconds to reach its hottest at a campfire's heat, about 13 seconds over a magma block, about 7 seconds over soul fire and 6 seconds over lava. It boils from three quarters of the way through that warm-up.
- The Thaumatorium draws essentia and finishes its work by this rate. At a campfire's heat it takes one step, a point of essentia or a finished craft, each quarter second. A craft costs the same essentia and catalyst at any temperature. Essentia that tubes push into it arrives at the same speed at any temperature.
- **Nitor**, in any color, counts as an open fire under a [vessel](Heat.md#fire-temperature).
- An **Arcane Bellows** facing a Feedback fire, such as a [Firebox](Firebox.md) or [furnace](Furnaces.md), blows about **10 mB** of [air](Powered_Bellows.md#what-air-does) a second into it.

### Essentia Smelteries

The Essentia Smeltery, Thaumium Essentia Smeltery and Void Metal Essentia Smeltery keep their fuel inside and run at a real temperature, the [flame temperature](Heat.md#fire-temperature) of the fuel in them. They warm up gradually while the fuel burns and cool gradually to the room afterwards.

- A smeltery dissolves nothing while it is cold, and dissolves faster the hotter it runs.
- A [Powered Bellows](Powered_Bellows.md), a [Hand Bellows](Hand_Bellows.md) or an Arcane Bellows facing it blows it hotter.
- A running smeltery heats the blocks and machines beside it like any other heat source.

### Infernal Furnace

The **Infernal Furnace** runs on vis at a fixed **1400 Tu**. It smelts only what Feedback's thermal recipes turn at that heat, and the product comes out hot. Its speed and ore bonus are unchanged.

The Advanced Alchemical Furnace works as Thaumaturge has it.

## Essentia and thaumium

With Thaumaturge installed, each of its 37 aspects is a separate crystal material named for the aspect, such as **Ignis Essentia**, with its own figures. Thaumaturge's essentia crystal of that aspect is its item. A compound aspect's figures sit between those of the two aspects that make it, with a few traits of its own.

An essentia crystal melts in a [Crucible](Crucible.md) at its aspect's melting point, from 320 Tu (Gelum) to 1750 Tu (Terra), into one ingot's volume of molten essentia.

Every essentia crystal solders onto a [circuit board](Electronic_Circuit.md) as a switching part, and seats in a [Cat's Whisker Detector](Cats_Whisker_Detector.md) or an [Optical Terminal](Optical_Terminal.md). A higher rectifying figure makes a better crystal.

An essentia crystal is also **gem stock**. A [part slot](What_a_Part_Slot_Takes.md) that takes the gem shape takes it, if the essentia has the properties the slot asks for. Shape it at a part bench such as the [Stonecutter](Stonecutter.md).

One crystal makes a **tool tip**: shape it into a Tip, then put it on the tool on the Engineering Table's [Fit tab](Engineering_Table.md#fit-tab). The tool takes the tip's hardness, so a tip harder than the tool's body raises what it digs (see [Tips](Tools_and_Weapons.md#tips)). The hardest tips are **Instrumentum** (180), **Vitreus** (170), **Aversio** (160) and **Terra** (150). Vitreus and Aversio are very brittle.

Each essentia crystal also grinds on a [Grinding Wheel](Grinding_Wheel.md) into that essentia's **crystal plate**, as a gem does. The plate:

- makes a [Resonator](Resonator.md) crystal;
- mounts on a circuit board as a clock for Aer, Alienis, Alkimia, Aqua, Auram, Bestia, Exanimis, Fabrico, Instrumentum, Machina, Metallum, Motus, Ordo, Permutatio, Potentia, Praecantatio, Sensus, Vinculum and Volatus, and as a switching part for the other essentias;
- makes a [Mass Probe](Instruments.md#mass-probe) from any of the essentias that mount as a clock.

The six primal essentias:

| Essentia | Melts at (Tu) | Density | Hardness | Toughness | Rectifying | Stands out for |
|---|---|---|---|---|---|---|
| Aer | 900 | 0.9 | 50 | 0.6 | 0.1 | Very light, faint glow |
| Terra | 1750 | 5.2 | 150 | 4 | 0.2 | Dense, hard, very thick melt |
| Ignis | 650 | 2.4 | 80 | 0.8 | 0.3 | Glows brightly |
| Aqua | 550 | 1.4 | 40 | 1.2 | 0.1 | Takes much heat to warm and melt, very runny |
| Ordo | 1500 | 3.1 | 130 | 2 | 0.05 | Very hard, weak rectifier |
| Perditio | 1100 | 2.0 | 35 | 0.4 | 0.95 | Brittle, toxic, strong rectifier |

### Thaumium

Molten essentia mixed into molten iron in a [Crucible](Crucible.md) makes thaumium: **90 to 95%** iron with Praecantatio and Terra essentia, **2.5 to 5%** each. The mix has to land inside the window, and JEI's *Mixing* card lists it. Thaumium uses Thaumaturge's own items. Its hardness is 14 and its toughness 60, and it is magnetic, at 80% of iron's magnetism. Each other aspect has an iron alloy of its own: [Aspect Alloys](Aspect_Alloys.md).

### Attunement capacities

What a part of each holds of the seven [attunement elements](Enchanting_Table.md#elements-and-capacity), written side / mirror side.

| Material | Ember | Brine | Loam | Zephyr | Fulgur | Anima | Moros |
|---|---|---|---|---|---|---|---|
| Thaumium | 32/19 | 25/25 | 40/13 | 19/32 | 19/32 | 25/25 | 13/40 |
| Void Metal | 24/26 | 25/25 | 13/40 | 13/40 | 29/22 | 19/33 | 40/13 |
| Greatwood | 39/13 | 33/19 | 33/19 | 33/19 | 25/25 | 48/6 | 13/40 |
| Silverwood | 39/13 | 33/19 | 33/19 | 33/19 | 25/25 | 48/6 | 13/40 |

Each primal essentia leans a full **100** on one pair: Aer to Zephyr, Terra to Loam, Ignis to Ember, Aqua to Brine, Ordo to Desmos and Perditio to Moros. All but Perditio also lean **50** to Thelema. Praecantatio leans 100 to Thelema. Vitreus is [null](Materials.md#null-materials) for Brine.

Essentia crystals, the primals first:

| Essentia | Ember | Brine | Loam | Zephyr | Fulgur | Anima | Moros |
|---|---|---|---|---|---|---|---|
| Aer Essentia | 25/25 | 25/25 | 25/25 | 55/0 | 25/25 | 25/25 | 13/40 |
| Terra Essentia | 25/25 | 25/25 | 55/0 | 25/25 | 25/25 | 25/25 | 13/40 |
| Ignis Essentia | 55/0 | 25/25 | 25/25 | 25/25 | 25/25 | 25/25 | 13/40 |
| Aqua Essentia | 25/25 | 55/0 | 25/25 | 25/25 | 25/25 | 25/25 | 13/40 |
| Ordo Essentia | 25/25 | 25/25 | 25/25 | 0/55 | 25/25 | 25/25 | 13/40 |
| Perditio Essentia | 25/25 | 25/25 | 25/25 | 25/25 | 25/25 | 25/25 | 55/0 |
| Alienis Essentia | 25/25 | 25/25 | 25/25 | 40/13 | 23/28 | 19/33 | 13/40 |
| Alkimia Essentia | 25/25 | 48/6 | 25/25 | 33/19 | 25/25 | 25/25 | 13/40 |
| Auram Essentia | 25/25 | 25/25 | 25/25 | 40/13 | 25/25 | 25/25 | 6/48 |
| Aversio Essentia | 40/13 | 28/23 | 28/23 | 25/25 | 19/33 | 25/25 | 40/13 |
| Bestia Essentia | 25/25 | 28/23 | 33/19 | 40/13 | 25/25 | 48/6 | 13/40 |
| Cognitio Essentia | 33/19 | 28/23 | 28/23 | 25/25 | 33/19 | 13/40 | 6/48 |
| Desiderium Essentia | 25/25 | 28/23 | 28/23 | 6/48 | 25/25 | 25/25 | 6/48 |
| Exanimis Essentia | 25/25 | 27/24 | 27/24 | 40/13 | 33/19 | 6/48 | 19/33 |
| Fabrico Essentia | 25/25 | 37/15 | 6/48 | 13/40 | 25/25 | 25/25 | 13/40 |
| Gelum Essentia | 6/48 | 33/19 | 25/25 | 25/25 | 25/25 | 25/25 | 25/25 |
| Herba Essentia | 25/25 | 33/19 | 33/19 | 25/25 | 25/25 | 48/6 | 13/40 |
| Humanus Essentia | 25/25 | 31/20 | 31/20 | 25/25 | 25/25 | 40/13 | 6/48 |
| Instrumentum Essentia | 25/25 | 25/25 | 40/13 | 13/40 | 33/19 | 25/25 | 19/33 |
| Lux Essentia | 40/13 | 25/25 | 25/25 | 40/13 | 40/13 | 25/25 | 13/40 |
| Machina Essentia | 25/25 | 25/25 | 40/13 | 13/40 | 40/13 | 25/25 | 15/37 |
| Metallum Essentia | 25/25 | 25/25 | 48/6 | 13/40 | 48/6 | 25/25 | 13/40 |
| Mortuus Essentia | 25/25 | 28/23 | 28/23 | 25/25 | 25/25 | 13/40 | 48/6 |
| Motus Essentia | 25/25 | 25/25 | 25/25 | 48/6 | 40/13 | 25/25 | 13/40 |
| Permutatio Essentia | 25/25 | 48/6 | 13/40 | 13/40 | 40/13 | 25/25 | 19/33 |
| Potentia Essentia | 48/6 | 25/25 | 25/25 | 13/40 | 25/25 | 25/25 | 13/40 |
| Praecantatio Essentia | 37/15 | 25/25 | 25/25 | 33/19 | 25/25 | 25/25 | 0/55 |
| Praemunio Essentia | 25/25 | 28/23 | 48/6 | 25/25 | 6/48 | 25/25 | 25/25 |
| Sensus Essentia | 25/25 | 28/23 | 28/23 | 40/13 | 40/13 | 40/13 | 19/33 |
| Spiritus Essentia | 25/25 | 31/20 | 31/20 | 25/25 | 25/25 | 6/48 | 19/33 |
| Tenebrae Essentia | 25/25 | 25/25 | 25/25 | 25/25 | 19/33 | 19/33 | 33/19 |
| Vacuos Essentia | 25/25 | 25/25 | 25/25 | 25/25 | 25/25 | 25/25 | 48/6 |
| Victus Essentia | 25/25 | 33/19 | 33/19 | 25/25 | 25/25 | 55/0 | 13/40 |
| Vinculum Essentia | 13/40 | 25/25 | 25/25 | 0/55 | 13/40 | 25/25 | 25/25 |
| Vitium Essentia | 25/25 | 25/25 | 19/33 | 25/25 | 25/25 | 19/33 | 48/6 |
| Vitreus Essentia | 25/25 | null | 40/13 | 13/40 | 25/25 | 25/25 | 13/40 |
| Volatus Essentia | 25/25 | 25/25 | 25/25 | 48/6 | 25/25 | 25/25 | 13/40 |

An essentia that leans toward Thelema [holds experience](Experience.md#materials-that-hold-experience). Top level of a vial, which holds 15 points for each level:

| Top level | Essentia |
|---|---|
| 10 | Exanimis (its wire leaks 1.6%), Instrumentum, Permutatio (its wire leaks 0.6%), Sensus, Spiritus (its wire leaks 5.9%) |
| 16 | Machina |
| 20 | Aer, Alienis, Alkimia, Aqua, Bestia, Fabrico, Herba, Ignis, Lux, Metallum, Motus, Ordo, Potentia, Terra, Victus, Vitreus, Volatus |
| 30 | Auram, Cognitio, Desiderium, Humanus |
| 40 | Praecantatio |

## Brewing

Each essentia crystal is an ingredient in the [Brewing Stand](Brewing_Stand.md#making-a-potion). It walks a straight line of reach 0.5 toward the node of the effect it stands for, tastes of the effect family it points toward and colors the brew like the crystal. Mercury, which includes Thaumaturge's quicksilver, steers as a toxin. The heading is in degrees.

| Essentia | Heading | Effect |
|---|---|---|
| Aer | 155 | slow falling |
| Alienis | 192 | invisibility |
| Alkimia | 146 | quench |
| Aqua | 270 | water breathing |
| Auram | 330 | glowing |
| Aversio | 219 | antivenom |
| Bestia | 95 | strength |
| Cognitio | 178 | assay |
| Desiderium | 105 | adrenaline |
| Exanimis | 214 | weakness |
| Fabrico | 71 | second wind |
| Gelum | 207 | frost |
| Herba | 8 | green thumb |
| Humanus | 4 | health boost |
| Ignis | 348 | fire |
| Instrumentum | 121 | haste |
| Lux | 79 | night vision |
| Machina | 315 | static ground |
| Metallum | 323 | resistance |
| Mortuus | 243 | wither |
| Motus | 51 | speed |
| Ordo | 271 | steady hand |
| Perditio | 230 | poison |
| Permutatio | 231 | nausea |
| Potentia | 121 | explosion |
| Praecantatio | 302 | heat ward |
| Praemunio | 252 | radiation ward |
| Sensus | 191 | fine palate |
| Spiritus | 27 | levitation |
| Tenebrae | 199 | blindness |
| Terra | 300 | stoneskin |
| Vacuos | 32 | slipstream |
| Victus | 18 | regeneration |
| Vinculum | 338 | thornskin |
| Vitium | 230 | poison |
| Vitreus | 330 | glowing |
| Volatus | 52 | springheel |

## Foods

A Feedback [food](Food.md) carries Victus (life), with Herba (plant) for plant foods or Bestia (beast) for animal foods, plus an aspect for what it does to the eater:

| Effect on the eater | Aspect |
|---|---|
| Warming and hearth foods | Ignis (fire) |
| Cooling foods | Gelum (ice) |
| Night sight | Lux (light) and Sensus (senses) |
| Sobering | Cognitio (mind) |
| Quickening | Motus (motion) |
| Antitoxin | Alkimia (alchemy) |
| Mending | Victus (life) |

Thaumaturge's foods keep, spoil and feed by the [Food](Food.md) rules. **Carries** lists the compounds a food gives when eaten, and **Perks** are [food perks](Food.md#food-perks).

| Food | Carries | Perks | Hazard |
| --- | --- | --- | --- |
| Mana Bean | Protein, Minerals |  |  |
| Zombie Brain | Protein |  | live germs and toxin |
| Beef, Chicken, Fish, Mutton, Pork and Rabbit Nuggets | Protein |  |  |

Mana Beans keep for a long time. The Triple Meat Treat is a [dish](Food.md#dishes-from-other-recipes).

## Machines and hardware

Machines, devices and carried hardware carry aspects that match their function:

- Mechanisms, [belts](Belt_Modules.md), moving parts and [vehicle](Vehicles.md) hardware such as engines: Machina (mechanism) and Motus.
- Tools and workshop machines: Instrumentum (tool) and Fabrico (craft). Tool heads and hand tools carry the same pair.
- [Instruments](Instruments.md): Sensus (senses) and Instrumentum.
- [Guns](Guns.md): Aversio (conflict).
- [Armor](Armor.md) and [gloves](Accessories.md#glove): Praemunio (ward).
- Heat machines: Ignis. Cold machines: Gelum (ice). See [Heat](Heat.md).
- Electrical parts: Potentia, and with electronics Cognitio (mind). See [Electricity](Electricity.md).
- Flight hardware: Volatus (flight). This covers [thrusters](Thruster.md) with their nozzle and the suit thruster module of the [Exosuit](Exosuit.md), [jets](Jet.md) with their nozzle and compressor, [propellers](Propeller.md), the Levitation Plate and the Levitation Sleeve (see [Levitation](Levitation.md)). Light things that lift, such as feather down, carry it too. The gas cells of an [Airship](Airship.md) carry Aer (air) and Volatus.
- Sensors: Sensus (senses).
- Controllers and computers: Cognitio (mind). See [Controller](Controller.md).
- Treatises and other books: Cognitio.
- Experience, ender and sculk gear: Praecantatio (magic). See [Experience](Experience.md) and [Sculk](Sculk.md).
- Reactor parts: their own aspects, set by what they do. See [Fission Reactor](Fission_Reactor.md).
- [Robot](Robots.md) parts (chassis, drive, head, loader, radio, sensor, tether): Machina, Cognitio and Motus.

### Modular items and parts

A modular item (tool, weapon, armor, curio, battery, belt, pressure vessel and the rest) and every part item scan as the sum of the aspects of the materials they are built from, scaled by how much of each material went in, plus a little Fabrico for the assembly and the aspects of the item's function. An iron-headed pickaxe and a bronze-headed one scan differently. The [replacements](#vanilla-items-and-replacements), such as the bow and the bed, scan as their vanilla counterparts.

What the item does adds aspects too:

| Item | Aspect |
|---|---|
| Armor | Praemunio (ward), more with more armor points |
| Digging tools and shears-like tools | Instrumentum (tool), more with higher durability |
| Swords | Aversio (conflict), more with higher attack damage |
| Launchers | Aversio and Volatus (flight) |

The aspects also show on the item's tooltip, and right-clicking a tube filter with one sets the filter to its first aspect. Essentia cannot be drawn from the item.

Scanning Feedback's entities with the Thaumometer also yields aspects: the robot, the steam cloud, the grenade, the thrown potion bottle, the grapple hook and the thrown weapon.

## Infusion enchantments

The infusion altar puts Thaumaturge's tool infusion enchantments on Feedback tools according to the digging the working heads do.

| Infusion enchantment | Goes on |
|---|---|
| Burrowing | pick, axe |
| Destructive, Lamplight | pick, axe, shovel |
| Sounding, Refining | pick |
| Collector | pick, axe, shovel, and any tool that deals attack damage |
| Arcing, Essence | any tool that deals attack damage |

These are Thaumaturge's own infusion enchantments, separate from [attunements](Enchanting_Table.md).

## Flux, scrubbing and rust

Thaumaturge tracks **flux** in each chunk. Five Feedback blocks and one item deal with it.

- The [Scrubbing Bed](Scrubbing_Bed.md) takes flux out of the chunk it stands in. It fills up, and a full bed leaks flux back.
- The [Aura Sensor](Aura_Sensor.md) reads the chunk's vis and flux for a [Controller](Controller.md).
- The [Essentia Vent](Essentia_Vent.md) bleeds essentia from a full essentia store into the chunk as flux.
- The [Essentia Adapter](Essentia_Adapter.md) turns essentia from a store into gas. A full tank spills the rest into the chunk as flux.
- The [Vis Tap](Vis_Tap.md) turns vis from a vis relay network into current. With no load, the vis it cannot hold backs up into the chunk as flux.
- **Flux rust.** In a chunk whose flux stands well above its base, bare metal machines slowly corrode: [shafts](Shaft.md), [pulleys](Pulleys.md), [dynamotors](Dynamotor.md), [converters](Converter.md), [coils](Heating_Coil.md), [relays](Relay.md), [electromagnets](Electromagnet.md) and [batteries](Battery.md) lose condition, faster the more flux there is. It happens in chunks near a player. A machine whose block wears a [Taint Glaze](Taint_Glaze.md) does not corrode, and corrosion stops once a scrubbing bed brings the flux back down.
- **Flux goo into brine.** 200 mB of Thaumaturge's Flux Goo and 100 mB of [lye](Chemicals.md#lye) in a [Reactor](Reactor.md) make 300 mB of [brine](Chemicals.md#brine). The Reactor wants it cool, 10 to 120 Tu, best near 40.

## Taint and portable holes

Feedback machines are immune to Thaumaturge's taint: it does not convert them. A portable hole does not take them either.

Core Slag, Crude Pools, Tar Seeps and Soul Seeps count as physical flux for Thaumaturge: they feed a chunk's flux floor and taint outbreaks, where Thaumaturge's options for that are on. Crude Pools, Tar Seeps and Soul Seeps can also be cleared by Thaumaturge's scrubbers.

## Spectrometer and aspects

With Thaumaturge installed, the [Spectrometer](Instruments.md#spectrometer) adds a line to an item's tooltip listing its aspects and amounts, but only the aspects you have already discovered. Undiscovered aspects stay hidden.

## Survey Meter and warp

With Thaumaturge installed, the [Survey Meter](Instruments.md#survey-meter) adds a line, **Field anomaly, no ore**, with a bearing towards the chunk within 16 blocks whose vis is the highest share of its base aura, from 1.2 times base up. A chunk near that mark shows only some of the time.

Crafting some Feedback items gives Thaumaturge warp, a few points each: the fuel rods ([Fuel Rod, Enriched Fuel Rod, Spent Fuel Rod, Thorium Fuel Rod](Nuclear_Fuel.md) and Breeder Rod), the [XP Container](Experience.md), [Culture Dish](Sculk.md), [Catalyst Tap](Sculk.md#catalyst-tap), [Sculk Relay](Sculk.md#sculk-relay) and [Chunk Anchor](Ender_Port.md#chunk-anchor). Spent Fuel Rod carries the most.

## The Outer Lands and arrival pads

Thaumaturge's Outer Lands dimension is cold and has the thin, oxygen-free air of the End, so [Heat](Heat.md) rules for cold and the sealed-suit rules of [Hazards](Hazards.md) apply there.

Hot surfaces, plants that hurt on contact, Core Slag, Crude Pools, Tar Seeps and Soul Seeps count as unsafe landings for Thaumaturge's arrival pads.

## Elemental protection

Armor whose plate material is [null](Materials.md#null-materials) for an [attunement element](Enchanting_Table.md#elements-and-capacity) takes 7.5% off Thaumaturge damage of that element or its mirror side, and a full set at most 30% (see [Elemental protection](Armor.md#elemental-protection)). Thaumaturge magic damage counts as magic, so the [deflector bracer shell](Accessories.md#deflector-shell) turns it.

| Damage | Thaumaturge damage |
|---|---|
| Ember | fire foci |
| Moros | eldritch spells, taint |
| Thelema | dissolving |

## Creatures

Thaumaturge creatures count as the body types that suit them, as vanilla mobs do. This sets their body heat in a [thermal view](Exosuit.md#thermal-view) and whether they breathe.
