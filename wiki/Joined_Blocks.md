# Joined Blocks

Blocks of the same kind that touch merge into one machine. The [Boiler](Boiler.md), [Gas Tank](Gas_Tank.md), [Pressure Vessel](Pressure_Vessel.md), [Condenser](Condenser.md), [Thermal Store](Thermal_Store.md), [Ice Box](Ice_Box.md), [Heat Exchanger](Heat_Exchanger.md), [Galvanic Cell](Galvanic_Cell.md), [Crystal Bank](Experience.md#crystal-bank), [Pallet Rack](Pallet_Rack.md) and [Thermal Sourcelink](Thermal_Sourcelink.md) join this way, and [Fireboxes](Firebox.md#merged-hearths) join side by side.

## What joins

- Blocks join across all six faces. A group is cut into full cuboids of at most **64** blocks; a block that does not complete a cuboid works as a smaller one, down to a single block.
- One block of the cuboid runs the machine and the others pass their tanks, heat and connections to it. A pipe, bucket or probe on any block reaches the whole machine.
- Blocks of different shell metals or variants join.

## Volume and surface

A joined machine stores in proportion to its blocks and loses through the faces that touch nothing. A 4 by 4 by 4 cuboid holds 64 blocks of contents and exposes 96 faces; the same 64 blocks in a row of 64 expose 258. Big compact machines hold heat, cold and pressure better than long thin ones.

## Breaking and bursting

- Breaking one block takes only its share of the contents with it; the rest stays in the machine.
- A joined vessel that bursts bursts as a whole, at the lowest danger line of any block in it. The blast grows with the cube root of the number of blocks, and every block breaks.

## See also

- [Hazards](Hazards.md#steam): steam and bursts.
