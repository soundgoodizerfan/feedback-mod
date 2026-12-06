# Special Loot

Bracer-slot items that grant a technique: the three relic bracers (Feedbacker, Knuckleblaster and Whiplash). You wear one bracer at a time. The Feedbacker and the Knuckleblaster are also found in chests.

## Relic bracers

The Feedbacker, Knuckleblaster and Whiplash are **relic bracer shells**. Craft the shell at the [Engineering Table](Engineering_Table.md), then assemble it with a strap into a [bracer](Accessories.md#bracer), which grants the technique and gives a bracer's parry window and joint share from its shell.

```recipe
feedback:bracer_shell
```

Each item of its repair list restores an eighth of a relic bracer's durability: the Feedbacker takes iron ingots and redstone, the Knuckleblaster iron ingots and gold ingots, and the Whiplash string, leather and iron nuggets.

## Feedbacker

A gauntlet that **punches any projectile back** at whoever sent it, faster than it came. The name comes from the [Feedbacker](https://ultrakill.fandom.com/wiki/Feedbacker) arm in ULTRAKILL.

It is a [relic bracer](#relic-bracers). It grants the technique without any skill.

### Where to find it and how to craft it

Any [Heating Coil](Heating_Coil.md) fits the shell recipe. The shell is tempered steel.

A finished bracer with a leather strap is also a **rare find** (about 4%) in dungeon, stronghold and ancient city chests, already 30 to 70% worn.

### Using it

Wear it in the bracer slot, and press **G** (parry) with **nothing in your hand**. A window opens for a quarter second in a 75° cone, followed by 1 second of recovery.

- **Any projectile** (arrow, bolt, thrown weapon) that reaches you in the window is turned and sent back along your look at **2.5×** their speed.
- **A ghast fireball** comes back as well, without exploding on you. It costs much more of the gauntlet.
- **Bullets** from a [gun](Guns.md): if you punch as a shot is fired, facing the shooter, it is negated and a return shot hits the shooter for **2.5× the bullet's damage**, credited to you. A punched-back shot can't be parried again. (A *weapon* parry lets bullets through.)

It plays its own sound, and the arm you punch with is drawn with the gauntlet's skin, in first and third person, for you and anyone watching.

### What it costs

A punch takes **1 wear plus 12 for every whole multiple of the gauntlet's rating** (150 impulse, raised by the worn gear's joint share) the projectile carried. An arrow is about 45; a ghast fireball is 120 to 150; anything much heavier is far over. A punch that is over the rating wrecks it for 150 wear.

At its last point it stays in the slot and stops granting the punch.

## Knuckleblaster

A gauntlet for **heavy punches and a shockwave**: one slow blow that hits hard and breaks glass, and a burst that shoves creatures and turns projectiles away from you.

It is a [relic bracer](#relic-bracers). It grants its techniques without any skill.

### Where to find it and how to craft it

Any [Heating Coil](Heating_Coil.md) fits the shell recipe. The recipe appears once you have unlocked the tempered steel plate. The shell is tempered steel.

A finished bracer with a leather strap is also a **rare find** (about 3%) in dungeon, stronghold and ancient city chests, already 30 to 70% worn.

### Using it

Wear it in the bracer slot and press **G** (the parry key) with **nothing in your hand**.

- **Heavy punch.** A slow blow that deals **6 damage** and knocks the target back hard: the lighter the target, the farther it flies. It also breaks glass and glass panes in reach. It costs stamina and wears the gauntlet.
- **Shockwave.** Click for the punch, then keep the key held for a full second after it and the gauntlet fires a burst ahead of you, in a radius of **3.5 blocks**. Creatures in it take **1 damage** and are shoved away; you are unharmed. Projectiles in it are turned along your look at **1.5×** their speed. The burst costs more stamina and wear.

The left arm is drawn with a red and black gauntlet skin, in first and third person, for you and anyone watching.

### What it costs

Each punch and each shockwave takes stamina and wears the gauntlet. At its last point it stops working.

### Punch exhaustion

A rested arm can punch again after about **0.4 seconds**. Each punch thrown before the arm has recovered adds about 0.2 seconds to the wait, up to about **1.2 seconds**, so a long string of punches slows down. Once the arm has been idle for a moment, the next punch is quick again.

After a shockwave the arm is spent for about **1.9 seconds**.

## Whiplash

An arm that throws a **barbed spear on a lanyard** from your wrist, leaving both hands free for a sword or a gun. One press throws it, and the line reels at once.

It is a [relic bracer](#relic-bracers). It grants its technique without any skill.

### How to craft it

The Grapple Winch in the shell recipe is covered in [Grapple](Grapple.md#crafting). The recipe appears once you have unlocked the wrought iron plate. The shell is wrought iron.

### Using it

Wear it in the bracer slot. Press **B** (*Whiplash*, rebindable) once to throw the spear along your look. It lands on the block, creature, item or projectile it hits, and the line reels at once. The reel ends when you and the spear are together.

- **A creature up to three times your mass** (by body size, the same stand-in as the [parry](Combat.md#parry)'s) is dragged to you, slower the heavier it is than you.
- **A heavier creature or a block** pulls you to it, at a steady speed on the ground as in the air.
- **A creature** is bitten for **1 damage**.
- **A creature reeled in** keeps the spear in it, holding it, and the spear pulls again if it breaks away. It stays until you press the key again, sneak, or the creature dies.
- **Press the key again with a spear out** to retrieve that spear, also while it is still flying. A further press throws another.
- **Jump, or punch with a [Knuckleblaster](#knuckleblaster),** to cancel the pull and keep your momentum.

The spear also takes what it touches:

- A **dropped item** is fetched to your feet.
- A **projectile in flight** is held where it hangs, then drawn to you and sent along your look at **1.5 times** its speed, like a parry.
- A **coin** of yours in the spear's path is knocked back up (see Coin flip under [Skills](Skills.md#observation)).

### The line

The line is the bracer's strap, so its rating follows the strap material's yield strength as a [grapple](Grapple.md#the-line-has-a-rating) line's does, and it parts, strains and burns the same way.

### What it costs

Each throw takes **6 stamina**, wears the arm 1 point and has a short cooldown. At its last point the arm stops working.

The left arm is drawn with a green skin, in first and third person, for you and anyone watching.

## Deflector Bracer

A bracer that **turns spells aside**: a solid spell projectile flies back at its caster, and a beam, aura or curse is negated.

It is a bracer-slot [combat gear](Accessories.md) piece, so it shares its slot with the [Feedbacker](#feedbacker), the [Knuckleblaster](#knuckleblaster) and the [Whiplash](#whiplash). It grants the technique without any skill.

### How to craft it

```recipe
feedback:deflector_bracer
```

The bracer comes out with a lead shell and a leather strap.

### Using it

Wear it in the bracer slot and press **G** (parry) with **nothing in your hand that parries**. A window opens in a 160° cone for as long as [the shell sets](#the-shell-sets-the-window), followed by 24 ticks of recovery. It turns damage of the magic kind, from vanilla and from other mods' spells.

- **A solid spell projectile** that reaches you in the window is sent back along your look at **1.5×** its speed.
- **A beam, aura or curse** is negated, and its caster is staggered.

### The shell sets the window

How long the window stays open depends on how much magic can take hold in the shell's material, the total of its attunement capacity over all fourteen sides. A total of **250 or less** gives the full 8 ticks. The window shortens as the total rises, to nothing at **400 or more**. Lead gives 4 ticks, and leather, wrought iron, gold, steel and copper 2. A material [null](Materials.md#null-materials) for one element gives 4 or 5, and one null for all seven gives 8.

### What it costs

A clean deflection takes 1 wear, plus **3 for every point of damage** turned. A spell that cannot be turned, such as a beam, wears it more. At its last point it stays in the slot and stops granting the technique.

## See also

[Combat](Combat.md#parry) · [Accessories and Jewelry](Accessories.md) · [Grapple](Grapple.md) · [Skills](Skills.md)
