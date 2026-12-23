# Stonecutter

A vanilla block that keeps its stone cuts and is also a part-making bench.

## What vanilla does

It cuts one stone block into stairs, slabs, walls and the like: one input, pick the result.

## Crafting

```recipe
feedback:stonecutter
```

The tooltip reads "Also cuts wood!".

## What Feedback does

The stonecutter is the [Woodworking Table](Woodworking_Table.md) upgraded: everything that table makes, it makes, plus stone. Its saw slot takes a [Sawblade](Sawblade.md). Every act here (shaping a part, breaking stock down, a cut) wears the sawblade, and with the slot empty the status line reads "Put a sawblade in the saw slot." Mine it with a pickaxe: without one it drops nothing.

The screen is the [Smithing Table](Smithing_Table.md)'s: a center slot, a **fan** of nodes around the stock in it, and a column of slots on the right. Stock in the center works like this:

- **Stock** in the center: the fan shows every shape that stock can become and your [treatises](Treatise.md#using-it) allow, as icons (typing opens a [filter](Smithing_Table.md)). Shapes the pile is too small for are faint. Hover one for a ghost of the part by the result slot and a few bars (hardness, toughness, weight); click it to make it. A part takes only the stock it needs and the rest comes back as smaller items: a block that makes a one-ingot part gives the part and eight more ingots (ingots, for stone). **Break down** turns a big piece (a block) into ingot-sized pieces without making anything.

The pointer over the work area is the sawblade's saw. A second folder tab, **Cut**, shows the cuts for what is in the center, one input consumed per result; the **Parts** tab shows the shapes. For a stone block the Cut tab lists the vanilla stonecutting results. Shapes are made from any cold stock (stone, ceramic, glass, crystal, and also wood, bone, leather, wool and fiber). The bench makes the Ceramic Bowl and Ceramic Plate from bricks, nether bricks, clay balls or shards, and a Wooden Skewer from a blaze or breeze rod (see [Prep Table](Prep_Table.md#making-the-containers)). A stone block is nine ingots' worth of stock: **Break down** gives nine stone ingots, and a part made straight from a block hands the spare back as stone ingots.

### Work sessions

A stone part with measurable axes (a stone head) is made in a drag session with the saw: set-up row, **Start** and **Auto** as in the [Smithing Table's sessions](Smithing_Table.md#work-sessions). Hold on the piece and draw it along a rail through the blade as steadily as you can. The grade comes from staying near the line (harder stone forgives a narrower line), an even pace and getting all the way through. **Auto** gives a sloppy fixed grade after a few seconds of animation. A better session leaves the part's dimensions nearer what you aimed. **Esc** hands the stock back. Cuts on the Cut tab and parts with no measurable axes stay one click.

### Wood

Put a plank or a log in the center and the Cut tab lists the same wood cuts as the [Woodworking Table](Woodworking_Table.md#what-it-does)'s Saw tab: stairs, slabs, doors, trapdoors, fences, signs, boats, chests, bowls, sticks, a log sawn into planks, a log stripped. A log counts as four planks. The sawblade does the work and each cut wears it.

Make a cut with a [Recipe Data Stick](Data_Stick.md) in your off hand and the stick records it, for a [Power Cutter](Power_Cutter.md) to repeat.

The benches each take their own tool: an axe for wood, a hammer for metal, a saw or an axe at the stonecutter.

Metal parts are made at the [Smithing Table](Smithing_Table.md); parts are put together at the [Crafting Table](Crafting_Table.md) or the [Engineering Table](Engineering_Table.md).
