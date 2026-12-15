# Swage Block

A block that sits in the die slot of a [Smithing Table](Smithing_Table.md) or [Anvil](Anvil.md) and lets you hammer an ingot into a rod by hand. Each metal has its own, named for it (for example *Iron Swage Block*). Each vanilla wood has a wooden one (for example *Oak Swage Block*).

## Crafting

A wooden Swage Block is crafted from two slabs over two planks of the same wood. Oak, birch, spruce, jungle, acacia, dark oak, cherry and mangrove each have one.

```recipe
feedback:oak_swage_block
feedback:birch_swage_block
feedback:spruce_swage_block
feedback:jungle_swage_block
feedback:acacia_swage_block
feedback:dark_oak_swage_block
feedback:cherry_swage_block
feedback:mangrove_swage_block
```

A metal Swage Block is cast. Any Swage Block works as a pattern at a [Casting Table](Casting_Table.md). Press one into a Clay Blank and the Pressed Mold casts a Swage Block of any metal you pour into it. Pour metal over a Swage Block on the table and the result is a Metal Mold of that shape ([Casting](Casting.md#molds)). A wooden block is the first pattern for either route.

## Using it

Put the swage block in the **Die** slot, left of the hammer slot. With a [Hammer](Hammer.md) in the hammer slot and an ingot in the center, the fan's **Hammer out** node becomes **Swage Rod**. Click it and play the same [work session](Smithing_Table.md#work-sessions) as for a plate: set-up, the hot-metal pull, charged blows or **Auto**. Swaging an ingot into a rod takes more work than rolling one in the [Rolling Mill](Rolling_Mill.md#using-it).

With the die slot empty, **Hammer out** works on the flat anvil face as usual.

## How it works

- The die must be at least as hard as the stock. A softer block refuses with *The die is too soft for this metal*. A wooden block is too soft for any metal, so it serves only as a casting pattern.
- Each session wears the die by one point, shown on its durability bar. A worn-out die refuses with *The die is worn out*.
- The metal's own rules for the hammer and for heat apply as at any other bench ([Smithing Table](Smithing_Table.md#what-feedback-does)).

See also [Metalworking](Metalworking.md#the-other-shaping-machines) for the other routes to a rod, the [Draw Plate](Draw_Plate.md), the die that draws a rod into wire, and the [Shaping Dies](Shaping_Dies.md) for small parts.
