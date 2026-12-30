# Experience

Experience is a stored, transferable quantity with two numbers: the **level** it stands at and the **points** held at that level. In your own body the two are locked to the vanilla bar. In a container they are separate: a small container can hold few points at a high level, a big one many points at a low level.

## Containers

An **XP Container** is a vial of crystal, mineral or paper, made at the Stonecutter (crystal, mineral) or the Woodworking Table (paper). A vial is a solid crystal that glows when it holds XP. The **volume** axis (1 to 9) is the size: one, three and nine are a vial, a flask and a carboy, holding that many times the points of a vial. The [material](#materials-that-hold-experience) sets the top level and how many points a vial holds; the size sets only how many vials' worth. A sculk vein makes a vial. The bench offers a vial body in materials that can hold XP. A container can be worn in a [charm slot](Accessories.md#slots).

Use a container (right-click) with points in it to pour all of them into yourself and empty it; your levels follow the vanilla curve.

Sneak-use a container in the air to move up to 20 points between it and you: the lower level gives to the higher. A [Reservoir](Enchanting_Table.md) attunement on a tool is a container too.

Hold a container and its tooltip says how high its level stands (low, moderate, high) and how full it is (empty, part full, nearly full, full); hold `Ctrl` for what the words mean. An [XP Meter](Instruments.md#xp-meter) in your inventory turns the words into figures.

## Materials that hold experience

**Crystals**, paper, lapis, sculk, the sculk shrieker and amethyst bronze hold experience if they lean toward **Thelema** on the Moros [pair](Materials.md#attunement-capacity). A material that leans to Moros, sits in the middle or is [null](Materials.md#null-materials) for the pair, such as diamond, holds none. The figures follow from the leans and capacities:

- **Top level** is 40 at a full lean toward Thelema, and in proportion below that.
- **Points in a vial** are 15 for each level of the top level.
- **Wire conductance** is 0.2 for each point of Fulgur capacity.
- **Wire leak** comes with a material that corrodes easily or is porous by more than its top level makes up for, up to 30%.

| Material | Top level | Points in a vial | Conductance | Leak |
|---|---|---|---|---|
| Spodumene | 9 | 135 | 5 | none |
| Emerald | 10 | 150 | 2 | none |
| Paper | 10 | 150 | 2 | 17.4% |
| Echo shard | 10 | 150 | 5 | none |
| Quartz | 10 | 150 | 7.4 | none |
| Ruby | 10 | 150 | 5 | none |
| Amethyst Bronze | 12 | 180 | 5.6 | none |
| Beryl | 19 | 285 | 5 | none |
| Amethyst | 20 | 300 | 3.6 | none |
| Lapis lazuli | 20 | 300 | 6.2 | none |
| Sculk | 20 | 300 | 6.6 | none |
| Sculk Shrieker | 20 | 300 | 6.6 | none |
| Tourmaline | 20 | 300 | 6.6 | none |
| Garnet | 21 | 315 | 5 | none |
| Spinel | 21 | 315 | 5 | none |
| Nether Star | 40 | 600 | 5 | none |

## Crystal Holder

A block with one slot. Use a container on it to seat it, an empty hand to take it out. The holder puts the seated container's XP on the network; the XP stays in the container, so taking it out takes the XP with it.

```recipe
feedback:crystal_holder
```

## Crystal Bank

A block that seats one XP container. Banks that touch [join](Joined_Blocks.md) into one bank of up to 64 blocks, and the bank is one node on the run. Use a container on the bank to seat it in the next free block, an empty hand to take the last one out. The XP stays in the containers, and breaking a block drops its own container.

```recipe
feedback:crystal_bank
```

The run sees the whole bank as one node, shown by its first block: the points of its containers add, and so do their capacities. It stands at the containers' common level, because the containers seated in it settle to one level; a fuller vial gives to an emptier one.

## XP wire

Wire made of a [material that holds experience](#materials-that-hold-experience) and conducts it. Holders and wires that touch form one network. Containers on it settle toward one shared level and the total points stay the same. How fast depends on the weakest wire: it moves its conductance in points a tick for every level of difference. A leaking wire loses part of what it carries as XP orbs at the wire. Two holders touching without wire settle at once.

```recipe
feedback:xp_wire
```

Any form (sheet, gem, vein and so on) of such a material gives wire of that material. The wire is tinted the color of its material.

The Creative XP Source (operator tab) on a network holds the whole run at the level it is set to.

## Taps

Four blocks put the world's experience into the run they sit on. Each joins the network by touching wire or a holder, and holds nothing itself. XP the run cannot hold drops or stays as orbs.

| Block | Takes | Reach |
|---|---|---|
| **Orb Absorber** | loose XP orbs, once a second | 4 blocks |
| **Ore Tap** | the XP of ore (or any block that pays it) broken near it, by hand or by machine | 8 blocks |
| **Trade Tap** | the XP a villager's trade pays, and the XP a [Counter](Counter.md) transaction pays (3 points per point of villager experience earned; with no tap in reach a Counter pays no XP at all) | 8 blocks |
| **Smelter Tap** | the XP a furnace or other vessel beside it earned from smelting, smoking and blasting recipes, 20 points a second | touching the vessel |

Each tap has a **lever** on it. Right-click the tap with an empty hand to open or shut its draw; a redstone signal on it holds it shut. This holds for the four blocks above and the [Catalyst Tap](Sculk.md#catalyst-tap).

The lever leans one way when the draw is open and the other when it is shut. A tap's front plate shows its sensing part: amethyst on the Ore Tap, emerald on the Trade Tap, a sculk catalyst on the Catalyst Tap, a hopper on the Smelter Tap.

Heavy oil from echo crude, heated in a vessel, adds its experience to the same bank ([Echo crude](Fractionating_Column.md#echo-crude)), and a Smelter Tap drains it the same way.

A vessel with no Smelter Tap keeps what it earned, up to a cap, and spills it as orbs when it is broken. Smelting, smoking and blasting recipes, vanilla or from other mods, earn XP. Steel, ceramics and alloys earn none.

### Crafting the taps

```recipe
feedback:orb_absorber
```

[Sculk](Sculk.md) covers the Catalyst Tap and the [Sculk Relay](Sculk.md#sculk-relay).

```recipe
feedback:ore_tap
feedback:trade_tap
feedback:smelter_tap
```

### Tap parts

```recipe
feedback:ore_pickup
feedback:token_reader
feedback:charge_cell
feedback:vessel_port
```

## Disenchanting Stone

```recipe
feedback:disenchant_stone
```

Right-click it with an attuned part, or an assembled tool carrying attuned parts, to grind one attunement off. Half of what an enchanting session costs comes back as XP, into a run touching the stone, or as orbs if none has room. Flaws from loading the part [past capacity](Enchanting_Table.md#writing-past-capacity) and flaws that are part of the effect go with it, as does anything it [leaked](Enchanting_Table.md#leaking). Flaws from a poorly written word stay. The stone takes one attunement at a time, in alphabetical order of the effect. On a tool it takes the first in that order across all its parts, from the first part carrying it, and the tool's stats are recalculated.

## Drawing from a run

An [Enchanting Table](Enchanting_Table.md) touching a Crystal Holder, XP wire or other node of a run pays a session out of the run when the run stands at level 5 or higher and holds the points. It spends the run's points before yours. A Creative XP Source pays without spending.

An attuned machine touching a run draws from it the same way, at the level its effect needs; see [Paying for attunements](Enchanting_Table.md#paying-for-attunements). A Crystal Bank counts as a Crystal Holder for this.

Sneak-use a [Reservoir](Enchanting_Table.md) tool on any node of a run: the lower level gives to the higher, up to 20 points a use. A tool below the run's level draws from it; a tool above it gives back.

## Sculk

A [Culture Dish](Sculk.md) is a node that grows its own sculk store from XP on the run, and a [Sculk Grower](Sculk.md#sculk-grower) beside it harvests it without a hand; a Catalyst Tap feeds a run from deaths nearby, and Sculk Relays join runs across distance.

## Where to see it

Jade shows the seated container in words, and whether a run is moving or settled. With an XP Meter carried it shows level, points, flow and leak. Looking at a vessel that holds banked XP shows "Holds banked XP", or "Banked XP" with the figure when you carry an XP Meter; the line is absent while the vessel holds none.
