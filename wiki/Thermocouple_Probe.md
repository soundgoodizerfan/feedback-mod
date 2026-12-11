# Thermocouple Probe

A [sensor](Sensors.md) that reads the temperature of a block and needs no power. A [Controller](Controller.md) program reads it like any other sensor.

## Building it

Shape the **Thermo Wires** at a part bench from two different metals; they are the part's two slots (see [Composed Parts](Composed_Parts.md)). The probe takes its design from the wires.

## Using it

[Mount](Instruments.md#mounting-an-instrument) it on the block you want to watch, or on a [Machine Casing](Machine_Casing.md) facing that block. It cannot be mounted to read a sealed vessel. Link it to a Controller with the [Data Connector](Data_Connector.md) and read it from a [Feedtape](Feedtape_Language.md#devices) program, or [read it by hand](Instruments.md#mounting-an-instrument) to see the banded reading as a percentage.

It reads a hot vessel's own temperature, or else the heat reaching the space in front of its face from a fire or other source nearby.

## How it works

The two metals decide the scale:

- **Top of the scale**: the service temperature of the weaker wire. A block hotter than that reads full. A low-melting wire such as copper tops out before a hot furnace is read.
- **Bands**: the gap between the two metals' Seebeck figures sets how many steps the reading has. A wider gap reads finer. Copper against constantan reads in about eight bands; the range is 2 to 16.

## Misuse and hazards

The same metal twice has no gap and gives only the coarsest reading. See [Hazards](Hazards.md) for heat.
