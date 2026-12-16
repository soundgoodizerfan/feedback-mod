# Electric Controller

A [Controller](Controller.md) powered from a cable. It runs the same programs, with the same upgrades, but takes the Memory Board and the Floppy Disk, two of the [program media](Programming.md#media). A mechanical Controller and Programmer take the Punch Card only.

## Crafting

```recipe
feedback:electric_controller
```

## Using it

Right-click with a medium to put it in; right-click with an empty hand to take it out. Link what it reads and switches to it with the [Data Connector](Data_Connector.md): select a node, then use the connector on the Electric Controller. It binds **8** nodes, and **4** more for each [Card Rack](Controller.md#memory-and-upgrades) fitted. It reaches a node only through a path of linked nodes ([Linking nodes](Data_Connector.md#linking-nodes)); with no path the device reads as lost (`none`), and the wire's grade sets how exact the reading is. A program reaches its links by name: see [Devices](Feedtape_Language.md#devices). It evaluates only while the line delivers at least half of the current it wants; with less the outputs, variables and timers hold, as a mechanical Controller's do on a dead shaft.

## Circuit slot

The [circuit](Electronic_Circuit.md) the controller was crafted with is built in and cannot be taken out or swapped. Without one the controller does not run. The program steps at the circuit's clock rate, as with the mechanical [Controller](Controller.md#circuit-slot): a fast circuit takes it up to 20 times a second, a slow one stays near the bottom, and a circuit's noise makes sensor readings wobble. A placed controller keeps its circuit, and so does the item it drops when broken. The [Engineering Table's Repair tab](Engineering_Table.md#repair-tab) takes it apart and returns the circuit.

A circuit with a [Resonator](Resonator.md) steadies the clock and the readings. A circuit with a [Lattice](Lattice.md) adds program memory (see [Capacity](Programming.md#capacity)), learns repeated readings and, unless its lattice [holds](Lattice.md#power-loss), forgets the program's variables after a long time without power. A circuit with gain lengthens a [Data Connector](Data_Connector.md#linking-nodes) link that ends at the controller. The [Computer's](Computer.md) circuit works the same way.

A powered Electric Controller warms a circuit with a [tube](Vacuum_Tube.md) with its heater, and the heater's current is added to what the controller wants from the line. See [Warming up](Electronic_Circuit.md#warming-up).

## Endernet upgrade

An [Endernet Upgrade](Endernet_Upgrade.md) makes an Electric Controller one end of an [endernet](Data_Port.md#endernet) pair, so that it reads what is linked to the pair's [Data Port](Data_Port.md) as though linked to itself. Use the upgrade on the controller to fit it. One fits per controller, it draws a small standing current while fitted, and a [Pry Bar](Pry_Bar.md) takes it off.

## Electric Programmer

A [Programmer](Programming.md#the-programmer) that takes the Memory Board and the Floppy Disk.

```recipe
feedback:electric_programmer
```

**Erase** works on a printed Memory Board or Floppy Disk (see [Media](Programming.md#media)). It needs no power.

## Computer

The [Computer](Computer.md) combines an Electric Controller and an Electric Programmer with a Terminal; the graphical desktop comes on a researched blob disk.
