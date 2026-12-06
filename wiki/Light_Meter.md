# Light Meter

A photocell behind a pinhole. It reads the light at the face of a block, block light and sky light apart.

## Crafting

```recipe
feedback:light_meter
```

## Using it

**Right-click** a block to read the light at the face you click, as *Block* and *sky* levels on the card, in steps of **2 levels**. Carried in your inventory it counts as an [instrument](Instruments.md). [Mounted](Instruments.md#mounting-an-instrument) on a block face, it sends the brighter of block light and daylight in front of the face. A lamp it switches is part of that light and can switch it back.

## Photocell

The crude light instrument, also an ingredient of several other devices. It is used and mounted as the Light Meter is, and reads in steps of **3 levels**.

```recipe
feedback:photocell
```

## Photomultiplier

The fine light instrument: steps of a tenth of a light level, down to **0.05** of a level, so it still answers in near darkness.

```recipe
feedback:photomultiplier
```
