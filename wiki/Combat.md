# Combat

How melee fighting works: swings, parries, casts, rolls, kicks, grabs and stances. A weapon's reach, mass and balance (see [Tools and Weapons](Tools_and_Weapons.md)) decide its swept hit, its parry and how hard it staggers. A mob's weight comes from its size.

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

A blade, [hammer](Hammer.md) or [staff](Staff.md#striking) swing covers a volume in front of you, as long as the weapon's reach. Its half-width is **0.2 blocks plus 0.6 times the weapon's balance** (a spear is a thin deep box, a maul a wide one). A staff's half-width is **0.8 blocks**. **Everything in it is hit**, nearest first and up to **6 targets**, not only the thing under the crosshair, and a swing at empty air still hits something that was standing in the volume. A block between you and the target stops it.

Each extra target takes the weapon's damage scaled by the swing's charge, as vanilla does. Extra targets take no critical hit. Traits and [material perks](Material_Perks.md) apply to each target hit, and every target knocks back a little. The weapon wears once per target landed.

## Parry

Press **G** to open a short window in which a blow aimed at you is turned aside.

**What can parry:** a blade, hammer or [staff](Staff.md#parrying) that isn't broken, in the main hand or else the off hand. A **buckler** parries too (see [Shields](#shields)). A bow, a digging tool, a gun or any other shield does not parry a blow; with the [Return fire](Skills.md#anchor) skill any shield parries projectiles. With a [Feedbacker](Special_Loot.md#feedbacker) worn you can parry bare-handed, and so can a bare hand in a [fighting glove](Accessories.md#glove) (melee blows only). The Feedbacker's window is a fixed **5 ticks** with **20 ticks** of recovery and a 75° cone, and it punches any projectile back at 2.5× its speed. Spells (damage of the magic kind) are parried by the [deflector bracer shell](Accessories.md#deflector-shell) worn with nothing parrying in hand; a weapon parry turns only the solid spell projectiles that a mod marks parryable.

A [tapered blade](Tools_and_Weapons.md#blade-shapes) bends past a parry or a raised shield, and part of its blow lands.

**Window and recovery come from the weapon's heft** (its mass, lengthened by its reach):

| Weapon | Window | Recovery |
| --- | --- | --- |
| Dagger (lightest) | about 3 ticks | about 10 ticks |
| Greatsword (heaviest) | about 7 ticks | about 35 ticks |

Heavier and longer weapons have a wider window and a longer recovery. The window is extended by up to 2 ticks to cover latency. The window only covers a **frontal cone**: 35° either side of your look for a pointlike weapon, up to 90° for a head-heavy one.

**When it lands**, the blow is canceled before any trait or perk sees it, and the attacker is **staggered**: held back and slowed to 40% for a time set by the impact of their blow against *their own mass*: 16 ticks for every Work of impact per Mu of their mass, kept between 0.2 and 2 seconds. A blow with no figure of its own counts 10 Work per point of damage. A heavy mob stumbles less than a light one. A staggered creeper has its fuse put out at once and cannot light another until the stagger ends. A parried arrow or other projectile is stopped, and with [Return fire](Skills.md#anchor) it is turned back at 1.5× its speed.

A successful parry shows a ring in front of the parrier and a burst of shards, with a guard clang: steel and gold for a blow or projectile, pale blue for a turned spell. This covers weapons, shields, a [staff and its guard](Staff.md#parrying), a [fighting glove](Accessories.md#glove), the [deflector bracer shell](Accessories.md#deflector-shell) and a Last Stand dodge (below). A projectile punched back by the [Feedbacker](Special_Loot.md#feedbacker) has the gauntlet's own effect and sound.

**What it costs:** a clean parry takes **1 point** of wear on your weapon. If the blow was heavier than the weapon's joint is built for (60 Work per Mu of its own mass) it takes 4 more for every whole multiple it was over. A parry that misses leaves you in recovery, open. If you press at a bad moment (still recovering, or on the roll's cooldown) you get a small click and nothing happens.

**Parry bonuses**

- **Riposte** (a [skill](Skills.md)): after a weapon parry, your next hit within 1.5 seconds does 1.5× damage.
- **Last Stand** (a skill): a hit that leaves you on 3 hearts or fewer arms it for 5 seconds; the next roll that swallows a blow then counts as a parry, with everything that follows from one.
- A worn [bracer](Accessories.md#bracer) widens the window by up to 2 ticks.

A bar under the crosshair shows the window and the recovery.

### Shields

- **Buckler:** parries a melee blow whole on **G** (a 4-tick window), throws the attacker back and costs 1 wear. It guards a narrow arc.
- **Kite shield:** arrows and thrown things that meet the raised face at a slant skid off it and fly on into whatever is that way.
- **Tower shield:** guards every angle while raised. A rectangular face over 75 cm can also be [planted](Tools_and_Weapons.md#other-tools-other-shapes) as cover.
- **Bash** (a [skill](Skills.md#anchor)) drives any shield into what is ahead.

A shield's face sets which it is: a small face is a buckler, a large rectangular one a tower shield, a kite-shaped one a kite shield (see [Names](Tools_and_Weapons.md#names)). Faces come round, kite, heater and rectangular. The held shield is drawn to its shape: the face outline, a rim round it, the boss and the strap, each in its own material.

## Casts and stamina

Many [skills](Skills.md#techniques-keys-and-stamina) are **casts**: techniques you slot into one of five cast slots on the skill screen and fire with that slot's key, or with the radial (**C**: tap to fire the selected one, hold to pick). Held casts end when you let go of the key. While the radial is open you can still walk, jump, sneak, sprint and switch hotbar slots with the number keys; the camera stays still and the mouse picks the cast.

The radial opens with its five wedges arriving one after another, clockwise, each with a small bounce. A wedge that holds a technique plays a sound for the [skill tree](Skills.md) that unlocks it as it lands: a chain for Anchor, a stone thud for Brute, a warped zap for Chaos, a sonar ping for Observation, a blade whoosh for Onslaught, a chime for Proficiency, a breath for Veil. Each such wedge also carries a looping picture in the tree's color: rings closing inward (Anchor), cracks from the rim (Brute), jittering shards (Chaos), a sweep line with a reticle (Observation), rising embers and slash streaks (Onslaught), turning cogs and sparks (Proficiency), drifting smoke (Veil). The picture is stronger on the selected and the hovered wedge. With reduce motion on, the wedges appear at once without the bounce or the pictures; the sounds still play.

A cast needs the skill, to be rearmed (each lists its own rearm: a timer, a landed blow, a stagger, a parry) and enough **stamina**.

The stamina bar starts at **100** and [grows with training](#training-stamina). A second and a quarter after you last spent any, it refills at about **12 a second** on a bar of 100. A bigger bar refills faster, about 19 a second at 250, but still takes longer to fill from empty: about 8 seconds at 100 and about 13 at 250, once the pause is over. Refilling costs hunger: every 100 stamina refilled is about three quarters of a hunger point, so a faster refill drains hunger faster. A wall kick spends 10, a kick spends stamina too, and most casts 15 to 30.

### Training stamina

Spending stamina on anything (casts, held casts, kicks, wall kicks) trains the bar. Each point of size it gains takes more spending than the one before, up to a ceiling of **250**. Only the stamina you actually pay counts, so a discounted cost trains by the discounted amount. The action bar reads "Your stamina has grown to" and the size each time it grows. The growth is permanent and survives death. The stamina level itself, the held stance and gun strain start fresh after death or logging out.

## Roll

Press **Left Alt** to roll in the direction you are moving (forward if you aren't).

- The whole 8-tick roll is **invulnerable**: it cancels all damage, fire and other ticking damage included, except the void and `/kill`.
- It slides about **3 blocks** on flat ground.
- For the roll and its recovery your body is low: the hitbox drops to crawl height (0.6 blocks) at the same width, and the camera drops with it. You roll under a one-block gap, and shots aimed at your head pass over. When the recovery ends you stand again if there is headroom, and stay low until there is.
- Afterwards you're open for **12 ticks** of recovery, then there is a **30 tick cooldown** before you can roll, kick *or* parry again.

A [waist belt](Accessories.md#waist-belt) lengthens the roll and shortens recovery. Dodging a real blow earns [Veil skill points](Skills.md#earning-points).

### Wall kick

A skill in the Veil tree. Sprint on the ground or roll, then jump; tap jump again in the air while facing a wall, within **1.2 seconds** of the sprint or roll, and you kick up and away from it. It costs **10 stamina** and uses up the momentum, so you have to touch down and sprint again before the next, and it resets your fall. *Wall rebound* keeps the momentum for one more kick off a second wall.

## Kick

A skill (Onslaught tree; gear can grant it) you slot into a cast slot. It kicks whatever is in front of you, low (about waist height, so under a raised shield's face), within 1.6 blocks. A block in front of a creature takes the kick. You can't kick while holding someone.

- A bare kick does **2 damage**. A hard [boot](#boots-and-your-foot) adds more, and [spurs](Armor.md#fittings) make a kick draw blood.
- It **shoves** by the kick's impact against the target's mass, and **staggers** a free target only if the stagger comes to at least half a second. A very heavy target, such as an iron golem under a plain kick, is only shoved. The kick carries 1 Work for every Mu of your own mass (armor counts, so a heavy fighter kicks harder) and 6 for every Mu of your boots, plus 20 for the foot.
- A target with a **raised shield loses its guard**: the shield goes on cooldown (1 to 5 seconds, longer the lighter the target) and the target staggers at least half a second.
- A kick costs stamina and shares the 30 tick cooldown with the roll and the parry. The kick is a front push kick lasting about half a second: the leg snaps out level ahead, the torso leans back and the arms counterbalance, mirrored for a left-handed player. In first person your own leg swings up into view, with the leggings and boots you wear on it, and your held items stay on screen.
- A ring of dust bursts from the point of contact, bigger and faster the harder the hit. A struck block throws chips of itself into it.
- Skills build on it. **[Charged kick](#charged-kick)** winds it up. **Wall smash**: a kicked target that hits a wall takes the weight of the armor it wears as extra stagger. **Breach kick**: a target already staggered is knocked down for 2.5 seconds; a steady one only shoves. **Dropkick** (which carries the first creature it strikes down to the landing) and **Axe kick** are casts of their own.

### Launched bodies

A kicked creature takes further damage when it **hits a wall or another creature**, more the heavier it is and the faster it is going at that moment. A hit that is large for its mass also staggers it. A body that comes to rest without hitting either takes no impact damage, and landing is ordinary fall damage.

Two creatures that collide share the blow, and the one struck is sent on, so it can strike another in turn. Its drops and experience count as yours.

A launched body leaves a trail of dust, and kicks up the ground it skids over. One launched hard tumbles end over end in flight. The tumble is visual only.

### Recoil

Kicking a **block** within reach throws you back. So does kicking a creature at least **1.5 times your mass** (armor counts on both sides), harder the heavier it is. Recoil works in the air too. Fall damage still applies.

### Boots and your foot

- **Weight** adds to the kick's Work, so heavier boots hit harder.
- **Hardness**, from the material of the boot's plate, adds damage. A heavier hard boot adds more.
- **Hurting your foot:** striking something harder than your boot hurts you, more the harder it is and the bigger the kick. A bare foot counts as very soft. What you strike is the block, or the creature's raised shield or its chest and leg armor. Iron golems and shulkers are hard bodies. A creature with none of these is harmless to your foot.
- **Soft blocks are harmless to your foot:** wool, carpet, leaves, beds, dirt, sand, snow, hay bales, slime blocks, honey blocks and sponges.
- **Wear:** a kick against something at least half as hard as your boot wears it by 1 point, and against something harder than the boot by 2. A broken boot protects no better than a bare foot and keeps its weight.

### Charged kick

A [Brute skill](Skills.md#brute) of its own: you don't need the plain kick to learn or use it. Press its cast key on the ground to draw the leg back, and let go to kick. A **full draw takes 1.5 seconds**, doubles the kick's Work and damage, and adds half again to your [recoil](#recoil). A tap is a plain-strength kick. A harder kick throws the target farther and is harder on your foot.

While winding you move **70% slower** and can't parry, roll or make another kick. A sound and a flash mark the full draw. Holding past it keeps draining stamina. The kick also fires if your stamina runs out or you open a screen. A stagger, mounting something or grabbing someone spoils it, and the stamina is spent.

Boots, launched bodies, recoil, Wall smash and Breach kick all apply to it.

## Grab

A skill (Brute or Anchor tree) you slot into a cast slot: pressing it takes hold of something within 2 blocks, pressing it again lets go. It costs no stamina. A glove in the Curios *hands* slot ([leather gloves](Hazards.md#gloves) will do) improves the grab.

A grab is a **short rope** (1.5 blocks). The held thing is pinned close, can't parry or roll, and **takes 25% more damage**. The hold ends when:

- you press it again,
- the hold runs out: **3 seconds**, plus 2 more with a glove, plus the grip skills (*Firm grip*, *Iron grip*, *Vice*),
- it gets more than 3 blocks away (you rolled, or one of you was flung),
- you take a single hit of 4 or more damage,
- either of you dies or leaves.

**A thing more than twice your weight cannot be held**: it yanks you toward it instead. A glove raises that to three times.

**Throw** (a skill): let go of a hold while the held body is staggered and it is thrown past you along your look, farther the lighter it is against you. It leaves you recovering for 14 ticks, and rearms when you stagger something. With *Bowling* the thrown body flies as a ball, and everything it strikes is staggered by its mass. *Human shield* is a cast that needs a hold.

## Stance wheel

Hold **B** to open the stance wheel. The inner ring picks your **grip**, the second ring your **style**. Click a choice to set it and keep the wheel open, or let go of **B** over a choice to set it and close. Both settings stay until you change them.

| Ring | Choice | What it does |
| --- | --- | --- |
| Grip | Auto grip | the weapon's weight and length decide between one hand and two |
| Grip | One hand | holds anything in one hand |
| Grip | Two hands | holds anything in both |
| Grip | [Bare hands](#bare-hands) | fight with your fists |
| Style | Auto | the style that fits the build best |
| Style | a style the weapon offers | strikes that way |

The style ring lists only the styles the weapon in your hand offers, plus Auto. A weapon with one style shows no style ring. A build that can be thrown also lists Throw: sneak and use still throws, and the attack key with Throw chosen strikes with the best melee style. A style the next weapon does not offer falls back to Auto for that weapon, the off hand included. Forcing a style the build fits poorly costs damage, down to half; Auto never costs. Mobs and guards always use Auto.

The heads decide the styles; each is described under [Strike styles](Tools_and_Weapons.md#strike-styles). Each style has its own swing animation: chop is an overhead vertical swing in two hands, sweep a low swipe or a spin.

## Off-hand weapons

You can **dual wield**. Right-click with a blade, hammer or hard-hitting digging head (damage 3 or more) in the off hand and the click is free (a chest still opens, a shield still blocks) and the off hand swings, by its *own* damage, speed and reach, with its own cooldown, its own traits and perks, and its own wear. There is also an **Off-hand attack** key, unbound by default. The off-hand swing hits one target along your look, and its blow wears the off-hand weapon. [Guns](Guns.md#swinging-a-gun) swing the same way with the Bare hands grip.

## Bare hands

With the **Bare hands** grip you fight with your fists whatever you are holding: both hands count as empty, and **left click** punches with the main fist and **right click** with the off fist, each on its own recharge. Pick another grip to put the weapons back in play. A fighting glove adds damage to every punch, and the fist skills below scale with it.

Your movement when a punch lands picks the move (each is a separate skill in the Onslaught tree):

| State | Move | What it does |
| --- | --- | --- |
| Standing | **Jab** | 0.6 blocks more reach |
| Standing | **Sweep** | the blow is also dealt across a 3 block, 140° arc at 60% damage |
| Sprinting | **Lunge** | staggers 1.5× longer and leaves you guarded (invulnerable) for 4 ticks |
| Falling | **Chop** | drives the target down and staggers it |

**Chain them**: a Lunge or Sweep within 1.5 seconds of a Jab, or a Chop after a Lunge, hits **30% harder**. Each move also works on its own. [Uppercut](Skills.md#brute) is a cast, not a stance.

## Melee riders

Weapon skills triggered by how a blow lands (see [Skills](Skills.md)):

- **Far End** / **Close Work** (choose one): a blow landing in the outer quarter of your reach hits up to 45% harder the more head-heavy the weapon is; a blow inside half your reach recharges the next swing 4 ticks sooner.
- **Pry Open**: a blow on a target whose weapon was just beaten (staggered, or guard up) binds that hand for about 1.5 seconds, longer for softer or more worn steel. A raised shield is disabled instead. Spent until you complete a parry.
- **Blade flourish** takes 10 ticks off the roll cooldown on a blade hit. **Mace quake**: a blow of 5+ damage shoves and staggers every body within 2.5 blocks of the target. **Spear vault**: a sprinting stab that lands carries you up and over.
- **Draw switch**: swapping to a weapon of a different kind gives the swing back at once. It rearms on a timer.

## How a blow is worked out

A blow starts from the weapon's base damage. The attacker's flat bonuses are added first: weapon attunements such as extra damage, [material perks](Material_Perks.md) such as Smite, fist and charge bonuses, and weapon and bow traits. The attacker's multipliers then scale that total: where the strike landed, momentum, stance, tempo, backstab, riposte and stab. The defender's reductions come last and scale the whole blow that arrives: wards, deflect, damp, tether vulnerability, Stoneskin, suit modules and armor traits. A perked or attuned weapon therefore gains from backstab and momentum, and every defender ward reduces its bonus along with the rest.

## Tethers

A **tether** is a line that holds a living thing. A [barbed](Tools_and_Weapons.md#tines-and-barb) blade, a [grapple](Grapple.md) hook and a grab are all tethers. A tethered creature takes extra damage while held, and with several tethers only the **largest** extra applies: two barbs in one mob wound it as much as one. When one lets go, the other's bonus stays.

## How a hit feels

**Landing on someone.** A fall of two blocks or more that ends on a creature lands on it, not the ground: it takes the fall by your share of the two masses (armor counts) and is staggered by the drop's energy, and you take half the fall damage.

Landing a parry gives an **impact frame**: a one-to-two-frame white flash, a camera roll and field-of-view pop, sparks, and a sound that's heavier for a heavy blow. The two fighters get all of it; bystanders within 16 blocks get a third of the flash. Missed windows thud dully, a press you can't use clicks, and a faint tick tells you when you're free again.

Fighters also move: the arm raises for a parry (a dagger fast, a greatsword slow and low), you tumble through a roll, and a stagger recoils the body.

## The Wither

A lit beacon within 20 blocks feeds a Wither: Regeneration and Strength by the beacon's pyramid level, Speed from level 2, and it takes 15% less damage for each level (at most 60%) and looses extra volleys of skulls, more often the higher the level. Only the strongest beacon counts. Cover or break the beam and the help ends.

## See also

[Skills](Skills.md) · [Accessories and Jewelry](Accessories.md) · [Feedbacker](Special_Loot.md#feedbacker) · [Knuckleblaster](Special_Loot.md#knuckleblaster) · [Whiplash](Special_Loot.md#whiplash) · [Grapple](Grapple.md) · [Material Perks](Material_Perks.md) · [Tools and Weapons](Tools_and_Weapons.md) · [Guns](Guns.md) · [Jar Baton](Jar_Baton.md) · [Better Combat](Mod_Better_Combat.md)


## The upswing

A blade, hammer, staff or bare hand does not strike the instant you click. The swing winds up first, and the blow lands at the clip's strike, a fraction of the way through the swing: quick for a dagger, late for a maul. The next swing waits until the weapon is about half recharged, and a stagger or a parry, roll or kick during the windup cancels it.

## Slash trail

A blade leaves a trail in the air: an arc for a slash, a thrust streak for a stab. A staff's two sweeps leave an arc too. It appears when the blow lands and takes the color of the weapon's main part material.

## Two hands, or one in each

On **Auto grip** a blade, a hammer or a digging-head weapon of damage 3 or more (a war pick, an axe, a scythe) takes both hands when its weight and length ask for it; a head-heavy build counts as heavier. A two-handed grip shuts the off hand: no off-hand strike, no dual wielding. A one-handed weapon of those kinds in each hand lets you **dual wield**: left click always swings your main hand and right click your off hand, each with its own swing, and you attack about a fifth faster. The off hand's own attack speed sets its pace. Holding the click does not repeat a swing: let go and press again.

You can force a grip on the [stance wheel](#stance-wheel). A weapon too heavy for the grip that holds it (a heavy weapon in one hand, or a huge one even in two) **strains** you, more the further over it is: it swings slower, parries with a narrower window and a longer recovery, and each blow costs stamina.

A two-handed weapon is also held differently when you are not swinging: a swinging blade across the body, a stabbing one at the ready, a bow or crossbow braced.
