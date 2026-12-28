# Food

Vanilla food items. Feedback changes how they are cooked and what they carry.

## What vanilla does

Raw meat and fish are cooked in a furnace, smoker or campfire into a fixed cooked item, which stays as it is however long it is left.

## What Feedback does

A mob that dies while burning drops its meat cooked through, ready to eat.

With Legendary Survival Overhaul installed, food also hydrates and warms or chills the body ([Legendary Survival Overhaul](Mod_Legendary_Survival_Overhaul.md)).

- **Cooking is heat on a food.** A [Furnace, Smoker or Crude Blast Furnace](Furnaces.md) heats whatever food is inside, and a [Campfire](Campfire.md) warms food like a pan. Raw meat first cooks through (the live organisms in it die), then becomes its cooked item. Hot food also [cooks outside a vessel](Heat.md#cooking-outside-a-vessel).
- **Keep it on and it spoils.** Past done, the water boils off and the food is *dried out*: it keeps the same item but feeds you less. Hotter than it can take and it *chars*: it feeds you almost nothing and can make you sick. The Smoker's low ceiling keeps food in the good window; a hot furnace left unattended takes it past.
- **Food changes temperature at its own pace.** A heavier piece warms and cools more slowly than a light one, toward the room it sits in. A chilled food holds its own temperature after leaving the cold and warms back toward the room; spoilage follows the food's own temperature. A drink from an Ice Box is back to room temperature in about a minute, and a 90 Tu dish takes about three minutes and keeps cooking for about a minute after leaving the heat.
- **Modded foods cook too.** A food from another mod with a smelting, smoking or campfire recipe cooks in a pot or skillet on the same scale as the foods above: it cooks into the recipe's result, dries out, chars, rots and spoils.
- **Wet food heats slowly.** A wet food takes more heat to warm than a dry one, so it comes up to temperature more slowly in the same pan.
- **Thick cuts cook slowly.** A big piece (raw beef, pork, mutton) takes longer to cook and to dry through than a small one, in a furnace, a campfire, a rack or a [Skillet](Skillet.md), where its core also lags the pan longer. Low and slow suits it; a hot fast pan chars the outside before the middle is done.
- **Raw food is a risk.** Raw chicken, pork and rabbit carry something live that hunger-poisons you; cook it through. A raw food's tooltip says *Raw*; whether something live is still in it you learn by the [bite](#reading-what-you-made).
- **Raw eggs.** A vanilla egg is thrown; sneak and use it to eat it instead (it feeds a little). How safe it is depends on the flock it came from: a chicken laying alone (free range) gives an egg that is *usually* fine and occasionally carries something live, and every other chicken crowded within a few blocks makes it worse, up to the risk of raw chicken. Left lying, an egg goes off like any food. Cooking it (a [Skillet](Skillet.md)) makes it safe.
- **Combining stacks.** Two stacks of one food that differ only in how fresh or cooked they are do not merge in vanilla. Click one onto the other in an inventory and they combine, and they merge with every figure (rot, live load, toxin, char, cook, water, salt, smoke) set to the lower of the two. That includes cook, salt and smoke, so mixing a cooked stack into a raw one gives raw food. Shift-click and picking up from the ground do not combine them; a sort with [Inventory Sorter](Mod_Inventory_Sorter_and_Inventory_Profiles_Next.md) merges stacks whose states are nearly the same. A crucible or furnace that finishes a dip or a cook beside the same food, close in state, stacks them itself (see [Crucible](Crucible.md#cooking)).
- **Rotten food gives no buff.** The compounds and perks of a food or dish that has gone rotten are not taken up when it is eaten (its hazards still are).
- **Toxins survive cooking.** Rotten flesh, poisonous potato, spider eye and pufferfish carry a stable toxin that heat does not remove. A food's toxin is also its bitter taste. Fermented spider eye poisons when eaten in a dish; garlic carries none.
- **Biltong.** Rotten flesh carries live germs and a toxin. Heat above 70 Tu kills the germs. Salt and drying each raise how much toxin it takes to hurt you. Rotten flesh that is salted, dried below 60% moisture and then cooked is safe, and comes out as *Biltong*, a poor food of about 2 nutrition. Dried further, below 30% moisture, it becomes a [Hide Strip](Drying_Rack.md).
- Eating gives vanilla hunger and saturation, scaled by how the food was cooked.

- **Food figures are in Qu.** What a food carries (its sugar, vitamins, perks, live germs and toxin) is an amount in **Qu** per item, and a pot or dish holds it as a concentration in **Qu/mB**, so more water thins it. One Qu is the amount of metal in a nugget, a ninth of an ingot: A full dose of any one active is 0.1 Qu, a tenth of a nugget. JEI's *Material: Chemical* tab lists each figure in Qu.
- **Food gives buffs.** The tooltip lists what a food carries (quick sugar, stimulant, protein, minerals, vitamins). Eating it gives the matching effect. Fat and fiber slow it: a fatty or fibrous food comes on later and lasts longer; bare sugar comes on at once, ends fast and leaves a short crash. Dry food comes on later too. Charred food gives nothing. A stew's buffs are diluted by its water like its toxin is, so a thin soup is a weak dose.
- **Food spoils.** It rots at a rate set by how warm it is and how wet it is, even in a chest or a pocket. A dish dropped in the world spoils at the temperature of the place it lies, so one dropped in a [Cold Room](Cold_Room.md) keeps and one dropped in the Nether does not. On a server, food does not spoil or thaw while no player is online. A going-off food (the bite says *something live*, then *spoiled*) is first carrying something live (cooking cures that) and later turns toxic (cooking does not). Cold slows it: an [Ice Box](Ice_Box.md), kept cold by ice or by an electric [Refrigeration Unit](Refrigeration_Unit.md), which can also hold a whole [Cold Room](Cold_Room.md) cold. Cold below freezing stops it altogether (see [Freezing](#freezing)). Dry food keeps: a [Drying Rack](Drying_Rack.md). Food is timeless until it is first dropped or put in a machine. A finished [dish](#dishes) spoils too, as fast as its worst part, and keeps in the same Ice Box and Drying Rack. An attuned container slows or speeds that rot, and eating its dish can pay out the container's effects (see [food containers](Enchanting_Table.md#on-a-food-container)).

Cook one piece by hand in the [Skillet](Skillet.md).

Cook a whole batch in the [Stockpot](Stockpot.md).

Put foods together on a bowl, plate, skewer or flatbread into a [dish](#dishes). Names for cut, dried and baked foods are under [Naming](#naming). A food cut at the board becomes [Sliced Food](Prep_Table.md#slices).

Knead [dough](Dough.md) by hand at the [Prep Table](Prep_Table.md) and bake it into a better or worse loaf; bake flatbread to wrap a dish in.


## Meat blocks and rods

Every animal and seafood material (beef, pork, mutton, chicken, rabbit, cod, salmon, tropical fish, pufferfish, rotten flesh) has a **Block** (*Block of Beef*, nine raw items' worth, placeable, soft, mined fastest with a hoe) and a **Sausage** (*Beef Sausage*, one raw item's worth). Both can be eaten: hunger and saturation are the raw item's, times the number of raw items they hold. Raw they feed as raw meat; cooked through they feed as the cooked meat, and a sausage stays the same item when cooked. Eggs, spider eyes and phantom membrane have none. In a vessel the blocks and sausages cook, dry, char and rot as the plain meat does. A sausage is made at the [Prep Table](Prep_Table.md#cut-knead-shape) from minced raw meat, or in the [Rolling Mill](Rolling_Mill.md#what-it-makes) from raw, uncut meat, and keeps the meat's age and salt. A sausage in a rolled flatbread is a hot dog (see [Designations](Designations.md#food)).

## Reading what you made

A tooltip shows how far a food is cooked through, dried out, smoked, salted or frozen, but not what has gone wrong in it; the bite and the Test Strip do that. A dish shows adjectives worked out from what is in it, and holding `Ctrl` says what each one means: *soggy* or *dry* (how much water the parts blend to), *rich* (fat), *dense* or *light* (hunger for the size of the container), *bright* (a strong compound in it) or *bland* (none), and *risky* (something live is in it).

A dish, pie, wrap or bread icon is drawn in layers from what is in it: the container, then up to three foods (the ones there is most of, the biggest first) and the first seasoning over them, each in the color of that food. A pie shows two foods and then the crust that closes it. A layer with nothing to show is not drawn. A dish or soup in a plain ceramic bowl shows the bowl with its contents on it, a dish on a ceramic plate shows the plate. A crock is an open pot in its clay's color seen from above, filled with its biggest food and with the second and third scattered through it. A shish skewer or satay stick shows its stick in its material's color with up to three foods threaded on it and the first seasoning; an empty one looks like the loose skewer. A food in a dish is drawn in its cooked or raw color, whichever form went in. A pot serving is drawn as its kind: a broth is a golden liquid with oil glints and herb and no pieces, a stew shows pieces in the colors of its two largest ingredients, and a scorched stew is dark. A flat wrap shows its toppings; a rolled one shows its filling at the cut end. Salsa and Mashed Potatoes have icons of their own.

Figures cost an instrument, carried in your inventory. A [Test Strip](Instruments.md#test-strip) reads a food's toxin in four bands. A [Cook Probe](Instruments.md#cook-probe) adds *Cooked*, *Charred* and water lines to the tooltip, and reads every piece on a skillet or campfire at once. Live load has no instrument and only shows in the bite.

**The bite.** Sneak and tap right-click on a food or dish to take a nibble (sneak and hold eats it as usual; if you are too full to eat, the tap nibbles as well). It eats nothing, but you take a small share of whatever it would do to you, and the screen says which kind of bad it is: *fine*, *something live in it*, *poisonous*, *spoiled* or *burnt*. You can nibble again after a second.

## Canning

```recipe
feedback:jar
```

Put one **Glass Jar** and one food (or one ladled serving, a sauce included) in the crafting grid, any arrangement, to get a *Jar of* that food. The jar shows its contents in the color of the food inside, or of the serving. An unsealed jar is only food in glass: it spoils like the food does, and eating it hands back the empty jar.

To seal it, put it in a [Pressure Vessel](Pressure_Vessel.md) on a fire. The vessel needs to hold about 2.7 to 5 Pu so the inside gets hotter than boiling (116 Tu); about thirty seconds there seals the jar. A *Sealed* jar has nothing live in it (so no Hunger from a raw or going-off food) and does not rot. Toxin stays: canning does not cure it. Leave the jars at that heat after they seal and they go to mush: the tooltip says *Mushy* and the food feeds less, down to a tenth after two minutes. Eating a jar gives the contained food's buffs.

## Freezing

Food at or under 0 Tu is **Frozen solid** (the tooltip says so). It does not rot. It thaws when its own temperature climbs back above 0 Tu: a piece taken out of a -18 Tu freezer passes 0 Tu after about a minute and reaches room temperature in a couple of minutes. Eating it while it is frozen deals 1 cold damage. A [Refrigeration Unit](Refrigeration_Unit.md) with a [Condenser](Condenser.md) against it holds an [Ice Box](Ice_Box.md) or a [Cold Room](Cold_Room.md) at -18 Tu, cold enough to freeze food.

## Lidded Pot

A sealed [Lidded Pot](Lidded_Pot.md) holds one dish and stops its spoilage while the lid is on. Set down on a block, the dish becomes a placed dish eaten a helping at a time.

## Smoke and salt

- **Smoke.** Food cooked in a [Smoker](Furnaces.md) picks up a smoke coat (the tooltip says *Smoked*). It slows spoilage, but it wears off over a few minutes of game time, so it only buys time. Other furnaces vent their smoke and leave none.
- **Salt.** Boil a [Stockpot](Stockpot.md) of water dry on a fire hot enough to do it, standing in an ocean or beach biome, and it leaves salt: about two per bucket. Take it with an empty hand on the dry pot. Anywhere else a pot boiled dry leaves only a scorched bottom. Salt also comes from [Salt Deposits](Ore_Deposits.md#salt-deposits) on the ocean floor and from salt flats in deserts and badlands.
- **Salting.** Put one food and one salt in the crafting grid, in any arrangement. The food comes back *Salted*: some of its water is drawn out, it spoils much more slowly, and it takes more of a bad thing to hurt you (live organisms and toxin both; more salt, more tolerance). Drying does the same in proportion to the water lost. Salt does not wear off. A copper or brick bucket holding at least 100 mB of vinegar salts a food the same way in the crafting grid, and comes back 100 mB lighter; a plain bucket cannot. Salt is also a seasoning: poured on a finished dish at the Prep Table it makes the dish safer to eat. A salted food in a stockpot salts the whole pot, and a salted dish soaked in a pot of water gives its salt up to it (see [Stockpot](Stockpot.md#using-it)).

## Food perks

Some foods carry a **perk** besides their sugar, protein and vitamins. Ginger's *Settling* perk eases nausea and hunger. A perk works in proportion to how much of the meal is that food, so a pinch of a potent food goes a long way while a mild one needs most of the bowl. When the meal's effects arrive (fat and fiber slow them), settling takes a share off the time left on nausea and hunger, and clears them if the share is whole. It only eases the weak cases: nausea or hunger above level II, and anything else such as poison or wither, are left alone. The tooltip lists a food's perks beside what it carries, and holding `Ctrl` says what each does.

Perks come in a few kinds, and all of them scale with how much of the meal carries them:

- **Easing** (settling, antivenin, sobering, bitter tonic): cuts the time left on the weak form of certain bad effects, as above. Each has its own list and its own level limit.
- **Warding** (night sight, steadying, sleep ward): for a while, certain things cannot land: blindness, a knockback shove, or the phantoms' count of sleepless nights, which is set back. The more of the meal, the longer it lasts. Most leave you a little slowed afterwards.
- **Resisting** (warming, cooling, breathing, bracing): for a while powder-snow cold stops building, burning goes out sooner, air lasts longer underwater, or a small shield absorbs a hit. Warming gives no protection from fire, and cooling none from lava. Other Resisting perks give an effect for a while: Fireproof (fire resistance), Regrowth (regeneration), Great Heart (a large absorption shield that lasts a long time), Vigour (strength), Hardiness (resistance), Fortune (luck), Gills (water breathing) and Luminous (you glow through walls for a moment). With the mod that has the effect installed, Third Eye ([Occultism](Mod_Occultism.md)), Mana Flow, Second Wind, Blasting, Shielding and Frostbite ([Ars Nouveau](Mod_Ars_Nouveau.md)) Amethyst Blessing ([Cataclysm](Mod_Cataclysm.md)) and Blight Bloom, Dusk Sight, Sky Leap and Sting Vigour ([The Twilight Forest](Mod_Twilight_Forest.md#foods)) do the same. Warming and cooling in one meal undo each other: only the stronger acts, at its lead over the other (mint with chile pepper leaves the stronger of the two, reduced).
- **Tuning** (fortifying, slow release, quickening, digestive, hearth, mending, lightfoot, keen edge): reshapes the same meal's other effects. Fortifying lengthens them up to double; slow release stretches them but holds them back; quickening and digestive bring them on sooner (quickening ends sooner too, and a crash can follow, as with sugar); hearth lengthens the regeneration from a warm meal. Mending speeds natural healing while you are fed, lightfoot gives brief speed and a quicker stamina refill, and keen edge (chile, pepper, garlic) makes your blows land harder for a short while but makes you easier to hurt. Each boosted blow that lands uses up 2 seconds of its 30 second window. In the Nether the window is half again as long. Under an open daytime sky (not in rain) the damage boost is 30% weaker; the extra damage you take is unchanged.
- **Purging** (antitoxin, antibiotic): lowers the toxin or live germs in the meal you are eating, the way salt does. Only a fraction: a deadly food stays deadly and rotten food is past help.
- **Tolerance** (brine tolerance): makes the salt in a dish protect it better against live germs; it does nothing for toxin.

A few perks also cost you something, such as a little hunger or a short slowness, scaled to how much of the meal carries them. Eating more of the same perk makes it last longer without stacking it, and dying clears them.

## Dishes

A **dish** is a container with foods laid on it, one at a time, in the order you lay them. Any food goes on any container that can hold it. The container sets how much fits, whether a liquid stays in and how well it covers the food. A dish is put together in the world, on a block.

### Putting one together

- **Set a container down.** Sneak and right-click a block with a container in your main hand: a Ceramic Bowl, a Ceramic Plate, a Wooden Skewer, a baked Flatbread, a slice of bread (bread cut at the [Prep Table](Prep_Table.md#slices)), a Pastry Dough or a [dough](Dough.md) (see [Making the containers](#making-the-containers)). It stands on the block as a **Placed Dish**, turned to face you, and drops away if the block under it goes. [Jade](Mod_Jade.md) shows the dish's name, and the helpings left once it has been eaten from. A finished dish is set down the same way.
- **Lay a food.** Right-click the dish with a food in your main hand. One of it goes on top of the foods already there. Raw and cooked foods both go on, as they are, with whatever was done to them ([cut](Prep_Table.md#slices), kneaded, salted, smoked). A food lying on another touches it: they share water and warmth (see [What the dish is](#what-the-dish-is)). A [potion poured over a serving](Brewing_Stand.md) goes into the dish with it. A food that leaves a container behind (a stew's bowl, a honey bottle) gives it back to you. A refusal is said on the screen and the food stays in your hand.
- **Season it.** A dry seasoning (salt, pepper, sugar) is laid like a food, up to four pinches of one kind. It takes no room and needs a food under it.
- **Take a food off.** Right-click with a [hand knife](Prep_Table.md#crafting). The top food comes back to you as it was laid, with its cut, knead and state. A liquid and a pinch of seasoning cannot be lifted off. The knife does not wear.
- **Roll a wrap.** Hold right-click with an empty hand on a flatbread that has food on it, and sweep your view across it, either way: it rolls up over its filling, which holds more and covers it. Sweep again and it lies flat. A click without a sweep picks the wrap up. Nothing goes on or comes off a rolled wrap until it is opened.
- **Make a sandwich.** Set a slice of bread down, lay foods on it and lay a second slice last: that closes it. Nothing more is laid on a closed sandwich until a knife lifts the top slice off. An open slice has no special name. Whole bread and slices of other foods start no dish.
- **Close a pie.** A pastry laid last closes a pie; without one it stays open. A pastry shaped as **Lattice** at the [Prep Table](Prep_Table.md#cut-knead-shape) lets the steam out; any other closes the pie shut. Nothing more is laid on a pie with a lid until a knife lifts the lid off.
- **Pick it up.** Right-click with an empty main hand. The dish goes into your hand; a hot one burns it (see [Hazards](Hazards.md)), and an overfull one spills as it is lifted.
- **Eat from it.** Sneak and right-click with an empty main hand to eat one helping. You need room in your hunger bar to eat. A dish is eaten in as many helpings as it has hunger points, at most four, each a share of its hunger and saturation with the dish's hazards whole, so a risky dish is as risky in every helping. A dish that has been eaten from cannot be added to, taken from or picked up. The last helping leaves the bare container standing, and a dish whose container is dough leaves nothing. Breaking a dish nobody has eaten from drops it whole; breaking one that has been eaten from drops its container.

**How a placed dish looks.** A placed bowl, crock, plate or skewer is a vessel standing on the block, in its material's color: a wooden bowl shows wood grain, a clay one clay. Foods on it are models in their own shape and color, raw and cooked differing: a whole chicken with its legs, a fish with head and tail, a tomato with its leaves, a corn cob; sliced foods look like slices, minced ones like a heap, packed ones like a sausage. A food with no shape of its own looks like its kind (meat a slab, grain a heap, fruit or vegetable a cube). Foods differ in size: a melon, pumpkin or cake is larger, a garlic, chile, berry or cookie smaller. A plate shows the last eight foods laid, the second four lying on the first; a bowl or crock shows the last four lying in what fills it, which rises with each food laid (four fill it) and falls with each helping eaten; a skewer shows the last four as chunks (strips on a satay). Foods disappear from the top as helpings are eaten, and a dry seasoning shows as grains. The outline you aim at follows the vessel: a bowl is low, a crock taller with two handles, a plate flat, a skewer thin.

A bare flatbread, pastry shell or dough stands as its model. A **pie** is a square crust with a pinched rim and the filling showing, with lumps of the foods in it; its lid is open, closed with slits, or a lattice, and the dough browns as it bakes. A **flatbread** is a thin sheet with the foods lying on it as models; rolled, it is a log with its filling showing at the ends. A **loaf** has a scored top and bits of what was baked into it, and browns as it bakes. A **sandwich** is two slices with the last four foods laid as layers, a sauce being a layer. Each helping takes a piece off these four (they stand in quarters), the inside shows on the cut, and the outline you aim at shrinks with them. A **pot serving** is a wooden bowl filled with the stew in its colors, with chunks of its two main foods (broth and sauce have none); its level falls as it is eaten. A food that is not a dish or pot serving, such as a vanilla stew from a [Lidded Pot](Lidded_Pot.md), lies flat as its picture and gets smaller as it is eaten.

A dish takes up to eight different foods; foods alike laid one on another count as one food. A [sauce](Sauces.md#coating-a-dish) poured over it does not count toward the eight. It takes as much as twice its volume, and a refusal says when it is *heaped as high as it goes*. A liquid (a ladled broth or stew) runs off a plate, a skewer, a wrap or a loaf and stays in a bowl or a pie crust. A stew boiled down until it clings is the exception: laid from its bowl onto a container that holds no liquid, it is poured over the food there like a [sauce](Sauces.md#coating-a-dish) and takes none of the eight places. A plate with no food on it has nothing to coat. The refusal says *That runs off. Use a bowl, or boil it thicker.* In a bowl or a crust it stays a stew.

Hold a [Recipe Card](Prep_Table.md#recipe-cards) in your off hand and each food you lay is followed by the kinds of food the card still asks for, or by *The card has all it asks for*.

### Containers

| Container | Made from | Holds | Eating time | Liquid |
| :--- | :--- | :--- | :--- | :--- |
| **Ceramic Bowl** | 3 bricks, clay balls or shards | 1.8 L (up to 36 hunger) | 2.4 s | stays |
| **Ceramic Bowl**, crock | 4 bricks, clay balls or shards | 3.6 L (up to 72 hunger), covered | 4.2 s | stays |
| **Ceramic Plate** | 4 bricks, clay balls or shards | 2.4 L (up to 48 hunger) | 3.0 s | runs off |
| **Wooden Skewer**, shish | 1 stick or rod | 0.6 L (up to 12 hunger) | 1.2 s | runs off |
| **Wooden Skewer**, satay stick | 1 stick or rod | 0.3 L (up to 6 hunger) | 0.9 s | runs off |
| **Flatbread**, flat | baked [dough](Dough.md#flatbread) | 0.35 L (up to 7 hunger) | 0.95 s | runs off |
| **Flatbread**, rolled | the same, rolled | 0.7 L (up to 14 hunger), covered | 1.3 s | runs off |
| **Pastry Dough** (a pie) | a dough and an egg | 0.6 L (up to 12 hunger), sealed when closed | 1.2 s | stays |
| **Slice of bread**, sandwich | bread cut at the [Prep Table](Prep_Table.md#slices) | 0.5 L, covered when closed | eaten whole | no liquid |
| **Dough** (bread) | a dough kneaded and shaped | 0.35 to 0.7 L by shape | 0.95 to 1.3 s | runs off |

A container's tooltip shows its volume. A **crock** is a deep lidded pot of clay: it holds twice what a bowl does and its lid keeps the soup in, so a stew stays moist and does not slop. A **shish skewer** is the ordinary long skewer. A **satay stick** is a short thin stick that holds half as much: a bite or two of meat, quick to cook. A wrap's container is a food, not a shaped part: it counts toward the dish, so a raw flatbread dough feeds almost nothing. A plate is the big meal you cannot eat in a hurry; a skewer is a bite you can eat mid-fight.

### Making the containers

A container is shaped at the part bench for its material, in the same way as any other [part](Smithing_Table.md): put the stock in the center, pick the shape in the fan.

| Container | Stock | Bench | Tool |
| :--- | :--- | :--- | :--- |
| Ceramic Bowl (standard 3 pieces, crock 4) | brick, nether brick, clay ball, shard | [Stonecutter](Stonecutter.md) | sawblade |
| Ceramic Plate (4 pieces) | brick, nether brick, clay ball, shard | [Stonecutter](Stonecutter.md) | sawblade |
| Wooden Skewer (shish skewer or satay stick, 1 stick) | stick | [Woodworking Table](Woodworking_Table.md) | axe |
| Wooden Skewer | metal rod | [Smithing Table](Smithing_Table.md) or [Anvil](Anvil.md) | hammer; hot when the metal has a hot-working window |
| Wooden Skewer | blaze rod, breeze rod | [Stonecutter](Stonecutter.md) | sawblade |

The recipe viewer's part card for each container shows the bench and tool for each material. A ceramic bowl or plate is shaped from any ceramic that comes in small pieces: bricks, nether bricks, clay balls, shards, or the electronics Ceramic and Glazed Ceramic (one piece each). Terracotta and mud bricks only come as blocks, so a block breaks into 9 **shards** at the crafting table, and shards make bowls and plates at the Stonecutter. A vanilla bowl (sawn at the Woodworking Table, looted, bought) is a plain bowl in vanilla; here it turns into a **Wood Bowl** in your inventory, a bowl part made of wood that works as a dish container like a ceramic one (1.8 L). A skewer is shaped from a stick, or any rod. A **blaze rod skewer** holds its dish warm wherever it is, and a warm meal comforts you when you eat it (a little Regeneration, and the cold shaken off). A **breeze rod skewer** is eaten faster. A metal rod skewer has no special effect.

### Pies and wraps

**Pies.** Set a **Pastry Dough** (a dough and an egg, two from the bench) down as the container, lay a vegetable or fruit filling and optionally a meat, and close it with a second pastry. A pie is baked after it is put together: pick it up and set it in a heated vessel (a hearth, an oven). Raw, it feeds little and carries whatever was live in the filling; baked through, it kills the load and fills out the meal. Left on, it dries and then chars like any food. A closed crust seals the pie: it does not dry out or spill, and it cooks through as fast as an open one. A lattice is open, so it dries. Named from its filling: *Pumpkin Pie*.

**Wraps.** A baked Flatbread is the container. Lay the filling, then roll it by hand. A flat wrap is open and holds less; a rolled one is covered, so water creeps and food spills half as fast, and it dries out slower on a rack.

### What the dish is

- **Hunger and saturation** are the foods' own figures at their state (cooked through, dried, charred, going off), added up and then **held to what the container can hold**. A bigger container is a bigger meal and takes longer to eat, and a dish of cut food goes down faster (sliced a little, minced more).
- **Something live**: one raw food taints the whole dish. Cook the foods first.
- **Toxin** is a concentration over the whole mixture, not a sum: more food dilutes it without removing it.
- **Buffs** work as in a stew: the foods' compounds are blended by amount, and fat and fiber delay and stretch them.
- Eating it from the hand returns the container (bowl, plate, skewer) as the same part in the same material, ready to use again; a stew eaten from a Feedback wooden bowl gives that wooden bowl back. It goes to your hand if the stack empties, else to your inventory, else drops at your feet. A loaf of bread leaves nothing behind, and neither does a sandwich.

**Stacking.** Dishes that are exactly alike stack to 16.

**Dishes spoil.** A finished dish is as good as its worst food: it rots on the same clock as any food (warmer and wetter rots faster, in a chest or a pocket too), a rotten dish feeds less and can make you sick, and the [Ice Box](Ice_Box.md), a [Refrigeration Unit](Refrigeration_Unit.md) and a [Drying Rack](Drying_Rack.md) keep or dry it like any food. The clock starts when you first carry it or drop it. Taking a food off and laying it again neither freshens nor spoils it. A dish cannot be cooked again.

**Wet and dry.** Water creeps only between foods lying against each other, the one under and the one on top: a dry food beside a soggy one is **soaked**, and foods that do not touch pass nothing. It takes on water (the dish as a whole holds the same), a dried-out food counts as merely done, and a soaked food feeds a little less. A covered container (a crock, a rolled wrap, a loaf or roll) halves the creeping, the drying and the spilling, and a sealed one (a closed pie) stops them. A bowl, plate or skewer is open; the tooltip says *Covered* or *Sealed*.

**Warmth.** A hot food warms the dish it is laid on, and foods touching share their warmth. The dish leaves at the mean temperature of its foods.

**Overfull.** A container holds only so much. Lay more food on than it can hold and the dish still stands, but the screen says it is overfull and the dish's tooltip lists a *Spilling* line. Each time you pick it up, throw it down, or spill it out of your pack when you die, it loses some of its wettest food (less hunger and saturation, then a *Spilled* line with the share lost), until it is down to what the container holds. The water goes; anything live or toxic in it does not, so the rest is no cleaner.

**Soup.** One serving ladled from a [Stockpot](Stockpot.md) (broth, stew or scorched stew) goes into a bowl or a pie crust like any food. It is counted once (the pot already watered it down), and the container still caps how much it feeds. A bowl holding only a soup or stew is named *Bowl of Stew*.

**Honey on a skewer.** A skewer can be swung at a target. Material perks on a dish's foods apply to a struck target, so a skewer with honey on it slows what you hit, as honey does everywhere else. Other foods whose material has a perk do the same.

**Mushrooms.** An edible fungus, a brown mushroom included, is laid on a dish like any food.

**Comfort and Nourishment.** With Farmer's Delight installed, a warm soup, broth or stew gives its Comfort, and a meal of three or more different foods gives its Nourishment. Seasonings do not count as foods. Each lasts 20 seconds for each point of hunger the meal gives, and helpings from a placed dish add up to the same time.

### Dishes from other recipes

A vanilla mushroom stew, beetroot soup or rabbit stew turns into a dish when it is in your inventory, in a mob's hands or in loot. So does another mod's sandwich, stew, plate, wrap or pie: any food whose recipe has two or more different foods and that is not a single food of its own (see [Other mods' foods](Mod_Compats.md#other-mods-foods)). Suspicious stew stays as it is.

- **What is in it.** The foods its recipe asks for. A mushroom stew holds brown mushroom.
- **Hunger and saturation** are the larger of what its foods give and what the item gives in its own mod.
- **Name and effects.** It keeps both while its foods are untouched, and other recipes take it as the original item. Take a food off and it loses that share of the original hunger, saturation and effects, and is named like any dish.
- **What is left.** A food that comes in a bowl leaves a Wood Bowl. A sandwich, or a food that comes with no container, leaves nothing.
- **Feasts.** A Farmer's Delight roast chicken, honey glazed ham, shepherd's pie, stuffed pumpkin or gleaming salad turns into four dishes. A rice roll medley is placed as its own feast, and each roll taken from it turns into a dish.

## Naming

### What vanilla does

A food has one fixed name and cannot be sliced, dried or mashed. Bread is crafted from three wheat in a row.

### What Feedback does

Foods and dishes are named from what they are and what was done to them. Hunger, saturation, hazards and buffs come from the food's state.

Every name a food or a dish can earn (fries, chips, croutons, kebab, ramen, pizza, biltong and the rest) is listed under [Food](Designations.md#food) on the Designations page. A dish is named from the foods in it, wherever they lie, from what the container is and from the cuisine its foods lean to. When several names fit, the one that asks for the most wins. What fills more than half of the dish decides some names: a dish mostly vegetal with a protein is a *Chicken Salad* or *Egg Salad*, and a bowl mostly grain is a *Rice Bowl*, *Bread Bowl* or *Corn Bowl*. A sauce is named under [Sauces](Sauces.md#names). A dish no name fits is called after its biggest foods and its container: *Beef Bowl*, *Beef and Carrot Plate*, *Beef, Carrot and Potato Skewer*, or only the container when nothing is on it.

Stale, spoiled, burnt and chunky (a ragged cut) put a word in front of any name: "Stale Fries", "Burnt Croutons". Spoiled wins over stale, then burnt, then chunky. A cleanly worked food earns a word too, when nothing worse applies: a dough's knead (glossy, crumbly, tough), and an evenly cut food ("Hand-cut Carrot"). 

A food remembers how it was cooked: fried in a [Skillet](Skillet.md), boiled in a thermal vessel such as the [Stockpot](Stockpot.md), baked in a kiln, roasted on a [Campfire](Campfire.md). Some names depend on it: an egg cooked through in a vessel is a Boiled Egg and a potato is a Boiled Potato, while the same egg from a Skillet is a Fried Egg.

### Dish Codex

A notebook that records the dishes you have tried.

```recipe
feedback:dish_codex
```

Carry it in your inventory. Each named food or dish you eat is written into it once, and the screen says *Written in the codex: Name*. Its tooltip shows how many dishes you have tried and lists them.

## Bread

Bread is a [dish](#dishes) whose container is a dough: set down raw, with optional enrichments laid on it, then picked up and baked whole in a heated vessel like a pie. All baked bread is one Bread item, named from what went in.

- **Dough** (the container): [kneaded dough](Dough.md) is best, but any dough makes bread. How it was kneaded scales the baked bread's hunger and saturation, and a glossy, crumbly or tough dough names the bread so.
- **Enrichment** (optional): an egg, sugar, honey or [butter](Churn.md#butter) laid on the dough. A rich dough feeds more than a lean one.
- **Shape**: shape the dough at the [Prep Table](Prep_Table.md#cut-knead-shape) as **Loaf**, **Flat**, **Roll** or **Laminated** (two dough folded over fat in layers, a loaf-sized open bread). Unshaped dough is a loaf.

| Name | What makes it |
| :--- | :--- |
| **Lean Bread** | a loaf of plain dough |
| **Enriched Bread** | a loaf with an egg, sugar or honey in it |
| **Flatbread**, **Enriched Flatbread** | a flat shape, plain or enriched |
| **Bread Roll**, **Enriched Roll** | a roll shape, plain or enriched |
| **Laminated Bread** | the laminated shape with butter worked in |

The raw bread feeds little and is called *Unbaked* until the heat has taken it; left on, it goes dry and then burnt like any food, and a loaf that sits goes stale and then spoils. A baked Flatbread food (dough laid flat and baked alone) is also a wrap's container. Dry grain (wheat, rice) keeps far longer than cooked food, but it does spoil.
