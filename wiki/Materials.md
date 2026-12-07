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

## Dyeing cloth parts

A part made of cloth, wool, arcane cloth, radiation lined cloth, manaweave, phantom ripstop, polyester, aramid or leather takes dye. Put the part in the crafting grid with one or more vanilla dyes, in any arrangement, to get the part back in the new color. Several dyes blend their colors the way they do on leather armor. A part that is already dyed counts as one more input to the blend, so dyeing it again shifts its color. Coated cloth and carbon fiber cannot be dyed.

The color stays on the part when it is built into a tool, curio, shield, bed or gun, and tints the cloth part's sprite.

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

JEI's *Material: Thermal* and *Material: Chemical* tabs also show these figures:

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

Every material stands somewhere on each of the seven [attunement element](Enchanting_Table.md#elements-and-capacity) pairs: a written side and a mirror side, such as *Ember* and *Stasis*. Its **lean** on a pair runs from **100** toward the mirror side, through **0** in the middle, to **100** toward the written side. The mirror side [names](Enchanting_Table.md#elements-and-capacity) are on the Enchanting Table page.

The lean sets the **capacity** the material holds on each side of the pair, and its **grain** for a side: how readily that side's magic changes the material. In the middle both sides hold **25**. A lean adds up to **30** to the side it points to, to at most **55**, and takes the other side down in proportion, to **0** at a full lean. A part holds what its material holds. Copper has grain for Fulgur because it already conducts. See [Grain](Enchanting_Table.md#grain) for what it does to an attunement. A bullet's capacity also sets what a [spell gun](Spell_Guns.md#the-bullet) can cast.

JEI's **Magic Figures** tab has a card for each material with a bar for each pair, split where the material leans. Hovering a bar reads the lean and what each side holds. Under the bars are the material's [mana capacity and flow](#mana-capacity-and-flow) and, with [Iron's Spells](Mod_Irons_Spells_n_Spellbooks.md) installed, the **best spell school**: the school its capacities favor, or *none* if no school's side holds more than 25.

Capacities of common materials, written side / mirror side:

| Material | Ember | Brine | Loam | Zephyr | Fulgur | Anima | Moros |
|---|---|---|---|---|---|---|---|
| Gold | 33/19 | 25/25 | 0/55 | 33/19 | 40/13 | 40/13 | 19/33 |
| Silver | 23/28 | 33/19 | 18/33 | 25/25 | 40/13 | 48/6 | 25/25 |
| Copper | 33/19 | 33/19 | 6/48 | 25/25 | 55/0 | 33/19 | 33/19 |
| Pure Iron | 33/19 | 25/25 | 40/13 | 19/33 | 19/33 | 25/25 | 40/13 |
| Cast Iron | 33/19 | 25/25 | 40/13 | 19/33 | 19/33 | 25/25 | 33/19 |
| Wrought Iron | 33/19 | 25/25 | 48/6 | 19/33 | 19/33 | 25/25 | 33/19 |
| Steel, tempered and hardened too | 20/32 | 25/25 | 48/6 | 13/40 | 33/19 | 25/25 | 33/19 |
| Lead | 13/40 | 25/25 | 6/48 | null | 13/40 | 19/33 | 48/6 |
| Bronze | 32/20 | 32/19 | 40/13 | 25/25 | 52/2 | 33/19 | 32/19 |
| Brass | 29/22 | 30/21 | 13/40 | 19/33 | 47/7 | 30/21 | 35/17 |
| Netherite and Cast Netherite | 40/13 | 25/25 | 55/0 | 13/40 | 26/24 | 19/33 | 32/19 |
| Diamond | 18/33 | 13/40 | 48/6 | 6/48 | 25/25 | 25/25 | null |
| Quartz | null | 25/25 | 26/24 | 19/33 | 37/15 | 25/25 | 19/33 |
| Amethyst | 19/33 | 19/33 | 26/24 | 13/40 | 19/33 | 33/19 | 13/40 |
| Emerald | 17/34 | 33/19 | 27/24 | 8/45 | 8/45 | 40/13 | 19/33 |
| Echo shard | 13/40 | 25/25 | 26/24 | 13/40 | 25/25 | 6/48 | 19/33 |
| Blaze rod | 55/0 | 25/25 | 26/24 | 40/13 | 33/19 | 25/25 | 35/17 |
| Breeze rod | 18/33 | 25/25 | 27/24 | 55/0 | 33/19 | 25/25 | 35/17 |
| Leather | 19/33 | 16/36 | 13/40 | 31/20 | 19/33 | 33/19 | 35/17 |
| Wood | 39/13 | 33/19 | 33/19 | 33/19 | 25/25 | 40/13 | 35/16 |
| Oak | 39/13 | 33/19 | 40/13 | 33/19 | 33/19 | 40/13 | 35/16 |
| Spruce | 19/33 | 33/19 | 33/19 | 33/19 | 25/25 | 40/13 | 36/16 |
| Birch | 33/19 | 33/19 | 33/19 | 33/19 | 25/25 | 40/13 | 36/16 |
| Jungle | 39/13 | 33/19 | 33/19 | 33/19 | 25/25 | 40/13 | 34/17 |
| Acacia | 33/19 | 33/19 | 33/19 | 33/19 | 25/25 | 40/13 | 35/17 |
| Dark oak | 39/13 | 33/19 | 40/13 | 33/19 | 25/25 | 40/13 | 35/17 |
| Mangrove | 39/13 | 40/13 | 33/19 | 33/19 | 25/25 | 40/13 | 31/20 |
| Cherry | 39/13 | 33/19 | 33/19 | 40/13 | 25/25 | 40/13 | 33/19 |
| Bamboo | 38/14 | 16/35 | 13/40 | 43/10 | 25/25 | 48/6 | 36/15 |
| Wool | 38/14 | 17/34 | 26/24 | 40/13 | 6/48 | 33/19 | 36/15 |
| Stone | 17/34 | 25/25 | 40/13 | 18/34 | 25/25 | null | 25/25 |
| Bone | 25/25 | 25/25 | 33/19 | 25/25 | 25/25 | 13/40 | 48/6 |
| Wither Bone | 25/25 | 25/25 | 33/19 | 25/25 | 25/25 | 6/48 | 55/0 |
| Ender pearl | 17/35 | 25/25 | 26/24 | 40/13 | 25/25 | 25/25 | 6/48 |
| Nether Star | 33/19 | 25/25 | 26/24 | 13/40 | 25/25 | 19/33 | 0/55 |
| Slime | 25/25 | 48/6 | 6/48 | 13/40 | 25/25 | 25/25 | 35/17 |
| Honey | 13/40 | 40/13 | 25/25 | 6/48 | 25/25 | 40/13 | 34/17 |
| Prismarine | 17/35 | 48/6 | 33/19 | 15/37 | 25/25 | 25/25 | 25/25 |
| Ice | 6/48 | 13/40 | 25/25 | 33/19 | 25/25 | 25/25 | 31/20 |
| Blue ice | 0/55 | 13/40 | 25/25 | 40/13 | 25/25 | 25/25 | 31/20 |
| Glowstone | 40/13 | 25/25 | 25/25 | 25/25 | 33/19 | 25/25 | 19/33 |
| Redstone | 19/32 | 25/25 | 25/25 | 25/25 | 48/6 | 25/25 | 38/14 |
| Lapis lazuli | 19/33 | 25/25 | 26/24 | 19/33 | 31/20 | 34/18 | 13/40 |
| Sculk | 25/25 | 25/25 | 25/25 | 19/33 | 33/19 | 46/8 | 13/40 |
| Sculk Shrieker | 25/25 | 25/25 | 25/25 | 19/33 | 33/19 | 55/0 | 13/40 |
| Water | 6/48 | 55/0 | 25/25 | 25/25 | 25/25 | 25/25 | 25/25 |
| Crude oil | 40/13 | 0/55 | 25/25 | 25/25 | 25/25 | 25/25 | 25/25 |
| Heavy oil | 33/19 | 6/48 | 25/25 | 25/25 | 25/25 | 25/25 | 25/25 |
| Creeper oil | 40/13 | 6/48 | 25/25 | 25/25 | 25/25 | 25/25 | 33/19 |
| Soul oil | 40/13 | 6/48 | 25/25 | 25/25 | 25/25 | 13/40 | 25/25 |

A pair a material has no set lean on takes one from its figures. Each side needs both of the figures named below, and a lean from figures stops at **75**. What speaks for the written side is weighed against what speaks for the mirror side.

| Element | Leans to the written side with | Leans to the mirror side with |
|---|---|---|
| Ember | a hot flame and easy ignition | high specific heat and melting heat; fuels and living matter take none |
| Brine | being a runny fluid that does not burn | low friction and flammability |
| Loam | toughness and yield strength | ductility and softness |
| Zephyr | lightness and softness, in gases, porous materials and very light metals | an ordered structure (crystals) or magnetism, with hardness |
| Fulgur | electrical and thermal conductivity | electrical insulation and poor heat conduction; metals take none |
| Anima | moisture and nourishment, in woods, plants, foods and animal stuff | soul and corrosion resistance |
| Moros | corroding easily or being corrosive, with density | a crystal's refraction with its hardness |

A radioactive material's Moros pair takes its lean from figures toward Thelema alone, rising with its dose rate and density.

An alloy or mixture takes its constituents' leans in proportion on a pair where it has no set lean and a constituent has one. Any remainder comes from its own figures. A blend is null for a pair when more than half of it is made of materials null for that pair.

### Null materials

A material that is **null** for an element holds 0 of both its sides, so every level written there on a part of it is [load past capacity](Enchanting_Table.md#writing-past-capacity). As an armor plate it gives [elemental protection](Armor.md#elemental-protection) against modded magic damage of both sides. Its bar is crossed out on the **Magic Figures** card.

| Element / mirror side | Null materials |
|---|---|
| Ember / Stasis | quartz, certus quartz, fluix, inert blaze |
| Brine / Oleum | glass, mirrored glass, Vitreus essentia |
| Loam / Plastos | obsidian |
| Zephyr / Desmos | lead |
| Fulgur / Obex | argon |
| Anima / Eidolon | stone |
| Moros / Thelema | diamond, mana diamond, graphite, coal, charcoal, arcane charcoal, umbral spirit |

Malignant pewter and null slate are null on all seven pairs.

## Mana capacity and flow

With [Iron's Spells](Mod_Irons_Spells_n_Spellbooks.md) gear, a material also has a **mana capacity** and a **mana flow**. Both are **10** for a material in the middle of every pair and rise with its average [lean](#attunement-capacity) over the seven pairs, up to **50** for a full lean on all of them. A null pair counts as the middle. These materials have set figures:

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

Dust is the finest form: a material ground or shattered to grains. Nearly every material has one (not blaze rod, breeze rod, ice, blue ice, ancient debris, ghast tear, ender pearl, echo shard, sugar, pepper, fuel rods, purpur or the nether star). Brittle stock (a mineral, crystal, ceramic, glass or gem) grinds to dust in the [Rolling Mill](Rolling_Mill.md#grinding-to-dust); a ductile metal's dust comes from an [Atomizing Mold](Casting.md#atomizing-mold).

Dust reacts and melts faster than a lump or ingot of the same material. A finer form shortens the hold of any reaction that takes more than one form (roasting pyrite, carburizing cast iron to steel), and JEI's thermal card shows the hold for the form on display. It also has costs:

- **Metal dust burns off.** Dust melted in an open vessel above the metal's oxidation temperature loses part of its metal to oxide; the finer the dust, the more. A sealed vessel loses none, and so does a vessel standing where the air has no oxygen ([The Gap](The_Gap.md#vacuum-refining)).
- **Toxic dust throws a fume.** A batch of a toxic dust that finishes in an open vessel lets a [fume cloud](Hazards.md#fume-clouds) go.
- **Combustible dust flashes.** Fine dust of a fuel such as coal or sulfur in an open vessel at or above its ignition temperature flashes: the stack is lost and the air above the vessel catches fire.

## Reading the figures

JEI's **Material** tabs show a material's figures, one card per material in each tab where it has a figure that matters. *Mechanical*: hardness, toughness, yield strength, density, friction, abrasiveness, ductility, permeability, crush energy and whether it hardens. *Thermal*: melting and boiling point, anneal temperature, service temperature, shock limit, thermal conductivity, cooling rate, specific heat, latent heats and expansion (a melting or boiling point a wood or food would never reach is left off). *Chemical*: kind, oxidation, flame, flash and ignition temperatures, corrosion resistance, pH, toxicity, corrosivity, shear thickening, burn time, oxygen share, XP figures, and for foods moisture, fat, fiber, germs and toxin in Qu with compounds and perks. *Electrical*: electrical conductivity and insulation. Most figures are bars with ticks for vanilla materials (oak, stone, iron, diamond) or, for heat, a campfire and lava, with the number and unit beside them; hovering a bar, tick, unit or plain row says what it means. Attunement and mana figures are on the separate [**Magic Figures** card](#attunement-capacity). A material that skins gas cells also shows its permeability.

Some materials also carry a **[perk](Material_Perks.md)**: what they do to whatever a weapon made of them hits.

With the Thaumaturge mod installed, material items also carry aspects; see [Thaumaturge](Mod_Thaumaturge.md).
