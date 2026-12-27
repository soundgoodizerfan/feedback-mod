# Brewing Stand

The stand brews plants into potions: a pot of water over a heat source, loaded with plants and cooked into bottles. Its recipe needs a [Mortar](#mortar).

## Crafting

```recipe
feedback:brewing_stand
```

## What vanilla does

The Brewing Stand takes a bottle of water in each of three slots, an ingredient above them and blaze powder as fuel, and after a fixed time turns the bottles into the potion that ingredient's recipe names. Every potion is a fixed recipe: nether wart for an awkward potion, then one more ingredient for the effect. Redstone lengthens it and glowstone strengthens it.

## What Feedback does

Feedback **replaces** the Brewing Stand. A vanilla one found in the world, in a village or placed by a command turns into this one. Potions are made and held the Feedback way. A vanilla potion, splash or lingering bottle that turns up in loot, a mob's hand, a villager's trade or your pockets becomes a Feedback potion bottle carrying the bottle's first effect at its level and length. Water, awkward and mundane bottles are left as they are. Tipped arrows do not exist.

The stand is a pot of water over a heat source: a [Firebox](Firebox.md), a [Campfire](Campfire.md) or lava below it. The water pins at boiling, so the working range is room temperature to 100 Tu.

### Making a potion

Right-clicking the stand with anything, or nothing, opens its screen. The map is a parchment scroll at the top left. Under it is a bench: bellows, a ladle on a stand, the pot over its coals with a spoon in it, and the grinding bowl of the [Mortar](#mortar) at the right end. The page on the right has the six ingredient slots and the water slot in one row, three bottle slots with the **Tip out** and **Bottle** buttons beside them, a plaque, and your inventory. The plaque names the effect and level the flask is on, or the first reason the brew is not a potion yet. Hovering the pot shows its temperature and how much is stirred in; hovering the flask shows its potency. The coals glow as hot as the pot is, with steam above them and bubbles once the pot is at cooking heat. Everything moves in and out through the screen's slots.

1. **Fill it.** A water bucket in the water slot fills the pot with three bottles' worth, 250 mB a bottle, and leaves the empty bucket.
2. **Add plants.** Put up to six in the ingredient slots, or drop a carried water bucket over the pot, or let go of a plant over the pot or drag one out of the grinding bowl onto it. A plant that falls onto the pot goes in if there is water and a free place. Only plants go in: a flower, herb, fern, berry, fruit, vegetable, root, mushroom, kelp or nether wart. Some materials besides plants steer as well: **Amber** behaves as a resin (an arc heading 70 degrees, reach 0.25) and **Mercury** as a toxin (a zigzag heading 250 degrees, reach 0.3). Other foods, such as a steak, a loaf, salt or honey, are refused, and so is anything cooked. Each plant adds a **curve** to the end of the path, in the order you added them, and you can add more at any time, even while stirring. A plant carries a **heading** (the way its curve goes overall), a **reach** (how far it takes the flask from end to end) and a **shape** (how it gets there: straight, bowed, waving, zigzag, looping, spiraling or hooked). A plant's material decides what it does, and its curve is always the same curve. Each also belongs to a **family** of compounds, which colors a Dud Draft and sets its taste. How finely a plant is ground and how hot the pot is when it goes in decide how much of the curve, from its start, the path covers: a whole plant in a hot pot covers the first 30%, and a fully ground one all of it. Grinding extends the path along the same curve. A rotten plant reaches less and drifts the brew toward a hazard. The curves and what carries each are listed in JEI under Potion Shapes, one card per shape with a dot tracing it.

   **Preview.** Hovering or carrying a plant, or having one in the grinding bowl, draws solid dashes from the end of the path to a cross (the plant as it stands), then hollow dashes on to a mortar mark (what grinding would add) or a flame mark (the pot is too cool for it to add more). Pale lines are a preview; dark lines are what is in the pot. Taking a plant out of the bowl removes its preview.
3. **Stir.** Grab the spoon and move it from side to side to walk the marker along the curve; faster stirring walks it faster. The spoon stirs only while its end is in the pot. It can be lifted out, carried and laid on the bench or across the mortar; let it go over the pot to put it back. The white flask starts at the center. Each plant is a curve from where the marker stands: the grinding and the pot's heat at the moment it goes in set how far it reaches, and from then the curve is fixed. Below about 30 Tu nothing comes out at all. The flask moves only when you stir, pour, hit the wall or ride a vortex, and when stirring it follows the drawn curve exactly, by the distance it walks, so a zigzag takes more stirring than a straight line of the same reach and a spiral the most. Zones and vortices are met along the curve, so it can graze one its two ends clear and swing round one a straight line would cross. The curve the flask has walked stays behind it. You can stop short of the end; a plant you do not reach is spent and adds nothing. When the flask has walked a whole curve, that plant is in the water and its slot empties, free for another. Only the plant being stirred in is dimmed and cannot be taken back; any other can be taken out, and its curve leaves the path.
4. **Finish.** Squeeze the bellows to flare the coals. On an effect, in a pot of at least 70 Tu, that finishes the potion; off an effect it costs nothing. The bellows add no heat: the fire under the stand is the only heat. Or press **Bottle** to bottle the brew wherever the flask is: on an effect that makes the potion, anywhere else a **Dud Draft**. Either way the water and every ingredient are spent. **Tip out** empties the pot and loses the plants.
5. **Take the bottles.** The finished bottles appear in the three bottle slots.

### The map

The map is a plane. Plants belong to families of compounds, and a plant's heading, reach and shape are its own: a bitter alkaloid herb may head north-west on a wave while a resin flower heads north-east on a hook, and the two can cancel or add. Reaches differ, so the near nodes take three slots and the far ones five or six. Some mineral-bearing plants pull a near miss toward the nearest node along one axis, strength or duration. They help only a near miss.

Landing inside a node makes its effect: the flask's center must be inside the node's ring. The further you are from the node's center **across** the map, the weaker the potion; the further **up or down**, the shorter it lasts. A node's strongest potions sit past rarer or opposed compounds.

**Fog.** The map is covered in fog. The flask uncovers a small area as it passes, and that stays uncovered for you. Hazards and vortices show only where the fog is gone; the outline of every effect, made or not, shows through it. Every effect is a pear-shaped flask outline the same size as your flask. One you have never made is an ink drawing with a question mark that darkens as the flask, or the end of a previewed path, comes near. One you have made is corked, filled with the effect's color, and shows its icon. A few fixed outcrop marks show through the fog to steer by. Each player uncovers their own map.

**The family key.** A plant's family colors the Dud Draft and sets its taste. A plant's curve on the map and its heading in JEI show where it goes.

**The flask has a size.** It touches a zone or a vortex when its edge does, not only its center, and it is drawn that size on the map, growing and shrinking as you zoom. A node needs the flask's center inside its ring.

**The wall.** The edge of the map pushes the flask back at no cost, so a flask driven into it slides along it.

**View.** The map follows the flask. Dragging with the right or middle button pans it and stops following; R, stirring or pouring returns to it, and R also resets the zoom. The mouse wheel over the map zooms in five steps, about the flask while the map follows it, and about the cursor once you have panned away. Panning stops at the wall.

**Stir pace.** How fast you stir matters near a hazard. A slow stir moves the flask in fine steps and spends little path in a zone; a fast stir covers ground but loses more potency for each bit of path it crosses there.

**Pour.** Raise the ladle's handle to pour: raised a little it drips, raised high it streams, and only the rate changes. While it is held, the ladle moves the flask steadily straight toward the center, a little each moment, and each step costs 1% of the brew's potency. It works after everything is stirred in too. Hovering the ladle draws an arrow the way the flask would go. It is the way to undo an overshoot.

**The flask.** Your own flask is pear-shaped with no cork and a gold lip. Its liquid level and color are the potency left. A numeral on it (I, II) is the level the brew would come out at if finished here. It shakes while a hazard drains it.

### Hazards

- **Precipitate zones** (patches of fallen solids) pull the compounds out of the water. While the flask is inside, the brew loses potency; outside, it recovers. Drained to nothing, the brew fails.
- **Scorch zones** (charred patches) are harmless while the pot is cool and drain potency only above their temperature.
- **Vortices** (spirals) spin once the pot is hot. A spinning vortex turns a flask inside it, and a flask that reaches its center jumps to a fixed place, which shows on your map from then on.
- **Heat** makes scorch zones drain potency and spins the vortices.

### Failed brews

A dud leaves a **residue mark** on your map where the brew ended (or where a zone drained it away). Hovering the mark says what the nearest node you have not made *smells of*: the class of compound that node leans on, such as resin. The Dud Draft itself tastes of that class too. The mark stays until you make that node's potion.

### Remembered brew

The stand remembers the last good brew a player made in it, and with Jade installed it shows the potion when you look at it. A brew thinned with the ladle, or made of more than six ingredients, is not remembered. With Townstead installed a cleric repeats the remembered brew (see [Townstead](Mod_Townstead.md#brewing)).

### Potions

A bottle of potion carries the effect, its level and length from where the brew landed, and a **potency** that fades. A bottle loses potency over a few days, faster in the warm and slower in the cold, and fading lowers its strength while its length stays the same. A bottle that has faded away has no effect. Drinking applies the effect. The fire potion sets the drinker alight for the bottle's length times one plus its level. The explosion potion detonates on the drinker like a stick of TNT: it breaks blocks around you and hurts hard, more so at higher levels. Do not drink it unprotected. A Dud Draft gives a short nausea, and its color leans toward the class of the nearest node you have not made (plain water-blue when there is none). Each family has a color.

### Throwing

Sneaking and using a bottle throws it. It breaks where it lands and its potion reaches every living body within about two and a half blocks (the spread of a 250 mB bottle), you and mobs included, the nearer the longer: the level stays, the length falls off with distance, and the potency left in the bottle applies as when drunk. Many potions do something different thrown than drunk. A bottle can also be poured into a [Fluid Caster](Fluid_Caster.md) and sprayed. A Dud Draft cannot be thrown. See [Thrown and Imbued Potions](Thrown_and_Imbued_Potions.md#thrown-effects-that-differ-from-drinking).

### Lacing food

Any potion can be poured into food. Pour a bottle into a [stockpot](Stockpot.md) with something in it, or sneak and use a ladled serving or a dish with the bottle in your other hand. The bottle is spent and the food carries the potion's effect at its level, hidden. A pot shares the bottle over all its servings, so each carries a shorter dose and a quieter taste; a Dud Draft does not mix in, and food takes one potion.

Eating a laced food gives the effect through the same path as a meal's own buffs: fat and fiber delay it. Taste matters only in food, where it can give the potion away. Every compound class has a taste, and the potion's taste is the mean of what went in. If the potion's taste is far from the food's own and loud enough, you notice something wrong with the food as you eat; a close or weak taste goes unnoticed. A fine palate lowers both thresholds. A nibble (sneak and tap the food) reports a faint aftertaste of the compound class the taste leans on when it stands out the same way.

### Potion effects

Each effect sits at a fixed place on the map, given as a direction from the center.

| Potion | Direction | Effect |
|---|---|---|
| Absorption | south-south-east | Absorption up to level II for about a minute. |
| Adrenaline | north-north-west | Halves the stamina every cast technique costs; the body does not heal while it lasts. |
| Antivenom | south-west | Only two fifths of poison damage gets through; stamina refills at seven tenths of its rate. |
| Assay | west | Every readout resolves at the exact figure for about a minute; stamina refills a fifth slower. |
| Blindness | west-south-west | Blindness for about thirty seconds. A tool soaked in it carries it into its blows. |
| Explosion | north-north-west | A real explosion that breaks blocks and damages bodies, bigger per level: thrown, it goes off where the bottle lands; drunk, on the drinker. |
| Featherstep | west-north-west | Slow falling that also holds you up on powder snow; sneak to sink. Pressure plates still trigger. |
| Fine palate | west | Laced food is noticed at a lower taste threshold; a meal gives a quarter less saturation. |
| Fire | east-south-east | Drunk, sets the drinker alight. Thrown, a quick burst of heat: creatures in reach are scalded and set alight, and flammable blocks beside the burst catch fire. |
| Frost | west-south-west | Slowness, drunk or thrown. |
| Glowing | east-south-east | Glowing for about three minutes. |
| Green thumb | east | Crops, stems and saplings within five blocks grow much faster, a weaker bonemeal that works on its own and at range, and a grass block in reach sometimes spreads short grass and flowers as bone meal does; you tire and hunger faster while it lasts. |
| Haste | north-north-west | Everything you do with your hands runs faster: guns cycle and reload quicker, swings and hand tools too, and digging speeds up; mining fatigue follows when it ends. |
| Health Boost | east | Health Boost up to level II for about three minutes. |
| Heat ward | south-south-east | Fire resistance; frost builds half again as fast in powder snow and freezing hurts half again as much. |
| Invisibility | west-south-west | Invisibility for about three minutes. |
| Levitation | east-north-east | Levitation for about ten seconds. |
| Mining Fatigue | south-west | Mining Fatigue up to level II for about thirty seconds. |
| Nausea | southwest | Nausea for about thirty seconds. |
| Night vision | north | Night Vision for about five minutes. |
| Poison | south-west | Poison up to level II, drunk or thrown; a tool soaked in it carries it into its blows. |
| Quench | north-west | Hot machines within five blocks and hot workpieces in your pack lose heat four times as fast; frost builds a third faster in powder snow. See [Heat](Heat.md). |
| Radiation ward | south-south-west | A little over half of the [radiation](Radiation.md) dose gets through; every heal lands at three fifths. |
| Regeneration | east-north-east | Regeneration up to level II for about forty-five seconds. |
| Second wind | north-north-east | Stamina refills faster and after a shorter pause; when it ends, stamina does not refill at all for a few seconds. |
| Slipstream | east-north-east | Starting a sprint gives a two-second burst of speed (half as fast again per level) with a dust wake behind you; the burst comes back only after a rest of three seconds off the sprint. When it ends, slowness drags at you for five seconds per level. |
| Smelter's blood | south | A bare hand holds a piece 150 Tu hotter before it hurts; swinging and digging run 15% slower. |
| Springheel | north-east | Jumps carry further, and a landing from a fall springs you back up by a fifth of the fall speed while a third of the fall damage gets through; sneak to land dead. When it ends, slowness drags at your legs for a few seconds. |
| Static ground | south-east | Only two fifths of electric shock damage gets through; metal held in either hand warms steadily. |
| Steady hand | south | Halves a gun's spread and camera kick. |
| Stoneskin | south-south-east | Damage taken falls to two fifths (a third at level II) and knockback is resisted; the body is heavy: movement and attack speed fall a fifth per level. About ninety seconds. |
| Strength | north | Strength up to level II for about ninety seconds. |
| Thornskin | east-south-east | A creature that hits you in melee takes a quarter of the damage you took (half at level II, at most 6 per hit); you move 8% slower per level. |
| Water Breathing | south | Water Breathing for about three minutes. |
| Weakness | southwest | Weakness up to level II for about ninety seconds. A tool soaked in it carries it into its blows. |
| Wither | south-south-west | Wither up to level II for about thirty seconds. A tool soaked in it carries it into its next two blows. |

## Mortar

The Mortar is the bowl and pestle built into the stand, where plants are crushed before they go into the water. A crushed plant gives the water more surface than a whole one, so more of its curve reaches the path.

### Crafting

```recipe
feedback:mortar
```

The Mortar item is an ingredient of the Brewing Stand. Crushing happens in the stand's bowl.

### Using it

Open a Brewing Stand. The grinding bowl sits at the right end of the bench.

1. **Put plants in.** Click the bowl with a plant on the cursor. Left or right click puts in one at a time. Or Ctrl-click a plant in your inventory. Up to 8 plants can be out at once, in the bowl or loose on the bench. Anything that is not a plant is ignored.
2. **Watch them fall.** Plants drop into the bowl and bounce about under a little gravity.
3. **Carry a plant.** Left-click and hold on a plant to carry it. Release to drop it or throw it. A plant can be let go anywhere on the left side, map or bench. It falls and lies on the bench top, the pot's rim or the bowl's lip, or drops into the bowl. Tall flowers fall straight down from where you let go.
4. **Smash.** Grab the pestle anywhere on it. It is one solid stone block and heavy. Pound it down fast onto a plant to smash it. A hard fall when you let go over a plant also counts. Only the pestle's own movement crushes a plant: one that falls on a resting pestle is not crushed.
5. **Grind.** While the pestle is pressed on a plant, rub it side to side to grind. Gentle rubbing gives a finer, more precise crush.
6. **Read the progress.** Each plant shows its crushed percentage at its foot, beside a shrinking icon with a gold arc.
7. **Take plants out.** Drag a plant onto the inventory side to take it out at its current crushed percentage. Closing the screen returns everything, each plant with its percentage. A crushed plant can be put back in and ground further. The percentage a plant leaves with is limited by how long it sat in the bowl: it gains at most 5% a tick (a whole plant takes at least a second).

Crushed percentages move in 5% steps. Stacks with different percentages do not merge. Anything that has been ground shows **Ground N%** in its tooltip, wherever it is.

Plants are drawn at their real size in the bowl. A flower is about as big as the pestle, and a tall flower (sunflower, lilac, rose bush, peony) stands taller than it. Tall flowers are the heaviest of them.

Every plant in the bowl shows its path on the [map](#the-map), as a preview, and a loose plant shows its path while the mouse is on it. Each path lengthens as you grind its plant, and it disappears when you take the plant out.

#### The heap

Each plant breaks into single-pixel grains in its own colors, taken from the plant itself: a rose bush gives red petals and green leaves, a fern green fronds. Every grain falls under its own gravity from where you grind, slides off other grains and settles into the curved floor of the bowl, so the crushed matter fills the bowl from the bottom up. Each grain belongs to its plant: take the plant out and its grains leave with it. As the plant's icon shrinks the grains pile up, and a plant ground to 100% is only its grains: press on the grains to pick the plant up and carry it out of the bowl. Its grains stay in the bowl until you put the plant into your inventory, and then they all leave together. The pestle is solid to the sand: grains rest on it, pounding it into the pile plows the sand aside, and dragging it bulldozes the heap. A hard blow of the pestle kicks a few grains up. In your inventory a ground plant keeps its normal icon and its **Ground N%** line.

### Hard and soft plants

Hard materials, such as crystals and minerals, barely respond to rubbing and need hard smashes. Soft herbs grind easily.

### How it works

The crushed percentage and the pot's heat when the plant goes in decide how much of the plant's curve the path covers. A whole plant in a hot pot covers the first 30%; a fully ground one covers all of it. See [The map](#the-map) for the path itself.

## Trivia

The brewing stand is a homage to *Potion Craft: Alchemist Simulator* by niceplay games. The map, the path each plant draws, and the bench of tools all take after it. The art and code are Feedback's own.
