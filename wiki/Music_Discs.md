# Music Discs

A **Music Disc** plays in a vanilla Jukebox. Feedback adds two, each holding the full-length music of one of its games. A [Record Stamper](#record-stamper) copies them, and any other music disc, into [blank discs](#blank-music-disc).

| Disc | Music of | Length | Comparator signal |
| --- | --- | --- | --- |
| soundgoodizerfan - Fixing the Design | **Fixing the design**, the [Treatise](Treatise.md#writing-up-a-proven-prototype) puzzle | 2:57 | 9 |
| soundgoodizerfan - Termlink | blob research at the [Research Table](Research_Table.md) | 3:25 | 10 |

## Getting the first copy

Carry a [Blank Music Disc](#blank-music-disc) in your inventory while you play the disc's game. The win turns one blank into the disc, and a chat message names the song.

| Disc | Win |
| --- | --- |
| Fixing the Design | clear every bodge off the drawing in [Fixing the design](Treatise.md#writing-up-a-proven-prototype) |
| Termlink | research a [blob](Research_Table.md#blobs) successfully |

## Blank Music Disc

A PVC disc with no song. Turn a PVC Substrate, which is a PVC [ingot](Polymer_Materials.md) beaten flat, on the [Lathe](Lathe.md) with the die slot empty.

```recipe
feedback:blank_music_disc
```

## Record Stamper

The metal negative of a music disc, grown on the disc in an [Electrolytic Cell](Electrolytic_Cell.md). Its tooltip names the song.

### Growing a stamper

1. Set up the cell with a metal anode and power.
2. Right-click a **side** of the cell with any music disc: anything a Jukebox plays, from vanilla or a mod.
3. Let an ingot's worth of metal (9 Qu) grow on it.
4. Right-click with an empty hand. You get the stamper, in the metal that grew, and your disc back unharmed. Metal past the ingot comes back as nuggets.

Taken off with less than 9 Qu on it, the disc comes back with the metal as nuggets.

The stamper comes out **rough**, half worn from the start, if the metal burns (more than 2.5 A) or the growth is less than 95% one metal.

### Pressing discs

The metal must be at least as hard as PVC (hardness 1.5); lead is too soft.

1. Right-click a [Mechanical Press](Mechanical_Press.md) with the stamper to seat it as the die. The press needs a head too.
2. Right-click the press with a Blank Music Disc.
3. One stroke presses the stamper's song into it. Take the disc out with an empty hand.

A sound stamper presses **64 discs**, and a rough one 32. A finished disc left under a running press wears the press head.
