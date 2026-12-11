# Controller

A mechanical logic box. It reads sensors, compares numbers, and switches things **on or off**, following a [Feedtape](Feedtape_Language.md) program punched into a **Punch Card**. It takes the Punch Card; the [Electric Controller](Electric_Controller.md) takes the Memory Board and the Floppy Disk, and the [Computer](Electric_Controller.md#computer) takes the Floppy Disk and USB Drive ([program media](Programming.md#media)).

It's the step up from a [Timer](Timer.md) or [Bimetallic Strip](Bimetallic_Strip.md): it can watch more than one thing, compare against any number you like, and switch several things at once.

## Crafting

```recipe
feedback:controller
```

## Setting it up

1. Write a program and print it onto a Punch Card at the [Programmer](Programming.md). A controller refuses to run a program with errors and shows the first one.
2. **Right-click the Controller with the printed card** to put it in. Right-click with an empty hand to take it out.
3. **Link what it reads and switches** to the Controller with the [Data Connector](Data_Connector.md): select a sensor or switchable block, then use the connector on the Controller. The Controller is a data node itself, so the link is made with wire like any other.
4. **Connect the Controller to a turning shaft.** It's mechanical, and it only thinks while it's being turned. It connects on any side and takes **2 Su**; even a [Hand Crank](Hand_Crank.md) (12 Su) is enough while you're turning it.

If the shaft stops, the controller stops making decisions, and everything it controls **stays as it was last set**.

## Circuit slot

A [circuit](Electronic_Circuit.md) is optional. **Right-click the Controller with a circuit** to seat it; an empty hand takes out the card first, then the circuit.

- **Pace.** A circuit's clock sets how much work the program does each tick ([Capacity](Programming.md#capacity)). A fast circuit does more; a slow, cold or dead one stays near the bottom.
- **Reading.** A circuit's noise makes the numbers a program reads wobble by a few percent; a quiet circuit reads steadily, and with none the reading is as noisy as a circuit can be. Yes/no readings are exact.
- **Steadiness.** A [Resonator](Resonator.md) on the circuit makes the clock step evenly and cuts the wobble of readings further.
- **Extra memory.** A [Lattice](Lattice.md) on the circuit adds program memory on top of the Memory Drums. A program that needs it does not run without the circuit, so the circuit stays in while it does.
- **Learned readings.** A lattice also holds a reading that stays close to the last one, so noise does not show, and lets a real change through at once.
- **Forgetting.** After a long time with the shaft stopped, a circuit whose lattice does not [hold](Lattice.md#power-loss) loses the program's variables.
- **Longer links.** A circuit with gain lengthens a [Data Connector](Data_Connector.md#linking-nodes) link that ends at the Controller.

The Controller does not heat a [tubed](Vacuum_Tube.md) circuit; see [Warming up](Electronic_Circuit.md#warming-up).

## What it can read

A program reads any node linked to the Controller that offers the signal it asks for:

- a [mounted instrument](Instruments.md#mounting-an-instrument) or [sensor](Sensors.md); one mounted on the Controller itself needs no wire
- a [Lathe](Lathe.md) (how much it has cut off its workpiece)
- anything it can switch (below): **whether it's on**, as `engaged()`. See [Holding a band](#holding-a-band).
- a [Driver's Seat](Vehicles.md#the-drivers-seat): how far a key is pressed
- another Controller's variables (see [Reading another Controller's variables](#reading-another-controllers-variables))
- a robot, through a [Radio Mast](Radio_Mast.md): its senses

## What it can switch

A program switches a linked node with `on()`, `off()` and `set()`. These turn on and off:

- [Clutch](Clutch.md) and [Overspeed Trip](Clutch.md#overspeed-trip)
- [Valve](Valve.md)
- [Damper](Damper.md)
- [Engine](Engine.md)
- [Thruster](Thruster.md)
- [Breaker](Breaker.md)
- a robot's actions, through a [Radio Mast](Radio_Mast.md)
- another Controller's variables (see [Reading another Controller's variables](#reading-another-controllers-variables))

`on()` switches the target **on**: clutch engaged, valve open, damper open, engine or thruster running, breaker closed. `off()` switches it **off**.

## Linked nodes

A Controller binds **8** linked nodes, and **4** more for each [Card Rack](#memory-and-upgrades) fitted. A program reaches each linked node by a name such as `furnace_1`, or searches the links by kind, signal and link color ([Devices](Feedtape_Language.md#devices)). A reading from a node that is gone is `none`.

## Switching energy

A Controller connects to the things that let energy through (a clutch passes rotation, a valve passes air or steam, a breaker passes current) and opens or closes them. To control a hammer or a bellows, switch what feeds it.

Those are **on/off switches**, so the Controller sends them on or off. A crucible that swings back and forth around the target is steadied physically: a heavier vessel, insulation, less air per stroke. See [Bimetallic Strip](Bimetallic_Strip.md#overshoot).

It also connects to **car parts**. An engine's throttle (how much fuel and air the engine gets) takes a number through `level`. A number sent to a clutch or valve does nothing.

## Holding a band

A single comparison ("bellows on below 1380") flips the switch every time the reading crosses the line, which can be many times a second. That's hard on anything that wears when switched under load, like a [Breaker](Breaker.md).

A **band** (a deadband) uses two thresholds: turn on below the bottom, turn off above the top, and in between leave it as it is. Two `when` handlers write it:

```
when t.temperature() < 1360Tu
    bellows.on()
end

when t.temperature() > 1400Tu
    bellows.off()
end
```

`engaged()` reads whether a switchable block is on, for a program that needs the state back.

## Reading another Controller's variables

A Controller with a [Library Rack](Programming.md#library-rack) shares its top-level variables. Link it to this Controller with the [Data Connector](Data_Connector.md), then:

- `other.get("name")` reads one of its variables.
- `other.set("name", value)` writes one.

The other Controller sees the value on its next step. A fleet of robots, or several Controllers, can share state this way. Without a rack these calls stop with a message.

## Memory and upgrades

A bare Controller runs a program of up to **256** operations with **64** memory cells and does **10** operations of work each tick. Parts fitted by **right-clicking the Controller with them** stretch that ([Capacity](Programming.md#capacity) explains the units):

| Part | Gives | Up to |
| --- | --- | --- |
| **Memory Drum** | 64 more memory cells | 3 |
| **Card Rack** | 256 more operations of program size and 4 more linked nodes | 3 |
| **Escapement** | Work per tick rises from 10 to 20 | 1 |
| **Library Rack** | Holds 4 [Function Cards](Programming.md#function-cards); allows global functions and shared variables | 1 |

A program larger than the fitted parts allow is refused when you try to put it in. A [Pry Bar](Pry_Bar.md) does not pry off a part the program in the Controller needs. Variable values survive a reload. A stopped shaft freezes variables and timers along with everything else.

### Crafting the parts

```recipe
feedback:memory_drum
feedback:card_rack
feedback:escapement
```

The [Library Rack](Programming.md#library-rack) recipe is on the Programming page.
