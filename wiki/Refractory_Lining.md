# Refractory Lining

A thicker brick wall that you fit inside a [Crucible](Crucible.md) or a furnace (see [Furnaces](Furnaces.md)). It makes the crucible **heat up and cool down more slowly**.

## Crafting

```recipe
feedback:refractory_lining
```

## Fitting it

Right-click a crucible or a furnace, with the lining. It goes inside, so it doesn't matter which face you click. Each takes **one** lining, and Jade shows "Refractory lining fitted" on a vessel that has one. Breaking the machine, or prying with a [Pry Bar](Pry_Bar.md), gives the lining back.

## What it actually does

A lined crucible behaves like a heavier crucible:

- **Slower to heat up.** It takes longer (and more fuel) to reach temperature.
- **Slower to cool down.** Pull the fire away and it holds its heat much longer.
- **Steadier.** Short flickers in the fire barely show up in the crucible's temperature. That helps a lot with processes that go wrong if the temperature swings or climbs too fast.
- **Slower to respond to a thermostat.** A [Bimetallic Strip](Bimetallic_Strip.md) or [Controller](Controller.md) driving it will overshoot a bit more, because the crucible keeps rising after the heat is cut.

The crucible's final temperature is set by its fire: lined or bare, it settles just under the temperature of the fire beneath it. To get hotter, use a hotter fire. See [Powered Bellows](Powered_Bellows.md).

## Light vs. heavy crucibles

On a **light crucible** (few slots, a thin wall) the difference is dramatic: it roughly doubles how sluggish it is, which puts it partway to a big crucible's steadiness without the size. On a **heavy crucible**, which is already slow, you'll barely notice it.

## When to use it

- A lining suits long holds at a steady temperature and jobs that are ruined by heating too fast.
- It slows jobs where the crucible must heat quickly or cool fast between batches.
