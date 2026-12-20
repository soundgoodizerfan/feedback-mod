# Casting Table

A table that holds one thing and works it by hand: it presses a [Clay Blank](Casting.md#clay-blank) into a mold, forms a metal mold round a pattern, and takes a pour into a mold like a [Casting Basin](Casting.md#casting-basin).

## Crafting

```recipe
feedback:casting_table
```

Breaking it drops the table.

## Using it

- **Right-click with a Clay Blank, a mold, or any pattern** to set it on the table. The table holds one thing.
- **Right-click a Clay Blank on the table with a pattern** to press it. A pattern is any part (a pickaxe head, a blade, a tube, any modular part) or any form of a material (ingot, rod, bullet, ball, glass pane, dust and the rest). The blank becomes a **Pressed Mold** of that shape and the pattern stays in your hand.
- **Pour metal over a pattern on the table** and the pattern is spent: the metal sets round it and the result is a **Metal Mold** of the same shape. It costs the pattern's volume of metal, and any metal with an ingot form works.
- **Pour into a mold on the table** from a [Smeltery Faucet](Smeltery.md#faucet) against a [Smeltery Drain](Smeltery.md#drain) pouring into the cell below, from a vessel directly above, or by right-clicking with a full Copper Bucket. The table takes the pour as the basin does.
- **Right-click with an empty hand** to turn out a set cast. A clay mold breaks as it does; a metal mold stays on the table.
- **Sneak and right-click with an empty hand** to take whatever is on the table, even a molten mold.
- **Right-click with a Water Bucket** to cool a hot mold to room temperature at once.

A mold on the table cools as an item does ([Heat](Heat.md)) and glows while it is molten.

## What you see

The table is a [Smeltery Brick](Smeltery.md) bench on four cobblestone legs with a shallow recess in its top; its hitbox is the slab and the legs. The blank, pattern or mold sits in the recess and is drawn there. A mold's melt is drawn at its fill level, glowing by its heat and dulling as it cools, and the cast piece is drawn once it has set. [Jade](Mod_Jade.md) names what the mold and its melt hold, as blocks, ingots and nuggets, and whether it is molten, setting or set.

## How the molds work

[Casting and Alloys](Casting.md#molds) covers what a mold makes, how much melt it takes and when a metal mold survives a pour. A wooden part pressed gives a mold for the same part in any metal. A pattern of dust makes an [Atomizing Mold](Casting.md#atomizing-mold).
