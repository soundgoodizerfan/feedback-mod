# Fusion Chamber

A held plasma loop that burns hydrogen into helium and gives off heat to the block it faces. It needs a heat source hotter than its ignition point and a powered magnet field from a ring of **Field Coils**.

## Crafting

```recipe
feedback:fusion_chamber
feedback:field_coil
```

## Using it

The chamber faces the block it was placed against, like an [Arc Head](Arc_Furnace.md#the-arc-head), and gives its heat to that block.

- **Fuel in.** Pipe in any hydrogen gas ([Chemicals](Chemicals.md#hydrogen), [Pipe](Pipe.md)). The fuel tank holds 4000 mB.
- **Helium out.** Helium collects in a second 4000 mB tank and leaves through the same fluid port.
- **Field.** Run an [EHV](Electricity.md#bands-and-amps) line to it. The magnet field draws **12 A** with a ring of 8 coils, and more with more coils (see [Field coil ring](#field-coil-ring)). A [Breaker](Breaker.md) in the line switches it.
- **Ignition.** A heat source hotter than **3700 Tu** reaching the chamber lights it. A [Star Burner](Star_Burner.md) set beside it is enough.

## How it works

Once lit, the plasma climbs to a very high temperature on its own and the chamber gives heat to the block it faces, up to **4500 Tu** ([Heat](Heat.md)). It burns **2 mB** of hydrogen every tick for each block of the ring's radius and makes **0.25 mB** of helium for each mB burned.

When the fuel runs out the plasma goes out and the chamber cools.

## Field coil ring

The plasma is held by **Field Coils** set touching the chamber and each other in a ring round it. A ring needs **at least 8** coils; with fewer the plasma is not held. The ring's **radius** is half its width, rounded down, and coils reach up to 8 blocks from the chamber.

- A bigger ring burns fuel faster: the burn rate is multiplied by the radius.
- A bigger ring wears the wall more slowly when the field fails: the wear is divided by the radius.
- The field draws **12 A** for every 8 coils, so 16 coils draw 24 A.

## Misuse and hazards

The field must hold the plasma. If the field falls below **90 percent** of full while the chamber is lit, the wall wears every tick; a starved or broken line, a long cable run or a tripped breaker all do it. At zero condition the chamber explodes with great force. Read the condition in Jade, where it shows as *Wearing*. Running out of fuel cools it without wearing the wall. See [Hazards](Hazards.md).
