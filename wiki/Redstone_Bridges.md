# Redstone Bridges

Three blocks join Feedback machines to vanilla redstone, and every machine with a switch answers to redstone on its own. In the recipes for these blocks, any item in the common redstone-dust tag serves as redstone dust.

## Redstone on a switch

Any Feedback machine a [Controller](Controller.md) can start and stop also starts and stops from redstone. A redstone signal arriving at the machine switches it on; the signal dropping switches it off. Nothing needs to be fitted. A machine that a controller is also driving takes whichever change arrived last.

## Redstone Emitter

Turns a data signal into redstone. A controller, timer or sensor program switches it like any other machine; when it is on it puts a full redstone signal out of every face. Use it to drive a piston, lamp or door from a [sensor](Sensors.md).

```recipe
feedback:redstone_emitter
```

## Redstone Receiver

Turns redstone into a data reading. Redstone arriving at any face is read by a Sensor card on the control signal linked to it with the [Data Connector](Data_Connector.md), as a number from 0 (none) to 15 (full strength). The reading follows the signal as it changes, so a program can follow a vanilla lever, pressure plate or detector. See [Sensors](Sensors.md) for linking a reading to a [Controller](Controller.md).

```recipe
feedback:redstone_receiver
```

## Analog Adapter

A fitting for a machine with a variable setting. Right-click a face of the machine with it; redstone power arriving at that face then sets the setting from none to full in fifteen even steps: power 15 is full, power 0 is none. The [Valve](Valve.md) has one, its opening, which scales the flow it passes; an engine has its throttle, and a transmission its gear. Take the adapter off with a [Pry Bar](Pry_Bar.md) and the machine returns to full. A machine with no variable setting ignores it.

```recipe
feedback:analog_adapter
```

## See also

- [Controller](Controller.md) for starting and stopping machines from sensors.
- [Sensors](Sensors.md) for what a controller can read.
