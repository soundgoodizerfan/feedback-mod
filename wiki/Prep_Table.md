# Prep Table

Where a **dish** is put together from a container and foods. It is one screen: a wooden board of six cells for foods, a container zone where the dish is built, a strip of tools, and a sheet that says in words what the dish is. A **hand knife** goes in the knife slot, where a forging bench takes a hammer. The containers are made at the part benches (see [Making the containers](#making-the-containers)); the table shapes dough and takes finished containers.

The screen has two tabs, **Prep** and **Recipe**. Everything below belongs to the Prep tab unless it says otherwise; see [Recipe tab](#recipe-tab).

## Crafting

```recipe
feedback:prep_table
```

The **Hand Knife** is a modular tool: shape a short **Blade** ([how short](Hand_Tools.md)) hot at the [Smithing Table](Smithing_Table.md) or [Anvil](Anvil.md), then put it together with a handle at the [Crafting Table](Crafting_Table.md) or [Engineering Table](Engineering_Table.md), as described in [Tools and Weapons](Tools_and_Weapons.md#putting-one-together). The blade's material sets how long it lasts.

## The board

The board has six cells. Each holds one stack of one food; stacks that differ in state or cut do not merge. What lies on the board stays there when the screen closes, and a hopper cannot reach it. Food on the board spoils as it does anywhere else.

A tray under the board lists the foods you carry. Left-drag a food from the tray to lay the whole stack on the board, right-drag to lay one. A stack picked up with the cursor can be clicked onto a cell (left lays all, right lays one), and Shift-click sends food from the inventory to the board. Pieces on the board can be dragged to another cell (onto an empty cell, onto the same food to merge, or onto a different food to swap places), or dragged back to the inventory. Only foods lie on the board: not seasonings, dishes or container parts.

## Making a dish

1. Put a **hand knife** in the knife slot. Shaping dough and serving a dish each cost it a point; plating and cutting do not, and kneading needs no knife.
2. **Container**: drag a finished container (a Ceramic Bowl, a Ceramic Plate, a Wooden Skewer, a dough or a baked flatbread) onto the container zone. Stock such as bricks, clay balls or sticks cannot be set there; make the container first (see [Making the containers](#making-the-containers)). A bowl made as a **crock** and a skewer made as a **satay stick** keep that shape (see *The dishes*). Dough in the container zone offers shape choices around it. A shape that cannot be made is struck out and says why. These choices shape foods from [dough](Dough.md): **Flatbread Dough** (one dough, rolled thin; the wrap's container once baked) and **Noodles** (three dough in a row, three noodles: a starchy base, drier than dough, so it keeps longer and cooks quicker). The dough's state and knead carry over.
3. **Dish type**: the arrows at the top of the bench pick the dish type, and offer only the types the container suits (Bowl Dish, Skewer). A Ceramic Plate as the container makes a plate dish.
4. **Plate**: the container zone shows the dish as a map of named cells. Drag a piece from the board onto a cell, one piece per cell. While a piece is dragged, the cells that take it light up and lines show which cells touch. A cell refuses a piece whose role it does not take, and says why; hovering a cell names it, the roles it takes and the cells it touches. A food's kind sets its role:
   - **base**: a starchy food (potato, bread)
   - **main**: a protein (meat, fish). A dish needs one, or three other foods in its place (see the cells below)
   - **side**: a plant (carrot, apple, berries, kelp)

   A dish takes several foods of one role, as many as its cells hold. A food of two kinds fills one role at a time: soybean and rabbit stew (protein and plant) are a main or a side, and corn and pumpkin pie (starch and plant) a base or a side. It takes the role of the cell it lies in, and in a cell that takes both it fills the role still empty. A food's tooltip lists its roles under *Dish part*; a role it has only in some dishes names them, so a plant reads *main (Pie)*: it is a main in a pie and nowhere else.

   The cells of each dish:
   - **Bowl Dish and plate dish**: the center takes a main or a base; the north, west, east and south cells take a side or a base. A dish of this type needs a main in the center, or any three foods that are bases or sides, mixed freely. Up to 1 main, 5 bases and 4 sides, 5 cells in all.
   - **Skewer**: five cells from the tip to the handle, each taking a main or a side. Needs a main or three sides. Up to 5 mains and 5 sides, 5 cells in all.
   - **Wrap**: three bands (spread, middle, edge), each taking a main or a side. Needs a main or three sides. Up to 3 mains and 3 sides, 3 cells in all. A rolled wrap folds the bands together.
   - **Pie**: crown, middle and floor. The crown takes a top or a side; the middle and floor take a main or a side. Always needs a main. 1 to 2 mains, up to 2 sides and up to 1 top.
   - **Soup Bowl**: one pool, taking a base.
   - **Bread**: heart and crumb, taking enrichments.

   Click a plated food to take it back to the board. The dish-type arrows skip a type whose cells cannot hold what is already plated. Plating needs a hand knife in the knife slot.
5. **Serve**: press **Serve**. It lights when the plated foods make a dish, and otherwise a tooltip says what is missing. The dish appears in the center slot and the parts are used up, whatever came of them.

A seasoning is not plated: it goes on the finished dish (*Finish*). Cooked and raw foods both go in; a food goes in as it is, with whatever you have done to it.

The live sheet beside the counter names the dish, lists what is on the plate with the work done on each piece, and says what is still missing, for example *main (or 1 more: base, side)*.

## The dishes

| Dish | Container | Made from | Holds | Eating time | Foods |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Bowl Dish** | Ceramic Bowl | 3 bricks, clay balls or shards | 0.6 L (up to 12 hunger) | 2.4 s | a main or 3 other foods; up to 1 main, 5 bases, 4 sides |
| **Bowl Dish** with a Ceramic Plate (a plate dish) | Ceramic Plate | 4 bricks, clay balls or shards | 0.9 L (up to 18 hunger) | 3.3 s | a main or 3 other foods; up to 1 main, 5 bases, 4 sides |
| **Skewer** | Wooden Skewer | 1 stick | 0.2 L (up to 4 hunger) | 1.2 s | a main or 3 sides; up to 5 mains, 5 sides (no base) |
| **Wrap** | a baked Flatbread | [dough](Dough.md) | 0.5 L (up to 10 hunger) | 2.1 s | a main or 3 sides; up to 3 mains, 3 sides (no base) |

A **crock** is a deep lidded pot of clay that takes 4 pieces: a bowl dish made in one holds 1.4 times as much and its lid keeps the soup in, so a stew stays moist and does not slop. A **shish skewer** is the ordinary long skewer. A **satay stick** is a short thin stick that holds half as much: a bite or two of meat, quick to cook.

A container makes only the dish type it suits. A wrap's container is a food, not a shaped part: put a baked **Flatbread** in the container zone (it counts as food for the dish, so a raw flatbread dough feeds almost nothing). A plate is the big meal you cannot eat in a hurry; a skewer is a bite you can eat mid-fight. A bowl, plate, skewer or wrap dish needs a main, or three other foods in its place (bases or sides in a bowl or plate, sides on a skewer or wrap); a pie needs a main. It is named from what is in it: *Beef and Potato Bowl with Honey*, *Beef and Carrot Plate*, *Beef Skewer*, *Onion Skewer*. A Ceramic Bowl with no main and a plant as a side is a *Salad*, or a *Salsa* when the chopped sides are acidic.

**Hot dog.** A hot dog is a name, not a separate dish: a **Wrap** with a meat **Rod** (the [Rod](Food.md#meat-blocks-and-rods) form of beef, pork, mutton, chicken, rabbit or a fish) as its main is called a *Beef Hot Dog*, *Pork Hot Dog* and so on, for the meat.

**Pies.** A pie is formed, then cooked, then eaten. Put **Pastry Dough** (a dough and an egg, two from the bench) in as the container, a vegetable or fruit filling, optionally a meat and a second pastry as a lid, and form it at the Prep Table with Serve. It comes out raw: it feeds little and carries whatever was live in the filling. Set the whole pie in a heated vessel (a hearth, an oven) and it bakes through, killing the load and filling out the meal. Left on, it dries and then chars like any food. Sugar in the Prep tab sweetens it. A pie's crust is shaped by hand: put one Pastry Dough in the container zone and pick **Closed** or **Lattice** from the shape choices. A closed crust seals the pie, so it neither dries, rots nor spills; a lattice is open, so it dries and cooks fastest. Named from its filling: *Pumpkin Pie*.

**Bread.** Bread is formed raw and baked whole, like a pie. Put a **dough** in as the container (kneaded first for a better loaf), up to two enrichments (egg, sugar, honey, butter), and serve it. To choose a shape, first put one dough in the container zone and pick Loaf, Flat or Roll from the shape choices, or two dough for Laminated. A roll holds more and a flat one less than a loaf; a loaf and a roll are covered, a flat one is open. Bake the raw bread in a heated vessel. Named from the shape and the enrichments: *Lean Bread*, *Enriched Flatbread*, *Bread Roll*, *Laminated Bread*.

## Making the containers

A container is shaped at the part bench for its material, in the same way as any other [part](Smithing_Table.md): put the stock in the center, pick the shape in the fan.

| Container | Stock | Bench | Tool |
| :--- | :--- | :--- | :--- |
| Ceramic Bowl (standard 3 pieces, crock 4) | brick, nether brick, clay ball, shard | [Stonecutter](Stonecutter.md) | sawblade |
| Ceramic Plate (4 pieces) | brick, nether brick, clay ball, shard | [Stonecutter](Stonecutter.md) | sawblade |
| Wooden Skewer (shish skewer or satay stick, 1 stick) | stick | [Woodworking Table](Woodworking_Table.md) | axe |
| Wooden Skewer | metal rod | [Smithing Table](Smithing_Table.md) or [Anvil](Anvil.md) | hammer; hot when the metal has a hot-working window |
| Wooden Skewer | blaze rod, breeze rod | [Stonecutter](Stonecutter.md) | sawblade |

The recipe viewer's part card for each container shows the bench and tool for each material.

## What the dish is

- **Hunger and saturation** are the foods' own figures at their state (cooked through, dried, charred, going off), added up and then **held to what the container can hold**. A bigger container is a bigger meal and takes longer to eat, and a dish of cut food goes down faster (sliced a little, minced more); piling more food in than it holds wastes it.
- **Something live**: one raw part taints the whole dish. Cook the parts first.
- **Toxin** is a concentration over the whole mixture, not a sum: more food dilutes it without removing it.
- **Buffs** work as in a stew: the foods' compounds are blended by amount, and fat and fiber delay and stretch them.
- Eat it like any food. Eating it returns the container (bowl, plate, skewer) as the same part in the same material, ready to use again at the Prep Table. It goes to your hand if the stack empties, else to your inventory, else drops at your feet. A loaf of bread leaves nothing behind.

## Cut, knead, finish

The tool strip holds four tools. Click a tool to pick it up, and click it again or press Esc to put it down.

- **Knife**: click a piece on the board to cut it. It needs a hand knife in the knife slot.
- **Hands**: click a [dough](Dough.md) on the board to knead it. No knife is needed.
- **Ladle**: click the finished dish in the center to finish it with a liquid seasoning.
- **Pinch**: click the finished dish to finish it with a powder or a vegetal seasoning.

The cut and the knead are optional: a dish of whole, unpoured parts works. Hand work gives evenness and a clean pour. The worked piece stays on the board.

- **Knead** (a dough): hold the left button to press the dough, let go to rest. Pressing builds gluten but tires the dough, so you push and wait; you read the dough (smooth and glossy, reddening and shaking, cracking when it tears), and press **Done** (or leave the dough alone for about 5 seconds after pressing it, which finishes it the same way). The result is **crumbly**, **good**, **glossy** or **tough**; the board does not show it, and it appears when the piece goes back to the inventory or is served. It bakes into a better or worse loaf. Wet dough is sticky and slow, dry dough tears sooner, fibrous dough tenses faster, fatty dough is slack. See [Dough](Dough.md).
- **Cut** (any food that is not a seasoning): the piece is drawn as a slab with the knife at the pointer. Left-click lays a cut across the food, right-click lifts the nearest, the **Done** plaque ends. Esc before Done discards the cut. One to five cuts give two to six slices, one more than the cuts, whatever the grade. The pieces are drawn between the cuts, so an uneven cut looks uneven: the spread of the pieces grades it **even**, **mixed** or **ragged**. A ragged cut is allowed, and costs you. The knife loses a point per cut food. See [Slices](#slices).
- **Finish** (at the end, on the real dish): put a seasoning in the seasoning slot beside the knife slot and pick the tool for what the seasoning is. A runny seasoning (honey) goes on with the ladle and is **poured**: hold the button while the sauce spreads over the dish and let go when the coat reaches the marks. A vegetal seasoning (garlic, ginger, chile pepper) goes on with the pinch and is **placed**: left-click lays a slice on one of the dashed rings (the spots an even laying uses), right-click lifts the nearest, **Done** (or Enter) when it looks right, and slices spaced evenly count in full while bunched ones come in lumps. A dry powder (salt, pepper, sugar) is **shaken** with the pinch: hold the button and sweep the mouse back and forth over the dish, each sweep dropping a pinch, and **Done** (or Enter) ends it. A dish takes one finish, and the tool says why when it does not work. Right amount is a **clean pour** (an even dusting, a neat laying); a little off is **shaky** (patchy, uneven); well past is **heavy** (crowded; more of its compounds, so a stronger lift and a worse crash); well short is **light** (sparse).  A dish with a finish nobody poured (made another way) counts as a light, sloppy pour.

**What it does.** A slice (more so a minced one) rots faster, cooks and dries faster (on a rack too), and gives up its compounds sooner. A ragged cut also leaves the thick middle underdone: heat does not clear the last of what was live in it. A heavy pour multiplies the finish's compounds in the dish; a light one thins them.

**How the material changes the game.** The food itself changes how the minigames play, not only what they give. Fiber drags the knife toward the food's grain, so tough food is hard to cut evenly and soft food cuts exactly where you aim. Fat lets the blade slide on past where you aimed. Water makes it squirt and squish (a wetter food sounds lower). The knife's blade changes both. The blade's metal matters beside its length: a soft blade (copper) drags more toward the grain and skids more on fat, while a hard one (steel, obsidian) holds its edge, so a harder blade cuts steadier. It is one blade with a **length**, a **width** and a **thickness** axis, and its length names it: a **Chef's Knife** is an all-rounder, a short **Boning Knife** does not skid on fat but is pulled harder by tough fiber, and a long **Slicing Knife** follows your stroke across tough fiber but skids on fat. Viscosity sets the pour: honey runs slow and thick, in a fat ribbon, easy to stop on the line; a thin liquid floods in a fine, fast stream and is hard to stop.

**Dishes spoil.** A finished dish is as good as its worst part: it rots on the same clock as any food (warmer and wetter rots faster, in a chest or a pocket too), a rotten dish feeds less and can make you sick, and the [Ice Box](Ice_Box.md), a [Refrigeration Unit](Refrigeration_Unit.md) and a [Drying Rack](Drying_Rack.md) keep or dry it like any food. The clock starts when you first carry it or drop it. A dish's tooltip says how its finish was poured (clean, shaky, heavy or light), when it has one. A dish cannot be cooked again.

**Wet and dry.** Water creeps only between touching cells: a dry food in a cell beside a soggy one is **soaked**, and two cells that do not touch pass nothing. It takes on water (the dish as a whole holds the same), a dried-out food counts as merely done, and a soaked part feeds a little less. A **wrap** is covered (a flat one is open, and holds less than a rolled one, which holds more), so water creeps and food spills half as fast, and it dries out slower on a rack. A bowl, plate or skewer is open.

**Warmth.** A warm piece is marked on the map and passes its warmth to the cells it touches. The dish leaves at the mean temperature of its parts.

**Overfull.** A container holds only so much. Put more food in than it can hold and the dish is still made, but the Recipe tab's sheet reads *Overfull by N mB: spills* and the dish's tooltip lists a *Spilling* line. Each time you pick it up, throw it down, or spill it out of your pack when you die, it loses some of its wettest part (less hunger and saturation, then a *Spilled* line with the share lost), until it is down to what the container holds. The water goes; anything live or toxic in it does not, so the rest is no cleaner. A skewer with a main and a side is a little overfull.

**Soup.** Pick *Soup Bowl* in the type picker, put in a bowl and one serving ladled from a [Stockpot](Stockpot.md) (broth, stew or scorched stew), and the serving is the dish's base. It is counted once (the pot already watered it down), the bowl still caps how much it feeds, and it can take a finish like any dish. It is named for what was poured in: *Bowl of Stew*.

### Slices

Cutting turns food into **Sliced Food**, one item named for the food: *Sliced Apple*, *Sliced Beef*. The cut takes as many of the stack as their slices fit in one stack of 64; the rest stays whole, on the board if there is a free place and in your inventory if not. With room in neither, the cut is refused. A slice keeps the state of the food it came from (raw, cooked, dried, salted).

Each slice has an equal share of the whole food's hunger, saturation, eating time, volume, heat, compounds and chance of something live. Its tooltip shows hunger rounded down, so a loose slice can read less than its share; saturation is exact. Slices in a dish add up their exact shares, and nothing is lost to rounding. A fruit slice shows its flesh.

Cutting slices again **minces** them: the same size, cooks faster, *Minced Apple*. Minced food cannot be cut again. Slices cook, dry, spoil, take salt, go into a [Stockpot](Stockpot.md) and onto a dish like the food they come from, by their share, and thin slices heat faster than the whole. A slice cannot be planted, fed to an animal to breed it, or used in a recipe that asks for the whole food. Potato slices fried until done are Fries and dried are Chips. Cooking slices counts toward the whole foods they add up to for mods that give cooking experience. The [Food](Food.md) creative tab and the recipe viewer list one slice per food.

### The reveal

A cut or knead is not judged where it is played. The piece's grade stays hidden while it lies on the board: the board and the sheet say how finely it is cut and that it was kneaded, not how well. The grade comes out when the dish is served, or when the piece goes back to the inventory.

On serving, the container zone is covered with a cloth and music plays for how the work went (a bright tune for even and clean work, a steady one for mixed or shaky, a sad one for ragged or failed). The cloth lifts with a fanfare, and a word names each worked piece; the room dims to one lamp over the container, steady for a good cut, flickering and weak for a ragged one. A piece sent back to the inventory says its word on the screen. Click or press Esc to skip the music.

The finish has its own reveal. When you let go of the pour the dish is covered and music plays for how it went, then the cover lifts.

### Recipe tab

The Recipe tab records how a dish is made and writes it onto paper. Put **blank paper** in the paper slot at the bench's lower right. From the next counter action on, every successful action is written down as a step: seating or shaping a container, laying a food, cutting, kneading, plating onto a cell, finishing with the ladle or the pinch, and serving. A wait of over 20 seconds before an action is marked as a **rest**, and one of over 5 minutes as a **long rest** (two bars). Recording stops when the dish is served or when the paper is taken out of the slot. Other paper than blank paper records nothing.

The steps show on the Recipe tab as a strip of cards, and a plan above the strip reads them again.

- Drag a card to move it.
- Click its **x** to trim it. Trimming a plate step drops that food from the dish.
- Click a card with another food held to change that step's material.

The sheet beside the strip reads the dish as a drawing: hunger and saturation of the parts, fat, fiber, charred, toxin, pathogen and liters, and under them one line per effect the meal gives, with how long it lasts and how long after eating it comes on (fat and fiber slow it and stretch it), the eating time, the seal (open, covered or sealed) and, for an overfull container, how many mB spill. Dough is read as well kneaded and a soup serving as a bowl of stew (hunger 6, saturation 7.2); what you make follows what you did at the table.

Once a dish has been served, type a name in the name box (a recipe is named from what is in it when the box is empty) and press **Write**. The paper becomes a **Recipe**: a blueprint of the dish built from the steps. A recipe keeps its steps and shows them read-only. No treatise is needed. If the steps do not make a dish, the table says to keep the container, a serve and the foods it needs.

A written recipe in the paper slot makes the counter outline the next step and say *Next: <step>*, with *after a wait* when a rest comes first. The outline is a hint and locks nothing. Right-click a recipe to read it as a card. Dishes can be made without a recipe.

### Recipe cards

A **Recipe Card** is a recipe for food written in kinds of food (animal, vegetable, grain and so on). To write one, finish a dish and leave it in the center slot on the Recipe tab, put paper in the paper slot and a knife in the knife slot, and press **Write card** beside **Write**. It costs the knife a point. The card records the dish type, the kind of food in each food slot, the cuisine the dish leans to and how it was cooked. A card cannot be copied.

Put a card in the card slot, beside the seasoning slot on the Prep tab, to its right. The table picks the card's dish type and the tray dims the foods the card does not name; any food can still be laid on the board. The card stays in its slot and is not used up. Its tooltip lists the dish type, the kinds it takes, its cuisine and the target (heartiness, doneness, saltiness and the like) in the words of the tasting spoon. With a card in the slot, any other legal dish still builds.

Village house chests (plains, desert, savanna, snowy and taiga houses, butchers and fishers) can hold a card for a dish in the cuisine of the village's biome.

### Honey on a skewer

A skewer is still something you can hit with. Material perks on a dish's parts apply to a struck target, so a skewer with honey on it slows what you hit, as honey does everywhere else. Other foods whose material has a perk do the same.

### What containers are made of

A ceramic bowl or plate is shaped from any ceramic that comes in small pieces: bricks, nether bricks, clay balls, shards, or the electronics Ceramic and Glazed Ceramic (one piece each). Terracotta and mud bricks only come as blocks, so a block breaks into 9 **shards** at the crafting table, and shards make bowls and plates at the Stonecutter. A vanilla bowl (sawn at the Woodworking Table, looted, bought) is a plain bowl in vanilla; here it turns into a **Wood Bowl** in your inventory, a bowl part made of wood that works as a dish container like a ceramic one (0.6 L). A skewer is shaped from a stick, or any rod. A **blaze rod skewer** holds its dish warm wherever it is, and a warm meal comforts you when you eat it (a little Regeneration, and the cold shaken off). A **breeze rod skewer** is eaten faster. A metal rod skewer has no special effect.
