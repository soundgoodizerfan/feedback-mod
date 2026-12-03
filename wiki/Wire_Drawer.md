# Wire Drawer

Pulls metal through a die, again and again for as long as it's turning. A [Wire Die](Machine_Heads.md) draws rods into wire, wire into fine wire and plates into cartridge cases. A [Welding Die](Machine_Heads.md) draws rods into welding rod.

## Crafting

```recipe
feedback:wire_drawer
```

Both dies are [machine heads](Machine_Heads.md): draw one at the Blueprint Table and put it together in a crafting grid. The Welding Die is made from a **Welding Die Blank**.

```recipe
feedback:welding_die
```

## Setting it up

The drawer sits **directly on a shaft line**. Connect it from any side; no [Crank Linkage](Crank_Linkage.md) is needed. The faster the shaft turns, the faster it draws.

- **Right-click with a Wire Die or a Welding Die** to seat it; the die it replaces comes back.
- **Right-click with an item** to put a workpiece in (or swap it for what's there).
- **Right-click with an empty hand** to take the workpiece out, then the die.
- **Sneak-right-click with an empty hand** to switch between **slow** and **fast** draw.

## What it makes

| Die | From | Becomes | Then |
| --- | --- | --- | --- |
| Wire Die | Rod | Wire | Fine Wire |
| Wire Die | Plate | Case | |
| Wire Die | Solder ingot | Solder Wire | |
| Wire Die | Glass Rod | Fiber | |
| Welding Die | Metal rod | Welding Rod | |

The drawer needs a die to work. Copper wire drawn here becomes **fine wire**. See [Metalworking](Metalworking.md).

A [Draw Plate](Draw_Plate.md) draws wire by hand at a Smithing Table or Anvil.

Fiber is what the [Data Connector](Data_Connector.md#fiber) spends to join two [Optical Terminals](Optical_Terminal.md); the rod's glass sets how clear it is ([Glass Materials](Glass_Materials.md#glass-fiber)). A welding rod and solder wire are [fasteners](Fasteners.md). Rods come from the [Rolling Mill](Rolling_Mill.md) or a [rod mold](Casting.md#molds). Copper wire goes into [cable](Copper_Cable.md), [electromagnets](Electromagnet.md), instruments. Cases are for [ammunition](Ammunition.md).

## Slow vs. fast

The die's ceiling is the most a draw can pull with. **Slow** takes about a third of it; **fast** takes all of it.

- **Slow** carries no risk of snapping and is enough for a soft metal like copper. A metal that needs more than a third of the die's ceiling, steel for one, **can't** be drawn on slow.
- **Fast** pulls with the die's full ceiling, enough for **steel** with a good die. But every draw that actually moves the metal has a **5%** chance of **snapping the wire**, and then the workpiece is **gone**. You'll hear it go.

A steel rod takes several draws, and each fast one carries the snapping chance.

The drawer is a **30 Su** load.

## Circuit

A [circuit](Basic_Electronic_Circuit.md) is optional; the drawer works without one. **Right-click the drawer with a circuit** to seat it. Taking it out with an empty hand gives the die first, then the circuit. A quiet circuit lowers the chance that a fast draw snaps the wire; a noisy one helps little. The drawer has no heater, so a tube in the circuit runs cold.

## Wear

A draw that can't move the metal goes into the **die** instead and wears it ([Machine Heads](Machine_Heads.md#wear)). That happens when the metal is too hard for the setting, when the piece is cold-worked to its limit and needs an anneal ([Work hardening](Metalworking.md#work-hardening)), or there's nothing left to draw (fine wire is as far as it goes). Draws that move the metal leave the die unworn.

## Steel Cable

Steel Wire twists into **Steel Cable** in a crafting grid.

```recipe
feedback:cable
```
