# Prep Table

The counter where food is cut, kneaded and shaped, and where Recipe Cards are written. It is one screen: a wooden board of six cells for foods, a center slot for a dough or a finished dish, a strip of tools, and a sheet beside the board. A **hand knife** goes in the knife slot, where a forging bench takes a hammer. Dishes themselves are put together on a block, by hand (see [Dishes](Food.md#dishes)).

## Crafting

```recipe
feedback:prep_table
```

The **Hand Knife** is a modular tool: shape a short **Blade** ([how short](Hand_Tools.md)) hot at the [Smithing Table](Smithing_Table.md) or [Anvil](Anvil.md), then put it together with a handle at the [Crafting Table](Crafting_Table.md) or [Engineering Table](Engineering_Table.md), as described in [Tools and Weapons](Tools_and_Weapons.md#putting-one-together). The blade's material sets how long it lasts.

## The board

The board has six cells. Each holds one stack of one food; stacks that differ in state or cut do not merge. What lies on the board stays there when the screen closes, and a hopper cannot reach it. Food on the board spoils as it does anywhere else.

A tray under the board lists the foods you carry. Left-drag a food from the tray to lay the whole stack on the board, right-drag to lay one. A stack picked up with the cursor can be clicked onto a cell (left lays all, right lays one), and Shift-click sends food from the inventory to the board. Pieces on the board can be dragged to another cell (onto an empty cell, onto the same food to merge, or onto a different food to swap places), or dragged back to the inventory. Only foods lie on the board: not seasonings, dishes or container parts.

## Cut, knead, shape

The tool strip holds two tools. Click a tool to pick it up, and click it again or press Esc to put it down.

- **Knife**: click a piece on the board to cut it. It needs a hand knife in the knife slot.
- **Hands**: click a [dough](Dough.md) on the board to knead it. No knife is needed.

The worked piece stays on the board. Cutting and kneading change what the food does in a [dish](Food.md#dishes).

- **Knead** (a dough): hold the left button to press the dough, let go to rest. Pressing builds gluten but tires the dough, so you push and wait; you read the dough (smooth and glossy, reddening and shaking, cracking when it tears), and press **Done** (or leave the dough alone for about 5 seconds after pressing it, which finishes it the same way). The result is **crumbly**, **good**, **glossy** or **tough**; the board does not show it, and it appears when the piece goes back to the inventory. It bakes into a better or worse loaf. Wet dough is sticky and slow, dry dough tears sooner, fibrous dough tenses faster, fatty dough is slack. See [Dough](Dough.md).
- **Cut** (any food that is not a dry seasoning; garlic, chile and ginger cut like other plants): the piece is drawn as a slab with the knife at the pointer. Left-click lays a cut across the food, right-click lifts the nearest, the **Done** plaque ends. Esc before Done discards the cut. One to five cuts give two to six slices, one more than the cuts, whatever the grade. The pieces are drawn between the cuts, so an uneven cut looks uneven: the spread of the pieces grades it **even**, **mixed** or **ragged**. A ragged cut is allowed, and costs you. The knife loses a point per cut food. See [Slices](#slices).
- **Shape** (a dough): drag a dough from the board or the tray onto the center slot, and shape choices appear around it. A shape that cannot be made is struck out and says why. Shaping costs the knife a point and the shaped dough waits in the center to be taken out. Minced raw meat or fish dropped there offers **Sausage**: the mince of one whole food makes one sausage (a food cut into 5 pieces gives 5 mince), mixed foods are not combined, and cooked mince does not pack. A sausage is named for its meat (*Pork Sausage*) and keeps the meat's age and salt. For dough the choices are **Flatbread Dough** (one dough, rolled thin; baked, it is the wrap's container), **Noodles** (three dough, three noodles: a starchy food, drier than dough, so it keeps longer and cooks quicker), a bread shape (**Loaf**, **Flat** or **Roll** from one dough, **Laminated** from two) and, from Pastry Dough, a crust shape (**Closed** or **Lattice**). The dough's state and knead carry over.

**What it does.** A slice (more so a minced one) rots faster, cooks and dries faster (on a rack too), and gives up its compounds sooner. A ragged cut also leaves the thick middle underdone: heat does not clear the last of what was live in it.

**How the material changes the game.** The food itself changes how the minigames play, not only what they give. Fiber drags the knife toward the food's grain, so tough food is hard to cut evenly and soft food cuts exactly where you aim. Fat lets the blade slide on past where you aimed. Water makes it squirt and squish (a wetter food sounds lower). The knife's blade changes both. The blade's metal matters beside its length: a soft blade (copper) drags more toward the grain and skids more on fat, while a hard one (steel, obsidian) holds its edge, so a harder blade cuts steadier. It is one blade with a **length**, a **width** and a **thickness** axis, and its length names it: a **Chef's Knife** is an all-rounder, a short **Boning Knife** does not skid on fat but is pulled harder by tough fiber, and a long **Slicing Knife** follows your stroke across tough fiber but skids on fat.

### Slices

Cutting turns food into **Sliced Food**, one item named for the food: *Sliced Apple*, *Sliced Beef*. The cut takes as many of the stack as their slices fit in one stack of 64; the rest stays whole, on the board if there is a free place and in your inventory if not. With room in neither, the cut is refused. A slice keeps the state of the food it came from (raw, cooked, dried, salted).

Each slice has an equal share of the whole food's hunger, saturation, eating time, volume, heat, compounds and chance of something live. Its tooltip shows hunger rounded down, so a loose slice can read less than its share; saturation is exact. Slices in a dish add up their exact shares, and nothing is lost to rounding. A fruit slice shows its flesh.

Cutting slices again **minces** them: the same size, cooks faster, *Minced Apple*. Minced food cannot be cut again. A food that comes as a slice, like a Melon Slice, is minced by its first cut. Slices cook, dry, spoil, take salt, go into a [Stockpot](Stockpot.md) and onto a dish like the food they come from, by their share, and thin slices heat faster than the whole. A slice cannot be planted, fed to an animal to breed it, or used in a recipe that asks for the whole food. Potato slices fried until done are Fries and dried are Chips. Cooking slices counts toward the whole foods they add up to for mods that give cooking experience. The [Food](Food.md) creative tab and the recipe viewer list one slice per food.

### The grade

A cut or knead is not judged where it is played. The piece's grade stays hidden while it lies on the board: the board says how finely it is cut and that it was kneaded, not how well. The grade is announced when the piece goes back to the inventory.

### Recipe cards

A **Recipe Card** is a recipe for food written in kinds of food (animal, vegetable, grain and so on). To write one, put a finished dish in the center slot, blank blueprint paper in the card slot at the right of the bench and a knife in the knife slot, and press **Write card**. The paper becomes the card, and the knife loses a point. The card records the dish type, the kind of each food in it, the cuisine the dish leans to and its figures. A card cannot be copied.

Put a card in the card slot and the sheet lists the kinds it asks for, marking the ones you are short of, and the tray dims the foods the card does not name; any food can be laid on the board. The card stays in its slot and is not used up. Its tooltip lists the dish type, the kinds it takes, its cuisine and the target (heartiness, doneness, saltiness and the like) in the words of the tasting spoon.

Hold a card in the off hand while laying foods on a placed dish and each food laid is followed by what the card still asks for (see [Dishes](Food.md#putting-one-together)).

Farmers and butchers sell cards (see [Villagers](Villagers.md#blueprints)). Village house chests (plains, desert, savanna, snowy and taiga houses, butchers and fishers) can hold a card for a dish in the cuisine of the village's biome.
