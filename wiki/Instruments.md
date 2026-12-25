# Instruments

Instruments turn the words a machine or item gives you ("glowing orange", "nearly there", "battered") into numbers. Most work from anywhere in your inventory: carry one and tooltips and Jade turn the words into exact figures. Requirements show as exact figures in JEI and tooltips without one. Figures of a made tool, weapon, armor piece or modular block are [printed on the item](#printing-a-reading). Some are used with a right-click on the thing to measure, and most can be [mounted on a block face](#mounting-an-instrument) so a [Controller](Controller.md) can read them.

Every reading has a limit, shown in the last column. Sorted by what they measure: tools and materials, heat and pressure, electricity, other. The [Reach Probe](Reach_Probe.md), which links a machine so recipe cards show its reach, has its own page.

| Name | What it detects | Quality |
| --- | --- | --- |
| [Calipers](#calipers) | Work done on a piece, machine wear, dimensions of made things | Wear to 5%; barrel to 0.1 mm |
| [Interferometer](Interferometer.md) | Length of a part | 0.001 mm |
| [Draw Gauge](#draw-gauge) | Draw and launch figures of a bow, crossbow, spring or gun | Printed on the item |
| [Balance Scale](#balance-scale) | Mass of a tool, weapon or armor piece | 0.1 Mu |
| [Analytical Balance](#analytical-balance) | Mass, finer | 0.001 Mu |
| [Scratch File Set](#scratch-file-set) | Hardness of an edge or plate | One of eight rungs |
| [Indenter](#indenter) | Hardness as a figure | 0.1 |
| [Spectrometer](#spectrometer) | Makeup of an alloy, metals an ore bears | Shares to the nearest 5% |
| [Impact Pendulum](#impact-pendulum) | Toughness of a made tool's edge, or of a made armor piece | Nearest 5; nearest 1 when the piece is broken |
| [Strike Post](#strike-post) | Work a blow carries and the damage it deals | Nearest 0.5 |
| [Test Strip](#test-strip) | Toxin in a food | Steps of 0.025 Qu/mB |
| [Cook Probe](#cook-probe) | How far a food has cooked and charred, and its water | Nearest 0.1% |
| [Thermometer](#thermometer) | Temperature of items and blocks | 25 Tu steps |
| [Liquid Thermometer](#liquid-thermometer) | Temperature of items and blocks, within its liquid's range | Steps set by the liquid and glass |
| [Pyrometer](Optics.md#pyrometer) | Temperature of a vessel up to 24 blocks away | 10 Tu steps |
| [Pressure Gauge](#pressure-gauge) | Pressure in a boiler, vessel, pipe or tank | 0.5 Pu steps |
| [Manometer](#manometer-and-bourdon-standard) | Pressure, coarsely | 2 Pu steps |
| [Bourdon Standard](#manometer-and-bourdon-standard) | Pressure, finely | 0.1 Pu steps |
| [Electroscope](#electroscope) | Band of a live line | Whole bands |
| [Galvanometer](#galvanometer) | Current | 0.25 A steps |
| [Multimeter](#multimeter) | Current and voltage band | 0.05 A steps; whole bands |
| [Light Meter](Light_Meter.md) | Block and sky light at a face | 2 levels |
| [Photocell](Light_Meter.md#photocell) | Light, coarsely | 3 levels |
| [Photomultiplier](Light_Meter.md#photomultiplier) | Light, finely | 0.1 level |
| [Hydrometer](#hydrometer) | Charge of a battery | 5% steps |
| [Oscilloscope](#oscilloscope) | Current in a cable over time, drawn on its own screen | 0.25 A steps, 10 samples a second, pegs above 4 A |
| [Component Tester](#component-tester) | Response and condition of a placed electronic part | 5% steps |
| [Dosimeter](#dosimeter) | Radiation dose your body has taken | Nearest 10 Ru s |
| [Flux Meter](#flux-meter) | Neutron flux of a reactor core | 5% steps |
| [Geiger Counter](#geiger-counter) | Radiation at your position | 0.1 Ru from a five-second click count, jittery |
| [Leaf Detector](#leaf-detector) | Strong radiation | 2 Ru steps |
| [Scintillation Counter](#scintillation-counter) | Radiation, down to faint fields | 0.01 Ru steps |
| [Fly-Ball Tachometer](#tachometers-and-torque-arm) | Speed of a shaft or machine | 8 RPM steps |
| [Strobe Tachometer](#tachometers-and-torque-arm) | Speed of a shaft or machine | 0.1 RPM steps |
| [Torque Arm](#tachometers-and-torque-arm) | Torque load on a shaft's network | 1 Su steps |
| [XP Meter](#xp-meter) | Experience levels and points | Whole levels, points to the nearest 5 |
| [Survey Meter](#survey-meter) | Ore and oil within 16 blocks | Counts rounded to 8, wobbling |
| [Mass Probe](#mass-probe) | Metal the Electrolytic Cell plates onto it | Depends on the cut: 0.009 to 0.09 Qu |
| [Flight Sensor](#flight-sensor) | Altitude, airspeed, pitch, roll, vertical speed and air density of a vehicle | Nearest block, 0.5 block/s, 2 degrees; forces 0.5 Fu, mass 10 Mu |

The [Instrument Bag](#instrument-bag) holds instruments in one slot. Instruments that send a Controller a share or a yes/no are listed on [Sensors](Sensors.md).

## Mounting an instrument

**Sneak and right-click** a block face with an instrument in hand to leave it there. It shows on the face, and Jade names it as *Mounted:* when you look at that face. A [pry tool](Pry_Bar.md) used on the face takes it off. It also drops as an item if its block is broken or replaced. A face takes one instrument, and a face holding a [Coil Fitting](Coil_Fitting.md), [Motor Fitting](Motor_Fitting.md) or [Energy Fitting](Energy_Fitting.md) takes none.

What a mounted instrument reads depends on the block under it:

- On a block that has the figure, it reads **that block**.
- On a [Machine Casing](Machine_Casing.md) or a controller ([Controller](Controller.md), [Electric Controller](Electric_Controller.md), [Computer](Computer.md)), it reads the **block space in front of the face**.
- Instruments that read only the world around them mount on a casing or a controller and nowhere else: the [Presence Plate](Sensors.md), [Data Sensor](Sculk.md#data-sensor), [Membrane Sensor](Membrane_Sensor.md), [Aura Sensor](Aura_Sensor.md), [Ward Gauge](Ward_Gauge.md), [Soul Trigger](Soul_Trigger.md), [Flight Sensor](#flight-sensor) and [Bearing Sensor](Bearing_Sensor.md). On any other block you get *"This reads the world around it: it mounts on a Machine Casing or a controller."*

**Reading it by hand.** With both hands empty, **right-click** the face on a Machine Casing or controller, or **sneak and right-click** it on any block. On a Flight Sensor or Bearing Sensor the sneaking click steps what it reads.

**Reading it from a program.** Link the face to a Controller with the [Data Connector](Data_Connector.md) and read it from a [Feedtape](Feedtape_Language.md#devices) program. The device is named after the block the instrument is on, and the reading is a call named for the signal, such as `meter.temperature()` or `meter.current()`. An instrument mounted on the Controller itself needs no wire. The Controller gets the figure in the instrument's own steps, at the instrument's own publish rate. Where there is nothing to read, or the figure is too faint, the reading is `none`.

| Instrument | What it sends when mounted |
| --- | --- |
| Thermometer | Temperature of a block with heat of its own; a crop's weather; otherwise the heat of the place |
| Pyrometer | Temperature of the first hot block along a line out of the face, up to 24 blocks |
| Pressure Gauge, Manometer, Bourdon Standard | Pressure of a boiler, vessel, pipe or tank |
| Galvanometer, Multimeter | Current in an electrical block; the Multimeter also its voltage band |
| Electroscope | Voltage band of a live electrical block |
| Hydrometer | Charge of a battery |
| Light Meter, Photocell, Photomultiplier | The brighter of block light and daylight in front of the face |
| Geiger Counter, Leaf Detector, Scintillation Counter | The radiation field in front of the face |
| Calipers | Work on the piece on a station; condition of a wearing machine |
| Interferometer | Work on the piece on a station |
| Balance Scale, Analytical Balance | Mass of the piece on a station |
| Scratch File Set, Indenter | Hardness of the piece on a station |
| Spectrometer | Share of each constituent of a station's piece, or of the block; the card's channel picks one, largest first |
| Cook Probe | A skillet, campfire or other vessel holding food: the least cooked, the most charred and the driest of its pieces |
| Component Tester | Response and condition of a placed part |
| Flux Meter | Flux of a reactor core |
| XP Meter | Level and points of an XP holder or wire |
| Survey Meter | The number of ore blocks within 16 blocks, looked at about every 5 seconds |
| Fly-Ball and Strobe Tachometer | Speed of a shaft or machine |
| Torque Arm | Load of the shaft's network |

A **station** is a block holding a workpiece, such as a [Mechanical Hammer](Mechanical_Hammer.md), [Mechanical Press](Mechanical_Press.md) or [Rolling Mill](Rolling_Mill.md). Work moves only on a stroke, so a program reads it between strokes. Mounted calipers read a machine's condition while it stands still and hold the last figure while it runs.

A Thermometer or [Thermocouple Probe](Thermocouple_Probe.md) cannot be mounted to read a sealed vessel (*"It cannot be mounted here: no probe port."*). The sealed [furnaces](Furnaces.md) (Furnace, Smoker, Crude Blast Furnace, Kiln, Annealing Furnace) are such vessels.

A [Pivot Mast](Pivot_Mast.md) can seat an instrument, such as a Ripeness Probe or Thermometer, as a sensing head that reads the cell under the arm tip. The Observer, Calipers, Survey Meter, Source Gauge and [Pyroelectric Plate](Pyroelectric_Plate.md) do not seat there.

One of the instruments that reads only the world around it, used from the hand on nothing, reads the spot where you stand.

## The reading card

An instrument you use with a right-click (Thermometer, Pyrometer, Calipers, Galvanometer, Multimeter, Electroscope, the pressure instruments, the light instruments, the tachometers, the Torque Arm, Flux Meter, Hydrometer, XP Meter) takes one reading and shows it on a **card to the right of the crosshair**: the instrument's name, the figure, and a half-round dial with a needle. The dial picks its own scale (1, 2 or 5 times a power of ten) to fit the figure; a fraction reads 0 to 100%. A needle past full scale turns the warning color.

The card stays while you keep aiming at the block or creature you read, and fades when you look away. A reading is taken once: click again for a fresh one.

Many blocks answer a right-click with a report of their own (a pressure vessel, drying rack, stockpot, tube junction, tray, reboiler, dryer, gas tank, counter, sensor and others). Those reports show on the same card, titled with the block's name, and are held while you look at the block.

A setting you change by clicking (a converter ratio, a differential mode, a drum size, a timer wind) shows as a **strip under the crosshair** that lists every option with the current one lit, plus a line saying what it does.

A tool that links two things (the Data Connector, the Belt, the Joint Link) shows a chip left of the crosshair, *"Linking from"* and the first block's name, from the first click until the link is made, fails or is canceled.

A refusal or result inside an open screen (the Mixer, a part bench filing, the enchanting table, the Blueprint Table, the Programmer, the Reloading Press) shows on a strip just under the screen's panel. On the Computer it appears as a desktop toast.

The card takes the look of the tool in your hand (brass and wood, forge iron, lab enamel, console, mystic). The **aimHudSize** option in `feedback-client.toml` sets the size of the crosshair elements: small, medium or large.

The cast slots and stamina bar have three layouts, set by **castLayout** in `feedback-client.toml`: `CARD` (the top-right card), `BAR` (three chips and a stamina bar above the hotbar) and `STRIP` (a bare row, top right). **castIdleOpacity** (1 never fades, 0 hides) is how visible they stay when you have not struck, been struck, cast or spent stamina for **castFadeDelay** seconds.

## Printing a reading

Hold the instrument in your main hand and a made thing in your off hand, then use it. The figures are printed on that item's tooltip, as *"Measured ..."* lines, and a message says how many were stamped. If the instrument has nothing to read there, the message is *"Hold something made in the other hand."* While an instrument is in your main hand, a one-handed gun in the off hand does not fire.

| Instrument | What it prints |
| --- | --- |
| [Balance Scale, Analytical Balance](#balance-scale) | Mass and balance; a gun's projectile mass; a hand tool's swing |
| [Calipers](#calipers) | Part dimensions and fit; a gun's bore, barrel length and wall; a modular block's or antenna's figures; a [Pressure Vessel](Pressure_Vessel.md)'s room; a [Dynamotor](Dynamotor.md)'s rated current; an [Engine](Engine.md)'s or [Transmission](Transmission.md)'s sheet |
| [Draw Gauge](#draw-gauge) | Draw time, launch speed and stored spring energy; a gun's muzzle speed, muzzle energy, cycle time and spread |
| [Pressure Gauge, Manometer, Bourdon Standard](#pressure-gauge) | A gun's charge pressure and chamber rating; a pressure vessel's danger line |
| [Scratch File Set](#scratch-file-set) | The two files an edge's hardness falls between |
| [Indenter](#indenter) | Hardness as a figure |

A printed figure is the reading as it was taken. It stays when the item wears; use the instrument again to refresh it. A tooltip shows three printed lines at a time, and in an inventory screen the mouse wheel scrolls the rest.

## Calipers

Reads work done on a piece, machine wear, part dimensions and gun barrel size.

```recipe
feedback:calipers
```

**Work in progress.** Without calipers, a half-worked item tells you what it **needs** as a number (*"Needs 14 Wu"*) but only roughly how far it has got: *Barely marked*, *Taking shape*, *Visibly worked*, *Nearly there*. Carry calipers anywhere in your inventory and that changes to an exact figure, like *"Calipers: 9 / 14 Wu"*, on the item's tooltip and in Jade, on whatever is sitting in a hammer, press, mill, drawer, drill, lathe or grinder. The exact figure matters for a result that lasts only a blow or two, like copper foil.

**Part dimensions.** A part shaped by hand shows what its maker aimed each measurement at (*"Length cut to 15 cm"*); calipers [print](#printing-a-reading) where the cut landed on the made item the part goes into. See the [Smithing Table](Smithing_Table.md#what-feedback-does).

**Machine wear.** **Right-click a machine** with the calipers to measure its condition, e.g. *"Calipers: 85% condition"*, in steps of 5%. The machine has to be stopped; on a running machine you get *"Stop the machine before measuring it."* Without calipers, Jade still warns when a machine is worn (*Head is marked / battered / spent*), just not by how much. See [Metalworking](Metalworking.md) for what work, hardness and wear mean.

**Gun barrel.** With calipers in your inventory, a [Gun Barrel](Gun_Parts.md#the-barrel)'s tooltip shows its **bore**, **wall** and **length**, to 0.1 mm. Without them it says *"A bored barrel. Calipers would say how wide."*

## Balance Scale

Tells you exactly how heavy a [tool, weapon or piece of armor](Tools_and_Weapons.md) is. The tooltip already says *head-heavy* or *heavy* for free; the scale says how many.

```recipe
feedback:balance_scale
```

[Print](#printing-a-reading) it on the item. Mass matters because a heavier head hits harder and swings slower, and because a head that is too heavy for its handle works the joint loose.

## Draw Gauge

A spring balance with a hook. It [prints](#printing-a-reading) the draw and launch figures of a bow, crossbow, spring or gun.

```recipe
feedback:draw_gauge
```

### Analytical Balance

A finer balance. It [prints](#printing-a-reading) the same figures as the Balance Scale. [Mounted](#mounting-an-instrument) on a station, it sends the piece's mass to **0.001 Mu**.

```recipe
feedback:analytical_balance
```

## Scratch File Set

Tells you how hard an edge or a plate is, by which file bites it.

```recipe
feedback:scratch_files
```

The top row takes a soft metal (hardness 12 or less), the middle row a harder one (14 to 60), and the gems have hardness 100 or more.

[Printed](#printing-a-reading) on an item, the reading is a line like *"Measured Hardness: scratched by file 5, not by file 4"*. The set has eight files, each harder than the last. A file scratches anything softer than itself, so the reading is a **rung**: your edge is harder than file 4 and softer than file 5.

Hardness decides what a tool can dig (see [Tools and Weapons](Tools_and_Weapons.md#what-the-parts-do)) and how hard a plate is to pierce. The [material kind pages](Materials.md#kinds) list the numbers if you would rather look them up than measure.

### Indenter

The fine hardness instrument. It [prints](#printing-a-reading) hardness as a figure, to **0.1**. [Mounted](#mounting-an-instrument) on a station, it sends the piece's hardness.

```recipe
feedback:indenter
```

## Spectrometer

Tells you what an alloy is made of and which metals an ore bears.

```recipe
feedback:spectrometer
```

Carry it anywhere in your inventory. The tooltip of an alloy gains a line listing its constituents and their shares, like *"Spectrometer: Makeup: Copper 90%, Tin 10%"*. The tooltip of an ore lists the metals it bears and how much of each. Shares are told to the nearest 5%. Held with a container of solution, it lists the ions the solution carries as shares.

Right-click a block, or a station's piece, with it in hand to read what it is made of on the card. [Sneak-right-click a block face to mount it](#mounting-an-instrument).

## Impact Pendulum

A block that swings into an edge and reports its toughness. The tooltip gives toughness in words; the pendulum gives a figure.

```recipe
feedback:impact_pendulum
```

**Right-click** it holding a tool or armor piece made at a bench. The card shows the edge's toughness, to the nearest 5. A twin-headed tool reports both heads. An armor piece reports its armor toughness. Anything else says *"Nothing here to test."* A plain right-click leaves the piece unharmed.

**Sneak and right-click** with the specimen and the bob breaks it. The piece is spent, with the item-break sound, and the card gives the toughness at which it broke, to the nearest 1. The break test is five times finer than the plain reading and costs the piece.

## Strike Post

A block that takes a blow and reports what it carried.

```recipe
feedback:strike_post
```

**Swing at it** (left-click, or a [Better Combat](Mod_Better_Combat.md) swing) with a weapon or tool made at a bench. The card shows the Work the blow carries and the damage it deals, both to the nearest half. A tool that is not made at a bench says *"Nothing here to test."* The strike leaves the tool unharmed.

## Test Strip

Turns color with the toxin in a food, in four shades.

```recipe
feedback:test_strip
```

Carry it anywhere in your inventory. A food or dish's tooltip, and the held-item card (key H), gain a line like *"Test strip: Toxin: 0.050 Qu/mB"*. It reads in quarter steps of a full dose.

Heat does not clear a toxin, and your senses do not show one until it is deep in the food. The strip reads toxin; a live organism (cooking cures it) shows only when you [bite](Food.md#reading-what-you-made) the food.

## Cook Probe

A spike pushed into food: it reads how far the food has cooked, how much of it has charred and how much water is left.

```recipe
feedback:cook_probe
```

Carry it anywhere in your inventory. A food's tooltip gains *Cooked* and *Charred* lines beside the water line, each in percent to the nearest tenth.

**Right-click a [Skillet](Skillet.md), a [Campfire](Campfire.md) or any other heat vessel holding food** (a furnace, smoker, kiln or [Crucible](Crucible.md), for example) and it reads every piece in it at once: the name, then cooked, charred and water percent for each. A crucible under a shut [lid](Crucible_Lid.md) reads nothing. An empty pan or fire says *"Nothing on it to read."* See [Food](Food.md#reading-what-you-made).

## Thermometer

Reads the temperature of items and blocks.

With Legendary Survival Overhaul installed, carrying it also shows your body temperature ([Legendary Survival Overhaul](Mod_Legendary_Survival_Overhaul.md)).

```recipe
feedback:thermometer
```

Carry it anywhere in your inventory; you do not need to hold it.

- Hot **items** swap the color word on their tooltip for a temperature in Tu.
- **Crucibles**, cable, the Improved Furnace, the Improved Blast Furnace and other open blocks show a figure in Jade.
- **Right-click** any hot block, even a **sealed** furnace, to take one reading through the door. Sealed furnaces cannot be *watched* (Jade says *"Sealed - cannot be measured"*), but you can always check them by hand.

It reads in steps of **25 Tu**. Steel's window is 60 Tu wide, about two steps. For finer readings, and for distance, use the [Pyrometer](Optics.md#pyrometer). A circuit can narrow the step ([below](#fitting-a-circuit)).

### Thermostats

[Mount](#mounting-an-instrument) a Thermometer on a [Crucible](Crucible.md), an **Improved Furnace** or an **Improved Blast Furnace** and a program reads its temperature. A Pyrometer mounted so that its face points at the vessel reads in steps of **10 Tu**, and also reads the sealed furnaces.

- **Bellows thermostat**: *Input → Less Than (window bottom) → Switch* on the bellows' shaft.
- **Two-sided control**: one comparison runs the bellows, another opens a [Damper](Damper.md) when it is too hot.

## Liquid Thermometer

A thermometer made of a chosen liquid in a chosen glass. It is carried, read and mounted like the Thermometer, and the Thermometer's readings and [thermostats](#thermostats) apply to it. Its step and range come from what it is made of.

Crafted in the crafting grid in one column, top to bottom: a glass bottle or glass ingot of any glass, a bucket of a liquid and a plate of any metal. The empty bucket comes back.

- **Range.** It reads from the liquid's melting point up to the lower of the liquid's boiling point and the glass's service temperature.
- **Step.** The more the liquid expands over the glass, the finer the step.
- **Out of range** it gives words only, and a plain Thermometer you also carry is read instead.

| Liquid and glass | Range | Step |
| --- | --- | --- |
| Mercury in plain glass | -38.8 to 357 Tu | 5 Tu |
| Ethanol | -114 to 78 Tu | 0.5 Tu |
| Water | 0 to 100 Tu | 4 Tu |
| Gallium in plain glass | 29.8 to 500 Tu | 26 Tu |
| Gallium in quartz glass | 29.8 to 1000 Tu | 14 Tu |

## Pressure Gauge

Reads gas and steam pressure.

```recipe
feedback:pressure_gauge
```

**Right-click** a Boiler, a Pressure Vessel, a [Pipe](Pipe.md) or a [Gas Tank](Gas_Tank.md) to read its pressure in Pu on the card. It reads in steps of **0.5 Pu**. It also [prints](#printing-a-reading) pressures on a gun or pressure vessel held in your off hand. A boiler's danger line is 5 Pu, its critical pressure 7, and it starts to seep at 3.5. A circuit can narrow the step ([below](#fitting-a-circuit)).

### Manometer and Bourdon Standard

Two more pressure instruments, used the same way as the Pressure Gauge. The **Manometer** is a water column that reads in wide steps of **2 Pu**. The **Bourdon Standard** reads in steps of **0.1 Pu**.

```recipe
feedback:manometer
feedback:bourdon_standard
```

## Electroscope

Two thin leaves of copper foil in a glass jar that spread apart when they touch something charged. The cheapest [electrical](Electricity.md) instrument; it reads whole bands.

```recipe
feedback:electroscope
```

- **Right-click** any electrical block (cable, cell, generator, magnet) to get a band reading on the card, like *LV*. A dead line reads *No charge reaches it*.
- **Carry it anywhere in your inventory** and Jade's tooltip on electrical blocks shows the band as well as *Live/Dead*.

The smaller packet at the far end of a long cable reads the same band as the source. It tells you a line is live and how big its packets are; for current, use a [Galvanometer](#galvanometer).

- Touch it to an [Electrostatic Generator](Electrostatic_Generator.md) while someone turns the handle, and the leaves jump and fall again.
- Read two lines side by side to see which band each runs in, for example before wiring a machine to one of them.

## Galvanometer

A needle that swings when current runs through it. It tells you how much current is flowing through an [electrical](Electricity.md) block.

```recipe
feedback:galvanometer
```

- **Right-click** any electrical block to read the current on the card, e.g. *1.00 A*, in steps of **0.25 A**.
- On a **machine**, it shows what the machine is getting next to what it wants, e.g. *"0.50 of 1.00 A"*: which tells a starved machine from a weak one.
- **Carry it anywhere in your inventory** and Jade's tooltip on electrical blocks gains an amps line.

Reading an insulated live cable is safe. Right-clicking a **bare** live cable or a live [fence](Electrified_Fence.md) is a hand on the wire: you still get the reading, and it shocks you as touching it would. A glove rated for the band stops it.

- Find which cable on a busy line carries the most (and is about to overheat).
- Check whether adding another [Galvanic Cell](Galvanic_Cell.md) helped.
- Work out why a magnet is weak: low amps means not enough supply, while full amps on a weak magnet means the packets are too small (a long run, or a line in a lower band than the magnet is rated for). Check the band with an [Electroscope](#electroscope).

A trickle under **0.2 A** is **too faint to read** (the card says it needs a circuit with gain). A circuit with gain, fitted as [below](#fitting-a-circuit), brings the faintest readable current down; a tube that has not warmed gives none.

A circuit can narrow the step ([below](#fitting-a-circuit)).

### Mounted on a cable

A Galvanometer or Multimeter [mounted](#mounting-an-instrument) on a [Copper Cable](Copper_Cable.md) gives a program the current through it, as the *Current* signal. Each face of the cable takes one.

- Watch a cable close to its 4 A limit, and open a [Breaker](Breaker.md) (or flip a [Clutch](Clutch.md) on whatever drives the load) when the current climbs too high.
- Detect when a machine at the end of a line starts or stops drawing.

## Multimeter

The fine current meter: it reads current in steps of **0.05 A** and names a live line's voltage band in the same reading. It is used and carried like a [Galvanometer](#galvanometer). A current under **0.05 A** is too faint to read.

```recipe
feedback:multimeter
```

## Hydrometer

Samples the acid of a [Battery](Battery.md), whose density falls as the cells discharge, and so reads the charge.

```recipe
feedback:hydrometer
```

- **Right-click** a battery to read its charge on the card, in steps of **5%**.
- **Carry it in your inventory** (or an [Instrument Bag](#instrument-bag)) and a battery's Jade tooltip gains a charge figure.

## Oscilloscope

Watches the current in a cable and draws it as a trace on its own screen.

```recipe
feedback:oscilloscope
```

Put it **against a cable**. It reads the cable without joining the line. Every tenth of a second it samples the cable and draws the last 32 samples as a green trace on its screen, oldest at the left, the older ones fainter. **Right-click** it to see the last 32 samples as a row of bars, to the nearest 0.25 A. Above 4 A the trace sits pegged at the top.

## Component Tester

Says how a part responds.

```recipe
feedback:component_tester
```

**Right-click a placed part** to read it, to the nearest 5%:

- [Cat's Whisker Detector](Cats_Whisker_Detector.md): the response of the spot the whisker rests on (or "burnt spot" / "no crystal").
- [Redstone Coherer](Redstone_Coherer.md): welded or open, and its condition.
- [Relay](Relay.md): closed or open, and its condition.

**Right-click in the air with a [Trace Board](Trace_Board.md) in your other hand** to read its traces, substrate and joints.

**Right-click in the air with a [circuit](Electronic_Circuit.md) in your other hand** to read its figures: speed, noise, joints, and where it has them **gain** (a tube), **stability**, **channels** and **bandwidth** (a [Resonator](Resonator.md)), and **memory**, **adaptation** and whether it holds (a [Lattice](Lattice.md)).

## Dosimeter

Reads the dose your body has taken: the running total, counted after your armor, that makes you ill in steps. The [Geiger Counter](#geiger-counter) reads the rate. Carry one and instruments show your dose as a figure in Ru s, to the nearest 10; hold it and the figure shows on your hand card. See [Radiation](Radiation.md).

```recipe
feedback:dosimeter
```

## Flux Meter

Reads the neutron flux of a [Fission Reactor](Fission_Reactor.md) core as a fraction of full power, to the nearest 5%. Right-click the core with it.

```recipe
feedback:flux_meter
```

## Geiger Counter

Listens for [radiation](Radiation.md). Hold it and it clicks: a few clicks a second with nothing near, more the stronger the field. It reads the field at you **before** your armor reduces it.

A plain right-click with it in hand takes one reading of the field where you stand, on the card. Sneak-right-click a block face to [mount](#mounting-an-instrument) it.

```recipe
feedback:geiger_counter
```

A field under **0.3 Ru** is **too faint to read**: the counter gives no figure and says so. A [circuit](#fitting-a-circuit) with gain fitted lowers that floor.

Carry one and instruments read radiation as a figure in Ru. Hold it and the same figure shows on your hand card. The figure comes from counting the clicks of the last five seconds, so it jitters, and a weak source can read as nothing for a moment.

### Leaf Detector

Two charged gold leaves that fall in a radiation field. It reads only fields of **1.5 Ru** and up, in steps of **2 Ru**, and makes no sound. Right-click to read the field.

```recipe
feedback:leaf_detector
```

### Scintillation Counter

The fine radiation instrument: steps of **0.01 Ru**, down to a field of **0.02 Ru**. Held, it clicks like a Geiger counter.

```recipe
feedback:scintillation_counter
```

## Tachometers and Torque Arm

A **Fly-Ball Tachometer** reads how fast a shaft or machine turns in steps of **8 RPM**; a **Strobe Tachometer** reads it in steps of **0.1 RPM**. A **Torque Arm** reads the torque load the shaft's network carries, in steps of **1 Su**. All three take nothing from the shaft.

```recipe
feedback:flyball_tachometer
feedback:strobe_tachometer
feedback:torque_arm
```

Right-click a shaft or machine with one for a reading, or [mount](#mounting-an-instrument) it there for a program (*Speed* or *Load*). With a tachometer carried, Jade shows exact [rotation](Rotation.md) figures.

## XP Meter

Reads experience as numbers: the level something stands at, and the points it holds. See [Experience](Experience.md).

```recipe
feedback:xp_meter
```

Right-click:

- a Crystal Holder, to read the container in it;
- an XP wire or a Creative XP Source, to read the whole run: its level, total points, points moving per tick and points leaking;
- the air, to read the container in your other hand, or yourself if it is empty;
- a player, for theirs;
- a villager, for its trade level and trade XP.

Carried in your inventory, it also turns the words on container tooltips and Jade into figures. It reads levels to whole levels and points to the nearest five. Without a meter, containers say only how high their level stands and how full they are.

## Survey Meter

Tells you what ore, and what oil, lies around you. It needs no power.

```recipe
feedback:survey_meter
```

Right-click. It lists up to four kinds of ore within 16 blocks, each with a rough block count and which way most of it lies. It then needs a couple of seconds before the next reading. The count is rounded to the nearest 8 and wobbles a little each time, so a thin vein may read as nothing and a large one varies between readings.

An **oil basin** reads as a line of its own, from how close the nearest basin's circle comes, with a bearing towards its center. Same rounding, same wobble. A **soul oil basin** in the Nether reads the same way. See [Oil](Oil.md#finding-a-basin) and [Soul oil basins](Oil.md#soul-oil-basins).

With [Xaero's Minimap](Mod_Xaeros_Minimap.md) installed, each reading also pins itself to the map.

Every vein can show itself on the surface above it, if it is not buried too deep: up to three small signs scattered over the vein, each on dirt, sand or bare stone. Follow one down. See [Ore Deposits](Ore_Deposits.md#reading-the-surface) for which sign marks which ore.

## Mass Probe

A slice of quartz, amethyst or tourmaline on a metal backing. Hang it in an [Electrolytic Cell](Electrolytic_Cell.md) and it tells you how much metal has plated onto it. A crystal rings at one pitch, and a coat of metal on it drags the pitch down; the drop is the mass.

**Making one.** Grind a quartz, amethyst or tourmaline into a plate on the Grinding Wheel; it comes out a **coarse cut**. Put the plate back on the wheel and it goes **standard cut**, then **fine cut**: stop when it is as thin as you want. Hover a plate to see its cut. The probe has the same cut as the crystal plate it is made from. Only crystals that ring work (a diamond does not). Quartz and amethyst (hardness 108) are within reach of either [Grinding Wheel](Grinding_Wheel.md).

```recipe
feedback:mass_probe
```

| Cut | Reads up to | Tells apart |
| --- | --- | --- |
| Coarse | 1.71 Qu | 0.09 Qu |
| Standard | 1.08 Qu | 0.045 Qu |
| Fine | 0.54 Qu | 0.009 Qu |

A thinner cut tells smaller differences apart and has a shorter range. A good coat on a piece is 0.45 to 1.8 Qu.

**Using it.** Right-click a side of the cell with the probe, as for any piece to plate. While it hangs, the metal the cell plates goes onto it, and a Jade tooltip on the cell shows the reading. Take it out with an empty hand and the probe's tooltip shows the coat it carries. Carrying a probe also counts as carrying that instrument.

- **Past its range the reading stops at the top and stays there**, while the coat keeps growing underneath. Leave it long enough and the coat spalls off, as on any piece (you get the crystal back bare and the metal as nuggets).
- Every reading wobbles a little, the fine cut included.
- Run the cell above its rating and the crystal cracks: condition falls and the reading gets noisier.
- A coat cannot be cleaned off. Hang it again and the coat grows on from where it was.

## Flight Sensor

An instrument that reads how its vehicle is flying and hands the figure to a [Controller](Controller.md), for an [autopilot](Vehicles.md#autopilot).

```recipe
feedback:flight_sensor
```

[Mount](#mounting-an-instrument) it on a Machine Casing or a controller aboard the vehicle. Its front is the way you faced when mounting it; pitch and roll are measured about that. **Sneak-right-click** it with empty hands to step what it reads; a strip under the crosshair lists the readings with the current one lit:

| Reading | What it is |
| --- | --- |
| **Altitude** | Height above the bottom of the world, in blocks, to the nearest block. |
| **Airspeed** | How fast the vehicle is moving, in blocks per second, to the nearest half. This is also its speed over the ground. |
| **Pitch** | Nose up (positive) or down, in degrees, to the nearest two. |
| **Roll** | Tilt to either side of the front, in degrees, to the nearest two. |
| **Vertical speed** | How fast the vehicle climbs, in blocks per second (negative when it sinks). |
| **Air density** | The [air](Vehicles.md#air-density) around it as a share of surface density: less the higher it climbs. |
| **Heading** | The way the front points, in degrees round from south. |
| **Position east** | Blocks east of the world's origin, in steps of 4 blocks. |
| **Position south** | Blocks south of the world's origin, in steps of 4 blocks. |

**Right-click** it with empty hands on a Machine Casing or controller to open the [Contraption Diagram](#contraption-diagram).

To use it, link it to the Controller with a Data Connector and read it from a [Feedtape](Feedtape_Language.md#devices) program with a call named for the signal, such as `altitude()` or `airspeed()`. A reading carries its unit, so a program cannot add altitude to speed. Lifting the vehicle with the Lift keeps its wiring and link colors.

### Contraption Diagram

A blueprint-style screen showing the vehicle the sensor is on, drawn as its real blocks in ink line work. Arrow buttons turn the view to another angle. Off a vehicle the screen says the sensor must be on a vehicle.

An arrow marks every force on the vehicle, starting where it acts and colored by cause: **gravity**, **drag**, **levitation**, **buoyancy**, **ballast**, **propulsion** and **wing lift**. Each force is the mean of what the physics applied over the last second. Hover an arrow for its figure in [Fu](Units.md#force-fu); the total mass shows in [Mu](Units.md#mass-mu). Figures are as fine as the sensor reads: forces to 0.5 Fu, mass to 10 Mu.

- The legend toggles each cause on and off.
- **Merge arrows** joins the forces of one cause into a single arrow; unmerged, each force has its own.
- **Center of mass** marks the vehicle's center of mass.
- **Whole assembly** draws every body joined to this one by hinges and joints, and adds their forces.

The [Computer](Computer.md#built-in-blobs)'s **Diagram** blob shows the same page for a Flight Sensor mounted on the Computer or joined to it by a Data Connector.

## Fitting a circuit

The Thermometer, Pressure Gauge, Electroscope, Galvanometer, [Light Meter](Light_Meter.md), Dosimeter, Geiger Counter, Survey Meter, Flux Meter, Pyrometer and Component Tester can carry a circuit. Fit a live [Electronic Circuit](Electronic_Circuit.md) to the instrument in a crafting grid: the instrument comes out carrying the circuit and reads in finer steps than the usual figure in the table. A quiet circuit takes the step down to about half; a noisy one, such as a cold joint, helps little; a dead one cannot be fitted. A fitted instrument still reads in steps. Its tooltip says how fine it reads, and its signature on readings says it is circuit-fitted.

## Instrument Bag

A bag for your instruments. It keeps up to **6 instruments** in one slot, and they **still read**: Jade and tooltips look inside it as they look along your hotbar.

```recipe
feedback:instrument_bag
```

- Click an instrument onto the bag (or the bag onto an instrument) with a **right-click** to stow it.
- Right-click the bag on an empty slot, or on its own slot with an empty cursor, to take the last one stowed back out.

Only instruments go in (those above and the like).
