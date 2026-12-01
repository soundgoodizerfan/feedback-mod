# Potion Salts

A potion bottle fades: its strength halves every few days, faster when warm. Salts keep it. A **Vacuum Dryer** takes the water out of a bottle and leaves crystals that carry the potion's effect, level and strength as they were when it was dried. Salts keep that strength and stack with others of the same kind.

## Vacuum Dryer

A chamber set on a fire, with a vacuum pump on a shaft across it (the same shaft rule as the Gas Compressor). Turning the shaft draws the chamber down, deeper the faster it turns, to a floor of -0.9 Pu; when the shaft stops, air leaks back in. Thin outside air does the pump's work: in the End, where the air is very thin, the chamber draws down toward the floor with no shaft turning, deeper the higher it stands.

```recipe
feedback:vacuum_dryer
```

- Use a potion bottle on it to load it. A dud draught is refused.
- It dries while the chamber is at least **60 Tu** and at or under **-0.5 Pu**, for 10 seconds. If either condition lapses the drying waits where it is.
- An empty hand takes the salts out; with nothing finished it returns the bottle, or reads the temperature, pressure and progress.
- The Pressure Gauge and a thermometer read the chamber.

Two mistakes cost the potion:

- **Scorching.** Above **110 Tu** the contents scorch: time spent hotter takes away the potion's strength, faster the hotter it is, up to four fifths of it. The loss is fixed in the salts.
- **Cracking.** Above **200 Tu** under vacuum the bottle can crack and is lost.

### Sealing a vacuum tube

The same chamber evacuates and seals an open [Vacuum Tube](Vacuum_Tube.md). Use the tube on the dryer, and with the chamber warm and thin enough for the same 10 seconds it comes out sealed; an empty hand takes it. A dryer that already holds something, or a tube that is already sealed, is not taken.

How good the seal is depends on how deep the pump pulled, how hot the chamber baked the envelope and how tight the glass is. Hotter and deeper is better, up to the glass's own limit. A shallow, cool seal leaves gas in. A chamber hotter than the glass stands slumps it and seals no vacuum. A poor seal still gives a sealed tube.

## Reconstituting

Use the salts on a water source. One portion is spent and a potion bottle comes back with about 70% of the salts' strength, a little more or less each time. Its effect and level are unchanged; as a bottle it fades again.
