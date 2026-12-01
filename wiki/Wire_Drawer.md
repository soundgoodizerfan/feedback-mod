# Wire Drawer

Pulls metal through a [Wire Die](Machine_Heads.md), again and again for as long as it's turning. Rods become wire, wire becomes fine wire, and plates become cartridge cases.

## Crafting

```recipe
feedback:wire_drawer
```

The die is a [machine head](Machine_Heads.md): draw it at the Blueprint Table and put it together in a crafting grid.

## Setting it up

The drawer sits **directly on a shaft line**. Connect it from any side; no [Crank Linkage](Crank_Linkage.md) is needed. The faster the shaft turns, the faster it draws.

- **Right-click with a Wire Die** to seat it; the die it replaces comes back.
- **Right-click with an item** to put a workpiece in (or swap it for what's there).
- **Right-click with an empty hand** to take the workpiece out, then the die.
- **Sneak-right-click with an empty hand** to switch between **slow** and **fast** draw.

## What it makes

| From | Becomes | Then |
| --- | --- | --- |
| Rod | Wire | Fine Wire |
| Plate | Case | |
| Rod | Welding Rod | |
| Solder ingot | Solder Wire | |
| Glass Rod | Fiber | |

The drawer needs a die to work. It keeps drawing after the wire is made: copper wire left in becomes **fine wire**. See [Metalworking](Metalworking.md).

Fiber is what the [Data Connector](Data_Connector.md#fiber) spends to join two [Optical Terminals](Optical_Terminal.md); the rod's glass sets how clear it is ([Materials](Materials.md#glass-fiber)). A welding rod and solder wire are [fasteners](Fasteners.md). Rods come from the [Rolling Mill](Rolling_Mill.md) or a [Rod Mold](Casting.md#molds). Copper wire goes into [cable](Copper_Cable.md), [electromagnets](Electromagnet.md), instruments. Cases are for [ammunition](Ammunition.md).

## Slow vs. fast

The die's ceiling is the most a draw can pull with. **Slow** takes about a third of it; **fast** takes all of it.

- **Slow** carries no risk of snapping and is enough for a soft metal like copper. A metal that needs more than a third of the die's ceiling, steel for one, **can't** be drawn on slow.
- **Fast** pulls with the die's full ceiling, enough for **steel** with a good die. But every draw that actually moves the metal has a **5%** chance of **snapping the wire**, and then the workpiece is **gone**. You'll hear it go.

A steel rod takes about 7 draws to become wire, so about one steel rod in three is lost along the way.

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
