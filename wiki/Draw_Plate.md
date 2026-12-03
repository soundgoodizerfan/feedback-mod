# Draw Plate

A die for the die slot of a [Smithing Table](Smithing_Table.md) or [Anvil](Anvil.md) that lets you draw a rod into wire by hand with a hammer. Each metal with a drilled plate has its own, named for it (for example *Copper Draw Plate*).

## Crafting

Make a **Drilled Plate** with a [Drill Press](Drill_Press.md) or [Hand Drill](Hand_Tools.md#hand-drill), then hammer it into a Draw Plate. At a Smithing Table or Anvil, leave the die slot empty, put the drilled plate in the center and work **Hammer out**.

```recipe
feedback:copper_draw_plate
```

## Using it

Put the draw plate in the **Die** slot, left of the hammer slot. With a [Hammer](Hammer.md) in the hammer slot and a rod in the center, the fan's node reads **Draw** and the name of the wire. Click it and play a [work session](Smithing_Table.md#work-sessions).

| In the center | Becomes |
| --- | --- |
| Rod | Wire |
| Wire | Fine Wire |
| Plate | Case |
| Solder ingot | Solder Wire |

Work past what a step needs carries into the next one, so too much on a rod runs on from wire toward fine wire.

## How it works

- The die must be at least as hard as the stock. A softer plate refuses with *The die is too soft for this metal*.
- Each session wears the die by one point. It has 240 points, shown on its durability bar. A worn-out die refuses with *The die is worn out*.
- Cold drawing strains the metal as in a machine ([Work hardening](Metalworking.md#work-hardening)).
- The metal's own rules for the hammer and for heat apply as at any other bench ([Smithing Table](Smithing_Table.md#what-feedback-does)).

See also the [Wire Drawer](Wire_Drawer.md), which draws on a shaft.
