# Overview: Iron's Spells 'n Spellbooks Integration

**Optional.** With Iron's Spells 'n Spellbooks installed, armor linings carry mana, a sensor reads a caster's mana, its gear converts, and some of its gear exists as [relic](Relics.md) parts. The sensor is the [Ward Gauge](Ward_Gauge.md). With [Ars 'n Spells](Mod_Ars_n_Spells.md), mana is one pool.

## Spells and equipment

- [Mystic Field Manipulator](Mystic_Field_Manipulator.md): puts a spell on a gun's rounds ([Spell Guns](Spell_Guns.md)).
- [Nuclear Magic](Nuclear_Magic.md): the Nuclear school.
- [Utility Magic](Utility_Magic.md): spells that work on the world.
- [Nuclear Gear](Nuclear_Gear.md): a rune, an upgrade orb and a radiation lining.
- [Spellbook](Spellbook.md): modular casting gear.
- [Staff](Staff.md#casting): a staff casts, and takes a [Staff Focus](Staff.md#focus-frame-and-core) on either end or [both](Staff.md#ends).

The Iron's guide book carries entries on the Nuclear school and spell guns.

A caster under a [Quell](Enchanting_Table.md#effects) effect casts no Iron's spell, and Iron's own spell-casting mobs lose their casts the same way.

## Linings, casters and gear

- **Linings.** The [Armor Lining](Armor.md#lining-and-studs) part made of **Mithril** adds mana regeneration to the worn piece. Made of **Arcane Cloth** it adds spell resistance. The effect grows with the lining's stock count. The [Radiation-Lined Arcane Cloth](Nuclear_Gear.md#radiation-lined-arcane-cloth) lining also adds max mana.
- **Stagger.** A caster in the stagger state of [combat](Combat.md) loses the cast they were making or starting. Casting costs no stamina.
- **Converted gear.** The wizard, pyromancer, cryomancer, electromancer, archevoker, cultist, priest, shadowwalker, plagued, wandering magician and pumpkin sets convert to Arcane Cloth, the netherite mage set to Netherite and the paladin set to Wrought Iron. A converted piece keeps its mana and spell-power attributes, and looks like the original, worn (capes included) and as an inventory icon. The look belongs to the [plate](Armor.md#making-the-piece): it stays when the lining or fittings change and goes wherever that plate is built in. Fittings such as pauldrons show over it, accents and armor trims do not show on the original piece, and the wizard set shows the plate's dye.
- **Weapons.** The Magehunter, Spellbreaker, Amethyst Rapier and Keeper's Flamberge convert to a modular sword with the matching [relic](Relics.md) blade. They keep their spell resistance and cooldown attributes.
- Mithril, Arcane, Arcane Essence, Arcane Cloth and Bloody Vellum count as [materials](#materials). The school damage types count as magic, so the [deflector bracer shell](Accessories.md#deflector-shell) turns them, and the evocation damage is also parryable by a weapon.

## Materials

| Material | Kind | Iron's item | Hardness | Toughness | Yield strength | Density | Melts at (Tu) |
| --- | --- | --- | --- | --- | --- | --- | --- |
| **Arcane** | metal | Arcane Ingot | 6 | 70 | 8 | 9.4 | 1100 |
| **Bloody Vellum** | organic, a leather | Bloody Vellum | 0.8 | 10 | 1 | 0.95 | 300 |

Bloody Vellum is flammable and fibrous.

What a part of each holds of the seven [attunement elements](Enchanting_Table.md#elements-and-capacity), written side / mirror side:

| Material | Ember | Brine | Loam | Zephyr | Fulgur | Anima | Moros |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Arcane | 25/25 | 25/25 | 33/19 | 25/25 | 40/13 | 25/25 | 13/40 |
| Mithril | 19/32 | 25/25 | 33/19 | 40/13 | 40/13 | 40/13 | 13/40 |
| Arcane Cloth | 38/14 | 17/34 | 26/24 | 33/19 | 33/19 | 33/19 | 13/40 |
| Bloody Vellum | 36/16 | 40/13 | 19/33 | 25/25 | 25/25 | 13/40 | 25/25 |

Their [mana capacity and flow](#mana-capacity-and-flow) are set figures.

## Mana capacity and flow

A material also has a **mana capacity** and a **mana flow**. Both are **10** for a material in the middle of every pair and rise with its average [lean](Materials.md#attunement-capacity) over the seven pairs, up to **50** for a full lean on all of them. A null pair counts as the middle. These materials have set figures:

| Material | From | Mana capacity | Mana flow |
| --- | --- | --- | --- |
| Source Gem | [Ars Nouveau](Mod_Ars_Nouveau.md) | 45 | 24 |
| Arcane | Iron's Spells | 40 | 36 |
| Mithril | Iron's Spells | 38 | 45 |
| Bloody Vellum | Iron's Spells | 36 | 22 |
| Thaumium | [Thaumaturge](Mod_Thaumaturge.md#thaumium) | 35 | 30 |
| Arcane Cloth | Iron's Spells | 30 | 28 |

Mana capacity sets the mana a [Spellbook](Spellbook.md#covers) cover stores. Mana flow sets what a [spellbook clasp](Spellbook.md#optional-parts) does for mana regeneration and a [staff rod](Staff.md#casting) for spell cooldowns.

JEI's **Magic Figures** tab shows a material's mana capacity and flow under its bars, and its **best spell school**: the school its capacities favor, or *none* if no school's side holds more than 25.

## Elemental protection

Armor whose plate material is [null](Materials.md#null-materials) for an [attunement element](Enchanting_Table.md#elements-and-capacity) takes 7.5% off Iron's Spells damage of that element or its mirror side, and a full set at most 30% (see [Elemental protection](Armor.md#elemental-protection)).

| Damage | Iron's Spells school |
|---|---|
| Ember | fire |
| Stasis | ice |
| Loam | nature |
| Fulgur | lightning |
| Anima | holy, poison cloud |
| Eidolon | blood, blood cauldron |
| Moros | eldritch, dragon's breath pool |
| Thelema | evocation, ender |

## Alchemist Cauldron

The **Alchemist Cauldron** and the [Blood Cauldron](#blood-cauldron) work at a rate set by the [temperature](Heat.md#fire-temperature) that reaches them, from any heat source:

- At **100 Tu** (water boils) or below, nothing happens.
- Above 100 Tu the rate rises evenly with the temperature.
- At **760 Tu**, a [Campfire](Campfire.md), it is Iron's own speed.
- The limit is twice that speed, reached at **1420 Tu**.

The Alchemist Cauldron boils its liquid and brews by this rate. An item takes 5 seconds at a campfire's heat, about 6.6 seconds over a magma block and about 3 seconds over lava.

## Blood Cauldron

The **Blood Cauldron** harms the creature inside it and collects its blood. The temperature sets how often, by the same rule as the [Alchemist Cauldron](#alchemist-cauldron): once a second at a campfire's heat. More hits give blood in proportion, and each hit does the same damage.

An ordinary cauldron with a creature in it turns into a Blood Cauldron by the same rule, at half that pace.

## Relic parts

Eleven [relic](Relics.md) parts carry the abilities of Iron's gear. Parts that Iron's makes by crafting or smithing are made the same way here, with Weapon Parts where Iron's uses them:

- **Amethyst Rapier** blade: crafted with an amethyst shard in the top right and center, a chain in the middle left and bottom center, and Weapon Parts at the bottom left.
- **Spellbreaker** blade: crafted with a Mithril Ingot in the top right and center, a diamond in the middle left and bottom center, and Weapon Parts at the bottom left.
- **Boreal Blade** blade: crafted with a Mithril Ingot in the top right, an Ice Venom Vial in the middle left and bottom center, ice in the center and Weapon Parts at the bottom left.
- **Twilight Gale** blade: crafted with a Mithril Ingot in the top right, a Twilight Gale crystal in the top center and middle right, Weapon Parts in the center and a Bottle o' Lightning at the bottom left.
- **Infernal Sorcerer** chestplate plate: crafted with a Pyrium Ingot in both top corners, a Pyromancer Chestplate in the center with Mithril Weave on each side of it, and a Divine Soulshard at the bottom.
- **Hellrazor** sickle head: smithed from a Decrepit Scythe with a Pyrium Ingot and a Timeless Slurry template.
- **Legionnaire Flamberge** blade: smithed from a Keeper's Flamberge with a Pyrium Ingot and a Timeless Slurry template.

Four have no Iron's recipe and are made at the [Engineering Table](Engineering_Table.md) with a hammer and a file in the hand tool slots. A hard plate is any plate of hardness 10 or more.

- **Misery** blade: a steel plate, an Arcane Ingot and a wither skeleton skull in a column from top to bottom.
- **Magehunter** blade: a Mithril Ingot at the top, a Mithril Ingot on each side of a hard plate in the middle row, and Weapon Parts at the bottom.
- **Keeper's Flamberge** blade: a hard plate at the top, a hard plate on each side of an Arcane Ingot in the middle row, and Weapon Parts at the bottom.
- **Tarnished Crown** circlet band: a gold plate, an Arcane Ingot and a gold plate across the top, with a wrought iron plate under each gold plate.

A found Misery, Boreal Blade or Legionnaire Flamberge converts to a modular sword with the relic blade, a Twilight Gale to a trident, a Hellrazor to a scythe, a Tarnished Crown to a circlet and an Infernal Sorcerer Chestplate to a chestplate. Each converted piece is one fixed build with its shape, parts, materials and dyes set: the Tarnished Crown is a [circlet](Accessories.md#circlet) in a pointed crown shape, worn in a curio slot, set with a quartz stone; the Infernal Sorcerer is a robe with a red leather lining, a brass trim and bronze pauldrons. The converted swords, trident and scythe are likewise fixed builds. Each relic part holds 43/10 Moros and 25/25 of every other [attunement element](Enchanting_Table.md#elements-and-capacity), written side / mirror side.

| Relic | Perks |
|---|---|
| Hellrazor | **Hellfire:** holds the Raise Hell spell at level 3 |
| Misery | **Skullfire:** holds the Wither Skull spell at level 8 |
| Boreal Blade | **Rime:** holds the Frostbite spell at level 3 |
| Twilight Gale | **Volt:** holds the Volt Strike spell at level 5. **Gale:** a thrown spear |
| Legionnaire Flamberge | **Guard:** +3 armor while held |
| Tarnished Crown | Worn: +120 max mana, +25% mana regeneration, -15% attack damage |
| Infernal Sorcerer | Worn: +120 max mana, +10% spell power, +1 armor, **Immolate** |

- **Spells** are cast as Iron's own: they use your Iron's mana and Iron's cooldowns. A found weapon that already holds spells keeps them. The spells work in a wielder's hand only; a machine head casts nothing.
- **Gale:** hold use for a moment and let go to throw Iron's spear, which hits with the weapon's attack damage. The weapon stays in your hand, takes 1 wear and rests 10 seconds before the next throw.
- **Immolate:** while the chest piece is worn, your Iron's fire magic adds a stack of Iron's Immolation to what it hurts.
- The mana of a worn Tarnished Crown and a worn Infernal Sorcerer chest piece adds up.

## Casts paid in mana

A ring or bangle [cast](Accessories.md#ring-and-bangle-casts) can be paid in Iron's mana instead of the wearer's experience. The stone's own experience store pays first. For the rest the cast takes 10 mana per point of experience it would cost, when the pool holds that much; a wearer short of mana pays in experience. With Ars Nouveau installed as well, the mana comes from the pool [Ars 'n Spells](Mod_Ars_n_Spells.md) prefers. The server setting `useMana` in `feedback-jewels.toml` switches this on or off, and `manaPerExperience` sets the rate.

## Creatures

Iron's Spells creatures count as the body types that suit them, as vanilla mobs do. This sets their body heat in a [thermal view](Exosuit.md#thermal-view) and whether they breathe.
