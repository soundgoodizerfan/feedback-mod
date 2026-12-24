# Resonant Sourcelink

A block that turns [shaft power](Rotation.md) into [Ars Nouveau](Mod_Ars_Nouveau.md) Source through a crystal, and sends it to Source Jars nearby.

## Crafting

Made at the [Engineering Table](Engineering_Table.md) with a screwdriver and three machine bolts, from two Copper Plate, four Sourcestone, two Shafts and an Air Essence. The recipe exists only with Ars Nouveau installed. It is mined with a pickaxe.

## Using it

Right-click it with a crystal to set the crystal in, and with an empty hand to take it out. Any material that passes mana and has a service temperature works, such as a **Source Gem**. A material with more mana flow gives more Source.

Drive it with a [shaft](Shaft.md) from above or below. The frame is slim and open, and the crystal shows inside it as the block texture of its own material. A cracked crystal shows cracks. The crystal glows pale violet while it makes Source, and it turns with the shaft network.

## Ringing speed

Each crystal rings at its own speed: **10 RPM × √(hardness ÷ density)**. A Source Gem rings at about **64 RPM**.

| Shaft speed | Result |
|---|---|
| Half the ringing speed or less | no Source |
| The ringing speed | most Source, up to **2 a second** |
| One and a half times the ringing speed | no Source |
| Faster than that | no Source, and the crystal cracks |

A [Source Hearth](Source_Hearth.md) burns 4 Source a second.

## Load

With a crystal set in, the block puts a load on the shaft network of **4096 ÷ ringing RPM** in Su: **64 Su** for a Source Gem. A Source Hearth raising steam to drive it burns more Source than the sourcelink makes.

## Cracking

A crystal driven faster than one and a half times its ringing speed cracks slowly. The cracked crystal gives less Source the longer it is overdriven, down to none after about 4 minutes.

**A cracked crystal is lost when you take it out or break the block.** A whole crystal comes back.
