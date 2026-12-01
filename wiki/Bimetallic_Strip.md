# Bimetallic Strip

Two metals bonded together that bend when they get hot. Clip it to a [Crucible](Crucible.md) and it becomes a **thermostat**: it switches things touching it **on** while the crucible is below its trip temperature and **off** once it's above.

## Crafting

```recipe
feedback:bimetallic_strip
```

The two foils may be of any two metals whose [thermal expansion](Materials.md#heat-and-other-figures) differs; a pair that expands almost alike makes nothing. The strip's tooltip names its two metals and its trip point.

## Setting it up

Place it **touching the crucible** and **touching the thing you want switched**, usually the [Clutch](Clutch.md) on your [Powered Bellows](Powered_Bellows.md)' shaft, or a [Valve](Valve.md) in its air line.

- Crucible **below** the trip point: *"Closed - calling for heat"*. Everything it touches is switched **on**.
- Crucible **above** it: *"Tripped - no longer calling"*. Everything it touches is switched **off**.

Jade shows its state and its **trip temperature**.

It only works on a vessel it can reach: a crucible, an Improved Furnace or an Improved Blast Furnace. It can't sense through the sealed walls of the other [furnaces](Furnaces.md#sealed-vs-open).

## Trip temperature

A strip trips at one temperature, set by its metals. The **bigger the difference** in their thermal expansion, the **cooler** it trips. Copper on wrought iron trips at about **1440 Tu**. It cannot be adjusted: choose the pair for what you are making and read the tooltip. 1440 Tu is above steel's band (1350–1410), so a copper and wrought iron strip keeps a steel batch safe but not progressing.

## Overshoot

The strip checks once a second, and a crucible keeps climbing for a bit after the air is cut. So a strip-controlled crucible **swings past** the trip point and back. A heavy crucible on full air swings about 20 Tu either side. A light one swings well over 100 Tu, past 1470, where a steel batch burns.

Ways to reduce the swing:

- a **heavier** vessel: a crucible with more slots or a thicker wall, or a [Refractory Lining](Refractory_Lining.md)
- **[Insulation](Insulation.md)**
- **less air per stroke** (a short throw on the bellows), or **fewer strokes** (gear the bellows down)

A [Controller](Controller.md) can watch more than one thing and switch at a temperature you choose.
