# Guide: Moving Items

A path from a first belt line to a [tube](Pneumatic_Tube.md) link and a pair of [Ender Ports](Ender_Port.md). To store what arrives, see [Guide: Building a Warehouse](Guide_Building_a_Warehouse.md).

## Which to use

| Mover | What it does | What it needs |
| --- | --- | --- |
| [Conveyor Belt](Conveyor_Belt.md) | Carries cargo in the open, block by block, and [modules](Belt_Modules.md) sort and condition it on the way | A [Belt Head Roller](Conveyor_Belt.md#belt-head-roller) on a [shaft](Shaft.md) for each straight run |
| [Pneumatic tube](Pneumatic_Tube.md) | Carries items packed in [carriers](Carrier.md), routed by color; wide-bore runs also carry players | Two [Tube Stations](Tube_Station.md), carriers and air under pressure |
| [Ender Port](Ender_Port.md) | Moves items between two bonded ports at any distance, across dimensions | [Liquid Teleportant](Liquid_Teleportant.md), and both ends loaded |

## A first belt line

1. Make [belt cells](Conveyor_Belt.md#crafting) and a [Belt Head Roller](Conveyor_Belt.md#belt-head-roller). A leather band does for cold cargo.
2. Place the cells in a straight line, looking the way the cargo is to travel.
3. Place the head roller as the **last** cell, at the exit end.
4. Run a shaft into the roller from either side across the belt. A faster shaft moves cargo faster, and a loaded belt loads the shaft ([Rotation](Rotation.md)).
5. To load from a chest, use a [Belt Funnel (Input)](Belt_Modules.md#belt-funnel-input) on the cell face that is to touch the chest, then place the chest against it. It pulls while the belt moves.
6. To unload into a chest, use a [Belt Funnel (Output)](Belt_Modules.md#belt-funnel-output) on the front face of the head roller, then place the chest there.
7. To turn a corner, end the run with its own roller and start the next run, facing across the first, in the block ahead of that roller. Cargo lands in the middle of the next cell.

Failure points:

- **Cargo waits at the end.** A bare end passes cargo only to another belt. A chest, station, port or dock needs a funnel or a [chute](Belt_Modules.md#belt-chute).
- **The belt stands still.** Check the shaft, and that the roller is the last cell of its run. Each straight run needs its own roller, or a powered [Linear Motor Coil](Belt_Modules.md#linear-motor-coil).
- **A hopper does not load the belt.** Hoppers, Tube Stations and Ender Ports cannot push onto a belt. Pull from their inventory with an input funnel, or drop items on the band.
- **A jam.** Right-click the top of a cell with an empty hand to take a unit off.

## Slopes and heat

1. To make a rise or a drop, place the cell level, then sneak and use a belt item in the main hand on it: once for up, twice for down. Place the next cell ahead of it, one block higher or lower. The head roller stays level.
2. On a rise, the band's grip and the cargo's grip together decide whether cargo climbs ([Slopes](Conveyor_Belt.md#slopes)). A cleat or a grippier band helps; the [Blueprint Table](Blueprint_Table.md) shows a drawing's grip.
3. Keep the band dry. A [Belt Hood](Belt_Modules.md#belt-hood) keeps rain and fluid from above off a cell.
4. For hot cargo, use a link band, or cool the cargo first with a [Belt Cooler](Belt_Modules.md#belt-cooler) or [Belt Fan](Belt_Modules.md#belt-fan).

Failure points:

- **Cargo waits at the foot of a rise.** The grip is too low, or the band is wet.
- **The run slows.** Cargo hotter than a band's limit has worn it ([Heat](Conveyor_Belt.md#heat)).

## Sorting on a belt

1. Pick the property that tells your cargo apart, and the [sorting module](Belt_Modules.md#sorting) that reads it. JEI shows several of each material's bands under **Sorts as**.
2. Give the matching cargo somewhere to go beside the cell: a container or another belt. Open air drops it on the ground.
3. Use the module on that side face of the cell. A side-reading module used on the top face acts to your right.
4. Right-click the side of the cell with an empty hand to choose the band.
5. Run an LV wire to a module that draws current ([Fitting and using](Belt_Modules.md#fitting-and-using)).

Failure points:

- **The line stops at a reader.** A solid block with no inventory on the sweep side holds the matching unit and everything behind it.
- **Everything passes.** A powered module has no current, or a switchable one is released.
- **Wrong pieces swept.** Readings near a band's edge can be wrong. An [optical reader](Belt_Modules.md#belt-optical-reader) gets dirty and a [screen](Belt_Modules.md#belt-screen) clogs: wipe either with an empty hand.

## A first tube link

1. Craft [tubes](Pneumatic_Tube.md#crafting) from copper tubing, and lay them as one connected line.
2. Craft two [Tube Stations](Tube_Station.md). Place each by clicking an end of the tube line, so that its mouth faces the tube.
3. Craft [carriers](Carrier.md) and use them on the sending station. It takes empty carriers with no address.
4. Supply air. Either run a [pipe](Pipe.md) holding gas against a tube, or point the front of a [Gas Compressor](Gas_Compressor.md) at one. A compressor with no gas behind it needs an [Air Intake](Gas_Compressor.md#air-intake).
5. Right-click a tube with an empty hand to read the run's pressure.
6. Feed the sending station with a [Hopper](Hopper.md), or with an output funnel on a belt.
7. Put a container against any side of the receiving station other than its mouth.

Failure points:

- **Burst.** A compressor can drive a tube past the [pressure it stands](Pneumatic_Tube.md#using-it). Stop it with a [Clutch](Clutch.md) before that. A pipe fills a tube only to a safe pressure, and the pipe run itself [can burst](Pipe.md#gas-and-pressure) if a compressor drives it too high.
- **Nothing moves.** The pressure is too low. A run starts empty again after it has been unloaded.
- **A carrier sticks in the tube.** The load is too heavy for the [bore](Pneumatic_Tube.md#kinds). Break the tube block holding it to get it back, and use wide-bore tube or lighter items.

## Routing with junctions

1. Place a [Tube Junction](Pneumatic_Tube.md#tube-junction) where the line branches.
2. Use a dye on the sending station to set the address of its carriers.
3. Use the matching dye on the junction face that leads to the destination.
4. To catch carriers that match no face, use a [Programmed Junction](Pneumatic_Tube.md#programmed-junction) and mark a face as the return line.

A station can also read each item with a [Sort Gauge](Tube_Station.md#sorting-at-the-station): use the gauge, held in the main hand, on the station to choose a property and band. Then sneak and use a dye in the main hand to set the address for items in the band. A dye used without sneaking sets the address for all others. With two different colors, the groups part at a junction. [Tube Station](Tube_Station.md#sorting-at-the-station) covers adding stages, and the [Sorting Station](Tube_Station.md#sorting-station) its reject address.

Failure points:

- **Strays.** A plain junction sends an unmatched carrier out of its [first open face](Pneumatic_Tube.md#tube-junction), even one addressed to another color.
- **Dead ends.** A carrier with no way on waits there. Carriers do not turn back.

## Keeping carriers moving

1. Send traffic both ways, or return the empty carriers by hand, belt or Ender Port. They stay at the station that receives them.
2. Use one kind of carrier at each station. A station that cannot stock an arriving carrier leaves it waiting in the tube.
3. Give every receiving station a container with room.
4. Keep hoppers and input funnels from pulling on a station: once its output is empty they take its carriers and pod.

Failure points:

- **The sender stops.** Its carrier stock is empty.
- **The run backs up.** The receiving station's carrier stock is full, holds the other kind, or its output still holds items.

## Faster tubes

1. Raise the pressure, within the burst limit.
2. Replace plain tube with [Lined Tube](Pneumatic_Tube.md#kinds).
3. Use [Magnetic Carriers](Carrier.md#magnetic-carrier) and set powered [Linear Motor Rings](Pneumatic_Tube.md#linear-motor-ring) against tube blocks.
4. For the fastest run, use [Evacuated Tube](Pneumatic_Tube.md#kinds) from end to end, with a [Vacuum Pump](Pneumatic_Tube.md#vacuum-pump) on a shaft facing one of its tubes.

Failure points:

- **A carrier stops on an evacuated run.** A junction or another kind of tube needs air pressure, which the vacuum removes.
- **Air rushes in.** The pump has stopped or is too slow ([Losing the vacuum](Pneumatic_Tube.md#losing-the-vacuum)).

## Pods

1. Build [wide-bore tube](Pneumatic_Tube.md#kinds) all the way, including the tube at each station mouth. Junctions are wide.
2. Use a [pod](Carrier.md#pod) on the station.
3. Right-click the station with an empty hand to board. Sneak to step out.

Failure point: a receiving station that already holds a pod cannot take yours, and you stay in the tube until you sneak out.

## Ender Ports

1. Craft a [bonded pair](Ender_Port.md#crafting).
2. Place one port at each end.
3. Pipe [Liquid Teleportant](Liquid_Teleportant.md#using-it) into the port that sends.
4. Feed that port with a hopper, a station's output or an output funnel. Put a container beside the other port.
5. Use a [Chunk Anchor](Ender_Port.md#chunk-anchor) on any port that is to work with nobody near.

Failure points:

- **A stack is lost.** A pair in use that [runs dry](Ender_Port.md#running-dry) destroys the waiting stack.
- **Nothing crosses.** Right-click the port: check its teleportant and its partner's state, empty the partner's output, and look for a shulker box beside either port.

## Automation

- Link a [Belt Counter](Belt_Modules.md#belt-counter) to a [Controller](Controller.md) with the [Data Connector](Data_Connector.md) to read a count or a rate.
- A Controller can engage and release a [gate](Belt_Modules.md#belt-gate), [diverter](Belt_Modules.md#belt-diverter), [electromagnet](Belt_Modules.md#belt-electromagnet) or [air jet](Belt_Modules.md#belt-air-jet) fitted on a belt cell. A gate or diverter on a head roller works by hand only.
