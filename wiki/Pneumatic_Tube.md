# Pneumatic Tube

Sealed tubes that move [carriers](Carrier.md) by air pressure. Connected tubes form one run with one shared supply of air; a [pipe](Pipe.md) or a [Gas Compressor](Gas_Compressor.md) pressurizes it, and every hop spends a little air.

## Crafting

```recipe
feedback:tube
feedback:copper_tubing
feedback:lined_tube
feedback:wide_tube
feedback:evacuated_tube
```

## Using it

Tubes that touch join into one run. **Right-click** a tube with an empty hand to read its run: length, air held and pressure in Pu.

- A [pipe](Pipe.md) holding gas and touching a tube fills the run to **2 Pu** at most. A [Gas Compressor](Gas_Compressor.md) with its front against a tube forces it up to **6 Pu**.
- A run's air is lost when the run is unloaded or the server restarts.
- A run needs pressure to move anything. Below about a third of a Pu a capsule sits still until pressure returns. More pressure moves capsules faster, up to a ceiling.
- A heavy load slows a capsule, a bend slows it more, and a capsule too heavy for the [bore](#kinds) stalls.
- Where a plain tube branches, a capsule goes straight on if it can, else out of the first open face in the order down, up, north, south, west, east.
- A run held over **5 Pu** can burst, the same way a [pipe run](Pipe.md#gas-and-pressure) does.
- A capsule blocked by a full tube ahead holds the capsules behind it.

## Kinds

- **Pneumatic Tube**: the narrow bore. A narrow bore passes capsules up to **40 Mu**, load included, and a wide bore up to **400 Mu**.
- **Lined Tube**: a smooth liner cuts wall friction, so capsules move half as fast again at the same pressure.
- **Wide-Bore Tube**: passes [pods](Carrier.md#pod) and far heavier capsules. It joins narrow tubes freely, but a pod cannot enter a narrow one.
- **Evacuated Tube**: a wide-bore tube sealed for vacuum. While a [Vacuum Pump](#vacuum-pump) holds the run under 0.05 Pu, capsules coast through at three times the plain speed with no air spent. Seals leak, so the pump must keep running; with the vacuum lost the tube behaves like a lined wide tube.

### Losing the vacuum

If an evacuated run's pressure rises past the level that holds the vacuum (a leak outruns the pump, or a stopped pump lets the seals leak in), air rushes in. Every capsule in an evacuated tube stalls for about three seconds, creatures within about 3 blocks of an evacuated tube are pulled toward it and hurt, and the run fills with air. Keep the pump running and the shaft up to speed.

[Junctions](#tube-junction) split a run by address, and a [Tube Station](Tube_Station.md) is the door where items go in and come out. [Guide: Moving Items](Guide_Moving_Items.md) builds a link from the start.

## Tube Junction

Routes [carriers](Carrier.md) in a tube run by their address color. Their contents do not matter.

```recipe
feedback:tube_junction
```

- **Use a dye on a face** to name the color that leaves that way. The same dye on the same face clears it.
- **Sneak with both hands empty** to clear every face.
- A carrier with no matching color leaves by the first open face in the order down, up, north, south, west, east, even one addressed to another color. The face it came in by is skipped.
- A junction is wide-bore and needs air pressure, so a carrier stops before it on an [evacuated](#kinds) run held under vacuum, as it does before any tube that is not evacuated.

### Programmed Junction

A junction that returns what it cannot place.

```recipe
feedback:programmed_junction
```

Dye a face to name its color, and **click a face with an empty hand** to make it the return line. A carrier with no matching color goes to the return line. It waits while that line is full, or while no open face is marked.

## Vacuum Pump

A shaft-driven pump that draws air out of the tube run it faces, with its shaft across the flow. Faster shaft, deeper vacuum. It loads the shaft like any [pump](Pump.md). It looks like a tube coupled to a pump housing.

```recipe
feedback:vacuum_pump
```

## Linear Motor Ring

A coil ring placed against a tube block. Fed with current (2 A at MV), it drives capsules that carry a magnetic plate through that block at twice the speed. Plain capsules ignore it. See [Carrier](Carrier.md#magnetic-carrier) and [Electricity](Electricity.md).

A modular block built from one part, a **Motor Winding** cut from wire or fine wire of a metal; the ring takes the color of that metal. Drawing and assembling it take Electrical Treatise II: Coils and Magnets ([Treatise](Treatise.md)). Two measures set it:

- **Turns**, 1 to 8: more turns push a magnetic capsule harder and draw more current.
- **Gauge**, 20 to 100 percent: a thicker wire pushes harder, in step with the gauge, but draws with the square of the gauge.

The ring is rated for the lesser of its draw and the current its wire's metal carries (the **Carries** bar on the [Blueprint Table](Blueprint_Table.md)); a ring held down to what its wire carries pushes by the share of its draw that is allowed. Fed a higher band than rated, it draws more, and current past what its wire carries wears the ring: it pushes less, down to half. Wear stops there.
