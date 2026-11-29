# Hammer

A hammer you work with by hand, held against a piece in your other hand. It is a modular tool: a **head** on a **handle**. The loose head, without a handle, is what machines take as their striking head. It's the first way to make plates, before you have any machines, and it teaches you the mod's main lesson the hard way. In the hand it works metal that needs no heat (copper, bronze, lead and the like); iron, wrought iron and steel are worked hot at the [Smithing Table](Smithing_Table.md#work-sessions) and the [Anvil](Anvil.md).

## Head shapes

The head is a **hammer head**, shaped as a standard head (four cells of stock), a **Broad-Faced Head** (six cells, heavy, so a harder blow) or a **Narrow-Faced Head** (two cells, concentrates the blow). The head can only carry as much of a swing as its material allows, so a broad head lets a soft material carry more of a blow.

## Crafting

```
S S S
S T S
  T
```

S is Cobblestone and T is a Stick. This gives the first hammer: a stone head on a wooden handle.

## Making a better one

Shape a **Hammer Head** (ingots, blocks, gems, planks or cobblestone) at a bench ([Smithing Table](Smithing_Table.md) for metal, [Stonecutter](Stonecutter.md) for stone, [Woodworking Table](Woodworking_Table.md) for wood), then put it with a handle (stick, rod or bone) in a crafting grid. The head's material sets two things. **How well it carries a swing:** a stone or iron head lands every swing in full, but a light or soft head (bone, copper) lands only a share of it, and the hammer's tooltip shows the St you actually get. **How long it lasts:** about 260 swings for stone and 330 for iron. An iron head is **not** a harder swing: your arm sets the blow, and steel is out of reach of any swing by hand.

## Using it

Hold the hammer in one hand and **one** workpiece in the other, then **hold right-click**. The piece shows in front of your view while you work ([Hand Tools](Hand_Tools.md#working-in-your-hands)). The hammer takes the piece and lands a blow about every third of a second (2.5 a second). Each blow does what a machine's blow does and wears the hammer a point. It plays the hammer's noise and sprays bits of the piece.

The hammer keeps striking until you let go, swap to another item, or no blow can land (the metal is too hard for the swing, or has gone cold). **Letting go hands the piece back as it is**, with no cost. Only one piece is worked at a time. A metal that must be hot to move (iron, wrought iron, steel) is not worked this way; it is shaped at a bench ([Work sessions](Smithing_Table.md#work-sessions)).

Watch the piece change. An ordinary swing lands **7 St**, which is 2 Wu on copper: a copper ingot becomes a **Copper Plate** on the tenth swing, **Copper Foil** on the sixteenth, then **Copper Scrap**.

## At the benches

The [Smithing Table](Smithing_Table.md) holds a hammer in a slot of its own and spends a point of it on every part you shape there. Every shape there needs a hammer whose blow can move the metal (see [What it can work](#what-it-can-work)), and hot metal is struck in a [work session](Smithing_Table.md#work-sessions); a [Mechanical Hammer](Mechanical_Hammer.md) beside the Anvil counts. The [Anvil](Anvil.md) takes a hammer the same way, and forging is played there. The [Woodworking Table](Woodworking_Table.md) takes an axe in the same slot, and the [Stonecutter](Stonecutter.md) takes a [Sawblade](Sawblade.md).

The [Engineering Table](Engineering_Table.md) takes a hammer in its tool row. Its recipes for furnaces, presses and mills ask for one, and its Fit, Repair and Treatise tabs spend a point of it on every act.

## In machines

**Right-click** a [Mechanical Hammer](Mechanical_Hammer.md), a [Mechanical Press](Mechanical_Press.md), a [Pivot Mast](Pivot_Mast.md) (for its Cutting, Breaking and Striking tips) or the crush head of a [Dark Cell](Dark_Cell.md) with a loose **Hammer Head** to seat it as the machine's head; the one it replaces comes back to your hand. A hammer on a handle does not seat. **Sneak and right-click with an empty hand** to pull the head back out. A machine with no head seated does nothing, wears nothing, and says *No head seated*.

The head sets two things in the machine. Its **blow figure**, the St on its tooltip, is the **ceiling** of the machine's blow; a heavier or harder head lifts it, a light or soft one lowers it. And it is the part that wears: it takes the force the machine cannot put into the work (cold or too-hard metal, scrap, gearing past the ceiling), loses condition, and bottoms out at half. It never breaks in a machine and never stops. How fast it wears depends on its edge toughness, durability, mass and corrosion resistance, set against iron, as for any [machine head](Machine_Heads.md#wear); the [Blueprint Table](Blueprint_Table.md) shows it on the hammer face as **Wears X% per 1000 St of overload**. The condition stays on the head, so a worn one moved to another machine is still worn. [Calipers](Instruments.md#calipers) read a seated head's condition while the machine is stopped.

## How hard you swing

Hold the hammer, **sneak and scroll** to pick a swing. The hammer's tooltip says which one it's set to.

| Swing | Strength | Good for |
| --- | --- | --- |
| **Tap** | 4 St | Finishing, and very soft metals like lead and tin |
| **Blow** | 7 St | Copper, zinc, silver, gold (the default) |
| **Heavy blow** | 10 St | Brass and bronze |
| **Mighty blow** | 12 St | The hardest metal a hand can move. Only while you have the **Strength** effect; it drops back to a heavy blow when that wears off |

Harder isn't better. A heavy blow on lead is 20 Wu at a time, so it's easy to swing straight past the plate.

Every blow makes you a little hungrier, and harder swings more so.

The hammer goes on past a finished plate, so the risk is in not watching: let go in time, or the plate thins into foil. See [Metalworking](Metalworking.md).

## What it can work

A swing only moves metal at least as soft as it is strong. A tap (4 St) shapes **tin (1), lead (0.5), zinc (3.5), silver and gold (2.5)**. An ordinary blow (7 St) adds **copper (4)**, and can hammer **nuggets into bullets** (see [Ammunition](Ammunition.md)). A heavy blow (10 St) adds **brass (8), nickel (9) and bronze (10)**; a mighty blow (12 St) adds nothing beyond them. Iron (8) and wrought iron (10) are within a heavy blow's strength but need heat, so they are worked at a bench, not in the hand.

Steel (15), plain thaumium (14), cast iron (20) and anything harder are out of reach by hand; they need a [Mechanical Hammer](Mechanical_Hammer.md) with the right gearing, and steel only inside its working window of 900 to 1100 Tu ([Metalworking](Metalworking.md#hot-metal)).

The same rule holds at the [Smithing Table](Smithing_Table.md) and the [Anvil](Anvil.md), forged shapes or not: a hammer in the slot (or a Mechanical Hammer beside the Anvil) must have a tap or heavy blow at least as strong as the metal's hardness, or the bench says *The hammer is too light to move this metal.* The head carries only a share of the swing, so the tooltip's St is the figure that counts.

Very soft metals move a lot with each blow: 7 St on lead (0.5) is 14 Wu a swing. Tap lead: 8 Wu.

## Wear

In your hand the hammer wears out from **normal use**, one point per blow. A stone head is good for about **260 swings**, around twenty-five copper plates; an iron one lasts longer. A worn-out hammer is *broken*: it lands nothing, but you can mend it on the Repair tab of the [Engineering Table](Engineering_Table.md#repair-tab) instead of throwing it away. A worn head also carries a swing a little less well, near the end.
