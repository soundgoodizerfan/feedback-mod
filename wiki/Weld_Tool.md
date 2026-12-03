# Weld Tool

Welds a box of [finespace](Finespace.md) voxels and full-size blocks into one **weld group** that [joints](Vehicles.md#joints) and the [Lift](Vehicles.md#the-lift) move by. Used across two physics bodies, it joins them into one.

## Crafting

```recipe
feedback:weld_tool
```

## Welding

A corner is a single voxel when you click finespace, and a whole block otherwise.

1. **Right-click** one corner: *"First corner set: use the other corner."*
2. **Right-click** the opposite corner. Every voxel and block inside the box joins one group: *"Welded N pieces."*

Each side of the box can be up to **32 blocks**. A box that takes in part of an existing group brings that whole group in. The tool's click comes before the clicked block's own use, so welding a bearing or a machine leaves its state as it is.

While you hold the tool in either hand, dust marks the corners of welded voxels and blocks near where you aim.

**Sneak-right-click** anything welded to cut its whole group: *"Weld cut."* Sneak-right-click anything unwelded to forget a first corner. A block or voxel that is broken, or newly placed, has no weld. Welds stay with their blocks when a build is lifted, assembled or put back.

## What a weld changes

| Moved by | Welded block in front or on the build | What comes along |
| --- | --- | --- |
| [Rotary Bearing](Rotary_Bearing.md) or [Ring Gear](Ring_Gear.md), full-size | The block in front is welded | Its whole group, including parts separated by gaps. Unwelded blocks touching it stay. |
| Rotary Bearing or Ring Gear, full-size | The block in front is unwelded | Everything touching, plus the whole group of any welded block among them. |
| [Other joints](Joints.md), full-size, and any joint voxel | The block or voxel in front is welded | Only the members of its group that touch it, directly or through each other. |
| [Lift](Vehicles.md#the-lift) | A welded block is on the build | Everything touching the lift, plus the rest of each group among it, across gaps. |

A welded front can touch the ground or other builds, since the unwelded blocks stay behind.

## Joining two bodies

Set the first corner on a block of one physics body and the second on a block of another body, or of the world. The two become one: *"Joined into one body."* With the world as one side, the body's blocks go into the world. Bearings on the body that moves keep what they hold.

| Message | Cause |
| --- | --- |
| *"The two bodies are not lined up: turn one true to the other"* | They are turned more than about 11 degrees from each other (or from the world grid). |
| *"Blocks in the way"* | Something stands where a block of the moving body would go. |
| *"Both bodies hang on a bearing: join the body the bearings hang from"* | The body that has to move is held by a bearing. |

## See also

- [Creative Physics Wand](Creative_Physics_Wand.md): turns and holds a body in creative.
