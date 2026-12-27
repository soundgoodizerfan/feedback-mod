# Pressure Vessel

A sealed tank, built from a blueprint, that you pump air into with a [Powered Bellows](Powered_Bellows.md). **Pump too much in and it explodes.**

## Designing and building

The vessel is a modular build. Draw it at the [Blueprint Table](Blueprint_Table.md) (pick *Pressure Vessel* in the type row) and print it on paper; drawing it takes Chemistry Treatise I ([Treatise](Treatise.md)). It has one part, the **Vessel Shell**, with three choices:

| Choice | What it sets |
| --- | --- |
| **Shape** | Box, cylinder, capsule or sphere. A sphere carries the most pressure and leaves the least room inside; a box carries the least and leaves the most. See [Shapes](#shapes). |
| **Wall** | Thickness from 1 to 20 cm. A thicker wall holds more pressure and leaves less room. |
| **Metal** | The plate it is made from. A stronger metal holds more. It must be a metal with a measured yield strength. |

The sheet shows three figures: **Room inside** in mB, **Risks letting go over** in Pu, and **Gives way at** in Pu.

Shape the shell from plate of the metal you chose at the [Smithing Table](Smithing_Table.md), then assemble it at the [Engineering Table](Engineering_Table.md): the shell in the grid, two [fasteners](Fasteners.md) in the fastener slots, and the Pressure Vessel Blueprint in the blueprint slot to judge the fit against your drawing. The Pressure Vessel comes out with the shape, wall and metal of the shell, and the blueprint is kept. On the finished vessel, [Calipers](Instruments.md#printing-a-reading) print the room and a Pressure Gauge prints the danger line.

## Shapes

Each shape is cut from a different number of stock cells, and the stronger ones need more of them.

| Shape | Pressure it carries | Room inside |
| --- | --- | --- |
| Box | least | most |
| Cylinder | between box and capsule | second most |
| Capsule | between cylinder and sphere | less than a cylinder |
| Sphere | most | least |

## Using it

Put a bellows against it and run the bellows. Air builds up inside: **1 Pu is the vessel's room in mB of air**, so a roomy vessel fills slowly and a snug one fast. It leaks back out by itself at 1 mB a tick, so an idle vessel slowly empties.

| Pressure | What happens |
| --- | --- |
| up to the danger line | safe, however long it sits there |
| above the danger line | each tick there's a chance it **explodes**, climbing the further over it is |
| at the critical pressure | it **explodes** |

The explosion damages blocks around it. Breaking the vessel gives back the same vessel, with its design.

The [Boiler](Boiler.md) follows the same ladder.

## Addons

An addon is an optional extra part made from raw stock, added when you assemble the vessel or afterward on the Engineering Table's [Fit tab](Engineering_Table.md#fit-tab).

| Addon | Stock | What it does |
| --- | --- | --- |
| **Hoop bands** | rod | Bands round the shell. A band metal stronger than the shell's raises the danger line, by up to 60% at best. |
| **Relief valve** | nugget | Opens above 90% of the danger line and vents air, so a pump that outruns the leak cannot burst the vessel. A seat of a corrosion-resistant metal vents the most; a corroded one sticks and vents less. |

A [Hoop](Hoop.md) can be shrunk onto the vessel before it is placed. Bands whose expansion differs from the shell's [strain the joint](Heat.md#mismatched-joints) when it heats.

## Joined vessels

Pressure vessels that touch [join](Joined_Blocks.md) into one vessel, of mixed shells if you like. The air is pooled over the room of all the blocks, so the joined vessel has one pressure. Air leaks out through the faces that touch nothing, so a compact cuboid leaks less per block than a long row. It risks letting go at the lowest danger line of its shells, and a burst takes every block, with a blast that grows with the cube root of the number of blocks. Breaking one block loses only that block's share of the air.

## Canning

Set the vessel on a [Firebox](Firebox.md) (or lava) and it can sterilize jars of food (see [Food](Food.md)). Right click with a jarred food to put one in (up to four); sneak with an empty hand to take the last one out; breaking the vessel drops them. Pressure raises the boiling point, so with a fire under it the inside climbs past the 100 Tu a pot tops out at, up to 6 Tu for each Pu. Sterilizing needs 116 Tu, which about 2.7 Pu and a fire that hot give. That pressure has to sit under the vessel's danger line. Jars are unchanged when the vessel bursts.

Stored air leaves only by leaking or through a relief valve, and no instrument reads the pressure. A [Valve](Valve.md) or [Clutch](Clutch.md) on the bellows line stops the pumping.

With Jade, the vessel shows its inside temperature (read as a thermometer would), how many jars it holds, how many are sealed or gone mushy, and how far the slowest jar is from sealing (in words; the exact percentage only at the truth tier). An unsealed jar says *Partly sterilized* in its tooltip once heating has begun.

## Attunements

Wear only builds while the pressure is past the danger line, faster the nearer the critical line. A worn shell bursts at a lower pressure: one worn to its floor lets go at 60% of its rated pressure. **Ward** on the shell or its bands slows the wear; **Mend** closes it, paid in experience from a reserve housing or the nearest player within 6 blocks; **Tithe** pays out experience orbs for the wear instead. **Pull** on the shell or bands blunts a burst; **Reservoir** on the shell holds experience, and **Charge** and **Drain** take a blast. Details and the rest of the effects are on the [Enchanting Table](Enchanting_Table.md#on-a-machine) page.
