# Glass Materials

Vanilla glass and obsidian, and the glasses melted from sand: silica, optical, borosilicate, uranium, lumen and aerogel. See [Optics](Optics.md) for lenses and light.

## Glasses

Sorted by name. **Hardness** is in St, **density** is Mu per mB, and temperatures are in Tu ([what the figures do](Materials.md#what-the-figures-do)).

| Material | Hardness | Density | Melts at | Stands |
| --- | --- | --- | --- | --- |
| Borosilicate Glass | 56 | 2.23 | 1650 Tu | 500 Tu |
| Glass | 54 | 2.5 | 1400 Tu | 500 Tu |
| Lumen Glass | 50 | 2.6 | 1400 Tu | 500 Tu |
| Mirrored Glass | 54 | 2.5 | 1400 Tu | 500 Tu |
| Obsidian | 59 | 2.4 | 1300 Tu | 900 Tu |
| Optical Glass | 59 | 2.2 | 1450 Tu | 1000 Tu |
| Quartz Glass | 78 | 2.2 | 1710 Tu | 1000 Tu |
| Silica Aerogel | 0.2 | 0.1 | 1650 Tu | 650 Tu |
| Silica Glass | 78 | 2.2 | 1710 Tu | 1000 Tu |
| Uranium Glass | 54 | 2.6 | 1400 Tu | 500 Tu |

## Silica glass and optical glass

Melt sand with a silicon ingot in a crucible at 1500 Tu or more and it makes glass. Crude silicon makes **Silica Glass**; pure silicon makes **Optical Glass**, the clearest glass. Both insulate to HV, cast into ingots, and plates and rods are worked from them. See [Optics](Optics.md).

## Soda-lime glass and stained glass

Sand with sodium carbonate and calcium oxide melts into 144 mB of glass at a lower temperature than sand alone, and gives off carbon dioxide. A dust of a coloured metal oxide added to molten glass gives stained glass of the nearest dye color. See [Chemistry](Chemistry.md#glass-and-slag).

## Borosilicate, uranium and lumen glass

Glasses that melt from sand and a dust at a high heat:

| Glass | Melted from | Heat | Notes |
| --- | --- | --- | --- |
| Borosilicate Glass | sand or red sand and Borax Dust | 1500 Tu or more | Insulates to HV. |
| Uranium Glass | sand or red sand and Uraninite Dust | 1400 Tu or more | Insulates to HV. **Faintly radioactive** ([Radiation](Radiation.md)). |
| Lumen Glass | sand or red sand and Glowstone Dust | 1400 Tu or more | Insulates to HV. **Glows under an electric current.** |

Each makes 144 mB of melt, which casts like other glass ([Casting and Alloys](Casting.md)).

### Glass fiber

A glass rod drawn at the [Wire Drawer](Wire_Drawer.md#what-it-makes) becomes fiber, which joins [Optical Terminals](Optical_Terminal.md) through the [Data Connector](Data_Connector.md#fiber). Each fiber loses some light per meter (one block is one meter); the less it loses, the further a link reaches cleanly. A material with no figure carries no light.

| Fiber | Loss (dB per meter) |
| --- | --- |
| Glass | 1.0 |
| Borosilicate Glass | 0.5 |
| Polyester | 0.15 |
| Optical Glass | 0.1 |
| Silica Glass | 0.0002 |
| Quartz Glass | 0.0002 |

Every glass casts into a placeable **Block of** that glass in a mold pressed from a block. Vanilla glass and obsidian keep their vanilla blocks.

### Uranium glass block

The **Block of Uranium Glass** fluoresces. With no radiation near it stays dark; as the [dose](Radiation.md) around it climbs it lights from level 1 to level 8 (dimmer than a torch), starting at **0.02 Ru** and brightening at 0.1, 0.3, 1, 3, 10, 30 and 100 Ru. The glow follows a change in dose within about 2 seconds. The glass is faintly radioactive itself, so a heap of blocks glows at level 1 on its own. Jade reads **Dark**, **Faint glow**, **Glowing** or **Bright glow**.

## Silica aerogel

A **transparent** glass that is almost all air, with a yield strength of 0.02. It dries from sand in a vessel at 40 to 120 Tu (best near 60) with 50 mB of lye and 200 mB of [carbon dioxide](Chemicals.md#carbon-dioxide) held at pressure, 4 Pu or more, and comes out as an ingot.
