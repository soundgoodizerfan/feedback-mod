# Ender Port

One end of a bonded pair. An item put into one port comes out of its partner, wherever that is, as long as both ends are loaded.

## Crafting

```recipe
feedback:ender_port
```

A [Synthetic Pearl](Synthetic_Pearl.md) works in place of the Ender Pearl, and the plates can be of any metals, in any arrangement. The two ports from one craft share one bond. A port works only with its own twin.

## Using it

- Put items into a port with a hopper, a [Belt Funnel (Output)](Belt_Modules.md#belt-funnel-output) or a [tube station](Tube_Station.md)'s output; the partner pushes them into any inventory beside it.
- One stack crosses per second at most, and only while the partner's output is empty.
- **Right-click** a port to read its tank of liquid teleportant, whether its chunk is anchored and the state of its partner.
- With [Jade](https://modrinth.com/mod/jade) installed, looking at a port shows the same without a click: whether it is paired, how many blocks away its partner is, its teleportant level in mB and whether its chunk is anchored.
- A pair moves only so much mass per minute. A stack heavier than the whole allowance is dropped on top of the port.
- Each crossing costs [Liquid Teleportant](Liquid_Teleportant.md) from the port's tank, which a pipe fills: more for heavier items and for longer distances.
- Shulker boxes, [Shulker Shells](Vanilla_Changes.md#shulker), items that hold fluid and [pods](Carrier.md#pod) cannot cross.
- A shulker box placed beside either port blocks the pair.

## Running dry

A pair that has carried something recently and then runs out of teleportant destabilizes: the stack waiting in the port is lost, and creatures and items near the port may hop a short random distance, as with chorus fruit. An unfed pair holds its items.

## Finding the other end

A [Tuned Eye](Tuned_Eye.md) tuned to a port reads the distance, direction and height of its partner. A [Data Port](Data_Port.md) is a bonded pair that carries data.

## Chunk Anchor

Use a Chunk Anchor on a port to keep its chunk loaded, so the pair works while nobody is near. Without one, the pair pauses whenever an end is in an unloaded chunk. The anchor is used up, and breaking the port loses it.

```recipe
feedback:ender_anchor
```

## See also

- [Guide: Moving Items](Guide_Moving_Items.md): setting up a pair, with belts and tubes
