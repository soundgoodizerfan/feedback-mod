# Overview: Ars Nouveau Integration

**Optional.** With Ars Nouveau installed, Feedback adds a gauge, five blocks, a spell gun part and a set of glyphs, and changes the Smelt glyph and the Enchanting Apparatus.

## Blocks and instruments

- [Source Gauge](Source_Gauge.md): a sensor for Source stores.
- [Spell Receiver](Spell_Receiver.md): a target that reports the spell that strikes it.
- [Source Hearth](Source_Hearth.md): a flame fed by Source.
- [Thermal Sourcelink](Thermal_Sourcelink.md): makes Source from heat.
- [Radiant Sourcelink](Radiant_Sourcelink.md): makes Source from radiation.
- [Resonant Sourcelink](Resonant_Sourcelink.md): makes Source from shaft power.

The Volcanic Sourcelink has no crafting recipe.

The [Source Tuner](Source_Tuner.md) puts an inscribed spell on a gun's rounds ([Spell Guns](Spell_Guns.md)).

The Ars guide book carries nine entries about Feedback.

## Glyphs

| Glyph | Mana | What it does |
|---|---|---|
| [Invert](Invert.md) | 15 | augment: the effect before it does the opposite |
| [Carve](Glyph_of_Carve.md) | 5 | cuts a mote out of a block |
| [Gauge](Glyph_of_Gauge.md) | 5 | reads a block with the instruments you carry |
| [Irradiate](Glyph_of_Irradiate.md) | 30 | gives a radiation dose |
| [Magnetize](Glyph_of_Magnetize.md) | 20 | drags or repels magnetic metal and pushes off diamagnetic matter |
| [Miasma](Glyph_of_Miasma.md) | 25 | takes up, releases or makes fume clouds |
| [Pressurize](Glyph_of_Pressurize.md) | 15 | puts air into a tank |
| [Shroud](Glyph_of_Shroud.md) | 30 | makes a ball with no air to breathe or burn |
| [Siphon Heat](Glyph_of_Siphon_Heat.md) | 15 | moves heat between two targets |
| [Strike](Glyph_of_Strike.md) | 10 | hammers at a distance |
| [Threshold](Glyph_of_Threshold.md) | 5 | stops the spell unless the target is hot enough |
| [Torque](Glyph_of_Torque.md) | 10 | speeds up or brakes a rotation network, or spins a creature |
| [Unstable Hop](Glyph_of_Unstable_Hop.md) | 25 | teleports the target a random way |
| [Weather](Glyph_of_Weather.md) | 15 | ages copper and corrodes metal gear |
| [Weld](Glyph_of_Weld.md) | 15 | welds two blocks |

Where these spells harm or move another player, they follow the server's PvP and team settings. A caster under a [Quell](Enchanting_Table.md#effects) effect casts no Ars Nouveau spell.

## Lightning

Ars Nouveau's **Lightning** glyph deals more damage to a target with wet feet or metal armor. Cast at an electrical block other than a source, it also delivers a [power](Electricity.md) packet into it: LV, one band higher for each Amplify, up to EHV.

## Smelt

Ars Nouveau's **Smelt** glyph delivers a dose of [heat](Heat.md) from a spell flame, shared among everything it strikes. Nothing is heated past the flame's temperature.

| Struck | Effect |
|---|---|
| Block with a temperature, such as a vessel | warms |
| Block holding items | the items warm and [cook](Heat.md#cooking-outside-a-vessel) |
| Dropped items near the spot | warm and cook |
| Creature | is burned |
| Ice and snow | melt |
| Flammable block | a fire is lit on the struck face, if the flame is hot enough |

A [Skillet](Skillet.md), [Stockpot](Stockpot.md), [Brewing Stand](Brewing_Stand.md), [Drying Rack](Drying_Rack.md), [Pressure Vessel](Pressure_Vessel.md) or [Magma Head](Magma_Drill.md) struck by the spell is left alone.

| Augment | Effect |
|---|---|
| Amplify | more heat from a hotter flame |
| Dampen | less heat from a gentler flame |
| AOE | a wider area, sharing the heat |
| Pierce | reaches deeper, sharing the heat |
| Sensitive | heats only dropped items |
| [Invert](Invert.md) | takes heat out: blocks and items cool, to below room temperature for blocks with a temperature, water sources freeze, fire goes out, creatures are put out and chilled |

## Enchanting Apparatus

The Enchanting Apparatus works on a book catalyst only. The enchanted book it makes turns into a [rite](Enchanting_Table.md#rites). Ars Nouveau's three enchantments are attunements: Mana Boost is [**Well**](Enchanting_Table.md#mana-words), Mana Regen is [**Font**](Enchanting_Table.md#mana-words) and Reactive is [**Reactive**](Enchanting_Table.md#reactive).

## Enchanter's Sword blade

The **Enchanter's Sword** converts to a modular sword with the Enchanter's Sword [relic](Relics.md) blade, and the blade can also be [made](Relics.md#obtaining) at an enchanting apparatus. A modular weapon with this blade is scribed at an Ars Nouveau Scribe's Table, by the same rules as the Enchanter's Sword: put the weapon on the table, then use a spell book on the table while sneaking, or use a spell parchment or a Manipulation Essence on it.

A blow with a scribed modular weapon in the main hand casts its spell on the target, at the spell's Ars mana cost.

## Mage armor and other items

- A Feedback armor piece with a part made of **Magebloom Fiber** counts as Ars's own armor. It gives the max mana and mana regeneration of its tier, and its perks work while worn. The sorcerer, arcanist and battlemage pieces convert to modular armor in Magebloom Fiber and keep their perks. A converted piece looks like the original, worn and as an inventory icon, in the color it had when converted; dyeing it does not recolor it. The look belongs to the [plate](Armor.md#making-the-piece), and fittings show over it. Accents and armor trims do not show on the original piece.
- Right-clicking a Potion Jar with a Feedback bottle pours its one effect in as the matching vanilla potion and returns a glass bottle.
- A **Wixie Charm** makes a wixie brew into Potion Jars the way a brewing stand does, without the stand. A bottle taken out of a jar by hand becomes a Feedback bottle holding the potion's first effect, fresh and in water. A bottle moved by an automated line stays the vanilla potion until it is picked up.
- Source Gem, Sourcestone, Archwood, Magebloom Fiber and the Wilden Horn, Spike and Wing count as materials. Ars's spell damage counts as magic, so the [deflector bracer shell](Accessories.md#deflector-shell) turns it.

## Elemental protection

Armor whose plate material is [null](Materials.md#null-materials) for an [attunement element](Enchanting_Table.md#elements-and-capacity) takes 7.5% off Ars Nouveau damage of that element or its mirror side, and a full set at most 30% (see [Elemental protection](Armor.md#elemental-protection)).

| Damage | Ars Nouveau damage |
|---|---|
| Ember | flare |
| Stasis | frost |
| Loam | crush |
| Zephyr | windshear |

## Casts paid in mana

A ring or bangle [cast](Accessories.md#ring-and-bangle-casts) can be paid in Ars Nouveau mana instead of the wearer's experience. The stone's own experience store pays first. For the rest the cast takes 10 mana per point of experience it would cost, when the pool holds that much; a wearer short of mana pays in experience. With Iron's Spells 'n Spellbooks installed as well, [Ars 'n Spells](Mod_Ars_n_Spells.md) decides the pool: in its Ars-primary mode the cast bills Ars Nouveau, in every other mode Iron's. The server setting `useMana` in `feedback-jewels.toml` switches this on or off, and `manaPerExperience` sets the rate.

## Foods

These keep, spoil and feed by the [Food](Food.md) rules. **Carries** lists the compounds a food gives when eaten, and **Perks** are [food perks](Food.md#food-perks).

| Food | Carries | Perks | Hazard |
| --- | --- | --- | --- |
| Sourceberry | Sugar, Vitamins | Mana Flow |  |
| Mendosteen | Sugar, Vitamins | Second Wind |  |
| Bombegranate | Sugar, Vitamins | Blasting |  |
| Bastion Fruit | Sugar, Vitamins | Shielding |  |
| Frostaya | Sugar, Vitamins | Frostbite |  |

Source Berry Pie and Source Berry Roll are [dishes](Food.md#dishes-from-other-recipes).
