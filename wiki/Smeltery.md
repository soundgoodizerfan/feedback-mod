# Smeltery

A smeltery is a [Crucible](Crucible.md) built as a room: a box of masonry with a **Smeltery Controller** set in its wall. It melts by the block instead of the ingot, and a **Smeltery Faucet** pours the melt into a [Casting Basin](Casting.md#casting-basin).

## Crafting

**Smeltery Brick** is fired, not crafted. Put 2 clay balls and any sand in a hot vessel such as a [Crucible](Crucible.md) and hold it between 800 and 1100 Tu (best near 900 Tu). It gives 2 bricks. Held too hot (past 1300 Tu) the batch cracks.

**Smeltery Bricks** (the block):

```
  B B
  B B
```

B is a Smeltery Brick.

**Smeltery Faucet:**

```
  B R B
    B
```

B is a Smeltery Brick, R is a bronze rod.

**Smeltery Controller** is made at the [Engineering Table](Engineering_Table.md) with a [Hammer](Hammer.md) and 2 rivets:

```
  B B B
  R P R
  B B B
```

B is a Smeltery Bricks block, R is a bronze rod, P is a bronze plate.

## Building it

Build an open-topped box and set the controller into one of its walls with its face pointing into the box.

- The inside is **3 to 9 blocks** wide, **3 to 9** deep and **2 to 9** high.
- The floor and the four walls are solid blocks, each made of a material that has a service temperature (brick, stone, metal and the like). Smeltery Bricks hold up to **1300 Tu** and pass only half as much heat through as plain brick, so a wall of them keeps more of the fire in.
- The cells above the floor are air, and the top is open.
- The controller and the faucet can stand in the wall like any wall block.

When the box is not whole, the controller does not run and Jade names what is missing.

## Using it

- **Right-click the controller with an empty hand** to open its screen, laid out like the [Crucible](Crucible.md#using-it): charge slots, a heat gauge and a tank gauge.
- **Drop items into the open top** and they fall into free charge slots one at a time, then melt as they heat. Anything living that stands in the pit while it is hot and holds melt is burned.
- Every interior cell holds **1296 mB** of melt (a block of metal), and every floor cell gives one charge slot. A 9 by 9 by 9 box holds a great deal of metal.
- The screen shows three rows of nine slots. With more slots than that, scroll the rows with the mouse wheel. Shift-clicking a stack fills free slots out of sight too.
- Slots [share the heat](Crucible.md#melting) and each tooltip says [what its piece is doing](Heat.md#what-each-piece-is-doing).

## Heat

Fire reaches the smeltery through the floor and the walls. Set a [Firebox](Firebox.md), a burner, a [Heating Coil](Heating_Coil.md) or other heat source against them, as many as you like, or put lava under the floor. The hottest source sets how hot the box climbs, and the more wall and floor blocks the fire touches, the harder it pulls.

A bigger box has a lot of wall to warm, so it heats slowly, but it loses heat only through its faces and holds the heat better. Walls of a good insulator keep more heat in.

## What you see and hear

- **Melt surface:** melt fills the pit with a glowing, shimmering surface, bright in the middle and crusting darker toward the walls.
- **Charge:** each piece of charge shows as a glowing lump in the pit, as hot as the piece itself.
- **Walls:** as the pit heats, a warm wash climbs the inside walls and lights the rim.
- **Hot melt:** embers, smoke and flame rise off it. A lava rumble and a fire crackle play, louder the bigger and hotter the pit.
- **Dropping an item in:** it splashes and hisses. A wet or organic item also gives off steam.

## Wall limit and breaches

The hottest the smeltery can run is the **service temperature of its weakest wall block**. Jade shows that block and its wear: whole, scorched, cracking or failing.

A smeltery of Smeltery Bricks, at 1300 Tu, melts copper, bronze, brass, gold and cast iron, but not steel or wrought iron ([melting points](Casting.md#melting)).

Run hotter than that and the block wears and smokes. The weakest wall block glows white-hot and pulses as it wears, with smoke, sparks and crackle, so you can see which block will fail. When it is spent it breaks, and the melt runs out of the hole and settles into the world as [molten metal](Molten_Metal.md). Someone standing near the hole is burned by it. Replace the weakest block with one that stands more heat, or run the box cooler.

## Faucet

Set a Smeltery Faucet into the wall with its spout turned outward. A click or a redstone signal opens it; a second click shuts it. An open faucet pours **144 mB a second** (an ingot's worth) into the [Casting Basin](Casting.md#casting-basin), or any block that takes fluid, in the cell below its outer face. The pour shows as a falling stream with a sound, and a pop where it lands.

## See also

- [Heat](Heat.md): how vessels warm and cool
- [Casting and Alloys](Casting.md): molds and alloys
