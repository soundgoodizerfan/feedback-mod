# Pivot Mast

A vertical shaft whose arm sweeps a circle. The tip on the arm works every block the arm crosses, along its whole length, so one mast tends a round field.

## Crafting

```
P S P
P G P
P B P
```

P is a Steel Plate, S is a [Shaft](Shaft.md), G is a [Gearbox](Cogs.md#gearbox) and B is a [Bearing](Bearing.md). Craft it at the [Engineering Table](Engineering_Table.md) with a [screwdriver](Hand_Tools.md#screwdriver) in the tool row, 3 machine bolts ([Fasteners](Fasteners.md)) and Mechanical Treatise II: Transmission ([Treatise](Treatise.md)).

| Part | Recipe |
| --- | --- |
| Pivot Arm (Short), 3 blocks | three wrought iron rods in a row |
| Pivot Arm (Medium), 5 blocks | three rods in a row, one beneath the left |
| Pivot Arm (Long), 8 blocks | two rows of three rods |
| Cutting Tip | two wrought iron rods and a wrought iron plate in a row, the plate at the right |
| Breaking Tip | a wrought iron plate above two wrought iron rods |
| Striking Tip | a [Joint Link](Joints.md#joint-link) between two wrought iron plates, in a column |
| Planting Tip | a [Hopper](Hopper.md) above a wrought iron rod |
| Feeding Tip | a [Dispenser](Dropper_and_Dispenser.md) above a wrought iron rod |
| Collecting Tip | a [Hopper](Hopper.md) above a wrought iron plate |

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

A tip knows nothing about what it works on. A Cutting tip cuts green crop as readily as ripe, so switch the drive with a [Ripeness Probe](Sensors.md): seat it as the sensing head, link the mast to a Controller, and stop the arm while the crop is unripe. A Breaking tip on a block too hard for the head does not break it and wears the head by the difference. A Striking tip hurts anything living, a player included, and the head's [blow perks](Material_Perks.md#aspect-alloy-perks) apply to what it strikes.

## Attunements

A seated head takes **Yield**: **Fortune** doubles the loot of the blocks the arm breaks, **Intact** breaks them out whole. It also takes **Mend**, **Recall**, **Hunger** and **Famine** like a hammer head. See the [Enchanting Table](Enchanting_Table.md#on-a-machine) page.

## See also

- [Sensors](Sensors.md), [Controller](Controller.md), [Rotation](Rotation.md)
