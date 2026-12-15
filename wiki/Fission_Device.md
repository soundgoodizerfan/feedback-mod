# Fission Device

A weapon: a plutonium core inside a shell of conventional explosive, set off by a redstone signal. It makes one very large blast and a field of radioactive slag.

## Crafting

```recipe
feedback:fission_device
```

Plutonium comes from [reprocessing](Nuclear_Fuel.md#reprocessing).

## Using it

<!-- guide-scene: fission_device.snbt 4 -->
<!-- guide-note: 1 1 1 The Fission Device. -->
<!-- guide-note: 2 1 1 Any redstone signal sets it off. -->

Place it and give it a redstone signal. It goes off the moment it is powered. Breaking it by hand drops it unharmed.

## Where it is allowed

A server switch, **nuclearArms** in the nuclear config file (`feedback-nuclear.toml`), allows it. The switch is on by default, and a server can turn it off. Where it is off, the device sits inert: right-click it and it says **The device is inert here.**, and a redstone signal does nothing.

## What it does

The device is removed and a very large blast follows, which breaks blocks only where the world's game rules allow blast damage. The ground around the crater is left as **Core Slag**: it drops nothing and gives off radiation for hours of play ([Radiation](Radiation.md#the-reactor)).
