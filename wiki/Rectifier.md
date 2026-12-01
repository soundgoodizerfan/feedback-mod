# Rectifier

A fitting that cuts the time a [battery](Battery.md) beside it takes to charge from empty, from about 2.5 minutes to about 1.

## Crafting

```recipe
feedback:rectifier
```

## Using it

Place it touching a battery on any face and wire it to an MV [electrical](Electricity.md) line like any other load. While the line feeds it, the battery next to it charges at the faster rate, whenever the battery itself is charging. It picks up a changed neighbor within about a second.

It draws **0.25 A** at MV whether or not a battery is there.

## How it works

The faster charge is a larger current into the battery: the line must be able to supply it. The extra current heats the battery more, and a lead-acid battery gasses sooner. See [Battery](Battery.md#misuse-and-hazards).
