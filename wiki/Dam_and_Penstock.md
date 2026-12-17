# Dam and Penstock

A water-powered [rotation](Rotation.md) source built as a vertical stack: a **Turbine House** at the bottom, **Penstock** blocks above it and a **Dam Intake** on top. The taller the stack, the more power it gives.

## Crafting

```recipe
feedback:turbine_house
feedback:penstock
feedback:dam_intake
```

## Building it

Place the Turbine House with its shaft running out of both sides, stack Penstock blocks straight up on it and put the Dam Intake on top. The stack needs no controller.

The intake needs **water** against it: a water block on any side or on top.

## How it works

The runner turns at **120 RPM** and supplies **12 Su** for each block of head. The head is the number of blocks from the house up to the intake, the intake included. A house with no intake, or an intake with no water, gives nothing.

Connect a shaft to either side of the Turbine House. See [Rotation](Rotation.md) for gearing and loads.
