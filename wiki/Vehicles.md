# Vehicles

A vehicle is a build of [finespace](Finespace.md) and full-size blocks that a [Lift](#the-lift) turns into one moving physics body. Joints let parts of it turn, swing or slide, wheels carry it over the ground, wings carry it through the air, and every part has the weight of what it is made of.

## The parts

| Item | Use |
| --- | --- |
| **[Lift](#the-lift)** | The stand you build on. Turns what is on it into a single moving object. |
| **[Mote](Finespace.md#motes)** | A 64th of a block, cut from a whole block; what finespace is built from. |
| **[Fine Gauge](Finespace.md#fine-gauge)** | Sets single, line, box, mirror or wedge placement of motes. |
| **[Fine Wedge](Finespace.md#fine-wedge)** | A four-step ramp voxel. |
| **[Joints](#joints)** | [Rotary Bearing](Rotary_Bearing.md), [Ring Gear](Ring_Gear.md), [Large Ring Gear](Ring_Gear.md#large-ring-gear), [Ball Joint](Joints.md#ball-joint), [Locked Joint](Joints.md#locked-joint), [Slider Joint](Joints.md#slider-joint) and [Piston Joint](Joints.md#piston-joint), each placed against a block or as a voxel of finespace. |
| **[Weld Tool](Weld_Tool.md)** | Welds blocks into groups that joints and the lift move by, and joins two bodies. |
| **[Spring Mount](Spring_Mount.md)** | Ends of a metal suspension spring. |
| **[Drive Joint](Drive_Joint.md)** | Ends of a drive shaft that carries rotation between bodies. |
| **[Engine](Engine.md)** | Power. Drawn at the Blueprint Table, built at the [Engineering Table](Engineering_Table.md). |
| **[Transmission](Transmission.md)** | Gears and a clutch. Drawn at the Blueprint Table, built at the [Engineering Table](Engineering_Table.md). |
| **[Clutch](Clutch.md)** | Can be a voxel of finespace that a program switches. |
| **[Thruster](Thruster.md)** | Pushes the whole body along its facing; burns liquid fuel. |
| **[Gun Mount](Gun_Mount.md)** | Holds one gun and fires it along its facing; the recoil pushes the body. |
| **[Propeller](Propeller.md)** | Pulls the whole body along its facing from a turning shaft. |
| **[Gas Cell](Gas_Cell.md)** | Holds a lift gas; an [Airship](Airship.md) floats on a block of them. |
| **[Flight Sensor](Instruments.md#flight-sensor)** | Reads altitude, airspeed, pitch, roll, vertical speed or air density for a program; mounted on a [Machine Casing](Machine_Casing.md) or controller, an empty-hand right-click opens the [Contraption Diagram](Instruments.md#contraption-diagram) of every force on the vehicle. |
| **[Bearing Sensor](Bearing_Sensor.md)** | In the [Gap](The_Gap.md), reads the turn, tip or distance to the End for a program. |
| **[Driver's Seat](#the-drivers-seat)** | Sit in it; your keyboard becomes the car's controls. |

An engine, transmission, propeller, jet or thruster weighs on a vehicle what the **mass** bar of its drawing on the Blueprint Table shows, and the total mass the lift reports includes it.

## The Lift

```recipe
feedback:lift
```

It is a broad light-gray housing with a mounting block at each corner, a verdigris-teal cylinder, and a platform with brass brackets under its edges. A front console with a dark display of small blue and green indicator lights faces the player who placed it.

1. Place a **Lift** and build on top of it. Everything that touches the lift, block to block, becomes the vehicle, with the rest of any [weld group](Weld_Tool.md) among it: finespace, bearings and other joints, adapters, thrusters, seats. **It mustn't touch the ground or anything else**, or the lift complains *"Too big -- is it touching something besides the lift?"*
2. **Right-click** the lift. Everything on it becomes one object, held still: *"Lifted."*
   The message also shows the vehicle's **total mass** in Mu and its **center of mass**, as an offset from the middle of the lift's top face; it shows again each time you raise or lower the lift. If thrusters with fuel are fitted, it also gives how many times its own weight their upward push would lift.
   A body that a [joint](#joints) has turned out (a wheel on a bearing, an arm on a ball joint) rides along with the lift and keeps its angle. If the joints form closed loops, the message adds *"N closed joint loops: they will be stiff and may jitter."* A vehicle with loops still lifts. Where the joints form a closed ring (every body in it holds another), putting the vehicle back as blocks, or taking it into a Lift item, lets a [Joint Link](Joints.md#joint-link) go to open the ring. A ring with no Joint Link in it is refused with *"Something is in the way of putting it back as blocks."*
   Joints you assembled before the build was lowered are assembled again as it lifts, in the order you assembled them. A joint you put back by hand is left unassembled.
3. **Right-click** again to raise it a step, and **sneak-right-click** to lower it. It goes up to 10 steps.
4. **Sneak-right-click at the bottom** (step 0) to put the vehicle back into the world as ordinary blocks, where it stands: *"Back in the world as blocks."* Every hanging body is put back into the main body (the one no joint holds) first, the outermost first, each at the nearest quarter turn, and then the finespace and blocks return. If anything is in the way you get *"Something is in the way..."* and nothing moves.
5. **Break the lift** to drop the vehicle into the world, where gravity takes over. A [Wrench](Wrench.md) takes a lift apart quickly.

While the vehicle is raised, the platform and its brackets rise with the vehicle, joined to the cylinder by a bronze ram. A lift that is part of a vehicle itself cannot lift anything. A [Controller](Controller.md) program that reaches a block of the vehicle follows that block when the vehicle is lifted or lowered.

### Carrying a creation

Right-click any creation with a **Lift item** and the whole thing goes *into the item*, with every block and everything in every chest: *"Picked up (N blocks)."* Hanging bodies are put back first, as when lowering. Clicking any part of a vehicle, a swinging arm included, takes the whole vehicle. The tooltip shows how big it is. Right-click the ground to set it back down on a new lift, already held, with its joints assembled again as above. If anything is in the way you get *"No room to put it down here,"* and nothing is placed.

## Building in finespace

Cut a block into [motes](Finespace.md#motes) and place them with right-click: each mote is a voxel a quarter of a block on a side, up to 64 to a block of [Finespace](Finespace.md). Mine a voxel to take it out and get its mote back. A [Fine Gauge](Finespace.md#fine-gauge) in either hand changes how motes go in: a line, a filled box, a ramp, or mirrored across up to three planes. A block of Finespace weighs its voxels by what they are made of, and a hosted machine by its design. Bodies collide voxel by voxel, so several spinning arms fit in one block as long as their voxels do not touch.

Shafts, cogs and bearings in finespace join full-size rotation through a [Rotation Adapter](Rotation_Adapter.md). [Pulleys](Pulleys.md#pulleys-in-finespace) in finespace join each other by belt. A [Differential](Differential.md) shares a drive shaft between two axles.

A modular machine such as a thruster, dynamotor or gas tank can take one voxel of existing finespace and work there at a 64th of its size; a thruster in a voxel pushes the body, and a dynamotor in a voxel couples to finespace shafts and the cable it touches. See [Machines in finespace](Finespace.md#machines-in-finespace).

## Joints

A joint is a block you place against a block or in finespace, with its **front** toward the part that should move. Use it with an **empty hand** to assemble what is joined to its front face, block to block, into a second body; use it again to put that body back. [Welds](Weld_Tool.md#what-a-weld-changes) change what a joint takes. Only the voxels joined to the front face move; the rest of the block stays. Putting back snaps a body to the nearest of the 24 ways a cube can be turned; a hinge's body lands at the nearest quarter turn.

| Joint | The body |
| --- | --- |
| [Rotary Bearing](Rotary_Bearing.md) | Turns about its axis. Its role sets whether the shaft turns it, a program steers it, or a program sets it as a roll, pitch or yaw surface. |
| [Ring Gear](Ring_Gear.md) | Turns about its axis, driven from the side by a cog. |
| [Large Ring Gear](Ring_Gear.md#large-ring-gear) | Turns about its axis, driven from the side by a cog with a large cog's teeth. |
| [Ball Joint](Joints.md#ball-joint) | Swings inside a cone. |
| [Locked Joint](Joints.md#locked-joint) | Holds two bodies as one rigid piece; can anchor to a world block or dock a craft to another body; a controller program can release it to drop a stage. |
| [Slider Joint](Joints.md#slider-joint) | Slides along its front axis against a spring: suspension. |
| [Piston Joint](Joints.md#piston-joint) | Slides to a level a program sets. |

The [Ball](Joints.md#ball-joint), [Locked](Joints.md#locked-joint), [Slider](Joints.md#slider-joint) and [Piston](Joints.md#piston-joint) Joints work the same as full-size blocks and as voxels. A joint can sit on a body that another joint turned, so an arm can carry a wheel. Put the outermost body back first.

Breaking an assembled bearing, as a voxel of finespace or as a full-size block, puts its body back into the world as voxels or blocks, as a click would. The body is let go only if something blocks the put-back or it carries a body of its own. A [Joint Link](Joints.md#joint-link) holds a lifted body to a joint voxel without making another body. Putting the vehicle back as blocks, or taking it into a Lift item, lets its links go.

Full-size blocks touching an arm in finespace join it when its bearing is inside a body. Putting such an arm back lands them only at turns that put them on the grid; otherwise the message says to turn it back first.

A [Data Connector](Data_Connector.md) picks a single joint voxel, so a [Controller](Controller.md) program can brake or steer a bearing, set a piston's level or switch a [Clutch](Clutch.md#fine-clutch) in finespace.

## Floating on a magnet

A [Levitation Plate](Levitation.md#levitation-plate) in a vehicle floats above a powered [Electromagnet](Electromagnet.md).

## Wheels

There are two kinds of wheel, both a [Tire Hub](Tire.md#tire-hub) with a [tire](Tire.md) fitted:

- A **full-size hub** on a body, driven by a shaft through its axle. See [Full-size hub](Tire.md#full-size-hub).
- A **finespace hub** voxel on a body that a [Rotary Bearing](Rotary_Bearing.md) with role 0 turns. See [Finespace hub](Tire.md#finespace-hub).

The tire has no collision box of its own; the wheel rides on the ground below its axle, and its rim is stopped by walls.

- **Radius.** The hub's size sets the wheel's radius, from the axle to the tread.
- **Grip.** The tire pushes the vehicle as hard as the tire's friction against the ground's allows. A wheel pushed past its grip slips.
- **Rolling resistance.** Rolling costs speed: a soft tire and loose or sinking ground roll harder, and ice wastes none.
- **Drive.** The road pulls the shaft toward the wheel's rolling speed, limited by grip: a stuck or slow vehicle brakes the line, and a vehicle rolling downhill turns the shaft. All driven wheels on one shaft run at the same speed; a [Differential](Differential.md) lets two wheels turn at different speeds.

Finespace wheels also have these:

- **Tire wear.** A tire wears by distance rolled on the ground, and faster while it skids past its grip. A softer tire material wears faster. Grip falls with the wear, to a floor of 30% of a new tire's. Sneak and right-click the wheel's hinge to read the tire's condition, with the joint and brake pad. Use a [tire](Tire.md) on the hinge to replace the tire, which resets the wear.
- **Brake.** A program brakes the wheel through the bearing's **Brake** channel.

## Wear

A ball joint at the edge of its cone, a slider bottomed out or a piston that cannot reach its level wears its joint when it is forced against that stop for 5 seconds or more. A drive that pushes against a held brake wears the brake pad, which lowers the brake's grip. A worn joint loses condition down to a floor of 30%.

**Sneak-click** an assembled joint voxel to read *"Joint sound, brake pad marked"*: each is said in words, **sound**, **marked**, **battered** or **spent**, worse as it wears. Clicking it with a full-size [Bearing](Bearing.md) renews both.

## Attuned machines on board

An attuned machine on a moving vehicle body works as it does on the ground. It draws from a Crystal Holder, Crystal Bank or XP wire riding on the same vehicle, and effects that act on the world act where the vehicle is. See [Paying for attunements](Enchanting_Table.md#paying-for-attunements).

## Wings

Any voxel with nothing on either side along one axis and neighbors in its plane belongs to a **sheet**, and a sheet is a wing. A slab 1 to 4 voxel layers thick is a wing; a thicker slab stalls later and drags more. A column over 4 voxels thick is not a wing. Moving through air, a wing pushes the vehicle sideways to its own face (lift) and slows it (drag), both stronger the faster you go and the thinner the air. Lift grows as the sheet tilts into the wind, up to a stall angle; tilt past that and lift collapses while drag climbs, so a nose pitched too high mushes and sinks. Because the force acts at the sheet, a wing behind the center of mass steadies the nose and one off to a side rolls the vehicle. Wings work in air only. A wing finished mid-flight starts to work within about 2 seconds.

A sheet on a hinged part turns with it, so a rotary bearing set as a roll, pitch or yaw surface changes the lift on its own sheet. See [Control surfaces](#control-surfaces).

### Control surfaces

Hinged wing sheets roll, pitch or yaw a flying vehicle. A deflected surface changes the lift on its own sheet, and the force on that sheet turns the craft.

Build a wing sheet in front of a [Rotary Bearing](Rotary_Bearing.md) voxel and set the bearing's **role** before assembling: sneak-use it with an empty hand until the message names the role you want.

- **Roll surface** (aileron)
- **Pitch surface** (elevator)
- **Yaw surface** (rudder)

Then use the bearing with an empty hand to assemble the sheet as the turning part. A [Controller](Controller.md) program sets the bearing's **Angle**: link the bearing voxel to the Controller with a [Data Connector](Data_Connector.md) and call `level` on it, with a value taken from the [Driver's Seat](#the-drivers-seat) keys, a sensor or any calculation.

## Air drag

Every moving body is slowed by the air, in proportion to its speed **squared** and the dimension's **air density**: twice as fast is four times the drag. A craft pushed by [Thrusters](Thruster.md) tops out where its push equals the drag, about 20 blocks a second for one standard thruster and higher with more. The Nether's air is a little thicker than the Overworld's and the **End's is very thin** and holds no oxygen for a thruster to burn. The [acid-cloud world's](The_Gap.md#the-acid-cloud-world-by-rocket) is far thicker than the Overworld's and holds no oxygen either. A body with a thruster is held to about 40 blocks a second.

### Air density

Air thins with height in the Overworld, and wings, [propellers](Propeller.md) and the lift of [gas cells](Gas_Cell.md) all weaken with it, and fade to nothing by y 312, where a vehicle leaves for the [Gap](The_Gap.md). Oxygen is a share of the air: a person breathes the density times that share.


| Height | Density |
| --- | --- |
| y 62 | 1.0 |
| y 128 | 0.75 |
| y 192 | 0.5 |
| y 256 | 0.3 |
| y 288 | 0.1 |
| y 312 | 0 |

## The Driver's Seat

```recipe
feedback:driver_seat
```

The seat is a plank base with a wool cushion at the back and a bronze column at the front carrying a steering wheel. It faces the way you look when you place it, so the wheel is ahead of the sitter.

Place it on the vehicle and right-click it to sit. **While you're seated, the keyboard is the seat's**: every key you press goes to the seat (sneak, Escape, chat and the F-keys still work). Each key held **ramps from 0 to 1 over a second**, and falls back the same way when you let go: tap for a little, hold for full.

To drive with the seat, link it to a [Controller](Controller.md):

1. Link the seat to the Controller with a [Data Connector](Data_Connector.md).
2. On the [Programmer](Programming.md), write a program that reads the seat's `control` signal with the key's code as the channel (W is 87, A 65, S 83, D 68).
3. Pass the reading to `level` on the engine. A number from 0 to 1 sets the engine's **throttle**.

```
seat = link("seat_1")
engine = link("engine_1")

while true do
    engine.level(0, seat.control(87))
    sleep(1t)
end
```

Calculations combine keys: two keys and a subtraction make a steering level, `seat.control(68) - seat.control(65)`.

A program that reaches a part of a vehicle (an engine, a seat, a joint voxel) follows that block when the vehicle is lifted or lowered, so the same program works wherever the vehicle stands.

### Steering and surfaces

Link a [Rotary Bearing](Rotary_Bearing.md#roles) voxel to the Controller and `level` sets its angle: a steering bearing turns the front wheels, a control surface deflects for roll, pitch or yaw. A piston takes a level and a wheel's bearing takes the brake.

## Autopilot

An autopilot is a program you write, running on an [Electric Controller](Electric_Controller.md) or a [Computer](Computer.md) that sits in the vehicle. Link the [Flight Sensor](Instruments.md#flight-sensor), the engines, bearings and surfaces to the Controller, as for the Driver's Seat, and reach them by name from the program ([Devices](Feedtape_Language.md#devices)). Holding a heading or a height takes a program.

- **Program size.** A Controller riding in a vehicle runs a program of up to **256** operations with no circuit, and **64 more for each element on its [circuit](Electronic_Circuit.md)**. Card Racks do not count on a vehicle; a Controller on the ground keeps them.
- **Circuit.** Its speed sets how often the program steps and its noise how much readings wobble; a [Resonator](Resonator.md) steadies both. A circuit with a [tube](Vacuum_Tube.md) draws its heater from the vehicle's own line.
- **Waypoints.** A [Lattice](Lattice.md) adds memory. Store the Flight Sensor's *position east* and *position south* readings in two variables when a `when` handler fires, and compare later readings against them to know where you have been.

## Shove and carry

With the Brute skill [Shove](Skills.md#brute) slotted to a cast key, you put your hands on a vehicle body and keep the key down. What your hands do depends on the **mass ratio**: the body's mass over yours plus your worn armor's.

- **At or under your carry ratio** (1 to start, 1.5 with Heavy lift, 2 with Deadlift): you hold the body up like a prop, at a point in front of the camera. Holding up more weight costs more stamina.
- **Over it**: you shove the body along the ground in the direction you look while you walk or sprint forward, or drag it toward you while you step back. A shove delivers your mass times your speed at the spot you touched, and the body pushes back on you equally. The wheels' grip and brakes resist the push, so a car with its brakes set stays put and a car on slick ground slides. Stamina is spent for the work you actually deliver, so leaning on a braked car costs almost nothing and moves nothing.

You let go when you release the key, stand on the body, run out of stamina, or are pulled too far from the spot you took hold of. Bodies lighter than a scrap cannot be taken hold of. When the key finds nothing to take hold of, the action bar says why: nothing in reach, not a loose body (part of the ground), too light, or you are standing on it. Pushing a body earns Brute points, fewer the more you repeat it on the same body.
