# Jar Baton

A [Leyden jar](Leyden_Jar.md) on a handle. Draw a jar's charge into it, then spend the whole charge on one hit.

## Crafting

```recipe
feedback:jar_baton
```

## Charging

Use the baton on a charged Leyden jar. The jar empties into the baton and the baton holds that charge; the baton keeps the jar's band and its Eu; hover it with an [Electroscope](Instruments.md#electroscope) in your inventory to read the band. A charged baton cannot draw again.

## What a hit does

The next melee hit spends everything. The target takes a [shock](Hazards.md) of the jar's band that scales with the Eu it held, is knocked back, and is staggered and slowed for longer the more Eu there was. A creeper hit this way has its fuse put out at once and cannot light it again until the stagger ends. A baton is empty after one hit.

How hard it hurts depends on what the victim is wearing and standing in, as for the [Electrified Fence](Electrified_Fence.md): wet, metal armor and a metal floor make it worse; leather, wool and wood make it better; off the ground halves it.

## In the exosuit

A charged baton carried in your pack is emptied into the [Exosuit](Exosuit.md)'s EMP cast (Module Coil in the chest, with a cell), which then hits harder, reaches farther and lasts longer; a baton holding more Eu adds more, up to a limit. Only one baton is spent per pulse.

## Hazards

The handle is rated for **HV**. Draw a jar of a higher band, or swing it while standing in water, and the discharge shocks **you** too. Insulating [gloves](Hazards.md) still protect a player.

A charged baton keeps its charge.
