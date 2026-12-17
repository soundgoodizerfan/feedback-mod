# Thermal Store

A tank of salt in a ceramic wall that holds heat. A fire, [Heating Coil](Heating_Coil.md) or arc head under it charges it, and a [Boiler](Boiler.md) on top draws it down into steam for a [Steam Turbine](Steam_Turbine.md).

## Building it

Draw it at the [Blueprint Table](Blueprint_Table.md) (pick *Thermal Store* in the type row); the wall thickness is set there, along with the store type and addons. It needs a blueprint. It has one part, the **Store Core**, with three choices:

| Choice | What it sets |
| --- | --- |
| **Store type** | Slab, walled or tower. See [Store types](#store-types). |
| **Wall** | Thickness from 10 to 40 cm, in steps of 2; the default is 20. A thicker wall has more heat mass, so it charges slowly, and it leaks less. |
| **Material** | The lump or sheet the wall is made from. Its conductivity sets the leak: ceramic keeps heat and metal gives it away. It must have a stated conductivity. |

Shape the core from a lump or a sheet at the [Stonecutter](Stonecutter.md), then assemble it at the [Engineering Table](Engineering_Table.md) with two [fasteners](Fasteners.md); the Thermal Store Blueprint in the blueprint slot judges the fit against your drawing. The Thermal Store comes out with the design of the core, and the blueprint is kept. [Calipers](Instruments.md#printing-a-reading) print its heat mass and how much it loses on it. Breaking the block gives the same store back.

## Store types

Each type is cut from a different number of stock cells. The walled store is the standard the wall figures above describe.

| Type | Heat loss | Heat mass | Stock |
| --- | --- | --- | --- |
| Slab | 30% more | 80% | least |
| Walled | standard | 100% | between |
| Tower | 30% less | 130% | most |

## Addons

An addon is an optional extra part made from raw stock, added when you assemble the store or afterward on the Engineering Table's [Fit tab](Engineering_Table.md#fit-tab). Both are optional.

| Addon | Stock | What it does |
| --- | --- | --- |
| **Lagging** | carpet | Wrapped round the outside. The poorer its conductivity, the less heat leaks, down to a fifth of the leak at best. |
| **Salt fill** | raw salt | Adds heat mass, by how much heat a mB of the salt takes. |

## Using it

Set it over a heat source, and set a Boiler on top of it. The store warms toward the source and the Boiler heats from the store. A [Firebox](Firebox.md), a coil or an [arc head](Arc_Furnace.md#the-arc-head) all charge it.

## How it works

- It cannot get hotter than what charges it.
- It cools slowly to the air while it holds heat; a thick wall of a poor conductor cools slowest.
- Only part of the heat comes back out, so the round trip from fuel or power to steam is poor.

A coil can charge the store from spare electricity for a Boiler to draw down at night. See [Heat](Heat.md) for how heat moves between touching blocks.

## Joined stores

Thermal Stores that touch [join](Joined_Blocks.md) into one store with one temperature. The heat masses add, and any block that has a heat source under it charges the whole store. Heat leaks through the faces that touch nothing, so a compact cuboid keeps its heat better than a long row.

## Attunements

**Spring** on the store core makes the wall hold more heat, **Snap** makes it give its heat up sooner, and **Cold** on the lagging sheds less of it. See the [Enchanting Table](Enchanting_Table.md#on-a-machine) page.
