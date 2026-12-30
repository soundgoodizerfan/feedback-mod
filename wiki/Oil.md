# Oil

Crude oil is a black, flammable fluid found underground in **oil basins** and refined in a [Fractionating Column](Fractionating_Column.md) into naphtha, kerosene and diesel. Deep under the Overworld lies **echo crude**, and the Nether's counterpart is **soul oil**, found in basins under soul sand valleys or cooked from soul sand in a [Reactor](Reactor.md).

## Crude oil

### Finding a basin

A basin is a flat circle of oil-soaked rock, about 40 blocks across the radius, lying between **y -48 and y 24** in the **Overworld**. It forms under plains, sunflower plains, desert, savanna, badlands, swamp, forest and river.

- **Tar seeps** are the sign on the surface: a thin black patch on solid ground above a basin.
- A [Survey Meter](Instruments.md#survey-meter) lists **Oil basin** among the ores, with a rough size and a bearing toward the center. It reads from how close the nearest basin's circle comes, rounded and wobbling like any other reading.

### Tar seeps

A seep bubbles gas, and it burns if lit. A **Copper Bucket** used on it scoops **250 mB** of weathered crude: heavy, with almost none of the light fraction left. The seep then runs dry and refills after a minute. Scooping a seep does not draw down the basin.

### Getting oil out of the ground

<!-- guide-scene: derrick.snbt 4 -->
<!-- guide-note: 0 0 0 The Derrick Base sits on the ground over the basin. -->
<!-- guide-note: 0 3 0 One Derrick Casing stacks on top for every 8 blocks of hole. -->

A derrick bores down to the basin and a wellhead on top controls the flow, with a choke you can set small, half or open. Right-click the wellhead for its state. A basin that is drawn on faster than it can sustain "cones": its light fraction is stripped. See the in-game Fluid Vein card in JEI for each basin's depth, size, drive and grade.

### Grades

Crude is one fluid, but every drop carries a **grade**: its density, its sulfur and its **light fraction** (how much distils off light). A typical basin gives density 0.85, 1% sulfur and a 30% light fraction. A seep gives a heavier, weathered crude with 5% light fraction.

- **Grades blend by mass** when crudes mix in a tank or a pipe. Whatever you take out is the blend.
- A column's cuts follow the grade it is fed. More light fraction means more of every cut.

### Echo crude

Deep under the Overworld, in the Deep Dark below **y -20**, lie rare **echo crude basins**: circles of oil-soaked rock about 24 blocks across the radius.

- **Echo Seeps** are the sign, on the floors of deep dark caves. A **Copper Bucket** used on one scoops a little echo crude.
- A [Survey Meter](Instruments.md#survey-meter) lists **Echo crude basin** with a rough size and a bearing, as for crude.
- A derrick and wellhead draw it like any crude ([Getting oil out of the ground](#getting-oil-out-of-the-ground)).

Echo crude is dense (**0.97**) with a small light fraction, so it gives less naphtha, kerosene and diesel than a typical crude. It carries **stored experience** in the fluid itself. The [column](Fractionating_Column.md#echo-crude) leaves the experience in the heavy oil, and heating that oil releases it into the vessel's bank for a [Smelter Tap](Experience.md#taps) to drain.

#### Echo crude strain

Lifting echo crude fast makes it ring, and sculk hears it. A wellhead turns it at a speed set by the shaft's RPM held back by the [flywheel](Flywheel.md) mass on that shaft; above about **30 RPM** effective speed, strain builds. Jade shows each stage.

1. **Ringing.** "The crude is ringing under the lift." The well makes vibrations that sculk sensors hear, and sculk grows over the ground around it.
2. **Shrieking.** Jade warns that the crude is shrieking. Sculk sensors and sculk shriekers appear around the well, so a vanilla warden can be summoned.
3. **Burst.** The well blows out in an explosion that grows with the casing depth.

Slowing the lift, or adding flywheel mass to the shaft, brings every stage back down. A [Pump](Pump.md) moving echo crude rings too. See [Hazards](Hazards.md).

### Products

A [Fractionating Column](Fractionating_Column.md) boils crude into three cuts, each as a liquid and as a vapor.

| Fluid | Boils at | Flash point | Notes |
| --- | --- | --- | --- |
| Naphtha | 100 Tu | 10 Tu | the lightest, ignites easiest |
| Kerosene | 180 Tu | 70 Tu | |
| Diesel | 300 Tu | none | does not give off vapor on its own |

Crude oil itself flashes at 15 Tu. Naphtha Vapor steam-cracks in a Reactor into [ethylene](Chemicals.md#ethylene) and methane, or reforms into [xylene](Chemicals.md#polyester-chain) for polyester. Naphtha Vapor, Kerosene Vapor and Diesel Vapor are the gases the column makes before the cuts are condensed. All of them can be piped ([Pipe](Pipe.md)), pumped ([Pump](Pump.md)) and stored in tanks. Fluids are tinted on the water texture: crude and heavy oil near black, naphtha pale straw, kerosene gold, diesel amber, vapors translucent. How the cuts burn is on [Fuels](Fuels.md).

A [Reactor](Reactor.md) cracks liquid diesel into [propylene and butadiene](Chemicals.md#propylene-and-butadiene).

### Heavy Oil

**Heavy Oil** is the near-black residue of crude whose light fraction is boiled off. It drains from a column's [reboiler](Fractionating_Column.md#reboiler), and crude boiled down in an ordinary vessel turns into it too. It keeps the crude's grade: its sulfur, and echo crude's stored experience. A [Reactor](Reactor.md#the-reactions) cracks it into diesel and naphtha, or blows it with air into [bitumen](Polymer_Materials.md#making-polymers).

### Fire

All of these burn.

- **Vapor.** An unsealed vessel, a pool or a seep holding liquid **hotter than its flash point** gives off flammable vapor that spreads through the air above it. Crude gives off less the less light fraction it has.
- Any open flame or lit [Firebox](Firebox.md) in or beside the cloud sets it off in a **flash fire** that runs through the cloud and burns whatever stands in it, then flashes back to the sources it touched.
- A closed tank or a closed pipe gives off no vapor.
- A [Gas Compressor](Gas_Compressor.md) heats the vapor it moves. Naphtha vapor on a hot outlet is the one to watch.

## Soul oil

### Soul oil basins

Under soul sand valleys, in the Nether between **y 36 and 90**, lie **soul oil basins**: circles of soul-soaked rock about 32 blocks across the radius.

- **Soul Seeps** mark them on the surface. A **Copper Bucket** used on one scoops **250 mB** of soul oil; the seep refills after a minute, as a tar seep does.
- A [Survey Meter](Instruments.md#survey-meter) lists **Soul oil basin** with a rough size and a bearing, as for crude.
- A derrick bored over one becomes a wellhead with the same choke settings as for crude ([Getting oil out of the ground](#getting-oil-out-of-the-ground)). Soul oil has no grade.

### From soul sand

Soul sand and soul soil, both found in the Nether's soul sand valleys, are cooked in a [Reactor](Reactor.md) and give up three things: **soul oil**, a liquid fuel that carries oxygen of its own; **wisp gas**, a light gas that burns; and **husk sand**, what is left of the sand.

### Making it

1. Build a [Reactor](Reactor.md) and set it on a heat source ([Firebox](Firebox.md), [Fluid Burner](Fluid_Burner.md), [Heating Coil](Heating_Coil.md) or lava). It needs no catalyst bed and no input fluid.
2. Right-click the reactor with **Soul Sand** or **Soul Soil**. It goes into the hopper. One block is one batch.
3. Bring the reactor to **300 to 600 Tu**. It works fastest at **420 Tu** and slows toward either edge. Heat it steadily; a temperature that is swinging stalls it.
4. When the batch finishes, the output tank holds **60 mB of soul oil and 20 mB of wisp gas**, and a **Husk Sand** pops out on top.
5. The output tank pushes itself into whatever touches it: a [Pipe](Pipe.md), a tank, a column. Wisp gas is a gas and counts toward the reactor's [pressure](Reactor.md#pressure), so draw it off.

Past 900 Tu the batch spoils: the sand is used up and you get the wrong products.

### What each is for

| Output | Use |
| --- | --- |
| **Soul Oil** | A liquid fuel for the [Fluid Burner](Fluid_Burner.md), [Engine](Engine.md), [Gas Turbine](Gas_Turbine.md) and [Thruster](Thruster.md). Flame **1050 Tu**, ignition **260 Tu**. |
| **Wisp Gas** | A gas fuel in the same machines. Flame **1050 Tu**, ignition **1000 Tu**. It rises. |
| **Husk Sand** | A residue; no recipe uses it. |

Soul oil:

- **It brings its own oxygen.** In a burner or [Firebox](Firebox.md) it burns as if blown on by a [Powered Bellows](Powered_Bellows.md), hotter than its flame figure alone. A [Thruster](Thruster.md) fed it burns where there is no air, in the End or under water, as hard as the fuel's own oxygen allows.
- **It knocks.** Its low ignition point means an [Engine](Engine.md#compression-fuel-and-knock) at high compression lights it before the spark: the engine still runs but wears.
- It thickens the faster it is pushed, so a [pump](Pump.md) turned fast on it moves less.
- It mixes with other fuels in a tank by mass ([Fuels](Fuels.md#mixtures)).

Wisp gas:

- Its ignition point is very high, so an [Engine](Engine.md#compression-fuel-and-knock) misfires on it at medium compression and below. A burner or turbine lights it without trouble.
- A [Reactor](Reactor.md#the-reactions) with a [Cryocooler](Cryocooler.md) liquefies it, at -120 to -100 Tu, into **Liquid Wisp Gas**: 160 mB of gas makes 32 mB.
- It is a gas: it can be held in a [Gas Tank](Gas_Tank.md) and pressurized, and it follows the pressure rules of any gas.

A ghast killed by a player drops a **Ghast Bladder**, and 1 or 2 more with a [Hand Knife](Prep_Table.md) in the main hand. The bladder is the lightest gas-tight skin for a [Gas Cell](Gas_Cell.md); cloth coated in slime is the craftable alternative, heavier and slowly seeping.
