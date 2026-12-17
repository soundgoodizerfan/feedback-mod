# Condenser

Turns steam back into water. It's a [Boiler](Boiler.md) in reverse: the heat the boiler put into the steam comes back out, into the condenser.

It takes any vapor that has a boiling point, not only steam, and gives back that vapor's liquid. [Unstable Solvent Vapor](Liquid_Teleportant.md#unstable-solvent) condenses to Unstable Spatial Solvent, below 160 Tu. It holds one liquid at a time: while its tank holds one kind, a vapor that condenses to another waits until the tank is drained.

## Crafting

```recipe
feedback:condenser
feedback:copper_tubing
```

## Using it

It **pulls steam from anything touching it**, the way a [Steam Engine](Steam_Engine.md) does. It takes steam of any temperature, live or an engine's exhaust. It offers its **water** to anything that draws from it: a [Pump](Pump.md), a bucket, another mod's pipe.

Both tanks hold 1000 mB.

## Cooling

Condensing gives heat back. Every mB of steam it condenses warms the condenser, and it **only condenses while it's below boiling (120 Tu)**. At boiling point it condenses nothing at all.

- At full speed it condenses **10 mB a tick**, one engine's exhaust.
- Left on its own it can only lose heat to the air, and that's slow: it settles near boiling and trickles about **a quarter of an mB a tick**.

So **the heat has to be carried away.** Anything that takes heat out of a block works. A [Heat Exchanger](Heat_Exchanger.md) to something cold does, and so does a Heat Exchanger to the **boiler itself**, which hands the heat back to where it came from.

## Joined condensers

Condensers that touch [join](Joined_Blocks.md) into one condenser. The tanks and mass add, and the rate and the heat it sheds to the air grow with the faces that touch nothing, so a bigger condenser takes more exhaust in a tick. A condenser on top of a column's last tray is that column's top and does not join.

## Closing the loop

Boiler → Steam Engine → Condenser → Pump → Boiler.

The engine's exhaust goes to the condenser, the pump sends the water back to the boiler, and a heat exchanger between the condenser and the boiler recovers the heat. Built that way, the boiler runs on the returned water without further buckets.

## On top of a column

A condenser placed directly on top of the last tray of a [Fractionating Column](Fractionating_Column.md) joins the column as its top. Its body temperature sets how cold the top of the column is, so a well-cooled condenser sharpens every cut.
