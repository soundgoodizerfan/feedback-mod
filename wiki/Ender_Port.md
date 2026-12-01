# Ender Port

One end of a bonded pair. An item put into one port comes out of its partner, wherever that is, as long as both ends are loaded.

## Crafting

```recipe
feedback:ender_port
```

A [Synthetic Pearl](Synthetic_Pearl.md) works in place of the Ender Pearl, and the plates can be of any metals, in any arrangement. The two ports from one craft share one bond. A port works only with its own twin.

## Using it

- Put items into a port with a hopper, a belt or a [tube station](Tube_Station.md); the partner pushes them into any inventory beside it.
- **Right-click** a port to read its tank of liquid teleportant, whether its chunk is anchored and the state of its partner.
- With [Jade](https://modrinth.com/mod/jade) installed, looking at a port shows the same without a click: whether it is paired, how many blocks away its partner is, its teleportant level in mB and whether its chunk is anchored.
- A pair moves only so much mass per minute. A stack heavier than the whole allowance is handed back.
- Each crossing costs [Liquid Teleportant](Liquid_Teleportant.md) from the port's tank, which a pipe fills: more for heavier items and for longer distances.
- Shulker boxes, items that hold fluid and [pods](Carrier.md#pod) cannot cross.
- A shulker box or [Shulker Shell](Vanilla_Changes.md#shulker) beside a port blocks pairing.

## Running dry

A pair that has carried something recently and then runs out of teleportant destabilizes: the stack waiting in the port is lost, and creatures and items near the port may hop a short random distance, as with chorus fruit. An unfed pair holds its items.

## Finding the other end

A [Tuned Eye](Tuned_Eye.md) tuned to a port reads the distance, direction and height of its partner. A [Data Port](Data_Port.md) is a bonded pair that carries data.

## Chunk Anchor

Use a Chunk Anchor on a port to keep its chunk loaded, so the pair works while nobody is near. Without one, the pair pauses whenever an end is in an unloaded chunk.

```recipe
feedback:ender_anchor
```
