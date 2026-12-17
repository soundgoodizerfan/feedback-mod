# Extraction Column

A stack that dissolves a spent fuel rod in hydrochloric acid and recovers its plutonium. It is built from an **Extraction Feed** with **Extraction Stages** stacked on top. More stages recover more of the rod's plutonium than the [thermal-vessel path](Nuclear_Fuel.md#reprocessing).

## Crafting

```recipe
feedback:extraction_feed
feedback:extraction_stage
```

## Building it

Set the Extraction Feed down and stack Extraction Stages straight up on it. The stack needs no controller; with no stage on the feed it still dissolves the rod but recovers nothing.

## Using it

- **Right-click the feed with a [Spent Fuel Rod](Nuclear_Fuel.md#spent-fuel-rod)** to load it. One rod is processed at a time.
- **Hydrochloric acid** goes in by bucket or pipe. The feed holds 4000 mB, and each rod takes **500 mB**.
- A rod takes about **20 seconds** to dissolve. The work waits while the acid is short or the output slot is full.
- **Right-click with an empty hand** to take the plutonium nuggets out. With nothing to take, the click reads the number of stages, the acid and the progress of the rod.

## What it recovers

A rod holds 6 plutonium nuggets. Each stage recovers half of what the stages below it left, so a stack of *n* stages gives on average **6 x (1 - 0.5^n)** nuggets per rod: 3 from one stage, 4.5 from two, about 5.6 from four. A fractional result rolls for the extra nugget.

The nuggets cast into ingots for [Plutonium Fuel Rods](Nuclear_Fuel.md#plutonium-fuel-rod).
