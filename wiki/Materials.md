# Materials

An item's **material** decides how it behaves in machines, magnets and guns: how hard it is, how dense, whether it is magnetic, how strong. Materials come in kinds, each with a page. This page covers what holds for all of them.

## Kinds

| Kind | Holds |
| --- | --- |
| [Metal](Metals.md) | metals and alloys |
| [Metalloid](Metalloid_Materials.md) | silicon and boron |
| [Mineral](Mineral_Materials.md) | rocks and ore minerals, graphite, saltpeter and sulfur |
| [Crystal](Crystal_Materials.md) | gems, quartz and crystalline ores |
| [Ceramic](Ceramic_Materials.md) | brick, concrete, alumina and ceramic |
| [Glass](Glass_Materials.md) | glasses and obsidian |
| [Granular](Granular_Materials.md) | soils, sands, powders and slags |
| [Fluid](Fluid_Materials.md) | liquids and gases |
| [Polymer](Polymer_Materials.md) | plastics, rubbers and amber |
| [Composite](Composite_Materials.md) | plates mixed or laminated from other materials |
| [Adhesive](Adhesive_Materials.md) | collagen glue |
| [Organic](Organic_Materials.md) | woods, bone, leather and cloth |
| [Animal](Animal_Materials.md) | meat, eggs and hides |
| [Dairy](Dairy_Materials.md) | butter |
| [Dish](Dish_Materials.md) | soups and stews |
| [Dough](Dough_Materials.md) | dough and baked foods |
| [Flower](Flower_Materials.md) | flowers |
| [Fruit](Fruit_Materials.md) | fruits and berries |
| [Fungus](Fungus_Materials.md) | mushrooms, fungi and sculk |
| [Grain](Grain_Materials.md) | wheat, rice, corn and soybeans |
| [Herb](Herb_Materials.md) | grasses, ferns, vines and other plants |
| [Seafood](Seafood_Materials.md) | fish |
| [Vegetable](Vegetable_Materials.md) | vegetables, roots and seasonings |

## Amounts: Qu

Amounts of metal and other stuff are counted in **Qu**. See [Units](Units.md#amount-qu).

## What the figures do

- **Hardness** (in St: copper 4, iron 8, steel 15, netherite 130) decides what can shape a metal. A blow weaker than the hardness, or a cutting tool not harder than the metal, does nothing. Above that, each blow does **strength of the blow ÷ hardness** in work. See [Metalworking](Metalworking.md). It also decides what a bullet goes through: see [Guns](Guns.md#hardness-glass-glancing-armor).
- **Density** (Mu per mB, water is 1) decides how heavy things are: bullets, guns, engines and vehicle plates. Dense bullets keep their energy.
- **Yield strength** (in St: steel is 12) decides how much pressure a gun chamber or a cartridge case holds, and how fast an engine can rev. A 9 mm chamber with a 3 mm wall holds 0.67 × yield strength in Pu. See [Gun Parts](Gun_Parts.md#the-chamber).
- **Melting point** is where a crucible melts it, and where a [Fuse](Fuse.md) wire or a pair of [tongs](Hazards.md#tongs) gives out. Stuff that melts above lava's 1200 Tu is fire resistant ([Lava](Lava.md)).
- **Magnetic** materials are pulled by the [Electromagnet](Electromagnet.md). How strongly is their [magnetism](#magnetism).

Electrical behavior is on the pages that use it: how much current a wire of each metal carries and how much each packet loses along it ([Copper Cable](Copper_Cable.md#how-much-it-carries), [Fuse](Fuse.md)), and how noble a metal is as an electrode ([Electrolytic Cell](Electrolytic_Cell.md#which-metal-plates)).

A material can carry a **permeability**: how fast a gas cell skinned in it lets gas through. A material without one is gas-tight. Ghast bladder has none; coated cloth seeps slowly.

"Stands" is the temperature a grip or glove can bear against your hand. See [Hazards](Hazards.md).

## Magnetism

Magnetism is how strongly a magnet takes a material, as a share of iron's. A weakly magnetic item drifts to an [Electromagnet](Electromagnet.md) more slowly. A weaker material also does less as the core or yoke of a magnet, as a [Magnetic Sear](Gun_Parts.md#fittings) or [Zoom Charge](Electric_Gun.md#fittings) core, and as cookware on an [Induction Stove](Induction.md#induction-stove). JEI's *Separation* card shows the figure. Other materials of Feedback and Minecraft are not magnetic.

| Material | Magnetism |
| --- | --- |
| Pure Iron, Rare-Earth Magnet | 100% |
| Wrought Iron | 97% |
| Steel, Hardened Steel, Tempered Steel | 90% |
| Cobalt | 82% |
| Iron Bloom | 80% |
| Cast Iron | 75% |
| High-Speed Steel, Hardened High-Speed Steel | 70% |
| Alnico, Invar | 60% |
| Netherite, Cast Netherite, Magnetite | 45% |
| Netherite Blend, Black Sand | 40% |
| Cermet | 35% |
| Nickel | 30% |
| Pentlandite, Bloomery Slag | 20% |
| Ilmenite | 15% |
| Monazite, Wolframite | 10% |

## Diamagnetism

**Diamagnetism** (0 to 1) is how strongly a material is pushed away by a magnet's field. It sets how hard an Electromagnet shoves a dropped item away, and how well a [Levitation Plate](Levitation.md#levitation-plate) or [Levitation Sleeve](Levitation.md#levitation-sleeve) made of it works.

| Material | Diamagnetism |
| --- | --- |
| Bismuth | 1 |
| Graphite | 0.9 |
| Gold | 0.2 |
| Silver | 0.15 |
| Lead | 0.1 |
| Cadmium | 0.1 |
| Zinc | 0.07 |
| Copper | 0.06 |

## Heat and other figures

JEI's *Material Stats* page also shows these figures:

- **Specific heat** (Wu/Mu/Tu): the work to warm one Mu of it by one Tu. High means it soaks up a lot of heat before it gets hot. A vessel's thermal mass is its walls plus what it holds, each by its mass and specific heat, so a full crucible heats slower than an empty one, and food warms at its own rate.
- **Melting heat** (Wu/Mu): the work to melt one Mu at its melting point, with no change in temperature. Melting takes it out of the vessel, so the pot cools while a charge melts.
- **Boiling heat** (Wu/Mu): the same at the boiling point.
- **Melt density** (Mu/mB): the weight of the melt. In a [layered melt](Casting.md#layered-melts) the densest sinks to the bottom.
- **Will not mix with**: the metals this one will not dissolve in as a melt. See [Layered melts](Casting.md#layered-melts).
- **Thermal expansion**: the share of its length a solid gains for each Tu it warms. Steel 0.000012, copper 0.0000165, aluminum 0.000023, soda-lime glass 0.000009, borosilicate glass 0.0000033, invar 0.0000012, silica glass and quartz glass 0.00000055. A [Telescope](Telescope.md#how-it-works) tube blurs by it when the tube is warmer or colder than the Overworld.
- **Hydrogen uptake and release temperature**: palladium, magnesium, titanium and titanium 6Al-4V soak up hydrogen and give it back when hot. See the [Hydride Bed](Hydride_Bed.md).
- **Shock limit** (Tu): glass, ceramic, brick, concrete and obsidian crack when dipped into a bath whose temperature differs from the part's by more than this. See [Thermal shock](Heat.md#thermal-shock). Obsidian 50, mud brick 60, glass, optical glass, uranium glass, terracotta and concrete 100, ceramic and glazed ceramic 120, brick 150, borosilicate glass 170, alumina and nether brick 200, silica glass and quartz glass 1000.
- **Refractive index**: how strongly a transparent material bends light. Glass 1.52, quartz 1.55, amber 1.55, ruby 1.77, diamond 2.42.
- **Transition** (Tu): the temperature at which a metal that remembers a shape returns to it. A [Thermal Valve](Valve.md#thermal-valve) reads it from its spring.
- **Toxicity**: how harmful it is swallowed, a log scale of the real lethal dose. 0 is harmless; each step is ten times deadlier.
- **pH**: shown on a fluid in the material stats and on the probe. Under 7 is an acid, over 7 a base, 7 neutral. A fluid that carries ions, an electrolyte, can fill a [Battery](Battery.md#the-electrolyte).
- **Corrosivity**: how hard an acid or a base burns flesh and eats metal on contact, its pH distance from neutral. 0 is neutral; a strong acid or a strong base is about 7. A [Fluid Caster](Fluid_Caster.md#what-the-stream-does) stream of it burns what it hits.
- **Shear thickening**: how much thicker it gets the faster it is pushed. Soul oil has it: a [pump](Pump.md) turned fast on it moves less and labors.

## Attunement capacity

Every material holds a **capacity** for each of the seven [attunement elements](Enchanting_Table.md#elements-and-capacity), once for the written side and once for the mirror side. A part holds what its material holds. A bullet's capacity also sets what a [spell gun](Spell_Guns.md#the-bullet) can cast. JEI's *Material Stats* shows the figures on a second card for each material, in seven rows named for both sides of an element, such as *Ember / Stasis*. The mirror side [names](Enchanting_Table.md#elements-and-capacity) are on the Enchanting Table page.

The materials below have set figures, written side / mirror side:

| Material | Ember | Brine | Loam | Zephyr | Fulgur | Anima | Moros |
|---|---|---|---|---|---|---|---|
| Gold | 35/25 | 25/25 | 15/40 | 25/25 | 50/25 | 45/25 | 10/25 |
| Silver | 20/20 | 20/20 | 20/20 | 20/20 | 50/20 | 50/35 | 35/20 |
| Copper | 25/10 | 25/10 | 10/10 | 10/10 | 45/10 | 10/10 | 10/10 |
| Pure Iron | 15/15 | 15/15 | 40/15 | 15/25 | 30/35 | 15/15 | 15/15 |
| Cast Iron | 10/10 | 10/10 | 25/10 | 10/25 | 10/20 | 10/10 | 10/10 |
| Wrought Iron | 15/15 | 15/15 | 40/15 | 15/30 | 30/40 | 15/15 | 15/15 |
| Steel, tempered and hardened too | 10/10 | 10/10 | 45/10 | 10/30 | 25/10 | 10/10 | 10/10 |
| Lead | 10/10 | 10/10 | 10/10 | null | 10/10 | 10/35 | 35/5 |
| Bronze | 10/10 | 30/10 | 35/10 | 10/10 | 10/10 | 10/10 | 10/10 |
| Brass | 10/10 | 25/10 | 10/10 | 25/10 | 30/10 | 10/10 | 10/10 |
| Netherite and Cast Netherite | 55/20 | 20/20 | 55/20 | 20/45 | 20/20 | 20/30 | 20/20 |
| Diamond | 10/10 | 10/35 | 50/10 | 10/40 | 10/10 | 10/10 | null |
| Quartz | null | 15/15 | 15/15 | 15/15 | 35/15 | 15/15 | 10/12 |
| Amethyst | 15/15 | 15/15 | 15/15 | 30/15 | 15/15 | 30/15 | 10/12 |
| Emerald | 15/15 | 15/15 | 15/15 | 15/15 | 15/15 | 45/15 | 35/15 |
| Echo shard | 10/10 | 10/10 | 10/10 | 10/10 | 10/10 | 10/35 | 10/30 |
| Blaze rod | 70/10 | 10/10 | 10/10 | 30/10 | 10/10 | 10/10 | 10/10 |
| Breeze rod | 10/10 | 10/10 | 10/10 | 70/35 | 10/10 | 10/10 | 10/10 |
| Leather | 20/20 | 20/20 | 20/40 | 30/20 | 20/20 | 50/20 | 20/20 |
| Wood and the species woods (oak, spruce, birch, jungle, acacia, dark oak, mangrove, cherry) | 20/20 | 35/20 | 20/20 | 30/20 | 20/20 | 45/20 | 20/20 |
| Bamboo | 15/15 | 15/15 | 15/15 | 45/15 | 15/15 | 40/15 | 15/15 |
| Wool | 15/15 | 15/15 | 15/15 | 45/20 | 15/15 | 40/15 | 15/15 |
| Stone | 10/10 | 10/10 | 35/10 | 10/25 | 10/10 | null | 10/10 |
| Bone | 15/15 | 15/15 | 30/15 | 15/15 | 15/15 | 15/50 | 15/15 |
| Ender pearl | 10/10 | 10/10 | 10/10 | 10/35 | 10/10 | 10/10 | 60/10 |
| Slime | 15/15 | 50/15 | 15/15 | 40/15 | 15/15 | 15/15 | 15/15 |
| Honey | 15/15 | 55/15 | 15/15 | 15/15 | 15/15 | 35/15 | 15/15 |
| Prismarine | 10/10 | 60/10 | 10/10 | 10/10 | 10/10 | 10/10 | 25/10 |
| Ice | 10/55 | 10/35 | 10/10 | 10/10 | 10/10 | 10/10 | 10/10 |
| Blue ice | 10/70 | 10/40 | 10/10 | 10/10 | 10/10 | 10/10 | 10/10 |
| Glowstone | 45/10 | 10/10 | 10/10 | 10/10 | 10/10 | 10/10 | 30/20 |
| Redstone | 10/10 | 10/10 | 10/10 | 10/10 | 60/30 | 10/10 | 10/10 |
| Lapis lazuli | 15/15 | 15/15 | 15/15 | 15/15 | 25/15 | 30/15 | 10/12 |
| Sculk | 10/10 | 10/10 | 10/10 | 10/10 | 10/10 | 45/10 | 10/20 |
| Water | 10/35 | 40/10 | 10/10 | 10/10 | 10/10 | 10/10 | 10/10 |
| Crude, heavy and creeper oil | 10/10 | 10/40 | 10/10 | 10/10 | 10/10 | 10/10 | 10/10 |
| Soul oil | 10/10 | 10/40 | 10/10 | 10/10 | 10/10 | 10/28 | 10/10 |

Every other material takes its capacities from its figures, between **10** and **40** a side:

| Element | Written side rises with | Mirror side rises with |
|---|---|---|
| Ember | melting point | specific heat and melting heat |
| Brine | corrosion resistance | low friction |
| Loam | toughness, yield strength and hardness | ductility |
| Zephyr | lightness | an ordered structure (crystals, the harder the more) or magnetism |
| Fulgur | electrical conductivity | electrical insulation, more at a higher voltage rating; a poor conductor with no rating holds a little |
| Anima | being living matter: woods, plants, foods and animal stuff | soul: soul sand, soulwood, soul oil and soul resin |
| Moros | corroding easily, being loose (granular) or porous | being a crystal, or less so a glass; a radioactive material holds at least **20** Thelema, rising with its dose rate to **40** at uranium's |

An alloy or mixture containing a material with set figures takes its constituents' capacities in proportion, and any remainder from its own figures.

### Null materials

A material that is **null** for an element holds 0 of both its sides, so every level written there on a part of it is [load past capacity](Enchanting_Table.md#writing-past-capacity). As an armor plate it gives [elemental protection](Armor.md#elemental-protection) against modded magic damage of both sides. JEI's *Material Stats* shows *null* in that element's row.

| Element / mirror side | Null materials |
|---|---|
| Ember / Stasis | quartz |
| Brine / Oleum | glass |
| Loam / Plastos | obsidian |
| Zephyr / Desmos | lead |
| Fulgur / Obex | argon |
| Anima / Eidolon | stone |
| Moros / Thelema | diamond, graphite, coal, charcoal |

## Mana capacity and flow

With [Iron's Spells](Mod_Irons_Spells_n_Spellbooks.md) gear, a material also has a **mana capacity** and a **mana flow**. Each is the average of all its [attunement capacities](#attunement-capacity), both sides of every element, except for these materials:

| Material | From | Mana capacity | Mana flow |
| --- | --- | --- | --- |
| Source Gem | [Ars Nouveau](Mod_Ars_Nouveau.md) | 45 | 24 |
| Arcane | [Iron's Spells](Mod_Irons_Spells_n_Spellbooks.md#materials) | 40 | 36 |
| Mithril | Iron's Spells | 38 | 45 |
| Bloody Vellum | Iron's Spells | 36 | 22 |
| Thaumium | [Thaumaturge](Mod_Thaumaturge.md#thaumium) | 35 | 30 |
| Arcane Cloth | Iron's Spells | 30 | 28 |

Mana capacity sets the mana a [Spellbook](Spellbook.md#covers) cover stores. Mana flow sets what a [spellbook clasp](Spellbook.md#optional-parts) does for mana regeneration and a [staff rod](Staff.md#casting) for spell cooldowns.

## Neutrons

In a [Fission Reactor](Fission_Reactor.md) a material meets neutrons in one of three ways:

- **Fuel.** Uranium and thorium rods make the chain ([Nuclear Fuel](Nuclear_Fuel.md)).
- **Moderator.** [Graphite](Mineral_Materials.md#graphite) slows neutrons, so fuel beside a [Graphite Moderator](Fission_Reactor.md#graphite-moderator) runs hotter.
- **Absorber.** Cobalt (strongest), tungsten and lead soak neutrons up when loaded into a [Control Rod Assembly](Control_Rod.md).

The walls of the reactor shell must be dense: density 7 or more.

## Dust

Dust is the finest form: a material ground or shattered to grains. Nearly every material has one (not blaze rod, breeze rod, ice, blue ice, ancient debris, ghast tear, ender pearl, echo shard, sugar, pepper, fuel rods or purpur). Brittle stock (a mineral, crystal, ceramic, glass or gem) grinds to dust in the [Rolling Mill](Rolling_Mill.md#grinding-to-dust); a ductile metal's dust comes from an [Atomizing Mold](Casting.md#atomizing-mold).

Dust reacts and melts faster than a lump or ingot of the same material. A finer form shortens the hold of any reaction that takes more than one form (roasting pyrite, carburizing cast iron to steel), and JEI's thermal card shows the hold for the form on display. It also has costs:

- **Metal dust burns off.** Dust melted in an open vessel above the metal's oxidation temperature loses part of its metal to oxide; the finer the dust, the more. A sealed vessel loses none, and so does a vessel standing where the air has no oxygen ([The Gap](The_Gap.md#vacuum-refining)).
- **Toxic dust throws a fume.** A batch of a toxic dust that finishes in an open vessel lets a [fume cloud](Hazards.md#fume-clouds) go.
- **Combustible dust flashes.** Fine dust of a fuel such as coal or sulfur in an open vessel at or above its ignition temperature flashes: the stack is lost and the air above the vessel catches fire.

## Reading the figures

JEI's **Material Stats** page shows every figure a material has (kind, XP top level, XP capacity, XP conductance, XP leak, oxygen share, hardness, density, heat (including specific, melting and boiling heat), toxicity, corrosivity, shear thickening, strength, electrical, and for foods moisture, fat, fiber, germs and toxin in Qu, with its compounds and perks). Figures that are zero are left out, and hovering a row says what it means. Hardness, density, melting point, service temperature, thermal conductivity, toughness, yield, friction and flame temperature carry a word beside the figure (low, middling or high, against the range across all materials); holding `Ctrl` while hovering gives the edges. A material that skins gas cells also shows its permeability.

Some materials also carry a **[perk](Material_Perks.md)**: what they do to whatever a weapon made of them hits.

With the Thaumaturge mod installed, material items also carry aspects; see [Thaumaturge](Mod_Thaumaturge.md).
