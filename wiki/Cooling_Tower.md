# Cooling Tower Basin

Throws heat away. A **Cooling Tower Basin** set in the wall of an open-topped room makes that room a cooling tower: a heat sink that [Heat Exchangers](Heat_Exchanger.md) can dump heat into, for example from a [Condenser](Condenser.md).

## Crafting

```recipe
feedback:cooling_tower
```

## Building it

Build a box of any full blocks that is open at the top, and set the basin into one of its walls with its face pointing into the box.

- The inside is **3 to 15 blocks** wide, **3 to 15** deep and **2 to 40** high.
- The walls and floor are any solid full blocks.
- A box with a hole in it counts as a tower one block wide and one block high.

## Using it

- A Heat Exchanger against the basin carries heat in from whatever is on its far side.
- Water goes into the basin by bucket or pipe; it holds 4000 mB.
- **Right-click** the basin to read the size of the room, the water in the basin and how much heat it throws away.

## How it works

The tower throws heat away in proportion to the temperature it stands above the air it cools to, to the **floor area** of the room and to the **square root of its height**. A wide tower rejects more than a tall one, and a tall one gains slowly with each block.

- **Dry.** With no water in the basin the tower cools to the air of the place. In the Nether the air is 40 Tu, so a tower there cools only down to that.
- **Wet.** With water in the basin the tower cools to a little below the air, and most of the heat leaves by evaporating water, which the basin uses up. The cooling below the air is strongest in biomes where it rains and weaker in dry biomes.
- Water poured into the basin in the Nether boils away at once, so a wet tower there works as a dry one.

A puff of cloud rises from a tower that is shedding heat.
