# Overview: Botania Integration

**Optional.** With Botania installed, a sensor reads mana pools, a flower turns mana into current, and its metals and armor exist. Botania has no official release for Minecraft 1.21.1.

## Blocks and instruments

- [Mana Gauge](Mana_Gauge.md): a sensor for a mana pool.
- [Amperellia](Amperellia.md): a flower that throws mana as sparks.
- [Spark Collector](Spark_Collector.md): offers the Amperellia's sparks as current.

## Exoflame

An **Exoflame** heats a [furnace](Furnaces.md), [Hearth](Hearth.md), [Crucible](Crucible.md) or [Skillet](Skillet.md) that holds something, as a mana flame of **900 Tu**. Each payment of the flower's mana burns for **200 ticks** (10 seconds). The block warms toward the flame's temperature as it does over any fire.

## Manatide Bellows and Rod of the Molten Core

- A **Manatide Bellows** facing a Feedback fire, such as a [Firebox](Firebox.md) or [furnace](Furnaces.md), blows [air](Powered_Bellows.md#what-air-does) into it as it squeezes, **10 mB** for a whole squeeze.
- The **Rod of the Molten Core** puts **1100 Tu** on the block it points at. The block changes if its item becomes another block at that heat, either as a [process](Heat.md#processes) product or as a [ruined batch](Heat.md#failed-batches).

## Materials and armor

Manasteel, Elementium, Terrasteel, Gaia, Mana Diamond, Dragonstone, Livingwood, Dreamwood, Livingrock, Mana Powder, Pixie Dust, Mana String and Manaweave count as materials. Botania's quartz gems count as Quartz, and its managlass and alfglass as Glass. Its manasteel and elementium tools and armor, and the terrasteel armor, convert to modular gear.

A modular armor piece with a manasteel, elementium or terrasteel plate belongs to that set, and four worn pieces of one set give its bonus:

- **Mana discount** on the helmet: a tenth for manasteel and elementium, a fifth for terrasteel, with the full set.
- **Elementium** pieces add to the chance of pixies.
- A full **terrasteel** set heals the wearer while food is below 18 and they are hurt; the helmet draws mana for it.
- A plate or lining of **Manaweave** counts as the manaweave set, with a mana discount of two fifths.

## Mana Enchanter

The Mana Enchanter works on a plain book only. The book it enchants turns into a [rite](Enchanting_Table.md#rites) of an attunement that names the enchantment. The mana cost is Botania's.

## Gaia spirit

A Gaia spirit set in a [Reactor](Reactor.md)'s bed is a seed catalyst. With terrasteel, a mana diamond and pixie dust in the hopper and the vessel at 1500 to 2000 Tu, it grows more spirit round itself. The seed wears with each batch; its tooltip says how worn it is. A worn seed is reactivated at heat by terrasteel melting over it, when terrasteel is in the hopper. With no seed the reaction does not run.

## Relic swords

The Terra Blade, Thundercaller and Starcaller convert to modular swords with a [relic](Relics.md) blade. Each blade is crafted like the Botania item it comes from:

- **Terra Blade** blade: two terrasteel ingots above a livingwood twig in a column.
- **Thundercaller** blade: an elementium ingot in the top right, a mana diamond in the center, an Ender Air Bottle in the middle left and bottom center, and a Terra Blade at the bottom left.
- **Starcaller** blade: the same, with a dragonstone in the center.

- **Beam** (Terra Blade): a full-strength swing sends the blow down the line of sight at the first other creature within 15 blocks, for 70% of the wielder's attack damage. It costs 100 mana each swing.
- **Stars** (Starcaller): a blow, or a swing at a block with a creature other than an [ally](Combat.md#allies) within 6 blocks of it, calls a star on the creature every 12 ticks for half the wielder's attack damage, double one time in four. It costs 20 mana each.
- **Arc** (Thundercaller): a blow jumps to creatures beside the target.

Beam and Stars take mana from the wielder's mana items; with none they do nothing. The weapon does not wear. Botania's relic damage counts as magic. The lexicon carries entries on the three blocks, the rites, the seed, the relic blades and the armor.

## Foods

These keep, spoil and feed by the [Food](Food.md) rules. **Carries** lists the compounds a food gives when eaten, and **Perks** are [food perks](Food.md#food-perks).

| Food | Carries | Perks | Hazard |
| --- | --- | --- | --- |
| Biscuit of Totality | Sugar, Minerals |  |  |

It keeps for a very long time.
