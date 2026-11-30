# Combat

Fighting in Feedback is built on the same idea as everything else: **what a blow does comes from physical figures**, not from a fixed list of items. A weapon's reach, mass and balance (see [Tools and Weapons](Tools_and_Weapons.md)) decide its swept hit, its parry and how hard it staggers. A mob's weight is worked out from its size. Nothing is keyed on the name of a weapon.


## Keys

All of these can be rebound under the *Feedback* category in Controls.

| Key | Action |
| --- | --- |
| **G** | [Parry](#parry) |
| **Left Alt** | [Roll](#roll) |
| **Z**, **Y**, **G** | [Cast slots](#casts-and-stamina) 1, 2 and 3. Slots 4 and 5 are unbound until you set them. |
| **C** | Cast radial: tap to cast the selected technique, hold to choose another |
| **B**, hold | [Stance wheel](#stance-wheel) |
| **.** (period) | Push to talk on a [Radio Set](Radio_Set.md), while one is held |
| **K** | [Skill tree](Skills.md) |
| *(unbound)* | Off-hand attack |

[Kick](#kick), [charged kick](#charged-kick) and [grab](#grab) have no keys of their own: they are skills you slot into a cast slot like any other technique. A jump tap against a wall does the [wall kick](#wall-kick).

## Swung weapons hit what they sweep

A blade or [hammer](Hammer.md) swing covers a volume in front of you, as long as the weapon's reach. Its half-width is **0.2 blocks plus 0.6 times the weapon's balance** (a spear is a thin deep box, a maul a wide one). **Everything in it is hit**, nearest first and up to **6 targets**, not only the thing under the crosshair, and a swing at empty air still hits something that was standing in the volume. A block between you and the target stops it.

Each extra target takes the weapon's damage scaled by the swing's charge, as vanilla does, but never a critical hit. Traits and [material perks](Material_Perks.md) apply to each target hit, and every target knocks back a little. The weapon wears once per target landed.

## Parry

Press **G** to open a short window in which a blow aimed at you is turned aside.

**What can parry:** a blade or hammer that isn't broken, in the main hand or else the off hand. A **buckler** parries too (see [Shields](#shields)). A bow, a digging tool, a gun or any other shield does not parry a blow; with the [Return fire](Skills.md#anchor) skill any shield parries projectiles. With a [Feedbacker](Special_Loot.md#feedbacker) worn you can parry bare-handed, and so can a bare hand in a [fighting glove](Combat_Gear.md#glove) (blows only, not projectiles). The Feedbacker's window is a fixed **5 ticks** with **20 ticks** of recovery and a 75° cone, and it punches any projectile back at 2.5× its speed.

A [tapered blade](Tools_and_Weapons.md#blade-shapes) bends past a parry or a raised shield, and part of its blow lands.

**Window and recovery come from the weapon's heft** (its mass, lengthened by its reach):

| Weapon | Window | Recovery |
| --- | --- | --- |
| Dagger (lightest) | about 3 ticks | about 10 ticks |
| Greatsword (heaviest) | about 7 ticks | about 35 ticks |

Heavy and long is a wide window and a long lockout: it sweeps across a lot of angle, and it is slow to bring back when it misses. Latency is covered by up to 2 extra ticks, never more, so ping can't buy a parry. The window only covers a **frontal cone**: 35° either side of your look for a pointlike weapon, up to 90° for a head-heavy one.

**When it lands**, the blow is canceled before any trait or perk sees it, and the attacker is **staggered**: held back and slowed to 40% for a time set by the impact of their blow against *their own mass*: 16 ticks for every Work of impact per Mu of their mass, kept between 0.2 and 2 seconds. A blow with no figure of its own counts 10 Work per point of damage. A heavy mob stumbles less than a light one. A staggered creeper has its fuse put out at once and cannot light another until the stagger ends. A parried arrow or other projectile is turned back at 1.5× its speed.

**What it costs:** a clean parry takes **1 point** of wear on your weapon. If the blow was heavier than the weapon's joint is built for (60 Work per Mu of its own mass) it takes 4 more for every whole multiple it was over. A parry that misses leaves you in recovery, open. If you press at a bad moment (still recovering, or on the roll's cooldown) you get a small click and nothing happens.

**Parry bonuses**

- **Riposte** (a [skill](Skills.md)): after a weapon parry, your next hit within 1.5 seconds does 1.5× damage.
- **Last Stand** (a skill): a hit that leaves you on 3 hearts or fewer arms it for 5 seconds; the next roll that swallows a blow then counts as a parry, with everything that follows from one.
- A **bracer** from [combat gear](Combat_Gear.md) widens the window by up to 2 ticks.

A bar under the crosshair shows the window and the recovery.

### Shields

- **Buckler:** parries a melee blow whole on **G** (a 4-tick window), throws the attacker back and costs 1 wear. It guards a narrow arc.
- **Kite shield:** arrows and thrown things that meet the raised face at a slant skid off it and fly on into whatever is that way.
- **Tower shield:** guards every angle while raised. A rectangular face over 75 cm can also be [planted](Tools_and_Weapons.md#other-tools-other-shapes) as cover.
- **Bash** (a [skill](Skills.md#anchor)) drives any shield into what is ahead.

These are builds, not separate items: a shield face's size is an axis, and a small face is a buckler, a large rectangular one a tower shield, a kite-shaped one a kite shield (see [Names](Tools_and_Weapons.md#names)). A small face parries, a large one is a bulwark; the shape (round, kite, heater, rectangular) is the rest.

## Casts and stamina

Many [skills](Skills.md#techniques-keys-and-stamina) are **casts**: techniques you slot into one of five cast slots on the skill screen and fire with that slot's key, or with the radial (**C**: tap to fire the selected one, hold to pick). Held casts end when you let go of the key. While the radial is open you can still walk, jump, sneak, sprint and switch hotbar slots with the number keys; the camera stays still and the mouse picks the cast.

The radial opens with its five wedges arriving one after another, clockwise, each with a small bounce. A wedge that holds a technique plays a sound for the [skill tree](Skills.md) that unlocks it as it lands: a chain for Anchor, a stone thud for Brute, a warped zap for Chaos, a sonar ping for Observation, a blade whoosh for Onslaught, a chime for Proficiency, a breath for Veil. Each such wedge also carries a looping picture in the tree's color: rings closing inward (Anchor), cracks from the rim (Brute), jittering shards (Chaos), a sweep line with a reticle (Observation), rising embers and slash streaks (Onslaught), turning cogs and sparks (Proficiency), drifting smoke (Veil). The picture is stronger on the selected and the hovered wedge. With reduce motion on, the wedges appear at once without the bounce or the pictures; the sounds still play.

A cast needs the skill, to be rearmed (each lists its own rearm: a timer, a landed blow, a stagger, a parry) and enough **stamina**.

Stamina is the one meter in the combat kit. The bar starts at **100** and [grows with training](#training-stamina). A second and a quarter after you last spent any, it refills at about **12 a second** on a bar of 100. A bigger bar refills faster, about 19 a second at 250, but still takes longer to fill from empty: about 8 seconds at 100 and about 13 at 250, once the pause is over. Refilling costs hunger: every 100 stamina refilled is about three quarters of a hunger point, so a faster refill drains hunger faster. A wall kick spends 10, a kick spends stamina too, and most casts 15 to 30.

### Training stamina

Spending stamina, on casts, held casts, kicks, wall kicks or anything else that uses it, trains the bar. Each point of size it gains takes more spending than the one before, up to a ceiling of **250**. Only the stamina you actually pay counts, so a discounted cost trains by the discounted amount. The action bar reads "Your stamina has grown to" and the size each time it grows. The growth is permanent and survives death.

## Roll

Press **Left Alt** to roll in the direction you are moving (forward if you aren't).

- The whole 8-tick roll is **invulnerable**: it cancels every damage event, including fire and other ticking damage, though not the void or `/kill`.
- It slides about **3 blocks** on flat ground.
- For the roll and its recovery your body is low: the hitbox drops to crawl height (0.6 blocks) at the same width, and the camera drops with it. You roll under a one-block gap, and shots aimed at your head pass over. When the recovery ends you stand again if there is headroom, and stay low until there is.
- Afterwards you're open for **12 ticks** of recovery, then there is a **30 tick cooldown** before you can roll, kick *or* parry again.

A [sash](Combat_Gear.md#sash) lengthens the roll and shortens recovery. Dodging a real blow earns [Veil skill points](Skills.md#earning-points).

### Wall kick

A skill in the Veil tree. Sprint on the ground or roll, then jump; tap jump again in the air while facing a wall, within **1.2 seconds** of the sprint or roll, and you kick up and away from it. It costs **10 stamina** and uses up the momentum, so you have to touch down and sprint again before the next, and it resets your fall. *Wall rebound* keeps the momentum for one more kick off a second wall.

## Kick

A skill (Onslaught tree; gear can grant it) you slot into a cast slot. It kicks whatever is in front of you, low (about waist height, so under a raised shield's face), within 1.6 blocks. A block in front of a creature takes the kick. You can't kick while holding someone.

- A bare kick does **2 damage**: the kick is for position, not killing. A hard [boot](#boots-and-your-foot) adds more, and [spurs](Armor.md#fittings) make a kick draw blood.
- It **shoves** by the kick's impact against the target's mass, and **staggers** a free target only if the stagger comes to at least half a second. A very heavy target, such as an iron golem under a plain kick, is only shoved. The kick carries 1 Work for every Mu of your own mass (armor counts, so a heavy fighter kicks harder) and 6 for every Mu of your boots, plus 20 for the foot.
- A target with a **raised shield loses its guard**: the shield goes on cooldown (1 to 5 seconds, longer the lighter the target) and the target staggers at least half a second.
- A kick costs stamina and shares the 30 tick cooldown with the roll and the parry. The kick is a front push kick lasting about half a second: the leg snaps out level ahead, the torso leans back and the arms counterbalance, mirrored for a left-handed player. In first person your own leg swings up into view, with the leggings and boots you wear on it, and your held items stay on screen.
- A ring of dust bursts from the point of contact, bigger and faster the harder the hit. A struck block throws chips of itself into it.
- Skills build on it. **[Charged kick](#charged-kick)** winds it up. **Wall smash**: a kicked target that hits a wall takes the weight of the armor it wears as extra stagger. **Breach kick**: a target already staggered is knocked down for 2.5 seconds; a steady one only shoves. **Dropkick** (which carries the first creature it strikes down to the landing) and **Axe kick** are casts of their own.

### Launched bodies

A kicked creature takes further damage when it **hits a wall or another creature**, more the heavier it is and the faster it is going at that moment. A hit that is large for its mass also staggers it. A body that comes to rest without hitting either takes no impact damage, and landing is ordinary fall damage.

Two creatures that collide share the blow, and the one struck is sent on, so it can strike another in turn. Its drops and experience count as yours.

A launched body leaves a trail of dust, and kicks up the ground it skids over. One launched hard tumbles end over end in flight; the tumble is only its look.

### Recoil

Kicking a **block** within reach throws you back. So does kicking a creature at least **1.5 times your mass** (armor counts on both sides), harder the heavier it is. Recoil works in the air too, and it leaves fall damage as it is.

### Boots and your foot

- **Weight** adds to the kick's Work, so heavier boots hit harder.
- **Hardness**, from the material of the boot's plate, adds damage. A heavier hard boot adds more.
- **Hurting your foot:** striking something harder than your boot hurts you, more the harder it is and the bigger the kick. A bare foot counts as very soft. What you strike is the block, or the creature's raised shield or its chest and leg armor. Iron golems and shulkers are hard bodies. A creature with none of these is harmless to your foot.
- **Soft blocks never hurt:** wool, carpet, leaves, beds, dirt, sand, snow, hay bales, slime blocks, honey blocks and sponges.
- **Wear:** a kick against something at least half as hard as your boot wears it by 1 point, and against something harder than the boot by 2. A broken boot protects no better than a bare foot and keeps its weight.

### Charged kick

A [Brute skill](Skills.md#brute) of its own: you don't need the plain kick to learn or use it. Press its cast key on the ground to draw the leg back, and let go to kick. A **full draw takes 1.5 seconds**, doubles the kick's Work and damage, and adds half again to your [recoil](#recoil). A tap is a plain-strength kick. A harder kick throws the target farther and is harder on your foot.

While winding you move **70% slower** and can't parry, roll or make another kick. A sound and a flash mark the full draw. Holding past it keeps draining stamina. The kick also fires if your stamina runs out or you open a screen. A stagger, mounting something or grabbing someone spoils it, and the stamina is spent.

Boots, launched bodies, recoil, Wall smash and Breach kick all work on it.

## Grab

A skill (Brute or Anchor tree) you slot into a cast slot: pressing it takes hold of something within 2 blocks, pressing it again lets go. It is free to cast, so you can always let go. A glove in the Curios *hands* slot ([leather gloves](Hazards.md#gloves) will do) isn't required, but it improves the grab.

A grab is a **short rope** (1.5 blocks) with no reel. The held thing is pinned close, can't parry or roll, and **takes 25% more damage**. The hold ends when:

- you press it again,
- the hold runs out: **3 seconds**, plus 2 more with a glove, plus the grip skills (*Firm grip*, *Iron grip*, *Vice*),
- it gets more than 3 blocks away (you rolled, or one of you was flung),
- you take a single hit of 4 or more damage,
- either of you dies or leaves.

**A thing more than twice your weight cannot be held**: it yanks you toward it instead. A glove raises that to three times. Mass is the same stand-in as the parry's (the size of its box).

**Throw** (a skill): let go of a hold while the held body is staggered and it is thrown past you along your look, farther the lighter it is against you; whatever stands there does the rest. It leaves you recovering for 14 ticks, and is spent until you stagger something. With *Bowling* the thrown body flies as a ball, and everything it strikes is staggered by its mass. *Human shield* is a cast that needs a hold.

## Stance wheel

Hold **B** to open the stance wheel. The inner ring picks your **grip**, the outer ring your **strike**. Click a choice to set it and keep the wheel open, or let go of **B** over a choice to set it and close. Both settings stay until you change them.

| Ring | Choice | What it does |
| --- | --- | --- |
| Grip | Auto grip | the weapon's weight and length decide between one hand and two |
| Grip | One hand | holds anything in one hand |
| Grip | Two hands | holds anything in both |
| Grip | [Bare hands](#bare-hands) | fight with your fists |
| Strike | Auto strike | a blade strikes the way it is built to |
| Strike | Swing | slash |
| Strike | Stab | thrust |

The strike ring matters for [blades](Tools_and_Weapons.md#swing-or-stab); everything else only swings.

## Off-hand weapons

You can **dual wield**. Right-click with a blade or hammer in the off hand and nothing else wants the click (a chest still opens, a shield still blocks) and the off hand swings, by its *own* damage, speed and reach, with its own cooldown, its own traits and perks, and its own wear. There is also an **Off-hand attack** key, unbound by default. The off-hand swing hits one target along your look rather than sweeping, and its blow wears the off-hand weapon. [Guns](Guns.md#swinging-a-gun) swing the same way with the Bare hands grip.

## Bare hands

With the **Bare hands** grip you fight with your fists whatever you are holding: both hands count as empty, and **left click** punches with the main fist and **right click** with the off fist, each on its own recharge. Pick another grip to put the weapons back in play. A fighting glove adds damage to every punch, and the fist skills below scale with it.

Your movement when a punch lands picks the move (each is a separate skill in the Onslaught tree):

| State | Move | What it does |
| --- | --- | --- |
| Standing | **Jab** | 0.6 blocks more reach |
| Standing | **Sweep** | the blow is also dealt across a 3 block, 140° arc at 60% damage |
| Sprinting | **Lunge** | staggers 1.5× longer and leaves you guarded (invulnerable) for 4 ticks |
| Falling | **Chop** | drives the target down and staggers it |

**Chain them**: a Lunge or Sweep within 1.5 seconds of a Jab, or a Chop after a Lunge, hits **30% harder**. The chain is a bonus, not a gate. [Uppercut](Skills.md#brute) is a cast, not a stance.

## Melee riders

Weapon skills that read how a blow landed, never what the weapon is called (see [Skills](Skills.md)):

- **Far End** / **Close Work** (choose one): a blow landing in the outer quarter of your reach hits up to 45% harder the more head-heavy the weapon is; a blow inside half your reach recharges the next swing 4 ticks sooner.
- **Pry Open**: a blow on a target whose weapon was just beaten (staggered, or guard up) binds that hand for about 1.5 seconds, longer for softer or more worn steel. A raised shield is disabled instead. Spent until you complete a parry.
- **Blade flourish** takes 10 ticks off the roll cooldown on a blade hit. **Mace quake**: a blow of 5+ damage shoves and staggers every body within 2.5 blocks of the target. **Spear vault**: a sprinting stab that lands carries you up and over.
- **Draw switch**: swapping to a weapon of a different kind gives the swing back at once, once in a while.

## Tethers

A **tether** is a line that holds a living thing. A [barbed](Tools_and_Weapons.md#tines-and-barb) blade, a [grapple](Grapple.md) hook and a grab are all tethers. A tethered creature takes extra damage while held, but the extra is the **largest** of its tethers, not the sum: two barbs in one mob wound it no more than one, and one letting go leaves the other's bonus standing.

## How a hit feels

**Landing on someone.** A fall of two blocks or more that ends on a creature lands on it, not the ground: it takes the fall by your share of the two masses (armor counts) and is staggered by the drop's energy, and you take half the fall damage. No skill is needed.

Landing a parry gives an **impact frame**: a one-to-two-frame white flash, a camera roll and field-of-view pop, sparks, and a sound that's heavier for a heavy blow. The two fighters get all of it; bystanders within 16 blocks get a third of the flash. There is no hit-stop (the world never freezes). Missed windows thud dully, a press you can't use clicks, and a faint tick tells you when you're free again.

Fighters also move: the arm raises for a parry (a dagger fast, a greatsword slow and low), you tumble through a roll, and a stagger recoils the body.

## The Wither

A lit beacon within 20 blocks feeds a Wither: Regeneration and Strength by the beacon's pyramid level, Speed from level 2, and it takes 15% less damage for each level (at most 60%) and looses extra volleys of skulls, more often the higher the level. The strongest beacon counts; two do not add. Cover or break the beam and the help ends.

## Commands

Operator-only testing commands:

- `/feedback combat`: prints the window, recovery and cone your held weapon would parry with, and what your worn gear adds.
- `/feedback feel light|heavy|custom ...`: plays the impact feel at the look point.
- `/feedback skill grant <tree> <points>`: gives [skill points](Skills.md).
- `/feedback skill unlock <tree|all>`: owns every node of one tree, or of every tree with `all`, free of cost and without spending points. Of nodes sharing an exclusive choice only the first is taken.

## See also

[Skills](Skills.md) · [Combat Gear](Combat_Gear.md) · [Feedbacker](Special_Loot.md#feedbacker) · [Knuckleblaster](Special_Loot.md#knuckleblaster) · [Whiplash](Special_Loot.md#whiplash) · [Grapple](Grapple.md) · [Material Perks](Material_Perks.md) · [Tools and Weapons](Tools_and_Weapons.md) · [Guns](Guns.md) · [Jar Baton](Jar_Baton.md)


## Better Combat (required)

Feedback needs [Better Combat](https://modrinth.com/mod/better-combat) and its Cloth Config installed. It supplies the animation player, the clips and the swing sounds; Feedback decides everything else (what a swing hits, how hard, how fast). **Report any problem to Feedback, never to Better Combat's author.**

## The upswing

A blade, hammer or bare hand does not strike the instant you click. The swing winds up first, and the blow lands at the clip's strike, a fraction of the way through the swing: quick for a dagger, late for a maul. The next swing waits until the weapon is about half recharged, and a stagger or a parry, roll or kick during the windup cancels it.

## Slash trail

A blade leaves a trail in the air: an arc for a slash, a thrust streak for a stab. It appears when the blow lands and takes the color of the weapon's main part material. Slams, punches and other swings leave no trail.

## Two hands, or one in each

On **Auto grip** a blade or hammer takes both hands when its weight and length ask for it; a head-heavy build counts as heavier. A two-handed grip shuts the off hand: no off-hand strike, no dual wielding. A one-handed blade or hammer in each hand lets you **dual wield**: left click always swings your main hand and right click your off hand, each with its own swing, and you attack about a fifth faster. The off hand's own attack speed sets its pace. Holding the click does not repeat a swing: let go and press again.

You can force a grip on the [stance wheel](#stance-wheel). A weapon too heavy for the grip that holds it (a heavy weapon in one hand, or a huge one even in two) **strains** you, more the further over it is: it swings slower, parries with a narrower window and a longer recovery, and each blow costs stamina.

A two-handed weapon is also held differently when you are not swinging: a swinging blade across the body, a stabbing one at the ready, a bow or crossbow braced.
