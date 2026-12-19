# Minecraft Comes Alive Reborn Compatibility and Integration

**Optional.** With Minecraft Comes Alive Reborn (MCA) installed, its villagers use Feedback's [village economy](Villagers.md), its buildings recognize Feedback's blocks, and its rose gold is a material.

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
- Feedback's furnaces, enchanting table, treatises and books, blueprints, platinum, silver, electrum and titanium ingots, and hafted tools are valued gifts.

## One reputation

MCA hearts and Feedback [standing](Villagers.md#standing) are one reputation. Each heart counts as half a point of standing, and negative hearts subtract. The sum shows in the counter's Standing tab, in Jade, in `/feedback show` and in the prices on MCA's own Trade screen.

Feedback's dealings change hearts as well. Good and Exceptional deliveries raise them, Rejected deliveries lower them, and gouging or fair dealing at the counter moves them. Each point of gossip is 2 hearts. Marrying a villager or giving it gifts can open shop lines that need standing.

## Counter button

MCA's interaction screen shows a **Counter** button beside Trade, with a counter, coin and ledger icon. It opens the Feedback [counter](Villagers.md). Shift-clicking an MCA villager opens the counter directly. A plain click opens MCA's interaction screen.

MCA guards, archers, outlaws and mercenaries have no goods and no Feedback counter; MCA handles them.

## Rank tasks

MCA's rank screen lists three Feedback tasks. None is required for a rank.

| Rank | Task |
|---|---|
| Merchant | Open a shop counter |
| Merchant | Hold a market day |
| Mayor | Be well regarded in the village ledger |

## Market day

MCA villagers take part in [market days](Villages.md#market-cross) like other villagers.
