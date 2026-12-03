# Hoop

A metal ring that is heated and shrunk onto a modular gun, pressure shell or tool. It cools tight round the part: a gun's chamber takes more pressure, a shell holds more, a tool wears less. Every metal that comes as a pipe has a hoop.

## Making one

Turn a metal [Pipe](Pipe.md) on a [Lathe](Lathe.md).

```recipe
feedback:steel_hoop
```

## Fitting it

1. Clamp the piece in a [Vice](Vice.md).
2. [Heat the hoop in tongs](Hazards.md#reheating-in-the-fire) over a fire.
3. Right-click the vice with the loaded tongs. *"The hoop goes over and draws tight."*

A hoop that is too cool stays in the tongs: *"The hoop will not go on: it needs more heat."* A hoop fitted over an old one replaces it, and the old one is lost.

The tooltip of a hooped piece reads *Hooped:* and the hoop's metal.

## Grip

The hotter the hoop goes on, the more it has grown and the tighter it cools, up to a full fit. [Thermal expansion](Materials.md#heat-and-other-figures) sets the temperatures, and a metal with a higher **yield strength** grips harder.

| Hoop metal | Goes on from about | Full fit from about |
| --- | --- | --- |
| Aluminum | 65 Tu | 280 Tu |
| Copper | 80 Tu | 385 Tu |
| Steel | 105 Tu | 520 Tu |
| Titanium | 135 Tu | 720 Tu |
| Tungsten | 240 Tu | 1355 Tu |

Check that the [tongs](Hazards.md#tongs) can take the temperature.

## What it does

| Piece | Effect of the grip |
| --- | --- |
| A gun with a barrel, flintlocks included | Raises the [chamber rating](Gun_Parts.md#the-chamber), by up to 40%. The hoop adds its weight to the gun, more for a denser metal. |
| [Pressure Vessel](Pressure_Vessel.md), [Boiler](Boiler.md) or [Gas Tank](Gas_Tank.md), hooped as an item before you place it | Raises the danger line and the pressure it gives way at, by up to 35%. Breaking the block keeps the hoop on it. |
| A tool with a handle and a head or bit, such as a pickaxe, hammer, file or screwdriver | Wears up to 40% more slowly. |

A hoop is separate from the **Hoop bands** addon of a pressure shell, which is made from a rod. A shell can carry both.

## Slack in the heat

A hoop whose metal expands more than the part under it (the barrel, shell or handle) loosens when the whole piece is hot, losing grip as the temperature climbs, and tightens again as it cools. The tooltip adds *slack in the heat*. A hoop that expands the same as the part or less stays tight.

Working a piece while its hoop is slack wears it:

- **Gun:** each shot adds wear.
- **Pressure shell:** it loses condition while the pressure is over half the danger line.
- **Tool:** it wears faster, up to half again when the hoop is fully slack.

## Charring a handle

A hoop hotter than a burnable handle's burning point (300 Tu for wood or bamboo) chars the handle as it goes on. This leaves a [flaw](Tools_and_Weapons.md#forging-variants-by-rhythm) on it, with more the hotter the hoop.
