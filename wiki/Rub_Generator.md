# Rub Generator

Friction electricity by hand. Rub a rod of an insulator and it holds a charge, which the generator gives to a line as a small low-voltage burst. Wired to a [Leyden Jar](Leyden_Jar.md), the bursts add up.

## Crafting

```recipe
feedback:rub_generator
```

## Using it

- **Right-click** with a rod to seat it. Any item of an insulating material rated above LV works; such as amber. The rod it replaces comes back.
- **Right-click with an empty hand** to rub the rod. Each rub leaves charge on it. When the rod holds all it can, a message says so.
- **Sneak and right-click with an empty hand** to take the rod out. Breaking the block drops it.

## How it works

An insulator holds a charge on its surface, and the better the rod's insulation band, the more each rub leaves ([Polymer Materials](Polymer_Materials.md#polymer-insulation) lists the bands). The charge leaks away slowly on its own.

The generator is an LV source. It draws its charge off into the line it is wired to, up to 2 A, while the rod holds charge. The output is a short burst: it charges a Leyden jar, or runs something small while the rod's charge lasts. See [Electricity](Electricity.md).
