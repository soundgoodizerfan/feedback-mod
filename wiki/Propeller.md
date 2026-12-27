# Propeller

A modular propeller that sits on a [shaft](Shaft.md) and pulls a [vehicle](Vehicles.md) along its facing. It loads the shaft like a drag.

## Building it

Draw the propeller at the [Blueprint Table](Blueprint_Table.md) (pick *Propeller* in the type row), set the diameter, shape its parts at the [Smithing Table](Smithing_Table.md), and assemble them at the [Engineering Table](Engineering_Table.md) with two [fasteners](Fasteners.md). Drawing and assembling it take the Propellers Treatise ([Treatise](Treatise.md)); the blueprint in the blueprint slot judges the fit against your drawing.

| Part | Choices | What it sets |
| --- | --- | --- |
| **Prop Hub** | **blades** axis, 2 to 4 | The number of blades. More blades pull harder for the same diameter and weigh more. Made from ingots. |
| **Prop Blades** | **pitch** axis: fine, medium or coarse | The blade angle. Made from plate. |
| **Pitch linkage** (optional addon) | A rod in the hub that turns the blades. A [Controller](Controller.md) program then sets the pitch; see [Pitch control](#pitch-control). |

The **diameter** is set on the blades, from 80 to 600 cm. The blades' metal needs a measured yield strength: it sets the tip speed the blades survive. The propeller's weight follows the blade metal's density, the hub and the length of each blade. On a vehicle it weighs what the Blueprint Table's mass bar shows, and a heavy propeller is slow to spin up and to slow down.

## Using it

Place the propeller on the end of a shaft. The shaft runs along the propeller's facing, and the craft is pushed along that facing. It pulls only when the shaft turns.

The block is a small hub and shaft; the blades are drawn in the world around it. Their count, diameter and pitch angle (fine, medium, coarse) match the design, and the blade metal tints them. The blades spin with the shaft, and spin the other way when the shaft is reversed.

With [Jade](https://modrinth.com/mod/jade) it reads **Still**, **Pulling**, **Stalled** or **Blade tips too fast**, and **Blades worn** when they are.

## How it works

Thrust grows with the shaft's turns, the disc diameter, the blade count, the pitch and the air density, and falls as the craft gains airspeed.

- **Pitch.** Fine pitch pulls hard from a standstill and quits at low speed. Coarse pitch pulls less but keeps pulling at speed. Medium is between.
- **Thin air.** Thrust and the load on the shaft both fall with air density. See [air drag](Vehicles.md#air-density).
- **Stall.** Past the speed where a prop's thrust reaches zero it reads *Stalled*.
- **Windmilling.** Past that speed, the airflow along the thrust turns the shaft the way it is driven, so a propeller in a dive spins up. A [Freewheel](Clutch.md#freewheel) lets it overrun the drive.
- **Reverse.** A shaft turning backwards pushes the craft the other way, with noticeably weaker thrust than forward.
- **Reaction.** The torque the blades take from the shaft pushes the airframe the other way, so a lone propeller rolls the craft against its spin.
- **Water.** Under water a propeller is a ship's screw, with a load about 816 times that of air.

## Pitch control

With a pitch linkage, a [Controller](Controller.md) program sets the pitch as an analog level on the *Pitch* channel with `level`. From 0 to 0.2 the blades are in **reverse pitch**, fading to feathered at 0.2. Above that the pitch runs continuously from fine to coarse. Without a program the blades keep their built pitch.

## Rotors

A propeller facing up is a **rotor**: it lifts the craft, which gives a hover or a helicopter. The reaction torque spins the craft the other way, so a lone rotor turns the craft around it. A tail rotor, or a counter-rotating pair of rotors, cancels the spin.

## Misuse and hazards

Blade tips faster than the metal survives lose thrust and **wear the blades**. The limit is lower in water (about 40 m/s) and near the speed of sound in air. Worn blades pull less. See [Hazards](Hazards.md).

A propeller keeps its built parts when broken. **Ward** on the hub or blades slows the wear of blade tips over speed; **Mend** closes it, paid in experience ([Enchanting Table](Enchanting_Table.md#on-a-machine)).
