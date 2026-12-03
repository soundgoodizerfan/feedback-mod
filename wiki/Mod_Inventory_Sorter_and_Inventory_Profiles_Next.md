# Inventory Sorter and Inventory Profiles Next Compatibility

**Optional.** Almost every Feedback screen is a **role screen**: an input, a fuel, a result or a recipe-grid cell each sits in a place that matters. With Inventory Sorter or Inventory Profiles Next installed, a sort, a move-all or a scroll-move does nothing on a role screen. This covers the [Engineering Table](Engineering_Table.md), Reloading Press, Blueprint Table, Research Table, Material Probe, Enchanting screen, Casting Basin, Mixer, Brewing Stand, Thermal Vessel, Arc Hearth, Crucible, Station, Programmer, Prep Table, [Computer](Electric_Controller.md), villager and board screens, the counter and every other Feedback screen except storage. Worn packs and depots are storage and stay sortable. Your own inventory sorts as usual.

With Inventory Profiles Next installed, Feedback writes the file `config/inventoryprofilesnext/integrationHints/feedback.json` that tells it which screens to leave alone.

With Inventory Sorter installed, a sort merges stacks of one food whose states are nearly the same: each figure within about 2%, stamped within a minute, in surroundings within about 5 Tu, with the same name. The merged stack takes the worse state: more rot, live load, toxin and char, less cook, smoke and salt, and the earlier stamp. Food that differs more stays apart, and a scroll-move combines only identical food.
