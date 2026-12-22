# Staff

A modular weapon of a rod, a grip, an optional butt and an optional focus. It strikes and parries, and with [Iron's Spells 'n Spellbooks](Mod_Irons_Spells_n_Spellbooks.md) installed it casts spells. Its rod length makes it a **wand**, a **staff** or a **greatstaff** ([bands](Designations.md#bands)).

## Crafting

Shape a **Staff Rod** and, if wanted, a **Staff Butt** and a **Staff Focus** as [composed parts](Composed_Parts.md). Lay them with a grip (a stick, rod or bone) in a [Crafting Table](Crafting_Table.md). The Staff Focus needs Iron's Spells 'n Spellbooks.

| Part | Stock |
| --- | --- |
| Rod | ingot, rod or turned rod |
| Butt (optional) | ingot, rod or gem |
| Focus (optional) | gem, block, ingot or lens |

```recipe
feedback:staff_rod
feedback:staff_butt
feedback:staff_focus
feedback:staff
```

## Striking

A staff in the main hand strikes in melee. A heavier staff strikes harder, up to a limit. It swings once a second and wears with each blow.

A staff is swung with both arms on a one-hand or a two-hand grip. It has two [strike styles](Tools_and_Weapons.md#strike-styles), picked on the stance wheel. **Strike**, the one Auto picks, repeats a cycle of three: a sweep to the right, a sweep to the left and an overhead slam, which winds up longer. **Sweep** spins it through a wider arc each swing: the damage is split across everyone it hits, each is shoved aside, and a longer staff sweeps better. Each [hits everything in a volume ahead of you](Combat.md#swung-weapons-hit-what-they-sweep).

## Parrying

A staff [parries](Combat.md#parry) on the parry key, as a blade or hammer does. Its cone is about 50° either side of your look. Its mass sets the window and recovery, and each centimeter of rod over 120 cm adds to them as extra heft: a longer rod is slower to bring round.

## Staff guard

**Staff guard** is a held cast from the [Everyone tab](Skills.md#everyone), free to all and used with the staff in your main hand. Hold its cast key and the staff spins end over end in front of you, with a whoosh.

- Melee blows and projectiles from inside the staff's parry cone count as [parried](Combat.md#parry): the attacker is staggered, the staff wears, and parry rearms and [Riposte](Skills.md#parry) follow. Turning a projectile back takes [Return fire](Skills.md#parry).
- A staff with a focus also turns spells. A solid spell projectile is sent back along your look; any other spell is stopped and the creature that cast it is staggered.
- Bullets, fire and explosions get through.
- It costs **5 stamina** to start, about **7 a second** while held, and for each blow it stops **4** plus **1.5** per point of damage. If you cannot pay for a blow, it gets through.
- While the staff spins you walk at half speed and cannot attack or use the timed parry.
- It ends when you let go of the key, run out of stamina, are staggered, roll or mount something.

## Rod length

The rod is 40 to 180 cm long, in steps of 10 cm. A longer rod takes more stock. Each centimeter over 120 cm adds 0.006 m of melee reach, and each centimeter under it takes the same away.

## Butt

A staff takes one butt, in one of two shapes. The Counterweight takes more stock.

| Butt | Effect |
| --- | --- |
| Ferrule | +1.5 melee damage |
| Counterweight | +0.4 swings a second |

## Casting

With Iron's Spells 'n Spellbooks installed, every staff is a casting staff. Without a focus it casts more weakly, with the school power of its rod alone.

- **Focus core and rod** lend spell power to each school whose [element](Spell_Guns.md#the-bullet) their material holds above 25 [attunement capacity](Materials.md#attunement-capacity): 0.4% per point for the core, half that for the rod.
- **Rod mana flow.** The rod material's [mana flow](Mod_Irons_Spells_n_Spellbooks.md#mana-capacity-and-flow) shortens spell cooldowns by 0.5% per point, up to 30%.
- **Rod length.** Each centimeter of rod over 120 cm does the following, and each centimeter under it does the reverse:

| Per cm over 120 cm | Change |
| --- | --- |
| School power lent by focus and rod | 0.25% more of itself |
| Cast time reduction | -0.2% |

## Focus frame and core

A Staff Focus has two [material slots](Composed_Parts.md#slots-you-choose), and each takes half of its stock. A core slot left empty is cut from the frame's stock.

| Slot | What its material does |
| --- | --- |
| **Frame** | The main material. It holds the head and adds its weight for half of the focus. |
| **Core** | Decides the school power the focus lends, and adds its weight for the other half. |

## Focus heads

The head is chosen when the focus is shaped. A Fin Head takes the most stock.

| Head | Effect |
| --- | --- |
| Block Head | the standard head |
| Cage Head | +15% mana regeneration; the focus lends a quarter less school power |
| Braced Head | the focus lends a quarter more school power; -10% mana regeneration |
| Pronged Head | +2 melee damage; -30 max mana |
| Fin Head | +12% cast time reduction |

## Appearance

A staff is drawn in 3D in a slot, in the hand and in the world. Its shaft follows the rod's length, a focus gives it a head of that shape, and each piece takes the look of its material. A loose Staff Rod, Staff Focus or Staff Butt is also drawn in 3D.

- A focus head shows the frame around the core. A Block Head has frame caps on its corners.
- A core that is not a metal, metalloid, organic material or polymer shines at full brightness.
- Bands ring both ends of the grip and the upper shaft. They take the butt's material, or the focus frame's on a staff without a butt, or the rod's on a staff with neither.
- A cord hangs from the grip with a charm in the focus core's material, or the grip's on a staff without a focus.
- In a staff guard the staff turns in a disc before the body, with both arms out.
