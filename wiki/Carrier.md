# Carrier

The capsule that rides a [Pneumatic Tube](Pneumatic_Tube.md). A carrier holds four stacks of items and a color **address** that [junctions](Pneumatic_Tube.md#tube-junction) route by. The Magnetic Carrier and the Pod are its variants.

## Crafting

```recipe
feedback:carrier
```

## Using it

A [Tube Station](Tube_Station.md) fills carriers. Stock carriers in it: the station packs items into one, stamps its address, and sends it into the tube. A carrier arriving at a station is emptied into the station's output.

The address is a dye color. Junctions route by the address alone, whatever the contents. A heavy load slows a carrier.

Breaking a tube block with a carrier or pod in it drops the carrier or pod with no address, ready to stock in a station, and drops any load separately.

## Magnetic Carrier

A carrier with a magnetic plate. A [Linear Motor Ring](Pneumatic_Tube.md#linear-motor-ring) drives it through a tube block at twice the speed; elsewhere it rides like a plain carrier.

```recipe
feedback:magnetic_carrier
```

## Pod

A one-seat capsule for a wide-bore run.

```recipe
feedback:pod
```

- Stock a pod in a tube station, then **right-click the station with an empty hand** to board.
- **Sneak** to leave: you step out beside the tube. At the far station you are set on top of it.
- Only players ride.
- A pod needs wide-bore tube all the way. It is slower than a carrier at the same pressure and slows further in bends and vertical runs.
- If a chunk on the path is not loaded, the pod waits for it.
