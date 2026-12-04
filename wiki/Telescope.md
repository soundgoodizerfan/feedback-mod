# Telescope

A hand-held telescope built from three parts: an objective lens, an eyepiece lens and a tube. Hold right click to look through it and see far things larger.

## Crafting

Shape the three parts at a part bench (see [Composed Parts](Composed_Parts.md)), then put them side by side in a crafting grid.

```recipe
feedback:telescope@feedback:tool_table_tool
```

| Part | Axes | Stock |
| --- | --- | --- |
| Objective Lens | focal length 100 to 600 mm, lens width 20 to 80 mm | lens or gem stock |
| Eyepiece Lens | focal length 10 to 60 mm | lens or gem stock |
| Telescope Tube | length 110 to 660 mm | metal pipe or plate |

The lenses must be of a material that bends light: glass, quartz, amber or a gem (the materials with a **refractive index** on [Materials](Materials.md#heat-and-other-figures)). See [What a Part Slot Takes](What_a_Part_Slot_Takes.md) for what each slot accepts.

## Using it

Hold right click to look through it. The view narrows by the **magnification** inside a round scope mask, and a pale haze over the view shows the **blur**. Release to lower it. The blueprint's [card](Blueprint_Table.md#recipe-card) shows magnification, mass and the blur as drawn, for a tube at the Overworld's ambient temperature; the haze in the view also counts how far the tube's temperature is from that, so a steel tube is a little soft in a cold winter and much softer in the Nether or the Gap.

## How it works

- **Magnification** is the objective's focal length divided by the eyepiece's, up to 20x. A long objective with a short eyepiece magnifies most.
- **Blur** has three causes. A tube whose length is not the sum of the two focal lengths puts the lenses out of focus; the further off, the more haze. A wide objective of glass that bends light weakly blurs too: the weakness is the lens width over its focal length, over the refractive index less one. A longer focal length, a narrower lens or a material with a higher index lowers it. The third is heat: focus is set at the Overworld's ambient temperature, and a tube warmer or colder is the wrong length for its lenses. The blur added grows with the tube material's **thermal expansion** ([Materials](Materials.md#heat-and-other-figures)) and with how far the tube's temperature is from the Overworld's. The tube takes the telescope's own heat, or the ambient temperature of the dimension: the Nether is 40 Tu and the Gap 0 Tu. A steel tube turns soft in the Nether and the Gap, an aluminum tube much worse, an invar tube hardly at all.
- The fourth cause is the objective's **polish**. A lens ground to shape is half polished and scatters light; a lapped lens (see below) scatters less, a scratched one more. Polish of the objective lowers the blur; the eyepiece's does not.
- The tube's metal sets the mass. The card lists its **Tube expansion** with the other figures.

## Lapping a lens

Hold an objective or eyepiece lens in one hand and abrasive grit in the other (any material that abrades, such as Diamond Grit), and use it. A lapping screen opens: hold the button and sweep the tip round the lens in circles. The face is split into eight sectors that brighten as they are worked.

An even sweep, every sector worked as much as the rest, brings the lens toward true. A lopsided sweep scratches it. A short sweep does little either way. Releasing the button ends the lapping, and a line tells you how it came out: still rough, smooth but hazy, nearly clear, or true and clear.

Grit sets the pace. The harder the grit is against the lens, and the more abrasive it is, the less sweeping a lens needs; a hard lens or a soft grit takes longer. Each lapping uses up one grit. Without grit in the other hand the lens only shows "Lapping takes grit in the other hand."

## Sighting a planet

Four faint, unnamed points in the Overworld night sky ride the turning of the stars but drift among them from day to day: an acid cloud world, a frozen moon, a crystal world and the End's gas giant. They return every 23, 11, 37 and 61 days, so each is up on some nights and not on others. To the eye they stay points.

Look through the telescope on a clear night (no rain or thunder) with open sky overhead, and keep the planet in the middle third of the view. A telescope strong and sharp enough resolves it as a lit disc; a poorer one shows only a haze, and nothing locks. The blur, heat included, must stay under 0.3, and the magnification must reach:

| Planet | Magnification |
| --- | --- |
| The gas giant | 6x |
| Acid cloud world | 8x |
| Crystal world | 12x |
| Frozen moon | 16x |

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

Match the tube length to the sum of the focal lengths: for a 300 mm objective and a 30 mm eyepiece, a 330 mm tube.

See also [Optics](Optics.md) for lenses and the pyrometer, and [Camera](Camera.md), which takes a photograph through a telescope.
