# Rolling Mill

A pair of driven rollers, a [Roll](Machine_Heads.md) in the mill, that rolls ingots into rods and plates into pipes, and rolls a plate of one metal onto a plate of another as a coat.

## Crafting

```recipe
feedback:rolling_mill
```

The roll is a [machine head](Machine_Heads.md): draw it at the Blueprint Table and put it together in a crafting grid.

## Using it

The mill sits **directly on a shaft line**; connect it from any side. The faster it turns, the faster it rolls.

The mill has three places: the **roll**, the **workpiece**, and a **skin** for [cladding](#cladding). With no roll the mill does nothing.

- **Right-click with a Roll** to seat it; the roll it replaces comes back.
- **Right-click with an item** to put it in the workpiece slot (or swap it for what's there). With a workpiece already in and the skin slot empty, a plate is laid in the skin slot instead.
- **Right-click with an empty hand** to take the skin out first, then the workpiece, then the roll.
- Hoppers can take items out too.
- Breaking the mill drops all three.

## What it makes

**Ingot → Rod** and **Plate → Pipe**, for every metal. A rod is rolled further to a **Thread Rolled** rod, a metal's rod with a thread on it. A rolled thread rod is turned on a [Lathe](Lathe.md) to a **Rolled Screw** or **Rolled Machine Bolt** ([Fasteners](Fasteners.md#thread-forms)).

Raw, uncut animal or seafood meat rolls into a **Sausage** (*Pork Sausage*), which keeps the meat's age and salt ([Food](Food.md#meat-blocks-and-rods)).

Rod and pipe are the last forms, so a piece left in the mill keeps its shape. The mill keeps rolling, though, and **rolling a finished rod or pipe wears the roll**. So does rolling a piece that is cold-worked to its limit; anneal it first ([Work hardening](Metalworking.md#work-hardening)). Take it out promptly, or use a hopper.

The roll's material, mass and diameter set how hard the mill rolls; a roll strong enough works steel (heat steel to 900–1100 Tu first; see [Metalworking](Metalworking.md#hot-metal)). It's a **64 Su** load.

## Grinding to dust

A **brittle** stock (a mineral, crystal, ceramic or glass ingot or gem) does not flatten under the rolls: they grind it to **Dust**. Crushed ore of a brittle ore grinds to dust the same way.

Rock and mineral stock outside the ores grinds too, one piece to one Dust:

- lumps of coal, coke, sulfur, saltpeter and bone char, and Salt
- clay balls, bricks, and ceramic and prismarine shards
- whole blocks of plain rock, sand, terracotta and obsidian

A Block of Redstone and Glowstone do not grind.

A ductile metal cannot be ground; its dust comes from a melt shattered in water in an [Atomizing Mold](Casting.md#atomizing-mold). Dust reacts and melts faster than the lump it came from ([Materials](Materials.md#dust)). See [Ore Processing](Ore_Processing.md#crushing-and-grinding).

## Cladding

A plate of a better metal can be bonded onto a plate of a cheaper one. The cheap plate is the **base** and the better plate is the **skin**. The base comes out carrying the skin's metal as a coat.

1. Heat both plates to their anneal point or above. This is the *Anneals at* figure JEI shows for the metal; a metal without one needs half its melting point. Heat them in a [Hearth](Hearth.md) or a vessel, and carry them with [tongs](Hazards.md#tongs).
2. Right-click the mill with the **base** plate. It becomes the workpiece.
3. Right-click the mill again with the **skin** plate. It is laid in the skin slot.
4. Power the mill. It rolls the skin onto the base.

If either plate is below its anneal point, the mill says **Too cold to bond: heat both plates first** and does nothing. Nothing is used up and the mill does not wear.

The base comes out as a **clad plate**, with a coat of the skin's metal **1 Qu** thick. That is in the plated band (0.45 to 1.8 Qu), so it is a good coat. The skin plate is used up, and the clad plate takes the cooler of the two temperatures.

A skin rolled at nine tenths of its melting point or hotter comes out **burnt dark**: rough, and it holds poorly. Keep the skin well below that.

A clad plate used as the wearing part at the bench gives the finished tool the coat, and the coat's metal adds its corrosion resistance (see [Plating](Tools_and_Weapons.md#plating)). Shaping a clad plate into [armor](Armor.md) does the same.

If the workpiece is an ingot and not a plate, the mill rolls it as usual and the skin stays laid.

## Compared with the hammer

The hammer needs a linkage and someone to stop it in time. A mill running into a hopper can be left alone. It costs more to build and to drive.

Pipes go to the [Pipe](Pipe.md) network. Rods go on to the [Wire Drawer](Wire_Drawer.md) and the [Lathe](Lathe.md).
