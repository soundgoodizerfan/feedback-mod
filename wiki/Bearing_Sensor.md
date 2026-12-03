# Bearing Sensor

An instrument that reads which way the End lies from a craft in the [Gap](The_Gap.md#the-end-by-rocket), and how far, and hands the figure to a [Controller](Controller.md) so a program can steer toward it.

## Crafting

```recipe
feedback:bearing_sensor
```

The glass is the lens at the front. The four [Photocells](Light_Meter.md#photocell) sit one in each quadrant, and the copper wire joins them.

## Using it

[Mount](Instruments.md#mounting-an-instrument) it on a [Machine Casing](Machine_Casing.md) or a controller aboard the craft; its front is the way you faced when mounting it. **Sneak-right-click** it with empty hands to step what it reads; a strip under the crosshair lists the readings with the current one lit:

| Reading | What it is |
| --- | --- |
| **Yaw** | Degrees to turn right to face the End (negative is left), to the nearest two. |
| **Pitch** | Degrees to tip the front up to face the End (negative is down), to the nearest two. |
| **Distance** | Blocks to the End, in the Gap's own blocks, to the nearest four. |

Outside the Gap it reads zero.

Link it to the Controller with a [Data Connector](Data_Connector.md) and read it with an *Input* card on the [Programmer](Programming.md). The card carries that kind of reading, so a program compares distance only with distance and angles only with angles. A fitted circuit or a poor wire changes how fine the reading is, as for the [Flight Sensor](Instruments.md#flight-sensor).

## How it works

The End is a fixed point in the Gap, marked in the sky by the gas giant. The sensor measures from its own place on the craft to that point and compares it with the way its front points. A craft a few degrees off still closes on the End, and the next reading corrects it, so a coarse reading makes the trip longer.
