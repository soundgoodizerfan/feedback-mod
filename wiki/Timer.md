# Timer

A wind-up timer. It switches the blocks it touches **on** when you start it, and **off** when it runs out.

## Crafting

```recipe
feedback:timer
```

## Using it

- **Sneak-right-click** to choose how long a wind lasts: **2, 5, 10 or 20 seconds**. A strip under the crosshair lists them with the current one lit.
- **Right-click** to wind it and start it. Everything switchable **touching** it turns **on**.
- When it runs out it ticks, and everything touching it turns **off**.
- Right-click while it's running to stop it early.

It works on any switchable block it's touching: a [Clutch](Clutch.md), [Valve](Valve.md), [Damper](Damper.md), [Breaker](Breaker.md) and so on. It needs no wiring.

## Fixed run time

A timer switches off after the set time, whether or not the job is done. A hammer on a water wheel lands about one blow a second at 8 RPM, and a copper plate takes five blows on a long throw, so 5 seconds is about right. A faster [Water Wheel](Water_Wheel.md) or a slower spin-up changes the number of blows in the same wind, so a wind can overshoot a plate into foil.

When you want the machine to stop when the **job** is done, you need sensors and a [Controller](Controller.md).

## Typical setup

Water wheel → shaft → **Clutch with a Timer next to it** → Crank Linkage → Mechanical Hammer. Put an ingot on the anvil, and wind the timer. The line stops when the wind runs out.
