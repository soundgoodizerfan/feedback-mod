# Pyroelectric Plate

A thin crystal plate instrument that responds to changes in temperature. Mounted on a hot or cold block, it gives a [Controller](Controller.md) a reading for as long as that block warms or cools.

## Crafting

```recipe
feedback:pyro_plate
```

One crystal plate of a pyroelectric material and any two metal wires, anywhere in the grid, make the plate. It carries its crystal's name (a *Tourmaline Pyroelectric Plate*). [Tourmaline](Crystal_Materials.md#gems) is the pyroelectric crystal.

## Using it

[Mount](Instruments.md#mounting-an-instrument) it on a block that has a temperature, such as a [Crucible](Crucible.md), [Boiler](Boiler.md), [Heat Exchanger](Heat_Exchanger.md), kiln or furnace, or on a [Machine Casing](Machine_Casing.md) facing one.

About twice a second it compares the block's temperature with the last reading and keeps how fast it moved, warming or cooling, in Tu per second. A block holding steady at any temperature gives nothing. A plate held in the hand reads nothing.

A [Controller](Controller.md) reads it as a signed *Heating rate* in Tu per second, in steps of **0.5 Tu/s** for tourmaline. Warming is positive, cooling negative. See [Programming](Programming.md).

## How it works

The plate makes charge from change of temperature. A weaker pyroelectric material gives less charge for the same change, so it resolves the rate in coarser steps.

It reports a reading and supplies no power. It shows changes such as a furnace being lit, a vessel being fed cold stock or a [Heating Coil](Heating_Coil.md) being switched off.
