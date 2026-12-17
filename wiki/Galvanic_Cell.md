# Galvanic Cell

A zinc–copper battery. It supplies [electricity](Electricity.md) steadily, **1 A in the LV band**, for as long as its anode lasts. Cells that touch join into banks that give higher bands or more current.

## Building it

Draw it at the [Blueprint Table](Blueprint_Table.md) (pick *Galvanic Cell* in the type row); the size is set there, along with the anode shape and addon. It needs Electrical Treatise I: Cells and Static Charge ([Treatise](Treatise.md)). Shape a **Cell Anode** from a lump, a long piece or a sheet of metal at the [Smithing Table](Smithing_Table.md), then assemble it at the [Engineering Table](Engineering_Table.md) with two [fasteners](Fasteners.md); the Galvanic Cell Blueprint in the blueprint slot judges the fit against your drawing. The cell comes out with the design of the anode, and the blueprint is kept.

```recipe
feedback:galvanic_cell
```

The anode has one measure, its **size**, from 20 to 100 percent (50 by default). A bigger anode gives more current and lasts longer; the Blueprint Table shows its life in minutes at full draw. Its **shape** trades current against life:

| Anode | Current | Life |
| --- | --- | --- |
| Rod | standard | standard |
| Plate | 1.6 times | 0.7 times |
| Block | 0.8 times | 1.9 times |

**Cathode.** The cathode is a slot of the anode part, a second metal beside the anode's own (see [Composed Parts](Composed_Parts.md)). The wider the gap between the cathode metal's and the anode metal's electrode potentials, the more current the cell gives.

## Using it

Place it touching [Copper Cable](Copper_Cable.md) or a machine. It supplies power straight away, and keeps supplying it until the anode is spent. It runs whenever it is connected. To stop it, break it or cut the cable.

It's a weak source. One cell runs one [Electromagnet](Electromagnet.md) at full strength. A cell can be drawn up to twice its 1 A, so a second magnet on the same cell still runs; hang a third and all three get two thirds of what they want.

The band comes from how far apart the two electrode metals sit in nobility: a close pair is LV, a wide pair MV. Zinc and copper are a close pair, so a single cell is LV. A cell is also a fine supply for the [Electrolytic Cell](Electrolytic_Cell.md): in water it plates pure copper out of brass and leaves the zinc dissolved.

## Using several

Cells that touch [join](Joined_Blocks.md) into one bank of up to **64** cells, of mixed electrode pairs if you like. The bank is one source to the line.

- **Stacked cells are in series.** Their electrode gaps add, and the band follows the summed gap: a gap under 1.5 gives LV, then MV, and every factor of 4 in the summed gap raises the band one more. A single zinc and copper cell is LV; a stack of them reaches MV. A higher band carries more energy in each packet, so a stack spends its anodes faster for the same current.
- **Cells side by side are in parallel.** Each column of the bank is a string. Their voltage is the average of the live strings and their current adds. A string with a spent anode is open and drops out.
- **A cell placed looking up is reversed.** The block shows it turned over. A reversed cell subtracts its gap from the string it stands in.
- A stronger string slowly drains into a weaker one, so mixing strings of different strength wastes anode.

If a turning Electrostatic Generator is on the same line, its higher band overrules the cells for as long as the pulse lasts. Jade shows the cells as *"Outbid by a higher band"* during that time.

Jade also shows the anode in words: spent, nearly spent, part used or plentiful.

## Notes

- The anode is used up by the energy the cell gives: a standard LV cell at its full 1 A spends a full anode in about 20 minutes, and a spent cell supplies nothing. Right-click it with a Zinc Ingot to restore half the anode. The remaining anode stays with the cell when you break it.
