# Guide: Heat Treatment

Quenching hardens steel, and tempering makes the hardened steel tough again.

## Hardening (quenching)

Take a [Steel Ingot](Guide_Making_Steel.md) out of the crucible while it's still **very hot** and **throw it into water**. If it's at **1400 Tu or more** when it lands, it becomes **Hardened Steel**. It hisses.

- The ingot cools at about 28 Tu a second (steel's own rate) from the moment it leaves the crucible. Steel's band tops out at 1410, so pulled from the middle of the band it's already too cool. **Heat the finished ingot higher first** (it's done; the spoil line does not apply to it), and **have water right next to the crucible**: from 1460 Tu you have two seconds.
- Any water works: a pool, a river, a single water block.
- **Right-clicking** a water source with a hot piece in hand also cools it, to room temperature ([Heat](Heat.md#room-temperature)). Dropping the piece in the water cools it the same way, and is the quench.
- A steel ingot that's too cool just gets cooled. Reheat it and try again.

Hardened steel is too hard to hammer. A [Drill Press](Drill_Press.md) or [Lathe](Lathe.md) cuts it only with a bit whose edge is harder than its 69. From a Hardened Steel ingot the Lathe turns a grip and the Drill Press drills a pipe or a receiver. The [Grinding Wheel](Grinding_Wheel.md) grinds the ingot into Ground Hardened Steel, which drills into a cylinder.

[High-speed steel](Materials.md#high-speed-steel) quenches the same way, from 1220 Tu or more, into Hardened High-Speed Steel.

## Tempering

Hardened steel is hard but brittle. Tempering it gives **Tempered Steel**. JEI's figures:

| | |
| --- | --- |
| Band | 300–400 Tu |
| Fastest at | 350 Tu |
| Hold | 20 seconds, at 350 |
| Special rule | **only counts while it's cooling** |

It makes progress only while the temperature is **falling** through the band. While the temperature holds steady or rises, progress pauses and is kept.

So the method is:

1. Heat it a bit past the top of the band.
2. Cut the heat and let it **cool down through** the band.
3. If it drops out of the bottom before it's done, heat it up again and repeat.

Ways to do it:

- **[Annealing Furnace](Furnaces.md)**: it cannot get hotter than the band, and it is heavy enough to cool slowly. Fuel it, let it top out, let the fuel run down.
- **[Crucible](Crucible.md) with [Dampers](Damper.md)**: heat past the band, then open the dampers to cool on cue. It's faster and more controllable, but you can overshoot. A [Controller](Controller.md) can run the dampers for you.
- **[Heat Exchanger](Heat_Exchanger.md)** cooling counts too.
