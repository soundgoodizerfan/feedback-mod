# Nuclear Fuel

The rods that go into the Fuel Channels of a [Fission Reactor](Fission_Reactor.md): the Fuel Rod, the Enriched Fuel Rod, the Thorium Fuel Rod, the Plutonium Fuel Rod, the Breeder Rod and the Spent Fuel Rod they become.

## Crafting

```recipe
feedback:fuel_rod
feedback:thorium_fuel_rod
feedback:plutonium_fuel_rod
```

The rods are radioactive from the moment they are made ([Radiation](Radiation.md)). No fuel rod can be made into a tool head or an armor plate.

## Fuel Rod

[Uranium](Metals.md#uranium) clad in stainless steel. At full power it burns for about **2 hours**, then turns into a Spent Fuel Rod.

## Thorium Fuel Rod

[Thorium](Metals.md#thorium) and a little uranium. The thorium slowly turns into fissile fuel while the rod runs, so the rod starts weaker than a uranium rod and gets stronger as it burns. It lasts longer than a uranium rod for the same power.

## Enriched Fuel Rod

Enriched uranium clad in stainless steel, made from the ingots a [Gas Centrifuge](Gas_Centrifuge.md) separates. It starts far stronger than a Fuel Rod, so a core runs hotter on fewer rods.

```recipe
feedback:enriched_fuel_rod
```

## Plutonium Fuel Rod

[Plutonium](Metals.md#plutonium) clad in stainless steel. It is the strongest fuel rod, stronger than the Enriched Fuel Rod, and its plutonium comes from [reprocessed spent rods](#reprocessing). Plutonium is toxic as well as radioactive.

## Breeder Rod

Depleted uranium around thorium. It breeds fissile fuel faster than a Thorium Fuel Rod, but only in a hard spectrum: a [moderator](Fission_Reactor.md#how-it-works) or a flowing coolant channel touching its cell softens the neutrons and leaves it with a small part of that breeding. Put it among control rods and bare channels.

```recipe
feedback:breeder_rod
```

## Reprocessing

A spent rod can be dissolved in a thermal vessel, and two acids give two products (amounts and temperature windows are in JEI):

- **Hydrofluoric acid**, hot (150 to 260 Tu): recovers nuggets of enriched uranium, which go back into [Enriched Fuel Rods](#enriched-fuel-rod).
- **Hydrochloric acid**, 500 mB at a mild heat (60 to 110 Tu): dissolves the rod into 3 plutonium nuggets, which cast into ingots for [Plutonium Fuel Rods](#plutonium-fuel-rod).

Plutonium Ingots are also the core of the [Fission Device](Fission_Device.md).

An [Extraction Column](Extraction_Column.md) recovers more plutonium from each rod with hydrochloric acid. A reactor that burns uranium rods can feed itself with plutonium rods from its own spent fuel.

## Spent Fuel Rod

A burnt-out rod: it makes no power and gives off about ten times the radiation of a fresh Fuel Rod. Carrying it is a heavy dose; keep it in a lead-lined chest and take it out of the reactor with the sneak click on the channel ([Fission Reactor](Fission_Reactor.md#fuel-channel)).

### Cooling a spent rod

A rod keeps making decay heat after it is discharged, falling over days. A **Spent Fuel Pool** holds up to nine spent rods under water and takes that heat: right-click with a rod to put it in, with a water bucket to fill it, sneak with an empty hand to take a rod out, and use an empty hand for its rods, water and temperature. Over 100 Tu the water boils away, so a pool with fresh rods needs topping up. A pool left dry gives off a dose of about sixty Ru a rod, and heats until the rods slump into [Core Slag](Fission_Reactor.md#misuse-and-hazards).

```recipe
feedback:spent_fuel_pool
```

## Burn and condition

A channel reads two figures for the rod it holds, in percent:

- **Burnt**: how much of its life is used. It rises with power and stays with the rod when you take it out and put it in elsewhere.
- **Condition**: how much damage the rod has taken from heat and overpower ([Fission Reactor](Fission_Reactor.md#misuse-and-hazards)). A damaged rod makes less power, and the damage is permanent.
