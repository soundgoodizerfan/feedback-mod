# Drive Joint

One end of a drive shaft: a universal joint that carries rotation from one [rotation](Rotation.md) network to another between two physics bodies, or a body and the world, with no physical link between them.

## Crafting

```recipe
feedback:drive_joint
```

## Using it

The joint works as a full-size block and as a voxel of [finespace](Finespace.md). Clicked onto or beside finespace, the full-size joint goes at a [quarter-block step](Finespace.md#full-size-joints-beside-finespace).

1. **Use** a metal rod on one joint: *"First joint picked: use the rod on another joint"*.
2. **Use** it on a second joint no more than **8 blocks** away: *"Drive shaft fitted"*. One rod is used up.

A joint holds one shaft; a joint that already has one says *"That joint already holds a shaft"*. A shaft between joints more than 8 blocks apart is refused with *"Joints too far apart (8 blocks at most)"*. Use a fitted joint with an **empty hand**, at either end, to take the rod back. Breaking either end drops the rod. The rod comes off when the two ends are stretched more than **10 blocks** apart.

## How it works

The shaft turns both joints at the same speed, 1:1. The turning direction follows the way the two joints face. The shaft pulls on neither body, so the bodies can move freely against each other while the rotation passes through.

## See also

- [Rotation](Rotation.md): shafts, speed and stress.
- [Spring Mount](Spring_Mount.md): another connection that spans two bodies.
