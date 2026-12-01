# Vis Tap

A coil that turns vis from a Thaumaturge vis relay network into current on an [electrical](Electricity.md) line. It needs the Thaumaturge mod; see [Mod Compats](Mod_Compats.md#thaumaturge).

## Crafting

Complete the **Vis Tap** research in the Thaumonomicon (Auromancy category). It follows Vis Relays and [Vis Coil](Mod_Compats.md#vis-coil) and asks you to hand in 2 Brass Plates and 4 Copper Wire. Then make it at Thaumaturge's **Arcane Workbench**, for **50 vis** and 2 Aer and 2 Ordo crystals.

The shaped recipe takes a Vis Resonator, a Simple Arcane Mechanism, 2 Fine Copper Wire, 2 Brass Plates and 1 Copper Wire.

## Using it

Place it within reach of a linked Thaumaturge vis relay and wire it into a line like any other source. It offers MV current, up to **2 A**, from a buffer of **400 Eu**. The line draws the buffer down; the tap refills it from the network.

Every second it draws **4 hundredths of vis** of ignis from the network, and each hundredth fills 5 Eu of the buffer.

## How it works

The tap takes in all the vis the network pushes at it. While a load keeps the buffer from filling, all the vis goes into current. With no load the buffer fills, and the vis that cannot be held backs up as a slow trickle of flux into the chunk. A tap left running with nothing connected fouls the aura; a load that stays connected keeps it clean.

Flux in a chunk is read by the [Aura Sensor](Aura_Sensor.md) and cleared by a [Scrubbing Bed](Scrubbing_Bed.md). High flux also corrodes bare metal machines; see [Flux, scrubbing and rust](Mod_Compats.md#flux-scrubbing-and-rust).
