# Rotation

Most machines in Feedback run on **rotation**: spinning shafts carrying torque from a source to the machines that use it.

## The basics

- A **source** makes rotation: [Water Wheel](Water_Wheel.md), [Steam Engine](Steam_Engine.md), [Engine](Engine.md), [Hand Crank](Hand_Crank.md), [Dynamotor](Dynamotor.md) (as a motor).
- **Shafts**, [cogs](Cogs.md), [gearboxes](Cogs.md#gearbox) and [pulleys](Pulleys.md) carry it, and a [Drive Joint](Drive_Joint.md) pair carries it between physics bodies.
- **Machines** use it: [hammers](Mechanical_Hammer.md) (through a [Crank Linkage](Crank_Linkage.md)), [presses](Mechanical_Press.md), [mills](Rolling_Mill.md), [lathes](Lathe.md) and so on.

Everything touching along a shaft line is one **network**, and the whole network turns together.

## Power: Su

Every source turns with a certain amount of **torque**, and every machine takes some. Both are measured in **Su**. Power is torque times speed, so the same torque costs more at a higher RPM. The tables below list the figures. With an [instrument](Instruments.md) that reads speed, Jade shows a network's torque load against its torque in Su; without one it shows a word.

| Source | Su | Speed |
| --- | --- | --- |
| [Hand Crank](Hand_Crank.md) | 12 | 32 RPM |
| [Steam Engine](Steam_Engine.md) | 64 | 16 RPM |
| [Water Wheel](Water_Wheel.md) | 256 for a 200 cm, 8-bucket wheel | 4 RPM per side of flowing water for that wheel, up to four sides |
| [Engine](Engine.md) | set by its design | set by its design |

| Machine | Su |
| --- | --- |
| [Controller](Controller.md) | 2 |
| [Pump](Pump.md) | 8 |
| [Drill Press](Drill_Press.md) | 20 |
| [Gear Cutter](Gear_Cutter.md) | 24 |
| [Mixer](Mixer.md) | 24 |
| [Powered Bellows](Powered_Bellows.md) | 24 |
| [Lathe](Lathe.md) | 28 |
| [Grinding Wheel](Grinding_Wheel.md) | 30 |
| [Threshing Machine](Threshing_Machine.md) | 32 |
| [Wire Drawer](Wire_Drawer.md) | 36 |
| [Rolling Mill](Rolling_Mill.md) | 64 |
| [Mechanical Hammer](Mechanical_Hammer.md) | 80 |
| [Puddling Furnace](Puddling_Furnace.md) | 80 |
| [Mechanical Press](Mechanical_Press.md) | 110 |

A water wheel carries three hammers (240 Su) but not four.

Sources on the same network add their capacity together. When they turn at different speeds, the run follows the fastest source. A slower source adds its torque only while the run turns below its own speed, so a source added to a running line shares the load. A source starting, stopping or changing throttle or band moves the run's speed smoothly, and the run keeps its momentum when a source stops. A [bearing](Rotary_Bearing.md) holding a spinning body, a finespace bearing and a tire on the road pull the run toward their own speed the same way. [Belts](Pulleys.md), motors, [Rotation Adapters](Rotation_Adapter.md) and the outputs of a [Differential](Differential.md) drive a run by the same rule.

## Overload

A network carrying more than its sources can give is **overloaded**. Its drive cuts out, and it **winds down** to a stop under its own load, undamaged.

You'll know because the **sources smoke and creak**: every so often when the network is close to its limit, and more insistently when it's overloaded. Jade shows *Straining* (above 90% of capacity) or *Overloaded* on any part of the network. A straining network takes much longer to come up to speed, because only the spare 10% is left to accelerate it. Take some load off, or add another source.

## Speed and momentum

A network **spins up** using whatever spare power it has, so a lightly loaded network gets up to speed fast and a heavily loaded one takes a while. Heavy things on the line (water wheels, steam engines, big cogs) make it slower to change speed in both directions.

Cut the power and a network **coasts** down. Machines on it keep working, a little, until it stops.

Jade describes speed in words: *Stopped*, *Turning slowly* (under 8 RPM), *Turning*, *Spinning fast* (24 RPM and up).

## Friction

Every shaft, cog and gearbox costs a little power, and more the faster it spins:

| Part | Friction per RPM |
| --- | --- |
| [Bearing](Bearing.md) | 0.04 Su |
| [Shaft](Shaft.md), Small [Cog](Cogs.md), [Pulley](Pulleys.md) | 0.1 Su |
| Large Cog | 0.15 Su |
| [Gearbox](Cogs.md#gearbox), [Flywheel](Flywheel.md), [Rotation Adapter](Rotation_Adapter.md), [Rotary Bearing](Rotary_Bearing.md), [Ring Gear](Ring_Gear.md) | 0.2 Su |

So twenty shafts at 16 RPM cost 32 Su, half a steam engine. A network speeds up until its spare power runs out, so a long run turns slower. A stopped shaft costs nothing. Gearing a branch *up* to a higher speed makes its friction costlier still. A straight run of more than 4 plain shafts with no bearing or other block in it costs double ([Shaft](Shaft.md#unsupported-spans)). A block costs the same friction at any distance from the source.

## Gearing

Gearing trades speed for torque. Slow a line down with [cogs](Cogs.md) and each turn pushes harder; speed it up and each turn pushes softer. A machine geared up to turn faster takes more of the run's torque, and one geared down takes less. A source geared down gives more torque at a lower speed. Where a belt, an adapter, a [Freewheel](Clutch.md#freewheel) or a splitter joins runs of different gearing, the torque crossing between them follows the same rule: the power stays the same, so the side turning slower carries more torque. For the hammer that's the difference between a blow that shapes steel and one that does nothing. See [Crank Linkage](Crank_Linkage.md#gearing).

## Stopping things

- A [Clutch](Clutch.md) disconnects everything past it.
- An [Overspeed Trip](Clutch.md#overspeed-trip) disconnects automatically above 48 RPM.
- A [Flywheel](Flywheel.md) smooths a line out and makes it coast longer.
- A [Timer](Timer.md) or [Controller](Controller.md) can work a clutch for you.

Disconnecting applies no brake: the far side coasts down.
