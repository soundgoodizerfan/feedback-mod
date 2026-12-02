# Essentia Vent

A relief valve with a built-in gauge for Thaumaturge's essentia stores. Set against a reservoir or other essentia store, it opens when the store is nearly full and lets essentia out. It needs [Thaumaturge](Mod_Thaumaturge.md#flux-scrubbing-and-rust); without that mod it cannot be made.

## Crafting

Complete the **Essentia Vent** research in the Thaumonomicon (Alchemy category). It follows Essentia Tubes and asks you to hand in 1 [Pressure Gauge](Instruments.md#pressure-gauge). Then make it at Thaumaturge's **Arcane Workbench**, for **20 vis** and 1 Aqua and 1 Perditio crystal.

The shaped recipe takes a Pressure Gauge, 4 Wrought Iron Plates, a coil spring of any material and an Essentia Valve.

## Using it

Place it touching an essentia store, on any side. **Right-click with an empty hand** to read it in words: open, closed, or touching no store.

## How it works

The vent reads how much essentia the store beside it holds, about once a second. Above a high fill it opens and draws essentia out, with a hiss and a puff of vapor. It stays open until the store has fallen well below that fill, and then reseats.

The essentia it draws out goes into the chunk as flux. A [Scrubbing Bed](Scrubbing_Bed.md) in the chunk takes that flux back out; without one, the chunk's flux rises, and flooded chunks [rust bare machines](Mod_Thaumaturge.md#flux-scrubbing-and-rust).

The [Essentia Adapter](Essentia_Adapter.md) draws a store down into gas instead.
