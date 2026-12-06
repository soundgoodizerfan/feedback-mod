# Pivot Mast

A vertical shaft whose arm sweeps a circle. The tip on the arm works every block the arm crosses, along its whole length, so one mast tends a round field.

## Crafting

A Short arm reaches 3 blocks, a Medium arm 5 and a Long arm 8.

```recipe
feedback:pivot_mast
feedback:pivot_arm_short
feedback:pivot_arm_medium
feedback:pivot_arm_long
feedback:pivot_tip_cut
feedback:pivot_tip_break
feedback:pivot_tip_strike
feedback:pivot_tip_plant
feedback:pivot_tip_feed
feedback:pivot_tip_collect
```

## Using it

Run a shaft into the top or bottom. Right-click the mast with an arm, then a tip. The Cutting, Breaking and Striking tips also need a loose [Hammer Head](Hammer.md#in-machines) seated as the head, the same way. Seed, feed or bone meal for the Planting and Feeding tips goes in as any other item, by hand or from a hopper; what the Collecting tip sweeps up is in the other slots, which a hopper can empty. Sneak with an empty hand to take parts back, one at a time. An empty hand reads the arm, the tip and the head's condition.

The arm turns slowly. A longer arm and a heavier head ask more of the drive, and a drive too weak for them stalls.

| Tip | What it does to each block it crosses |
| --- | --- |
| Cutting | cuts plants, leaves, cane, kelp and the wool of sheep |
| Breaking | breaks blocks the head is strong enough for; machines and chests are left standing |
| Planting | places the block item in its slot where it can stand |
| Feeding | uses the item in its slot on whatever is there: feed on an animal, bone meal on a crop, shears on a sheep |
| Striking | strikes creatures with the weight of the head |
| Collecting | sweeps dropped items into the mast |

## Misuse

A tip works on whatever it crosses. A Cutting tip cuts green crop as readily as ripe, so switch the drive with a [Ripeness Probe](Sensors.md): seat it as the sensing head, link the mast to a Controller, and stop the arm while the crop is unripe. A Breaking tip on a block too hard for the head does not break it and wears the head by the difference. A Planting tip places its block item on any empty cell where the block can stand, wanted or not. A Feeding tip uses its item on whatever is there and spends it on any animal, crop or sheep it works on, whether you meant it or not. A Striking tip hurts anything living, a player included, and the head's [blow perks](Material_Perks.md#aspect-alloy-perks) apply to what it strikes.

## Attunements

A seated head takes **Yield**: **Fortune** doubles the loot of the blocks the arm breaks, **Intact** breaks them out whole. It also takes **Mend**, **Recall**, **Hunger** and **Famine** like a hammer head. With [Occultism](Mod_Occultism.md), it takes **Liberate**, which heals the players near the mast a little for each creature the Striking tip kills, and **Fracture**: a creature the Striking tip kills may leave a Shattered Soul Shard. See the [Enchanting Table](Enchanting_Table.md#on-a-machine) page.

## See also

- [Sensors](Sensors.md), [Controller](Controller.md), [Rotation](Rotation.md)
