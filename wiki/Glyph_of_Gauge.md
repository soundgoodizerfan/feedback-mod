# Glyph of Gauge

A glyph for [Ars Nouveau](Mod_Ars_Nouveau.md) spells that reads what it strikes with the [instruments](Instruments.md) the caster carries.

## Crafting

Scribed at an Ars Nouveau Scribe's Table (27 experience) from a Manipulation Essence, a Brass Plate, a Fine Copper Wire, a glass block and a Source Gem. The glyph exists only with Ars Nouveau installed.

## Using it

Cast it at a block. Without augments it reads temperature. Each of these augments asks for another reading:

| Augment | Reading | Instrument carried | Read from |
|---|---|---|---|
| none | temperature | [Thermometer](Instruments.md#thermometer) or [Pyrometer](Optics.md#pyrometer) | blocks that have a temperature |
| AOE | mass held, in Mu | [Balance Scale](Instruments.md#balance-scale) | the items, fluid and melt inside a block |
| Pierce | pressure, in Pu | [Pressure Gauge](Instruments.md#pressure-gauge) | blocks that hold pressure, such as a boiler, pipe or gas tank |
| Amplify | how full it is, in percent | [Calipers](Instruments.md#calipers) or [Component Tester](Instruments.md#component-tester) | a melt or fluid tank; on a block with neither, the share of item slots in use |
| Dampen | condition (wear), in percent | [Calipers](Instruments.md#calipers) or [Component Tester](Instruments.md#component-tester) | machines that wear, running or stopped |
| Extend Time | rate of warming in Tu/s, negative while cooling | [Thermometer](Instruments.md#thermometer) or [Pyrometer](Optics.md#pyrometer) | heated vessels such as a crucible, boiler or reactor |

- The five reading augments stack, and the figures come in one line in the table's order. With any of them on the spell, temperature is left out.
- Each figure is shown in the step of the finest suitable [instrument](Instruments.md) you carry. Each **Sensitive** augment halves the step of every figure, up to three.
- Without the instrument the answer is words: temperature as cold, warm, hot or glowing, and the other readings as one you cannot put a number to.
- A reading the block does not have is left out of the line. A target with none of the requested readings, or a creature, answers *"Nothing here gives a reading."*

## On a Spell Receiver

Cast onto a [Spell Receiver](Spell_Receiver.md), the glyph writes the temperature of the block behind the struck face into channel 3, at the thermometer's or pyrometer's own step, or 0 without one. Augments do not change what is written.
