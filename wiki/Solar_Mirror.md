# Solar Mirror

A swivel mount for a polished plate that throws sunlight at one block and heats it. A [Crucible](Crucible.md) or furnace in its light heats as it does over a fire.

## Crafting

```recipe
feedback:solar_mirror
```

## Using it

- **Seat the face.** Right-click the mount with a metal plate or a mirrored glass pane. One goes in; a plate already there comes back to your hand. Breaking the mount drops the plate. The plate's reflectivity is the share of the light it passes on, so a shinier plate heats more.
- **Aim it.** Stand between the mount and the target and **sneak and right-click with an empty hand**. The light is sent to your eyes and on past them, and the action bar names the first block it meets, or says it meets nothing in range.
- **Turn it away.** A plain right-click with an empty hand turns the face away and back. A [Controller](Controller.md) or a redstone signal does the same.

## How it works

- **Range.** The light carries up to **32 blocks** and stops at the first solid block on its line.
- **Sky.** The mirror needs open sky above it. It throws nothing at night, in rain, under a roof or in a dimension with no sun, and the amount follows the sun's height through the day.
- **Heat.** One good mirror at noon holds the target about **100 Tu** above the air around it. Several mirrors aimed at one block add up, with falling returns: four double the gain.
