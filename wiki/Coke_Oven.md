# Coke Oven

The coke oven is a closed box of brick with a fire under its floor. It chars whole stacks of logs into charcoal or **Hard Charcoal** and bakes coal into **Coke**, and it collects the tar that comes off. It is crafted at a plain crafting table.

## Crafting

```recipe
feedback:coke_oven_controller
feedback:coke_oven_hatch
feedback:coke_oven_tap
```

## Building it

Build a closed box of wall blocks and set the **Coke Oven Controller** into any wall cell with its face turned in.

- The inside is **3 to 7 blocks** wide, **3 to 7** deep and **2 to 7** high.
- The floor, the four walls and the roof are solid blocks, each made of a material that has a service temperature (brick, stone, metal and the like). Brick walls hold about **1000 Tu**.
- The inside is empty.
- The controller, the Hatch and the Tap count as wall blocks. So does a [Damper](Damper.md): shut it is wall, and open it lets heat out of the box.

When the box is not whole, Jade shows "Not a sealed oven: open to the air".

## Using it

- **Right-click the controller with logs or coal** to load whole stacks into free charge slots. **Right-click with an empty hand** to open its screen: charge slots, a heat gauge and a tank gauge, laid out like the [Crucible](Crucible.md#using-it).
- Every floor cell gives one charge slot. A whole stack in a slot is processed together and finishes together; a heavier charge heats slower.
- The **Coke Oven Hatch** is a wall block. A hopper or belt against it inserts and extracts whole stacks of charge, finished or not.
- The **Coke Oven Tap** is a wall block. A pipe or tank against it draws the tar; nothing can be pumped in.
- Jade shows "Coke oven, sealed" and the weakest wall block with its wear.

## Heat

Put fire under the floor: a [Firebox](Firebox.md), a [Campfire](Campfire.md) or any other source that heats the floor cells. The box loses heat through its surface, so more fire reaching the floor settles it hotter as well as faster.

About one wood fire under a 3x3 floor gives the charcoal band. Several coal or charcoal fires give coke heat. Charcoal fuel in a single firebox on a small oven runs near 700 Tu, which makes hard charcoal from logs. A [Thermometer](Instruments.md#thermometer) reads the box.

## Recipes

| Charge | Heat | Holds for | Gives per item |
| --- | --- | --- | --- |
| Logs | 300 to 500 Tu, best near 400 | 1200 ticks | Charcoal and 20 mB Wood Tar |
| Logs, two per result | 500 to 900 Tu, best near 700; spoils at 1100 Tu | 1800 ticks | [Hard Charcoal](#hard-charcoal) and 40 mB Wood Tar |
| Coal | 900 to 1300 Tu, best near 1100; spoils at 1500 Tu | 1800 ticks | Coke and 25 mB [Phenolic Resin](Polymer_Materials.md#phenolic-resin-and-its-plastics) |

Logs held past 1100 Tu become [Charred Remains](Heat.md#failed-batches).

The run is airless only while the box is sealed. A hole, a missing roof or a worn-out wall makes it an open vessel: it cools and nothing chars.

## Wall limit

The oven can run only as hot as its weakest wall block stands. A wall block past its service temperature wears, and the weakest one breaks, which opens the box. Replace it with a block that stands more heat, or run the oven cooler. See [Smeltery](Smeltery.md#wall-limit-and-breaches) for how a worn wall looks.

## Wood Tar

**Wood Tar** is a fluid from charring logs, in the oven's tank and also in the tank of a [Kiln or Annealing Furnace](Furnaces.md#charcoal), 20 mB a log.

## Hard Charcoal

**Hard Charcoal** is logs charred past charcoal's band, two logs to one piece. It is a fuel between charcoal and coke: it burns at 1285 Tu for 2 min in a [Firebox](Firebox.md#fuels), and it supplies the carbon of [steel](Steel.md#making-it) like charcoal. Open a [Damper](Damper.md) in the wall to hold the oven in the charcoal band when the fire runs hot, or leave it shut to reach this one.

## Coke

**Coke** is a fuel that burns at 1350 Tu for 2 min 40 s in a [Firebox](Firebox.md#fuels). It also supplies the carbon of [steel](Steel.md#making-it) in place of charcoal. A bellows lifts a coke fire past the steel window, so air still needs managing ([Guide: Making Steel](Guide_Making_Steel.md)).
