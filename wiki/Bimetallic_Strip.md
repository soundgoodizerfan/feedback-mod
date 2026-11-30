# Bimetallic Strip

Two metals bonded together that bend when they get hot. Clip it to a [Crucible](Crucible.md) and it becomes a **thermostat**: it switches things touching it **on** while the crucible is below its trip temperature and **off** once it's above.

## Crafting

```
A A
B B
```

A is a [foil](Mechanical_Hammer.md) of one metal and B is a foil of another. Any two metals whose [thermal expansion](Materials.md#heat-and-other-figures) differs work, in either row order; a pair that expands almost alike makes nothing. The strip's tooltip names its two metals and its trip point.

## Setting it up

Place it **touching the crucible** and **touching the thing you want switched**, usually the [Clutch](Clutch.md) on your [Powered Bellows](Powered_Bellows.md)' shaft, or a [Valve](Valve.md) in its air line.

- Crucible **below** the trip point: *"Closed - calling for heat"*. Everything it touches is switched **on**.
- Crucible **above** it: *"Tripped - no longer calling"*. Everything it touches is switched **off**.

Jade shows its state and its **trip temperature**.

It only works on a vessel it can reach, which means a crucible. It can't sense through the sealed walls of the [furnaces](Furnaces.md).

## No settings

A strip trips at one temperature, fixed by its metals. The **bigger the difference** in their thermal expansion, the **cooler** it trips. Copper on wrought iron trips at about **1440 Tu**. You can't adjust it, so choose the pair for what you're making and read the tooltip. 1440 Tu is above steel's band (1350–1410), so a copper and wrought iron strip keeps a steel batch safe but not progressing.

## It overshoots, and that's expected

The strip checks once a second, and a crucible keeps climbing for a bit after the air is cut. So a strip-controlled crucible **swings past** the trip point and back. A heavy crucible on full air swings about 20 Tu either side. A light one swings well over 100 Tu, past 1470, where a steel batch burns.

Ways to calm it down, none of which involve a better strip:

- a **heavier** vessel: a crucible with more slots or a thicker wall, or a [Refractory Lining](Refractory_Lining.md)
- **[Insulation](Insulation.md)**
- **less air per stroke** (a short throw on the bellows), or **fewer strokes** (gear the bellows down)

When you need to watch more than one thing, or a different trip point, move up to a [Controller](Controller.md).
