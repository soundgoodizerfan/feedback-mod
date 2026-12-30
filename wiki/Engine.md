# Engine

A piston engine built from parts. Once built, it's a rotation source. Put it on a shaft and it drives your [mechanical network](Rotation.md), like a [Steam Engine](Steam_Engine.md). It also powers [vehicles](Vehicles.md). An engine burns liquid or gas fuel from its own tank.

## Designing one

Draw the engine at the [Blueprint Table](Blueprint_Table.md) (pick *Engine* in the type row) and print it on paper. Drawing it takes Engines Treatise I ([Treatise](Treatise.md)). Each part has its own panel; the pistons and the crank also have a **Bore** and a **Stroke** stepper, 40 to 120 mm in steps of 5.

| Part | Choices | What it sets |
| --- | --- | --- |
| **Engine Block** | inline, V, boxer | Inline is the plain layout. A V is a short, light block (15% lighter) that revs 7% lower. A boxer cancels its own shake and revs 8% higher, but weighs 10% more and makes 3% less torque. |
| **Pistons** | **cylinders** axis, 1 to 8 | The number of cylinders (more mean more torque and more weight, and more metal). Their **bore** is the cylinder width: wider means more torque. Their metal sets the redline. |
| **Crankshaft** | one shape | The **stroke**: longer adds torque but the engine **revs lower**; short-stroke engines rev high. |
| **Spark Plug** | metal of the electrode | The plug's life and how readily it fouls. See [The spark plug](#the-spark-plug). |
| **Cylinder Head** | **compression** axis: low, medium, high | Which fuels it can burn. See [Compression, fuel and knock](#compression-fuel-and-knock). A high head also makes 8% more torque, a low one 5% less. |

### The spec sheet

The [Blueprint Table](Blueprint_Table.md) shows these for the drawing. A finished engine lists them on its tooltip once [Calipers](Instruments.md#printing-a-reading) have been used on it:

- **Displacement**, in liters.
- **Peak torque**, in Su (100 Su per liter: a 1.6 L engine makes about 160), and the RPM where it peaks (60% of redline).
- **Redline**: the fastest it can safely spin. A steel 4 × 80 × 80 mm engine redlines around 7500 RPM, a copper one around 3600.
- **Mass**: what it weighs.

### Choosing a metal

The pistons' metal decides how fast the engine can rev. **Light, strong metals rev highest.** Heavy or soft ones rev lower and weigh more. Hardened steel revs highest of all, with netherite close behind (but much heavier). Steel is a good all-rounder. Copper, gold and lead make lazy, low-revving engines. A crank of a weaker metal than the pistons holds the revs down to what it can take. The block, crank and head change the engine's weight by their metal's density: a block of a light metal round steel pistons makes a lighter engine. Every part has to be a metal strong enough to build with.

## Building it

Make the five parts (a block, a piston set, a crankshaft, a cylinder head and a spark plug, each from stock of the metal you chose (the block from any lump, the crankshaft from a lump or a long piece)) at the [Smithing Table](Smithing_Table.md), then assemble them at the [Engineering Table](Engineering_Table.md): the five parts in the grid, two [fasteners](Fasteners.md) in the fastener slots, and the **Engine Blueprint** in the blueprint slot to judge the fit against your drawing. The Engine comes out with the bore and stroke of its parts, and the blueprint is kept.

## The spark plug

Every engine needs a spark plug: a metal electrode with a ceramic insulator, made at the Smithing Table like the other parts. The electrode's metal needs a melting point. It sets two things:

- **Life.** A metal that melts hotter erodes slower, so the plug lasts longer.
- **Fouling.** A metal that carries heat away runs cold and fouls sooner as it wears.

The plug wears **only while the engine runs in a vehicle**. As it wears, the engine **stumbles**: at times its torque drops out for a moment, more often the more worn and fouled the plug is. The engine keeps running through a stumble. Jade shows *Spark plug:* with the plug's condition, and a *Damaged by knock and heat* line with how much of its power the engine has lost to knock and overheating.

A picked-up engine keeps its plug's wear. Swap the plug at the [Engineering Table](Engineering_Table.md#repair-tab) for a fresh one.

## Fuel

An engine runs on fuel in its own tank, 2000 mB. Fill it with a bucket or a [Pipe](Pipe.md) from a tank. It takes **any fluid**, mixed **by mass** into one blend ([Fuels](Fuels.md#mixtures)). Fuel cannot be pumped back out.

- **Power follows the flame.** A hotter-burning fuel gives more power, and lasts longer per mB, than a cooler one. Diesel (1350 Tu) is a little above the reference; heavy oil (1200 Tu) a little below. A fluid that does not burn gives no power.
- **Fuel is used at the throttle.** The engine burns in proportion to its displacement and how far the throttle is open, so a big engine at full throttle drinks the most. A 1.6 L engine at full throttle uses about 0.13 mB a second, so a full tank lasts hours. A switched-off engine uses none.
- **Empty tank.** An engine out of fuel (or holding only fluid that does not burn) makes no power and coasts like a switched-off one.

### Compression, fuel and knock

The compression axis of the **cylinder head** decides which fuels the engine can burn, judged by the blend's **ignition point** ([Fuels](Fuels.md)):

| Compression | Misfires on a fuel igniting above | Knocks on a fuel igniting below |
| --- | --- | --- |
| Low | 300 Tu | none |
| Medium | 340 Tu | 240 Tu |
| High | none | 280 Tu |

- **Misfire.** The fuel fails to light. The engine makes **no power** and the fuel still goes through. Diesel (320 Tu) and heavy oil (330 Tu) misfire at low compression; ethylene, propylene, butadiene, vinyl chloride and wisp gas misfire at medium.
- **Knock.** The fuel lights before the spark. The engine still runs, but it **wears**: its condition falls (a clank sounds), down to a floor of 20% of its original power. A worn engine is weaker in proportion. **Ward** on the block, pistons, crankshaft or cylinder head slows the wear ([Enchanting Table](Enchanting_Table.md#on-a-machine)). Naphtha (250 Tu) and soul oil (260 Tu) knock at high compression.
- **Medium** burns every liquid cut without trouble. Choose low or high only for a fuel the middle does not suit.

A blend of two fuels has an ignition point between them, so a blend can sit inside a window neither fuel does.

## Running it

Place the Engine on a shaft line. Its crankshaft runs straight through, so **both ends** connect.

- Engines are placed **switched off**. **Right-click** to start or stop one. With an [Engine Starter](#engine-starter) fitted, right-click starts it on battery charge.
- A [Controller](Controller.md) can start and stop it too (through the starter, if one is fitted), with `on()` and `off()`.
- A Controller can also set its **throttle**, by sending a number from 0 to 1, with `level`, from a [Driver's Seat](Vehicles.md#the-drivers-seat) key or any calculation. With the throttle shut a running engine **idles** at 15% of its torque and speed, so it doesn't stall at a standstill. Engines start with the throttle wide open.

An engine is **weak at low speed** and strongest around its peak. When you start it under load it has to work its way up. If the load is too heavy for it, it bogs down and stalls. Gear it so the load is light at first, or give it a bigger engine.

When switched off, the line coasts down on its own momentum.

## Heat

A running engine warms its own body and sheds heat to the air. Above a comfortable temperature it **loses power**, the hotter the weaker. Above the **service temperature** of the engine's metal it takes damage (the same *Damaged by knock and heat* wear as knock, with smoke as a warning). Near the metal's melting point it **seizes**: it stops, takes a hard hit, and cannot start until it has cooled below its service temperature. Jade shows *Seized* while it is locked.

A [radiator](#engine-radiator) sheds more heat than bare metal.

A block and cylinder head of metals that expand differently [strain the joint](Heat.md#mismatched-joints) as the engine heats, which also costs condition.

## Fittings

An engine takes one fitting on each face: an Engine Starter or an Engine Radiator. Right-click a face with the item to bolt it on.

### Engine starter

Turns the engine over on battery charge. With a starter fitted, starting the engine spends charge from a [Battery](Battery.md) in the block the starter touches, or in the electrical run of wire it touches. A flat battery gives no start (a click sounds and the engine stays off). Without a starter, right-click toggles the engine for free.

```recipe
feedback:starter
```

### Engine radiator

A radiator bolted to a face. It sheds more heat to the air than the bare engine, and it adds **coolant ports** on its own face: connect a [Pipe](Pipe.md) there to fill the engine's coolant tank with any liquid. Coolant adds thermal mass and carries the heat to the radiator, so it cools best with coolant in the tank. With the tank empty it still sheds a small share of heat.

```recipe
feedback:radiator
```

Breaking an engine keeps its design (compression included) and the wear of its spark plug.

## Tips

- Want speed? Short stroke, light strong metal. Want pulling power? Big bore, lots of cylinders.
- Engine speed is easily fast enough to trip an [Overspeed Trip](Clutch.md#overspeed-trip) if you gear it up, so put one inline to protect anything delicate.

## Attunements

**Mend** on the block, pistons, crankshaft or cylinder head closes the knock wear. **Piezo** on the pistons charges a jar or battery beside the engine at the knock beat, and **Motor** draws on one for more strength. The block takes **Reservoir**, **Charge** and **Drain**; the pistons also take **Bane of Arthropods**, **Bloom**, **Blight**, **Mark**, **Ring** and **Hush**. See the [Enchanting Table](Enchanting_Table.md#on-a-machine) page.
