# Rotary Bearing

Turns whatever you build in front of it, as one piece, at the speed of the shaft behind it. It is how an arm, a rotor, a wheel or a sail spins on a line of [rotation](Rotation.md), and in finespace it is a hinge that a card can steer.

## Crafting

```recipe
feedback:rotary_bearing
```

## Using it

Place it against the end of a [Shaft](Shaft.md), the face of a [Gearbox](Cogs.md#gearbox) or a [Cog](Cogs.md); it points away from the face you click. Clicked onto or beside finespace, it goes at a [quarter-block step](Finespace.md#full-size-joints-beside-finespace). Its back joins that block the way a shaft end does. Build in front of it with ordinary blocks and [finespace](Finespace.md). The plate on its front turns with the piece it holds, in both sizes.

- **Right-click it with an empty hand** to take everything built in front of it, joined block to block, as one piece. It turns with the shaft: *"Assembled: it turns with the shaft."* A [welded](Weld_Tool.md#what-a-weld-changes) block in front takes its weld group alone.
- **Right-click it again** to put the piece back as blocks where it started, at the nearest quarter turn about its axis. A piece made of finespace goes back only unturned: turn it back first, or you are told *"Turn it back first: the blocks on it would not line up with the grid."* A piece that carries another bearing needs that bearing's piece put back first: *"Put back what its bearings carry first."*

The piece can hold up to 1024 blocks. A bigger build, or one touching the ground or something that is not part of it, is refused: *"Too big, or it touches the ground."* With nothing in front, and no [other body](#a-second-bearing) there, you see *"Nothing in front of it to turn."* If a block stands where one of the piece's blocks would go back, putting it back is refused: *"Something stands where a block would go back."*

## How it works

The piece speeds up and slows down with the network: a heavy piece makes the whole line slower to change speed, and the bearing is what holds it to the shaft's turn. A [Coupling Sleeve](Coupling_Sleeve.md) fitted to a bearing placed on the block grid takes the piece out of the line's inertia and gears it to the shaft instead, so the piece and the line push on each other. The bearing costs the network **0.2 Su per RPM** of friction. A [Levitation Sleeve](Levitation.md#levitation-sleeve) fitted to it cuts that friction, and a free bearing's damping, by up to 90 percent while a powered [Electromagnet](Electromagnet.md) touches it.

A bearing also works on something that moves. Put one on a car or on the arm of another bearing and the part it turns pushes back on what carries it. Put back the outermost arm first.

Breaking the bearing puts its piece back into the world as blocks, as a click would. The piece is let go only if something blocks the put-back or it carries a piece of its own.

## A second bearing

A piece can be supported at two points. Assemble it with one bearing, then use a second bearing that has empty space directly in front of it where a block of that body now is. The second bearing hinges the body as it stands: *"Assembled: it turns with the shaft."* Using it again lets go. A bearing that faces into a build is left in place when another bearing takes the build, so you can set up both ends before assembling. This works full-size and in finespace.

## Bearings in finespace

A Rotary Bearing can be a voxel of [finespace](Finespace.md), used with an empty hand. It turns the voxels joined to its front face, or only the touching members of the front voxel's [weld group](Weld_Tool.md); the rest of their cell stays. Putting back lands the voxels at the nearest quarter turn. A piece can hold up to 16384 voxels. Several spinning arms fit in one block as long as their voxels do not meet. Breaking the voxel puts its voxels back, as a click would.

When the bearing is inside a body, full-size blocks touching the arm join it. Putting back lands them only at turns that put them on the grid; otherwise the message says to turn it back first. A [Joint Link](Joints.md#joint-link) holds another lifted body to a bearing voxel.

### Roles

Before assembling, **sneak-use** the bearing with an empty hand to cycle its role; the message names it.

| Role | What the piece does |
| --- | --- |
| 0 | Turns at the shaft's speed. A card can brake it through the **Brake** channel. |
| 1 | Steers: a program sets its angle through the **Angle** channel. |
| 2, 3, 4 | Roll, pitch and yaw [control surface](Vehicles.md#control-surfaces): a program sets its angle. |

A bearing that is stopped and undriven holds its angle and does not sag. With a [Coupling Sleeve](Coupling_Sleeve.md) fitted, an arm off the hinge's center is a load going up and a help coming down on the rotation run. Without one, the arm's weight puts no load on the shaft.

A hinge drive that sits at its torque cap while the arm does not turn is stalled, and a stalled drive loses condition down to a floor of 30%, which cuts its torque. Normal running causes no wear. A drive pushing against a held brake wears the brake pad and lowers the brake's grip. See [Wear](Vehicles.md#wear).

A role 0 bearing whose piece holds a finespace [Tire Hub](Tire.md#tire-hub) voxel is a wheel; see [Wheels](Vehicles.md#wheels).

## See also

- [Ring Gear](Ring_Gear.md): the same, driven from the side by a cog.
- [Bearing](Bearing.md): the low-friction shaft, a different block.
- [Vehicles](Vehicles.md#joints): the other joints finespace uses.
