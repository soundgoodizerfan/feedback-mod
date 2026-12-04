# Crystal Materials

Gems, quartz and crystalline ores. Jade, a [mineral](Mineral_Materials.md), is covered here with the other gems.

## Crystals

Sorted by name. **Hardness** is in St, **density** is Mu per mB, and temperatures are in Tu ([what the figures do](Materials.md#what-the-figures-do)).

| Material | Hardness | Density | Melts at | Stands |
| --- | --- | --- | --- | --- |
| Amethyst | 108 | 2.65 | 1650 Tu | 990 Tu |
| Beryl | 147 | 2.76 | 1650 Tu | 990 Tu |
| Cuprite | 29 | 6.1 | 1232 Tu | 739 Tu |
| Diamond | 981 | 3.51 | 3550 Tu | 2130 Tu |
| Echo Shard | 78 | 3 | 1500 Tu | 900 Tu |
| Emerald | 147 | 2.76 | 1650 Tu | 990 Tu |
| Galena | 7.5 | 7.5 | 1115 Tu | 669 Tu |
| Garnet | 120 | 4.1 | 1315 Tu | 789 Tu |
| Nether Star | 90 | 3.4 | 3000 Tu | 2000 Tu |
| Prismarine | 49 | 2.8 | 1600 Tu | 800 Tu |
| Pyrite | 147 | 5 | 742 Tu | 445 Tu |
| Quartz | 108 | 2.65 | 1710 Tu | 1000 Tu |
| Rheniite | 7 | 7.6 | 1000 Tu | 600 Tu |
| Ruby | 200 | 4 | 2072 Tu | 1400 Tu |
| Spinel | 140 | 3.58 | 2135 Tu | 1243 Tu |
| Spodumene | 70 | 3.18 | 1420 Tu | 852 Tu |
| Thorianite | 6.5 | 10 | 3300 Tu | 2800 Tu |
| Tourmaline | 100 | 3.1 | 1100 Tu | 660 Tu |
| Vanadinite | 10 | 6.9 | 1000 Tu | 600 Tu |

The ores among them are listed under [ore minerals](Mineral_Materials.md#ore-minerals).

## Parts and protection

| Material | Hardness | Grip friction | Stands | Used for |
| --- | --- | --- | --- | --- |
| Diamond | 981 |  |  | armor: nothing pierces it; insulates electrical lines; can be [grown](#synthetic-diamond) |
| Emerald | 147 |  | 990 Tu | transparent crystal; insulates electrical lines; lases in a [Laser](Laser.md) |
| Ruby | 200 |  | 1400 Tu | transparent crystal; glows under current; lases in a [Laser](Laser.md) |
| Spinel | 140 |  | 1243 Tu | transparent crystal; see [Spinel](#spinel) |
| Garnet | 120 |  | 789 Tu | transparent crystal |
| Tourmaline | 100 |  | 660 Tu | transparent crystal that makes a voltage when squeezed or when its temperature changes |

## Gems

**Ruby**, **Jade**, **Garnet**, **Tourmaline** and **Beryl** are gems: their ore block drops the cut stone (*Ruby*, *Jade*, *Garnet*, *Tourmaline*, *Beryl*). They have no ingot. Ruby, Jade, Garnet and Tourmaline have no ore stage (crushed, concentrate, tailings); Beryl does, and is also an ore of beryllium ([Ore minerals](Mineral_Materials.md#ore-minerals)). Each is mined from its own vein ([Ore Deposits](Ore_Deposits.md#gems)).

- **Ruby** is a hard, transparent crystal (hardness 200). It stands 1400 Tu and **glows under an electric current**.
- **Jade** is not a crystal but a tough mineral (hardness 65), the toughest of the four (toughness 45).
- **Garnet** is transparent and hard (hardness 120) but brittle. It is slightly toxic. Its gem or dust is the grit a [Waterjet Head](Power_Cutter.md#heads) cuts with.
- **Tourmaline** is transparent and **piezoelectric** (coupling 0.6): squeezed, it makes a voltage. It is also **pyroelectric** (coupling 1.0): a change of temperature makes a charge, which the [Pyroelectric Plate](Pyroelectric_Plate.md) senses. It is slightly toxic.

Ruby, Jade, Garnet and Tourmaline melt like a metal, into **Molten Ruby**, **Molten Jade**, **Molten Garnet** and **Molten Tourmaline** ([Casting](Casting.md#melting)). Like other brittle stock they grind to dust in the [Rolling Mill](Rolling_Mill.md#grinding-to-dust).

Ruby, Garnet, Tourmaline, Beryl and Jade each also come as a cut stone, an item named for the gem (*Ruby*, *Garnet*, *Tourmaline*, *Beryl*, *Jade*), dropped by their ores. A cut stone is ground to dust or worked into crystal plate like other gems.

## Spinel

A hard, transparent crystal (hardness 140, density 3.58) that stands 1243 Tu and is not mined: it is sintered from **Alumina** and **Dolomite Dust** at 1500 to 1750 Tu, best near 1600, and comes out as a raw stone. It melts at 2135 Tu. Like other brittle stock it grinds to dust in the [Rolling Mill](Rolling_Mill.md#grinding-to-dust).

## Synthetic diamond

Diamond can be grown, starting from a **Diamond Seed**, a chip of diamond for a crystal to grow on. Two ways make one:

```recipe
feedback:diamond_seed
```

Diamond Grit comes from a [Shock Capsule](Shock_Capsule.md) set off by a blast. It is also diamond's lump form, so it serves as the grit stock of an [Abrasive Wheel](Grinding_Wheel.md) and as edge or tip stock of a [Sawblade](Sawblade.md).

A seed then grows in a [Reactor](Reactor.md#the-reactions), two ways:

- **High pressure.** Graphite and a seed in the hopper, an iron, nickel or cobalt ingot as the bed, argon as the pressure medium. One Diamond, then the argon comes back.
- **Vapor growth.** A seed in the hopper, a thin mix of methane and hydrogen. Two Diamonds, and most of the hydrogen comes back.

Held too hot, either one gives Graphite. The windows and the pressure to hold are in the Reactor's table.
