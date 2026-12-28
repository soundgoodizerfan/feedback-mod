# JEI Compatibility

**Optional.** With Just Enough Items installed, the recipe browser covers Feedback's tables as well as its crafting recipes:

- Tabs follow vanilla crafting in groups: ore and metal (mined ores, ore processing, ore separation, separation, thermal processes such as melting, smelting, reactions, boiling, quenching, dipping, imbuing, electrolysis and freezing, alloy mixes), shaping (deformation and removal, tool parts, tools, Engineering), electronics (soldering, the electronic circuit chain), combat (reloading, gun fittings, gun blueprints), food and potions (brewing ingredients, potion shapes), world (ore veins, fluid deposits, villager trades), research, and the material figure tabs last. Reloading has one card per round: inputs, press, round, with the optional core, payload and fuse dimmed below. The Tools tab has one card per modular type, with the optional roles in a scrolling list when there are more than three; the Tool parts tab has one card per part shape, with the tool cycling alongside the stock (hammer for metal, axe for wood, saw for stone, knife at the Prep Table). Soldering has one card per board job, and the circuit chain has four rows: grind, traces, mount and paste, solder. Engineering cards show the treatise, the fastener count and a hand-work chip. The **Villager trade** tab has sell cards (emeralds, an arrow, the item) and buy cards (the item, an arrow pointing left, emeralds). [Heat](Heat.md) describes the thermal cards.
- A **Magic Figures** card for every material: its [attunement](Materials.md#attunement-capacity) leans and mana figures.
- Four **Material** tabs (*Mechanical*, *Thermal*, *Chemical*, *Electrical*), each with a card for every material it applies to, and a **Weapon: sword** tab showing a sword of each material in its default build: damage, swing speed, edge and parry. A **Separation** card per material that a separator can tell apart (magnetism, Curie point, spark test, density, reflectivity), and an **Ore separation** card per ore with a row for each method: station and share a pass. See [Materials](Materials.md). The item box of a material card shows one plain form of the material (dust, else gem dust, else ingot, else its first item), and hovering it names the material (*Any Cermet item*). Looking up the uses of any item that is the material, from other mods too, finds the card.
- Info pages on machines, stations, items and armor pieces that have no recipe card: a two-sentence summary ending in the wiki page to read.
- Crafting cards for recipes that take any material, cycling through every material that fits.
- Vanilla smelting, blasting and smoking cards, vanilla ores and the vanilla beds are hidden.
- Searching `pickaxe` also finds the listed picks, such as the Wood Pick, Stone Pick and Wrought Iron Pick.

## Reading a card

- **Chips** are small icons before a value or on a slot's corner (a thermometer, clock, hammer, flame, wrench and so on). Hovering a chip or its text says what it means.
- **Units** (Tu, St, Wu, Pu, mm, s and others) have a hover of their own that says what they measure.
- **Scale bars** show a figure against a strip with ticks for vanilla things (oak, stone, iron and diamond for material figures; a campfire and lava for heat; vanilla swords on the Weapon tab). Hovering a tick names it. Red marks are limits and a green band is a good range. A strip that covers more than a ten-to-one range is drawn on a log scale.
- A slot that takes any material cycles through the materials that fit, and the tool, fastener or result cycles with it.

The [Engineering Table](Engineering_Table.md) screen and the [Computer](Electric_Controller.md) screen leave room for JEI. A Computer window in fullscreen hides JEI's lists.
