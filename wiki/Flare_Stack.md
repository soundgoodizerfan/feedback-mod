# Flare Stack

Burns off surplus gas from a line that makes more than you use. A burned gas stays out of the air, where a leaked one is a [hazard](Hazards.md).

## Crafting

```recipe
feedback:flare
```

## Using it

The flare is a slim iron stack on a flat base plate, with a copper feed pipe low on one side. A flame shows at the top while it burns.

Run a [Pipe](Pipe.md) to it (or a [Gas Tank](Gas_Tank.md)'s outlet). It holds **4000 mB** and burns **20 mB a tick** of whatever it holds, steadily, whatever the fluid is. While it burns it is **lit**: it gives off light and flame, and a lit flare **counts as an open flame**: a cloud of fuel vapor that drifts onto it goes off.

A line that makes gas faster than 20 mB a tick fills the flare and then backs up along the line. Put a [Gas Tank](Gas_Tank.md) ahead of it to ride out surges, or fit more than one.

A flare makes no power. A [Gas Turbine](Gas_Turbine.md) or a [Fluid Burner](Fluid_Burner.md) burns gas for work.
