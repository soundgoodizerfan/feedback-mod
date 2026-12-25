# Woodworking Table

The part-making bench for wood and other organic stock.

## Crafting

```recipe
feedback:woodworking_table
```

## What it does

Its tool slot takes an **axe**, a **saw** or a **knife** (any axe, vanilla or modular, a [Sawblade](Sawblade.md) or a [Hand Knife](Hand_Tools.md); each act costs it a point).

The screen is the [Smithing Table](Smithing_Table.md)'s: a center slot, a **fan** of nodes around the stock in it, and a column of slots on the right. Stock in the center works like this:

- **Stock** in the center: the fan shows every shape that stock can become and your [treatises](Treatise.md#using-it) allow, as icons (typing opens a [filter](Smithing_Table.md)). Shapes the pile is too small for are faint. Hover one for a ghost of the part by the result slot and a few bars (hardness, toughness, weight); click it to make it. A part takes only the stock it needs and the rest comes back as smaller items: a block that makes a one-ingot part gives the part and eight more ingots (ingots, for stone). **Break down** turns a big piece (a block) into ingot-sized pieces without making anything.

What the stock offers here:

- **Shapes:** parts from organic stock: wood, nether wood, bamboo, bone, leather, wool and fiber. Tool heads, wooden hammer heads and blades, armor pieces, shield faces and guards all come from it. A part with measurable axes (a haft, say) is made in a [work session](#work-sessions); any other shape comes out as soon as you click it. The fan shows only what that stock can make: fabric offers only bindings and glove bases. Every wooden part can be made from one plank; a log or a plank counts as one ingot of stock. A stick makes a Wooden Skewer with an axe in the slot ([Prep Table](Prep_Table.md#making-the-containers)).
- **Saw:** a second folder tab above the panel. Put planks or a log in the center; the cuts appear in the fan, and the shapes stay on the **Parts** tab. It needs a saw in the tool slot, and the blade's kerf falls as **wood shavings**: about 2 per log with the default blade, more from a thicker blade (the sawblade has a thickness setting at the part bench). It makes what a crafting grid makes from planks and sticks alone: stairs, slabs, doors, trapdoors, fences, signs, boats, chests, bowls, sticks and the like (a stick counts as half a plank). **A log counts as four planks** for every one of these, so a log makes a door straight away (two logs for a chest, with the spare planks handed back). With an axe in the slot a log can be **stripped** (one log, one stripped log); with a saw it can also be sawn into four planks.
- **Knife:** put a piece of leather in the center and a knife in the tool slot. A **Leather Strip** node appears in the fan and on the Saw tab; one piece of leather gives 3 strips. Straps, bottle loops, bandoliers and other cord slots take strips.

The Saw tab reads the recipe book, so a modded recipe made of planks and sticks joins the list. Recipes that need any other ingredient are left out.

## Work sessions

Click a shape with measurable axes and a set-up row appears: **Piece**, which axis lies along the grain (the axis laid along it takes less of the noise), optional, preselected. It works as in the [Smithing Table's sessions](Smithing_Table.md#work-sessions), with **Start** and **Auto**. What is played depends on the tool in the slot.

- **Axe: swing.** Ghost cut lines lie across a board. Move the cursor along it to aim, **hold left click** to charge a swing and **let go** to swing. The higher the charge, the more the marker showing where the swing lands shakes. A tick on the charge gauge marks what the wood wants (harder wood wants more); a swing lighter than that does not cut through. Each swing is graded by its distance from its line.
- **Saw: drag.** Hold on the piece and draw it along a rail through the blade as steadily as you can. The grade comes from staying near the line, an even pace and getting all the way through.

**Auto** gives a sloppy fixed grade after a few seconds of animation, longer for a bigger stack. Play changes quality: a better session leaves the part's as-built dimensions nearer what you aimed. **Esc** hands the stock back. The tool wears as with any other act.

Plain cuts on the Saw tab, and parts with no measurable axes, stay one click.

A [Recipe Data Stick](Data_Stick.md) in the off hand records a cut made on the Saw tab, for a [Power Cutter](Power_Cutter.md) to repeat.

Metal parts are made at the [Smithing Table](Smithing_Table.md); stone, ceramic, glass and crystal at the [Stonecutter](Stonecutter.md). Parts are put together at the [Crafting Table](Crafting_Table.md) or the [Engineering Table](Engineering_Table.md). The pointer over the work area is the axe or saw.
