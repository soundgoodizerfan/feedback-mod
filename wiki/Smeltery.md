# Smeltery

A smeltery is a [Crucible](Crucible.md) built as a room: a box of masonry with a **Smeltery Controller** set in its wall. It holds blocks' worth of metal. A **Smeltery Drain** in the wall offers the melt to a **Smeltery Faucet**, which pours it into a [Casting Basin](Casting.md#casting-basin) or a [Casting Table](Casting_Table.md).

## Crafting

**Smeltery Brick** is made by firing: hold the batch in a hot vessel such as a [Crucible](Crucible.md) between 800 and 1100 Tu (best near 900 Tu). Held too hot (past 1300 Tu) the batch cracks.

```recipe
feedback:smeltery_brick
feedback:smeltery_bricks
feedback:smeltery_drain
feedback:smeltery_faucet
feedback:smeltery_controller
```

## Building it

<!-- guide-scene: smeltery.snbt 4 -->

Build an open-topped box and set the controller into one of its walls with its face pointing into the box.

- The inside is **3 to 9 blocks** wide, **3 to 9** deep and **2 to 9** high.
- The floor and the four walls are solid blocks, each made of a material that has a service temperature (brick, stone, metal and the like). Smeltery Bricks hold up to **1300 Tu** and pass only half as much heat through as plain brick, so a wall of them keeps more of the fire in.
- The cells above the floor are air, and the top is open.
- The controller and any drains count as wall blocks.

When the box is not whole, the controller does not run and Jade names what is missing.

The [Coke Oven](Coke_Oven.md) is a closed box built the same way, for charcoal and coke.

## Using it

- **Right-click the controller with an empty hand** to open its screen, laid out like the [Crucible](Crucible.md#using-it): charge slots on the left, the Heat gauge and Melt tank on the right and a status line over the slots. The screen is drawn in the smeltery's own brick inside an iron band, and embers and firelight rise from the bottom as it heats. Hover the tank for amounts. The tank shows a [layered melt](Casting.md#layered-melts) the same way.
- **Drop items into the open top** and they fall into free charge slots one at a time, then melt as they heat. Anything living that stands in the pit while it is hot and holds melt is burned.
- A [pipe](Pipe.md) against the walls fills the tank with molten metal and drains it, top layer first.
- Every interior cell holds **1296 mB** of melt (a block of metal), and every floor cell gives one charge slot.
- The screen shows three rows of nine slots. With more slots than that, scroll the rows with the mouse wheel. Shift-clicking a stack fills free slots out of sight too.
- Melt amounts read as blocks, ingots, nuggets and leftover mB. Every layer in the tank gauge is at least 4 pixels tall.
- Carrying an item over a charge slot says **Will melt** or **Too cold to melt** at the smeltery's current temperature; with a [Thermometer](Instruments.md#thermometer) it adds the item's melting point and the smeltery's temperature. Items with no melting point get no line.
- [Jade](Mod_Jade.md) lists what the smeltery holds.
- Slots [share the heat](Crucible.md#melting) and each tooltip says [what its piece is doing](Heat.md#what-each-piece-is-doing).

## Heat

Fire reaches the smeltery through the floor and the walls. Set a [Firebox](Firebox.md), a burner, a [Heating Coil](Heating_Coil.md) or other heat source against them, as many as you like, or put lava under the floor. The hottest source sets how hot the box climbs, and the more wall and floor blocks the fire touches, the harder it pulls.

A bigger box has a lot of wall to warm, so it heats slowly, but it loses heat only through its faces and holds the heat better. Walls of a good insulator keep more heat in.

## What you see and hear

- **Melt surface:** melt fills the pit with a glowing, shimmering surface, bright in the middle and crusting darker toward the walls. The surface rises and falls with pours and draws.
- **Layers:** each settled layer of a [layered melt](Casting.md#layered-melts) is drawn from the bottom up in its own color, dross in gray.
- **Windows:** through a wall block that does not block sight, such as glass, the layers show side-on.
- **Charge:** each piece of charge shows as a glowing lump in the pit, as hot as the piece itself.
- **Walls:** as the pit heats, a warm wash climbs the inside walls and lights the rim.
- **Hot melt:** embers, smoke and flame rise off it. A lava rumble and a fire crackle play, louder the bigger and hotter the pit.
- **Dropping an item in:** it splashes and hisses. A wet or organic item also gives off steam.

## Wall limit and breaches

The hottest the smeltery can run is the **service temperature of its weakest wall block**. Jade shows that block and its wear: whole, scorched, cracking or failing.

A smeltery of Smeltery Bricks, at 1300 Tu, melts copper, bronze, brass, gold and cast iron, but not steel or wrought iron ([melting points](Casting.md#melting)).

Run hotter than that and the block wears and smokes. The weakest wall block glows white-hot and pulses as it wears, with smoke, sparks and crackle, so you can see which block will fail. When it is spent it breaks, and the melt runs out of the hole and settles into the world as [molten metal](Molten_Metal.md). Someone standing near the hole is burned by it. Replace the weakest block with one that stands more heat, or run the box cooler.

## Damper in the wall

A [Damper](Damper.md) set into the wall in place of a wall block counts as wall while it is shut. Open, it lets heat out of the box, which cools the smeltery.

## Drain

A **Smeltery Drain** is set into the wall like any wall block and offers the melt at its outer face, where each side face has a bronze-lipped outlet for a faucet to seat on. It counts as wall and does not limit the smeltery's temperature.

From a [layered melt](Casting.md#layered-melts), a drain gives its faucet the layer standing level with the middle of the drain block. A drain above the surface gives the top layer. Set drains at different heights to tap different layers. An Unnamed mix at the drain's height pours nothing.

## Faucet

Set a Smeltery Faucet against the outer face of a drain; placing it on that face points its spout outward. It reads the melt through the drain behind it. The faucet is an open stone trough sticking out from the drain, with a bronze gate in the channel. A click or a redstone signal opens it, lifting the gate; a second click shuts it. An open faucet pours **144 mB a second** (an ingot's worth) into the block directly below it: a [Casting Basin](Casting.md#casting-basin), a [Casting Table](Casting_Table.md) or any block that takes fluid. The pour shows as a thin stream of melt running down from the spout to whatever is below: the melt surface of a basin or table, or else the top of the block. A small splash of metal and a few sparks fly where it lands, with a sound.

## See also

- [Heat](Heat.md): how vessels warm and cool
- [Casting and Alloys](Casting.md): molds and alloys
- [Casting Table](Casting_Table.md): pressing and pouring molds by hand
