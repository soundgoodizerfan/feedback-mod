# Tube Station

The loading and unloading point of a [tube](Pneumatic_Tube.md) run. Items go in, are packed into a [carrier](Carrier.md) stamped with an address and sent into the tube the station faces; arriving carriers are emptied out.

## Crafting

```recipe
feedback:tube_station
```

## Using it

The station is a wrought iron plate box with an open copper tube mouth on the side it faces. It faces the tube it loads into, in any of the six directions: place it by clicking that tube.

- **Feed it** with a [Hopper](Hopper.md), or with a [Belt Funnel (Output)](Belt_Modules.md#belt-funnel-output) aimed at it. It has four load slots. It packs a carrier when all four hold something, or after about a second with nothing added, if it has a carrier in stock and the tube at its mouth is empty.
- **Weight.** The station packs a load whatever it weighs. A carrier too heavy for the [bore](Pneumatic_Tube.md#kinds) sticks in the tube.
- **Stock it**: use carriers on the station. It holds up to **16** empty carriers of one kind with no address, and separately one pod. A carrier dropped by a broken tube keeps its address, and the station refuses it.
- **Use a dye** to set the address, the color stamped on every carrier it sends. **Sneak with both hands empty** to clear it.
- Arriving carriers empty into an output buffer that pushes into inventories on every side but the mouth. The empty carrier joins the stock and stays there.
- A loaded carrier waits in the tube until the output is empty. A carrier or pod the stock cannot take, because it is full or holds the other kind of carrier, waits there too.
- A hopper or [input funnel](Belt_Modules.md#belt-funnel-input) pulling from a station takes its carriers and pod once the output is empty.
- **Right-click** with an empty hand to board a stocked [pod](Carrier.md#pod), or to read the station's state if there is none.

## Sorting at the station

Sorting happens at the station. With a stage set by a **Sort Gauge**, the station reads each unit and sends it to one address if it is in the chosen band and another if not. Units with the same address share a carrier.

**Sort Gauge**:

```recipe
feedback:sort_gauge
```

Hold the gauge or dye in the main hand.

- **Use the gauge on a station** to add a first stage, then to step the last stage through the bands and on to the next property: magnet, sheen, density, hardness, grip, kind, heat, size. A use after the last size band removes the stage. The gauge stays in your hand.
- **Sneak and use it** to add a stage, or to clear the stages when full.
- **Sneak and use a dye** on a station with a stage to set the **in-band address**, for units that are in the band. With no stage, this sets the plain address.
- **Use a dye** without sneaking to set the address for everything else.

## Sorting Station

A station with up to three sort stages. Each stage reads one of the gauge's properties, and a unit must pass it: an electromagnet reads magnetism, an optical head sheen, a weigher density and size, a spark and flame test kind, and a plain reader hardness, grip and heat. A unit that passes every stage goes to the in-band address; a unit it cannot place goes to the **reject address**. To set that, hold a dye in the off hand with the main hand empty and use the station without sneaking. It runs at the pace of its slowest stage: a weigher is the slowest, then the optical head, and the others are the quickest.

```recipe
feedback:sorting_station
```

The readers share the weaknesses of the [belt sorters](Belt_Modules.md#sorting).

## Sorting by kind

The gauge's **Kind** property sorts units as metallic, stony, granular, organic, polymer or other. A station does it by a **spark and flame test**, which is a guess made from a sample and is noisy even on a plain case. Some stock fools it:

- an **alloy** gives muddy sparks;
- a **soft metal** gives no sparks at all;
- a **polymer**, or an organic that does not char, reads like the wrong kind, as does a **mineral that burns** (coal, say);
- a **plated** stack hides what is under the plating.

A Sorting Station reads kind more cleanly. JEI's **Separation** card shows a **Spark and flame test** row for each material: *Reads true*, *Muddy (an alloy)* or *Fooled (soft metal, look-alike)*.
