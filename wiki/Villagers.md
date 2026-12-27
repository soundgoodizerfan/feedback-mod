# Villagers

Villagers and wandering traders deal at a **counter** screen. A villager posts daily **commissions** for finished tools, weapons, armor and dishes, sells its trade offers and buys goods from you. How you are known in the village moves the prices.

## What vanilla does

Right-clicking a villager opens a list of fixed trades: items for emeralds and emeralds for items. Trading raises the villager's level and unlocks more trades.

## What Feedback does

Right-click an employed adult villager, or a wandering trader, and a wooden counter screen opens. Children and villagers with neither offers nor commissions are left to vanilla behavior. The villager's trade level keeps vanilla's level names and bar, and rises through deliveries and trades.

A villager's counter has four tabs: **Orders**, **Goods**, **Sell** and **Standing**. A wandering trader has only Goods and Sell. The villager's reply appears in a two-line speech box.

While the screen is open the villager stops, faces you and waits, as in vanilla trading. Only one player can use a villager at a time.

## Orders

Each day a villager holds **2 plus its trade level** commissions. The orders are the same every time you open the screen that day and change the next day. Each order names a type of piece, what the villager wants of it (the materials of its parts for a tool, weapon or armor piece, qualities for a dish), and the base pay.

| Profession | Orders |
| --- | --- |
| Toolsmith | pickaxe, shovel, axe |
| Weaponsmith | blade, axe, butcher's cleaver axe, hammer |
| Armorer | helmet, boots, leggings, chestplate, shield |
| Fletcher | bow, crossbow |
| Farmer | hoe, sickle; bowl or plate, skewer, wrap, pie |
| Butcher | butcher's cleaver axe; bowl or plate, skewer, wrap, pie |
| Fisherman | bowl or plate, skewer, wrap, pie |
| Shepherd | bowl or plate, skewer, wrap, pie |
| Mason | pickaxe, shovel |

Higher-level villagers order more kinds of piece and pay more.

A tool order names a head: an "Axe" order takes any hafted tool with an axe head, and "Butcher's Cleaver Axe" asks for an axe head in the butcher's cleaver shape. A tool is accepted when one of its heads that is not spent is the asked head.

### Reading an order

A tool, weapon or armor order lists the parts it cares about, one line each: "Head: bronze" asks for that material, "Head: any metal" asks for any material of that kind. A novice asks about one part and only soft materials such as copper, tin, wood or bronze; a villager asks about more parts and harder materials (iron, then steel, then gems and netherite) as it rises. Name the right material and the part scores in full; a different material scores less than full, by how alike it is (same kind, similar hardness and density). A missed kind counts as a far miss, and so does a missing part. The villager's complaint names the part that is wrong.

A dish order's stated term reads "Noun: word", for example "Richness: at least rich". Next to it a four-cell bar shows where in the usual range the target sits; a hard requirement fills every cell it allows. Hover a term to see what the figure means. A term line wider than its box slides back and forth so the whole text can be read. One term is a hard requirement, shown as "at least" or "no more than" a word. Some wants are unstated; the complaint after a delivery reveals them.

### Hints

The **Hint** button on the Orders tab explains a selected dish order; tool orders state their materials outright and have no hint. Hints are free and stay until you press **Back** or pick another order.

- For a dish order, each stated term gets a line saying how to move it: more animal parts, delivering it hot, salted food, smoking, a sealed container and so on. Under it, a line reading "Try building with ..." names up to four foods to build the dish from: foods of the matching kind or cuisine for meat, seafood, plant, starch and cuisine terms, and the foods highest (or lowest, when the term wants low) in the figure for fat, fiber and moisture terms. A closing line points to tasting with the [Spoon](Hand_Tools.md#tasting).

### Delivering

1. Make the piece the order asks for. See [Tools and Weapons](Tools_and_Weapons.md) and [Armor](Armor.md).
2. Put it in the delivery slot and press **Deliver**. The delivery thumps the counter and coins fly up, more of them for a better grade.
3. The villager grades it as **Rejected**, **Poor**, **Fair**, **Good** or **Exceptional**, pays emeralds by grade, and names the one thing furthest off, for example "Not enough bite." or "Too much weight."

A villager judges each figure by how big the difference feels against the figure's size, so a small miss on a large figure goes unnoticed and the same miss on a small figure does not. A figure inside the wanted range costs nothing; past it, the miss is counted in differences the villager can notice. The grade follows the combined misses, and a few large ones weigh more than many small ones. A wanted range is wider for a novice and narrows as the villager rises. The villager names the worst miss only when it is large enough to notice.

Worn pieces are graded as worn. On a dish, missing the hard requirement costs a grade, and the shortfall counts against the closeness as well. An order can be delivered once a day, and then shows as done. A piece of the wrong type is refused and nothing happens.

A Rejected piece is handed back and the order stays open, but the villager thinks less of you.

### Repeat deliveries

Delivering the same type of piece in the same kind of material again and again pays less for about three days. Varying the type or the material keeps the pay up. Dishes follow the same rule: a similar dish (same main kind of food, same cuisine, same doneness) pays less for a few days.

### Dish orders

Farmers, butchers, fishermen and shepherds also order [dishes](Food.md#dishes). Bowl or plate orders appear at trade level 1, skewer at level 2, wrap at level 3 and pie at level 4.

A dish order states terms on some of: heartiness, richness, chew, moisture, doneness, char, saltiness, smokiness, freshness, warmth, and the share of meat, fish, greens and grain. Put the dish in the delivery slot and press **Deliver**. The dish is judged as it arrives, so rot, cooling and drying count. It is graded **Rejected** to **Exceptional**, paid in emeralds, and the villager names the single worst quality in an adjective, such as "burnt".

Each villager also has tastes of its own. The biome type it comes from (taiga, desert, plains, savanna, snow, swamp, jungle) leans it toward certain cuisines and foods. These tastes count for less than the stated terms and are unstated; the complaint after a delivery reveals them. The [Tasting Spoon](Hand_Tools.md#tasting) reads a dish before you deliver it.

## Standing

The Standing tab shows how the villager regards you. Good and Exceptional work raises it; Rejected work lowers it. It is vanilla's village reputation, so it also changes vanilla price effects such as discounts. The ranks are **Strangers**, **Known here**, **Trusted** and **Honored**. Jade shows the rank when you look at a villager. With [Minecraft Comes Alive Reborn](Mod_MCA.md#hearts-and-standing) installed, the tab also has a Personal panel for the villager's hearts, and a villager's hearts raise the standing it treats you at.

## Sell

The Sell tab lists the day's wants, then the [trade offers](#trade-offers-that-buy) that pay emeralds for your items. Each day a villager wants four to six things. They come from a pool every villager shares plus a pool for its profession. Each line has a price per item and a daily cap.

The shared pool:

| Item | Price (emeralds) |
| --- | --- |
| Any food | 1 |
| Totem of Undying | 12 |
| Golden Apple | 8 |
| Honey Bottle | 2 |

Professions add their own lines:

| Profession | Buys |
| --- | --- |
| Armorer | iron, tin and bronze ingots, lava bucket |
| Butcher | bone, rabbit hide, rabbit foot, leather |
| Cartographer | paper, compass, glass pane, spyglass |
| Cleric | rotten flesh, nether wart, gold nugget, glowstone dust, blaze powder, spider eye |
| Farmer | wheat, carrot, potato, beetroot, pumpkin, melon slice, sweet berries |
| Fisherman | cod, salmon, ink sac, kelp, pufferfish, nautilus shell |
| Fletcher | feather, arrow, tripwire hook, spectral arrow |
| Leatherworker | rabbit hide, scute, leather |
| Librarian | paper, book, ink sac, book and quill |
| Mason | calcite, tuff, terracotta, dripstone block, granite |
| Shepherd | black, gray and brown wool, mutton, red dye |
| Toolsmith | iron, tin and bronze ingots, diamond |
| Weaponsmith | iron and bronze ingots, bone, gunpowder |

To sell, put the items in the delivery slot, pick the line you want and press **Sell**. The villager pays emeralds per item up to the line's daily cap; items beyond the cap stay with you. A villager says so when it is not buying that item or has enough of it. Selling gives the villager a little experience toward its next level.

### Trade offers that buy

Offers that pay emeralds for your items, such as 20 wheat for 1 emerald, are listed below the wants. They come from vanilla and other mods, for villagers and wandering traders. Each row shows the item with its count, the emeralds paid and the uses left.

Put the items in the slot, pick the line and press **Sell**. One press repeats the trade as many times as the stack and the uses left allow, and the remainder stays in the slot. A second cost, if the offer has one, is taken from your inventory. Rotten food is refused and food going off pays half.

The uses refill when the villager works at its job block, as in vanilla. The daily cap applies to the wants only. [Standing](#standing), demand, gossip and the Rapport perk move these prices as they do on [Goods](#goods).

## Goods

The Goods tab lists the offers you buy from: those vanilla and other mods give the villager's profession, and Feedback's lines added at each trade level. Offers that pay emeralds for your items are on the [Sell](#trade-offers-that-buy) tab. Each offer shows its result, one or two costs and the uses left. Select an offer and press **Buy**.

Offers follow vanilla's rules. Each offer has a limited number of uses that refill when the villager works at its job block. Trading earns the villager experience toward its next level, and a level-up adds that level's offers. Demand, [standing](#standing) and gossip move prices as in vanilla, and the Rapport perk cuts the first price.

A villager that belongs to a [guild](Villages.md#guilds) of a high enough tier also sells bronze ingots, steel ingots or diamonds.

The cleric sells one [Rite](Enchanting_Table.md#rites) at level 3 at a high price.

### Tool parts

The toolsmith, weaponsmith and armorer sell finished tool parts in a set material, ready to assemble. Wrought iron and copper parts are sold at the lower levels, bronze parts at level 3 and steel parts at level 4. The toolsmith also sells one finished [Hammer](Hammer.md) at level 1.

| Profession | Part | Material | Price (emeralds) | Level | Uses |
|---|---|---|---|---|---|
| Toolsmith | Hammer | as built | 5 | 1 | 1 |
| Toolsmith | Pickaxe Head | wrought iron | 4 | 1 | 2 |
| Toolsmith | Axe Head | wrought iron | 4 | 1 | 2 |
| Toolsmith | Shovel Head | copper | 3 | 1 | 2 |
| Toolsmith | Hoe Head | wrought iron | 4 | 2 | 2 |
| Toolsmith | Binding | copper | 2 | 2 | 4 |
| Toolsmith | Pickaxe Head | bronze | 6 | 3 | 2 |
| Toolsmith | Pickaxe Head | steel | 9 | 4 | 1 |
| Weaponsmith | Blade | wrought iron | 5 | 1 | 2 |
| Weaponsmith | Blade | copper | 3 | 1 | 2 |
| Weaponsmith | Sword Guard | wrought iron | 3 | 2 | 3 |
| Weaponsmith | Blade | bronze | 7 | 3 | 2 |
| Weaponsmith | Blade | steel | 10 | 4 | 1 |
| Armorer | Helmet Shell | wrought iron | 5 | 1 | 2 |
| Armorer | Chestplate Shell | wrought iron | 8 | 1 | 1 |
| Armorer | Leggings Shell | wrought iron | 7 | 2 | 1 |
| Armorer | Boots Shell | wrought iron | 4 | 2 | 2 |
| Armorer | Chestplate Shell | bronze | 10 | 3 | 1 |
| Armorer | Chestplate Shell | steel | 14 | 4 | 1 |

The list is sorted by profession, then level.

### Blueprints

Some professions sell a **blueprint** at a high price, one use per restock. A blueprint is a copyable design: open it at the [Blueprint Table](Blueprint_Table.md), change it and print it again. Guns and the crossbow can only be made from a blueprint. Blueprints for other types also turn up in [village chests](Villages.md#house-chests).

| Profession | Blueprint | Price (emeralds) | Level |
| --- | --- | --- | --- |
| Weaponsmith | single-shot gun | 12 | 2 |
| Weaponsmith | lever carbine | 20 | 3 |
| Weaponsmith | bolt rifle | 20 | 3 |
| Weaponsmith | self-loading pistol | 30 | 4 |
| Weaponsmith | automatic rifle | 50 | 5 |
| Fletcher | crossbow | 15 | 3 |
| Toolsmith | hammer | 6 | 2 |
| Farmer | sickle | 6 | 2 |
| Armorer | chestplate | 12 | 3 |

Farmers and butchers sell a [Recipe Card](Prep_Table.md#recipe-cards), one use per restock: a wrap card from a farmer (8 emeralds, trade level 3) and a skewer card from a butcher (6 emeralds, level 2). A card tells the kinds of food, the dish type and the cuisine of a dish; its tooltip lists them.

Six professions also sell **treatises**, one of each volume, at a high trade level; see [Treatise](Treatise.md#obtaining).

| Profession | Treatise | Price (emeralds) | Level |
| --- | --- | --- | --- |
| Weaponsmith | Weapons Treatise I: Blades and Heads | 32 | 4 |
| Weaponsmith | Weapons Treatise II: Firearms | 40 | 5 |
| Weaponsmith | Weapons Treatise III: Electric Guns | 48 | 5 |
| Toolsmith | Mechanical Treatise I: Engines, Flywheels and Dynamotors | 32 | 4 |
| Toolsmith | Mechanical Treatise II: Transmission | 40 | 5 |
| Cartographer | Aerospace Treatise I: Propellers | 40 | 5 |
| Cartographer | Aerospace Treatise II: Thrusters | 40 | 5 |
| Librarian | Robotics Treatise I: Suit Modules | 40 | 5 |
| Cleric | Chemical Treatise I: Pressure Vessels | 32 | 4 |
| Cleric | Chemical Treatise II: Heat and Compression | 40 | 5 |
| Mason | Materials Treatise I: Machine-Shop Consumables | 32 | 4 |

Blueprints for tools and armor carry the type's default design. Gun blueprints carry that gun's design.

### Wandering trader

The wandering trader carries a few random offers from vanilla's pool plus a few from Feedback's wide pool: faraway vanilla goods, steel, tin and bronze ingots, steel heads and binding, treatises, gems and redstone, rare-material pickaxe and axe heads (titanium, tungsten carbide, cobalt), crossbow, self-loading pistol and bolt rifle blueprints, netherite scrap, ancient debris, an echo shard, a heart of the sea and the six reference instruments of the [Standards stall](#standards-stall). On market day it sets up at a [Market Cross](Villages.md#market-cross). When the village honors you, a second trader there sells every good of the region, with the biome's own goods such as cactus in a desert or slime balls in a swamp.

### Standards stall

The cartographer sells calibrated reference instruments at level 4: calipers, thermometer, balance scale, pressure gauge, hydrometer and survey meter. A reference instrument reads exact figures and is marked "(reference standard)". It costs 24 to 28 emeralds. See [Instruments](Instruments.md).

## Beyond the screen

- A villager also buys from a stocked [Counter](Counter.md) and delivers at the [Ledger Board](Ledger_Board.md), which lists every open order nearby and posts contracts.
- Villagers of one profession working close together form a [guild](Villages.md#guilds).
- Buy lines pay differently by the village's biome type: snow and taiga villages pay more for food, wool and coal, desert villages less. Food pays by freshness: fresh in full, going off half, rotten refused.
- Villagers who are farmers plant and harvest the mod's [crops](Crops.md). Generated villages can contain [stalls, a plaza and guild halls](Villages.md#stalls-and-plazas).

## See also

- The emerald has an info page in JEI about commissions, and JEI has a Villager trade tab listing what each profession sells (blueprint lines read "Blueprint: " and the design's name) and what they buy.
