# Dark Cell

A mob farm that is a sealed dark room. Hostile mobs gather in it as a count and die by the kill methods set in its wall. Their drops come out beside the controller.

## Building it

Enclose a room, put a Dark Cell controller in its wall, and keep the inside dark: no block light, no daylight. The room holds 8 to 2,500 blocks of open space. A room with an opening, or any light inside, does nothing. The space outside the wall is not part of it, so the controller's outer face can stay open. Right-click the controller with an empty hand to read the room's volume, how many mobs are in it, its shield and how many kill methods it has. The controller is a wrought-iron casing with a galena crystal window and copper wiring.

## Crafting

```recipe
feedback:dark_cell
```

Hostile mobs gather up to a limit set by the room's volume. The overworld, the Nether and the End each draw from their own kinds.

## Kill methods

Set kill-method blocks in the wall so they touch the inside. They work together; stack more than one.

| Block | Harms | Immune |
| --- | --- | --- |
| Fall Plate | anything that takes fall damage; empty hand steps the height, shown on a strip under the crosshair | mobs that take no fall damage |
| Fire Plate | anything that burns, as hot as the heat pointed at it | fireproof mobs |
| Crush Head | everything, with the strength of a seated [Hammer Head](Hammer.md#in-machines) turned by a shaft; a head too light for the mobs wears | |
| Fume Port | mobs that breathe, with the toxicity of the gas piped in | undead and non-breathers |
| Shock Plate | anything, with the power fed to it | a few mobs, such as creepers |
| Radiation Source | everything living, from a radioactive item loaded by hand | |

Heat cooks food drops; food left in the output chars. A Shock Plate scorches what large bodies leave. A Radiation Source makes the drops contaminated, and they give off radiation themselves, as does the source: stand clear. A Fume Port with a full tank and nothing to do seeps into the room outside.

```recipe
feedback:fall_plate
feedback:fire_plate
feedback:crush_head
feedback:fume_port
feedback:shock_plate
feedback:radiation_source
```

The Fall Plate is a wrought iron plate on two stick legs. The Fire Plate is an iron plate over a copper element. The Shock Plate is copper contacts over an iron plate. The Crush Head is an iron casing with a shaft in a bearing. The Fume Port is an iron frame round a glass pane with a tube.

The Radiation Source looks like a lead plate shell round a uranium core.

## The shield

Mobs the methods do not kill crowd the room. Past half full they wear down the shield, which is the total hardness of the walls: a steel wall holds longer than stone. Mend it by right-clicking the controller with building blocks; harder blocks mend more. At nothing left, the mobs spill into the room as real creatures, a limited number of them.

## Drops and XP

Mobs drop what they drop when no player kills them. A hopper, belt or chest beside the controller takes them. A full output stops the killing. Kills give no XP of their own. A Catalyst Tap (see [Experience](Experience.md)) in reach takes part of the XP of zombies, skeletons and their kin, less than a player's kill would give.

## See also

- [Hazards](Hazards.md), [Radiation](Radiation.md), [Hammer](Hammer.md)
