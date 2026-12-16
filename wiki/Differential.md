# Differential

Splits one turning shaft into two axles and shares the speed between them by how hard each axle is to turn. It lets the two wheels of a vehicle go round a corner at different speeds.

## Crafting

```recipe
feedback:differential
```

## Using it

Place it against the shaft that drives it: the input is the face you placed it against. The two axles come out on either side, across the way you look. It works as a full-size block and as a voxel of [finespace](Finespace.md), where it runs at a quarter of the size and mining it returns its mote. A voxel differential cycles its mode by sneak-click like the block, and keeps its share of the input when a [clutch](Clutch.md) toggles or the block turns.

**Sneak-click** it to change the mode. A strip under the crosshair lists open, limited slip and locked with the current one lit.

| Mode | The axles |
| --- | --- |
| Open | The axle that resists less turns faster. A wheel in the air spins while the one on the ground stands. |
| Limited slip | The speeds may differ by only a little: each axle's share of the input stays within **30%** of an even split. |
| Locked | Both axles turn together as one solid axle. |

## How it works

Only the input shaft is joined to the differential. Each axle is a separate run of rotation, so a stalled or overloaded axle does not hold the other one still. See [Rotation](Rotation.md) and [Wheels](Vehicles.md#wheels).

## See also

- [Rotation Adapter](Rotation_Adapter.md): carries full-size rotation into finespace.
- [Vehicles](Vehicles.md): wheels and drive.
