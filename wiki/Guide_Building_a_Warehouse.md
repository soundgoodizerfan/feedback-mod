# Guide: Building a Warehouse

A path from wrought iron to a working [Warehouse](Warehouse.md): one aisle that files goods away and brings them back on request. [Guide: Moving Items](Guide_Moving_Items.md) covers the belts and tubes that serve it.

## What you need

- A [Warehouse Dock](Warehouse_Dock.md) and a [Shuttle Head](Warehouse.md#shuttle-head), made at the [Engineering Table](Engineering_Table.md) with Mechanical [Treatise](Treatise.md) I.
- [Warehouse Rail](Warehouse.md#warehouse-rail).
- [Pallet Racks](Pallet_Rack.md), drawn at the [Blueprint Table](Blueprint_Table.md). The frame and shelf materials set [how much a bay bears](Pallet_Rack.md#bay-strength).
- A [shaft](Shaft.md) with power on it ([Rotation](Rotation.md)).

## Laying the aisle

1. Place the dock. Its front, where goods come out, faces you.
2. Behind the dock, place the Shuttle Head while looking away from the dock.
3. Lay rail onward from the head in one straight line, looking along the line.
4. Stand racks against either side of the rail, the bottom rack level with it, and stack them upward ([Layout](Warehouse.md#layout)).
5. Run the shaft into either side of the Shuttle Head.

Failure points:

- **"No shuttle head behind the dock".** The head is out of place or faces the wrong way.
- **Racks missing from the count.** A rail turned across the line or a gap ends the aisle, and a gap in a column of racks hides those above it. The dock screen shows the number of racks it reads.
- **"Shuttle shaft is still".** The head has no turning shaft.

## Feeding the intake and taking output

1. Feed the dock on any side with a [Hopper](Hopper.md), or with a [Belt Funnel (Output)](Belt_Modules.md#belt-funnel-output) aimed at it.
2. Put a container or a belt against the dock's front. Retrieved goods are pushed into it, and can also be pulled from any side.
3. Watch the carriage take the goods to a bay ([Storing](Warehouse_Dock.md#storing)).

Failure points:

- **"No bay takes the intake".** The bays are full, or the fittings and filters refuse the goods. With both hands empty, sneak and right-click the dock on a face without a reader head to take them back.
- **An item is refused at the intake.** A single item can be too heavy for the carriage ([Intake and output](Warehouse_Dock.md#intake-and-output)).
- **Slow trips.** A faster shaft and a nearer bay shorten them. A heavy load [drags on the shaft](Warehouse.md#shuttle-head).

## The dock screen

1. Right-click the dock.
2. Click the title and type a name, if you run more than one aisle.
3. Pick a line in the stock list, searching by name if the list is long.
4. Set the amount and press **Fetch**.
5. Collect the goods from the output. The [queue](Warehouse_Dock.md#the-screen) lists what is waiting.

Failure points:

- **"Output full: collect it".** Retrievals wait until the output has room.
- **A full queue** takes no further lines. Click a line to drop it.

## Fittings

An empty rack bay holds one kind of stack. For other goods, right-click an empty bay on the front or back face of a rack with a [fitting](Pallet_Rack.md#fittings):

1. A [Bulk Hopper](Pallet_Rack.md#bulk-hopper) for one loose stuff such as dust or grain.
2. A [Parts Bin](Pallet_Rack.md#parts-bin) for several kinds of small pieces.
3. A [Cabinet](Pallet_Rack.md#cabinet) for single tools and other one-off items.
4. A [Cold Plate](Pallet_Rack.md#cold-plate) for food, with a [Refrigeration Unit](Refrigeration_Unit.md) cooling the rack.
5. A [Sealed Liner](Pallet_Rack.md#sealed-liner) for radioactive goods.

Failure points:

- **The fitting does not go in.** The bay holds stock, or already has a fitting of that sort.
- **Food rots on a Cold Plate.** The Refrigeration Unit is not running.

## Reader heads and rack filters

1. Use a sorting module on either side or the top of the dock to fit it as a [reader head](Warehouse_Dock.md#reader-heads). Wire the ones that draw current.
2. Store goods. Each head records its property with them.
3. Use a module reading the same property on a rack to [filter](Pallet_Rack.md#filter) it, and use it again to step to the band you want.
4. On the dock screen, press **Filter** to [search by the recorded bands](Warehouse_Dock.md#filter-sheet).

Failure points:

- **A filtered rack stays empty.** Goods with no record for its property are refused, so the dock needs a head reading that property, with current if it draws any.
- **Goods on the wrong rack.** A head can misread near a band edge.
- **A fouled head.** An optical reader reads duller and a screen records nothing until wiped with an empty hand.

## Catalog Desk

1. Place a [Catalog Desk](Catalog_Desk.md), which takes Electrical [Treatise](Treatise.md) II to make.
2. Wire it for power.
3. With the [Data Connector](Data_Connector.md#linking-nodes), right-click the desk and then a dock. Repeat for each dock.
4. Search and order from the desk. The goods come out of the docks that hold them ([Orders](Catalog_Desk.md#orders)).

Failure points:

- **A dark desk** has no current or no working circuit.
- **A dock shows as Away**, in an unloaded chunk, and its stock is left out.

## Programs

1. Click a stock line on the dock screen, then a [watch slot](Warehouse_Dock.md#watching-stock).
2. Link the dock to a [Controller](Controller.md) with the Data Connector.
3. Read a watched count from a [Feedtape](Feedtape_Language.md#devices) program, with that slot's [channel](Warehouse_Dock.md#control) as the reading's channel.
4. Fetch a stack by switching the same channel on and off again for each stack.
5. Use channel 0 to hold and release retrievals.

Failure point: a pulse that arrives while the queue is full is lost.

## Failure points

| Problem | Result |
| --- | --- |
| [Hot loads](Pallet_Rack.md#hot-loads) set on a shelf | The shelves wear and the bays bear less |
| A frame of a material that [burns](Pallet_Rack.md#fire) | The rack catches fire and spills its stock |
| [Breaking a rack](Pallet_Rack.md#breaking-and-moving-it) | Its stock stays on the item; destroying the item spills it |
| [Breaking the dock](Warehouse_Dock.md#breaking-it) | Heads, intake, output and carried load drop |
| Racks in unloaded chunks | Their stock is not listed, stored to or fetched |
