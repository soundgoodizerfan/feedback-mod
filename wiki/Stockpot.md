# Stockpot

A pot that cooks a batch. It is made of a material, and the material sets how fast the pot follows its fire.

## Crafting

```recipe
feedback:stockpot
```

The plates are all of one heat-conducting material, and each plate material makes its own pot. The pot's heat follows what is in it: a full pot warms slowly, and cold water or cold food added to it pulls its temperature down. A heavy material follows its fire slowly; a light, well-conducting one follows it quickly. On an [Induction Stove](Induction.md#induction-stove) only a magnetic material heats.

## Using it

Set it on a lit [Firebox](Firebox.md) or an [Induction Stove](Induction.md#induction-stove), then:

- **Water bucket:** pour a bucket in (up to two). You get the empty bucket back.
- **A food:** add one (up to six). Raw or cooked, any food a [Skillet](Skillet.md) or [Furnace](Furnaces.md) would cook.
- **Salt:** shake a pinch into a pot that has something in it. It adds no volume and no food, only salt (as much as one salted food) and salt's own *Brine Tolerance* perk, so the servings tolerate more of what is live in them. A pot can only be so salty: salt added past a saturated brine has no effect.
- **A salted dish** (a dish in hand, a pot holding only water): the salt moves from the dish into the water until both are the same strength. The dish stays in your hand and nothing is used up. A big pot of plain water leaches a dish nearly bare; a brine barely at all. A pot with food in it does not soak.
- **A bowl:** ladle one serving.
- **A [Sauce Bottle](Sauce_Bottle.md):** fill it from a pot that holds a sauce.
- **A [Spoon](Hand_Tools.md#spoon):** hold to stir, tap to skim and to lift fat (below).
- **Empty hand:** read the pot (how many servings, how far along). Sneak with an empty hand to tip it out; a hot pot burns the hand.

The pot shows its contents. The water surface rises and falls with the water. It is the color of the biome's water, turns broth brown as food cooks in it, and darkens as the pot scorches. Pale blobs of scum float on top, swirl marks show while it is stirred, and food lies on the floor of the pot tinted raw, cooked or burnt. Stirring, skimming and simmering each make a sound. Jade shows the pot's temperature.

## What happens

Whatever you put in is blended into one mixture: it cooks, the live organisms in raw food die as it cooks through, and toxins stay. A batch of dense food cooks through more slowly than a batch of thin food.

- **Boiling holds the pot cool.** While there is water the pot stays at boiling, however hot the fire. A hard fire only boils the water away faster. A pot boiled dry climbs to the fire's heat and scorches.
- **Toxin is a concentration.** Water and clean food dilute it; boiling the pot down concentrates it. Heat does not remove it. A poisonous potato in a big pot of water can be safe to eat; boiling the water off concentrates the toxin again.
- **Servings follow volume.** Water has no food in it, so a thin pot makes many weak servings. A stew gives a little more than its ingredients eaten one by one.
- **Ladle early.** Servings taken before scorching starts are unscorched.

## Stirring and skimming

The pot goes on cooking while you work it.

- **Stir** by holding use with a spoon aimed at the pot. Over a hard fire the bottom scorches even with water in the pot; steady stirring stops it. Over a gentle fire (a wood campfire is one) you need not stir at all; a soul campfire or a hot firebox is a hard fire. A stirred pot also cooks through faster, and its servings come out even; a pot left to stand lets its solids settle, so the first ladles of several are thin and the ones left behind richer (the last takes whatever remains).
- **Scum** rises as pale blobs while raw meat cooks. **Tap use with the spoon to skim it off.** Any scum left in the pot ends up in your servings as something live, and stirring while it is still there folds it in for good, which skimming cannot fix. So skim first, then stir.
- A pot with no raw meat makes no scum.

Stirring a pot hotter than the handle stands burns your hand; see [Spoon](Hand_Tools.md#spoon).

## Sauce

A pot is a sauce when at least half of its solids have broken down and it is thick enough to cling (a hold of 0.5). Solids break down when they are minced or powdered, or when they are pulpy (tomato, apple, onion, berries, melon) and the pot has cooked them. Starchy foods (wheat, rice, potato, corn, noodles) thicken the pot as they cook. Whole foods crowding the pot make a stew, not a sauce.

A stew boiled down to a hold of 0.5 or more also clings. Its servings show the same thickness word as a sauce on the tooltip (a thin stew shows none), and a bowl of it can be poured over food on a plate, skewer or flatbread. It stays a stew: a Sauce Bottle, a sauce jar and beating do not take it. A scorched pot makes no such stew.

A pot over a hold of 0.75 is too thick to pour: its servings are a dip that a [Sauce Bottle](Sauce_Bottle.md) will not take. Ladling a sauce into a bowl gives a serving named for what is in it; see [Sauces](Sauces.md). The status line and Jade say when fat is floating.

## Fat and oil

Fat floats up as the batch cooks, over water. Once the scum is off, a tap with the spoon lifts it:

- **Tallow** from meat, into your inventory. Pork gives the most and chicken little. Eggs have none to give.
- **Oil** from minced soybeans, into a [Sauce Bottle](Sauce_Bottle.md) in your other hand, empty or holding the same oil. Without one the screen says so. See [Soybean Oil](Fluid_Materials.md#soybean-oil).

Only part of a food's fat ever floats free. Tallow cooks like butter in a dish and burns.

A serving is a **Broth** (mostly water), a **Stew**, a **Sauce** or a **Scorched Stew**. Eating it gives vanilla hunger and saturation and returns a vanilla bowl; anything live or toxic left in it gives Hunger or Poison as in raw food.
