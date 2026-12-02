# Energy Fitting

A block that turns power from a Feedback [electrical](Electricity.md) line into Forge Energy (FE, the energy other mods use) for their machines, at a loss. It is the only Feedback block that exchanges FE.

## Crafting

The Energy Fitting appears in JEI and the creative tabs, and can be made, only when another installed mod has items that store FE.

It is an [Engineering Table](Engineering_Table.md) recipe in Electrical Treatise I: Cells and Static Charge ([Treatise](Treatise.md)), worked with a screwdriver and 2 screws. The grid takes 2 Copper Wire, 1 [Rectifier](Rectifier.md) and 3 Copper Plates.

## Using it

Wire it to an MV line like any other load; it draws nothing from an LV line. Place it touching blocks from other mods that take FE. It pushes its stored FE into each of them, and anything that draws FE from it can do so too. FE cannot be fed into it.

It asks the line for **2 A** while its buffer has room. The buffer holds **20000 FE** and gives up to **400 FE** a tick.

## How it works

Each Eu taken from the line becomes 4 FE, and four fifths of that is kept; the rest is lost as heat. A full buffer stops it asking the line for current.
