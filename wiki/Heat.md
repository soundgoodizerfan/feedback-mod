# Heat

Heat drives melting, smelting, steelmaking, tempering and raising steam.

## Temperature: Tu

Temperature is measured in **Tu**. Without an instrument you only get words:

| Word | Up to |
| --- | --- |
| Warm | 200 Tu |
| Hot | 480 Tu |
| Faintly red | 580 Tu |
| Dark red | 730 Tu |
| Bright red | 930 Tu |
| Glowing orange | 1100 Tu |
| Yellow | 1300 Tu |
| Pale yellow | 1400 Tu |
| White hot | 1500 Tu |
| Brilliant white | 1600 Tu |
| Too bright to judge | above that |

Steel's 60 Tu window sits across the yellow/pale yellow line, so the words alone cannot place a piece inside it. Carry a [Thermometer](Instruments.md#thermometer) and those turn into figures.

Some landmarks: water boils at 100 Tu, wood chars at 300, magma is 600, lava is 1200, steel is made at 1350–1410, and iron burns at 1470 in a steel batch.

## Fire temperature

A fire has a **temperature**, and whatever sits on it **climbs toward that temperature** and slows down as it gets close. It cannot get **hotter** than the fire under it.

So:

- A crucible over a charcoal fire (1220 Tu) settles just under 1220 Tu, however long you wait.
- **Lava** is a fire fixed at **1200 Tu**. A crucible over lava stays just under 1200 Tu, which is **too cool for steel**.
- **Plain blocks can be fires too.** A vessel on a floor-standing block sits on whatever is directly under it: **magma block** is a fixed **600 Tu**; an open **fire** is as hot as a [Campfire](Campfire.md); **soul fire** is as hot as a soul campfire; **lava**, and a cauldron of lava, is the 1200 Tu fire above. All of them also burn whatever touches them and light a gas cell.
- To get hotter, you need a hotter fire, and that means air from a [Powered Bellows](Powered_Bellows.md): full air makes a fire **1.5×** as hot.
- [Insulation](Insulation.md) helps a vessel settle closer to its fire and hold its heat once the fire is cut.

## Heat sources have a facing

Every heat source radiates toward one face. [Firebox](Firebox.md), [Fluid Burner](Fluid_Burner.md), [Campfire](Campfire.md) and [Hearth](Hearth.md) fires always radiate up. A [Heating Coil](Heating_Coil.md), an [Induction Coil](Induction.md#induction-coil), an [Arc Head](Arc_Furnace.md#the-arc-head), a [Star Burner](Star_Burner.md) and the creative heat source can be turned: a coil or creative source radiates away from the face you clicked when placing it, and an Arc Head or Star Burner radiates into that face.

A heat-accepting block touching the facing face gets the source's full heat. A block touching one of the four sides next to it climbs only 40% of the way from room temperature to the source's temperature (an Arc Head heats all four sides fully). The block behind gets none. Lava, magma, fire and soul fire heat the block above them.

### Heat pushed into what it points at

A [Firebox](Firebox.md), [Fluid Burner](Fluid_Burner.md), [Heating Coil](Heating_Coil.md) and [Arc Head](Arc_Furnace.md#the-arc-head) also push their heat into the space they point at. Items inside any inventory block there (a chest, say) warm toward that spot's heat, and so do items lying on the ground; both [cook](#cooking-outside-a-vessel) as they get hot. The heat also reaches the four blocks beside the one pointed at. A living thing standing in reached space is burned about once a second, harder the hotter the spot. Vessels are heated only as described above.

## Heavy vs. light vessels

How fast something heats up and cools down depends on how heavy it is. A vessel's weight is its walls **plus what it holds**: a full crucible heats slower than an empty one, and metal (heavy, but easy to warm) and water (slow to warm) weigh in by how much heat they soak up per Mu ([specific heat](Materials.md#heat-and-other-figures)).

- A **light** vessel (an empty two-slot crucible with a thin wall) moves fast: it closes most of the gap to its fire in about **2 seconds**. It responds quickly, but it's twitchy and overshoots.
- A **heavy** vessel (a many-slot crucible with a thick wall) takes about **20 seconds** for the same. It's hard to get going and hard to stop, but it holds a temperature almost by itself. A [Refractory Lining](Refractory_Lining.md) doubles a light crucible's sluggishness. Heavy pieces in a crucible take longer to heat.

Cookware has heat mass too: a [Skillet](Skillet.md), [Stockpot](Stockpot.md), [Pressure Vessel](Pressure_Vessel.md), [Brewing Stand](Brewing_Stand.md), [Ice Box](Ice_Box.md), [Casting Basin](Casting.md#casting-basin) and [Induction Coil](Induction.md#induction-coil) heat by the mass of their material and how well it conducts. A copper pan heats faster than an iron one and a stone one slower. Cookware settles a little under the fire's temperature. The [Thermometer](Instruments.md#thermometer), [Pyrometer](Optics.md#pyrometer) and thermal vision read it.

Melting and boiling take heat out of the vessel by its real mass. Boilers, condensers, reboilers and reactors are cooled by what is in them: a large cold feed pulls the temperature down.

Some processes care how **fast** the temperature is changing as well as what it is (JEI shows this as *Max rate*). Steel allows 5 Tu a tick. A light crucible on a full blown fire can climb faster than that inside steel's band; a heavy one climbs at under 1 Tu a tick.

## Cooling of hot items

When you take something out of a hot vessel, it comes out **at the temperature it has reached** and starts cooling straight away, at a steady rate set by what it is made of: iron **1.5 Tu per tick** (30 Tu a second), steel 1.38, copper 1.54, gold 2.13, tin 3.19, lead 3.61. Anything that is not a material cools at 1.5 Tu per tick. It cools in your hand, on the ground, in a chest, in a hopper, even in an unloaded chunk. Hover over it to see how hot it is.

Steel straight out of the crucible at about 1400 Tu has **about 11 seconds** before it drops under its 1100 Tu working limit, and 18 seconds before it's too cold to work at all (900 Tu). Hot pieces also hurt to hold: see [Hazards](Hazards.md).

Ways to change an item's heat by hand:

- **Drop it in water**: it's cooled instantly. For hot steel this is [quenching](Guide_Heat_Treatment.md).
- **Right-click water** with it in hand: it snaps to room temperature.
- **Right-click lava** with it in hand: it's heated to lava temperature instantly. It needs no machine and gives no control over the temperature.

Brittle parts can crack in either bath; see [Thermal shock](#thermal-shock).

### Thermal shock

A made part of glass, ceramic, brick, concrete or obsidian takes a flaw when you right-click water or lava with it and the bath differs from the part's own temperature by more than the material's **shock limit** (a figure on JEI's *Material: Thermal* tab; the values are in [Materials](Materials.md#heat-and-other-figures)). It takes one flaw for every time the limit is overshot, up to 3 flaws, like [forging flaws](Hammer.md). A jump within the limit costs nothing, so warming a part in steps keeps it whole. A hot glass part in water, or a cold one in lava, is the usual way to lose it. Quartz and silica glass withstand almost any jump.

A brick, glass or ceramic [Crucible](Crucible.md#thermal-shock) wall takes the same shock from a molten metal poured into it.

### Mismatched joints

Two rigid materials (metal, ceramic, glass or crystal) bonded face to face strain each other when heated if their [thermal expansion](Materials.md#heat-and-other-figures) differs. This applies to:

- A [coat](Tools_and_Weapons.md#plating) on the main wearing part of a modular item, such as a tool head or a gun barrel.
- A tool's head and its tip.
- The plate of a helmet, chestplate, leggings or boots and a rigid [lining](Armor.md#lining-and-studs).
- An [Engine](Engine.md)'s block and cylinder head.
- A [Pressure Vessel](Pressure_Vessel.md), [Boiler](Boiler.md) or [Gas Tank](Gas_Tank.md) shell and its hoop bands.
- A [Heat Exchanger](Heat_Exchanger.md)'s core and fin stack.
- The lining and the metal around it in a Pressure Vessel, Boiler, Gas Tank, Heat Exchanger, [Thermal Store](Thermal_Store.md), [Leyden Jar](Leyden_Jar.md), [Demolition Charge](Demolition_Charge.md) or [Transmission](Transmission.md).

A small rise in temperature does no harm. Beyond that, the cost grows with the rise and with the difference in expansion: steel against aluminum stands about 200 Tu, and a 600 Tu rise costs about 3.5% of condition. Each fresh heating costs again. A coat crazes, losing its cover about three times as fast.

It happens to an item that is heated, to a gun warmed by its own shots, and to a placed Pressure Vessel, Boiler, Gas Tank, Engine or Heat Exchanger. A placed Heat Exchanger is strained while there is something to exchange heat with at both ends. This wear alone does not break a tool, or take condition below a tenth on a pressure shell, a fifth on an Engine or half on a Heat Exchanger. [Fasteners](Fasteners.md) are unaffected.

### Warming in a vessel

An item laid in a furnace, [Crucible](Crucible.md) or [Arc Hearth](Arc_Furnace.md#the-arc-hearth) starts at its own temperature and moves toward the vessel's over several seconds.

Laying it in also shifts the vessel's temperature at once, in proportion to the item's weight against the vessel's. Cold items cool a hot vessel, and items hotter than the vessel warm it. Preheated stock takes a little less heat out of the vessel.

With the vessel's screen open, each item in a working slot shows its own temperature as it changes. Hover over a warm item for the color word, or a figure with a [Thermometer](Instruments.md#thermometer). Hot metal is tinted on its icon, and its slot glows and throws sparks to match. The fuel slot is not a working slot.

What a batch does, whether it cooks, melts, reacts or spoils, goes by the vessel's temperature.

### What each piece is doing

Hover over a charge in the screen of a [Crucible](Crucible.md), [Smeltery](Smeltery.md), [Arc Hearth](Arc_Furnace.md#the-arc-hearth) or [furnace](Furnaces.md) and its tooltip says what it is doing. Jade lists the same for each piece, on a sealed vessel too; the piece's temperature appears beside it only on a vessel Jade can measure. A piece with nothing to do shows no word.

| Words | Meaning |
| --- | --- |
| **Melting** | It is melting. |
| **Cooking** | Food is cooking. |
| **Charring** | The vessel is hot enough to char this food. |
| **Heating through** | Its [process](#processes) is advancing. |
| **Waiting for heat** | The vessel is too cool for it, or other melting pieces are taking the spare heat. |
| **Too hot** | The vessel is above its band. |
| **Heat changing too fast** | The temperature moves faster than the process allows. |
| **Waiting to cool** | The process advances only while the vessel cools. |
| **Needs the right stirring** | The stirring is too slow or too fast for the charge. |

### Merging heated stacks

Heat is part of what a stack is, so two ingots taken from a crucible a moment apart differ by a few Tu and do not stack. **Right-click** a held stack onto a stack of the same item in any inventory, chest or machine slot, and the two take the **average heat of both** (weighted by count) and merge, as many as the slot holds. It works on any item that differs only in heat. The merged stack takes the lesser [cooking progress](#cooking-outside-a-vessel) of the two, and loses it if the two were cooking into different things. A left-click leaves the two stacks separate.

A drinker under the **Quench** potion (see [Brewing Stand](Brewing_Stand.md)) cools hot blocks within five blocks and hot pieces in their pack four times as fast; the heat goes to the room as an ordinary leak does, and a fire under a vessel still heats it.

## Cooking outside a vessel

A hot item goes on cooking as it cools, wherever it is: on the ground, in your inventory or in a container.

- This covers food, and any [process](#processes) or furnace, smoker or campfire recipe that turns one item into an item. Melting, chemical reactions, and processes that need no air, a particular atmosphere or fire, stirring or cooling need a vessel.
- Progress builds while the item is hot enough for the process. An unfinished hold slips back once it is too cool, and is lost when the item goes cold.
- An item that got past the spoil temperature is [ruined](#failed-batches).
- Food cooks, dries and chars by the heat it has, and gains no cooking method for its [name](Food.md#naming).

A finished item turns into its product when it is next handled:

| Where it is | When it changes |
| --- | --- |
| Dropped | within about half a second |
| In your inventory | within about a second |
| In a container | while you have it open, or when you take it out |
| In a container that a heat source [pushes heat into](#heat-pushed-into-what-it-points-at) | while the heat is pushed |

A chest left unopened keeps the finished item unchanged until then.

## Glowing

A hot enough crucible, furnace or casting basin that holds metal gives off real light, and its block glows red, orange, yellow or white to match (the color eases from one band to the next). A hot ingot, plate or other metal item is tinted the same way wherever you see it: in the inventory, in hand and dropped. A cooled item goes back to its own color. A block's glow follows its model and its own heat. The fire at a Forge or Anvil bench takes its color from the heat band (blue past about 1450 Tu), burns chunkier, and its glow spreads past the box. Light starts in the faint red band (from 480 Tu) and grows with each band: light level 2 for faint red, 4 for dark red, 6 for bright red, 8 for orange, 10 for yellow, 12 for pale yellow, 14 for white and 15 for brilliant white. From yellow up it melts ice and snow nearby, and mobs do not spawn in it. A crucible with insulation round it stays dark, and a basin glows only while its pool is molten. The glow comes from metal. With LambDynamicLights installed, a glowing hot item held or dropped lights its surroundings by the same levels ([LambDynamicLights](Mod_LambDynamicLights.md)).

## Room temperature

Everything cools toward the temperature of the place it is in: **20 Tu** in the Overworld, **40 Tu** in the Nether, **90 Tu** on the acid cloud world and **-150 Tu** on the frozen moon. In the Overworld the biome shifts it (a snowy plain is colder, a desert warmer) and, with the season, so does the time of year. A vessel that was in an unloaded chunk catches up when it loads: a [Pressure Vessel](Pressure_Vessel.md), [Brewing Stand](Brewing_Stand.md), [Ice Box](Ice_Box.md), [Casting Basin](Casting.md) or reboiler has cooled or relaxed toward the room (or, beside a fire, warmed toward it) for the time it was away, and shows that temperature on return.

A walled room held by a [Refrigeration Unit](Refrigeration_Unit.md) (a [Cold Room](Cold_Room.md)) has the temperature the unit holds, and everything inside settles to it.

A workpiece counts as hot when it reads more than 40 Tu over its room, so an ingot in a 90 Tu room is hot only above 130 Tu.

Country below **5 Tu** is **freezing**: snowy biomes, winter and the frozen moon, but not taiga. Crops, a [bed's](Bed.md) warmth and the cold on a [suit](Exosuit.md) follow the temperature of the place.

A vessel loses heat to the room through the air, so thin air slows its cooling and in a vacuum it keeps all its heat; a [Radiator Panel](Radiator_Panel.md) sheds it. With Serene Seasons installed the season shift follows that mod ([Serene Seasons](Mod_Serene_Seasons.md)). With Legendary Survival Overhaul installed the room also sets the player's body temperature ([Legendary Survival Overhaul](Mod_Legendary_Survival_Overhaul.md)).

## Processes

Melting, smelting, steel, ceramics, tempering, boiling and condensing, quenching, dips, electrolysis, freezing in a mold and chemical reactions are all **thermal processes**. JEI shows them on one *Thermal process* card, each with:

- **Tu**: the temperature band where it works.
- **Optimal**: where it goes fastest.
- **Hold**: how long it takes if you keep it exactly at the optimum. Further from the optimum, it takes longer.
- **Max rate**: if listed, how fast the temperature may be changing while it works.
- **Spoils**: above this temperature the batch is **ruined instantly** (for example, iron burns to *Burnt Iron*).
- **Containers**: a row of icons along the bottom, one for each thing that can run the card. Click an icon to look it up; looking up the uses of a container or a mold (`U`) lists the cards that show it.

Which icons a card shows follows from what it asks for:

| Card | Containers shown |
| --- | --- |
| Heating a charge | The crucibles and furnaces able to reach its temperature. A card that needs no air shows sealed furnaces, and a puddling card the [Puddling Furnace](Puddling_Furnace.md). |
| Chemical reaction | [Reactor](Reactor.md) |
| Electrolysis | [Electrolyser](Electrolyser.md) |
| Boiling and condensing | Crucibles and furnaces able to reach its temperature, and the [Condenser](Condenser.md); the [Boiler](Boiler.md) for water, the [Reboiler](Fractionating_Column.md#reboiler) for distillation shares |
| Water quench | Water Bucket |
| Oil quench | Crucibles and furnaces |
| Dip | Crucibles and furnaces able to reach its temperature; a potion soak shows none |
| Freezing in a mold | A mold, the [Casting Basin](Casting.md#casting-basin) and the [Casting Table](Casting_Table.md) |

A card with a single input and no puddling can also show the [Kiln Zone](Furnaces.md#kiln-zone), for open-air work that makes an item and asks for no particular fire or atmosphere, or a [buried campfire](Campfire.md#making-charcoal), for a cool airless card that makes an item and asks for no particular atmosphere. **Max rate** leaves every icon in place: a gently fired small vessel can hold a slow rate.

Open a vessel's screen and look the recipe up in JEI within about a minute, and a card with a temperature requirement also lists that vessel's name with the temperature it **reaches**, and a *Your reading* line: the finest temperature instrument you carry and its step, or *by eye: words only* when you carry none.

A reaction that takes more than one form of a material (steel from cast iron, roasting pyrite) shows its hold for the form on display: finer forms hold for less ([Dust](Materials.md#dust)). All thermal process cards share this layout. Each material's items list the mixing recipes they take part in.

JEI's **Separation** tab lists per material what a magnet does to it (with its [magnetism](Materials.md#magnetism)), its reflectivity and its density; the **Fuel** tab lists every fuel, solid or liquid, with its flame temperature, burn time and spread.

If you drift out of the band, progress **slips back** as fast as it would have gained. Drift too hot and you risk the spoil line. The vessel keeps heating after a batch is ready.

## Failed batches

A batch ruined past its spoil line leaves one item in place of its ingredients. The item depends on what the first ingredient is made of:

| First ingredient | Left behind |
| --- | --- |
| Metal or metalloid | Scrap Metal |
| Mineral, crystal or glass | Silicate Slag |
| Ceramic | Cracked Ceramic |
| Granular (sand) | Porous Sinter |
| Anything else: organic, food, plants, polymers | Charred Remains |

Some batches name their own ruin. Cast iron and steel leave **Burnt Iron**, and a sintering batch leaves **Porous Sinter**. A ruined item comes out at the vessel's temperature and cools like any other hot item.

## While you're away

A vessel in an unloaded chunk is brought up to date when you come back: its fire **burns the fuel it had** (without bellows air), the vessel follows the fire while it was lit, and cools toward the room once it went out. Fluid in a tank (a boiler's water and steam, a gas tank, a reactor, a condenser) cools toward the room too, so hot water or steam you walk away from is cooler when you return.

Batch **progress** pauses while you're away. It picks up where it left off, at the temperature the crucible has reached.

## The blocks

| Block | Role |
| --- | --- |
| [Firebox](Firebox.md) | Burns fuel under a crucible or boiler |
| [Fluid Burner](Fluid_Burner.md) | Burns liquid or gas fuel under a vessel |
| [Heating Coil](Heating_Coil.md) | Electric heat next to a vessel |
| [Coil Fitting](Coil_Fitting.md) | A heating coil clamped on a furnace, crucible or boiler |
| [Star Burner](Star_Burner.md) | A Nether Star heating a vessel, always on |
| [Induction](Induction.md) | Electric heat by field: a coil for a metal melt, a stove for magnetic cookware, a coil for a forging workpiece |
| [Arc Furnace](Arc_Furnace.md) | An electric arc over a large melt, hot enough for tungsten |
| [Crucible](Crucible.md) | The open, measurable vessel for steel, melting and alloys |
| [Furnaces](Furnaces.md) | Furnace, Smoker, Crude Blast Furnace, Improved Blast Furnace, Improved Furnace, Kiln, Annealing Furnace |
| [Powered Bellows](Powered_Bellows.md) | Makes a fire hotter |
| [Hand Bellows](Hand_Bellows.md) | Makes a fire hotter, worked by hand |
| [Insulation](Insulation.md) / [Damper](Damper.md) | Keep heat in / let heat out |
| [Bimetallic Strip](Bimetallic_Strip.md) | A built-in thermostat |
| [Thermometer](Instruments.md#thermometer) / [Pyrometer](Optics.md#pyrometer) | Measuring |
| [Heat Exchanger](Heat_Exchanger.md) | Moves heat between two blocks |
| [Boiler](Boiler.md) / [Steam Engine](Steam_Engine.md) / [Condenser](Condenser.md) | Heat into rotation, and the water back |
| [Reactor](Reactor.md) | A heated, pressurized vessel for oil and plastic chemistry |
| [Fission Reactor](Fission_Reactor.md) | Uranium fuel in a shielded lattice; makes heat for a boiler |
| [Gas Turbine](Gas_Turbine.md) / [Flare Stack](Flare_Stack.md) | Burn fuel gas for rotation / burn it off |
| [Radiator Panel](Radiator_Panel.md) | Sheds heat from a vessel where the air is thin or gone |
| [Pressure Vessel](Pressure_Vessel.md) | Stores compressed air; can explode |

## Guides

- [Guide: Making Steel](Guide_Making_Steel.md)
- [Guide: Heat Treatment](Guide_Heat_Treatment.md): hardening and tempering
- [Casting and Alloys](Casting.md)
