# Mechanical Press

A stamping press that works in a few very heavy strokes. It makes the same things a [hammer](Mechanical_Hammer.md) does (plate, foil, scrap, bullets), but it runs straight off a shaft without a linkage.

## Crafting

```recipe
feedback:mechanical_press
```

## Using it

It sits **directly on a shaft line**; connect it from any side. It presses once per turn's worth of rotation, so faster shafts press more often.

- **Right-click with an item** to put a workpiece in (or swap it).
- **Right-click with an empty hand** to take it out.
- **Right-click with a loose [Hammer Head](Hammer.md#in-machines)** to seat it as the head (the old one comes back); **sneak and right-click with an empty hand** to pull it. A seated [die](Shaping_Dies.md) comes out first. With no head the press does nothing and says so.

## The stroke

- Every stroke is the seated head's **full ceiling**, its blow figure in St, with no throw setting. That means it **overshoots soft metals easily**: a heavy stroke on copper goes from ingot to foil in one.
- It doesn't stop when the plate is done. Plates become foil, foil becomes scrap. See [Metalworking](Metalworking.md).
- Steel still has to be hot.
- A stroke that carries the piece past its mark leaves it overworked; see [Worked past its mark](Metalworking.md#worked-past-its-mark).
- A stroke that achieves nothing (metal too cold, scrap already) wears the **head** (not the press); replace a spent head to reset it. **Ward** on the head slows that wear and **Edge** raises the stroke by 25% a level ([Enchanting Table](Enchanting_Table.md#on-a-machine)).
- It's a **110 Su** load, one of the heaviest you can put on a shaft network.

## Records

A [Record Stamper](Music_Discs.md#record-stamper) seats as the press's die: right-click the press with it. A stroke on a [Blank Music Disc](Music_Discs.md#blank-music-disc) then makes a disc of the stamper's song and wears the stamper by one. Sneak and right-click with an empty hand to take the stamper out; a second time takes the head.

## Oil

A whole or minced soybean put in as the workpiece is squeezed, one a stroke, and gives its oil: 50 mB from a whole bean, a share of that from a cut one. The bean is used up. The oil goes into the press's own tank of 1000 mB. A stroke with a full tank stops and wears nothing. A head too soft for the food wastes the stroke.

Use a [Sauce Bottle](Sauce_Bottle.md) on the press to fill it from the tank, or a bucket on it to take [Soybean Oil](Fluid_Materials.md#soybean-oil) as a fluid. A [pipe](Pipe.md) can drain the tank and cannot push anything in.

## Pressing powder

Cermet Powder, Tungsten Carbide Powder, alumina powder and the Osmium, Iridium and Rhenium Powders from the [Mixer](Mixer.md#mixing-powders-for-pressing) go in as the workpiece, and the press packs each one into a green compact ready for sintering: the [Kiln](Furnaces.md#sintering) takes cermet and carbide, alumina sinters in air to a [Sintered Alumina Tile](Ceramic_Materials.md#alumina), the [Arc Hearth](Arc_Furnace.md#sintering-under-gas) takes osmium, iridium and rhenium. Carbide is hard, so it needs a head strong enough for it.

## Compared with the hammer

The hammer is cheap, gentle and adjustable, and needs a linkage and attention. The press is expensive, gives full force without a gear train and runs straight off a shaft.

## Attunements

A seated head takes **Mend**, **Piezo**, **Motor**, **Hunger**, **Famine** and **Recall** as well, which change each stroke or act on the crew around the machine. See the [Enchanting Table](Enchanting_Table.md#on-a-machine) page.
