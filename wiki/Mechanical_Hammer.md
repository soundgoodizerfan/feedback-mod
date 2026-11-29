# Mechanical Hammer

A powered hammer and anvil. The [Tilt Hammer](Tilt_Hammer.md) is the same machine with a cast iron head fixed in, crafted at the plain crafting table. Driven by a [Crank Linkage](Crank_Linkage.md), it hits whatever is on its anvil **over and over, for as long as it's turning**. It's the first real machine in the mod, and the clearest example of how every Feedback machine behaves.

## Crafting

```
P P P
  S
B B B
```

P is a Bronze Plate, S is a [Shaft](Shaft.md) and B is Cobblestone. Craft it at the [Engineering Table](Engineering_Table.md) with a [hammer](Hammer.md) in the tool row and 3 machine bolts ([Fasteners](Fasteners.md)). It needs Mechanical Treatise I: Engines, Flywheels and Dynamotors ([Treatise](Treatise.md)).

## Setting it up

1. Run a shaft from a power source to a **Crank Linkage**. A [Water Wheel](Water_Wheel.md) is the usual first choice. A [Hand Crank](Hand_Crank.md) is too weak, and one [Steam Engine](Steam_Engine.md) on its own isn't quite enough either.
2. Put the hammer **directly in front of** the linkage. The linkage turns rotation into hammer blows.

The linkage adds the hammer's **80 Su** load to your shaft network, so make sure your source can carry it. A default [Water Wheel](Water_Wheel.md) (256 Su) carries three.

## The head

The hammer does nothing without a loose **[Hammer Head](Hammer.md#in-machines)** seated as its head. The head sets how hard a blow can land and is the part that wears.

- **Right-click with a Hammer Head** to seat it. A head already seated comes back to your hand. A hammer on a handle does not seat.
- **Sneak and right-click with an empty hand** to pull it.
- With no head seated the hammer does not move and wears nothing; Jade says *No head seated*.

## Using it

- **Right-click with an item** to put it on the anvil. One item at a time.
- **Right-click** again (with anything, even a full hand) to take it back off.
- Hoppers can take items off the anvil too. But a hopper doesn't know when the piece is "done" either; it just grabs whatever is there at that moment.

While the linkage turns, a copper head clamp on a bronze guide rod lifts and drops the seated head onto the cobblestone anvil in time with the crank. A short throw drops it less far than a long one, and it stops when the linkage stops. With no head seated nothing moves. Each blow puts work into the piece. When the piece has taken enough, it becomes the next thing (ingot → plate), and **the hammer keeps right on hitting that**. A blow that carries the piece past its mark leaves it overworked ([Worked past its mark](Metalworking.md#worked-past-its-mark)). Take it off at the right time. See [Metalworking](Metalworking.md).

## Forging at a bench

A driven Mechanical Hammer with a head seated, standing against a part bench ([Anvil](Anvil.md)), plays a forged shape's pattern itself. Pick the shape in the fan as usual; no hand hammer is needed in the bench's hammer slot. The hammer strikes the notes of the [Hammer Cam](#the-hammer-cam) seated in it, with the one force its throw and gearing give it, and holds the part until the last note has landed (a harder metal plays slower, so it takes longer). The part then goes to the player who started it, with the usual result line, or drops above the hammer if they have left. The hammer takes no second job while it works. A blow it cannot land wears the head, not your hand hammer.

The part is judged against the shape you asked for, not the shape the cam plays. With a cam cut for another shape the hammer strikes the wrong notes and the part comes out worse. With no cam seated the hammer plays nothing and says *The hammer has no cam seated.*

## The hammer cam

A **Hammer Cam** carries one forged shape's pattern. Cut it in a crafting grid: one part of a forged shape (a part whose shape is played as a rhythm at the [Anvil](Anvil.md)) plus one metal plate, shapeless. The part comes back; the plate is used. The cam is named for the shape, and its tooltip reads *Cut for:* that shape. A blank cam, with no pattern, plays nothing.

- **Right-click the hammer with a cam** to seat it. A cam already seated comes back to your hand.
- **Right-click with an empty hand**, with no workpiece on the anvil, to take the cam out. With a workpiece on the anvil, an empty hand takes the workpiece first.
- Breaking the hammer drops the cam.

## Crushing ore

Put raw ore or a lump on the anvil and the hammer breaks it into **Crushed** ore. See [Ore Processing](Ore_Processing.md#crushing-and-grinding).

## Blooms

A hot **Iron Bloom** on the anvil is driven into a Wrought Iron Ingot with a lump of Bloomery Slag beside it, unattended, as long as the bloom is between **900 and 1500 Tu**. A cooled bloom is left alone. See [Guide: Making Wrought Iron](Guide_Making_Wrought_Iron.md#under-the-mechanical-hammer).

## What it makes

| From | Becomes | Then | Then |
| --- | --- | --- | --- |
| Ingot | Plate | Foil | Scrap |
| Nugget | Bullet | | |

This works on every metal in the game, provided the blow is strong enough for it.

Foil isn't just a mistake. It's a useful material in its own right (the [Electroscope](Instruments.md#electroscope) and [Thermometer](Instruments.md#thermometer) use it), and on copper it sits in a narrow window just past plate.

## Reading it

Look at it with Jade:

- **Strength** is printed as *short throw / long throw* St, along with the head's **ceiling** (the hardest blow it can take) and its **load** in Su. These are always exact and free.
- **What's on the anvil**, and how far along it is (*Taking shape*, *Nearly there*…). With [Calipers](Instruments.md#calipers) in your inventory you get the exact work figure instead.
- **Condition**, if it's been abused: *Head is marked* (below 98%), *battered* (below 85%), *spent* (below 65%).

## Strength and gearing

How hard the hammer hits depends on the seated head, the linkage's **throw** and any gearing between the source and the linkage. The head sets the **ceiling**; the throw picks a share of it:

| Setting | Strength |
| --- | --- |
| Long throw | 1/8 of the ceiling |
| Short throw | 1/2 of the ceiling |
| Ceiling (most it can land) | the head's St |

The ceiling is the St on the seated head's tooltip. A heavier or harder head lifts all three; a light or soft one lowers them (see [Hammer](Hammer.md#in-machines)).

- **Long throw**: gentle. Use it for soft metals like copper, where you want to stop at plate.
- **Short throw**: four times harder. It overshoots soft metals, but you need it for harder ones: iron (8) and cast iron (20).
- **Gearing down** (slower shaft, more force) multiplies the blow. A large cog driven by a small one doubles it. That's how you reach **steel** (hardness 15): the blow has to reach 15 St, which takes a heavy hammer on a short throw geared down. Steel also has to be between **900 and 1100 Tu** while you hit it.

Gearing up past the head's ceiling doesn't make it hit harder. The extra force goes into the head and wears it.

## Wear

The hammer wears **only** when a blow can't go into the metal:

- the metal is too hard for the blow,
- steel that has cooled down (or got too hot),
- scrap, which can't become anything else, or
- gearing past the ceiling.

The wear falls on the **head**. A worn head hits softer and takes less before it's over its ceiling. It bottoms out at half condition and never breaks or stops entirely. Pounding an **empty** anvil does no harm.

A head attuned with **Ward** takes only part of that wear, and one with **Edge** hits 25% harder for each level; see [Enchanting Table](Enchanting_Table.md#on-a-machine). Replacing a spent head resets it; the hammer itself never wears. [Calipers](Instruments.md#calipers) give you an exact condition reading of the head, but only while the hammer is **stopped**.

## Tips

- A [Clutch](Clutch.md) between the source and the linkage lets you stop the hammer without stopping everything else.
- A [Timer](Timer.md) or a [Controller](Controller.md) can stop it for you. That's the first real automation problem in the mod.
- A hot ingot is cooling from the moment it leaves the fire, so keep the hammer close to the crucible.

## Attunements

Beyond Ward and Edge above, a seated head takes **Mend** (it closes the head's wear), **Echo**, **Lag**, **Wager**, **Pack**, **Lone**, **Piezo**, **Gauge**, **Hunger**, **Famine** and **Recall**, which change each stroke or act on the crew around the machine. See the [Enchanting Table](Enchanting_Table.md#on-a-machine) page.
