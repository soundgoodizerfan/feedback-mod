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
- **Toxins survive cooking.** Rotten flesh, poisonous potato, spider eye and pufferfish carry a stable toxin that heat does not remove.
- **Biltong.** Rotten flesh carries live germs and a toxin. Heat above 70 Tu kills the germs. Salt and drying each raise how much toxin it takes to hurt you. Rotten flesh that is salted, dried below 60% moisture and then cooked is safe, and comes out as *Biltong*, a poor food of about 2 nutrition. Dried further, below 30% moisture, it becomes a [Hide Strip](Drying_Rack.md).
- Eating gives vanilla hunger and saturation, scaled by how the food was cooked.

- **Food figures are in Qu.** What a food carries (its sugar, vitamins, perks, live germs and toxin) is an amount in **Qu** per item, and a pot or dish holds it as a concentration in **Qu/mB**, so more water thins it. One Qu is the amount of metal in a nugget, a ninth of an ingot: A full dose of any one active is 0.1 Qu, a tenth of a nugget. JEI's *Material: Chemical* tab lists each figure in Qu.
- **Food gives buffs.** The tooltip lists what a food carries (quick sugar, stimulant, protein, minerals, vitamins). Eating it gives the matching effect. Fat and fiber slow it: a fatty or fibrous food comes on later and lasts longer; bare sugar comes on at once, ends fast and leaves a short crash. Dry food comes on later too. Charred food gives nothing. A stew's buffs are diluted by its water like its toxin is, so a thin soup is a weak dose.
- **Food spoils.** It rots at a rate set by how warm it is and how wet it is, even in a chest or a pocket. A dish dropped in the world spoils at the temperature of the place it lies, so one dropped in a [Cold Room](Cold_Room.md) keeps and one dropped in the Nether does not. On a server, food does not spoil or thaw while no player is online. A going-off food (the bite says *something live*, then *spoiled*) is first carrying something live (cooking cures that) and later turns toxic (cooking does not). Cold slows it: an [Ice Box](Ice_Box.md), kept cold by ice or by an electric [Refrigeration Unit](Refrigeration_Unit.md), which can also hold a whole [Cold Room](Cold_Room.md) cold. Cold below freezing stops it altogether (see [Freezing](#freezing)). Dry food keeps: a [Drying Rack](Drying_Rack.md). Food is timeless until it is first dropped or put in a machine. A finished [dish](Prep_Table.md) spoils too, as fast as its worst part, and keeps in the same Ice Box and Drying Rack. An attuned container slows or speeds that rot, and eating its dish can pay out the container's effects (see [food containers](Enchanting_Table.md#on-a-food-container)).

Cook one piece by hand in the [Skillet](Skillet.md).

Cook a whole batch in the [Stockpot](Stockpot.md).

Put a bowl and foods together into a dish at the [Prep Table](Prep_Table.md).  Names for cut, dried and baked foods are under [Naming](#naming). A food cut at the board becomes [Sliced Food](Prep_Table.md#slices).

Knead [dough](Dough.md) by hand at the Prep Table and bake it into a better or worse loaf; bake flatbread to wrap a dish in.


## Meat blocks and rods

Every animal and seafood material (beef, pork, mutton, chicken, rabbit, cod, salmon, tropical fish, pufferfish, rotten flesh) has a **Block** (*Block of Beef*, nine raw items' worth, placeable, soft, mined fastest with a hoe) and a **Rod** (*Beef Rod*, one raw item's worth). Both can be eaten: hunger and saturation are the raw item's, times the number of raw items they hold. Eggs, spider eyes and phantom membrane have none. In a vessel the blocks and rods cook, dry, char and rot as the plain meat does. A meat rod also works as a tool handle.

## Reading what you made

A tooltip shows how far a food is cooked through, dried out, smoked, salted or frozen, but not what has gone wrong in it; the bite and the Test Strip do that. A dish shows adjectives worked out from what is in it, and holding `Ctrl` says what each one means: *soggy* or *dry* (how much water the parts blend to), *rich* (fat), *dense* or *light* (hunger for the size of the container), *bright* (a strong compound in it) or *bland* (none), and *risky* (something live is in it).

A dish, soup, pie, wrap or bread icon is drawn from what is in it: the container, base, main, side and finish (for a pie, crust, filling, side and top) each take the color of the food in that role, and an empty role is not drawn. A role holding several foods shows the first one's color. A dish or soup in a plain ceramic bowl shows the bowl with its contents on it, a dish on a ceramic plate shows the plate, and only a crock shows the closed pot. A food in a dish is drawn in its cooked or raw color, whichever form went in. A pot serving is drawn as its kind: a broth is a golden liquid with oil glints and herb and no pieces, a stew shows pieces in the colors of its two largest ingredients, and a scorched stew is dark. A flat wrap shows its toppings; a rolled one shows its filling at the cut end. Salsa and Mashed Potatoes have icons of their own.

Figures cost an instrument, carried in your inventory. A [Test Strip](Instruments.md#test-strip) reads a food's toxin in four bands. A [Cook Probe](Instruments.md#cook-probe) adds *Cooked*, *Charred* and water lines to the tooltip, and reads every piece on a skillet or campfire at once. Live load has no instrument and only shows in the bite.

**The bite.** Sneak and tap right-click on a food or dish to take a nibble (sneak and hold eats it as usual; if you are too full to eat, the tap nibbles as well). It eats nothing, but you take a small share of whatever it would do to you, and the screen says which kind of bad it is: *fine*, *something live in it*, *poisonous*, *spoiled* or *burnt*. You can nibble again after a second.

## Canning

```recipe
feedback:jar
```

Put one **Glass Jar** and one food (or one ladled serving) in the crafting grid, any arrangement, to get a *Jar of* that food. The jar shows its contents in the color of the food inside, or of the serving. An unsealed jar is only food in glass: it spoils like the food does, and eating it hands back the empty jar.

To seal it, put it in a [Pressure Vessel](Pressure_Vessel.md) on a fire. The vessel needs to hold about 2.7 to 5 Pu so the inside gets hotter than boiling (116 Tu); about thirty seconds there seals the jar. A *Sealed* jar has nothing live in it (so no Hunger from a raw or going-off food) and does not rot. Toxin stays: canning does not cure it. Leave the jars at that heat after they seal and they go to mush: the tooltip says *Mushy* and the food feeds less, down to a tenth after two minutes. Eating a jar gives the contained food's buffs.

## Freezing

Food at or under 0 Tu is **Frozen solid** (the tooltip says so). It does not rot. It thaws when its own temperature climbs back above 0 Tu: a piece taken out of a -18 Tu freezer passes 0 Tu after about a minute and reaches room temperature in a couple of minutes. Eating it while it is frozen deals 1 cold damage. A [Refrigeration Unit](Refrigeration_Unit.md) with a [Condenser](Condenser.md) against it holds an [Ice Box](Ice_Box.md) or a [Cold Room](Cold_Room.md) at -18 Tu, cold enough to freeze food.

## Lidded Pot

A sealed [Lidded Pot](Lidded_Pot.md) holds one dish and stops its spoilage while the lid is on. Set down on a block, the dish becomes a Feast eaten a helping at a time.

## Smoke and salt

- **Smoke.** Food cooked in a [Smoker](Furnaces.md) picks up a smoke coat (the tooltip says *Smoked*). It slows spoilage, but it wears off over a few minutes of game time, so it only buys time. Other furnaces vent their smoke and leave none.
- **Salt.** Boil a [Stockpot](Stockpot.md) of water dry on a fire hot enough to do it, standing in an ocean or beach biome, and it leaves salt: about two per bucket. Take it with an empty hand on the dry pot. Anywhere else a pot boiled dry leaves only a scorched bottom. Salt also comes from [Salt Deposits](Ore_Deposits.md#salt-deposits) on the ocean floor and from salt flats in deserts and badlands.
- **Salting.** Put one food and one salt in the crafting grid, in any arrangement. The food comes back *Salted*: some of its water is drawn out, it spoils much more slowly, and it takes more of a bad thing to hurt you (live organisms and toxin both; more salt, more tolerance). Drying does the same in proportion to the water lost. Salt does not wear off. A copper or brick bucket holding at least 100 mB of vinegar salts a food the same way in the crafting grid, and comes back 100 mB lighter; a plain bucket cannot. Salt is also a seasoning: poured on a finished dish at the Prep Table it makes the dish safer to eat. A salted food in a stockpot salts the whole pot, and a salted dish soaked in a pot of water gives its salt up to it (see [Stockpot](Stockpot.md#using-it)).

## Food perks

Some foods carry a **perk** besides their sugar, protein and vitamins. Ginger's *Settling* perk eases nausea and hunger. A perk works in proportion to how much of the meal is that food, so a pinch of a potent food goes a long way while a mild one needs most of the bowl. When the meal's effects arrive (fat and fiber slow them), settling takes a share off the time left on nausea and hunger, and clears them if the share is whole. It only eases the weak cases: nausea or hunger above level II, and anything else such as poison or wither, are left alone. The tooltip lists a food's perks beside what it carries, and holding `Ctrl` says what each does.

Perks come in a few kinds, and all of them scale with how much of the meal carries them:

- **Easing** (settling, antivenin, sobering, bitter tonic): cuts the time left on the weak form of certain bad effects, as above. Each has its own list and its own level limit.
- **Warding** (night sight, steadying, sleep ward): for a while, certain things cannot land: blindness, a knockback shove, or the phantoms' count of sleepless nights, which is set back. The more of the meal, the longer it lasts. Most leave you a little slowed afterwards.
- **Resisting** (warming, cooling, breathing, bracing): for a while powder-snow cold stops building, burning goes out sooner, air lasts longer underwater, or a small shield absorbs a hit. Warming gives no protection from fire, and cooling none from lava.
- **Tuning** (fortifying, slow release, quickening, digestive, hearth, mending, lightfoot, keen edge): reshapes the same meal's other effects. Fortifying lengthens them up to double; slow release stretches them but holds them back; quickening and digestive bring them on sooner (quickening ends sooner too, and a crash can follow, as with sugar); hearth lengthens the regeneration from a warm meal. Mending speeds natural healing while you are fed, lightfoot gives brief speed and a quicker stamina refill, and keen edge (chile, pepper, garlic) makes your blows land harder for a short while but makes you easier to hurt. Each boosted blow that lands uses up 2 seconds of its 30 second window. In the Nether the window is half again as long. Under an open daytime sky (not in rain) the damage boost is 30% weaker; the extra damage you take is unchanged.
- **Purging** (antitoxin, antibiotic): lowers the toxin or live germs in the meal you are eating, the way salt does. Only a fraction: a deadly food stays deadly and rotten food is past help.
- **Tolerance** (brine tolerance): makes the salt in a dish protect it better against live germs; it does nothing for toxin.

A few perks also cost you something, such as a little hunger or a short slowness, scaled to how much of the meal carries them. Eating more of the same perk makes it last longer without stacking it, and dying clears them.

## Naming

### What vanilla does

A food has one fixed name and cannot be sliced, dried or mashed. Bread is crafted from three wheat in a row.

### What Feedback does

Foods and dishes are named from what they are and what was done to them. Hunger, saturation, hazards and buffs come from the food's state.

Every name a food or a dish can earn (fries, chips, croutons, kebab, ramen, pizza, biltong and the rest) is listed under [Food](Designations.md#food) on the Designations page.

Stale, spoiled, burnt and chunky (a ragged cut) put a word in front of any name: "Stale Fries", "Burnt Croutons". Spoiled wins over stale, then burnt, then chunky. A cleanly worked food earns a word too, when nothing worse applies: a dough's knead (glossy, crumbly, tough), a runny finish poured cleanly to the line ("Silky"), and an evenly cut food ("Hand-cut Carrot"). A cooked potato mashed in a bowl is Mashed Potatoes.

A food remembers how it was cooked: fried in a [Skillet](Skillet.md), boiled in a thermal vessel such as the [Stockpot](Stockpot.md), baked in a kiln, roasted on a [Campfire](Campfire.md). Some names depend on it: an egg cooked through in a vessel is a Boiled Egg and a potato is a Boiled Potato, while the same egg from a Skillet is a Fried Egg.

### Dish Codex

A notebook that records the dishes you have tried.

```recipe
feedback:dish_codex
```

Carry it in your inventory. Each named food or dish you eat is written into it once, and the screen says *Written in the codex: Name*. Its tooltip shows how many dishes you have tried and lists them.

## Bread

Bread is a dish: formed raw at the Prep Table from a dough, optional enrichments and a shape, then baked whole in a heated vessel like a pie. All baked bread is one Bread item, named from what went in.

- **Dough** (the container): [kneaded dough](Dough.md) is best, but any dough forms. How it was kneaded scales the baked bread's hunger and saturation, and a glossy, crumbly or tough dough names the bread so.
- **Enrichment** (up to two, optional): an egg, sugar, honey or [butter](Churn.md#butter) worked in. A rich dough feeds more than a lean one.
- **Shape**: put one dough in the container zone of the Prep Table and pick its shape from the choices: **Loaf**, **Flat**, **Roll** or **Laminated** (two dough folded over fat in layers, a loaf-sized open bread). Unshaped dough forms a loaf.

| Name | What makes it |
| :--- | :--- |
| **Lean Bread** | a loaf of plain dough |
| **Enriched Bread** | a loaf with an egg, sugar or honey in it |
| **Flatbread**, **Enriched Flatbread** | a flat shape, plain or enriched |
| **Bread Roll**, **Enriched Roll** | a roll shape, plain or enriched |
| **Laminated Bread** | the laminated shape with butter worked in |

The raw bread feeds little and is called *Unbaked* until the heat has taken it; left on, it goes dry and then burnt like any food, and a loaf that sits goes stale and then spoils. A baked Flatbread food (dough laid flat and baked alone) is also a wrap's container. Dry grain (wheat, rice) keeps far longer than cooked food, but it does spoil.
