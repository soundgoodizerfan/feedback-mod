# Grapple

A hook on a line. Throw it at a block or a creature and the line catches. You **swing** from a block, or from a creature when the hook has no barb; with a barb a creature up to three times your mass is reeled to you instead.

## Crafting

```
P R _
_ R S
_ _ S
```

P is a Wrought Iron Plate, R a Wrought Iron Rod and S String. Recipe appears once you have wrought iron plate. It has 240 durability.

### Fittings

Put the grapple in the crafting grid with the parts, in any arrangement. Each fitting goes on once, and the tooltip lists the ones fitted.

| Fitting | Parts | Effect |
| --- | --- | --- |
| Extra coil | 4 string items (anything in string form whose material is at least as strong as wool) | The line is 28 blocks long instead of 16 |
| Winch | 1 Grapple Winch | The reel runs twice as fast |
| Barbed head | 2 rods of a material at least as strong as wrought iron | A creature up to three times your mass is reeled to you |
| Second hook | 3 plates of a material at least as strong as wrought iron | A second line, thrown by using the grapple again with a line out |
| Metal line | 4 plain wires of one metal (Iron Wire, Copper Wire, any metal's wire; fine wire does not count) | The line is made of that metal; the tooltip reads "Line: <material>" |

A metal line can be fitted again with a different metal's wire. See [The line has a rating](#the-line-has-a-rating) for what the material changes.

The **Grapple Winch** is its own item:

```
  R
P S P
```

P is a Wrought Iron Plate, R is a Wrought Iron Rod and S is a [Shaft](Shaft.md). Craft it at the [Engineering Table](Engineering_Table.md) with a [screwdriver](Hand_Tools.md#screwdriver) in the tool row and 2 [fasteners](Fasteners.md). It needs Mechanical Treatise I: Engines, Flywheels and Dynamotors ([Treatise](Treatise.md)).

## Using it

Use it to throw. The hook flies fast on a short arc and bites the first block or living thing in its path. The bare line is **16 blocks** long, with a slow reel.

- **Hold use** to winch yourself toward the anchor. With two lines out, both reel.
- **Sneak** to let go of every line. You keep your speed, with a small boost. Using the grapple again does not let go.
- **A block:** the line is fixed at the bite. Its length is how far you were from the anchor when it caught, up to the line's length. Fall, or run past the line's length, and you arc around the anchor, keeping your sideways speed. The swing is a smooth pendulum; a hook straight overhead does not bounce.
- **A vehicle:** a hook that bites a [vehicle](Vehicles.md) rides on the body as it moves, and the line to it runs straight.
- **A creature, without a barb:** the creature is a swing anchor, whatever its size.
- **A creature, with a barb:** a creature up to three times your mass is dragged to you, slower the heavier it is than you. A heavier one is a swing anchor. Mass is judged by body size, the same stand-in as the [parry](Combat.md#parry)'s.

With a second hook fitted, using the grapple while a line is out throws the second hook, and both lines hold you as you swing. The two lines hold together: you cannot slip one by leaning on the other.

### Swinging

- **The line catches on edges.** A line that runs over a block corner bends round it and the swing hangs from the corner, with the line that is left. Up to eight bends. Each edge the line is dragged over saws at it: a bent line takes more load than a straight one (see below), so a line a straight swing would not part may part round corners. A [sheave](#sheave) is a bend that does not saw.
- **Winch.** The drum comes up to speed over half a second of holding use, then pulls you along the line at a steady speed, on the ground as in the air. Near the anchor the line drags your speed down so you stop at the anchor instead of hitting it.
- **Pay out.** Hold **X** (*Grapple: pay out line*, rebindable) to let line out, up to the grapple's longest line (16 blocks, 28 with the extra coil).
- **Pump.** In the air on a taut line, hold a direction to add speed along it, up to a limit. Air drag is lighter on a line and for a second after letting go, so a swing keeps the speed it was given.
- **Jump** to let go with an upward kick (in the air) and the swing's momentum.
- **The line shows its slack.** A loose line hangs; a taut one is straight, and the stretches over edges are straight.
- **The line reports its load.** While you hold the grapple with a line out, the action bar reads *Line: slack* (under 30% of the line's [rating](#the-line-has-a-rating)), *taut* (under 70%), *straining* (up to the rating) or *about to part* (over it, so strain is building and the line will part). A reader at the exact tier of the [Instruments](Instruments.md) sees the load as a percent of the rating and the strain as a percent instead.

The line also lets go if it parts, if it has been out for ten seconds, or if either end is gone.

A hook in a [vehicle](Vehicles.md) body tows it as you swing: a taut line pulls the body toward you with your weight as the force. A light body is dragged along, a heavy one barely moves.

A [Tether](Combat.md#tethers) holds the body on the line, and a creature held that way takes extra damage as with a barbed spear.

The [Whiplash](Special_Loot.md#whiplash) arm throws a barbed spear on a lanyard of this kind from the wrist.

## Fixed lines

A grapple ties a line between two [Pitons](Piton.md), or a piton and a [Winch](Winch.md), that stays put when you let go.

- **Tie.** Use the grapple on one piton, then on another. The line is made of the grapple's line material (string by default) and runs between the two. The two ends can be as far apart as the grapple's longest line (16 blocks, 28 with the extra coil). The grapple takes 1 wear for every 4 blocks of line.
- **Cut.** Sneak and use the grapple on a piton to cut its line.
- **Take hold.** Anyone off the ground within about a block of the line takes hold of it: jump at it. Forward and back climb along it, forward being the end you look toward. Sneak to drop off; you cannot take hold again at once. While you hold the line you do not fall.
- **Load.** Everyone hanging on a line is its load. The line is rated like a grapple's line, by [material](#the-line-has-a-rating): over the rating it gains strain until it parts, and a load under it costs nothing however long it hangs. A [Winch](Winch.md) that cannot lift its load makes the line take the weight and strain hard.
- **Ends.** A piton holds only as well as the block behind it (see [below](#what-the-hook-bites-into)): in soft blocks it works loose. Breaking a piton or a winch cuts its line.

A [Tension Gauge](Sensors.md) reads how taut a fixed line is.

## What the hook bites into

A swing's hook holds by the block it bit: its hardness sets the load it takes. Stone, logs and metal hold a player easily; dirt, netherrack, snow, leaves and wool let go under a player's weight, sand and gravel hold half as well as their hardness says, and ice a third. A block that cannot be broken holds anything. Over the figure the hook works loose, gaining strain each tick, and **rips free at full strain** (no wear on the grapple). If the block is broken out from under the hook, the line lets go.

## Fire and blades

Fire or lava touching the line burns it through in about a second if the line's material oxidises below the flame's temperature (string does). A sword swung across the line, or an arrow flying through it (not your own), strains it by the attacker's damage over the line's rating: an iron sword parts string in a swing or two, a bare fist takes many.

## The line has a rating

The line's material sets the load it can take: string rates as wool, and a metal line rates at that metal's yield strength. The load is the mass of the body on the line, plus the weight of the line itself (the material's density times the line's length), so a steel chain is stronger than string but heavier, and a longer line weighs more. A creature being hauled in counts as far heavier on any tick its reel stalls (caught on a corner, held by the ground). While you swing, your own weight is the load, plus a quarter of it for every edge the line is bent over, so a heavy player on a weak line can part it. Over the rating the line gains strain every tick and **parts at full strain**; a heavier overload parts it sooner. The grapple takes 20 wear when the line parts. A load under the rating never strains it, and wear is for misuse: a pull or swing under the rating costs nothing.

A string or wool line is weaker when wet: in water or rain it holds 75% of its rating.

## Lightning

A metal line is a path for lightning. Out in a thunderstorm under open sky, a metal line has a small chance each second (3%) to draw a lightning strike on the one holding the grapple, and the line parts.

## Sheave

A pulley wheel you set in the air, with no collision. A line that runs through it turns on it, like a bend at its center, and goes on from there. A sheave adds no load to the line, where a block edge saws at it. It lets you hang a line from a beam or post.

```
_ P _
P I P
_ P _
```

P is an Iron Plate and I an Iron Ingot.

### Counterweight hoist

Use a grapple on a sheave to lay the grapple's whole line over the wheel (16 blocks, 28 with the extra coil), both ends hanging free and even on either side. The line is made of the grapple's line material, wool if it has none. The grapple takes 1 wear for every 4 blocks of line, as when tying a [fixed line](#fixed-lines). Sneak and use the grapple on the sheave to take the rope off.

- **Take hold.** In the air, not sneaking, within about a block of a hanging end, you take hold of it. Sneak to let go; you cannot take hold again at once. While you hold an end you do not fall.
- **Weights.** Each player holding an end is a weight on that side. The heavier side sinks and lifts the lighter one. If the two weights differ by less than the wheel's friction, nothing moves. A side with nobody on it weighs nothing, so one player alone drops to the ground.
- **Stops.** An end stops where it meets a solid block.
- **Load.** The rope carries the pull of the two weights together, which is less than the heavier one alone and more than the lighter. Over the line's [rating](#the-line-has-a-rating) it gains strain until it parts and the rope falls off the wheel; rain weakens wool and string lines as it does a grapple's. The sheave itself holds anything. Only players count as weights.
