# Bracer fittings

A fitting is a part added to a [bracer](Accessories.md#bracer) or [Exo Bracer](Exo_Bracer.md) that gives it a technique without any skill: a [Sprung Plate](#sprung-plate), a [Blast Chamber](#blast-chamber) or a [Line Launcher](#line-launcher). A bracer holds one.

Shape a fitting at the bench for its stock (see [Making the parts](Tools_and_Weapons.md#making-the-parts)). Put it on when you assemble the bracer, or add it later on the Engineering Table's [Fit tab](Engineering_Table.md#fit-tab). **Swap part** on the [Repair tab](Engineering_Table.md#repair-tab) changes one for another. The bracer's tooltip and the Blueprint Table show the fitting's figures.

## Sprung Plate

A plate on a spring that **punches projectiles back** at whoever sent them. It is made of a metal plate or sheet and a spring of wire or rod.

```recipe
feedback:sprung_plate
```

Press **G** (parry) with **nothing in your hand**. The window is 5 ticks, plus what the bracer shell adds to a [parry](Combat.md#parry), in a cone 150° wide, followed by the recovery. A parry made with a weapon while you wear the plate punches projectiles too.

- **Any projectile** that reaches you in the window is sent back along your look.
- **A ghast fireball** comes back without exploding on you.
- **Bullets** from a [gun](Guns.md) are punched if you press as the shot is fired, facing the shooter. The shot is negated, and a return shot hits the shooter for the bullet's damage times the return speed, credited to you.

A punched-back shot cannot be parried again.

| Figure | What sets it |
| --- | --- |
| Impact rating | The strength of the plate and spring. Tempered steel for both gives 150; a wrought iron plate with a steel spring gives about 70. |
| Return speed | The **travel** (2 to 8 cm): 2 to 3.5 times the incoming speed. The default 4 cm gives 2.5. |
| Recovery | The travel: 15 to 30 ticks, 20 at 4 cm. |

A punch costs 1 wear, plus about 12 times the share of the Impact rating the projectile carried. An arrow carries about 45, and a ghast fireball 120 to 150. A projectile over the rating costs 150 more. The share the bracer takes off a weapon's joint also raises the rating.

## Blast Chamber

A firing chamber under the bracer that gives a **heavy punch** and a powder-fired **shockwave**. It is made of metal plate or ingot.

```recipe
feedback:blast_chamber
```

Press **G** (parry) with **no parrying weapon in your hands**. With a chamber worn the key throws the punch, so a [deflector shell](Accessories.md#deflector-shell) turns no spells this way. A [fighting glove](Accessories.md#glove) on an empty main hand, or anything else that [parries](Combat.md#parry), takes the key first.

- **Heavy punch.** A slow blow that deals **6 damage** and knocks the target back hard: the lighter the target, the farther it flies. It breaks glass and glass panes in reach. It costs 12 stamina and, on a hit, 2 wear.
- **Shockwave.** Click for the punch, then keep the key held for a full second. The chamber fires a burst ahead of you. Creatures in it take **1 damage** and are shoved away; you are unharmed. Projectiles in it are turned along your look at **1.5 times** their speed. It costs 18 stamina and 6 wear.

A rested arm can punch again after about 0.4 seconds. Each punch thrown before the arm has recovered adds about 0.2 seconds, up to about 1.2 seconds. After a shockwave the arm is spent for about 1.9 seconds.

### Powder

Each shockwave burns loose propellant powder, such as gunpowder, from your inventory. With too little powder there is no wave, a message says so and no stamina is spent. The punch needs none.

A stronger powder throws a wider wave with a harder shove. A powder stronger than the chamber's **Safe pressure** still fires, and costs **150 wear** more.

- Wrought iron and steel chambers hold gunpowder. Bronze, copper and softer metals do not.
- A tempered steel chamber holds 6.5 Pu, which is under blaze powder.

The **bore** (10 to 40 mm, 20 by default) sets the wave and its cost. With gunpowder the radius runs from about 2.6 to 5.25 blocks, 3.5 at 20 mm. A shot burns 1 powder up to 20 mm, 2 at 25 and 30 mm, 3 at 35 mm and 4 at 40 mm.

## Line Launcher

A spool and **barbed spear on a line**, which leaves both hands free for a sword or a gun. It is made of a metal frame and a cord.

```recipe
feedback:line_launcher
```

Press **B** (*Line Launcher*, rebindable) to throw the spear along your look. It lands on the block, creature, item or projectile it hits, and the line reels at once. The reel ends when you and the spear are together.

- **A creature up to three times your mass** (by body size, as for the [parry](Combat.md#parry)) is dragged to you, slower the heavier it is than you.
- **A heavier creature or a block** pulls you to it.
- **A creature** is bitten for **1 damage**. One reeled in keeps the spear in it, and the spear pulls again if it breaks away. It stays until you press the key again, sneak, or the creature dies.
- **A dropped item** is fetched to your feet.
- **A projectile in flight** is held where it hangs, then drawn to you and sent along your look at **1.5 times** its speed.
- **A coin** of yours in the spear's path is knocked back up (see [Coin Flip](Skills.md#finisher)).

Press the key again with a spear out to retrieve it, also while it is still flying. Jump to cancel the pull and keep your momentum.

The **line length** (8 to 28 m, 16 by default) is the reach. The line material sets the load it takes, as a [grapple](Grapple.md#the-line-has-a-rating) line's does, and it parts, strains and burns the same way. Each throw takes **6 stamina** and 1 wear.
