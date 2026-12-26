# Spring Mount

A plate that a suspension spring ends on. A metal [Coil Spring](Lathe.md#what-it-makes) hung between two of them, or between two [finespace](Finespace.md) voxels, pulls and pushes two physics bodies, or a body and the world, toward the distance it was fitted at.

## Crafting

```recipe
feedback:spring_mount
```

## Using it

The mount sits flat on the face you click.

1. **Use** a metal coil spring on one mount: *"First end picked: use the spring on another mount."*
2. **Use** it on a second mount no more than **8 blocks** away: *"Spring fitted."* One spring is used up.

A mount holds one spring. **Use** a fitted mount with an **empty hand**, at either end, to take the spring back; using a coil spring on a mount that holds one gives it back too. Breaking a fitted mount drops the spring.

### Between voxels

Use a coil spring on a finespace voxel, then on a mount or another voxel up to **8 blocks** away. A spring can join two mounts, two voxels, or a mount and a voxel. Use a coil spring on a voxel that holds an end to take that spring back. Removing the voxel drops the spring.

## How it works

The spring is at rest at the length it spans when you fit it. It pushes and pulls along that line, and resists sideways movement and bending more weakly, so an arm on a [joint](Joints.md) can still swing against it. It acts when its two ends are on different bodies, or one is on a body and the other in the world. The springs stay fitted when either end is lifted, assembled or put back.

## Spring metals

The metal sets how the spring behaves. The table is sorted by stiffness. **Stiffness** is compared with steel and follows the metal's yield strength. **Travel** is how far the spring can stretch or squeeze, as a share of its fitted length, and still return; it follows the metal's ductility. **Stretch limit** is the total permanent change in length the spring survives. Every metal's bounce dies at the same rate.

A strong metal carries more and rides harder; a ductile one gives further before it takes a set.

| Coil spring | Stiffness | Travel | Stretch limit |
| --- | --- | --- | --- |
| Beryllium Copper | 204% | 39% | 24% |
| Ti-6Al-4V | 191% | 46% | 40% |
| Tungsten | 178% | 13% | Snaps |
| High-Speed Steel | 144% | 36% | 20% |
| Titanium | 129% | 43% | 32% |
| Chromium | 112% | 28% | 12% |
| Stainless Steel | 108% | 41% | 28% |
| Steel | 100% | 36% | 20% |
| Wrought Iron | 100% | 43% | 32% |
| Bronze | 82% | 43% | 32% |
| Pure Iron | 79% | 49% | 48% |
| Brass | 71% | 46% | 40% |
| Zinc | 65% | 28% | 12% |
| Copper | 54% | 49% | 48% |
| Nickel | 54% | 51% | 56% |
| Silver | 50% | 51% | 56% |
| Aluminum | 41% | 54% | 80% |
| Gold | 35% | 54% | 80% |
| Tin | 29% | 51% | 60% |
| Lead | 20% | 56% | 100% |

Pushed past its travel, a spring takes a permanent set: its rest length moves. Past its stretch limit it breaks, and drops the metal's scrap. A brittle metal such as tungsten has a short travel and snaps as soon as it is pushed past it.

## See also

- [Slider Joint](Joints.md#slider-joint): suspension that slides on one axis.
