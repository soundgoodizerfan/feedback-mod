# Furnaces

Furnaces are self-fired blocks that burn fuel to heat the items in their slots, for cooking, smelting and heating stock to work. There are eight, the Furnace, Smoker and Blast Furnace among them.

## What vanilla does

The Furnace, Smoker and Blast Furnace each cook one item at a time from an input slot with a fuel slot beside it. Cooking takes a fixed time per recipe, a fuel's burn time is a count of items it can smelt, and each block only accepts its own kind of recipe: the Smoker food, the Blast Furnace ores and metal, the Furnace anything.

## What Feedback does

Feedback **replaces** the vanilla Furnace, Smoker and Blast Furnace with its own. They belong to a family of eight self-fired furnaces, which differ in **how heavy they are, how well they hold heat and how hot they can get**.

Like the vanilla blocks they replace, they are mined with a pickaxe and drop nothing without one.

Every furnace accepts every item; how it heats decides which jobs it suits.

## The screen

Every furnace has **nine slots**, all the same, plus a **fuel slot**, and a **heat gauge** that steps through the glow colors. Any of the nine takes any item, and the finished item replaces the raw one in place.

Each item in the nine slots has [its own temperature](Heat.md#warming-in-a-vessel), shown on its tooltip. A slot holding glowing stock, such as hot metal, shines with a faint bloom in the glow color of that item's heat, and the chamber flickers like fire. A slot shines once its item reaches the faint red band. Sparks lift off glowing stock, more of them the hotter the item, and food slots give off pale puffs of steam once the furnace is above 100 Tu. With reduce motion on, the sparks and steam do not appear.

The Kiln, Annealing Furnace and Improved Furnace screens each have their own look, with panels tiled from the block's own texture: terracotta for the Kiln, brooding brick for the Annealing Furnace, sturdy brick with brass fittings for the Improved Furnace. The Smoker, Crude Blast Furnace, Improved Blast Furnace and Puddling Furnace panels are lit by firelight along the bottom edge, brighter and flickering as the vessel heats.

Anything you take out (by hand or by hopper) comes out **at the temperature it has reached** and starts cooling.

Fuel works like in a [Firebox](Firebox.md): each fuel has its own flame temperature. A [Powered Bellows](Powered_Bellows.md) or a [Hand Bellows](Hand_Bellows.md) touching a furnace blows straight into its fire.

## Vanilla recipes

Every vanilla (and modded) smelting, smoking and blasting recipe still works, in every furnace, except ore into metal: iron ore and raw iron smelt to an ingot only with charcoal, between 1420 and 1650 Tu ([Vanilla Changes](Vanilla_Changes.md#iron-ore)). **How fast** depends on how hot the furnace is:

- **Metal and ore** recipes don't progress at all below **800 Tu**, and go fastest around 1000 (blasting recipes around 1400). A furnace burning only logs (760 Tu) **can't smelt ore**; coal or charcoal can.
- A smelting, blasting or other cooking recipe (not smoking) whose result is a form of a metal with a molten fluid pours that molten metal at the metal's melting point and leaves no item: 2 ingots give 288 mB.
- Each smelting, smoking or blasting recipe also earns experience, as in vanilla, but it is banked in the furnace. A [Smelter Tap](Experience.md#taps) beside the furnace moves it to an XP run; a broken furnace spills what it holds as orbs.
- **Food** cooks fastest around **250 Tu**. **Food in a furnace above 400 Tu burns away to nothing.** A furnace burning coal gets that hot.
- Every stack has its own timer and they all run in parallel, so a stack of eight beef takes the same time as one.

## Charcoal

In vanilla any furnace smelts a log into charcoal. In Feedback charcoal is wood heated **without air**.

The **Kiln**, a [Crucible](Crucible.md) under a shut [Crucible Lid](Crucible_Lid.md) and the **Annealing Furnace** are air-tight enough. Put logs in one, keep it between **300 and 500 Tu** (fastest near 400), and each log slowly becomes one charcoal (about a minute at the best temperature) and gives 20 mB of [Wood Tar](Coke_Oven.md#wood-tar) into the vessel's tank. Held between **500 and 900 Tu** (best near 700), two logs become one [Hard Charcoal](Coke_Oven.md#hard-charcoal) and 40 mB of tar; a single log waits for a second. Above **1100 Tu** the logs are ruined into [Charred Remains](Heat.md#failed-batches). The Annealing Furnace tops out at 380 Tu, so it makes charcoal only. Blowing a [Powered Bellows](Powered_Bellows.md) into the furnace lets air in and stalls the batch. In any other furnace, or an open crucible, logs just sit there.

For charcoal by the stack, build a [Coke Oven](Coke_Oven.md). Before you have bricks, bury a [Campfire](Campfire.md): cover it on every side, put logs on it, and the smoldering fire (420 Tu) chars them the same way.

The Annealing Furnace tops out at 380 Tu, so it can't overshoot; the Kiln needs watching. JEI shows the condition as *Atmosphere: Sealed: no air*.

## The eight furnaces

| Furnace | Character |
| --- | --- |
| **Furnace** | Light and quick. General purpose. Gets hot enough to burn food if you leave it. |
| **Smoker** | **Can't get above 170 Tu**, so it can't burn food. Cooks food; too cool for metal. |
| **Crude Blast Furnace** | Very heavy and very well sealed. Slow to heat, but gets hot and stays steady. Good for ore. |
| **Improved Blast Furnace** | Heavier walls than the Crude Blast Furnace and less heat loss, so it heats slower and holds heat longer. Takes a [mounted Thermometer](Instruments.md#thermostats). |
| **Improved Furnace** | Between the Furnace and the Crude Blast Furnace. Takes a [mounted Thermometer](Instruments.md#thermostats), so a controller can watch it. |
| **Kiln** | For ceramics and sintered carbides. Tops out at **1330 Tu**: enough for **Firebrick** (1200–1500), short of steel (1350). |
| **Annealing Furnace** | Tops out at **380 Tu**, inside tempering's 300–400, so it **can't overheat** a tempering batch. Heavy, so it cools slowly. |
| **[Puddling Furnace](Puddling_Furnace.md)** | A shaft into its back stirs the charge. Turns cast iron into a clean iron bloom. |

```recipe
feedback:furnace
feedback:smoker
feedback:blast_furnace
feedback:improved_blast_furnace
feedback:improved_furnace
feedback:kiln
feedback:annealing_furnace
feedback:puddling_furnace
```

## Sealed vs. open

All of them except the Improved Furnace and the Improved Blast Furnace are **sealed**. Jade can't tell you how hot they are (*"Sealed - cannot be measured"*), though it says [what each piece is doing](Heat.md#what-each-piece-is-doing), sensors won't fit, and a [Bimetallic Strip](Bimetallic_Strip.md) can't feel them. You can still right-click one with a [Thermometer](Instruments.md#thermometer) for a one-off reading.

Automating against temperature takes a [Crucible](Crucible.md), the Improved Furnace or the Improved Blast Furnace. A [Coil Fitting](Coil_Fitting.md) heats any furnace by electricity.

## Sintering

Cermet and tungsten carbide are pressed into a green compact first, then baked in a **Kiln**. It is the only furnace that is both sealed and hot enough. The Kiln's fluid port takes **nitrogen** (from air separation, see [Chemicals](Chemicals.md#nitrogen)): at least 50 mB for each compact, and only a sealed vessel accepts it.

- **Cermet compact**: hold the Kiln between **1100 and 1290 Tu**, best at 1200.
- **Tungsten carbide compact**: hold it between **1150 and 1300 Tu**, best at 1250.

When the bake finishes, the compact becomes an ingot and the nitrogen is spent. If there is no nitrogen, or too little, at that moment, the batch leaves **Porous Sinter** instead. So does heating past 1315 Tu for cermet or 1320 Tu for tungsten carbide. Cooler than the window, the batch simply stalls.

## Feedback's own processes

Besides vanilla recipes, the furnaces run the same processes a crucible does (steel, ceramics, firebrick, tempering), with the same bands, holds and spoil lines shown in JEI. See [Heat](Heat.md#processes).

## Melting, boiling and cooking

Furnaces and both [Crucibles](Crucible.md) all melt, boil and cook:

- **Melting.** Metal melts into one shared tank, and two metals in the right proportions alloy there: copper and tin make bronze in a furnace too ([Casting and Alloys](Casting.md#alloys)). A melt does not pour into a tank holding crude oil or a gas.
- **Boiling.** Water, or any liquid that boils, boils in the tank once it reaches its boiling point. The vapor goes to the furnace's vapor tank and on to a neighboring [Condenser](Condenser.md). Crude oil distilled by hand in a furnace leaves the crude heavier, as the light cuts leave.
- **Cooking.** Food goes through raw, done, dried, charred and spoiled; see [Food](Food.md). Furnace-type vessels stack a food that finishes into the same food already held when their states are close; see [Crucible](Crucible.md#cooking).

## Kiln Zone

A tunnel kiln: ware goes in at the back, rides a car through the heat and comes out the front.

```recipe
feedback:kiln_zone
```

Point a [Firebox](Firebox.md) or other heat source at it and put a vertical shaft into the top or bottom. A hopper or belt feeds the back; a hopper, belt or chest at the front takes what comes out. The car has four positions: a cool start, two hot, and a cool finish. The zone runs every item the way a furnace would, by the heat in its position: food goes up its cooking ladder, and anything else runs the one-ingredient process it matches, with the same holds and the same ruin. It does not melt metal. A [Stoker](Firebox.md#stoker) keeps a firebox fed.

The shaft sets how long ware stays. A slow shaft gives a clean result and few items; a fast one leaves ware raw. A stopped car is the overrun: ware sits in the fire and goes past done to char, crack or spoil. The same line through a hot zone cooks ore-bearing stock and through a cool one dries food.

It starts and stops from a [Controller](Controller.md) or redstone. A stoker that runs on while the car is stopped keeps heating the ware.
