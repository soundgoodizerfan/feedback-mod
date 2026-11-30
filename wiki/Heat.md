# Heat

The second half of Feedback is heat: melting, smelting, making steel, tempering, raising steam. It runs on a few simple rules.

## Temperature: Tu

Temperature is measured in **Tu**. Without an instrument you only get words, the way a smith reads metal by its glow:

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

The words crowd together where metalwork happens, but steel's 60 Tu window still sits across the yellow/pale yellow line, so by eye you can get close and never quite land it. Carry a [Thermometer](Instruments.md#thermometer) and those turn into figures.

Some landmarks: water boils at 100 Tu, wood chars at 300, magma is 600, lava is 1200, steel is made at 1350–1410, and iron burns at 1470 in a steel batch.

## A fire is a temperature, not an amount

A fire doesn't "add heat points". It has a **temperature**, and whatever sits on it **climbs toward that temperature** and slows down as it gets close. It can never get **hotter** than the fire under it.

So:

- A crucible over a charcoal fire (1220 Tu) settles just under 1220 Tu, however long you wait.
- **Lava** is a fire fixed at **1200 Tu** that never changes. A crucible over lava sits just under 1200 Tu forever. That's very stable, but it's **too cool for steel**.
- **Plain blocks can be fires too.** A vessel on a floor-standing block sits on whatever is directly under it: **magma block** is a fixed **600 Tu**; an open **fire** is as hot as a [Campfire](Campfire.md); **soul fire** is as hot as a soul campfire; **lava**, and a cauldron of lava, is the 1200 Tu fire above. All of them also burn whatever touches them and light a gas cell.
- To get hotter, you need a hotter fire, and that means air from a [Powered Bellows](Powered_Bellows.md): full air makes a fire **1.5×** as hot.
- [Insulation](Insulation.md) helps a vessel settle closer to its fire and hold its heat once the fire is cut. It can't take it past the fire.

## Heat sources have a facing

Every heat source radiates toward one face. [Firebox](Firebox.md), [Fluid Burner](Fluid_Burner.md), [Campfire](Campfire.md) and [Hearth](Hearth.md) fires always radiate up. A [Heating Coil](Heating_Coil.md), an [Induction Coil](Induction.md#induction-coil), an [Arc Head](Arc_Furnace.md#the-arc-head), a [Star Burner](Star_Burner.md) and the creative heat source can be turned: a coil or creative source radiates away from the face you clicked when placing it, and an Arc Head or Star Burner radiates into that face.

A heat-accepting block touching the facing face gets the source's full heat. A block touching one of the four sides next to it climbs only 40% of the way from room temperature to the source's temperature (an Arc Head heats all four sides fully). The block behind gets none. Lava, magma, fire and soul fire heat the block above them.

### Heat pushed into what it points at

A [Firebox](Firebox.md), [Fluid Burner](Fluid_Burner.md), [Heating Coil](Heating_Coil.md) and [Arc Head](Arc_Furnace.md#the-arc-head) also push their heat into the space they point at. Items inside any inventory block there (a chest, say) warm toward that spot's heat, and so do items lying on the ground. The heat also reaches the four blocks beside the one pointed at. A living thing standing in reached space is burned about once a second, harder the hotter the spot. Vessels take their heat the usual way and are left out, and a block tagged `feedback:no_heat_push` opts out.

## Heavy vs. light vessels

How fast something heats up and cools down depends on how heavy it is. A vessel's weight is its walls **plus what it holds**: a full crucible heats slower than an empty one, and metal (heavy, but easy to warm) and water (slow to warm) weigh in by how much heat they soak up per Mu ([specific heat](Materials.md#heat-and-other-figures)).

- A **light** vessel (a two-slot crucible with a thin wall) moves fast: it closes most of the gap to its fire in about **2 seconds**. It responds quickly, but it's twitchy and overshoots.
- A **heavy** vessel (a many-slot crucible with a thick wall) takes about **20 seconds** for the same. It's hard to get going and hard to stop, but it holds a temperature almost by itself. A [Refractory Lining](Refractory_Lining.md) doubles a light crucible's sluggishness.

Some processes care how **fast** the temperature is changing as well as what it is (JEI shows this as *Max rate*). Steel allows 5 Tu a tick. A light crucible on a full blown fire is still climbing at about 9 Tu a tick inside steel's band, so it simply can't make steel at full blast; a heavy one climbs at under 1 Tu a tick.

## Hot items stay hot, and cool down anywhere

When you take something out of a hot vessel, it comes out **at the temperature it has reached** and starts cooling straight away, at a steady rate set by what it is made of: iron **1.5 Tu per tick** (30 Tu a second), steel 1.38, copper 1.54, gold 2.13, tin 3.19, lead 3.61. Dense, poorly conducting stuff cools differently from light, well-conducting stuff. Anything that is not a material cools at 1.5 Tu per tick. It cools in your hand, on the ground, in a chest, in a hopper, even in an unloaded chunk. Hover over it to see how hot it is.

Because the cooling is steady, you can work out your time. Steel straight out of the crucible at about 1400 Tu has **about 11 seconds** before it drops under its 1100 Tu working limit, and 18 seconds before it's too cold to work at all (900 Tu). Hot pieces also hurt to hold: see [Hazards](Hazards.md).

Ways to change an item's heat by hand:

- **Drop it in water**: it's cooled instantly. For hot steel this is [quenching](Guide_Heat_Treatment.md).
- **Right-click water** with it in hand: it snaps to room temperature.
- **Right-click lava** with it in hand: it's heated to lava temperature instantly. It's crude and uncontrolled, but it needs no machine.

Brittle parts can crack in either bath; see [Thermal shock](#thermal-shock).

### Thermal shock

A made part of glass, ceramic, brick, concrete or obsidian takes a flaw when you right-click water or lava with it and the bath differs from the part's own temperature by more than the material's **shock limit** (a figure on JEI's *Material Stats* page; the values are in [Materials](Materials.md#heat-and-other-figures)). It takes one flaw for every time the limit is overshot, up to 3 flaws, like [forging flaws](Hammer.md). A jump within the limit costs nothing, so warming a part in steps keeps it whole. A hot glass part in water, or a cold one in lava, is the usual way to lose it. Quartz and silica glass shrug off almost any jump.

A hot [Phosphor Screen](Phosphor_Screen.md#overrun) envelope crazes and shatters when rain or water beside it cools it too fast.

A brick, glass or ceramic [Crucible](Crucible.md#thermal-shock) wall takes the same shock from a molten metal poured into it.

### Warming in a vessel

An item laid in a furnace, [Crucible](Crucible.md) or [Arc Hearth](Arc_Furnace.md#the-arc-hearth) starts at its own temperature and moves toward the vessel's over several seconds. A cold piece in a hot vessel warms where you can watch it.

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

Heat is part of what a stack is, so two ingots taken from a crucible a moment apart differ by a few Tu and do not stack. **Right-click** a held stack onto a stack of the same item in any inventory, chest or machine slot, and the two take the **average heat of both** (weighted by count; heat is shared, not made) and merge, as many as the slot holds. It works on any item that differs only in heat. A left-click never does this: the stacks just do not combine.

A drinker under the **Quench** potion (see [Brewing Stand](Brewing_Stand.md)) cools hot blocks within five blocks and hot pieces in their pack four times as fast; the heat goes to the room as an ordinary leak does, and a fire under a vessel still heats it.

## Glowing

A hot enough crucible, furnace or casting basin that holds metal gives off real light, and its block glows red, orange, yellow or white to match (the colour eases from one band to the next). A hot ingot, plate or other metal item is tinted the same way wherever you see it: in the inventory, in hand and dropped. A cooled item goes back to its own color. A block's glow follows its model and its own heat. The fire at a Forge or Anvil bench takes its color from the heat band (blue past about 1450 Tu), burns chunkier, and its glow spreads past the box. Light starts in the faint red band (from 480 Tu) and grows with each band: light level 2 for faint red, 4 for dark red, 6 for bright red, 8 for orange, 10 for yellow, 12 for pale yellow, 14 for white and 15 for brilliant white. The light is real: from yellow up it melts ice and snow nearby, and mobs do not spawn in it. A crucible with insulation round it stays dark, and a basin glows only while its pool is molten. Any metal glows; a material of another kind glows only if it is marked as incandescent. With LambDynamicLights installed, a glowing hot item held or dropped lights its surroundings by the same levels ([Mod Compats](Mod_Compats.md#lambdynamiclights)).

## Room temperature

Everything cools toward the room's temperature: **20 Tu** in the Overworld, **40 Tu** in the Nether. A vessel loses heat to the room through the air, so thin air slows its cooling and in a vacuum it keeps all its heat; a [Radiator Panel](Radiator_Panel.md) sheds it. With Serene Seasons installed the Overworld's room follows the season ([Mod Compats](Mod_Compats.md#serene-seasons)). With Legendary Survival Overhaul installed the room also sets the player's body temperature ([Mod Compats](Mod_Compats.md#legendary-survival-overhaul)).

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
| Freezing in a mold | The matching mold and the [Casting Basin](Casting.md#casting-basin) |

A card with a single input and no puddling can also show the [Kiln Zone](Furnaces.md#kiln-zone), for open-air work that makes an item and asks for no particular fire or atmosphere, or a [buried campfire](Campfire.md#buried-making-charcoal), for a cool airless card that makes an item and asks for no particular atmosphere. **Max rate** leaves every icon in place: a gently fired small vessel can hold a slow rate.

Open a vessel's screen and look the recipe up in JEI within about a minute, and a card with a temperature requirement also lists that vessel's name with the temperature it **reaches**, and a *Your reading* line: the finest temperature instrument you carry and its step, or *by eye: words only* when you carry none.

A reaction that takes more than one form of a material (steel from cast iron, roasting pyrite) shows its hold for the form on display: finer forms hold for less ([Dust](Materials.md#dust)). All thermal process cards share this layout. JEI shows no Work figures (Wu or *Needs*) and hides vanilla ores; each material's items list the mixing recipes they take part in.

JEI's **Separation** tab lists per material what a magnet does to it (with its [magnetism](Materials.md#magnetism)), its reflectivity and its density; the **Fuel** tab lists every fuel, solid or liquid, with its flame temperature, burn time and spread.

If you drift out of the band, progress **slips back** as fast as it would have gained; it doesn't reset. Drift too hot and you risk the spoil line. The vessel doesn't know any of this. It keeps heating whether your batch is ready or not.

## Failed batches

A batch ruined past its spoil line leaves one item in place of its ingredients. The item depends on what the first ingredient is made of:

| First ingredient | Left behind |
| --- | --- |
| Metal or metalloid | Scrap Metal |
| Mineral, crystal or glass | Silicate Slag |
| Ceramic | Cracked Ceramic |
| Granular (sand) | Porous Sinter |
| Anything else: organic, food, plants, polymers | Charred Remains |

Some batches name their own ruin instead. Cast iron and steel leave **Burnt Iron**, and a sintering batch leaves **Porous Sinter**. A ruined item comes out at the vessel's temperature and cools like any other hot item.

## While you're away

A vessel in a chunk that unloads doesn't freeze. When you come back, it's brought up to date as if you'd been there: its fire **burns the fuel it had** (unblown; nobody was working the bellows), the vessel follows the fire while it was lit, and cools toward the room once it went out. Fluid in a tank (a boiler's water and steam, a gas tank, a reactor, a condenser) cools toward the room too, so hot water or steam you walk away from is cooler when you return.

What isn't caught up is **progress**. A batch in the crucible doesn't finish while you're away; it picks up where it left off, at whatever temperature the crucible is now.

## The blocks

| Block | Role |
| --- | --- |
| [Firebox](Firebox.md) | Burns fuel under a crucible or boiler |
| [Fluid Burner](Fluid_Burner.md) | Burns liquid or gas fuel under a vessel |
| [Heating Coil](Heating_Coil.md) | Electric heat next to a vessel |
| [Star Burner](Star_Burner.md) | A Nether Star heating a vessel, always on |
| [Induction](Induction.md) | Electric heat by field: a coil for a metal melt, a stove for magnetic cookware, a coil for a forging workpiece |
| [Arc Furnace](Arc_Furnace.md) | An electric arc over a large melt, hot enough for tungsten |
| [Crucible](Crucible.md) | The open, measurable vessel for steel, melting and alloys |
| [Furnaces](Furnaces.md) | Furnace, Smoker, Crude Blast Furnace, Improved Furnace, Kiln, Annealing Furnace |
| [Powered Bellows](Powered_Bellows.md) | Makes a fire hotter |
| [Hand Bellows](Hand_Bellows.md) | Makes a fire hotter, worked by hand |
| [Insulation](Insulation.md) / [Damper](Damper.md) | Keep heat in / let heat out |
| [Bimetallic Strip](Bimetallic_Strip.md) | A built-in thermostat |
| [Thermometer](Instruments.md#thermometer) / [Temperature Sensor](Instruments.md#temperature-sensor) | Measuring |
| [Heat Exchanger](Heat_Exchanger.md) | Moves heat between two blocks |
| [Boiler](Boiler.md) / [Steam Engine](Steam_Engine.md) / [Condenser](Condenser.md) | Heat into rotation, and the water back |
| [Reactor](Reactor.md) | A heated, pressurized vessel for oil and plastic chemistry |
| [Fission Reactor](Fission_Reactor.md) | Uranium fuel in a shielded lattice; makes heat for a boiler |
| [Gas Turbine](Gas_Turbine.md) / [Flare Stack](Flare_Stack.md) | Burn fuel gas for rotation / burn it off |
| [Radiator Panel](Radiator_Panel.md) | Sheds heat from a vessel where the air is thin or gone |
| [Pressure Vessel](Pressure_Vessel.md) | Stores compressed air, and explodes |

## Guides

- [Guide: Making Steel](Guide_Making_Steel.md)
- [Guide: Heat Treatment](Guide_Heat_Treatment.md): hardening and tempering
- [Casting and Alloys](Casting.md)
