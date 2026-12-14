# Prep Table

Where a **dish** is put together from a container and foods. It takes a **knife** in the slot where a forging bench takes a hammer, and it is where the containers are made. What is in the center decides what the fan offers (shapes for a food or dough, foods that fit a container, and cut, knead or finish).

The screen has two tabs, **Prep** and **Recipe**. Everything below belongs to the Prep tab unless it says otherwise; see [Recipe tab](#recipe-tab).

## Crafting

```recipe
feedback:prep_table
```

The **Hand Knife** is a modular tool: shape a short **Blade** ([how short](Hand_Tools.md)) hot at the [Smithing Table](Smithing_Table.md) or [Anvil](Anvil.md), then put it together with a handle at the [Crafting Table](Crafting_Table.md) or [Engineering Table](Engineering_Table.md), as described in [Tools and Weapons](Tools_and_Weapons.md#putting-one-together). The blade's material sets how long it lasts.

## Making a dish

1. Put a **hand knife** in the knife slot. Every container and every dish you take costs it a point.
2. **Containers**: put stock in the center, click a container in the fan (Ceramic Bowl, Ceramic Plate, Wooden Skewer). A bowl can be shaped as a **crock** and a skewer as a **satay stick** (see *The dishes*). The container comes out at once. The container decides which dish you get (see *The dishes*). The same list shapes foods from [dough](Dough.md): **Flatbread Dough** (one dough, rolled thin; the wrap's container once baked) and **Noodles** (three dough in a row, three noodles: a starchy base, drier than dough, so it keeps longer and cooks quicker). The dough's state and knead carry over.
3. **Dish**: put the **container** in the center and pick the dish type with the arrows at the top of the bench (Bowl Dish, Skewer). A Ceramic Plate as the container makes a plate dish. The fan shows the foods you carry that fit; click one to fit it, one item to a slot. A food's kind sets the role it fills:
   - **base**: a starchy food (potato, bread)
   - **main**: a protein (meat, fish). Every dish needs one
   - **side**: a plant (carrot, apple, berries, kelp)
4. When the last part is fitted the dish is in the center. A seasoning is not fitted: it goes on last (*Finish*). The parts are used up, whatever came of them.

Cooked and raw foods both go in; a food goes in as it is, with whatever you have done to it.

## The dishes

| Dish | Container | Made from | Holds | Eating time | Foods |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Bowl Dish** | Ceramic Bowl | 3 bricks or clay balls | 0.6 L (up to 12 hunger) | 2.4 s | base, main, side |
| **Bowl Dish** with a Ceramic Plate (a plate dish) | Ceramic Plate | 4 bricks or clay balls | 0.9 L (up to 18 hunger) | 3.3 s | base, main, side |
| **Skewer** | Wooden Skewer | 1 stick | 0.2 L (up to 4 hunger) | 1.2 s | main, side (no base) |
| **Wrap** | a baked Flatbread | [dough](Dough.md) | 0.5 L (up to 10 hunger) | 2.1 s | main, side (no base) |

A **crock** is a deep lidded pot of clay that takes 4 bricks or clay balls: a bowl dish made in one holds 1.4 times as much and its lid keeps the soup in, so a stew stays moist and does not slop. A **shish skewer** is the ordinary long skewer. A **satay stick** is a short thin stick that holds half as much: a bite or two of meat, quick to cook.

The table names the dish ("Making: ...") for the type you picked; a container of another type makes nothing. A wrap's container is a food, not a shaped part: put a baked **Flatbread** in a slot (it counts as food for the dish, so a raw flatbread dough feeds almost nothing). A plate is the big meal you cannot eat in a hurry; a skewer is a bite you can eat mid-fight. Every dish needs a main food. It is named from what is in it: *Beef and Potato Bowl with Honey*, *Beef and Carrot Plate*, *Beef Skewer*.

**Hot dog.** A hot dog is a name, not a separate dish: a **Wrap** with a meat **Rod** (the [Rod](Food.md#meat-blocks-and-rods) form of beef, pork, mutton, chicken, rabbit or a fish) as its main is called a *Beef Hot Dog*, *Pork Hot Dog* and so on, for the meat.

**Pies.** A pie is formed, then cooked, then eaten. Put **Pastry Dough** (a dough and an egg, two from the bench) in as the container, a vegetable or fruit filling, optionally a meat and a second pastry as a lid, and form it at the Prep Table. It comes out raw: it feeds little and carries whatever was live in the filling. Set the whole pie in a heated vessel (a hearth, an oven) and it bakes through, killing the load and filling out the meal. Left on, it dries and then chars like any food. Sugar in the Prep tab sweetens it. A pie's crust is shaped by hand: put one Pastry Dough in the center and pick **Closed** or **Lattice** in the fan. A closed crust seals the pie, so it neither dries, rots nor spills; a lattice is open, so it dries and cooks fastest. Named from its filling: *Pumpkin Pie*.

**Bread.** Bread is formed raw and baked whole, like a pie. Put a **dough** in as the container (kneaded first for a better loaf), up to two enrichments (egg, sugar, honey, butter), and form it. To choose a shape, first put one dough in the center and pick Loaf, Flat or Roll in the fan, or two dough for Laminated. A roll holds more and a flat one less than a loaf; a loaf and a roll are covered, a flat one is open. Bake the raw bread in a heated vessel. Named from the shape and the enrichments: *Lean Bread*, *Enriched Flatbread*, *Bread Roll*, *Laminated Bread*.

## What the dish is

- **Hunger and saturation** are the foods' own figures at their state (cooked through, dried, charred, going off), added up and then **held to what the container can hold**. A bigger container is a bigger meal and takes longer to eat, and finely cut food goes down faster (sliced a little, minced more); piling more food in than it holds wastes it.
- **Something live**: one raw part taints the whole dish. Cook the parts first.
- **Toxin** is a concentration over the whole mixture, not a sum: more food dilutes it without removing it.
- **Buffs** work as in a stew: the foods' compounds are blended by amount, and fat and fiber delay and stretch them.
- Eat it like any food.

## Cut, knead, finish

Put **one food** (to cut), **one dough** (to knead) or a **finished dish** (to finish) in the center; the nodes appear in the fan. The minigames are optional: a dish of whole, unpoured parts works. Hand work gives evenness and a clean pour. The result stays in the work slot; take it out.

- **Knead** (a [dough](Dough.md), no knife): hold the left button to press the dough, let go to rest. Pressing builds gluten but tires the dough, so you push and wait; you read the dough (smooth and glossy, reddening and shaking, cracking when it tears), and press **Done** (or leave the dough alone for about 5 seconds after pressing it, which finishes it the same way). The result is **crumbly**, **good**, **glossy** or **tough** and bakes into a better or worse loaf. Wet dough is sticky and slow, dry dough tears sooner, fibrous dough tenses faster, fatty dough is slack. See [Dough](Dough.md).
- **Cut** (any food that is not a seasoning, with a knife in the knife slot): played on the table's work area, with the food as a slab on a board and the knife at the pointer. Left-click lays a cut across the food, right-click lifts the nearest, the **Done** plaque ends. Esc before Done discards the cut and stays at the table. No cuts leaves it whole, one to three makes it **sliced**, four or more **minced**; six at most. The pieces are drawn between the cuts, so an uneven cut looks uneven: the spread of the pieces grades it **even**, **mixed** or **ragged**. A ragged cut is allowed, and costs you. The knife loses a point per cut food.
- **Finish** (at the end, on the real dish): put the finished dish in the work slot and a seasoning (honey, cocoa cookie) in the seasoning slot beside it, then play the finish on the dish. How it goes on depends on what the seasoning is: a runny one (honey) is **poured**, holding the button while the sauce spreads over the dish and letting go when the coat reaches the marks; a dry powder (salt, pepper, sugar) is **shaken**, holding the button and sweeping the mouse back and forth over the dish, each sweep dropping a pinch, and **Done** (or Enter) ends it; whole pieces (chile pepper, garlic, ginger) are **placed**, left-click laying a slice on one of the dashed rings (the spots an even laying uses), right-click lifting the nearest, **Done** (or Enter) when it looks right, and slices spaced evenly count in full while bunched ones come in lumps. A dish takes one finish, and the button says why when it does not work. Right amount is a **clean pour**; a little off is **shaky**; well past is **heavy** (more of its compounds, so a stronger lift and a worse crash); well short is **light**.  A dish with a finish nobody poured (made another way) counts as a light, sloppy pour.

**What it does.** A cut food (sliced, more so minced) rots faster, cooks and dries faster (on a rack too), and gives up its compounds sooner. A ragged cut also leaves the thick middle underdone: heat does not clear the last of what was live in it. A heavy pour multiplies the finish's compounds in the dish; a light one thins them.

**How the material changes the game.** The food itself changes how the minigames play, not only what they give. Fiber drags the knife toward the food's grain, so tough food is hard to cut evenly and soft food cuts exactly where you aim. Fat lets the blade slide on past where you aimed. Water makes it squirt and squish (a wetter food sounds lower). The knife's blade changes both. The blade's metal matters beside its length: a soft blade (copper) drags more toward the grain and skids more on fat, while a hard one (steel, obsidian) holds its edge, so a harder blade cuts steadier. It is one blade with a **length**, a **width** and a **thickness** axis, and its length names it: a **Chef's Knife** is an all-rounder, a short **Boning Knife** does not skid on fat but is pulled harder by tough fiber, and a long **Slicing Knife** follows your stroke across tough fiber but skids on fat. Viscosity sets the pour: honey runs slow and thick, in a fat ribbon, easy to stop on the line; a thin liquid floods in a fine, fast stream and is hard to stop.

**Dishes spoil.** A finished dish is as good as its worst part: it rots on the same clock as any food (warmer and wetter rots faster, in a chest or a pocket too), a rotten dish feeds less and can make you sick, and the [Ice Box](Ice_Box.md), a [Refrigeration Unit](Refrigeration_Unit.md) and a [Drying Rack](Drying_Rack.md) keep or dry it like any food. The clock starts when you first carry it or drop it. A dish's tooltip says how its finish was poured (clean, shaky, heavy or light), when it has one. A dish cannot be cooked again.

**Wet and dry.** Water creeps between neighboring foods in a dish: a dry food beside a soggy one is **soaked**. It takes on water (the dish as a whole holds the same), a dried-out food counts as merely done, and a soaked part feeds a little less. A **wrap** is covered (a flat one is open, and holds less than a rolled one, which holds more), so water creeps and food spills half as fast, and it dries out slower on a rack. A bowl, plate or skewer is open.

**Overfull.** A container holds only so much. Put more food in than it can hold and the dish is still made, but the left column says *Overfull: it will spill when carried*. Each time you pick it up, throw it down, or spill it out of your pack when you die, it loses some of its wettest part (less hunger and saturation, a *Spilling* line on the tooltip, then *Spilled N%*), until it is down to what the container holds. The water goes; anything live or toxic in it does not, so the rest is no cleaner. A skewer with a main and a side is a little overfull.

**Soup.** Pick *Soup Bowl* in the type picker, put in a bowl and one serving ladled from a [Stockpot](Stockpot.md) (broth, stew or scorched stew), and the serving is the dish's base. It is counted once (the pot already watered it down), the bowl still caps how much it feeds, and it can take a finish like any dish. It is named for what was poured in: *Bowl of Stew*.

### The reveal

When you let go of the pour the result is decided but still hidden. The dish is covered and music plays for how it went (a bright tune for a clean pour, a steady one for a shaky one, a sad one for a failed one), Then the cover lifts, with a fanfare for a good pour or a failed one. Click or press Esc to skip the music. Kneading ends the same way, with the dough resting under a cloth, and so does the cut: on Done the board is covered with a cloth while the music of how even the cut was plays (a bright tune for even, a steady one for mixed, a sad one for ragged), then the cloth lifts with the fanfare and the pieces wobble apart (click or Esc skips the music). When the cloth comes off, the room dims to one lamp over the board: steady for a good cut, flickering and weak for a ragged one.

### Recipe tab

The Recipe tab is where you write a **recipe**, a list of steps from top to bottom. The first step is the container; pick which kind of dish with the chips along the top. Each step after it is an ingredient (base, main or side) or a finish. Click the arrows on a step to change its material, and click its option chips to choose how it is prepared: **cut** (whole, chop, mince), **work** (plain, light, firm) and **cook** (raw, rare, medium, well, charred); right-click a chip to step it back. Add a step with the **+** buttons under the list, and remove one with its **x**. No treatise is needed. The dish type, ingredient steps and materials are saved when you close the screen, as on the [Blueprint Table](Blueprint_Table.md#saved-board). The option chips and the name box are not saved with them.

The sheet beside the steps reads the dish as a drawing: hunger and saturation of the parts, fat, fiber, charred, toxin, pathogen and liters, and under them one line per effect the meal gives, with how long it lasts and how long after eating it comes on (fat and fiber slow it and stretch it), the eating time, the seal (open, covered or sealed) and, for an overfull container, how many mB spill. Dough is read as well kneaded and a soup serving as a bowl of stew (hunger 6, saturation 7.2); what you make follows what you did at the table.

A recipe is named from what is in it. Type in the name box to name it yourself instead. Put paper in the paper slot at the bench's lower right and press **Write** to get a **Recipe**; a written recipe put back in the paper slot reopens in the tab. Right-click a recipe to read it as a card. Dishes can be made without a recipe.

### Recipe cards

A **Recipe Card** is a recipe for food written in kinds of food (animal, vegetable, grain and so on). To write one, finish a dish and leave it in the center of the Recipe tab, put paper in the paper slot and a knife in the knife slot, and press **Write card** beside **Write**. It costs the knife a point. The card records the dish type, the kind of food in each food slot, the cuisine the dish leans to and how it was cooked. A card cannot be copied.

Put a card in the card slot, below the seasoning slot on the Prep tab. The table picks the card's dish type and the fan shows only foods of the kinds the card names. The card stays in its slot and is not used up. Its tooltip lists the dish type, the kinds it takes, its cuisine and the target (heartiness, doneness, saltiness and the like) in the words of the tasting spoon. With a card in the slot, any other legal dish still builds.

Village house chests (plains, desert, savanna, snowy and taiga houses, butchers and fishers) can hold a card for a dish in the cuisine of the village's biome.

### Honey on a skewer

A skewer is still something you can hit with. Material perks on a dish's parts apply to a struck target, so a skewer with honey on it slows what you hit, as honey does everywhere else. Other foods whose material has a perk do the same.

### What containers are made of

A ceramic bowl or plate takes any ceramic that comes in small pieces: bricks, nether bricks, clay balls, shards, or the electronics Ceramic and Glazed Ceramic (one piece each). Terracotta and mud bricks only come as blocks, so a block breaks into 9 **shards** at the crafting table, and shards make bowls and plates. A vanilla bowl (sawn at the Woodworking Table, looted, bought) is a plain bowl in vanilla; here it turns into a **Wood Bowl** in your inventory, a bowl part made of wood that works as a dish container like a ceramic one (0.6 L). A skewer takes a stick, or any rod. A **blaze rod skewer** holds its dish warm wherever it is, and a warm meal comforts you when you eat it (a little Regeneration, and the cold shaken off). A **breeze rod skewer** is eaten faster. A metal rod skewer has no special effect.
