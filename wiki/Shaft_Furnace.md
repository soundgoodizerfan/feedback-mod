# Shaft Furnace

A tall stack that smelts iron ore into iron: a **Furnace Hearth** at the bottom, a **Furnace Bosh** above it, any number of **Furnace Shafts** above that, and **Tuyeres** set in the sides that blow in air or hydrogen. The burden of ore and fuel comes down through the stack while the blast rises through it. It stands beside the single-block Improved Blast Furnace of [Furnaces](Furnaces.md).

## Crafting

```recipe
feedback:furnace_hearth
feedback:furnace_bosh
feedback:furnace_shaft
feedback:tuyere
```

## Building it

Stack the hearth, then one bosh, then as many shafts as you want. Set Tuyeres against the sides of any block of the stack. The stack needs no controller. It runs once it has a bosh and a blown tuyere.

## Using it

- **Right-click the hearth with iron ore** to load it, with fuel for the fuel slot, or with a lining item for the lining slot. Any item whose material burns counts as fuel; any item whose material has a service temperature counts as lining.
- **Right-click with an empty hand** to take the iron out. With nothing to take, the click reads the number of shafts and tuyeres, the lining condition and whether the stack is blasting.
- **Sneak and right-click with an empty hand** to take the lining out.
- A **Tuyere** takes air from a [Powered Bellows](Powered_Bellows.md) or [Hand Bellows](Hand_Bellows.md) touching it. It also takes hydrogen by pipe or bucket, up to 1000 mB.

## The blast decides the metal

| Blast | Fuel | Result |
| --- | --- | --- |
| Air from bellows | Coke, charcoal or another fuel hot enough once blown | Cast iron ingots |
| Hydrogen | None | Pure iron ingots, using 450 mB of hydrogen for each ore |

Air burns the fuel: each ore uses a piece of fuel. The blast makes the flame hotter, as bellows do on a firebox: more tuyeres blowing, a hotter fire. The fire has to reach 1400 Tu; a cool fuel, or a weak blast, consumes ore and fuel and makes no iron. A hydrogen blast reduces the ore in a cooler gas and takes up no carbon.

## Height

The burden spends longer in the rising gas the more shafts stand above the bosh, so a taller stack reduces more of its ore into metal. Each ore takes about 10 seconds to come down the hearth and bosh, and 5 seconds more for each shaft. Past 5 shafts the burden takes up carbon and an air blast burns more fuel for every ore.

Four tuyeres blowing make a full blast; fewer slow the descent in proportion.

## Misuse

A fuel flame hotter than the lining can take wears the lining. With no lining item the hearth holds 800 Tu. A worn lining slows the descent, down to a fifth of full speed at worst. Putting a new lining in restores it. A hydrogen blast does not wear the lining.
