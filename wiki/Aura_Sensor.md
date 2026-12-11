# Aura Sensor

A pickup coil instrument. It reads the aura of its chunk and gives a [Controller](Controller.md) that reading, so a program can react to vis or flux. It needs the Thaumaturge mod; see [Thaumaturge](Mod_Thaumaturge.md).

## Crafting

Complete the **Aura Sensor** research in the Thaumonomicon (Artifice category). It follows Redstone Relay and asks you to hand in 4 Redstone Dust and 4 Fine Copper Wire. Then make it at Thaumaturge's **Arcane Workbench**, for **25 vis** and 1 Aer and 1 Ordo crystal.

The shaped recipe takes a Thaumometer, 2 Brass Plates and 3 Fine Copper Wire.

## Using it

[Mount](Instruments.md#mounting-an-instrument) it on a [Machine Casing](Machine_Casing.md) or a controller, link it to a Controller with the [Data Connector](Data_Connector.md) and read it from a [Feedtape](Feedtape_Language.md#devices) program, as with the other [Sensors](Sensors.md). It reads the chunk of the space in front of the face.

- Channel 0 is the chunk's vis as a share of its base aura, full at the top and staying full above it.
- Channel 1 is how full of flux the chunk is, from empty to a chunk at its limit.
- Channels 2 to 15 switch on one by one as the flux climbs past each fourteenth of that limit.

A program can use the flux reading to run a [Scrubbing Bed](Scrubbing_Bed.md).
