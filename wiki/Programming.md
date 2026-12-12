# Programming

A [Controller](Controller.md) runs a program written in [Feedtape](Feedtape_Language.md), a text language. The program is written at a **Programmer** (or in the [Computer's](Electric_Controller.md#computer) Editor window) and printed onto a [medium](#media) that goes into the controller.

## The Programmer

The desk where you write a program. It is a text editor; **Print** writes the program onto a **Punch Card**.

```recipe
feedback:programmer
feedback:punch_card
```

Blank cards stack; printed cards don't.

Right-click the Programmer and put a blank Punch Card in its slot. The [Electric Programmer](Electric_Controller.md#electric-programmer) works the same way on other media. A text can hold up to 4096 characters.

## The editor

The editor suggests completions as you type: library functions, keywords, and the names in your program. The compiler checks the text on every edit. A mistake is underlined and its message is shown; the first error is also what a controller reports when it refuses to run the program.

A program with errors can still be printed. The controller does not run it and shows the first error.

Buttons:

- **Print** writes the program onto the medium in the slot. A printed Punch Card is read-only; print another card to change the program.
- **Erase** brings a program from a rewritable medium (Memory Board, Floppy Disk, USB Drive) back into the editor and blanks the medium. A Punch Card is not erasable.
- **Save function** writes the program's text onto a blank [Function Card](#function-cards) held in hand.
- **Nodes / Text** switches between the two views of the same program.

Close the Programmer only after printing. Unprinted edits are lost when it closes.

### Node view

The node view shows the same program as cards on a canvas. Changing a card changes the text, and changing the text changes the cards.

- **Order wires** (white) run from one card to the next, and from the body pins of `if`, `when`, loops and functions into what they run. They start at the **start** card.
- **Value wires** (coloured) run from a card into an input of another. Wiring `getTemp(x)` into `print` is the same as writing `print(getTemp(x))`.
- **Add a card:** right-click the canvas, or drag a wire onto empty space. Type to search the list.
- **Edit:** click an input or a card's title to type in it. Typing a sum or a call into an input makes cards for it. Click an operator's title to change the operator.
- **Cut a link:** hold Alt and click a pin or a wire.
- **Move around:** right-drag or middle-drag pans, the wheel zooms, **Home** fits the program.
- **Select:** drag a box over empty canvas. **Delete** removes the picked cards; **Ctrl+C**, **Ctrl+V**, **Ctrl+Z** and **Ctrl+Y** copy, paste, undo and redo.

A card with no wire from **start** stays on the canvas but is not part of the program. A text with an error has no cards to show until it is fixed in the text view.

## Media

Each host takes its own media. The mechanical Controller and Programmer take the Punch Card only. The [Electric Controller and Electric Programmer](Electric_Controller.md) take the Memory Board and the Floppy Disk. The [Computer's](Electric_Controller.md#computer) drive bays, running slot and editor take the Floppy Disk, and the USB Drive once a [USB Port](Electric_Controller.md#usb-port) is fitted. A Computer takes neither a Punch Card nor a Memory Board.

- **Punch Card**: written once. Mechanical hosts only. Holds 1 entry.
- **Memory Board**: rewritable. Press **Erase** at an electric Programmer to bring the program back into the editor, then print the next one onto the same board.
- **Floppy Disk**: rewritable the same way. Holds 8 entries.
- **USB Drive**: rewritable the same way. Holds 4 entries. The [circuit](Electronic_Circuit.md) it is crafted with is consumed into the drive. It goes only into a Computer fitted with a USB Port.

```recipe
feedback:memory_board
feedback:floppy_disk
feedback:usb_drive
```

## Capacity

Hardware sets how big a program can be, how much it remembers and how much it does each tick.

| Limit | Mechanical Controller | Electric hosts |
| --- | --- | --- |
| Work per tick | 10, or 20 with an **Escapement** | Five times the circuit's clock rate |
| Memory cells | 64, +64 per **Memory Drum** (up to 3) | 64, +64 per Memory Drum, + the circuit's memory times 32 |
| Program size | 256, +256 per **Card Rack** (up to 3) | The same |

Work is counted in operations; a program that has used its work for the tick pauses and carries on the next tick. A number, boolean or `none` takes one memory cell, text one cell per 8 characters, a table one cell plus its entries, and each running function call two cells plus its locals. A program that needs more memory than the host has stops with a message. A program larger than the host's size is refused.

A Controller riding in a [vehicle](Vehicles.md#autopilot) has a program size of 256 plus 64 for each element on its circuit. A [robot's](Robots.md#program-size) is 64 plus 32 per element. The parts are described on [Controller](Controller.md#memory-and-upgrades).

A program's top-level variables are saved with the controller and survive a reload. Editing or restarting the program clears them. A host that loses power for a long time and has a circuit whose [Lattice](Lattice.md#power-loss) does not hold also forgets them.

## Messages

`print` and the messages a stopped program leaves are kept, the last 8 lines per host. [Jade](Mod_Jade.md) on a controller shows the last line and any stop message. The [Computer's](Electric_Controller.md#built-in-apps) Monitor window shows the program's variables and all the messages, and its Terminal window shows the messages after the Computer's own log.

## Function Cards

A **Function Card** holds the text of a program. Hold a blank one in hand, write a program, and press **Save function** at the Programmer: the program's text goes onto the card.

```recipe
feedback:function_card
```

A saved card goes into a [Library Rack](#library-rack), which makes its functions callable by name.

## Library Rack

A **Library Rack** is a controller upgrade for the Controller, Electric Controller and Computer. It holds up to **4** Function Cards, and one fits per host.

```recipe
feedback:library_rack
```

- Right-click the host with the rack to fit it. Right-click the host with a saved Function Card to file the card in the rack. On a Controller an empty hand takes the last card out. A tool, such as a [Pry Bar](Pry_Bar.md), takes the rack off and drops its cards.
- The functions on the cards can be called by name from this controller's program and from the programs of controllers linked to it.
- A program on a host with a rack may declare `global function` definitions at its top level. Linked controllers can call them. Without a rack, a `global function` is a compile error.
- Linked controllers can read and write the top-level variables of a controller with a rack, with `device.get("name")` and `device.set("name", value)` ([Devices](Feedtape_Language.md#devices)). Without a rack, these calls stop with a message.

## Example: thermostat with a damper

Link a crucible with a mounted thermometer, its bellows clutch and its damper to the Controller with the [Data Connector](Data_Connector.md). They are named `furnace_1`, `clutch_1` and `flow_1`.

```
t = link("furnace_1")
bellows = link("clutch_1")
damper = link("flow_1")

when t.temperature() < 1360Tu
    bellows.on()
end

when t.temperature() > 1400Tu
    bellows.off()
    damper.on()
end

when t.temperature() < 1380Tu
    damper.off()
end
```

The bellows run while the crucible is cool and stop above 1400 Tu, where the damper opens. The gap between the thresholds keeps the switches from flapping; see [Holding a band](Controller.md#holding-a-band).
