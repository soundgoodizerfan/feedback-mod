# Minecraft Comes Alive Reborn Compatibility and Integration

**Optional.** With Minecraft Comes Alive Reborn (MCA) installed, its villagers use Feedback's [village economy](Villagers.md), its buildings recognize Feedback's blocks, and its rose gold is a material. With Townstead on top, see [Townstead](Mod_Townstead.md).

## Rose Gold

Rose Gold is an alloy of 75% [gold](Gold.md) and 25% copper. A mixture holds as rose gold with 70 to 80% gold and 20 to 30% copper. It melts at **900 Tu** into Molten Rose Gold.

MCA's rose gold dust, ingot and block count as Rose Gold in every process. Feedback adds the other [forms](Metals.md#forms) of a metal, such as plates and rods. The [rules for materials from other mods](Mod_Compats.md#materials-from-other-mods) apply.

## Heat

MCA's smelting and blasting recipes run as heat rows in Feedback's vessels (see [Furnaces](Furnaces.md) and [Crucible](Crucible.md)):

- Rose gold dust melts at 900 Tu, the alloy's melting point.
- A baby cooks to cooked beef, and a Sirben baby burns to charcoal.

A baby boy or Sirben baby boy finished in a vessel awards the player nearby MCA's baby smelted advancement (the Sirben baby boy also awards the Sirben one). No other MCA item or block heats or smelts.

MCA villagers are warm-blooded, and a villager carrying a hot piece glows with [LambDynamicLights](Mod_LambDynamicLights.md).

## Buildings

MCA's building scans count Feedback's Blast Furnace, Improved Blast Furnace, Smoker, Smithing Table, Stonecutter, Brewing Stand, Note Block and Anvil in place of the vanilla ones. The blacksmith, armory, armorer, butcher, bakery, inn, toolsmith, mason, infirmary and music store buildings are recognized with them.

## Chores and gifts

- MCA villagers accept Feedback's axes, hoes, blades and fishing tools for their chores: chopping, harvesting, hunting and fishing.
- Feedback's furnaces, enchanting table, treatises and books, blueprints, platinum, silver, electrum and titanium ingots, and hafted tools are valued gifts. A hafted tool is valued by what it does: a digging tool by its dig speed, as a pickaxe, shovel, hoe or axe of that speed would be, any other by its damage, as a sword. A broken tool is worth nothing.

## Hearts and standing

MCA hearts are personal and Feedback [standing](Villagers.md#standing) is professional. Deliveries, rejections, counter dealings and contracts change standing only; Feedback never changes a villager's hearts.

A villager's own hearts make that villager treat you as though your standing were higher. 100 hearts, MCA's gold heart, equal the top tier, Honored, so a villager at full hearts sells you every good and gives its best prices. Fewer hearts lift it in proportion, on top of the village's standing, and negative hearts lower it. The village-wide standing (the [Ledger Board](Ledger_Board.md) tiers, market day and contracts) does not count anyone's hearts. Marrying a villager or giving it gifts raises its hearts and so can open shop lines that need standing. The prices on MCA's own Trade screen follow the same standing.

The counter's Standing tab shows the village standing bar on the left. On the right a **Personal** panel shows a relation word (Wants nothing to do with you, An acquaintance, A friend, Close to you, Devoted to you), a hearts bar and, when hearts lift the villager above the village tier, a "Treats you as" line with the tier.

## Counter button

MCA's interaction screen shows a **Counter** button where MCA's own Trade button would be (the vanilla trade menu is gone), with a counter, coin and ledger icon. It opens the Feedback [counter](Villagers.md). Shift-clicking an MCA villager opens the counter directly. A plain click opens MCA's interaction screen.

MCA guards, archers, outlaws and mercenaries have no goods and no Feedback counter; MCA handles them.

## Guns for guards and archers

MCA guards and archers fire Feedback [guns](Guns.md).

**Arming.** The village arms its guards and archers. A guard with a target and no usable gun in hand or inventory walks to the nearest container holding a fireable gun and takes the gun with the most rounds loaded. The containers it uses are an [Ammunition Crate](Ammunition_Crate.md) inside its village first, then a chest, barrel or other store inside an MCA armory building. Put guns in one of them to arm the village. A guard that holds a gun fetches loose [cartridges](Ammunition.md) the same way, matched to the gun's bore. [Magazines](Magazine.md) do not count as rounds.

**Firing.** The guard faces its target, aims high to allow for drop, winds up once when it opens fire, then keeps shooting at the gun's own pace while its last shot was within about 3 seconds. It loads a round between shots, and its shots come at least 0.4 seconds apart, so a semi-automatic pistol fires several shots a second at its best, limited by aim and rounds. Automatic-action guns fire short bursts and other actions fire single shots, as for [armed skeletons](Guns.md#armed-skeletons). It rests a hot barrel until it cools and does not fire a gun with a round lodged in the bore. It holds fire while a player, villager, iron golem or tamed pet stands in the line. When a target is within 2.5 blocks it bashes with the gun.

**Restocking.** A guard with no gun, or out of rounds, walks to an Ammunition Crate inside its village, or else to a chest or barrel inside an MCA armory building, and takes a gun or up to 24 matching rounds. No other container is touched. When it finds none, it falls back to MCA's bow, crossbow or melee.

**Keeping the gun.** A guard keeps its gun through MCA's dress and duty changes. On death the gun always drops, loaded.

## Rank tasks

MCA's rank screen lists three Feedback tasks. None is required for a rank.

| Rank | Task |
|---|---|
| Merchant | Open a shop counter |
| Merchant | Hold a market day |
| Mayor | Be well regarded in the village ledger |

## Market day

MCA villagers take part in [market days](Villages.md#market-cross) like other villagers.
