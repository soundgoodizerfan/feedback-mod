# Coil Fitting

A [Heating Coil](Heating_Coil.md) made up to clamp onto a vessel. It heats a [furnace](Furnaces.md), [Crucible](Crucible.md) or [Boiler](Boiler.md) by [electricity](Electricity.md) from one of its faces.

## Crafting

```recipe
feedback:coil_fitting
```

The Heating Coil in the recipe is a built one, and the fitting keeps its figures.

## Using it

1. Right-click a face of the vessel with the fitting. A face holds one fitting or sensor.
2. Run a [cable](Copper_Cable.md) to that face. The fitting connects to the line on that face only.

To take it off, right-click its face with a [Pry Bar](Pry_Bar.md). Breaking the vessel drops it.

## How it works

The element heats the vessel it is mounted on. It draws current, heats and wears as the [Heating Coil](Heating_Coil.md) it was made from does, including its [service temperature](Heating_Coil.md#the-elements-limit).

A furnace takes the hotter of its fuel fire and the element, so a powered fitting heats it with the fuel slot empty. A furnace with a temperature limit, such as the Smoker, stays within it.
