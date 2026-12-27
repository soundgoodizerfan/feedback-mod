# Aether Compatibility

**Optional.** With the Aether installed, three materials exist:

| Material | Kind | Hardness | Toughness | Yield strength | Density | Melts at (Tu) |
|---|---|---|---|---|---|---|
| **Zanite** | gem | 200 | 3 | 10 | 3.95 | 2050 |
| **Ambrosium** | crystal | 30 | 2 | 3 | 2.1 | 420 |
| **Gravitite** | metal | 12 | 40 | 6 | 6.2 | 980 |

- Zanite and Ambrosium are transparent crystals; Zanite is a gemstone.
- Gravitite is **diamagnetic**: it floats over an [Electromagnet](Electromagnet.md).
- The Aether's own ores, blocks, gems and shards count as these materials in every process.
- Zanite and Gravitite tools and armor (swords, pickaxes, axes, shovels, hoes, helmets, chestplates, leggings and boots) are converted on the spot into the modular item of that kind in that material, like vanilla tools (see [Old vanilla tools](Tools_and_Weapons.md#old-vanilla-tools)). A Zanite tool is a Zanite crystal set in an electrum body; a Gravitite tool is plain Gravitite.
- The Holy, Flaming, Lightning and Candy Cane swords convert to a modular sword with the matching [relic](Relics.md) blade.
- The Aether slows tools that are not its own when they dig its blocks. A modular tool whose digging head is made of an Aether material (Zanite, Gravitite, Ambrosium or a relic blade material) digs them at full speed; heads of other materials, such as iron, are slowed.
- The Aether has its own air and warmth: the air is thinner than the Overworld's and thins further with height, and the room temperature is cool at **8 Tu**.

The [rules for materials from other mods](Mod_Compats.md#materials-from-other-mods) apply.

## Freezer, Incubator and icestone

- The **Freezer** burns icestone to chill toward a real cold. It freezes nothing until it has chilled down, and stays cold for a while after the icestone runs out. Feedback machines read it as a cold source.
- The **Incubator** warms to brooding heat while its torch is lit. Eggs make no progress until it is warm, and it cools slowly once the torch is out. Feedback machines read it as a heat source.
- An **icestone** block is a permanent cold source.

The Altar works as the Aether has it.

## Attunement capacities

What a part of each holds of the seven [attunement elements](Enchanting_Table.md#elements-and-capacity), written side / mirror side.

| Material | Ember | Brine | Loam | Zephyr | Fulgur | Anima | Moros |
|---|---|---|---|---|---|---|---|
| Zanite | 17/35 | 25/25 | 48/6 | 33/19 | 25/25 | 25/25 | 19/33 |
| Ambrosium | 40/13 | 25/25 | 26/24 | 33/19 | 25/25 | 48/6 | 19/33 |
| Gravitite | 23/27 | 25/25 | 23/28 | 48/6 | 40/13 | 25/25 | 19/33 |

## Foods

These keep, spoil and feed by the [Food](Food.md) rules. **Carries** lists the compounds a food gives when eaten, and **Perks** are [food perks](Food.md#food-perks).

| Food | Carries | Perks | Hazard |
| --- | --- | --- | --- |
| Blue Berry | Sugar, Vitamins |  |  |
| Enchanted Berry | Sugar, Vitamins |  |  |
| White Apple | Minerals | Antitoxin |  |
| Blue and Golden Gummy Swet | Sugar, Protein |  |  |
| Candy Cane | Sugar, Volatile oils |  |  |
| Gingerbread Man | Sugar, Volatile oils |  |  |
| Healing Stone | Minerals | Regrowth |  |

The Gummy Swets, Candy Cane and Healing Stone keep for a very long time.

## Elemental protection

Armor whose plate material is [null](Materials.md#null-materials) for an [attunement element](Enchanting_Table.md#elements-and-capacity) takes 7.5% off Aether damage of that element or its mirror side, and a full set at most 30% (see [Elemental protection](Armor.md#elemental-protection)). Aether magic damage counts as magic, so the [deflector bracer shell](Accessories.md#deflector-shell) turns it.

| Damage | Aether damage |
|---|---|
| Ember | fire crystals, incineration |
| Stasis | ice crystals |
| Zephyr | cloud crystals |
| Fulgur | thunder crystals |
