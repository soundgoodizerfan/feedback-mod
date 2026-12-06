# Electromagnet

A machine that runs on [electricity](Electricity.md). While it's powered, it pulls nearby dropped items of a magnetic metal toward itself and pushes dropped items of a diamagnetic material away.

## Building it

Draw it at the [Blueprint Table](Blueprint_Table.md) (pick *Electromagnet* in the type row); the turns are set there, along with the core shape and addon. It needs Electrical Treatise II: Coils and Magnets ([Treatise](Treatise.md)). Shape a **Magnet Core** from a metal ingot at the [Smithing Table](Smithing_Table.md), then assemble it at the [Engineering Table](Engineering_Table.md) with two [fasteners](Fasteners.md); the Electromagnet Blueprint in the blueprint slot judges the fit against your drawing. The magnet comes out with the design of the core, and the blueprint is kept.

The core has one measure, the **turns**, from 50 to 150 percent (100 by default). More turns pull harder and draw more current, up to what the core's metal carries (the **Carries** bar on the Blueprint Table); a magnet that would draw more is held to that. The core's metal sets the pull too: the higher the metal's [magnetism](Materials.md#magnetism), the harder it pulls, and a non-magnetic core pulls weakly. Its **shape** trades pull against reach:

| Core | Pull | Reach |
| --- | --- | --- |
| Bar | standard | standard |
| Horseshoe | 1.4 times | 0.7 times |
| Pot | 1.8 times | 0.5 times |

**Addon.** A **yoke** (plate) is an optional piece that closes the magnetic path and adds to the pull. It must be a magnetic metal. The higher its magnetism and the lower its core loss, the more it adds.

## What it pulls

Anything on the ground made of a **magnetic** material, such as iron, steel, cast iron, nickel, cobalt or netherite, in any form. That means ingots, nuggets, plates, rods, scrap, swarf, dust, raw iron. Each is pulled in proportion to its [magnetism](Materials.md#magnetism): iron hardest, nickel at under a third of that. (Assembled [tools and armor](Tools_and_Weapons.md) are not pulled.)

A magnet over a mixed pile drags the iron and steel out, **sorting items by what they are made of**. Items that are neither magnetic nor [diamagnetic](#what-it-pushes), such as stone and wood, stay where they are. A magnetic item hotter than its material's Curie temperature (770 Tu for iron and steel) is not pulled.

It moves only items lying on the ground. To collect them, put a hopper under where they end up.

## What it pushes

Dropped items made of a **diamagnetic** material (bismuth above all, then graphite, and weakly gold, silver, lead, cadmium, zinc and copper; see [Materials](Materials.md#diamagnetism)) are shoved away from a powered magnet and slightly upward, harder the higher the material's diamagnetism and the stronger the field. The magnet gives a faint hum and sparks while it does. With **Scatter** the magnet pulls them in.

A powered magnet also lets [Levitation Plates](Levitation.md#levitation-plate) float above it, humming faintly while a plate stands within 3 blocks above it, and takes the drag off a shaft, flywheel or bearing fitted with a [Levitation Sleeve](Levitation.md#levitation-sleeve). The magnet hums faintly while a sleeved shaft or bearing touching it is held off, as it does for a plate.

## Separating ore

Crushed ore or dust of a **magnetic** ore (such as magnetite) lying within about a block and a half of a powered magnet sheds its host rock. Each unit the magnet can tell from its rock splits into a **Concentrate**, which clings to the magnet, and a **Tailings**, which falls away and is not pulled; a unit it cannot tell stays to be pulled again. It works on a handful of units at a time. See [Ore Processing](Ore_Processing.md#separating).

## Power

Connect it to a [Galvanic Cell](Galvanic_Cell.md) or an [Electrostatic Generator](Electrostatic_Generator.md) with [Copper Cable](Copper_Cable.md), or place it touching one.

How hard and how far it pulls depends on how much power actually reaches it:

A standard core (100 percent turns) is rated for the **LV** band at **1 A**; the rating's current follows the turns. Its strength is the share of an LV packet it receives **times** the share of that current it gets, and at full strength it reaches **4 blocks**.

- **On a single Galvanic Cell** (LV, 1 A) it pulls at full strength, with a short run of cable.
- **On an Electrostatic Generator pulse** (HV) it pulls at full strength too, but the pulse is a band over its rating and wears it (see [Wear](#wear)).
- **At the end of a long cable run**, which shrinks the packet, or **sharing a source with more magnets than the source can feed**, it gets weaker.

An underpowered magnet pulls weakly and takes no wear. If one seems sluggish, look at it with Jade: *"Starved"* means it isn't getting enough current. A [Galvanometer](Instruments.md#galvanometer) shows exactly how much it's getting compared with how much it wants (1 A).

Power stops at a magnet: it does not pass through to whatever is on the other side. Give each magnet its own cable.

## Wear

A magnet run within its ratings takes no wear. Feeding it **a band above LV** heats it up and permanently weakens it, faster the further over (each band over is four times the packet), down to half strength. Current past what its winding carries wears it the same way. A fine-wound [Dynamotor](Dynamotor.md) at a steam engine's speed makes MV, so keep magnets on LV.

You can check a magnet's condition with [Calipers](Instruments.md#calipers), but only while it's switched off.

## Tips

- Put the magnet a block or two above a hopper line, and dropped iron gathers over the hopper.

## Attunements

**Lode** on the magnet core reaches further, **Scatter** throws magnetic items away and pulls diamagnetic ones in; **Ward** and **Mend** handle its overload wear, and the yoke takes **Conduct** and **Baffle**. See the [Enchanting Table](Enchanting_Table.md#on-a-machine) page.
