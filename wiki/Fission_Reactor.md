# Fission Reactor

A **Reactor Core** and the lattice of fuel and control rods under it make heat from uranium. The core makes heat only: a [Heat Exchanger](Heat_Exchanger.md) carries it to a [Boiler](Boiler.md), and the boiler's steam drives a [Steam Turbine](Steam_Turbine.md). It is a different machine from the chemical [Reactor](Reactor.md).

**A fission reactor keeps making heat after shutdown, and it can burst.** Read [Stopping it](#stopping-it) and [Misuse and hazards](#misuse-and-hazards) before you load a rod.

## Crafting

```recipe
feedback:reactor_core
```

The parts of the lattice have their own recipes: the [Fuel Channel](#fuel-channel) and [Graphite Moderator](#graphite-moderator) below, the [Control Rod Assembly](Control_Rod.md#crafting), the [Scram Trip](#scram-trip) and the fuel rods ([Nuclear Fuel](Nuclear_Fuel.md#crafting)).

## Building it

<!-- guide-scene: fission_reactor.snbt 2 -->
<!-- guide-note: 3 6 3 The Reactor Core, in the middle of the top face. -->
<!-- guide-note: 2 6 3 A Heat Exchanger built into the lid carries the heat off. -->
<!-- guide-note: 0 3 3 A Scram Trip stands in a wall face like any wall block. -->
<!-- guide-note: 3 3 3 A Control Rod Assembly in the lattice. -->
<!-- guide-note: 2 3 2 Fuel Channels hold the fuel rods. -->
<!-- guide-note: 1 3 3 Graphite Moderators slow the neutrons. -->
<!-- guide-note: 1 1 1 A Coolant Channel. -->

The reactor can be any size. It is a **lattice** of blocks with a **shell** round it, and the core sits in the shell.

- **The lattice.** Every block the core touches that does something to neutrons, and every such block touching those, is part of the lattice: [Fuel Channels](#fuel-channel), [Control Rod Assemblies](Control_Rod.md), [Graphite Moderators](#graphite-moderator) (and any other block of a moderating material), [Coolant Channels](#coolant-channels-and-the-coolant-port) and a [Star Seat](#star-seat). The lattice reaches up to 12 blocks from the core along each axis.
- **The shell.** The layer of blocks just outside each of the six faces of the lattice's bounding box must be dense material: a block whose material has a **density of 7 or more** (lead, steel and iron do; see the density column of [Metals](Metals.md#every-metal)). The edges and corners of the box can stay empty or hold anything. The core counts as one shell block.
- **Things that count as shell.** A [Heat Exchanger](Heat_Exchanger.md), a [Boiler](Boiler.md) or any other block with a temperature, a [Neutron Reflector](#reflectors), a [Coolant Port](#coolant-channels-and-the-coolant-port) and a [Scram Trip](#scram-trip) can stand in a face in place of a wall block, anywhere in the shell. Put a heat exchanger beside the core, with a boiler on its far side.

The core checks its shell about once a second. Jade shows the core's power, temperature, number of live fuel cells and whether the shell is sealed or has holes. A core with holes in its shell still runs, but it smokes. Jade lists the flaws, up to eight wall positions.

## Fuel Channel

A steel-and-stainless cell that holds **one fuel rod**.

```recipe
feedback:fuel_channel
```

Right-click with a [fuel rod](Nuclear_Fuel.md) to load it. Right-click with an empty hand to read how burnt the rod is and what condition it is in. **Sneak and right-click with an empty hand** to take the rod out; it keeps its burn and its condition. Breaking the channel drops the rod.

Only a channel with a live rod counts as a fuel cell. An empty channel or one holding a [Spent Fuel Rod](Nuclear_Fuel.md#spent-fuel-rod) makes nothing.

## Graphite Moderator

```recipe
feedback:graphite_moderator
```

A moderator slows neutrons, so a fuel cell touching one runs hotter. Any block of a moderating material in the lattice does the same.

## Scram Trip

A passive safety block that drops every control rod the moment the core runs too hot. It needs no power and no signal.

```recipe
feedback:scram_trip
```

Build it into the shell of the reactor in place of one wall block. It counts as shell. One is enough. When the core passes **850 Tu**, every [Control Rod Assembly](Control_Rod.md) drops all the way in at once. The core lets the rods out again to their targets once it has fallen to **650 Tu**.

A scram ends the chain reaction. The fuel keeps heating the core as decay heat afterward ([Stopping it](#stopping-it)), so the cooling loop must keep working. A core without a scram trip is stopped by hand or by a [Controller](Controller.md).

## How it works

Each fuel cell has a **multiplication**: how many neutrons its fission leaves to cause the next. Jade shows the core's average.

- A uranium rod on its own sits right at **1.0**, the point where the chain just holds, before leaks. Power appears once the average rises above 1.0 and reaches full at **1.8**.
- Every live fuel cell touching a cell raises it a little. A moderator touching a cell raises it more than a neighboring rod does. Pack rods together and put graphite among them to raise the average.
- [Control rods](Control_Rod.md) pull it down. Rods touching fuel cells take far more off than the same rods elsewhere in the lattice.
- Power does not jump to its target. It chases it with a lag and overshoots a little, so a change takes several seconds to settle.
- **Heat throttles it.** Above about 400 Tu the core makes less power the hotter it gets, so a core with its heat carried away runs freely and a core that cannot shed heat eases itself down. Worn fuel also runs the core lower (the mean condition of the rods scales the power).

Power is shown as a percentage of the design output. 100% is full power; the core can be pushed to 150%. At 100% each fuel cell makes heat steadily and burns its rod down in about two hours ([Nuclear Fuel](Nuclear_Fuel.md)).

### Critical size

Each face of a fuel cell that has nothing useful on the far side (air or a bare wall) lets neutrons out and lowers that cell's multiplication. Fuel cells touching other fuel cells, moderators, control assemblies, a star seat, coolant channels, reflectors or a [breeder blanket](#breeder-blanket) lose nothing there. A one-channel or small core leaks on most faces and cannot reach power; a bigger core has fewer exposed faces for its fuel, and reflectors in the shell close the faces that remain.

### Breeder blanket

Blocks of a fertile material (depleted uranium, thorium) touching a fuel cell catch part of the neutrons that would leak, and send a few back. Blanket blocks stacked outward from the fuel count up to 4 deep, each catching more. While the core runs, the blanket slowly breeds: one block at a time turns into a block of plutonium. The more neutrons the blanket catches and the higher the power, the faster. The result is a block of [Plutonium](Metals.md#plutonium).

### Coolant channels and the Coolant Port

A second way to carry the heat off is to boil water in the core itself. A **Coolant Port** is a wall cell of the shell with two tanks.

```recipe
feedback:coolant_port
```

The port holds two tanks: water goes in by pipe or bucket, steam comes out the same block for a pipe to carry to a [Steam Turbine](Steam_Turbine.md). **Coolant Channels** are lattice cells that draw water from the port and boil it on the core's heat: the further over the boiling point the core stands, the more each channel takes off, up to a limit, and one mB of water makes one mB of steam. A port with no water takes nothing away and the core climbs. The water slows neutrons a little, so a fuel cell beside a flowing channel multiplies more; a channel run dry gives that back.

```recipe
feedback:coolant_channel
```

### Liquid-metal coolant

A Coolant Port also takes **molten sodium** (see [Metals](Metals.md#sodium)) by pipe or bucket. The cold metal goes in and leaves the same port hot, for a pipe to carry to a [Heat Exchanger](Heat_Exchanger.md) or a [Boiler](Boiler.md). With metal in the port the core's coolant carries heat by the mass that passes, its specific heat and how far it warms, in place of boiling water; the core is cooled without making steam, and without the pressure of boiling.

**A water-reactive metal (sodium, lithium) sharing a port with water or steam blasts the port** and empties both its tanks. See [Misuse and hazards](#misuse-and-hazards).

### Reflectors

A **Neutron Reflector** in a shell face counts as a sound wall and sends neutrons back into the fuel cells it touches, raising their multiplication. Reflectors make up for the neutrons a small core loses ([Critical size](#critical-size)).

```recipe
feedback:neutron_reflector
```

### Star Seat

A **Star Seat** is a lattice cell that seats one Nether star (right-click with it; an empty hand takes it back). It looks like an open obsidian cradle with four stainless steel corner posts and a funnel inside where the star sits. The star is not used up. Every live fuel cell multiplies more, the heat throttle starts about 300 Tu later, and a core with no fuel at all holds a low idle and a little heat. Taking the star out of a running core drops its power back to the fuel's own.

```recipe
feedback:star_seat
```

### Carrying the heat

The core is heavy: it warms and cools slowly. A [Heat Exchanger](Heat_Exchanger.md) touching the core carries its heat to whatever is on the far side, hot to cold. Put a [Boiler](Boiler.md) there with water in it and the boiler makes steam for a [Steam Turbine](Steam_Turbine.md) or a [Steam Engine](Steam_Engine.md). A core with nothing taking its heat keeps climbing (see [Misuse and hazards](#misuse-and-hazards)).

## Containment

A sealed room round the reactor cuts the blast of a burst. The room is the air touching the core's outside, in a space of at most 4000 blocks of air, closed on every side by blocks whose material has a **density of 2 or more** (concrete does).

- The blast is cut by up to **75%**, in proportion to wall thickness: walls **3 blocks thick** give the full cut, thinner walls give less.
- A burst puts its [Core Slag](#misuse-and-hazards) in the room.
- A room with a hole, or one larger than the limit, does nothing.

## Stopping it

Dropping the control rods in ends the chain reaction, and the core stays hot afterward.

- **Decay heat.** After the rods go in, the fuel keeps heating the core at **6% of the last power**, falling away over about **30 minutes**. Keep the heat exchanger and boiler working through that time.
- A [Scram Trip](#scram-trip) in the shell drops every rod by itself when the core passes **850 Tu**, and the core lets the rods out again after it falls to 650 Tu. Without one, you or a [Controller](Controller.md) must drop the rods.
- A core in a chunk nobody has loaded keeps running for up to an hour of the time away: power, fuel burn, coolant and damage carry on, and a core with nobody to scram it can still overheat and burst. Time beyond the hour settles as cooling and decay heat.

## Misuse and hazards

- **Fuel damage.** Rods lose condition when the core is over **1100 Tu**, and when power runs over **115%**. Worn rods make less power. A rod's condition bottoms out at a small remainder.
- **Pressure.** Over **900 Tu** the vessel builds pressure, reported in Pu on Jade, like any [pressure vessel](Pressure_Vessel.md). It hisses and puffs steam well before it fails. Above **5 Pu** each tick it may burst, and at **7 Pu** it does. A burst is a steam blast, and the core and a scatter of blocks around it become **Core Slag**.
- **Sodium and water.** Molten sodium in the same Coolant Port as water or steam blasts the port and empties its tanks. The blast is larger the more water and steam are in it.
- **Core Slag.** Slag drops nothing, gives off radiation and keeps doing so for hours of play. See [Radiation](Radiation.md#the-reactor).
- **Radiation while it works.** A running core, every loaded rod and any Spent Fuel Rod give off radiation. See [Radiation](Radiation.md).

## Tips and automation

- A [Controller](Controller.md) can switch a control rod assembly: engaged is all the way in, off is all the way out.
- A **Flux Meter** used on the core reads its neutron flux as a fraction of full power.
- Read the core with Jade: power, multiplication, live fuel cells and their condition, decay heat, vessel pressure, rod positions and shell flaws are all shown.
