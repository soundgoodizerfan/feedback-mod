# Ice Box

A chest that keeps food cold for as long as it has ice. Put ice in it with the food: it is used up as it melts.

```recipe
feedback:ice_box
```

- While it has ice the box holds near freezing, and food inside barely spoils.
- A piece of ice lasts about ten minutes. When none is left, the air drifts back to the room's temperature and the food spoils at the room's rate. A box with no ice is at room temperature.
- Any solid that melts at or under freezing counts as ice.

## Refrigeration Unit

Put a [Refrigeration Unit](Refrigeration_Unit.md) against any face of the box and wire it up: while it is powered the box is held near freezing with no ice, and no ice is used up. With a [Condenser](Condenser.md) against the unit the box is held at **-18 Tu** and its food freezes (see [Food](Food.md#freezing)). When the power fails the box drifts back to the room's temperature.

An Ice Box inside a [Cold Room](Cold_Room.md) settles at the room's temperature. See [Food](Food.md) for how spoilage works.

With Jade, the box shows its air temperature (as a thermometer would read it) and what is holding it cold: melting ice, a Refrigeration Unit, or nothing.

## Joined boxes

Ice Boxes that touch [join](Joined_Blocks.md) into one box with one temperature. The mass adds, and heat creeps in only through the faces that touch nothing, so a cube of boxes keeps its cold better than a row.
