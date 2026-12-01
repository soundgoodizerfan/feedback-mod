# Mod Compats

The mods Feedback works with, and what each one gives you. Some are required, some are optional, and Thaumaturge changes nothing without it.

| Mod | Status | What it does for you |
|---|---|---|
| [Sable](#sable-dimensional-sable-and-sable-scaling) | Required | Moving physics bodies for [Vehicles](Vehicles.md) |
| [Dimensional Sable](#sable-dimensional-sable-and-sable-scaling) | Required | Carries a craft between dimensions |
| [Sable Scaling](#sable-dimensional-sable-and-sable-scaling) | Required | Scales a craft |
| [Curios](#curios) | Required | Worn slots for gloves and combat gear |
| [Better Combat](#better-combat) | Required | Swing animations and attack arcs |
| [Flywheel](#flywheel) | Required | Rendering on the client |
| [JEI](#jei) | Optional | Recipe, process and info pages |
| [Jade](#jade) | Optional | Readouts on blocks and villagers |
| [Thaumaturge](#thaumaturge) | Optional | Aspects on Feedback items, flux and essentia machines, essentia turned to gas, a vis-fed current source, thaumium alloys, wand caps and rods, the Vis Coil |
| [Iris](#iris) | Optional | Shader packs: the fluid caster's flame follows the pack |
| [Serene Seasons](#serene-seasons) | Optional | The season shifts the Overworld's room temperature |
| [Legendary Survival Overhaul](#legendary-survival-overhaul) | Optional | Body temperature and thirst follow Feedback's rooms, machines, armor, food and fluids |
| [EMI](#emi) | Optional | Shows Feedback's recipe cards through its JEI bridge |
| [Other mods' foods](#other-mods-foods) | Optional | Any food from another mod keeps, spoils and carries perks like Feedback food |
| [Inventory Sorter and Inventory Profiles Next](#inventory-sorter-and-inventory-profiles-next) | Optional | Sorting skips screens whose slots are roles |
| [Simple Voice Chat](#simple-voice-chat) | Optional | Adds voice to the [Radio Set](Radio_Set.md) |
| [LambDynamicLights](#lambdynamiclights) | Optional | Glowing hot items light the area while held or dropped |
| [Xaero's Minimap](#xaeros-minimap) | Optional | Survey Meter readings pin to the map |
| [Applied Energistics 2](#applied-energistics-2) | Optional | Certus Quartz and Fluix crystals and dusts count as materials |
| [KubeJS](#kubejs) | Optional | Scripts add Engineering Table recipes and materials |
| [Artifacts](#artifacts) | Optional | Engineering Table recipes for its items |
| [Cataclysm](#cataclysm) | Optional | Black Steel, Ancient Metal, Witherite, Ignitium and Cursium count as materials |
| [Born in Chaos](#born-in-chaos) | Optional | Dark Metal counts as a material |
| [Thaumic Bases](#thaumic-bases) | Optional | Thauminite counts as a material |
| [Deeper and Darker](#deeper-and-darker) | Optional | Resonarium and Soul Crystal count as materials |
| [Aether](#aether) | Optional | Zanite, Ambrosium and Gravitite count as materials; four relic sword blades; the Aether's air and temperature |
| [Other mods](#other-mods) | Optional | Fluid tags, shared biome and stone tags, and Feedback blocks accepted in place of vanilla ones |

## Sable, Dimensional Sable and Sable Scaling

**Required.** Sable turns a build into one moving physics body, which is what a [Lift](Vehicles.md#the-lift) does to a vehicle. Dimensional Sable lets such a body cross between dimensions, as a craft does when it climbs to [The Gap](The_Gap.md) and returns. Sable Scaling resizes a body. All three must be installed.

## Curios

**Required.** [Leather Gloves](Hazards.md#gloves) sit in Curios' hands slot, and the three pieces of [Combat Gear](Combat_Gear.md) each take a slot that the mod adds to the Curios screen.

## Better Combat

**Required.** Weapon swings play Better Combat's attack animations and arcs, which the [Combat](Combat.md) page builds on. Better Combat needs Cloth Config installed alongside it.

## Flywheel

**Required** on the client. It draws moving machine parts and bodies. A dedicated server does not need it, and it adds no items or screens of its own.

## JEI

**Optional.** With Just Enough Items installed, the recipe browser covers Feedback's tables as well as its crafting recipes:

- Cards for thermal processes (melting, smelting, reactions, boiling, quenching, dips, electrolysis, freezing), deformation and removal, alloy mixes, fuels, ore veins and fluid deposits, villager goods, brewing ingredients, soldering, guns and tool and part benches. [Heat](Heat.md) describes the thermal cards.
- A **Material Stats** card for every material, and a **Separation** card per material that a separator can tell apart. See [Materials](Materials.md). The item box of a stats card lists every item that is the material, from other mods too.
- Info pages on machines, stations and items that have no recipe card, saying what they do. They never give away a puzzle's answer.
- Crafting cards for recipes that take any material, cycling through every material that fits.
- Vanilla smelting, blasting and smoking cards, vanilla ores and the vanilla beds are hidden, because Feedback replaces them.

The [Engineering Table](Engineering_Table.md) screen and the [Computer](Electric_Controller.md) screen give JEI room: a Computer window in fullscreen hides JEI's lists.

## Jade

**Optional.** With Jade installed, looking at a block shows a readout of its state: rotation on [shafts and machines](Rotation.md), temperature on [heat machines](Heat.md), the band on [electric lines](Electricity.md), food equipment, [experience](Experience.md) stores, the [Fission Reactor](Fission_Reactor.md), a worn or workpiece-holding block, a [Pallet Rack](Pallet_Rack.md) and a [Warehouse Dock](Warehouse_Dock.md), and a villager's standing with you (see [Villages](Villages.md)).

Readouts follow the instrument rule: a requirement printed on a part shows exactly, but a state such as a temperature, a speed or a band shows as a word until you carry an [instrument](Instruments.md) that reads it. Then it shows a figure.

## Thaumaturge

**Optional.** With the **Thaumaturge** mod installed (a Thaumcraft port with aspects and a Thaumometer for scanning), nearly every Feedback item carries Thaumaturge aspects, so you can scan it with the Thaumometer. Amounts differ from item to item. [Modular items and parts](#scanning-modular-items-and-parts) are scanned build by build. Without Thaumaturge, nothing changes.

### Vanilla items and replacements

Vanilla items carry the aspects Thaumaturge gives them. A vanilla item whose vanilla recipe Feedback removes scans with the aspects that recipe gives.

These Feedback items scan exactly as the vanilla thing they replace, whatever they are built from: [Furnace, Smoker and Blast Furnace](Furnaces.md), [Enchanting Table](Enchanting_Table.md), [campfires](Campfire.md), [Smithing Table](Smithing_Table.md), [Stonecutter](Stonecutter.md), [Brewing Stand](Brewing_Stand.md), [Anvil](Anvil.md), [Lamp](Lamp.md), [Hopper](Hopper.md), [Dropper and Dispenser](Dropper_and_Dispenser.md), [Note Block](Note_Block.md), [Piston](Piston.md), Observer, Fill Gauge (as the comparator), [Bed](Bed.md), bow, crossbow, shield and shears.

### Scanning modular items and parts

A [modular item](Tools_and_Weapons.md) or part is a separate scan subject for each combination of materials, part kinds and variants in its part roles. Each combination on a given item can be scanned once, granting its aspects, and shows those aspects once you have scanned it. A hafted tool with a different head, a different head or handle material, or a part in another variant is therefore another thing to scan.

Part counts, stock forms, forging quality and wear make no difference: two items that differ only in these count as the same subject. The [replacements for vanilla items](#vanilla-items-and-replacements) scan once each, whatever they are built from.

### Crafted items

Other crafted Feedback items, [Engineering Table](Engineering_Table.md) ones included, add up the aspects of their ingredients, as Thaumaturge does for vanilla crafting. They also carry the aspects of their [function](#machines-and-hardware), even when no ingredient has them: a sensing tool has Sensus (senses).

### Materials

A Feedback form of a material (ingot, dust, block, plate, nugget and the rest) carries aspects worked out from what the material is and how it behaves:

| Property of the material | Aspect |
|---|---|
| Metal | Metallum (metal) |
| Mineral | Terra (earth) |
| Glass and gems | Vitreus (crystal) |
| Fluids | Aqua (water) or Aer (air) |
| Plants | Herba (plant) |
| Animals | Bestia (beast) and Victus (life) |
| Light animal fiber, such as [feather down](Materials.md#feather-down-and-rabbit-hide) | Volatus (flight) |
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

### Thaumaturge items as materials

Thaumaturge items that match a Feedback material are read as that material in every process, as any item tagged as that metal is. Using one opens the material's stats card, whose item box lists it.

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
- Fabric is cloth, mirrored glass is mirrored glass and tallow is tallow. These three have no items of their own, and anything tagged tallow or animal fat from any mod counts as tallow.
- Flux Goo, Thaumaturge's fluid, is a corrosive acidic sludge with pH 3.

### Vanilla blocks Feedback replaces

Feedback's version of a [replaced vanilla block](#vanilla-blocks-in-other-mods-recipes) counts wherever Thaumaturge asks for the vanilla one.

- Research that asks for the item accepts Feedback's, and the research page shows it. The Vis Powered Generator's piston is one example.
- Golem components and filters accept it.
- Research that asks for an enchanted book, such as one with Silk Touch, accepts a [Rite](Enchanting_Table.md#rites) of the matching attunement when its quality is high enough for the asked level. The research page shows that rite.
- The golem press multiblock takes Feedback's [Anvil](Anvil.md) and a Feedback [Piston](Piston.md) facing up.

### Wand caps and rods

Feedback adds wand parts made of its own materials. They work in Thaumaturge's wand assembly, which offers recipes that combine them with Thaumaturge's own caps and rods.

- **Wand caps**: Steel Wand Cap, Bronze Wand Cap, Tin Wand Cap, Aluminum Wand Cap, Titanium Wand Cap and Platinum Wand Cap.
- **Wand rods**: Bone Wand Rod, Bamboo Wand Rod, Amber Wand Rod and Quartz Glass Wand Rod.

A cap's vis cost is lower the better its metal conducts electricity, with silver as the reference. Its craft cost rises with how high the metal melts. Each cap is cheaper still for the aspects its metal fits: Terra for dense metals, Aer for light ones and Ignis for metals that melt at high temperatures. A rod holds more vis the better its material insulates and the denser it is. See [Materials](Materials.md) for these properties. The parts appear in the Parts creative tab, and their JEI page carries a note on how the costs follow the material.

### Vis Coil

The **Vis Coil** is a coil of fine wire on a steel core that holds primal vis. A Thaumaturge recharge pedestal fills it from the aura. The finer the conductor, the more it holds: copper holds the least, silver the most and gold sits between.

Make it on the [Engineering Table](Engineering_Table.md) with a driver, in the Electrical II school. Eight fine wire of copper, silver or gold go around a steel rod:

```
W W W
W R W
W W W
```

W is fine wire of one metal and R is a steel rod.

### Essentia and thaumium

With Thaumaturge installed, each of its 37 aspects is a separate crystal material named for the aspect, such as **Ignis Essentia**, with its own figures. Thaumaturge's essentia crystal of that aspect is its item. A compound aspect's figures sit between those of the two aspects that make it, with a few traits of its own.

An essentia crystal melts in a [Crucible](Crucible.md) at its aspect's melting point, from 320 Tu (Gelum) to 1750 Tu (Terra), into one ingot's volume of molten essentia.

Every essentia crystal solders onto a [circuit board](Basic_Electronic_Circuit.md) as a switching part, and seats in a [Cat's Whisker Detector](Cats_Whisker_Detector.md) or an [Optical Terminal](Optical_Terminal.md). A higher rectifying figure makes a better crystal.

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

#### Thaumium and aspect alloys

Molten essentia mixed into molten iron in a Crucible makes an iron alloy. The mix has to land inside the window, and JEI's *Mixing* card lists each one.

| Alloy | Iron | Essentia |
|---|---|---|
| **Thaumium** | 90 to 95% | Praecantatio and Terra, 2.5 to 5% each |
| Each [aspect alloy](#aspect-alloy-names) | 90 to 95% | its aspect, 5 to 10% |

Each alloy has its own figures. Thaumium uses Thaumaturge's own items; the aspect alloys make the usual tinted form items. All are magnetic, at 80% of iron's magnetism, except Xenium, Lysium, Allagium and Aesthium.

#### Thaumaturge's crucible

Each aspect alloy ingot can also be made in Thaumaturge's own crucible: drop an iron ingot into a crucible holding **10** of the alloy's aspect, and one ingot of the alloy comes out. It unlocks at the same Metallurgy research stage as thaumium and has no Thaumonomicon page of its own. A crucible holding enough for more than one recipe yields only one of them, so dissolve only the aspect you want. In that crucible, thaumium is made by Thaumaturge's own recipe.

#### Aspect alloy names

Each aspect has its own alloy. The six primals come first, then the compounds in alphabetical order:

| Aspect | Alloy |
|---|---|
| Aer | Aerialite |
| Terra | Chthonium |
| Ignis | Cindersteel |
| Aqua | Thalassium |
| Ordo | Eunomium |
| Perditio | Lysium |
| Alienis | Xenium |
| Alkimia | Azoth |
| Auram | Halcyon |
| Aversio | Fangsteel |
| Bestia | Ferinium |
| Cognitio | Noetium |
| Desiderium | Tantalus' Metal |
| Exanimis | Wiedergang |
| Fabrico | Daedalium |
| Gelum | Rimeiron |
| Herba | Briarsteel |
| Humanus | Anthropium |
| Instrumentum | Organon |
| Lux | Dawnsteel |
| Machina | Rotium |
| Metallum | Adamantium |
| Mortuus | Necrium |
| Motus | Kinesis |
| Permutatio | Allagium |
| Potentia | Stormsteel |
| Praecantatio | Goetium |
| Praemunio | Aegis |
| Sensus | Aesthium |
| Spiritus | Eidolon |
| Tenebrae | Skotium |
| Vacuos | Kenium |
| Victus | Quickblood |
| Vinculum | Desmos |
| Vitium | Miasma |
| Vitreus | Hyalium |
| Volatus | Pteron |

#### Alloy figures

Thaumium and some of the aspect alloys, the primals first:

| Alloy | Hardness | Toughness | Stands out for |
|---|---|---|---|
| Thaumium | 14 | 60 | The alloy of Thaumaturge's own items |
| Aerialite | 7 | 22 | Lighter than most |
| Chthonium | 18 | 83 | Highest melting point and service temperature |
| Cindersteel | 10 | 27 | Glows |
| Thalassium | 5 | 36 | Soft, low friction |
| Eunomium | 16 | 51 | Lowest thermal expansion: holds its size with temperature |
| Lysium | 5 | 17 | Soft, brittle, corrodes easily |
| Organon | 21 | 93 | Hardest |
| Adamantium | 17 | 135 | Very tough, second-best electrical conductor |
| Ferinium | 12 | 140 | Joint toughest |
| Aegis | 14 | 140 | Joint toughest, high yield strength |
| Rotium | 16 | 68 | Highest yield strength, low friction |
| Goetium | 10 | 32 | Holds every element alike, at 50 |
| Kinesis | 11 | 38 | Lowest friction |
| Desmos | 8 | 97 | Highest friction |
| Dawnsteel | 8 | 25 | Brightest glow |
| Rimeiron | 8 | 22 | Lowest melting point and service temperature |
| Necrium | 8 | 79 | Holds mirror Anima and mirror Umbra best |
| Miasma | 7 | 25 | Most toxic, corrodes fastest |
| Halcyon | 8 | 27 | Narrowest hysteresis loop; an attunement locks in at a lower heat |
| Daedalium | 16 | 111 | Easiest to work: workable from 600 Tu, hardens little under the hammer |
| Briarsteel | 6 | 110 | Tough and soft, like green wood |
| Anthropium | 11 | 113 | Barely conducts heat, comfortable in the hand |
| Stormsteel | 13 | 40 | Best electrical conductor, carries the most current |
| Aesthium | 8 | 68 | Lowest core loss |
| Quickblood | 12 | 123 | Most corrosion-resistant, inert |

Each aspect alloy also gives a perk to parts made of it; see [Aspect alloy perks](Material_Perks.md#aspect-alloy-perks).

#### Attunement capacities

What a part of each holds of the seven [attunement elements](Enchanting_Table.md#elements-and-capacity), written side / mirror side. An alloy and its essentia lean toward the same elements. Greatwood and silverwood hold what the common [woods](Materials.md#attunement-capacity) hold.

Alloys and metals, thaumium first, then in the order of [aspect alloy names](#aspect-alloy-names):

| Metal | Ember | Brine | Loam | Zephyr | Fulgur | Anima | Umbra |
|---|---|---|---|---|---|---|---|
| Thaumium | 35/35 | 35/35 | 35/35 | 35/35 | 35/35 | 35/35 | 35/35 |
| Aerialite | 15/15 | 15/15 | 15/15 | 70/70 | 15/15 | 15/15 | 15/15 |
| Chthonium | 15/15 | 15/15 | 70/70 | 15/15 | 15/15 | 15/15 | 15/15 |
| Cindersteel | 70/70 | 15/15 | 15/15 | 15/15 | 15/15 | 15/15 | 15/15 |
| Thalassium | 15/15 | 70/70 | 15/15 | 15/15 | 15/15 | 15/15 | 15/15 |
| Eunomium | 15/15 | 15/15 | 15/15 | 15/15 | 70/25 | 15/15 | 15/15 |
| Lysium | 15/15 | 15/15 | 15/15 | 15/15 | 15/15 | 15/15 | 25/70 |
| Xenium | 15/30 | 15/15 | 15/15 | 25/70 | 15/15 | 15/15 | 15/55 |
| Azoth | 30/15 | 70/25 | 15/15 | 45/15 | 30/15 | 15/15 | 15/15 |
| Halcyon | 25/15 | 15/15 | 15/15 | 70/25 | 25/15 | 15/15 | 15/15 |
| Fangsteel | 15/15 | 15/15 | 15/15 | 15/15 | 15/15 | 15/50 | 25/70 |
| Ferinium | 15/15 | 15/15 | 15/15 | 45/15 | 45/15 | 70/25 | 15/15 |
| Noetium | 25/70 | 15/15 | 15/15 | 15/15 | 15/15 | 15/55 | 15/30 |
| Tantalus' Metal | 15/15 | 15/15 | 15/15 | 15/50 | 15/15 | 25/70 | 25/70 |
| Wiedergang | 15/15 | 15/15 | 15/15 | 45/45 | 45/45 | 45/45 | 45/45 |
| Daedalium | 30/15 | 15/15 | 30/15 | 15/15 | 70/25 | 15/15 | 45/15 |
| Rimeiron | 25/70 | 15/15 | 15/15 | 15/15 | 15/15 | 15/15 | 25/70 |
| Briarsteel | 15/15 | 15/15 | 70/70 | 15/15 | 15/15 | 70/70 | 15/15 |
| Anthropium | 15/15 | 15/15 | 15/15 | 15/15 | 15/15 | 25/70 | 15/25 |
| Organon | 45/15 | 15/15 | 45/15 | 15/15 | 70/25 | 15/15 | 15/15 |
| Dawnsteel | 70/70 | 15/15 | 15/15 | 70/70 | 15/15 | 15/15 | 15/15 |
| Rotium | 30/15 | 15/15 | 30/15 | 45/15 | 70/25 | 15/15 | 15/15 |
| Adamantium | 15/15 | 15/15 | 70/25 | 15/15 | 70/25 | 15/15 | 15/15 |
| Necrium | 15/15 | 15/15 | 15/15 | 15/15 | 15/15 | 25/70 | 25/70 |
| Kinesis | 15/15 | 15/15 | 15/15 | 70/25 | 70/25 | 15/15 | 15/15 |
| Allagium | 15/15 | 15/15 | 15/15 | 15/15 | 70/70 | 15/15 | 70/70 |
| Stormsteel | 70/25 | 15/15 | 15/15 | 15/15 | 70/25 | 15/15 | 15/15 |
| Goetium | 50/50 | 50/50 | 50/50 | 50/50 | 50/50 | 50/50 | 50/50 |
| Aegis | 15/15 | 15/15 | 25/70 | 15/15 | 15/15 | 15/55 | 15/30 |
| Aesthium | 15/15 | 15/15 | 15/15 | 25/70 | 15/15 | 15/55 | 15/30 |
| Eidolon | 15/15 | 15/15 | 15/15 | 15/15 | 15/15 | 25/70 | 15/35 |
| Skotium | 15/45 | 15/15 | 15/15 | 25/70 | 15/15 | 15/15 | 15/45 |
| Kenium | 15/15 | 15/15 | 15/15 | 25/70 | 15/15 | 15/15 | 25/70 |
| Quickblood | 15/15 | 15/15 | 15/15 | 15/15 | 15/15 | 70/70 | 15/15 |
| Desmos | 15/15 | 15/15 | 15/15 | 15/45 | 15/45 | 15/15 | 25/70 |
| Miasma | 15/30 | 15/15 | 15/15 | 15/45 | 15/30 | 15/15 | 25/70 |
| Hyalium | 15/15 | 15/15 | 70/70 | 70/70 | 15/15 | 15/15 | 15/15 |
| Pteron | 15/15 | 15/15 | 15/15 | 70/25 | 35/15 | 15/15 | 15/15 |
| Void Metal | 5/5 | 5/5 | 30/5 | 5/5 | 5/5 | 5/5 | 40/70 |

Essentia crystals, in the same order. A side at 0 takes an attunement only [past capacity](Enchanting_Table.md#writing-past-capacity), at a flaw.

| Essentia | Ember | Brine | Loam | Zephyr | Fulgur | Anima | Umbra |
|---|---|---|---|---|---|---|---|
| Aer Essentia | 0/0 | 0/0 | 0/0 | 60/60 | 0/0 | 0/0 | 0/0 |
| Terra Essentia | 0/0 | 0/0 | 60/60 | 0/0 | 0/0 | 0/0 | 0/0 |
| Ignis Essentia | 60/60 | 0/0 | 0/0 | 0/0 | 0/0 | 0/0 | 0/0 |
| Aqua Essentia | 0/0 | 60/60 | 0/0 | 0/0 | 0/0 | 0/0 | 0/0 |
| Ordo Essentia | 0/0 | 0/0 | 0/0 | 0/0 | 60/0 | 0/0 | 0/0 |
| Perditio Essentia | 0/0 | 0/0 | 0/0 | 0/0 | 0/0 | 0/0 | 0/60 |
| Alienis Essentia | 0/15 | 0/0 | 0/0 | 0/60 | 0/0 | 0/0 | 0/45 |
| Alkimia Essentia | 15/0 | 60/0 | 0/0 | 30/0 | 15/0 | 0/0 | 0/0 |
| Auram Essentia | 10/0 | 0/0 | 0/0 | 60/0 | 10/0 | 0/0 | 0/0 |
| Aversio Essentia | 0/0 | 0/0 | 0/0 | 0/0 | 0/0 | 0/35 | 0/60 |
| Bestia Essentia | 0/0 | 0/0 | 0/0 | 30/0 | 30/0 | 60/0 | 0/0 |
| Cognitio Essentia | 0/60 | 0/0 | 0/0 | 0/0 | 0/0 | 0/45 | 0/15 |
| Desiderium Essentia | 0/0 | 0/0 | 0/0 | 0/40 | 0/0 | 0/60 | 0/60 |
| Exanimis Essentia | 0/0 | 0/0 | 0/0 | 25/25 | 25/25 | 25/25 | 25/25 |
| Fabrico Essentia | 15/0 | 0/0 | 15/0 | 0/0 | 60/0 | 0/0 | 30/0 |
| Gelum Essentia | 0/60 | 0/0 | 0/0 | 0/0 | 0/0 | 0/0 | 0/60 |
| Herba Essentia | 0/0 | 0/0 | 60/60 | 0/0 | 0/0 | 60/60 | 0/0 |
| Humanus Essentia | 0/0 | 0/0 | 0/0 | 0/0 | 0/0 | 0/60 | 0/10 |
| Instrumentum Essentia | 30/0 | 0/0 | 30/0 | 0/0 | 60/0 | 0/0 | 0/0 |
| Lux Essentia | 60/60 | 0/0 | 0/0 | 60/60 | 0/0 | 0/0 | 0/0 |
| Machina Essentia | 15/0 | 0/0 | 15/0 | 30/0 | 60/0 | 0/0 | 0/0 |
| Metallum Essentia | 0/0 | 0/0 | 60/0 | 0/0 | 60/0 | 0/0 | 0/0 |
| Mortuus Essentia | 0/0 | 0/0 | 0/0 | 0/0 | 0/0 | 0/60 | 0/60 |
| Motus Essentia | 0/0 | 0/0 | 0/0 | 60/0 | 60/0 | 0/0 | 0/0 |
| Permutatio Essentia | 0/0 | 0/0 | 0/0 | 0/0 | 60/60 | 0/0 | 60/60 |
| Potentia Essentia | 60/0 | 0/0 | 0/0 | 0/0 | 60/0 | 0/0 | 0/0 |
| Praecantatio Essentia | 30/30 | 30/30 | 30/30 | 30/30 | 30/30 | 30/30 | 30/30 |
| Praemunio Essentia | 0/0 | 0/0 | 0/60 | 0/0 | 0/0 | 0/45 | 0/15 |
| Sensus Essentia | 0/0 | 0/0 | 0/0 | 0/60 | 0/0 | 0/45 | 0/15 |
| Spiritus Essentia | 0/0 | 0/0 | 0/0 | 0/0 | 0/0 | 0/60 | 0/20 |
| Tenebrae Essentia | 0/30 | 0/0 | 0/0 | 0/60 | 0/0 | 0/0 | 0/30 |
| Vacuos Essentia | 0/0 | 0/0 | 0/0 | 0/60 | 0/0 | 0/0 | 0/60 |
| Victus Essentia | 0/0 | 0/0 | 0/0 | 0/0 | 0/0 | 60/60 | 0/0 |
| Vinculum Essentia | 0/0 | 0/0 | 0/0 | 0/30 | 0/30 | 0/0 | 0/60 |
| Vitium Essentia | 0/15 | 0/0 | 0/0 | 0/30 | 0/15 | 0/0 | 0/60 |
| Vitreus Essentia | 0/0 | 0/0 | 60/60 | 60/60 | 0/0 | 0/0 | 0/0 |
| Volatus Essentia | 0/0 | 0/0 | 0/0 | 60/0 | 20/0 | 0/0 | 0/0 |

### Foods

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

### Machines and hardware

Machines, devices and carried hardware carry aspects that match their function:

- Mechanisms, [belts](Belt_Modules.md), moving parts and [vehicle](Vehicles.md) hardware such as engines: Machina (mechanism) and Motus.
- Tools and workshop machines: Instrumentum (tool) and Fabrico (craft). Tool heads and hand tools carry the same pair.
- [Instruments](Instruments.md): Sensus (senses) and Instrumentum.
- [Guns](Guns.md): Aversio (conflict).
- [Armor](Armor.md) and [Combat Gear](Combat_Gear.md): Praemunio (ward).
- Heat machines: Ignis. Cold machines: Gelum (ice). See [Heat](Heat.md).
- Electrical parts: Potentia, and with electronics Cognitio (mind). See [Electricity](Electricity.md).
- Flight hardware: Volatus (flight). This covers [thrusters](Thruster.md) with their nozzle and the suit thruster module of the [Exosuit](Exosuit.md), [jets](Jet.md) with their nozzle and compressor, [propellers](Propeller.md), the Levitation Plate and the Levitation Sleeve (see [Levitation](Levitation.md)). Light things that lift, such as feather down, carry it too. The gas cells of an [Airship](Airship.md) carry Aer (air) and Volatus.
- Sensors: Sensus (senses).
- Controllers and computers: Cognitio (mind). See [Controller](Controller.md).
- Treatises and other books: Cognitio.
- Experience, ender and sculk gear: Praecantatio (magic). See [Experience](Experience.md) and [Sculk](Sculk.md).
- Reactor parts: their own aspects, set by what they do. See [Fission Reactor](Fission_Reactor.md).
- [Robot](Robots.md) parts (chassis, drive, head, loader, radio, sensor, tether): Machina, Cognitio and Motus.

#### Modular items and parts

A modular item (tool, weapon, armor, curio, battery, belt, pressure vessel and the rest) and every part item scan as the sum of the aspects of the materials they are built from, scaled by how much of each material went in, plus a little Fabrico for the assembly and the aspects of the item's function. An iron-headed pickaxe and a bronze-headed one scan differently. The [replacements](#vanilla-items-and-replacements), such as the bow and the bed, scan as their vanilla counterparts.

What the item does adds aspects too:

| Item | Aspect |
|---|---|
| Armor | Praemunio (ward), more with more armor points |
| Digging tools and shears-like tools | Instrumentum (tool), more with higher durability |
| Swords | Aversio (conflict), more with higher attack damage |
| Launchers | Aversio and Volatus (flight) |

The aspects also show on the item's tooltip, and right-clicking a tube filter with one sets the filter to its first aspect. The item is not an essentia container: nothing can be drawn from it.

Scanning Feedback's entities with the Thaumometer also yields aspects: the robot, the steam cloud, the grenade, the thrown potion bottle, the grapple hook and the thrown weapon.

### Flux, scrubbing and rust

Thaumaturge tracks **flux** in each chunk. Five Feedback blocks and one item deal with it.

- The [Scrubbing Bed](Scrubbing_Bed.md) takes flux out of the chunk it stands in. It fills up, and a full bed leaks flux back.
- The [Aura Sensor](Aura_Sensor.md) reads the chunk's vis and flux for a [Controller](Controller.md).
- The [Essentia Vent](Essentia_Vent.md) bleeds essentia from a full essentia store into the chunk as flux.
- The [Essentia Adapter](Essentia_Adapter.md) turns essentia from a store into gas. A full tank spills the rest into the chunk as flux.
- The [Vis Tap](Vis_Tap.md) turns vis from a vis relay network into current. With no load, the vis it cannot hold backs up into the chunk as flux.
- **Flux rust.** In a chunk whose flux stands well above its base, bare metal machines slowly corrode: [shafts](Shaft.md), [pulleys](Pulleys.md), [dynamotors](Dynamotor.md), [converters](Converter.md), [coils](Heating_Coil.md), [relays](Relay.md), [electromagnets](Electromagnet.md) and [batteries](Battery.md) lose condition, faster the more flux there is. It is the place doing it, not the machine's use. It happens in chunks near a player. A machine whose block wears a [Taint Glaze](Taint_Glaze.md) does not corrode, and neither does anything once a scrubbing bed brings the flux back down.
- **Flux goo into brine.** 200 mB of Thaumaturge's Flux Goo and 100 mB of [lye](Chemicals.md#lye) in a [Reactor](Reactor.md) make 300 mB of [brine](Chemicals.md#brine). The Reactor wants it cool, 10 to 120 Tu, best near 40.

### Taint and portable holes

Feedback machines are immune to Thaumaturge's taint: it does not convert them. A portable hole does not take them either.

Core Slag, Crude Pools, Tar Seeps and Soul Seeps count as physical flux for Thaumaturge: they feed a chunk's flux floor and taint outbreaks, where Thaumaturge's options for that are on. Crude Pools, Tar Seeps and Soul Seeps can also be cleared by Thaumaturge's scrubbers. Without Thaumaturge, nothing changes.

### Spectrometer and aspects

With Thaumaturge installed, the [Spectrometer](Instruments.md#spectrometer) adds a line to an item's tooltip listing its aspects and amounts, but only the aspects you have already discovered. Undiscovered aspects stay hidden.

### Survey Meter and warp

With Thaumaturge installed, the [Survey Meter](Instruments.md#survey-meter) adds a line, **Field anomaly, no ore**, with a bearing towards the chunk within 16 blocks whose vis is the highest share of its base aura, from 1.2 times base up. A chunk near that mark shows only some of the time.

Crafting some Feedback items gives Thaumaturge warp, a few points each: the fuel rods ([Fuel Rod, Enriched Fuel Rod, Spent Fuel Rod, Thorium Fuel Rod](Nuclear_Fuel.md) and Breeder Rod), the [XP Container](Experience.md), [Culture Dish](Sculk.md), [Catalyst Tap](Sculk.md#catalyst-tap), [Sculk Relay](Sculk.md#sculk-relay) and [Chunk Anchor](Ender_Port.md#chunk-anchor). Spent Fuel Rod carries the most.

### The Outer Lands and arrival pads

Thaumaturge's Outer Lands dimension is cold and has the thin, oxygen-free air of the End, so [Heat](Heat.md) rules for cold and the sealed-suit rules of [Hazards](Hazards.md) apply there.

Hot surfaces, plants that hurt on contact, Core Slag, Crude Pools, Tar Seeps and Soul Seeps count as unsafe landings for Thaumaturge's arrival pads.

## Legendary Survival Overhaul

**Optional.** Legendary Survival Overhaul (LSO) gives the player a body temperature, thirst and a temperature icon on the HUD. With both mods installed, Feedback's world drives them.

### Body temperature

- **Rooms.** Feedback's [room temperature](Heat.md#room-temperature) for the dimension (with the season shift from [Serene Seasons](#serene-seasons)) replaces LSO's own dimension and season effects. LSO's biome, altitude, night, weather, wetness and sprint effects stay. The body scale is in Tu: **20 Tu** is normal body temperature and **40 Tu** is the Nether's heat.
- **Machines.** A hot or cold Feedback machine within **5 blocks** warms or chills you, less with distance. Fires count by their flame temperature, and vessels and other thermal bodies by their temperature. One machine adds a limited amount and all machines together a limited amount, so a crowded forge room is hot but bounded.
- **Armor.** Worn modular [armor](Armor.md) insulates by what its parts are made of: poor heat conductors (leather, cloth, wood) insulate and metal plate does not. The chest piece counts most, then legs, then head and feet. LSO treats the result as the armor's thermal resistance.

### Food and drink

Finishing a Feedback food or dish hydrates by its nutrition times its water share: a thin soup hydrates well and dry bread barely. A meal far from room temperature warms or chills you for a while, stronger and longer the further it is from room temperature. A wet meal counts as a drink for LSO's drink effects. See [Food](Food.md).

### Fluids

Drinking a placed Feedback fluid has a cost: **Brine** dehydrates and sickens, and **Lye**, **Hydrochloric Acid**, **Sulfuric Acid** and **Hypochlorite Bleach** poison.

### Reading the body

LSO's icon and its word states work as they do without Feedback. While you carry a Feedback temperature instrument (the [Thermometer](Instruments.md#thermometer)), a line **Body: N Tu** shows above the left end of the hotbar. It reads to a tenth of the instrument's step, which is **2.5 Tu** for the Thermometer, and never finer. It is hidden while LSO's own thermometer is worn, which shows its own number.

## EMI

**Optional.** EMI shows Feedback's JEI cards (see [JEI](#jei)) through EMI's own JEI bridge, so the recipe, process and info pages appear in EMI's browser. Feedback has no EMI plugin of its own, and none for REI or WTHIT; Jade is the block readout it supports.

## Iris

**Optional.** While Iris is running a shader pack, the [Fluid Caster](Fluid_Caster.md) draws the plain flame in place of its flickering shader flame.

## Serene Seasons

**Optional.** With Serene Seasons installed, the season shifts the Overworld's [room temperature](Heat.md#room-temperature) for every vessel and workpiece there: winter is **15 Tu** colder, autumn **4 Tu** colder, spring unchanged and summer **4 Tu** warmer. The room never goes above 60 Tu or below 0 Tu. A kiln or crucible loses heat faster in a winter room and a little slower in a summer one. The Nether and the other dimensions keep their own figures.

## Other mods' foods

Any food from another mod (an item that is edible and is not from Minecraft or Feedback) keeps, spoils and feeds through the [Food](Food.md) state model. Its keeping figures come from its nutrition: a heartier food is drier, and a sweeter food holds more fat. An item tagged as a fruit, vegetable, raw meat or grain also counts when it has no food value of its own: pots and skillets take it, a fruit carrying sugar and vitamins, a vegetable vitamins and a meat protein. Each potion effect on the food becomes every [perk](Food.md#food-perks) that grants that effect, so a foreign food with night vision shows the Night Sight perk and acts like it. It has no other compounds, and cooking it yields nothing. A material file for the item overrides these figures.

## Inventory Sorter and Inventory Profiles Next

**Optional.** Almost every Feedback screen is a **role screen**: an input, a fuel, a result or a recipe-grid cell each sits in a place that matters. With Inventory Sorter or Inventory Profiles Next installed, a sort, a move-all or a scroll-move does nothing on a role screen. This covers the [Engineering Table](Engineering_Table.md), Reloading Press, Blueprint Table, Research Table, Material Probe, Enchanting screen, Casting Basin, Mixer, Brewing Stand, Thermal Vessel, Arc Hearth, Crucible, Station, Programmer, Prep Table, [Computer](Electric_Controller.md), villager and board screens, the counter and every other Feedback screen except storage. Worn packs and depots are storage and stay sortable. Your own inventory sorts as usual.

With Inventory Profiles Next installed, Feedback writes the file `config/inventoryprofilesnext/integrationHints/feedback.json` that tells it which screens to leave alone.

With Inventory Sorter installed, a sort merges stacks of one food whose states are nearly the same: each figure within about 2%, stamped within a minute, in surroundings within about 5 Tu, with the same name. The merged stack takes the worse state: more rot, live load, toxin and char, less cook, smoke and salt, and the earlier stamp. Food that differs more stays apart, and a scroll-move combines only identical food.

## Simple Voice Chat

**Optional.** With Simple Voice Chat installed on the server and for players, holding the talk key on a [Radio Set](Radio_Set.md) sends your voice to everyone holding a set on the same band, and replaces your proximity voice while you talk. Without it a set still tunes and carries [room sound](Radio_Set.md#room-sound), and no voice.

## LambDynamicLights

**Optional.** With LambDynamicLights installed, a glowing hot item (see [Glowing](Heat.md#glowing)) lights the area around it while a player, villager, humanoid mob or armor stand holds it in a hand or wears it in any equipment slot, and while it lies on the ground as a dropped item. The light level follows the item's temperature, the same levels a glowing hot block gives. It dims as the item cools and goes dark when it is cold. The light has no color.

## Xaero's Minimap

**Optional.** With Xaero's Minimap installed, every [Survey Meter](Instruments.md#survey-meter) reading pins to the map. The pins sit in a waypoint set named **Feedback survey**, one yellow waypoint for each line the meter read: each kind of ore, oil, and the Thaumaturge field anomaly. A pin marks where most of that kind lies, rounded to 8 blocks, not the exact block. The next reading clears the set and fills it again, and a reading that finds nothing leaves it empty.

## Applied Energistics 2

**Optional.** With Applied Energistics 2 installed, two materials exist, and AE2's crystals and dusts are those materials in every recipe and process that reads a material by its properties:

| Material | What it is | Insulation | Piezo coupling |
|---|---|---|---|
| **Certus Quartz** | A quartz-like piezo crystal | ehv | 1.0 |
| **Fluix** | A weaker mixed crystal | hv | 0.7 |

Certus Quartz and Fluix crystals and dusts count as their material. Their blocks, buds and ores do not. Using one opens the material's stats card in JEI, whose item box lists it. Without Applied Energistics 2, neither material exists. Their [attunement capacities](#capacities-of-their-materials) are listed with the other mods' materials.

AE2's own fluid cells already hold Feedback's fluids and gases. Feedback adds nothing for AE2 network storage: it is not part of Feedback's own logistics.

## KubeJS

With KubeJS installed, a pack's server scripts can add [Engineering Table](Engineering_Table.md) recipes and materials.

A shaped Engineering Table recipe is one call: the result, the pattern rows and a key from letters to ingredients.

```js
ServerEvents.recipes(event => {
  event.recipes.feedback.engineering('minecraft:stick', ['A', 'A'], {A: 'minecraft:oak_planks'})
})
```

The recipe also takes these optional keys: `school`, `minigame`, `fit_order`, `carries_circuit`, `made_of` and `cuts_motes`. A recipe that asks for a hand tool or fasteners, and a shapeless recipe, is written with `event.custom({type: 'feedback:engineering', ...})`, using the same JSON as a datapack recipe.

A material is a data file. A script writes one before the mods load, in the same format as the mod's own material files, and every material needs every figure (a material's [attunement capacities](Materials.md#attunement-capacity) can be left to follow from its other figures):

```js
ServerEvents.generateData('before_mods', event => {
  event.json('feedback:material/my_metal', {})
})
```

The shaped recipes the [Crafting Table](Crafting_Table.md) makes from parts are built in and cannot be scripted.

## Artifacts

**Optional.** With Artifacts installed, each of its 48 items (everything but the Mimic Spawn Egg) has an [Engineering Table](Engineering_Table.md#engineering-recipes) recipe. Crafting is a second route: the items also turn up as loot, as Artifacts places them. JEI shows each recipe with its hand tool, [fasteners](Fasteners.md) and treatise. A recipe that spends fasteners takes screws.

Every recipe needs one [treatise](Treatise.md) volume held:

| Treatise volume | Items |
|---|---|
| Mechanical I | Angler's Hat, Bunny Hoppers, Cowboy Hat, Feral Claws, Flippers, Kitty Slippers, Lucky Scarf, Novelty Drinking Hat, Plastic Drinking Hat, Pocket Piston, Rooted Boots, Running Shoes, Snorkel, Snowshoes, Steadfast Spikes, Superstitious Hat, Thorn Pendant, Umbrella, Villager Hat, Whoopee Cushion |
| Mechanical II | Aqua-Dashers, Digging Claws, Fire Gauntlet, Power Glove |
| Chemical I | Antidote Vessel, Cloud in a Bottle, Flame Pendant, Onion Ring, Panic Necklace |
| Materials I | Charm of Sinking, Cross Necklace, Obsidian Skull, Strider Shoes |
| Electrical II | Pickaxe Heater, Shock Pendant |
| Electrical III | Helium Flamingo, Night Vision Goggles, Universal Attractor |
| Experience I | Golden Hook |
| Experience II | Charm of Shrinking, Chorus Totem, Crystal Heart, Eternal Steak, Scarf of Invisibility, Vampiric Glove, Withered Bracelet |
| Experience III | Everlasting Beef, Warp Drive |

Night Vision Goggles, the Universal Attractor, the Helium Flamingo and the Warp Drive each also take a [circuit](Basic_Electronic_Circuit.md). The Eternal Steak is built from an Everlasting Beef.

## Materials from other mods

[Cataclysm](#cataclysm), [Born in Chaos](#born-in-chaos), [Thaumic Bases](#thaumic-bases), [Deeper and Darker](#deeper-and-darker) and [Aether](#aether) each bring materials that exist only with that mod installed.

- The mod's own ingots, nuggets, blocks, plates, gems and dusts of a material, where it has them, count as that material in every process. Using one opens the material's stats card in JEI, whose item box lists it.
- Feedback adds other forms of the material. Each metal gets the [forms](Materials.md#forms) the mod lacks, such as wire, rods and machined parts.
- Black Steel, Thauminite and Resonarium gear from these mods (swords, pickaxes, axes, shovels, hoes, helmets, chestplates, leggings and boots) is converted on the spot into the modular item of that kind in that material, like vanilla tools (see [Old vanilla tools](Tools_and_Weapons.md#old-vanilla-tools)). Other mods' recipes that ask for one of these items accept the converted item.
- A [perk](Material_Perks.md) listed for a material comes with any weapon part made of it.
- **Quality** is the metal's [fastener quality](Fasteners.md#quality).

### Capacities of their materials

What a part of each holds of the seven [attunement elements](Enchanting_Table.md#elements-and-capacity), written side / mirror side. The table also covers the two [Applied Energistics 2](#applied-energistics-2) crystals and the four [relic](Relics.md) sword blades, in the order of the sections here.

| Material | Ember | Brine | Loam | Zephyr | Fulgur | Anima | Umbra |
|---|---|---|---|---|---|---|---|
| Black Steel | 5/5 | 5/5 | 50/5 | 5/5 | 5/30 | 5/5 | 5/5 |
| Ancient Metal | 15/15 | 35/15 | 50/15 | 15/15 | 15/15 | 15/15 | 35/15 |
| Cursium | 10/60 | 10/10 | 10/10 | 55/10 | 10/10 | 10/40 | 10/10 |
| Witherite | 5/5 | 5/5 | 35/5 | 5/5 | 45/5 | 5/65 | 5/5 |
| Ignitium | 70/5 | 5/5 | 40/5 | 5/5 | 20/5 | 5/5 | 5/5 |
| Dark Metal | 5/5 | 5/5 | 30/5 | 5/5 | 5/5 | 5/50 | 5/35 |
| Thauminite | 40/40 | 40/40 | 40/40 | 40/40 | 40/40 | 40/40 | 40/40 |
| Resonarium | 5/5 | 5/5 | 5/5 | 40/5 | 40/5 | 5/5 | 50/5 |
| Soul Crystal | 5/5 | 5/5 | 5/5 | 5/5 | 5/5 | 70/40 | 50/5 |
| Zanite | 5/5 | 5/5 | 45/5 | 25/5 | 5/5 | 5/5 | 40/5 |
| Ambrosium | 35/5 | 5/5 | 5/5 | 30/5 | 5/5 | 45/5 | 5/5 |
| Gravitite | 5/5 | 5/5 | 5/5 | 50/60 | 30/5 | 5/5 | 5/5 |
| Certus Quartz | 5/5 | 5/5 | 5/5 | 5/5 | 50/5 | 5/5 | 45/5 |
| Fluix | 5/5 | 5/5 | 5/5 | 5/5 | 45/30 | 5/5 | 40/5 |
| Holy Sword blade | 25/5 | 5/5 | 5/5 | 5/5 | 5/5 | 60/5 | 5/5 |
| Flaming Sword blade | 70/5 | 5/5 | 25/5 | 5/5 | 5/5 | 5/5 | 5/5 |
| Lightning Sword blade | 5/5 | 5/5 | 5/5 | 25/5 | 70/5 | 5/5 | 5/5 |
| Candy Cane Sword blade | 5/30 | 40/5 | 5/5 | 5/5 | 5/5 | 25/5 | 5/5 |

## Cataclysm

**Optional.** With Cataclysm installed, five metals exist:

| Metal | Hardness | Toughness | Yield strength | Density | Melts at (Tu) | Quality | Perk |
|---|---|---|---|---|---|---|---|
| **Black Steel** | 22 | 80 | 18 | 7.9 | 1450 | 3 | none |
| **Ancient Metal** | 18 | 90 | 12 | 8.6 | 1100 | 3 | none |
| **Cursium** | 70 | 30 | 35 | 3.0 | 2000 | 4 | Featherlight, Chill |
| **Witherite** | 90 | 40 | 40 | 8.0 | 2400 | 4 | Radiant |
| **Ignitium** | 110 | 35 | 60 | 6.5 | 3000 | 5 | Fire aspect |

- Black Steel is **magnetic**, at 90% of iron's magnetism.
- Ancient Metal, Cursium and Ignitium resist corrosion completely.
- Witherite is the best electrical conductor of the five. Its Radiant perk comes without [radioactivity](Radiation.md).
- Ignitium's Fire aspect burns a bare hand holding an Ignitium part, with a flame of **1400 Tu** ([why](Material_Perks.md#why-fire-aspect-burns-you)).
- The Black Steel sword and tools convert to modular items. The Black Steel Targe counts as Black Steel and stays a targe.
- Cataclysm's Cursium and Ignitium gear, the Ignitium elytra chestplate among it, stays Cataclysm's own items with their own abilities.

## Born in Chaos

**Optional.** With Born in Chaos installed, one metal exists:

| Metal | Hardness | Toughness | Yield strength | Density | Melts at (Tu) | Quality | Perk |
|---|---|---|---|---|---|---|---|
| **Dark Metal** | 40 | 25 | 22 | 9.0 | 1800 | 3 | Smite |

The Dark Metal armor and the Sharpened Dark Metal Sword stay Born in Chaos's own items with their own abilities.

## Thaumic Bases

**Optional.** With Thaumic Bases installed, one metal exists:

| Metal | Hardness | Toughness | Yield strength | Density | Melts at (Tu) | Quality | Perk |
|---|---|---|---|---|---|---|---|
| **Thauminite** | 20 | 55 | 13 | 6.8 | 1550 | 3 | none |

Thauminite is **magnetic**, at 60% of iron's magnetism. It is [thaumium](#thaumium-and-aspect-alloys) with a little Praecantatio and Terra essentia. Its tools and armor convert to modular items; its shears count as Thauminite and stay shears.

## Deeper and Darker

**Optional.** With Deeper and Darker installed, two materials exist:

| Material | What it is | Hardness | Toughness | Density | Melts at (Tu) | Perk |
|---|---|---|---|---|---|---|
| **Resonarium** | A piezo composite | 25 | 20 | 3.5 | 1300 | Ring |
| **Soul Crystal** | A brittle gem that holds experience | 70 | 1.5 | 2.8 | 1500 | none |

Both insulate to **HV**.

- The Resonarium Plate is Resonarium's plate, and Feedback adds its ingot, rod and block. It has a piezo coupling of **1.4**. Resonarium tools and armor convert to modular items.
- The Soul Crystal and Soul Dust items are Soul Crystal's gem and dust, and Feedback adds its crystal plate. It is an [Experience](Experience.md) material: an XP Container vial of it has a top level of **40**, higher than echo shard's, and holds more points. Three of either item in a row make three XP Wire, which moves experience faster than echo shard wire and leaks none.

## Energy Fitting

The [Energy Fitting](Energy_Fitting.md) is the one place Forge Energy (FE) leaves a Feedback electrical line. Placed against another mod's machine that takes FE, it hands that machine FE made from the line's current, at a loss. Nothing else in Feedback gives or takes FE.

## Aether

**Optional.** With the Aether installed, three materials exist:

| Material | Kind | Hardness | Toughness | Yield strength | Density | Melts at (Tu) |
|---|---|---|---|---|---|---|
| **Zanite** | gem | 200 | 3 | 10 | 3.95 | 2050 |
| **Ambrosium** | crystal | 30 | 2 | 3 | 2.1 | 420 |
| **Gravitite** | metal | 12 | 40 | 6 | 6.2 | 980 |

- Zanite and Ambrosium are transparent crystals; Zanite is a gemstone.
- Gravitite is **diamagnetic**: it floats over an [Electromagnet](Electromagnet.md).
- The Aether's own ores, blocks, gems and shards count as these materials in every process.
- Zanite and Gravitite tools and armor (swords, pickaxes, axes, shovels, hoes, helmets, chestplates, leggings and boots) are converted on the spot into the modular item of that kind in that material, like vanilla tools (see [Old vanilla tools](Tools_and_Weapons.md#old-vanilla-tools)). A Zanite tool is a Zanite crystal set in an electrum body; a Gravitite tool is plain Gravitite.
- The Holy, Flaming, Lightning and Candy Cane swords convert to a modular sword with the matching [relic](Relics.md) blade.
- The Aether slows tools that are not its own when they dig its blocks. A modular tool whose digging head is made of an Aether material (Zanite, Gravitite, Ambrosium or a relic blade material) digs them at full speed; heads of other materials, such as iron, are slowed.
- The Aether has its own air and warmth: the air is thinner than the Overworld's and thins further with height, and the room temperature is cool at **8 Tu**.

## Other mods

Every Feedback fluid and gas is published under the common fluid tags, so other mods' pumps and tanks accept them. Gases lighter than air are tagged `c:gaseous`, and each fluid has a tag of its own named for it, such as `c:molten_copper`.

### Vanilla blocks in other mods' recipes

Other mods' recipes that ask for one of these vanilla blocks accept Feedback's block in its place, and JEI lists it among the ingredients.

| Vanilla block | Feedback block |
|---|---|
| Furnace, Smoker | Furnace, Smoker |
| Blast Furnace | Crude Blast Furnace |
| Campfire, Soul Campfire | Campfire, Soul Campfire |
| Anvil (any wear) | Anvil |
| Smithing Table, Stonecutter | Smithing Table, Stonecutter |
| Brewing Stand, Enchanting Table | Brewing Stand, Enchanting Table |
| Piston, Sticky Piston | Piston |
| Hopper, Dropper, Dispenser | Hopper, Dropper, Dispenser |
| Note Block | Note Block |
| Observer | Observer |
| Comparator | Fill Gauge |
| Redstone Lamp | Glowstone Lamp |

The biome lists for oil, evaporite and emerald deposits also accept other mods' biomes through the common biome tags (`c:is_desert`, `c:is_plains`, `c:is_mountain`). Ore that generates in Nether stone also generates in other mods' stone tagged `c:netherrack`.
