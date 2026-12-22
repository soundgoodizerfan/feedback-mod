# Skills

Combat has a **skill tree**, opened with **K**. Every skill adds a technique or changes how a blow, parry, roll or shot works.

## Halves and trees

Seven trees sit in two halves and one free tab.

| Half | Trees |
| --- | --- |
| Defense | Tank, Dodge, Parry |
| Offense | Heavy, Pressure, Finisher |
| Everyone | Everyone (free) |

Each tree has eight skills, learned for 20, 35, 50, 70, 80, 90, 100 and 120 points, two modifiers and three attribute nodes. A skill needs the skill it grows from to be learned first. The pair of trees you invest in, one per half, decides how you fight.

**The cap.** In each half you can learn from two trees at most. In one of them, your **main** tree, you can go all the way. In the other you can learn only the first three skills. The third tree of the half is closed. The first tree you go past three skills in becomes the main one; respeccing clears the choice.

### Attribute nodes

Each tree has three small nodes that add a plain bonus, such as more hearts or a longer parry window. Each costs 20 points. No skill needs one, and they do not count toward the three skills a side tree allows.

### Modifiers

A modifier changes a rule and always carries a downside. Each costs 60 points and can only be learned in a half's main tree. Modifiers go in three **sockets** at the bottom of the [skill screen](#the-skill-screen): **Form** (what a cast is), **Footing** (how you hold ground) and **Flow** (how casts and stamina come back). A socket holds one modifier, and a modifier cannot be swapped during a fight.

## Points

All trees share **one pool of points**. Spend them on a skill with **Learn** in the [skill screen](#the-skill-screen). Points and learned skills survive death.

Points come only from fighting:

- Landing a [parry](Combat.md#parry), per attacker.
- A [roll](Combat.md#roll) that dodged a blow struck by something, per attacker. Fire and other damage with no source do not count.
- Landing a blow, bullet or arrow on a creature.
- Leaving a kind of disorder on a creature that it did not already have (burning, blinded, pinned, bleeding and the like), once per kind per creature.
- Holding your footing against a [grapple](Grapple.md) line's pull.

Cooking, forging, hazards, salvage and pushing vehicles pay nothing.

**Repeats pay less.** An act pays 60% of its previous payout from the same target, and one repeat is forgotten every 10 seconds. A dummy stops paying; a fresh enemy pays in full. Both hands share one record per target, so striking one dummy with two weapons does not pay twice over.

**Feedback.** A payout plays a soft chime that only you hear and brightens a faint gold glow around the crosshair. A killing blow that paid also sends one small wisp from the fallen creature to you; only you see it, and the "Skill kill wisp" client setting turns it off (Reduce motion also hides it).

## The skill screen

**K** opens the **Combat skills** screen. The tabs along the top are grouped by half, each with its count of learned skills, and the Everyone tab sits apart. The number at the top left is your points. Each tree grows from its first skill as a branching tree; branches light up as you learn the skills below them.

The shape of a skill says what it is, and the slots at the bottom of the screen have the same shapes:

- **Square:** a cast, for one of the five cast slots.
- **Circle:** a skill that works by itself once learned.

The three sockets for [modifiers](#modifiers) sit beside the cast slots; click a learned modifier, then its socket.

A small mark shows a skill's state: `*` learned, `+` ready to learn, `!` too few points, `-` locked.

Lettered, colored chips show [fight states](#fight-states): on the left of a skill the states it needs, on the right the states it leaves. The letters and colors are those of the state pips over bodies.

Pointing at a skill shows its name, draws arcs to the skills in that tree it feeds and from the skills that feed it, and puts what it does and its cost in the bottom bar. A locked skill says why: the skill it needs, too few points, or that its half is closed or the main tree is taken. A tab shows whether the tree is open, your main tree, a side pick (with what you can still learn) or closed. Clicking a skill keeps it there, with the **Learn** button.

- **Casts:** click a cast, then a slot; or press a cast key with the cast picked; or drag it onto a slot. With no cast picked, clicking a filled slot clears it.
- **Worn gear:** casts granted by worn gear (rings, bangles, exo modules) are listed in a **Worn gear** panel at the top right of every tree while the gear is worn, and are slotted the same way.

## Casts, keys and stamina

Many skills unlock a **cast**: a technique you slot into one of five **cast slots** (keys default to **Z**, **Y** and **G** for the first three; the radial on **C** also fires them) in the [skill screen](#the-skill-screen), then fire with that key. Other skills work by themselves once learned.

- **Gun casts kick.** A cast that fires a gun kicks your view like a pulled trigger, on top of spending the round and heating the barrel.
- **Stamina** pays for casts. Each spends some (its cost is in its description), and spending it [trains a bigger bar](Combat.md#training-stamina). After about a second without spending it refills, and refilling costs a little hunger.
- **Rearm.** A cast that fires is *spent* until its rearm happens: a timer, a landed blow, a landed parry or staggering something. A skill with none shares the clock of the skill it grows from.
- A skill that needs something in your hand does nothing without it; the skill screen reads "Needs a weapon or armor with" and names it.

## Fight states

Moves and the world leave eight **fight states** on bodies: **staggered**, **pinned**, **airborne**, **marked**, **unaware**, **braced**, **hot** and **disordered**. Some skills leave a state, some need one, and a skill that needs a state can **use it up**. A skill that uses up a state your own skill left in the last 5 seconds refunds half its stamina. This is how trees combine: a Tank grab leaves a body pinned, and a Heavy throw needs a body that is staggered, airborne or held. Chaining skills adds no damage by itself. A cast that finds no body in the state it needs says so above the hotbar.

World sources:

- Cobweb, powder snow, sweet berry bushes and honey pin the body in them.
- A fall of two blocks or more, such as a knock off a ledge, makes a body airborne.
- Fire, lava, magma blocks and other fire damage make it hot.
- A solid block at your back braces you.
- A read from [Size up](#finisher) marks a creature.
- A mob with no target is unaware.

**State pips.** Each state shows as a small colored square with one letter: S staggered, P pinned, A airborne, M marked, U unaware, B braced, H hot, D disordered. Bodies within 16 blocks carry a row of pips above their heads for their states. Your own states show under the stamina bar.

## The trees

### Everyone

Free from the start. Each takes a cast slot like any other cast.

| Skill | Needs | What it does |
| --- | --- | --- |
| Field dressing | | Held cast: stand still and hold the key to bind your wounds. Health returns while stamina drains 25 a second (100 stamina buys about four hearts). Moving, damage, full health or an empty bar ends it. |
| Shove | | Held cast: hands on a vehicle body. One up to twice your weight and armor is held up like a prop; a heavier one is shoved or dragged by your mass times speed, and pushes back equally. Tires and brakes resist. Costs stamina for work done. See [Vehicles](Vehicles.md#shove-and-carry). |
| Staff guard | A [staff](Staff.md#parrying) | Held cast: spin the staff before you. Blows, arrows and thrown things from the front count as parried, and a staff with a focus turns spells too. Bullets get through. Costs stamina while held and more for each blow it stops. You walk slowly and cannot strike while it spins. |

Hitting with a gun, off hand included, and stabbing with a fitted bayonet need no skill.

### Tank

Tank covers holding, bracing and absorbing blows.

| Skill | Cost | Needs | What it does |
| --- | --- | --- | --- |
| Grab | 20 | | Cast, bare-handed: take hold of what is in front. The body is pinned while you hold it. A worn glove gives a longer hold and lifts heavier targets. Leaves pinned. |
| Brace | 35 | Grab | While crouched you are braced: knockback cannot move you, and each blow is held by your mass (armor counts) against the attacker's. The held share goes into the attacker as stagger and wears your weapon. |
| Cauterize | 50 | Grab | Cast: press a hot piece from either hand to the wound. A burning-hot piece heals three hearts, a searing one six; you take that band's burn and catch fire. The piece cools 200 Tu. Costs 15 stamina. |
| Human shield | 70 | Grab | A body you hold takes every blow aimed at you, for as long as you hold it. If it dies, so does the cover. |
| Grit teeth | 80 | Brace | Every blow an attacker lands on you is lighter by a share read off worn armor (15% bare, up to 55% in full plate), for 10 stamina a blow. With less in the bar it lands whole. Falls and fire are not blows. |
| Break free | 90 | Brace | Crouching into a Brace snaps any rope or grab someone else has on you and staggers the holder by their mass. Your own grapple is left alone. |
| Shield wall | 100 | Grit teeth | Cast, with a shield or blocking item: for three seconds, anything moving at you inside the front cone is turned back and staggered once, by its mass and speed. Leaves staggered. Costs 25 stamina. |
| Unmoved | 120 | Shield wall | Cast: for four seconds nothing moves or staggers you, and whoever strikes you up close is staggered by your mass (armor counts) over theirs. You still take the damage. Leaves staggered. Costs 30 stamina. |

| Attribute node | Needs | What it does |
| --- | --- | --- |
| Set feet | Grab | Knockback moves you 20% less. |
| Thick skin | Brace | Two more hearts. |
| Pack mule | Grit teeth | You carry 20 Mu more armor before it slows you. |

| Modifier | Socket | Needs | What it does |
| --- | --- | --- | --- |
| Ironfoot | Footing | Grit teeth | Weak blows neither stagger you nor knock you back. Casts that carry you do not slot or fire, and you walk 15% slower. |
| Mailed | Flow | Shield wall | Worn armor adds to your stamina bar, a point for each Mu up to 100. Stamina comes back 40% slower. |

### Dodge

Dodge covers sidesteps, blinding, wall movement and going unseen.

| Skill | Cost | Needs | What it does |
| --- | --- | --- | --- |
| Shadow step | 20 | | Cast: a fast flanking sidestep of three or four blocks toward the blind side of the nearest thing in front, within nine blocks. A wall stops it short; a blow or bump ends it. Costs 25 stamina. |
| Pocket sand | 35 | Shadow step | Cast: throw the ground at the eyes of a cone. Loose sand blinds six seconds, dirt three, bare stone nothing. Targets lose you and flinch. Leaves disordered. Costs 15 stamina. |
| Slip through | 50 | Shadow step | Roll through a blow and whoever struck it loses you for three seconds. Leaves unaware. |
| Wall kick | 70 | Slip through | Tap jump in the air facing a wall, within 1.2 s of sprinting or rolling, to kick off it up and back. With the wall beside you instead, the same tap runs you along it for most of a second. Both cost hunger and reset fall distance. See [Wall kick](Combat.md#wall-kick). |
| Smoke step | 80 | Pocket sand | Every roll that swallows a blow kicks up a puff of the ground's own dust or snow. For two seconds anything inside loses you and is blinded, unless at your elbow. Loose ground throws more than stone. Leaves unaware. |
| Follow-through | 90 | Slip through | Roll through a blow and your next cast within three seconds costs no stamina. Once every ten seconds. |
| Afterimage | 100 | Follow-through | Roll through a blow and you leave a copy of yourself standing there. Whatever was after you goes for the copy for two and a half seconds. Leaves unaware. Rearms on a timer. |
| Vanish | 120 | Smoke step | Held cast: true invisibility in low light while you keep still or walk crouched. Faster movement, light or a blow you land ends it. Costs 5 stamina to start and a little each second. |

| Attribute node | Needs | What it does |
| --- | --- | --- |
| Soft knees | Shadow step | You fall two blocks further before it hurts. |
| Running start | Slip through | A straight sprint builds up to 15% more speed over three seconds. A hard turn or a stop lets it go. In roweled spurs the start kicks you off faster. |
| Quiet feet | Pocket sand | Your steps carry half as far to [sculk](Sculk.md), and creatures notice you from nearer the quieter your held weapon is (stealth 60% or more). An item above the burn line glows and gives no help. |

| Modifier | Socket | Needs | What it does |
| --- | --- | --- | --- |
| Low guard | Footing | Smoke step | Crouched blows land 25% harder. You walk 15% slower. |
| Fade | Flow | Wall kick | Trade blows up close with something that is after you, then get eight blocks away, and every cast is ready again. Casts on a timer rearm at half speed until you do. |

### Parry

Parry covers answering a parried blow. The [parry](Combat.md#parry) itself is open to everyone; these skills build on it.

| Skill | Cost | Needs | What it does |
| --- | --- | --- | --- |
| Challenge | 20 | | Cast: ring your weapon on your guard. Every hostile within ten blocks turns on you. The weapon takes a point of wear. Costs 15 stamina. |
| Riposte | 35 | Challenge | A parry marks the attacker for five seconds, and your next melee hit within 1.5 s deals half again as much. Leaves marked. Rearms on a landed parry. |
| Return fire | 50 | Challenge | A parry in its window turns an arrow or thrown thing back along its path. Bullets are too fast. Any shield parries projectiles for you. The blow wears what turned it. |
| Throwback | 70 | Riposte | A parry with the off hand empty returns the attacker's stagger doubled. It needs a free hand, so no shield or second weapon. Leaves staggered. Rearms on a landed parry. |
| Slip | 80 | Return fire | A parry on the window's last tick becomes a step-through: the blow whiffs and you end up behind the attacker. Rearms on a landed parry. |
| Answer | 90 | Throwback | The first blow after a clean parry is blocked outright. The guard rearms only when you land a blow. |
| Discharge | 100 | Throwback | Cast, on the ground: the energy of the last blow you parried, within five seconds, goes into the earth and staggers everyone within five blocks by twice that. A quarter of it hurts them. Reckoning draws on the same blow, so one cast uses it up for both. Leaves staggered. Rearms on a timer. Costs 25 stamina. |
| Reckoning | 120 | Answer | Cast: the energy of the last blow you parried, within five seconds, returns through your weapon as one strike at what you face, staggering it by twice that. Leaves staggered. Rearms on a stagger. Costs 30 stamina. |

| Attribute node | Needs | What it does |
| --- | --- | --- |
| Early hand | Challenge | The parry window of your weapon or shield is a tick longer. |
| Light touch | Return fire | Parrying wears your weapon half as much. |
| Wind back | Riposte | Every parry gives back 5 stamina. |

| Modifier | Socket | Needs | What it does |
| --- | --- | --- | --- |
| Reflex | Form | Slip | When you are struck or you parry, one cast in the next second and a half is free and ready, whatever it waits on. This happens at most every two seconds. Casts do nothing at any other time; held casts, Kick and Grab work as always. |
| Banked | Flow | Throwback | Stamina you regain after a cast builds a bank that adds up to half again to your blows and casts. Any cast empties it. |

### Heavy

Heavy covers launching, slamming, throwing and shoving bodies.

| Skill | Cost | Needs | What it does |
| --- | --- | --- | --- |
| Uppercut | 20 | | Cast: a quick windup, then a rising blow with whatever you hold, launching a body about seven blocks up. Crouch as you cast and you go up with it, ready to Slam it back down. Bare hands and plated fists hit for seven and up; a weapon hits for its own damage. Leaves airborne. A miss staggers you. Costs 25 stamina. |
| Slam | 35 | Uppercut | Cast, on the ground: bring what you hold down. The target takes the blow and a crack runs seven blocks on, staggering by damage and fading with distance. In the air (a clear block below you): dive at an airborne body, or forward and down. You ride the first body you meet into the ground, and the landing strikes everything within three blocks, harder the further you fell. A body too heavy throws you off. Leaves staggered. Costs 30 stamina. |
| Planted | 50 | Uppercut | Stand still for a second and your blows and shots land a fifth harder, or two fifths while you are braced. Being braced also keeps an arrow on your sight line and most of the heat out of a gun's spread. Moving loses it. |
| Throw | 70 | Slam | Cast: throw something staggered, airborne or held. The body in reach flies along your look, and mass decides how far. Leaves airborne. It leaves you recovering. Costs 20 stamina. |
| Bowling | 80 | Throw | A body you throw flies as a ball: everything it strikes is staggered by its mass (armor counts), and the body takes the knocks too. Leaves staggered. |
| Point blank | 90 | Planted | A bullet, arrow or bolt that lands within four blocks staggers the target by its own force over the target's mass, so a heavy bore shoves hard. Rearms on a timer. Leaves staggered. |
| Ground shock | 100 | Slam | A blow of 5 damage or more, from any weapon or a plated fist, shakes the ground: bodies within 2.5 blocks of the target are knocked back and staggered. Leaves staggered. |
| Quake leap | 120 | Ground shock | Cast: vault forward and up, and land hard. The landing staggers everything in reach by your mass (armor counts) and fall height over each target's mass. Leaves staggered. Costs 25 stamina. |

| Attribute node | Needs | What it does |
| --- | --- | --- |
| Heavy hands | Uppercut | Your casts and ground shocks stagger 20% harder. |
| Deep roots | Slam | What you send through the ground reaches a block further. |
| Long arm | Throw | Bodies you throw fly 30% faster. |

| Modifier | Socket | Needs | What it does |
| --- | --- | --- | --- |
| Wind-up | Form | Planted | Hold a cast key to wind the cast up: a full second's hold hits half again as hard and staggers what it hits. A tap is only half as strong, and a real blow taken while winding spoils the cast. A cast picked from the wheel is a tap. |
| High ground | Footing | Slam | Your blows and shots land 10% harder for each block you stand above the target, up to 50%. They land as much weaker from below. |

### Pressure

Pressure covers fast chains of blows, kicks and shots. It counts your hits as a **combo**, shown as pips under the crosshair while it runs.

| Skill | Cost | Needs | What it does |
| --- | --- | --- | --- |
| Flurry | 20 | | Cast, with bare hands or any melee weapon: six quick blows on whoever you face, each a third of a full one, the last one a stagger. Leaves staggered. Costs 30 stamina. |
| Rising tempo | 35 | Flurry | Hits build a combo, up to eight. Each step swings you 5% faster. A different kind of hit from the last (blade, fist, kick, shot) counts double. It drops 1.5 s after your last hit, but holds while the one you hit is staggered or blinded. |
| Kick | 50 | Flurry | Cast: drive a kick into what is in front, a stagger from your mass (armor counts) against the target's. With three combo steps or more it spends three: any guard breaks and the body goes down for two seconds, whatever it weighs. A body it launches takes damage from what it hits, half again as much from a wall. Kick a wall, or something much heavier than you, and it shoves you back. Your boots shape the blow. Leaves staggered. Costs 10 stamina. See [Kick](Combat.md#kick). |
| Quick switch | 70 | Rising tempo | While a combo runs, swapping to a different kind of weapon readies its swing at once. Rearms on a timer. |
| Walking fire | 80 | Flurry | Flurry works with a gun or bow in hand: three quick shots, each at the next target in front. Rounds, arrows and barrel heat are spent as usual. |
| Passing cut | 90 | Kick | Cast, with a melee weapon: run through the line ahead and strike two bodies you pass, once each. It spends your whole combo, and each step is one more body. The weapon takes two points of wear. Costs 25 stamina. |
| No breathing room | 100 | Quick switch | At a combo of six or more your hits interrupt: a creature flinches out of its attack, a player loses their swing or charging cast. Once every four seconds on the same target. |
| Frenzy | 120 | Quick switch | Cast: spend the whole combo to swing eighty percent faster, one second for each step. With no combo it does nothing. Costs 30 stamina. |

| Attribute node | Needs | What it does |
| --- | --- | --- |
| Long breath | Rising tempo | A combo lasts half a second longer after a hit. |
| Loose wrists | Flurry | You swing 10% faster. |
| Second nature | Kick | Casts cost 20% less stamina while a combo runs. |

| Modifier | Socket | Needs | What it does |
| --- | --- | --- | --- |
| Neighbors | Form | Passing cut | A cast readies the next cast along the wheel at once, so the order of your slots is your combo; the last slot readies none. Casts on a timer take half again as long to rearm. |
| Drifter | Footing | Quick switch | Your blows and shots land up to 25% harder at a full run, and 25% weaker standing still. |

### Finisher

Finisher covers reading a creature and cashing in the openings on it.

| Skill | Cost | Needs | What it does |
| --- | --- | --- | --- |
| Size up | 20 | | Cast: read the creature under your crosshair (24 blocks, in sight) for fifteen seconds: armor, toughness, health and what it gives away at that moment. Leaves marked. Costs 15 stamina. |
| Opening | 35 | Size up | Your blows and shots land harder for each setup on the target: nearly dead 20%, burning 20%, wet 10%, blinded 20%, staggered 30%, pinned 20%, unaware 25%, facing away 25%, marked 10%. Up to 80% together. |
| Exploit | 50 | Size up | Cast, at something marked, in sight: for three seconds your next hit on it lands two and a half times as hard. Needs marked and uses it up. Rearms on a landed blow. Costs 30 stamina. |
| Crack vial | 70 | Opening | Cast: a potion from your pack smashes on the body at arm's length: a whole dose on that one body, and a small stagger. A water bottle soaks it for ten seconds instead. Leaves disordered. Costs 15 stamina. |
| Coin flip | 80 | Exploit | Cast: toss a coin and hit it with a bullet, an arrow or a thrown weapon. A harder coin than what strikes it rebounds the shot to a marked body within 24 blocks, or the nearest one; a softer one is punched through. Cast again while it is up for a second coin, and the shot goes from coin to coin. Uses up a stamped coin and 15 stamina; a coin nothing strikes comes back. Rearms on a landed blow, or 30 s out of a fight. See [Lathe](Lathe.md) for coins. |
| Steam burst | 90 | Crack vial | Strike a wet body with a hot weapon or gun barrel and the water flashes to steam: everyone within three and a half blocks is scalded by its heat and blinded for three seconds. The weapon cools 80 Tu and the body is dry. Leaves disordered. Rearms on a timer. |
| Quiet kill | 100 | Opening | Cast, at something unaware or disordered within four blocks: one blow three times as hard as a full one. Nobody near who was not already after you notices, and it does not end Vanish. Needs unaware or disordered and uses it up. Costs 25 stamina. |
| Execute | 120 | Exploit | Cast, at something staggered or pinned within four blocks: a blow twice as hard as a full one, and death to anything under 30% health. A kill costs no stamina. Bosses only take the blow. Needs staggered or pinned and uses it up. Costs 30 stamina. |

| Attribute node | Needs | What it does |
| --- | --- | --- |
| Known quarry | Size up | Your blows and shots land 10% harder on anything marked. |
| Long memory | Exploit | Size up holds its mark five seconds longer. |
| True ring | Coin flip | A coin's rebound finds a body eight blocks further off. |

| Modifier | Socket | Needs | What it does |
| --- | --- | --- | --- |
| Duelist | Flow | Exploit | Your first hit on a fresh target lands half again as hard. Each hit after it on the same one is 10% weaker, down to half. Ten seconds apart makes it fresh again. |
| Cull | Flow | Opening | While you fight something under half health, casts on a timer rearm twice as fast. They rearm at half speed while it has more. |

## Example chains

- Crouch and cast Uppercut: you rise with the body. Cast Slam in the air to ride it back into the ground.
- Size up marks a creature; Exploit then hits it two and a half times as hard.
- Crack vial with a water bottle soaks a body. A hot weapon on it triggers Steam burst, which blinds everything nearby. Quiet kill works on the blinded.
- Flurry or Kick staggers a body. Execute then finishes it.

## Respeccing

An **Unlearning Token** un-buys every skill and gives the points back. It isn't used up if you hadn't learned anything.

```recipe
feedback:unlearning_token
```

## Skills from gear

A worn curio can **grant** a technique directly, as if you'd learned it. The [Feedbacker](Special_Loot.md#feedbacker) bracer grants its projectile punch and the [Knuckleblaster](Special_Loot.md#knuckleblaster) bracer its heavy punch this way.
