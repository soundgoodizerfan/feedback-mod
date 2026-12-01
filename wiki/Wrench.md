# Wrench

Turns a placed block without breaking it.

## Crafting

```recipe
feedback:wrench
```

The wrench is hammered hot: all four ingots are one metal, each at that metal's working temperature, and a [Hammer](Hammer.md) or another striking hand tool does the work, losing one point of wear. The metal needs a hardness of 8 St or more (iron, bronze and steel qualify; copper and lead do not). Heat the ingots in a furnace or [Firebox](Firebox.md) first; a cold ingot makes nothing.

## Use

- **Right-click** a block to turn it a quarter turn around the face you clicked, clockwise as you look at that face.
- **Sneak-right-click** turns it the other way.

The face you click is the axle the block turns on. So clicking the top of a block spins it like a turntable; clicking a side tips it over.

- A block that faces somewhere (an [Engine](Engine.md), a [Dynamotor](Dynamotor.md)) turns its facing. If the block can't face the way a quarter turn would point it (one that only faces sideways, turned onto its back), the wrench skips ahead to the next way it can face.
- A block that lies along an axis (a [Shaft](Shaft.md), a log) swings to a new axis.
- A block facing straight along the axle keeps its facing.
- A block with no direction at all is left alone.

On a voxel of [finespace](Finespace.md#making-finespace) the wrench turns the voxel under the cursor by the same rules, keeping its look, wear and any hosted machine. Joints do not turn.

Shafts and wires reconnect at once: a turned shaft joins whatever it now points at, and leaves what it pointed at before.

The wrench takes the click before the block does, so wrenching an engine turns it and leaves it switched as it was.

The wrench also takes a **[Lift](Vehicles.md#the-lift)** apart quickly: mine it with the wrench and it comes off in a moment.
