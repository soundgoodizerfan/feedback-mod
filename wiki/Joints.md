# Joints

A joint is a block that lets a part of a build turn, swing or slide against the rest. The [Ball Joint](#ball-joint), [Locked Joint](#locked-joint), [Slider Joint](#slider-joint) and [Piston Joint](#piston-joint) are placed against a block or as a voxel of [finespace](Finespace.md), with their front toward the part that should move; the [Joint Link](#joint-link) closes chains of them into loops. Use a placed joint with an **empty hand** to assemble what is joined to its front face into a second body, and use it again to put the body back. The rules every joint shares, and the joints that turn ([Rotary Bearing](Rotary_Bearing.md), [Ring Gear](Ring_Gear.md)), are on [Vehicles](Vehicles.md#joints).

If the block or voxel in front is [welded](Weld_Tool.md), a joint takes only the members of its weld group that touch it.

A body put back lands at the nearest of the 24 ways a cube can be turned. Put back the outermost body first when joints are chained.

## Ball Joint

Lets one body swing in every direction inside a cone. Uses include a suspension arm, a turret or a leg.

```recipe
feedback:ball_joint
```

1. Place it against a block, or put it in finespace, with its front toward the part that should swing.
2. **Sneak-use** it with an empty hand to choose the cone: **narrow** (20 degrees), **stock** (45 degrees) or **wide** (90 degrees). The message reads *"Choice N of 3."* Choose before assembling.
3. **Use it with an empty hand** to assemble everything joined to its front face into a second body that swings about the joint.
4. **Use it again** to put the body back.

The body swings freely inside the cone and is stopped at its edge. A [Lift](Vehicles.md#the-lift) carries the swung body with the vehicle and keeps its angle. A body forced against the edge of the cone for 5 seconds or more wears the joint ([Wear](Vehicles.md#wear)).

## Locked Joint

Holds two bodies together as one rigid piece. It splits a build into parts that can be put back separately, or anchors a build to a block in the world.

```recipe
feedback:locked_joint
```

1. Place it against a block, or put it in finespace, with its front toward the part to split off.
2. **Use it with an empty hand** to assemble what is joined to its front face into a second body, held rigidly to the first.
3. **Use it again** to put the body back.

Placed against a world block, it anchors the build to that block.

### Docking

With nothing in front of its face, but another body touching the cell in front of it, **use it with an empty hand** to dock: the joint holds that body as it stands, rigid, at the pose it has. The message reads *"Docked: it holds the body in front of it"*. A craft made fast to a station or to a second craft this way flies as one with it.

**Use the joint again** to let go; the message reads *"Let go"* and a small spring kick parts the two bodies, leaving the docked one as a body. A Release channel set to one half or more ([Staging](#staging)) lets go the same way. A docked joint is kept when the world is saved and holds again on reload.

### Staging

Link a Locked Joint to a Controller with a [Data Connector](Data_Connector.md) and it has a **Release** channel. When a program sets the channel to one half or more, the joint lets go: a spring pushes the two bodies apart along the joint's front, an equal push on each, and the held body flies free as a body of its own. The joint is empty again and can be assembled anew. Put one between a [Thruster](Thruster.md) stage and the rest of a rocket to drop the spent stage in flight.

## Slider Joint

Lets a body slide along its front axis against a spring. It serves as suspension: a wheel on a slider rides over bumps and rebounds. A [Spring Mount](Spring_Mount.md) pair hangs a metal spring between two bodies.

```recipe
feedback:slider_joint@feedback:engineering
```

1. Place it against a block, or put it in finespace, with its front along the line the body should slide on.
2. **Sneak-use** it with an empty hand to choose the spring: **soft**, **stock** or **stiff**. The message reads *"Choice N of 3."* Choose before assembling.
3. **Use it with an empty hand** to assemble everything joined to its front face into a second body that slides.
4. **Use it again** to put the body back.

The body rests where the spring holds it. A load pushes it back along the axis and the spring pushes it out again. A soft spring squats further and bounces slowly; a stiff one holds the body higher and tighter. A slider held bottomed out for 5 seconds or more wears the joint ([Wear](Vehicles.md#wear)).

### Spring from a metal

A slider can take a metal as its spring:

```recipe
feedback:slider_joint@minecraft:crafting
```

The tooltip shows the spring. When the slider is placed, the metal's yield strength sets the band: under 4 is soft, 12 and over is stiff, anything between is stock. Sneak-use still cycles the band.

## Piston Joint

Slides a body along its front axis to a level a [Controller](Controller.md) program sets. It is a linear actuator: a lift, a ram, a retracting leg.

```recipe
feedback:piston_joint
```

1. Place it against a block, or put it in finespace, with its front along the line the body should slide on.
2. **Use it with an empty hand** to assemble everything joined to its front face into a second body that slides.
3. **Use it again** to put the body back.
4. Link the piston to a Controller with a [Data Connector](Data_Connector.md) and set its **Piston level** channel with `level`. A number from -1 to 1 sets the level; the travel is 0.5 block in all.

The piston holds the level the program sets against a load. It wears the joint if a load keeps it from reaching the level for 5 seconds or more ([Wear](Vehicles.md#wear)).

## Joint Link

A reusable tool that ties a joint voxel to a body that is already lifted, without making a second body. It closes chains of joints into loops.

```recipe
feedback:joint_link
```

1. Click a joint voxel that has nothing in front of its front face. A chip left of the crosshair says *"Linking from"* and the joint's name until the link is made, fails or is canceled.
2. Click a voxel of another lifted body within 1.5 blocks of that face.

That body is held to the joint, as a body assembled from the blocks in front of it would be. **Right-click the joint voxel with an empty hand** to let the body go.

A chain of joints closed this way is a loop. The Lift reports loops when it lifts the vehicle. Putting the vehicle back as blocks, or taking it into a Lift item, lets its links go; see [Vehicles](Vehicles.md#the-lift) for when a loop blocks this.
