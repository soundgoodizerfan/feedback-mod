# Sensors

Nine blocks that report what they see to a [Controller](Controller.md); all but the Tension Gauge, the Radiation Sensor and the Aura Sensor look at the face they were placed against. They sense and control nothing. Right-click any of them but the Radiation Sensor and the Aura Sensor with an empty hand to read it as a percentage.

| Sensor | Reads | Reads in |
| --- | --- | --- |
| Ripeness Probe | how grown the crop in front is, from the crop's own age | quarters |
| Photocell | the brighter of daylight and block light in front | fifths |
| Presence Plate | whether a creature or a dropped item stands in front | on or off |
| Fill Gauge | how full the inventory or tank in front is | eighths |
| Observer | a change in the state of the block in front, for half a second after it | on or off |
| Tension Gauge | how taut the [fixed line](Grapple.md#fixed-lines) is that passes through its own block: the load on it over the line's rating, full when over it | sixths |
| Radiation Sensor | the [radiation](Radiation.md) rate where it stands, as a share of its full scale | 15 steps |
| [Aura Sensor](Aura_Sensor.md) | the aura of the chunk it stands in: vis, and flux in 14 steps | share and steps |
| [Thermocouple Probe](Thermocouple_Probe.md) | the temperature of the block in front, up to what its weaker wire stands | 2 to 16 bands, set by the two metals |

## Using them

Place a sensor with its face against what you want to watch, then link it to a Controller with the [Data Connector](Data_Connector.md), which costs fine wire by distance, and read it with an Input card. The reading is quantized, as the table lists: a probe reports a crop as unripe, a quarter, half, three quarters or ripe. A quiet circuit in a Fill Gauge or Ripeness Probe cuts the reading into up to about twice as many bands.

A Ripeness Probe reads any block that has an age, so a modded crop works too. A Fill Gauge is the Feedback version of the vanilla comparator: a vanilla comparator found in the world turns into a Fill Gauge looking at the container it read. A Photocell reads its own lamp's light, so a lamp it switches can switch it back; keep the lamp out of its sight. An Observer reports a change a moment late. It is the Feedback version of the vanilla observer: a vanilla observer found in the world turns into an Observer. Where vanilla's observer pulses redstone, a controller card reads this one.

A Radiation Sensor is a Geiger tube in a block. It reads the rate from radioactive blocks, containers and dropped items around it, and walls between it and the source cut what it sees. Read it with an Input card: channel 0 is the rate as a share of the sensor's full scale, full at the top and staying full above it, and channels 1 to 15 switch on as the rate passes each fifteenth of that scale.

A Ripeness Probe, Photocell, Presence Plate or Fill Gauge can also be seated in a [Pivot Mast](Pivot_Mast.md) as a sensing head, reading the cell under the arm tip.

## Crafting

```recipe
feedback:photocell
feedback:fill_gauge
feedback:ripeness_probe
feedback:presence_plate
feedback:observer
feedback:tension_gauge
feedback:radiation_sensor
```

The Fill Gauge, Ripeness Probe and Tension Gauge keep the [circuit](Basic_Electronic_Circuit.md) they were crafted with.

The [Data Sensor](Sculk.md#data-sensor) has its own recipe.
