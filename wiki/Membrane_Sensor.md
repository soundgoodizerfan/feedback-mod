# Membrane Sensor

A phantom membrane film instrument that reads how sleepless the nearest player is and what loose toxic gas hangs nearby, and gives the reading to a [Controller](Controller.md).

## Crafting

```recipe
feedback:membrane_sensor
```

## Using it

[Mount](Instruments.md#mounting-an-instrument) it on a [Machine Casing](Machine_Casing.md) or a controller and link it to a Controller with the [Data Connector](Data_Connector.md#using-it), as any [sensor](Sensors.md). It needs no power. Its reach is measured from the space in front of the face.

- **Channel 0** reads the sleeplessness of the most tired player within about eight blocks, from 0 up to 1 at the sleeplessness that calls phantoms, about an hour of play without sleep. Sleeping resets it.
- **Channel 1** reads 1 when any player is within reach, else 0.
- **Channel 2** reads the strongest loose toxic gas cloud within reach, from 0 up to 1 at the strongest cloud a material gives off.
- **Channel 3** reads the kind of that cloud: 0.5 for a gas that hangs in the air, 1 for a heavy gas that has settled to the floor (chlorine, sulfur dioxide), 0 when there is none.
