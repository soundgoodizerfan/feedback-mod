# Sensors

Instruments that send a [Controller](Controller.md) a share or a yes/no about a block or the space around it. Each is an item [mounted on a block face](Instruments.md#mounting-an-instrument). Instruments that send a figure with a unit are on [Instruments](Instruments.md).

| Sensor | Reads | Reads in | Mounts on |
| --- | --- | --- | --- |
| Ripeness Probe | how grown a crop is, from the crop's own age | quarters | the crop, or a casing facing it |
| Presence Plate | whether a creature or a dropped item stands in front | on or off | casing or controller |
| Fill Gauge | how full an inventory or tank is | eighths | the container, or a casing facing it |
| Observer | a change in the state of the watched block, for half a second after it | on or off | the block, or a casing facing it |
| Tension Gauge | how taut a [fixed line](Grapple.md#fixed-lines) is that runs through the space in front or through its block: the load over the line's rating, full when over it | sixths | any block |
| [Thermocouple Probe](Thermocouple_Probe.md) | the temperature of a block, up to what its weaker wire stands | 2 to 16 bands, set by the two metals | any block but a sealed vessel |
| [Data Sensor](Sculk.md#data-sensor) | vibrations | frequencies | casing or controller |
| [Membrane Sensor](Membrane_Sensor.md) | sleeplessness of nearby players, loose toxic gas | shares | casing or controller |
| [Aura Sensor](Aura_Sensor.md) | vis and flux of the chunk | share and steps | casing or controller |
| [Source Gauge](Source_Gauge.md) | fill and trend of a Source store | eighths | the store, or a casing facing it |
| [Mana Gauge](Mana_Gauge.md) | fill of a mana pool | share and steps | the pool, or a casing facing it |
| [Ward Gauge](Ward_Gauge.md) | a caster's mana | tenths | casing or controller |
| [Soul Gauge](Soul_Gauge.md) | souls in a Cursed Cage | share and steps | the cage, or a casing facing it |
| [Soul Trigger](Soul_Trigger.md) | a soul shattering | on or off | casing or controller |
| [Matrix Tally](Matrix_Tally.md) | fill of a storage matrix | share and steps | the actuator, or a casing facing it |

The [Pyroelectric Plate](Pyroelectric_Plate.md), [Flight Sensor](Instruments.md#flight-sensor) and [Bearing Sensor](Bearing_Sensor.md) send figures and are mounted the same way.

## Using them

Link the mounted sensor to a Controller with the [Data Connector](Data_Connector.md), which costs fine wire by distance, and read it from a [Feedtape](Feedtape_Language.md#devices) program as its `control` signal. Channel 0 is the reading unless the sensor's page lists other channels. The reading is cut into the steps the table lists: a Ripeness Probe reports a crop as unripe, a quarter, half, three quarters or ripe. Read [by hand](Instruments.md#mounting-an-instrument), it shows as a percentage.

A Ripeness Probe or Fill Gauge in hand reads a crop or container you right-click. A quiet circuit in a Fill Gauge, Ripeness Probe or Tension Gauge cuts the reading into up to about twice as many bands.

A Ripeness Probe reads any block that has an age, modded crops included. An Observer reports a change a moment late.

The Fill Gauge and the Observer stand in for the vanilla [comparator](Vanilla_Changes.md#comparator) and [observer](Vanilla_Changes.md#observer).

A Ripeness Probe, Presence Plate or Fill Gauge can also be seated in a [Pivot Mast](Pivot_Mast.md) as a sensing head, reading the cell under the arm tip.

## Crafting

```recipe
feedback:ripeness_probe
feedback:presence_plate
feedback:fill_gauge
feedback:observer
feedback:tension_gauge
```

The Fill Gauge, Ripeness Probe and Tension Gauge keep the [circuit](Electronic_Circuit.md) they were crafted with. The other sensors have their recipes on their own pages.
