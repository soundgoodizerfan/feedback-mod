# Coupling Sleeve

A sleeve that gears the piece a [Rotary Bearing](Rotary_Bearing.md) holds to its shaft, so the piece and the line pass torque to each other in both directions.

## Crafting

```recipe
feedback:coupling_sleeve
```

The sleeve takes the metal of its parts. Any material with a yield strength works; see [Metals](Metals.md#every-metal).

## Using it

Use it on a Rotary Bearing placed on the block grid to fit it. A bearing holds one sleeve; a bearing voxel or a [quarter-step bearing](Finespace.md#full-size-joints-beside-finespace) cannot take it. A [Pry Bar](Pry_Bar.md) pries it off, and breaking the bearing drops it. Jade shows *Coupled, idle*, *Shaft turning the piece* or *Piece driving the shaft*.

## How it works

The sleeve works on a bearing in role 0, the one that turns with the shaft. In the other roles it sits idle.

Without a sleeve, the held piece counts as a flywheel on the line. With one fitted, the piece leaves the line's inertia and is geared to the shaft:

- The line's sources and loads put torque on the piece, and the shaft turns at the piece's real spin.
- A piece spinning faster than the line speeds the line up, so a spinning body can drive a line, and a loaded line slows the body. The piece's own weight is the flywheel.

The torque the sleeve carries depends on the metal's yield strength. Steel and stronger metals carry the bearing's whole torque limit; weaker metals carry a share of it, iron about 62 percent. A stalled drive wears the bearing; see [Rotary Bearing](Rotary_Bearing.md#roles).
