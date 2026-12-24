# Thermal Sourcelink

A block that turns [heat](Heat.md) into [Ars Nouveau](Mod_Ars_Nouveau.md) Source through a crystal, and sends it to Source Jars nearby.

## Crafting

Made at the [Engineering Table](Engineering_Table.md) with a screwdriver and three machine bolts, from three Copper Plate, four Sourcestone, a Manipulation Essence and a glass block. The recipe exists only with Ars Nouveau installed. It is mined with a pickaxe.

## Using it

Right-click it with a crystal to set the crystal in, and with an empty hand to take it out. Any material that passes mana and has a service temperature works, such as a **Source Gem**. A material with more mana flow gives more Source.

Its hitbox is lower than a full block. The frame is slim and open, and the crystal shows inside it as the block texture of its own material. A cracked crystal shows cracks.

Heat it as you would a vessel, with [any heat source](Heat.md#heat-sources-have-a-facing). The crystal glows orange while it makes Source.

## Output

Source comes from the heat that leaves through faces touching no other sourcelink.

- A hotter sourcelink in cooler surroundings makes more. Hot surroundings lower the output.
- Water or ice against its faces raises the output.
- Each block that a heat source reaches raises the limit by about **2 Source a second**, half of what a [Source Hearth](Source_Hearth.md) burns.

Touching sourcelinks are one body, up to **64** blocks, under the [joined block](Joined_Blocks.md) rules. Each block holds its own crystal, and a block without one lowers the output of the body. A flat slab has more open faces per block than a compact cube and makes more.

## Cracking

A crystal in a sourcelink hotter than the crystal's service temperature cracks slowly. A Source Gem bears **1000 Tu**. The cracked crystal gives less Source the longer it stays too hot, down to none after about 4 minutes.

**A cracked crystal is lost when you take it out or break the block.** A whole crystal comes back.
