# Phosphor Screen

A sealed glass envelope coated inside with glowstone dust. It is a part of the [Oscilloscope](Instruments.md#oscilloscope), the Computer and Night Vision Goggles.

## Crafting

```recipe
feedback:phosphor_screen
```

## Sealing it

Set it on a [Firebox](Firebox.md) and let it heat. Pinching off below **150 Tu** gives no useful vacuum. **Right-click with an empty hand** to pinch the envelope off. The gas sealed inside contracts as it cools, which makes a partial vacuum: **the hotter you seal it, the better the vacuum**. A [Pressure Gauge](Instruments.md#pressure-gauge) reads it (negative is vacuum).

## Overrun

- **Reheating a sealed envelope** past the heat it was sealed at turns the vacuum into pressure (gas pressure rises with absolute temperature, the vacuum being what was left when it was sealed hot). Once the gauge reads above **0.1 Pu** each tick may shatter it, and above **0.3 Pu** it certainly does; and past the glass's service temperature it cracks outright. Nothing is returned.
- **Thermal shock**: rain on a hot envelope, or water in a block beside it, quenches it toward the surrounding temperature within seconds. Each second in which it cools by more than the glass's **shock limit** ([Thermal shock](Heat.md#thermal-shock)) crazes it, a bigger drop crazing it more. Once crazed through it shatters and returns nothing. Heating it on a [Firebox](Firebox.md) causes no thermal shock, and a slow cool-down stays under the limit.
