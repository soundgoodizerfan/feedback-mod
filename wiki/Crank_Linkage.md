# Crank Linkage

Turns shaft rotation into back-and-forth strokes. Machines that work in strokes, like the [Mechanical Hammer](Mechanical_Hammer.md) and the [Powered Bellows](Powered_Bellows.md) and the [Drill Press](Drill_Press.md#linkage-feed), go **directly in front of** it.

## Crafting

```recipe
feedback:crank_linkage
```

## Placing

The shaft goes in the **back** and the machine sits at the **front**. If you place it next to a shaft, it faces away from the shaft. Otherwise its front faces away from the block you clicked.

It is an open frame. The shaft and cog at the back turn with the shaft behind them. A disc turns once per stroke, and a pin on it works a rod and a **ram** that slides into the machine in front.

The linkage puts the load of whatever it's driving onto your shaft network.

## Throw

The linkage has one setting: its **throw**, **long** or **short**. **Right-click** it to switch. A linkage you place starts on **long**. The disc has two pin holes, and switching moves the pin to the other one: on long the ram travels farther. Jade shows the current throw.

Throw sets **how hard each stroke lands**. The work done over time is the same on both:

| | Long throw | Short throw |
| --- | --- | --- |
| On a hammer | Gentle blows, an eighth of the head's ceiling | Hard blows, half of it |
| Use for | Soft metal, stopping at plate | Hard metal, or making foil |
| On a bellows | More air per stroke, 30 mB | Less air per stroke, 10 mB |

The two throws make **different products**: on soft metal, a short throw overshoots plate.

## Gearing

Gearing between whatever drives the run (a source, a belt or a motor) and the linkage changes how hard each stroke lands too. A slower, geared-down shaft hits harder but less often; a faster shaft hits softer but more often. Gearing down 2:1 doubles the strength and halves the rate.

The linkage makes one stroke a second at **8 RPM**, four at a hand crank's 32. Use it together with the throw to reach the strength a metal needs. See [Cogs](Cogs.md).

The machine in front has its own **ceiling**. Gearing past it adds no strength, and on a hammer it wears the head.
