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

Both pulley items can be placed as voxels of [finespace](Finespace.md). Use the **Belt** on one pulley voxel and then on another: *"Pulley selected,"* then *"Belt fitted."* Two voxels belt together when they are up to **16 blocks** apart. The belt is drawn as two dark lines. It slips and wears the same way as a full-size belt. A [Lift](Vehicles.md#the-lift) carries its belts along.

A pulley in finespace can also be belted to a full-size pulley block: select one, then the other. The belt is drawn through the world. A pulley in finespace counts a quarter of the block pulley's radius, so it turns faster than the block pulley it is belted to.

## Limitations

- The driven side should have **no source of its own**. If both lines already have their own power, the belt does nothing.
- A belt doesn't merge the two lines. Each side can be overloaded or slowed independently.
