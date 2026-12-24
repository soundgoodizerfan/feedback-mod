# Flywheel

A [shaft](Shaft.md) with a heavy disc, built from a blueprint. It stores momentum, so a line with one on it **rides through bumps in load** and **coasts for longer**.

## Designing and building

A flywheel is a modular build. Draw it at the [Blueprint Table](Blueprint_Table.md) (pick *Flywheel* in the type row) and print it on paper; drawing it takes Mechanical Treatise I ([Treatise](Treatise.md)). It has one part, the **Flywheel Disc**, with five choices:

| Choice | What it sets |
| --- | --- |
| **Shape** | Spoked, solid or rimmed. See [Shapes](#shapes). |
| **Radius** | 30 to 100 cm. Momentum rises with the fourth power of the radius, but a bigger disc strains at fewer RPM. |
| **Thickness** | 5 to 30 cm. A thicker disc holds more momentum. |
| **Rim mass** | 0 to 2, in steps of a quarter. More mass in the rim holds more momentum. |
| **Metal** | Plate or ingot of a metal. A dense metal gives more momentum; a strong, light metal lets the disc spin faster. |

Shape the disc from plate or ingot of the metal you chose at the [Smithing Table](Smithing_Table.md), then assemble it at the [Engineering Table](Engineering_Table.md): the disc in the grid, two [fasteners](Fasteners.md) in the fastener slots, and the Flywheel Blueprint in the blueprint slot to judge the fit against your drawing. The Flywheel comes out with the design of the disc, and the blueprint is kept.

### Shapes

| Shape | Momentum | Rim speed | Stock |
| --- | --- | --- | --- |
| Spoked | 0.6 of solid | 0.8 of solid | least |
| Solid | standard | standard | standard |
| Rimmed | 1.3 times solid | 0.9 of solid | most |

### Addons

| Addon | Stock | What it does |
| --- | --- | --- |
| **Rim bands** | rod | Bands round the rim let the disc spin faster before it strains. |
| **Bearing** | nugget | Cuts the disc's drag. A low-friction metal cuts it most. |

## Using it

Place it in a shaft line like any shaft. It can also be placed as a voxel of [finespace](Finespace.md), where mining it returns its mote.

## What it does

A flywheel is far heavier than a plain shaft, and the radius, thickness, shape and metal you drew set how much. Heavy things change speed slowly, in both directions:

- **Smoother.** A [Mechanical Hammer](Mechanical_Hammer.md)'s blows, a press's strokes, a [Pump](Pump.md) cutting in: they change the line's speed little.
- **Slower to start.** It takes longer to come up to speed, especially on a lightly powered line.
- **Slower to stop.** Disconnect the power and it keeps the line turning much longer, through a gap in supply. A hammer behind a flywheel lands more blows after you throw the [Clutch](Clutch.md).

## What it costs

Its bearing drags all the time it turns, more for a bigger disc. A bearing addon cuts it, and a [Levitation Sleeve](Levitation.md#levitation-sleeve) cuts it by up to 90 percent while a powered [Electromagnet](Electromagnet.md) touches the flywheel. [Calipers](Instruments.md#printing-a-reading) print the drag in Su per RPM on the flywheel item.

A flywheel that spins past the **rim speed** its own metal and shape allow strains and loses condition, down to a floor. It does not burst. Calipers also print the RPM it strains past; for a flywheel in finespace the figure is the finespace one.

The rim of a flywheel in finespace holds **4 times** the full-size speed before it strains. A strained rim loses condition down to a floor of 50% and carries less inertia as it does.

## When to use one

- A line that bogs down every time a heavy machine kicks in.
- A [Steam Engine](Steam_Engine.md) or [Engine](Engine.md) that stutters.
- A [Controller](Controller.md) that flips a clutch fast and makes the speed jump around.

## Attunements

**Ward** and **Mend** on the disc, rim band or bearing handle the wear of running past the rim speed. **Hold** on the bearing, and **Stance** on the disc, raise the speed the rim holds to; **Momentum** on the disc carries more momentum, **Glaze** drags less. **Bane of Arthropods**, **Bloom**, **Blight**, **Mark**, **Ring**, **Hush** and **Bait** act on the world around it; **Scatter** and **Lode** on the bearing give a dowsing needle in Jade. See the [Enchanting Table](Enchanting_Table.md#on-a-machine) page.
