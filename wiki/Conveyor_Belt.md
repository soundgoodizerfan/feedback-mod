# Conveyor Belt

A strip of moving band that carries items, dropped stacks and creatures along a straight run. A [Belt Head Roller](#belt-head-roller) on a [shaft](Shaft.md) drives it, and [belt modules](Belt_Modules.md) fitted into its cells load, sort, drop and condition what rides. The belt between two pulleys that carries rotation is a different thing: see [Pulleys and Belt](Pulleys.md).

## Crafting

A belt is a modular item made at the [Woodworking Table](Woodworking_Table.md) (the [Smithing Table](Smithing_Table.md) for a steel link strip) from a **band** and an optional **cleat**, as for any [modular tool](Tools_and_Weapons.md).

```recipe
feedback:conveyor_belt
```

- **Band** (Belt Band): leather or a plate of any material that can bend into a strip.
  - The standard band is one strip.
  - A **textured** band has a rougher face and grips harder.
  - A **link** band is a chain of short plates. It grips less but takes much hotter cargo, so a steel link band carries what would char a hide.
- **Cleat**: bars across the band, from a rod or stick. They roughen the face so the belt holds cargo on a steeper slope; a cleat of a higher-friction metal grips more. **Cling** on the cleat grips cargo harder ([Enchanting Table](Enchanting_Table.md#on-a-machine)).

The [Blueprint Table](Blueprint_Table.md) shows a drawing's **grip on cargo** and the hottest cargo it carries, in Tu, before you make it. The band's material sets both: leather and rubber grip, steel link takes the heat.

## Laying a run

Place cells end to end facing the same way, and finish the run with a [Belt Head Roller](#belt-head-roller) as its last cell. A run with a cell beyond its roller, or with no roller, stands still unless a [Linear Motor Coil](Belt_Modules.md#linear-motor-coil) drives it. A cell fed from the side or round a corner ends its run and hands its cargo to the middle of the next belt cell. Each straight run needs a roller or coil of its own.

- **Sneak and use a belt item**, held in the main hand, **on a cell** to change its slope: level, up, down, then level again. An up or down cell passes cargo to the cell ahead that is one block higher or lower. The head roller stays level.
- **Sneak with both hands empty** on a bare cell to turn it a quarter turn.
- **Sneak with both hands empty** on a cell with a module pulls the module out.

## Using it

- **Dropped items** that land on a belt ride it. So do players and creatures standing on it; a sneaking player stays put.
- **Cargo** at a bare end moves onto the belt ahead. With no belt there it waits at the end. A [funnel (output)](Belt_Modules.md#belt-funnel-output), [chute](Belt_Modules.md#belt-chute) or other [end-of-run module](#belt-head-roller) takes it off.
- **Loading.** A hopper cannot push items onto a belt. Drop them on it, or pull them from a container with a [funnel (input)](Belt_Modules.md#belt-funnel-input).
- **Right-click the top** of a cell with an empty hand to take a unit of cargo off the belt. That clears a jam.
- A run carries a limited mass of cargo, and a single unit is capped too: a heavy stack rides as several units, and heavier cargo spaces itself further apart.
- **Look.** The band moves while the run moves and stands still when it stops. A cleated band shows its cleat bars sliding along the run.
- **Away from you.** Cargo on a run in an unloaded chunk catches up when the chunk loads: the run moves on by the time it waited, at most about a minute of travel.
- **Speed** follows the [head roller](#belt-head-roller)'s RPM.

## Belt Head Roller

The driven roller at the exit end of a run. Every other cell of the run is an idler; the head turns the band.

```recipe
feedback:belt_head
```

Feed it a shaft from either side across the belt. The shaft's speed sets the belt's speed: cargo moves faster the higher the RPM. A shaft turning the other way runs the belt backward, toward the tail. The roller turns with its shaft.

The head also carries the **end-of-run modules**: a [funnel (output)](Belt_Modules.md#belt-funnel-output), [chute](Belt_Modules.md#belt-chute), [gate](Belt_Modules.md#belt-gate), [diverter](Belt_Modules.md#belt-diverter) or [splitter](Belt_Modules.md#belt-splitter) fits on it as it does on a cell. Use the module item on the roller; sneak with both hands empty to pull it. [Jade](https://modrinth.com/mod/jade) shows the module.

The roller loads the shaft with its own weight plus the weight of the cargo on the run, so an undersized shaft slows the whole belt. See [Rotation](Rotation.md) for what an overloaded line does.

## Slopes

Cargo holds on a rise only if the belt's grip times the cargo's grip is enough. A cleated or rubber band climbs where plain leather lets cargo slide back, slippery cargo climbs worst, and a wet belt slips sooner. A unit that cannot hold waits at the foot of the rise.

A band turns **wet** when rain or a fluid falls on it, or when cargo that holds fluid rides it, and stays wet for about 30 seconds afterward. A wet band has about half the grip. A [Belt Hood](Belt_Modules.md#belt-hood) over a cell keeps rain and fluid from above off it; cargo that holds fluid still wets the band under it.

## Heat

- **Hot cargo wears the band.** Cargo hotter than the band's limit wears the cells it lies on. A worn band slips and slows the run. Cool the cargo first with a [Belt Cooler](Belt_Modules.md#belt-cooler) or [Belt Fan](Belt_Modules.md#belt-fan), or use a link band.
- **Heat above a belt** burns creatures riding it. A plain [Heating Coil](Heating_Coil.md) block set on a belt heats the cargo riding that cell.

Hot cargo and hot sources are [hazards](Hazards.md) like any other. A belt keeps its built parts when broken. **Ward** on the band or cleats slows the wear from hot cargo; **Mend** closes it, paid in experience ([Enchanting Table](Enchanting_Table.md#on-a-machine)).

## Tips and automation

A [Belt Counter](Belt_Modules.md#belt-counter) reports counts and rate to a [Controller](Controller.md). A [Linear Motor Coil](Belt_Modules.md#linear-motor-coil) drives a run on current alone. A [Belt Gate](Belt_Modules.md#belt-gate), diverter, electromagnet and air jet on a belt cell can be engaged and released by a controller. A gate or diverter on the head roller is worked by hand only.

An output funnel aimed at a [Tube Station](Tube_Station.md), [Ender Port](Ender_Port.md) or [Warehouse Dock](Warehouse_Dock.md) feeds it from a belt. [Guide: Moving Items](Guide_Moving_Items.md) builds a line from the start.
