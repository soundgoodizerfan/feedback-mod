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

The metal sets how the spring behaves. The table is sorted by stiffness. **Stiffness** is compared with steel. **Damping** is how fast a bounce dies; higher dies sooner. **Travel** is how far the spring can stretch or squeeze, as a share of its fitted length, and still return. **Stretch limit** is the total permanent change in length the spring survives.

| Coil spring | Stiffness | Damping | Travel | Stretch limit |
| --- | --- | --- | --- | --- |
| Tungsten | 206% | 0.04 | 14% | Snaps |
| Chromium | 140% | 0.05 | 32% | 12% |
| High-Speed Steel | 107% | 0.05 | 60% | 20% |
| Steel | 100% | 0.06 | 36% | 20% |
| Pure Iron | 100% | 0.12 | 22% | 48% |
| Nickel | 100% | 0.1 | 10% | 56% |
| Stainless Steel | 96% | 0.07 | 44% | 28% |
| Wrought Iron | 95% | 0.15 | 32% | 32% |
| Beryllium Copper | 64% | 0.04 | 60% | 24% |
| Copper | 60% | 0.18 | 18% | 48% |
| Ti-6Al-4V | 57% | 0.04 | 60% | 40% |
| Titanium | 55% | 0.05 | 60% | 32% |
| Bronze | 55% | 0.1 | 55% | 32% |
| Zinc | 54% | 0.2 | 28% | 12% |
| Brass | 50% | 0.1 | 36% | 40% |
| Silver | 41% | 0.18 | 22% | 56% |
| Gold | 40% | 0.2 | 11% | 80% |
| Aluminum | 34% | 0.1 | 17% | 80% |
| Tin | 25% | 0.35 | 12% | 60% |
| Lead | 8% | 0.6 | 19% | 100% |

Pushed past its travel, a spring takes a permanent set: its rest length moves. Past its stretch limit it breaks, and drops the metal's scrap. A brittle metal such as tungsten has a short travel and snaps as soon as it is pushed past it. Coil springs of other metals follow the same rules with their own figures.

## See also

- [Slider Joint](Joints.md#slider-joint): suspension that slides on one axis.
