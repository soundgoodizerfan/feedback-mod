# Belt Modules

Twenty-one fittings that give a [Conveyor Belt](Conveyor_Belt.md) cell a job: loading, unloading, sorting, dropping, counting and conditioning cargo. A cell holds one module. This page lists them in the order a line needs them: moving cargo on and off, sorting, then conditioning. The sorting modules other than the air jet also serve as [reader heads](Warehouse_Dock.md#reader-heads) on a Warehouse Dock, and set the filter of a [Pallet Rack](Pallet_Rack.md#filter). The output funnel, chute, diverter, splitter and gate also fit on the [Belt Head Roller](Conveyor_Belt.md#belt-head-roller) at the end of a run.

## Fitting and using

- **Use the module item on a cell** to fit it. A module that acts to one side acts on the side face you clicked.
- **Sneak with both hands empty** to pull the module back out.
- **Right-click the top** of a cell with an empty hand to take a unit of cargo off (the jam clear).
- **Right-click a side** with an empty hand to wipe a fouled screen or a dirty optical reader, to cycle a reader's band or a screen's mesh, or to engage or release a gate, diverter, electromagnet or air jet.
- A module that draws current ([Belt Electromagnet](#belt-electromagnet), [Belt Optical Reader](#belt-optical-reader), [Belt Weigher](#belt-weigher), [Belt Heat Reader](#belt-heat-reader), [Belt Fan](#belt-fan), [Linear Motor Coil](#linear-motor-coil)) needs a wire against its cell and does nothing without it. Each draws 1 A at LV. See [Electricity](Electricity.md).

## Crafting

Each module made at the [Engineering Table](Engineering_Table.md) wears the [screwdriver](Hand_Tools.md#screwdriver) a point.

## Moving cargo

### Belt Funnel (Input)

Pulls items out of the container on the side it was placed against, one unit at a time, while the belt moves and has room. On a [Tube Station](Tube_Station.md) it takes arrived items, and once those are gone, the stocked carriers and pod.

```recipe
feedback:belt_module_funnel_in
```

### Belt Funnel (Output)

Pushes passing cargo into the container on its side. At the end of a run, a full container leaves the cargo queued on the belt.

```recipe
feedback:belt_module_funnel_out
```

### Belt Chute

Drops cargo off the belt, down the column below its side, into whatever is there: a container, a lower belt or the floor. Brittle cargo (low toughness for its hardness) breaks on a drop of more than three blocks.

```recipe
feedback:belt_module_chute
```

### Belt Diverter

A plow that sweeps every unit reaching it to its side. Engage or release it with an empty hand or a [Controller](Controller.md).

```recipe
feedback:belt_module_diverter
```

### Belt Splitter

Sends passing cargo to alternate sides of the belt. If one side is full the other takes it.

```recipe
feedback:belt_module_splitter
```

### Belt Gate

Holds cargo at its cell while engaged. Release it with an empty hand or a controller.

```recipe
feedback:belt_module_gate
```

## Sorting

A sorting module reads one property of the cargo and sweeps cargo that matches to its side. Each reads in **bands** (for example dull, mid or bright), and each has a weakness.

| Module | Reads | Weakness |
| --- | --- | --- |
| Belt Magnet | Pulled or ignored by a magnet | Misses cargo that is hot or made of a non-magnetic metal. Iron junk is pulled as readily as iron goods. |
| Belt Electromagnet | Pulled or ignored | Same as the magnet but stronger, and can be released by hand or controller. |
| Belt Optical Reader | Sheen: dull, mid, bright | Glowing-hot cargo reads bright, and a dirty head reads everything duller. |
| Belt Weigher | Density: light, mid or heavy | A stack blurs the reading because it weighs the pile. |
| Belt Scratch Reader | Hardness: soft, mid or hard | Its point blunts on the hardest stuff and reads it poorly. |
| Belt Drag Reader | Grip: slick, mid or grippy | A sticky piece reads grippier than it is. |
| Belt Spark Reader | Kind of material | Alloys, coats and soft metals muddy the test. |
| Belt Heat Reader | Heat: cold, warm or hot | A bright surface reads colder than it is. |
| Belt Air Jet | Light cargo, blown off the belt | Misses damp or sticky cargo. |
| Belt Screen | Weight, by a fine, medium or coarse mesh | Fines clog the mesh. |

Near a band's edge a reading can be wrong; far from the edge it is right, apart from the [scratch reader](#belt-scratch-reader) on very hard stuff and the [spark reader](#belt-spark-reader). JEI shows the sheen, density, hardness and kind bands of each material under **Sorts as**.

Cargo a reader cannot place at all (an item with no known material) is handled by the module's kind: the magnet, air jet, scratch reader, drag reader and spark reader let it pass on, and the electromagnet, optical reader, weigher and heat reader send it to the side opposite the match.

### Belt Magnet

A permanent magnet over the belt. It sweeps magnetic cargo to its side.

```recipe
feedback:belt_module_magnet
```

### Belt Electromagnet

A switchable magnet that draws current. Engage or release it with an empty hand or a controller.

```recipe
feedback:belt_module_electromagnet
```

### Belt Optical Reader

Reads the sheen of passing cargo and sweeps one band (dull, mid or bright) to its side. Click to choose the band. A plated piece reads as its coat's metal, in proportion to how much of the coat is on it: a gold-plated iron ingot reads as gold. A head gets dirty after 200 units and is wiped by hand. Draws current.

Crushed ore and dust it meets are **separated** instead: it tells the ore from its rock by their sheen. The concentrate is swept off its side, the tailings drop below the cell, and a unit it cannot tell goes on to be tried again. A dirty head separates nothing. Chain readers along a belt to raise the share that gets sorted ([Ore Processing](Ore_Processing.md#separating)).

```recipe
feedback:belt_module_optical
```

### Belt Weigher

Weighs passing cargo and sweeps one density band (light, mid or heavy) to its side. Click to choose the band. Draws current.

```recipe
feedback:belt_module_weigher
```

### Belt Air Jet

A nozzle that blows light, dry cargo off the belt. It needs a gas pipe with pressure beside it and takes a little air with each puff; the pressure sets how dense a unit it can lift. Engage or release it with an empty hand or a controller.

```recipe
feedback:belt_module_air_jet
```

### Belt Screen

A mesh the cargo passes over. Units lighter than the aperture fall through. Click to choose fine, medium or coarse. Fines clog the mesh and blind it until it is wiped by hand.

```recipe
feedback:belt_module_screen
```

### Belt Scratch Reader

Drags a hard point over passing cargo and sweeps one hardness band (soft, mid or hard) to its side. Click to choose the band. The point blunts on very hard cargo, which it can misread even far from a band edge.

```recipe
feedback:belt_module_scratch
```

### Belt Drag Reader

Drags a weighted shoe over passing cargo and sweeps one grip band (slick, mid or grippy) to its side. Click to choose the band. A sticky piece reads grippier than it is.

```recipe
feedback:belt_module_drag
```

### Belt Spark Reader

Tests passing cargo by spark and flame and sweeps one kind to its side: metallic, stony, granular, organic, polymer or other. Click to choose the kind. The test works from a sample, so even a plain piece is now and then mistaken. Alloys, plated pieces, soft metals and [look-alikes](Tube_Station.md#sorting-by-kind) fool it more often.

```recipe
feedback:belt_module_spark
```

### Belt Heat Reader

An optical thermometer that sweeps one heat band to its side: **cold** (up to 60 Tu), **warm** (above 60 Tu) or **hot** (200 Tu and over). Click to choose the band. A bright surface reads colder than it is. Draws current.

```recipe
feedback:belt_module_thermo
```

## Counting and conditioning

### Belt Counter

Counts what passes and reports to a linked [Controller](Controller.md) (see [Data Connector](Data_Connector.md)). Link it to the Controller and read it from a [Feedtape](Feedtape_Language.md#devices) program: key **C** reads the count, any other key the rate.

```recipe
feedback:belt_module_counter
```

### Belt Hood

A cover over a belt cell. Rain and fluid above do not wet the band there, so a rise keeps its grip. Cargo that holds fluid still wets it.

```recipe
feedback:belt_module_hood
```

### Linear Motor Coil

A coil in place of a roller. While it has current it drives the whole run at a fixed speed, with or without a head roller or a shaft. Draws current.

```recipe
feedback:belt_module_linear
```

### Belt Cooler

A cold plate that cools cargo passing over it, down to 60 Tu. Cargo cooled here can ride a leather band further down the line.

```recipe
feedback:belt_module_cooler
```

### Belt Fan

Blows air over passing cargo and cools it. Draws current.

```recipe
feedback:belt_module_fan
```
