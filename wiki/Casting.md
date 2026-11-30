# Casting and Alloys

Melt metal in a [Crucible](Crucible.md) or [furnace](Furnaces.md), pour it into a mold, and wait for it to set.

## Melting

Put meltable things in a hot crucible and they melt into its tank once they reach their melting point:

| Put in | Melts into |
| --- | --- |
| Copper ore, raw copper | Molten Copper |
| Gold ore, raw gold | Molten Gold |
| Iron ore, raw iron, Hematite, Limonite, Magnetite | Molten Cast Iron (see [Guide: Making Wrought Iron](Guide_Making_Wrought_Iron.md) for wrought iron) |
| Iron Ingot (cast iron) | Molten Cast Iron |
| Tin, Zinc or Lead Ingot | Molten Tin / Zinc / Lead |
| Sand or Red Sand | Molten Glass |
| Nether Quartz | Molten Quartz Glass (casts into a Quartz Glass ingot) |
| Ruby, Jade, Garnet or Tourmaline | Molten Ruby / Jade / Garnet / Tourmaline |
| Scrap, Swarf or Dust of any metal with a molten form | Molten metal (scrap and swarf give 36 mB) |

JEI lists each melting point: tin 232 Tu, lead 327, zinc 420, gold 1064, copper 1085, cast iron 1200, glass 1400, wrought iron 1500, iron 1538, quartz glass 1710. An ingot makes one ingot's worth, **144 mB**. An ore makes only part of its metal, and more of it the finer the stage it is melted at ([Ore Processing](Ore_Processing.md#how-much-metal-each-stage-gives)).

Melting takes time. Each slot melts one piece at a time, and the slots [share the heat](Crucible.md#melting). With heat to spare a piece takes about half a second for an ingot, nine times that for a block, a fraction of it for dust, and the finer the form the sooner it is done. A crucible's tank holds 1296 mB, nine ingots. If the tank is full, anything else that melts is lost.

## Molds

A mold's shape names a form. Any metal or glass with a molten fluid freezes into that form of itself at its own melting point. Each mold takes its full amount, **144 mB** unless its entry says otherwise.

- **Ingot Mold**: casts one ingot. Craft it from three Bricks in a row, a flat tray. Fired clay, so no metal needed to make your first one.
- **Rod Mold**: casts a melt straight into a rod, for any metal or glass that has a rod form (cast iron has none). Craft it from a Brick, a Stick and a Brick in a row.
- **Ball Mold**: casts **eight round balls** from one ingot's worth (see [Bullet shapes](Ammunition.md#bullet-shapes)).
- **Bullet Mold**: casts **eight bullets** from one ingot's worth. Crafted from two Wrought Iron Drilled Plates and two Sticks (see [Ammunition](Ammunition.md#bullets)).
- **Block Mold**: casts a glass block of the melt's glass (a [Block of Uranium Glass](Materials.md#uranium-glass-block), for one). It takes **1296 mB**, a block's worth, and a basin fills it across several pours. Four Wrought Iron Plates in a square.
- **Glass Pane Mold**: casts **3 Glass Panes** from 144 mB of molten glass.
- **Glass Bottle Mold**: casts a **Glass Bottle** from 144 mB of molten glass.
- **Swage Block Mold**: casts a [Swage Block](Swage_Block.md) of the melt's metal. Eight Bricks around a Stick.
- **Atomising Mold**: see [below](#atomising-mold).

```
Block Mold         Glass Pane Mold   Glass Bottle Mold

  D D                D D               D S D
  D D                S                   D
```

D is a Wrought Iron Drilled Plate and S is a Stick.

A mold's tooltip shows what it holds: *Empty*, or the melt and its amount, what it makes, and whether it is *Still molten* or *Set: use it to turn it out*. A melt the mold cannot shape reads *This mold can make nothing of it*.

### Atomising Mold

Made from three Wrought Iron Drilled Plates over a Stick:

```
D D D
_ S _
```

D is a Wrought Iron Drilled Plate and S is a Stick. Set it in a [Casting Basin](Casting.md#casting-basin), pour a melt into it and right-click the basin with a Water Bucket: the melt shatters at once into **Dust** of that metal. This is the way to make dust of a ductile metal; the [Rolling Mill](Rolling_Mill.md#grinding-to-dust) only grinds brittle stock. Dust melts faster than an ingot, but burns off in an open vessel; see [Materials](Materials.md#dust).

### Tool part molds

- **Pickaxe Head Mold**: casts a **Pickaxe Head**.
- **Axe Head Mold**: casts an **Axe Head**.
- **Shovel Head Mold**: casts a **Shovel Head**.
- **Hoe Head Mold**: casts a **Hoe Head**.
- **Sickle Head Mold**: casts a **Sickle Head**.
- **Hammer Head Mold**: casts a **Hammer Head**.
- **Saw Blade Mold**: casts a **Saw Blade**, the blade a [Sawblade](Sawblade.md) is made from.

Each takes one ingot's worth, **144 mB**, of copper, bronze, brass, iron, wrought iron, cast iron, tin, lead, zinc, gold or silver, and casts **one cell** of the part in that metal. A cast head is about a third of the weight and durability of a forged one. The part carries its metal: a Copper Pickaxe Head, a Silver Saw Blade. Assemble it at a bench as usual (see [Tools and Weapons](Tools_and_Weapons.md#putting-one-together)). Blades, and shears, are shaped at a bench instead.

```
P P P    P P    P
  S      P S    P
                S

P P   P P     P P P
  S     S P   S   S

P P P
P P P
  S
```

The first row is the Pickaxe, Axe and Shovel Head Molds; the second is the Hoe, Sickle and Saw Blade Molds; the last is the Hammer Head Mold. P is a Brick and S is a Stick.

### Pouring

1. **Right-click the crucible** with an empty mold. It takes a full mold's worth, or nothing.
2. The filled mold is **as hot as the melt**. It's a hot item and cools like one.
3. Once it's cooled enough to set (glass sets below 1400 Tu), **right-click in the air** to knock out the casting.

A [Casting Basin](Casting.md#casting-basin) under the crucible pours into up to four molds, or into an open pool, without the hand work.

You can pour copper, gold, iron, wrought iron, cast iron, tin, zinc, lead, silver, antimony, vanadium, indium, mercury, ruby, jade, garnet, tourmaline, bronze, brass, the other alloys above, glass, borosilicate glass, uranium glass and quartz glass. Plastic melts ([Polyethylene Melt, Soul Resin Melt, Polyester Melt](Materials.md#making-polymers)) pour into an Ingot Mold the same way and set at 100, 150 and 255 Tu.

## Casting Basin

A trough that takes the pour from a [Crucible](Crucible.md) or vessel set above it and holds the melt while it sets. It holds up to four molds, or serves as an open pool when it holds none.

```
  B B B
  B   B
```

B is any brick.

- **Place a crucible or vessel directly above it.** Its melt runs down into the basin. A [Smeltery Faucet](Smeltery.md#faucet) pours into it from the side.
- **Right-click** the basin to open its four mold slots. Only molds fit.
- **Sneak and right-click with an empty hand** to knock out whatever has set. Anything still molten stays.
- **Right-click with a Water Bucket** to quench: everything in the basin drops to room temperature at once. A pour in an [Atomising Mold](#atomising-mold) shatters into dust.
- **Right-click with a full Copper Bucket** of melt to pour the bucket into the basin, as a vessel above would.

With molds set, the melt fills them in order, first slot to last: each mold takes its [full amount](#molds), then the next. Each is an ordinary filled mold, as hot as the pour, cooling by itself; you can lift it out and use it by hand instead of knocking it out. Mold slots that hold a different melt are skipped.

In the basin's screen a hot ingot glows in its mold, sparks lift off glowing stock and steam rises off warm ingots. A ring runs across a bar, and a clink sounds when an ingot sets.

With no molds, the basin is an **open pool** that takes one block's worth, **1296 mB**, and cools as a single heap. Once it has set, knocking it out gives the block of that metal, or nine ingots where the metal has no block.

The basin keeps pouring into whatever has room and does not know whether the last pour has set. Leave a pour in and the next one lands on top of it.

## Alloys

Melt two metals into the **same crucible or furnace** in the right proportions and the tank becomes an alloy:

| Alloy | Mix |
| --- | --- |
| **Bronze** | about 9 parts copper to 1 part tin (90%) |
| **Brass** | about 2 parts copper to 1 part zinc (65%) |
| **Stainless steel** | about 3 parts steel to 1 part chromium and nickel together (74% steel, 18% chromium, 8% nickel) |
| **Manganese steel** | about 7 parts steel to 1 part manganese (87% steel) |
| **Thorium-tungsten** | about 9 parts tungsten to 1 part thorium (90%) |
| **Duralumin** | about 93.5% aluminum, 4.4% copper, 1.5% magnesium, 0.6% manganese |
| **Nichrome** | about 4 parts nickel to 1 part chromium (80%) |
| **Wood's metal** | about 50% bismuth, 25% lead, 12.5% tin, 12.5% cadmium |
| **Beryllium copper** | about 98% copper, 2% beryllium |
| **Invar** | about 64% iron, 36% nickel |
| **Electrum** | about 3 parts gold to 1 part silver (75%) |
| **Amethyst bronze** | about 92% bronze, 8% amethyst (6 to 10%; the amethyst is a solid, see below) |
| **Constantan** | about 55% copper, 45% nickel |
| **Cupronickel** | about 70% copper, 30% nickel |
| **Alnico** | about 51% iron, 24% cobalt, 14% nickel, 8% aluminum, 3% copper |
| **High-speed steel** | about 80% steel, 6.5% tungsten, 5% molybdenum, 4% chromium, 2% vanadium |
| **Titanium 6Al-4V** | about 90% titanium, 6% aluminum, 4% vanadium |
| **Stellite** | about 62% cobalt, 28% chromium, 8.5% tungsten |
| **Pewter** | about 91% tin, 7.5% antimony, 1.5% copper |
| **Babbitt** | about 89% tin, 7% antimony, 4% copper |
| **Bell metal** | about 78% copper, 22% tin |
| **Shakudo** | about 96% copper, 4% gold |
| **Galinstan** | about 68% gallium, 21.5% indium, 10% tin |
| **Lead-aluminum alloy** | about 90% aluminum, 10% lead (86 to 94% aluminum; **only in free fall**, see below) |
| **Redstone-chromium** | about 1 part chromium to 1 part molten redstone (each 40 to 60%) |

The ratio has some leeway, but not much. If the mix is **off**, the tank looks **empty**. The metal is still in there, but it isn't anything with a name, so nothing pours. **Add more of whichever metal is short** to bring it back into range.

JEI's *Mixing* card lists every alloy with the share of each metal it needs, and both crucibles are catalysts of that card.

[Furnaces](Furnaces.md) share the tank, so copper and tin make bronze in a furnace as in a crucible.

### Solids stirred into a melt

Some mixtures carry a **dispersed solid**: a part that does not melt at the pour. For amethyst bronze it is amethyst. Put the stock into a vessel that already holds the melt and it joins as a suspended solid. It counts by volume toward the alloy's window, fills the tank like any melt and leaves with the melt when you pour. JEI's *Mixing* card marks such a part "(solid, stirred in)".

### Free-fall casting

Lead-aluminum alloy resolves only in a vessel standing in the [Gap](The_Gap.md#living-in-it). On the ground the heavier lead sinks out of the aluminum and the melt resolves to nothing, as an off-ratio mix does; where nothing sinks the two stay mixed. JEI's *Mixing* card notes "Only in free fall".

### Liquid metals

Mercury and galinstan are liquid at room temperature. Their fluids are cool, dark and runny and give off no glow. A frozen piece of either, made in a casting basin chilled by a [Cryocooler](Cryocooler.md), melts back where it lies loose on the ground: a block's worth becomes a source block, a nugget runs into the floor, and anything else spreads as a flowing level for each eighth of a bucket. In a pack or a chest it stays frozen.

Alloys that need a solid item beside the melt (the carbides) are made in the [Mixer](Mixer.md#alloying-with-heat). The Mixer can also alloy molten metals with no solid item, as the crucible does. Cermet is pressed and sintered instead, see [Furnaces](Furnaces.md#sintering).

## Glazing

Right-click a crucible holding **Molten Glass** with a **Ceramic** in hand to dip it, and you get **Glazed Ceramic**. The glass has to be hot.

Ceramic itself comes from firing a **Clay Ball** in a [Kiln](Furnaces.md) or other vessel (see JEI). Past 1400 Tu the batch is ruined into Cracked Ceramic.

## Hot dipping

Dip a finished metal piece into a hot bath of zinc or tin and it comes out with a coat of that metal. Tools, weapons and armor qualify: pickaxe, axe, shovel, hoe, sword, shield, sickle, shears, saw blade, hammer, hand knife, spatula, helmet, chestplate, leggings and boots. Only finished pieces take a coat, not raw ingots or plates.

Hold the piece and right-click a vessel (a Thermal Vessel or a Crucible) that holds the melt, at the temperature below:

| Melt | Keep it at | Coat per dip |
| --- | --- | --- |
| Molten Zinc | 430 Tu or more | 0.5 Qu |
| Molten Tin | 240 Tu or more | 0.25 Qu |

Each dip draws **36 mB** from the vessel. The piece comes back at the bath's temperature, and its tooltip names the coat (as in "Zinc plated") and how it came out. The coat adds its metal's corrosion resistance, as in [electroplating](Tools_and_Weapons.md#plating). A plate can also take a coat by [cladding](Rolling_Mill.md#cladding) at the Rolling Mill.

Dipping again thickens the coat:

- **Zinc** lays 0.5 Qu a dip. One to three dips make a sound coat; a fourth burns it.
- **Tin** lays 0.25 Qu a dip. One dip is patchy; two to seven are sound; eight burn it.

The coat is judged by the same thresholds as an [electrolytic coat](Electrolytic_Cell.md#electroplating): under 0.45 Qu is **patchy**, 0.45 to 1.8 Qu is **plated** (a good coat), and over 1.8 Qu is **burnt dark**, a thick coat that holds poorly.

Dipping a piece in a different metal replaces its coat. Dipping it in the same metal adds to the coat it already has. A piece dipped in a bath hotter than its metal can stand picks up flaws, more the further past it goes.

**Overrun.** Dipping on past a coat of 1.8 Qu leaves the piece with forging flaws, one more for each further half Qu, up to 3. Dip well beyond that and every further dip thins the piece itself, the way over-hammering does, until it is scrap.

### Enamel

Enamel is fired, not dipped. Put a piece that can take a coat and a **Glass Ingot** (the frit) in a [Kiln](Furnaces.md) and hold it between **1100 and 1320 Tu**, best at 1250, for the firing time shown in JEI. The piece comes out with a **glass coat** of 0.5 Qu, which is proof against corrosion. The coat's thickness also scales how much corrosion resistance and armor skin the piece gets, and on a shield a thick coat halves the heat that reaches the hand, up to a point.

Glass is brittle. A hard hit chips a share of the coat off, and the tooltip reads **Coat chipped**. Fire the piece in the Kiln again with another Glass Ingot and the coat is made whole. Zinc and tin coats never chip.

## Washing clay

Right-click a vessel (a Thermal Vessel or a Crucible) holding water with dirt, gravel or mud in hand to dip it. Each dip takes one item and 250 mB of water. Dirt and gravel each give 1 **Clay Ball**; mud gives 2. A **wheat** dipped the same way gives 1 [Dough](Dough.md).

An item already sitting in the vessel's slots takes the same dip when the vessel holds water: dirt becomes clay and wheat becomes dough, each drawing 250 mB. Food with no dip for the bath it sits in cooks, dries and chars as usual.

## Stained glass

Cast glass takes color from a dye. Right-click a vessel (a Thermal Vessel or a Crucible) holding water with a vanilla dye in hand, the way a ceramic is [glazed](#glazing), and **288 mB** of the water becomes 288 mB of that color's dye fluid. The dye fluid exists only inside containers.

Then right-click a vessel holding the dye fluid with a **Glass Block** or **Glass Pane** in hand. It comes out as that color's stained glass block or pane, taking **36 mB** each, so 288 mB of dye stains eight.

## Notes

Tin, zinc and lead grow in the ground like any ore. Kaolinite lies as soft white deposits in the hills (see [Ore Deposits](Ore_Deposits.md)).
