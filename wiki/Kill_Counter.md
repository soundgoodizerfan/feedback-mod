# Kill Counter

A geared part fitted to a weapon or hafted tool. It counts the creatures and players you kill with it, and puts a rank word in its name.

## Crafting

```recipe
feedback:kill_counter
```

## Fitting

The counter is an optional part. Fit it while assembling, or add it to a finished item on the Engineering Table's [Fit tab](Engineering_Table.md#fit-tab). One item takes one counter. It goes on:

- [hafted tools and weapons](Hafted_Tool.md), bows, crossbows and shields
- [guns](Guns.md), flintlocks, [electric guns](Electric_Gun.md) and [launchers](Launcher.md)
- [gloves](Accessories.md#glove) and Exo Gloves
- [staffs](Staff.md)

Bracers take none. The counter leaves the item's figures as they are.

## What counts

A kill counts for the weapon that dealt it.

- Bullets, arrows, thrown weapons and electric gun pulses count for the weapon that sent them, even if you hold something else when they land. A bow or gun must still be in your inventory.
- A kill with an empty hand, or in the Bare hands grip, counts on the glove you wear.
- A kick, a bracer punch, a thrown charge or a spell does not count for the weapon in your hand. A staff in either hand counts your spell kills.
- A mob that fights with the weapon adds nothing to its count.

## The count and the rank

The item's tooltip shows **Kills:** and the number, and the loose counter shows its own. From the first kill, a rank word goes before the item's name:

| Kills | Rank |
| --- | --- |
| 1 | Blooded |
| 10 | Notched |
| 25 | Proven |
| 50 | Practiced |
| 100 | Grim |
| 200 | Dreaded |
| 350 | Notorious |
| 500 | Relentless |
| 750 | Unspeakable |
| 1,000 | Thousandfold |
| 2,500 | Statistically Significant |
| 5,000 | Peer-Reviewed |
| 10,000 | Steve's Own |

A name given at an [Anvil](Anvil.md) shows as written, without the rank word.

## Moving the count

The count is stored on the counter. It stays through repairs and part swaps. Taking the item apart gives the counter back with its number, and fitting it to another item carries the number over.

## Trivia

- The idea follows the Strange weapons of Team Fortress 2 by Valve. The counter, its recipe and its rank words are Feedback's own.
- At exactly 20 kills the tooltip adds "One and nineteen more", after Marty Robbins' song "Big Iron".
