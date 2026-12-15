# Telescope

A hand-held telescope built from three parts: an objective lens, an eyepiece lens and a tube. Hold right click to look through it and see far things larger.

## Crafting

Shape the three parts at a part bench (see [Composed Parts](Composed_Parts.md)), then put them side by side in a crafting grid.

```recipe
feedback:telescope@feedback:tool_table_tool
```

| Part | Measure | Stock |
| --- | --- | --- |
| Objective Lens | magnification 2x to 24x, 8x by default | lens or gem stock |
| Eyepiece Lens | none | lens or gem stock |
| Telescope Tube | none | metal pipe or plate |

The lenses must be of a material that bends light: glass, quartz, amber or a gem (the materials with a **refractive index** on [Materials](Materials.md#heat-and-other-figures)). See [What a Part Slot Takes](What_a_Part_Slot_Takes.md) for what each slot accepts.

## Using it

Hold right click to look through it. The view narrows by the **magnification** inside a round scope mask, and a pale haze over the view shows the **blur**. Release to lower it. The blueprint's [card](Blueprint_Table.md#recipe-card) shows magnification, mass and blur.

## How it works

- **Magnification** is the objective's setting, 2x to 24x.
- **Blur** comes from the objective's material. The higher the magnification and the less the material bends light, the more haze. Blur is the magnification divided by 70 times the material's **refractive index** less one ([Materials](Materials.md#heat-and-other-figures)), up to 1. A material with a higher index holds a sharper view at a higher magnification.
- The tube's metal sets the mass.

| Objective material | Highest magnification with blur under 0.3 |
| --- | --- |
| Glass | 10.9x |
| Quartz glass | 9.7x |
| Optical glass | 13.0x |
| Ruby | 16.2x |
| Diamond | 29.8x |

## Sighting a planet

Four faint, unnamed points in the Overworld night sky ride the turning of the stars but drift among them from day to day: an acid cloud world, a frozen moon, a crystal world and the End's gas giant. They return every 23, 11, 37 and 61 days, so each is up on some nights and not on others. To the eye they stay points.

Look through the telescope on a clear night (no rain or thunder) with open sky overhead, and keep the planet in the middle third of the view. A telescope strong and sharp enough resolves it as a lit disc; a poorer one shows only a haze, and nothing locks. The blur must stay under 0.3, and the magnification must reach:

| Planet | Magnification | Objective material that reaches it |
| --- | --- | --- |
| The gas giant | 6x | glass |
| Acid cloud world | 8x | glass |
| Crystal world | 12x | optical glass or better |
| Frozen moon | 16x | ruby, diamond or a lens of index 1.77 or more |

Your first resolved sighting plays a chime, earns the **A Light That Wanders** advancement ([Ages](Ages.md)) and gives you a finished Aerospace Treatise IV: The Wandering Lights ([Treatise](Treatise.md)) and a Sky Notebook.

### Sky Notebook

Each planet you resolve for the first time is written into your notes with a chime and the action-bar line "Noted in your sky notebook: <planet>". The notes belong to you and survive death. The notebook's tooltip lists each resolved planet in gold, with a gray line giving its color, its air and one fact about it:

| Planet | Tooltip |
| --- | --- |
| Acid cloud world | pale gray disc in thick cloud, rust showing through; dense acid air where hulls corrode, wings bite and thrusters struggle |
| Frozen moon | small pale blue disc; seas of liquid gas, cryogenic coolant |
| Crystal world | dark teal disc studded with mint and rose crystal; geodes holding stored experience |
| The gas giant | broad banded amber disc, the slowest wanderer; the End hangs among its islands in a sea of light gas |

Under each resolved planet a last line gives its transfer window, the time until the planet lines up with the stars: "Transfer window in N days" counts down in world days, and "Transfer window open" shows for a short stretch around the alignment. Planets with longer periods come around less often.

A planet you have not seen shows a dark gray line, "An empty line, waiting for a planet."

See also [Optics](Optics.md) for lenses and the pyrometer, and [Camera](Camera.md), which takes a photograph through a telescope.
