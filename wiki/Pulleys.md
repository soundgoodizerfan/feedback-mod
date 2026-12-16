# Pulleys and Belt

Send [rotation](Rotation.md) between two shaft lines **without connecting them with a shaft**, even a good distance apart. An overloaded belt **slips**, where an overloaded shaft line stalls.

## Crafting

```recipe
feedback:small_pulley
feedback:large_pulley
feedback:belt
```

## Linking

1. Put a pulley on each shaft line. A pulley sits on a shaft like a [cog](Cogs.md).
2. Hold the **Belt** and right-click the first pulley. A chip left of the crosshair says *"Linking from"* and the pulley's name, and a dashed line runs from that pulley to where you aim.
3. Right-click the second pulley: the belt is fitted and the chip goes away.

The belt item isn't used up. Linking a pulley to a new partner replaces its old belt. Pulleys can be up to **16 blocks** apart; further and you'll get *"Could not fit a belt there."*

## Speed

A large pulley driving a small one speeds things up, and a small one driving a large one slows them down, by less than a pair of cogs would. The torque follows the radii the other way: a small pulley driving a large one gives it more torque at less speed, and the driven side's load on the driving run scales with the radius ratio.

## Slipping

A belt can carry **60 Su**, less than a full [Mechanical Hammer](Mechanical_Hammer.md)'s 80. Ask more of it and the belt **slips**: the driving side keeps turning normally, and the driven side runs **slower**.

A belt **wears** only while slipping. A worn belt carries less and slips sooner, down to 30% condition. Under 60 Su it does not wear.

## Pulleys in finespace

Both pulley items can be placed as voxels of [finespace](Finespace.md). A pulley voxel runs as the full-size pulley at a quarter of the size, and mining it returns its mote.

Any pulley belts to any other: block to block, block to voxel in either click order, and voxel to voxel in one cell or across cells. Use the **Belt** on one pulley and then on another. Two voxels belt together only when they belong to one build, and the belt is drawn as two dark lines. A voxel pulley counts a quarter of the block pulley's radius, so it turns faster than the block pulley it is belted to. A [Lift](Vehicles.md#the-lift) carries its belts along.

A belt slips and wears the same way at either end, and the wear shows in the pulley's condition. Breaking one pulley frees the other.

## Limitations

- The driven side should have **no source of its own**. If both lines already have their own power, the belt does nothing.
- A belt doesn't merge the two lines. Each side can be overloaded or slowed independently.
