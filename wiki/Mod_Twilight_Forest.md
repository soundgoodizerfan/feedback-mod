# The Twilight Forest Compatibility

**Optional.** With The Twilight Forest installed, its metals, hides, woods and foods are materials, its gear becomes modular gear, and its heat sources and cold work by [heat](Heat.md).

## Materials

| Material | Kind | Hardness | Toughness | Yield strength | Density | Melts or chars at (Tu) |
|---|---|---|---|---|---|---|
| **Knightmetal** | metal | 20 | 60 | 20 | 8.2 | melts at 1450 |
| **Fiery Metal** | metal | 40 | 40 | 30 | 7.6 | melts at 2400 |
| **Ironwood** | composite | 9 | 40 | 10 | 4.0 | chars at 350 |
| **Steeleaf** | composite | 14 | 8 | 14 | 3.0 | chars at 300 |
| **Naga Scale** | organic | 12 | 10 | 6 | 1.9 |  |
| **Arctic Fur** | organic | 0.5 | 6 | 1.5 | 0.3 |  |
| **Alpha Yeti Fur** | organic | 0.5 | 15 | 1.5 | 0.3 |  |
| **Carminite** | crystal | 18 | 1.5 | 2 | 3.0 | melts at 1000 |
| **Darkwood** | wood | 5 | 4.8 | 3.2 | 0.95 |  |
| **Towerwood** | wood | 6.5 | 5.5 | 4 | 1.0 |  |

- The mod's ingots, blocks, furs, scales, gems, logs and planks of these materials count as them in every process.
- Knightmetal is magnetic. It can also be alloyed in a [Crucible](Crucible.md) from 68 to 76% steel, 12 to 16% chromium, 8 to 12% tungsten and 2 to 4% nickel.
- Fiery Metal and Naga Scale are fireproof. Fiery Metal and Carminite give off light, and Carminite is a gemstone.
- Raw Ironwood bonds into an ingot at **350 Tu**.
- A Raven Feather counts as a feather, Tanned Leather and Treated Leather count as leather, and the iron, copper and gold oreberries count as nuggets of their metal.
- Tannin works in [leather tanning](Reactor.md#the-reactions) as the tanning barks do.
- Their stones, mazestone, castle brick, underbrick, deadrock, nagastone and giant cobblestone among them, count as stone.
- Raspberry, blueberry, blackberry and maloberry bushes grow in cold weather, like [sweet berries](Crops.md).

The [rules for materials from other mods](Mod_Compats.md#materials-from-other-mods) apply.

### Fiery Metal

A **Fiery Ingot** is made from a vial of fiery blood or fiery tears and a cast iron ingot in a heated vessel, at **900 Tu** or more (best at 1050 Tu). It cannot be crafted by hand, and iron tools and armor cannot be turned into fiery ones. Fiery gear is made from the ingots.

## Gear

These convert on the spot into the modular item of the same kind and material, like [old vanilla tools](Tools_and_Weapons.md#old-vanilla-tools):

| Material | Converted gear |
|---|---|
| Ironwood, Steeleaf | armor, sword, pickaxe, axe, shovel, hoe |
| Knightmetal | armor, sword, pickaxe, axe, shield |
| Fiery Metal | armor, sword, pickaxe |
| Naga Scale | chestplate, leggings |
| Arctic Fur, Alpha Yeti Fur | armor |

Enchantments on converted gear become [attunements](Enchanting_Table.md), as vanilla enchantments do. Fire React is **Heat** on an armor plate, and Chill Aura is its mirror side, **Cold**.

A part made of these materials gives the whole item its [perk](Material_Perks.md):

| Material | Perks |
|---|---|
| Knightmetal | **Knightslayer** |
| Fiery Metal | **Fire aspect**, **Searing** |
| Arctic Fur | **Snow Tread** |
| Alpha Yeti Fur | **Chill**, **Snow Tread** |

- **Knightslayer:** a blow does up to 2 more damage to a target in armor, more the more armor it wears. An axe does 2 more damage to a target with no armor.
- **Searing:** what the tool digs comes out at **1100 Tu** ([below](#heat-and-cold)).
- **Snow Tread:** boots walk on powder snow.

## Relic parts

Thirteen [relic](Relics.md) parts carry the abilities of Twilight Forest gear. A found piece converts to a modular item with its relic part.

The Giant Sword blade and Giant Pickaxe head are made at a [Crafting Table](Crafting_Table.md):

- **Giant Sword** blade: two giant cobblestone above a giant log, in a column.
- **Giant Pickaxe** head: three giant cobblestone across the top, with two giant logs in a column below the middle one.

The rest are made at the [Engineering Table](Engineering_Table.md) and need a hammer and a file in the hand tool slots.

- **Ice Sword** blade: blue ice at the top, blue ice on each side of an ice bomb in the middle row, and a steel rod at the bottom.
- **Glass Sword** blade: colorless glass blocks at the top and on each side of a diamond in the middle row, and a steel rod at the bottom.
- **Mazebreaker** pickaxe head: a knightmetal ingot between two diamonds, with mazestone below the ingot.
- **Gold Minotaur Axe** head: a goat horn and a steel rod in the middle column, between two columns of two gold ingots.
- **Diamond Minotaur Axe** head: the same, with diamonds for the gold ingots.
- **Phantom Helmet** plate: an echo shard above a phantom membrane in the middle column, between two columns of two knightmetal plates.
- **Phantom Chestplate** plate: the same as the helmet, with a third row of three knightmetal plates.
- **Ice Bow** limbs: wood sticks filling the left and right columns and the top middle, an ice bomb in the center and arctic fur at the bottom middle.
- **Ender Bow** limbs: wood sticks in the left and right columns of two rows, with an ender pearl above leather between them.
- **Seeker Bow** limbs: as the Ender Bow, with an eye of ender for the pearl.
- **Triple Bow** limbs: as the Ice Bow, with a knightmetal ring in the center and leather at the bottom middle.

| Relic | Perks |
|---|---|
| Ice Sword | **Chill** (level 3) |
| Glass Sword | **Shatter** |
| Giant Sword | **Long Reach** |
| Giant Pickaxe | **Long Reach**, **Giant Dig** |
| Mazebreaker | **Mazebreak** |
| Gold and Diamond Minotaur Axe | **Gore** |
| Phantom Helmet and Chestplate | **Gravebound** |
| Ice Bow | **Frost Shot** |
| Ender Bow | **Swap Shot** |
| Seeker Bow | **Seeking** |
| Triple Bow | **Volley** |

- **Shatter:** one blow does 36 more damage and uses up the blade's durability.
- **Long Reach:** blocks and creatures can be hit from 2.5 blocks farther.
- **Giant Dig:** breaks a 4x4x4 cube of one block at a time.
- **Mazebreak:** digs mazestone and castle brick 16 times as fast, without the extra wear they put on other tools.
- **Gore:** a blow landed while sprinting does 7 more damage.
- **Gravebound:** the piece stays with you through death.
- **Frost Shot:** arrows freeze what they hit.
- **Swap Shot:** you and the creature the arrow hits trade places.
- **Seeking:** arrows bend toward a creature ahead of them, a hostile one first. They do not seek your [allies](Combat.md#allies).
- **Volley:** the bow looses three arrows at once, and each does damage.

## Heat and cold

- A **fiery pickaxe**, or a tool with **Searing**, puts **1100 Tu** on what it digs. A drop that cooks or smelts into an item at that heat comes out as the product, and one whose [process](Heat.md#processes) is ruined by that heat comes out [ruined](Heat.md#failed-batches). Other drops keep their form.
- A **fire jet** is a **1200 Tu** fire facing up while it flames. It heats a vessel, a pot or loose items above it, and is cold between bursts.
- A **cinder furnace** burns at its fuel's [temperature](Heat.md#fire-temperature), rising toward it and cooling when the fuel runs out. Each cinder log beside it adds **25 Tu**. It smelts what that heat can smelt, and logs give no extra speed or output. It also heats Feedback blocks as a fire.
- A **drying rack** dries faster in warm air or over a fire, up to 65 Tu, and slower in cold air. Rain stops it, and rotten food does not dry. The time shown in recipe viewers is for a mild room.
- An **ice bomb** draws heat out of the machines, vessels and dropped items around where it lands.
- **Ominous fire** gives no heat.

## Foods

These keep, spoil and feed by the [Food](Food.md) rules. **Carries** lists the compounds a food gives when eaten, and **Perks** are [food perks](Food.md#food-perks).

| Food | Carries | Perks | Hazard |
| --- | --- | --- | --- |
| Venison | Protein | Bracing |  |
| Meef | Protein | Vigour, Fireproof |  |
| Hydra Chop | Protein | Regrowth |  |
| Raspberry, Blueberry, Blackberry, Maloberry | Sugar, Vitamins |  |  |
| Torchberries | Sugar, Luminous minerals | Luminous |  |
| Blightberry | Sugar, Vitamins | Blight Bloom |  |
| Duskberry | Sugar, Vitamins | Dusk Sight |  |
| Skyberry | Sugar, Vitamins | Sky Leap |  |
| Stingberry | Sugar, Vitamins | Sting Vigour |  |
| Maze Wafer, Shika Senbei | Sugar, Minerals |  |  |
| Experiment 115 | Sugar |  |  |
| Moss Soup | Minerals, Vitamins |  |  |
| Gelatinous Slime Drop | Sugar, Protein | Lightfoot |  |
| Gelatinous Maze Slime Drop | Sugar, Protein | Hardiness |  |

- The dark tower berries (Blightberry, Duskberry, Skyberry and Stingberry) keep their own stacking effects, and their perk acts in a dish.
- **Jerky** is its meat already dried: live germs are dead and any toxin stays. Monster Jerky and Fugu Jerky are toxic.
- **Meef Stroganoff** is a [dish](Food.md#dishes) of cooked meef, brown mushroom and butter in a wooden bowl.
- **Maze Wafer** is baked from dough and sugar, and **Shika Senbei** from rice and chaff, at 150 to 230 Tu (best at 190 Tu). Each bake gives two. At 270 Tu they burn to charcoal.

## Machines

- The Tree of Time gives Feedback machines no extra speed.
- The uncrafting table does not take apart Feedback machines, tools, armor or parts. Ingots, plates and other material forms can be uncrafted.
- The antibuilder, the carminite reactor and the block and chain break Feedback machines as they break other blocks.

## Creatures, damage and air

Twilight Forest creatures count as the body types that suit them, as vanilla mobs do. This sets their body heat in a [thermal view](Exosuit.md#thermal-view) and whether they breathe.

Its spells count as magic, so the [deflector bracer shell](Accessories.md#deflector-shell) turns them, and its thrown axes, pickaxes, blocks, ice, snowballs and books can be parried. Armor whose plate material is [null](Materials.md#null-materials) for an [attunement element](Enchanting_Table.md#elements-and-capacity) takes 7.5% off Twilight Forest damage of that element or its mirror side, and a full set at most 30% (see [Elemental protection](Armor.md#elemental-protection)).

| Damage | Twilight Forest damage |
|---|---|
| Ember | hydra fire and mortars, fiery, fire jet, scorched |
| Stasis | chilling breath, frozen |
| Loam | leaf brain |
| Moros | life drain, haunt, ominous fire |

The Twilight Forest's air thins with height above Y 0.

## What keeps its own rules

Travellers' Gear, the block and chain, the scepters, charms, trophies and boss locks work as the Twilight Forest has them. The Destruction and Renewal enchantments stay on the block and chain and the scepters.
