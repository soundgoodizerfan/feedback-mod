# Skillet

A pan for cooking food in the world, a few pieces at a time. Set it on a lit [Firebox](Firebox.md) (or over lava), lay food in it, and flip the food with a [Spatula](Hand_Tools.md#spatula) and lift the pan with [Tongs](Hazards.md#lifting-a-skillet).

## Crafting

```recipe
feedback:skillet
```

The three plates are of one metal that conducts heat. The plate metal is the pan's material.

## Using it

- **Place it** on a lit fire (a Firebox or lava) or on an [Induction Stove](Induction.md#induction-stove). The stove heats the pan only when its plate metal is magnetic; copper and aluminum pans get nothing.
- **Lay food in:** right-click with a food. It goes in the quarter your crosshair is on. The pan holds up to four pieces, one per quarter.
- **Flip a piece:** right-click the piece with a [Spatula](Hand_Tools.md#spatula).
- **Lift the pan off the fire:** hold right-click on the pan with [Tongs](Hazards.md#lifting-a-skillet). Release to set it down.
- **Take a piece out:** right-click the piece you are aiming at with a bowl or plate, which takes it safely with no burn. With a bare hand you take it, and it burns you by the usual [hot contact](Hazards.md) bands if it is hot. Sneak and right-click a hot pan with a bare hand to burn yourself on it.

## How it works

The pan has its own heat, which follows the fire under it. The plate material decides how fast it swings: a conductive, light metal follows the fire quickly, while a dense, poor-conducting one is slow to heat and holds its heat longer.

Each piece has its own heat, which lags behind the pan's by the piece's mass: a thick cut takes longer to warm and longer to cool. A cold piece laid in takes heat from the pan, so the pan dips and then recovers; a heavy piece dips it more. Food goes raw, cooked through, dried out, then charred by the same rules as in a [Furnace or Smoker](Furnaces.md); see [Food](Food.md). A [Cook Probe](Instruments.md#cook-probe) used on the pan reads every piece's cooked, charred and water percent.

The pan is drawn in its plate metal's color with a wooden handle. Its rim and face glow red-orange as it heats, and an empty hot pan on a fire glows too. Each piece sits in the pan as its item over a patch that browns, then blackens. Steam rises from each piece that is cooking and black smoke from each piece that is charring. A flipped piece pops up and rolls over. A hiss sounds when charring starts and a chime when the piece is cooked through. [Jade](Instruments.md) shows the pan's heat (through instruments) and a doneness word for each piece.

The face that is down is the one that chars. A flip swaps the faces, so a piece turned in time browns evenly; when you take it out the char of its two faces is averaged.

Tongs raise and tilt the pan as they lift it, and it settles back when released. Lifting the pan off the fire lets it cool toward room temperature, and setting it back on lets it heat again. The piece's heat keeps coasting after you move the pan, so lift before it is done.
