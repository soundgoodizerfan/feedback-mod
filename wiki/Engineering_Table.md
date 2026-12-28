# Engineering Table

The bench where parts are put together. It builds every [modular](Tools_and_Weapons.md) item from its parts, crafts machines with hand tools and [fasteners](Fasteners.md), fits extras onto a finished item, repairs and takes things apart, and writes [treatises](Treatise.md).

## Crafting

```recipe
feedback:engineering_table
```

The Block of Iron is cast iron. Mine it with a pickaxe: without one it drops nothing.

## Using it

The screen has four tabs: **Crafting**, **Fit**, **Repair** and **Treatise**. A **popout** beside the table holds four **hand tool** slots and three **fixings** slots, and stays on every tab. A hand tool is a [Hammer](Hammer.md), a [Sawblade](Sawblade.md), a [File](Hand_Tools.md#file) or a [Screwdriver](Hand_Tools.md#screwdriver). Each act that calls for a tool wears it a point; a broken tool stays in its slot and blocks the act until it is mended.

The popout's fixings slots take screws, machine bolts, rivets, welding rods, solder wire and glue (see [Fasteners](Fasteners.md)).

The Crafting tab holds:

- a **3 by 3 grid** and an output slot,
- a **blueprint** slot (a blueprint or a [Blueprint Book](Blueprint_Table.md#blueprint-book)),
- a **binder** slot for a [Treatise Binder](Treatise.md#treatise-binder-and-shelf).

A blueprint in the blueprint slot shows its parts as dimmed **ghost** items in the empty grid slots, one per part in the blueprint's order and only for the first nine parts. A ghost disappears once a matching part sits in the grid. Hover a ghost for the part's description (material, role, count and axis values); click it and a matching stack in your inventory moves into that slot.

Blueprints on a [Treatise Shelf](Treatise.md#treatise-shelf) touching the table are listed in two rows beside the blueprint slot. Click one to pick it; click it again to let it go. While the blueprint slot is empty, the table crafts against the picked blueprint, with the same ghost parts and fit judging as a blueprint in the slot.

A line under the grid says whether the craft is ready, or why not: a treatise is missing (it names the volume), no tool for it, a tool is broken, or no fasteners. Empty tool, fastener, blueprint and binder slots show a tooltip saying what goes in.

## What the Crafting tab makes

In this order, the first that matches:

1. **Vanilla crafting recipes.** Anything the plain [Crafting Table](Crafting_Table.md) makes.
2. **Engineering recipes.** Machines and parts that ask for a tool, fasteners and sometimes a treatise (below).
3. **A modular item from its parts.** Lay the parts in the grid in any positions, and the output shows the item. A slot can hold a stack of shaped parts or components: the craft takes the number the build needs and the rest stays in the slot. A stack of raw stock counts in full toward the amount a part takes, up to what the part holds. Every [tool](Tools_and_Weapons.md#putting-one-together), weapon, piece of [armor](Armor.md), [gun](Guns.md) and machine built from parts is assembled here. Optional extras (a tip, a pommel, a spring, an addon) are fitted afterward on the [Fit tab](#fit-tab).

A machine whose parts cannot work together gives no item: for example a [battery](Battery.md) with both electrodes at the same potential or a case that does not insulate, or a [dynamotor](Dynamotor.md) with a winding that does not conduct.

The plain Crafting Table assembles the **simple** types the same way. The Engineering Table also assembles the **complex** ones, the types drawn with a [blueprint](Blueprint_Table.md): guns, the crossbow, engines, transmissions, propellers, thrusters, jets, flywheels, pressure vessels, boilers, heat exchangers, gas tanks, gas compressors, thermal stores, Leyden jars, pumps, electromagnets, galvanic cells, gas centrifuges, column trays, glowstone lamps, pallet racks, suit modules and the rest, and every build that needs a [treatise](Treatise.md) (a demolition charge): the volume must be in your inventory, the binder slot or a shelf touching the table. A complex type asks for fasteners.

If the type belongs to a school, the matching [treatise](Treatise.md) volume has to be held, as it does to draw the type: loose in your inventory, in a binder in your inventory or in the binder slot, or in a [Treatise Shelf](Treatise.md#treatise-binder-and-shelf) touching the table. Without it, some things can still be built as a [prototype](Treatise.md#prototypes).

### Engineering recipes

An engineering recipe is a shaped or shapeless grid like a crafting recipe, plus what the hands need: a **hand tool** (it wears a point), a number of **fasteners** and, for most machines, a treatise volume or two held. [Treatise](Treatise.md#volumes) lists which machine needs which. The fastener slots take any [fastener](Fasteners.md); the count is what the craft spends.

With a **hammer**: [Annealing Furnace](Furnaces.md), [Arc Hearth](Arc_Furnace.md#the-arc-hearth), Derrick Base, [Improved Blast Furnace](Furnaces.md#the-eight-furnaces), [Improved Furnace](Furnaces.md), [Lathe](Lathe.md), [Lift](Vehicles.md#the-lift), [Mechanical Hammer](Mechanical_Hammer.md), [Mechanical Press](Mechanical_Press.md), [Puddling Furnace](Puddling_Furnace.md), [Radiation Source](Dark_Cell.md) and the [Magazines](Magazine.md) with the Ammo Belt (these also need Guns Treatise I).

With a **screwdriver**: the [Tire Hubs](Tire.md#tire-hub) (with machine bolts), the electronics ([Relay](Relay.md), [Rectifier](Rectifier.md), [Redstone Coherer](Redstone_Coherer.md), [Photocell](Light_Meter.md#photocell), [Memory Board, Floppy Disk and USB Drive](Programming.md#media), [USB Port](Computer.md#usb-port), [Phosphor Display](Phosphor_Display.md), [Electric Controller and Electric Programmer](Electric_Controller.md) and [Computer](Computer.md), [Evacuated Tube](Pneumatic_Tube.md), Memory Drum, [Recipe Data Stick](Data_Stick.md), [Programmed Junction](Pneumatic_Tube.md#tube-junction), [Redstone Emitter](Redstone_Bridges.md#redstone-emitter), [Redstone Receiver](Redstone_Bridges.md#redstone-receiver), [Analog Adapter](Redstone_Bridges.md#analog-adapter), [Dark Cell](Dark_Cell.md), [Fine Gauge](Finespace.md#fine-gauge), [Voxel Case](Finespace.md#voxel-case)), the heat and power blocks ([Induction Coil, Induction Stove and Preheat Coil](Induction.md), [Arc Head](Arc_Furnace.md#the-arc-head), [Arc Electrode](Arc_Furnace.md#electrodes), [Star Burner](Star_Burner.md), [Power Cutter](Power_Cutter.md), [Charger](Charger.md), [Coil Fitting](Coil_Fitting.md), [Motor Fitting](Motor_Fitting.md), [Freewheel](Clutch.md#freewheel), [Flare Stack](Flare_Stack.md), [Dispenser](Dropper_and_Dispenser.md), [Coolant Port](Fission_Reactor.md#coolant-channels-and-the-coolant-port)), the [instruments](Instruments.md) (Dosimeter, Geiger Counter, Survey Meter, Flux Meter, Component Tester, Oscilloscope, [Spectrometer](Instruments.md#spectrometer), [Pyrometer](Optics.md#pyrometer)), the experience blocks ([Orb Absorber, Ore Tap, Trade Tap and Smelter Tap](Experience.md#taps), [Crystal Holder](Experience.md#crystal-holder), [Crystal Bank](Experience.md#crystal-bank), [Sculk Grower](Sculk.md#sculk-grower), [XP Meter](Instruments.md#xp-meter), [Disenchanting Stone](Experience.md#disenchanting-stone), [Catalyst Tap](Sculk.md#catalyst-tap), [Sculk Relay](Sculk.md#sculk-relay)), the nuclear parts ([Reactor](Reactor.md), [Reactor Core](Fission_Reactor.md), [fuel rods and Breeder Rod](Nuclear_Fuel.md)), the robot blocks ([Robot Arm](Robots.md#robot-arm), [Robot Beacon](Robots.md#robot-beacon), [Robot Dock](Robots.md#robot-dock), [Radio Mast](Radio_Mast.md), [Loudspeaker](Radio_Set.md#loudspeaker), [Tether Reel](Tether_Reel.md) and Tether Cable) and [Breaker](Breaker.md), [Charging Gantry](Charger.md#charging-gantry), [Control Rod Assembly](Control_Rod.md), [Cryocooler](Cryocooler.md), [Differential](Differential.md), [Engine Starter and Engine Radiator](Engine.md#fittings), [Drill Press](Drill_Press.md), [Electrolyser](Electrolyser.md), [Electrolytic Cell](Electrolytic_Cell.md), [Electrostatic Generator](Electrostatic_Generator.md), [Feedbacker](Special_Loot.md#feedbacker), [Gearbox](Cogs.md#gearbox), [Grapple Winch](Grapple.md), [Knuckleblaster](Special_Loot.md#knuckleblaster), [Mixer](Mixer.md), [Pivot Mast](Pivot_Mast.md), [Reflow Oven](Reflow_Oven.md), [Refrigeration Unit](Refrigeration_Unit.md), [Reloading Press](Reloading_Press.md), [Rolling Mill](Rolling_Mill.md), [Sorting Station](Tube_Station.md#sorting-station), [Steam Engine](Steam_Engine.md), [Steam Turbine](Steam_Turbine.md), [Stoker](Firebox.md#stoker), [Vacuum Dryer](Potion_Salts.md#vacuum-dryer), [Vacuum Pump](Pneumatic_Tube.md#vacuum-pump) and [Wire Drawer](Wire_Drawer.md), [Shuttle Head](Warehouse.md#shuttle-head), [Warehouse Dock](Warehouse_Dock.md) and [Catalog Desk](Catalog_Desk.md), together with the [Controller](Controller.md), [Timer](Timer.md), [Converter](Converter.md) and Converter Tap, the [Sensors](Sensors.md#crafting) and [Data Sensor](Sculk.md#data-sensor), the [valves](Valve.md), [Clutch](Clutch.md), [Damper](Damper.md), [bearings](Bearing.md), [joints](Joints.md#joint-link), [Crush Head](Dark_Cell.md) and nine of the [Belt Modules](Belt_Modules.md#crafting).

With a **sawblade** (no fasteners): a whole block cut into 64 [Motes](Finespace.md#motes).

With a **file** (no fasteners): [Calipers](Instruments.md#calipers), [Saw Head and Plasma Head](Power_Cutter.md) and the [Scratch File Set](Instruments.md#scratch-file-set).

The [Auto Engineer](Auto_Engineer.md) is crafted from an Engineering Table, a [Dynamotor](Dynamotor.md) and steel plates in the plain Crafting Table.

## Hand work

Taking an assembled item can start a hand-work game. A build the plain [Crafting Table](Crafting_Table.md) makes as well (no school, no blueprint, no dish, no fasteners spent: a sword, bow, shield, armor or hafted tool) plays no game here. Work such as a mace, a dynamotor or a build that spends fasteners plays one. The item is made when you finish the game; any result makes it, and a poor play gives it a worse start.

- **Torque.** Played for a type that spends fasteners, once per fastener. Hold the mouse to wind the gauge (about two seconds to the top) and let go inside the **green band**. Letting go short leaves the fastener loose; holding past the band strips the thread. A better fastener widens the band. A screwdriver with a [ratchet](Hand_Tools.md#screwdriver) keeps each pull partly wound and steadies the band, but a weak pawl stalls short of it.
- **Rivet.** Played when the work takes rivets only, once per rivet. Hold the mouse to raise the hammer and let go to strike. A strike in the **green band** sets a tight domed head; lighter leaves the head loose, harder flattens it, and harder still splits it. Soft metal (lead, copper) forgives a wide band at a light blow; hard metal (steel, titanium) wants a harder blow in a narrower band. A better fastener widens the band.
- **Fitting.** Played for a tool with a mace, war hammer, butcher or bardiche head, and for dynamotors. The bench plays a sequence of tool strokes (file, tap, turn, press), each lit on its tool with a sound; repeat it by clicking the tools or pressing 1 to 4. Harder stock makes a longer sequence, tougher stock slows the strokes down and forgives a slip. A wrong stroke ends the fitting and the item is made; how far you got sets how well the assembly starts. A dynamotor built after it starts at a condition the score sets: 80% at the lowest score, 120% at a perfect one (see [Dynamotor](Dynamotor.md#heat-and-wear)).

A play that finishes faster than the game allows scores 0.

Press Esc to back out; the craft stays offered. A **blueprint** in the blueprint slot skips the game and counts as a small bonus.

## Fit and head start

Two figures are set when an item is assembled here, each capped by what its parts allow:

- **Fit** is how well the joints are made: a looser fit weakens the joints, and for a gun widens the spread.
- **Head start** is the durability the item starts with. For a machine it is the starting condition.

Three things move them. The **fasteners** (a complex type spends them): quality above the type's floor helps, below it hurts. The **hand work** (the better the torque, rivet or fitting game, the better the start; a build with no game starts as the parts allow). And the **fit to the drawing**.

A [blueprint](Blueprint_Table.md#what-a-blueprint-is-for) is a drawn fit. Parts of a material inside the drawn properties fit clean; any other material still builds, and the item is marked **off the drawing**. Each part also has **axes** (a bore, a length). Hand-fitted parts may be off their mate by 20% of the axis range before the joint takes a fit flaw; parts built to a blueprint may be off the drawing by 5%. Past that the item is still made, with a flaw: looser joints and, for a gun, a wider spread.

## Fine builds

With a **Fine** sheet ([Fine blueprints](Blueprint_Table.md#fine-blueprints)) of a machine type in the blueprint slot, a quarter of the parts, counts as the sheet shows, builds the same machine as a **Fine build**: same design and figures, named "Fine <machine>", with the tooltip "Fine build: stands only in finespace". Full counts with the same sheet build the normal machine. A machine whose counts are all 1 costs the same either way but is still marked Fine.

A Fine build can be placed only as a voxel in [finespace](Finespace.md#machines-in-finespace); a full-size placement is refused with a message. Mining it from a voxel returns the Fine item.

## Fit tab

Put a finished item in the **Item** slot and up to sixteen extras in the **Attachments** grid, one attachment to a slot: a tip, a pommel, a lining, a spring, a magazine, an addon. **Apply** fits them all, in grid order, each onto the item the last made, so extras that clash are refused as they are one at a time. It is all or nothing, and a hammer in the tool row loses a point. A type with a school needs its volume held first.

## Repair tab

Put a modular item in the **Item** slot and stock in the **Part stock** slots. A hammer in the tool row loses a point for each:

- **Repair** mends the wearing part with stock of its own material, as many pieces as it takes. A worn hafted head takes fewer ingots than a whole head, of the head's own material; each ingot puts its share of the life back. On a gun, stock of the barrel's own material takes bore wear off by the stock's cells over the barrel's cells; overpressure damage stays on the barrel and clears when an undamaged barrel is fitted (**Swap part**).
- **Swap part** replaces a part with stock of a different material or shape. The old part comes back to you, the wearing part short by its wear. The replacement wearing part is fresh.
- On a [prototype](Treatise.md#prototype-designs), a repair, swap or addition that leaves its one design is refused.
- **Take apart** returns every part. A worn wearing part comes back short by its wear; a held item comes back whole.
- **Take apart** on a machine built with a circuit (the [Auto Engineer](Auto_Engineer.md), [Power Cutter](Power_Cutter.md), [Electric Controller](Electric_Controller.md), [Computer](Computer.md), [Converter](Converter.md), [Ripeness Probe and Fill Gauge](Sensors.md#crafting), [Catalog Desk](Catalog_Desk.md)) returns its circuit and consumes the machine; it needs the hammer like the other acts.
- **Repair** on a machine built with a circuit whose circuit has gone dead (scorched or fused) refits it: put the machine in the **Item** slot and a live [circuit](Electronic_Circuit.md) in the **Part stock** slots. The live circuit is built in, the dead one comes back to you and the machine is kept. A machine whose circuit still lives is left alone. It needs the hammer like the other acts.

On an [Engine](Engine.md), a swapped **spark plug** is a fresh one and clears the plug's wear; reworking any other part leaves the plug's wear as it is.

The plain [Crafting Table](Crafting_Table.md) swaps a part too: lay one finished item of a type that needs no blueprint or treatise in the grid with replacement parts or stock, in any positions. The part of the same role is replaced (a role the item has empty takes the stock as an addition), the old part comes back in the grid (the wearing part short by its wear), and the item wears one point.

The Crafting Table also **repairs** such an item: lay it in the grid with stock of the material its wearing part is made of, and durability comes back, a share for each cell of stock that depends on the material's properties. The item takes no wear for it.

Repairing and a like-for-like swap need no treatise. The Repair and Fit tabs refuse a dish.

## Treatise tab

Put a **Blank Treatise** or blank blueprint paper in the blank slot and a **specimen** in the specimen slot, then press **Take apart**; it costs the hammer in the tool row a point. A modular specimen is taken apart and you get its parts.

- A Blank Treatise becomes the volume the specimen's type belongs to. See [Treatise](Treatise.md#obtaining) for the specimens.
- Blank paper becomes a blueprint of the design the specimen's parts make. This works on any complex type and needs no treatise.
- A Blank Treatise with a proven [prototype](Treatise.md#prototypes), a Prototype Wreck or a proven die writes the volume it proved. See [Writing up a proven prototype](Treatise.md#writing-up-a-proven-prototype). Blank paper refuses all of these.

## Recording for the Auto Engineer

Hold a [Recipe Data Stick](Data_Stick.md) in your **off hand** while you take a craft from the output slot, and the stick records that assembly. An [Auto Engineer](Auto_Engineer.md) repeats it.

## See also

- [Fasteners](Fasteners.md): screws, machine bolts, rivets, welding rods, solder wire and glue, and the quality each material gives.
- [Hand Tools](Hand_Tools.md): the hammer, file, screwdriver and sawblade the tool slots take.
