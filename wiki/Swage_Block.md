# Swage Block

A cast block of one metal that sits in the die slot of a [Smithing Table](Smithing_Table.md) or [Anvil](Anvil.md) and lets you hammer an ingot into a rod by hand. Every metal makes its own, named for it (for example *Iron Swage Block*).

## Crafting

The block is cast in a [Casting Basin](Casting.md) from molten metal with a **Swage Block Mold**. The mold is a ring of eight bricks around a stick:

```
P P P
P S P
P P P
```

P is a Brick and S is a Stick. Molten metal of any kind freezes into that metal's Swage Block ([Casting](Casting.md#molds)).

## Using it

Put the swage block in the **Die** slot, left of the hammer slot. With a [Hammer](Hammer.md) in the hammer slot and an ingot in the center, the fan's **Hammer out** node becomes **Swage Rod**. Click it and play the same [work session](Smithing_Table.md#work-sessions) as for a plate: set-up, the hot-metal pull, charged blows or **Auto**. Swaging an ingot into a rod takes more work than rolling one in the [Rolling Mill](Rolling_Mill.md#using-it), which still makes rods.

With the die slot empty, **Hammer out** works on the flat anvil face as usual.

## How it works

- The die must be at least as hard as the stock. A softer block refuses with *The die is too soft for this metal*.
- Each session wears the die by one point, shown on its durability bar. A worn-out die refuses with *The die is worn out*.
- The metal's own rules for the hammer and for heat apply as at any other bench ([Smithing Table](Smithing_Table.md#what-feedback-does)).

See also [Metalworking](Metalworking.md#the-other-shaping-machines) for the other routes to a rod.
