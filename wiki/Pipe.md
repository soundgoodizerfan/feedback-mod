# Pipe

Carries fluid from one place to another. Joined pipes act as one **run** that holds its fluid together.

## Obtaining

Every metal and every polymer has its own pipe, named after it (Copper Pipe, Steel Pipe, PVC Pipe) and tinted in the material's color. Drill an ingot of the material at the [Drill Press](Drill_Press.md), or roll a plate of it at the [Rolling Mill](Rolling_Mill.md), to get one. The pipes of different materials join into the same run and behave alike.

## Using it

Pipes that touch join into one run. An arm shows towards every neighbor the pipe joins: another pipe, or any block that has a fluid tank or port on the facing side.

- **Each pipe block adds 500 mB** to the run's capacity. Fluid belongs to the run, not to any one block, so it can be drawn from any pipe in it.
- **A pipe only pushes:** each tick the run hands up to **200 mB** to whatever it touches. Something has to put fluid in: a [Pump](Pump.md), a [Gas Compressor](Gas_Compressor.md), or a [tray](Fractionating_Column.md#trays) with something drawn off it (a tray pushes its draw into a pipe beside it).
- A run holds one fluid at a time, at one temperature. Hot fluid makes a hot line; it cools as the line's contents mix.
- A pipe against a [Crucible](Crucible.md) or [Smeltery](Smeltery.md) fills it with molten metal and drains it. A drain takes the top layer first, at the vessel's own heat.

**Right-click** a pipe with an empty hand to read its run: the fluid, how much it holds of what it can, its temperature in Tu, its pressure in Pu and how many pipes it has.

## Gas and pressure

A liquid run reads 0 Pu. A **gas** run (steam, a vapor, ethylene) has a pressure: the more gas it holds for its size, the higher.

- **Passive flow** (a boiler through a pump, a column's overhead) fills a gas run only up to its volume: **2 Pu**.
- **A [Gas Compressor](Gas_Compressor.md)** forces gas in past that, up to three times the volume: **6 Pu**.
- A gas run pushes out slower at low pressure: about 100 mB a tick for every Pu, to a ceiling of 200.

A run held over **5 Pu** can burst, the same way a [Boiler](Boiler.md#pressure) does: the chance climbs with the pressure, and the run's whole contents go with the explosion. Read it with a [Pressure Gauge](Instruments.md#pressure-gauge) before you push a compressor harder. A [Gas Tank](Gas_Tank.md) at the end of the line gives the gas somewhere to go.

## Corrosion

A corrosive liquid (pH 4.5 or lower, or 9.5 or higher: an acid such as [nitric acid](Chemicals.md#nitric-acid) or [sulfuric acid](Chemicals.md#acids), or a base such as [lye](Chemicals.md#lye)) eats at a pipe whose material resists it poorly. About every 5 seconds one pipe of the run is checked; the poorer the material's resistance (below 0.9), the likelier that pipe is eaten through. The pipe breaks away and the run's fluid is lost with it, so the damage shows and the gap can be patched. Pipes of a material with resistance 0.9 or higher are safe, as is a run with no corrosive liquid. A dry gas such as ammonia or chlorine does not eat a pipe. A material's corrosion resistance is on the *Material: Chemical* tab in JEI.

## Notes

- Crude oil, naphtha, kerosene, diesel and their vapors all travel in pipes. See [Oil](Oil.md).
