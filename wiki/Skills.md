# Skills

Combat has a **skill tree**, opened with **K**. Every skill adds a technique or changes how a blow, parry, roll or shot works.

## Halves and trees

Seven trees sit in two halves and one free tab.

| Half | Trees |
| --- | --- |
| Defense | Tank, Dodge, Parry |
| Offense | Heavy, Pressure, Finisher |
| Everyone | Everyone (free) |

Each tree has nine or ten skills, learned for 20 to 90 points, three attribute nodes and two modifiers. A node needs the node it grows from to be learned first. After its first skill a tree runs in two long branches, and a top skill sits six or seven steps up one of them. The pair of trees you invest in, one per half, decides how you fight.

**The cap.** In each half you can learn from two trees at most. In one of them, your **main** tree, you can go all the way. In the other you can learn only the first three skills of its table below, and the attribute nodes on the way to them. The third tree of the half is closed. The first tree you go past three skills in becomes the main one; respeccing clears the choice.

### Attribute nodes

Each tree has three small nodes that add a plain bonus, such as more hearts or a longer parry window. Each costs 20 points. Skills need them as steps on the path, so a branch passes through them. They do not count toward the three skills a side tree allows.

### Modifiers

A modifier changes a rule and always carries a downside. Each costs 60 points and can only be learned in a half's main tree. A modifier's penalty cuts the whole blow. Modifiers go in three **sockets** at the bottom of the [skill screen](#the-skill-screen): **Form** (what a cast is), **Footing** (how you hold ground) and **Flow** (how casts and stamina come back). A socket holds one modifier, and a modifier cannot be swapped during a fight.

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

**K** opens the **Combat skills** screen; **Esc** or **K** closes it. The tree fills the whole screen. Your points are at the top left, the three tabs at the top center, **Defense**, **Offense** and **Everyone**, each with its count of learned nodes, and the cast slots and modifier sockets at the bottom center. On a small window the tree scrolls vertically.

A half's tab shows its three trees at once, as arms growing up from one emblem at the bottom center. Each arm has its own color, branches light up as you learn the skills below them, and the tree's name sits under its first skill with its place once it has one: **Main tree**, **Side pick** or **Closed**. Pointing at the name shows the details, such as what a side pick can still learn. Everything the cap has shut, the closed tree and the skills past the first three of a side pick, is dimmed. The Everyone tab shows the free skills.

The shape of a skill says what it is, and the slots at the bottom of the screen have the same shapes:

- **Square:** a cast, for one of the five cast slots.
- **Circle:** a skill that works by itself once learned.

The three sockets for [modifiers](#modifiers) sit beside the cast slots.

A small mark shows a skill's state: `*` learned, `+` ready to learn, `!` too few points, `-` locked.

Icon chips show [fight states](#fight-states): on the left of a skill the states it needs, on the right the states it leaves. The icons are those of the state pips over bodies. Pointing at a chip explains the state. The cast HUD is hidden while the screen is open.

Skills show no names on the tree. Pointing at one shows its name and draws arcs to the skills it feeds and from the skills that feed it, running between trees of the same half.

Clicking a skill slides a panel in from the right with its big icon, name, tree and kind (cast, always on, modifier or attribute), whether it is learned, its cost, stamina and rearm, the fight states it needs and leaves, and its full description (scroll wheel when long). A locked skill says why: the skill it needs, too few points, or that its half is closed or the main tree is taken. The panel's button is **Learn**, or **Equip** and **Unequip** for a modifier. The tree moves aside when the panel would cover the skill. Clicking the skill again or empty space closes the panel.

- **Casts:** click a cast, then a slot; or press a cast key with the cast picked; or drag it onto a slot. With no cast picked, clicking a filled slot clears it.
- **Modifiers:** equip a learned modifier with the panel's **Equip** button, by clicking its socket while it is picked, or by dragging it onto the socket.
- **Worn gear:** casts granted by worn gear (rings, bangles, exo modules) are listed in a **Worn gear** panel at the top left of every tab while the gear is worn, and are slotted the same way.

## Casts, keys and stamina

Many skills unlock a **cast**: a technique you slot into one of five **cast slots** (keys default to **Z**, **Y** and **G** for the first three; the radial on **C** also fires them) in the [skill screen](#the-skill-screen), then fire with that key. Other skills work by themselves once learned.

- **Gun casts kick.** A cast that fires a gun kicks your view like a pulled trigger, on top of spending the round and heating the barrel.
- **Stamina** pays for casts. Each spends some (its cost is in its description), and spending it [trains a bigger bar](Combat.md#training-stamina). After about a second without spending it refills, and refilling costs a little hunger.
- **Rearm.** A cast that fires is *spent* until its rearm happens: a timer, a landed blow, a landed parry or staggering something. A skill with none shares the clock of the skill it grows from.
- A skill that needs something in your hand does nothing without it; the skill screen reads "Needs a weapon or armor with" and names it.

## Fight states

Moves and the world leave eight **fight states** on bodies: **staggered**, **pinned**, **airborne**, **marked**, **unaware**, **braced**, **hot** and **disordered**. Some skills leave a state, some need one, and a skill that needs a state can **use it up**. A skill that uses up a state your own skill left in the last 5 seconds refunds half its stamina. This is how trees combine: a Tank grab leaves a body pinned, and a Heavy throw needs a body that is staggered, airborne or held. Chaining skills adds no damage by itself. Damage bonuses from different skills and modifiers (Opening, Exploit, Known Quarry, Planted, Riposte, Banked, Duelist, Low Guard, High Ground, Drifter) add up; they do not multiply each other. A player is staggered for 1 second at most and then cannot be staggered for 1 second; a weaker stagger never cuts a longer one short. Skills act on other players only where player fighting is on. A cast that finds no body in the state it needs says so above the hotbar.

World sources:

- Cobweb, powder snow, sweet berry bushes and honey pin the body in them.
- A fall of two blocks or more, such as a knock off a ledge, makes a body airborne.
- Fire, lava, magma blocks and other fire damage make it hot.
- A solid block at your back braces you.
- A read from [Size Up](#finisher) marks a creature.
- A mob with no target is unaware.

**State pips.** Each state shows as a small icon: a gold star for staggered, a brown pushpin for pinned, two light blue upward chevrons for airborne, a magenta X for marked, a green question mark for unaware, a blue boot for braced, a flame for hot and a purple spiral for disordered. Bodies within 16 blocks carry a row of pips above their heads for their states. Your own states show under the stamina bar.

**State effects on bodies.** Beside the pips, some states show on the body itself:

- Staggered: stars circle the head.
- Disordered: a swirl over the eyes and a wobbling head.
- Airborne: wind streaks beneath.
- Pinned: dust at the feet.
- Braced: a short puff of dust.
- Hot: embers once the flames are out.
- Marked: brackets, shown only to the player who marked it.

Unaware shows no effect beyond its pip.

## The trees

### Everyone

Free from the start. Each takes a cast slot like any other cast.

| Skill | Needs | What it does |
| --- | --- | --- |
| Field Dressing | | Held cast: stand still and hold the key to bind your wounds. Health returns while stamina drains 25 a second (100 stamina buys about four hearts). Moving, damage, full health or an empty bar ends it. |
| Shove | | Held cast: hands on a vehicle body. One up to twice your weight and armor is held up like a prop; a heavier one is shoved or dragged by your mass times speed, and pushes back equally. Tires and brakes resist. Costs stamina for work done. See [Vehicles](Vehicles.md#shove-and-carry). |
| Staff Guard | A [staff](Staff.md#parrying) | Held cast: spin the staff before you. Blows, arrows and thrown things from the front count as parried, and a staff with a focus turns spells too. Bullets get through. Costs stamina while held and more for each blow it stops. You walk slowly and cannot strike while it spins. |

Hitting with a gun, off hand included, and stabbing with a fitted bayonet need no skill.

### Tank

Tank covers holding, bracing and absorbing blows. Sorted by price. Grab, Brace and Human Shield are the first three skills.

| Skill | Cost | Needs | What it does |
| --- | --- | --- | --- |
| Grab | 20 | | Cast, bare-handed: take hold of what is in front. The body is pinned while you hold it. A player is held for one second whatever the glove, and a body let go of cannot be grabbed again for five seconds. Someone [Unmoved](#tank) cannot be grabbed. A worn glove gives a longer hold on creatures and lifts heavier targets. Leaves pinned. |
| Brace | 30 | Set Feet | While crouched you are braced: knockback cannot move you, and each blow from your front half is held by your mass (armor counts) against the attacker's, by 60% at most and 30% at least. Knockback from every side cannot move you. The held share goes into the attacker as stagger and wears your weapon. |
| Human Shield | 40 | Grab | A body you hold takes every blow aimed at you, for as long as you hold it. If it dies, so does the cover. |
| Grit Teeth | 50 | Brace | Every blow an attacker lands on you is lighter by a share read off worn armor (15% bare, up to 55% in full plate), for 10 stamina a blow. With less in the bar it lands whole. Falls and fire are not blows. |
| Break Free | 50 | Brace | Crouching into a Brace snaps any rope or grab someone else has on you and staggers the holder by their mass. Your own grapple is left alone. |
| Cauterize | 60 | Human Shield | Cast: press a hot piece from either hand to the wound. A burning-hot piece heals three hearts, a searing one six; you take that band's burn and catch fire. The piece cools 200 Tu. Costs 15 stamina. |
| Barge | 70 | Pack Mule | Cast: lower a shoulder and charge up to seven blocks. The first body you meet is staggered by your mass (armor counts) and sent flying, faster the more you outweigh it. Holding someone, you ram with them: both masses count, and the charge goes through everyone in the way, hurting them and the one you hold. Leaves staggered and airborne. Costs 25 stamina. |
| Shield Wall | 80 | Grit Teeth | Cast, with a shield or blocking item: for three seconds, anything moving at you inside the front cone is turned back and staggered once, by its mass and speed. Leaves staggered. Costs 25 stamina. |
| Hook | 80 | Barge | Cast, with a hooked edge (a bearded axe, a war pick, a barbed point): catch the body ahead within five blocks, tear its guard down and drag it to you. It stays pinned for two seconds, half a second for a player. A heavier body drags slower. Leaves pinned. Costs 20 stamina. |
| Unmoved | 90 | Shield Wall | Cast: for four seconds nothing moves or staggers you, and whoever strikes you up close is staggered by your mass (armor counts) over theirs. You still take the damage. No skill moves you while it lasts. Its wait starts when it ends. Leaves staggered. Costs 30 stamina. |

| Attribute node | Needs | What it does |
| --- | --- | --- |
| Set Feet | Grab | Knockback moves you 20% less. |
| Thick Skin | Human Shield | Two more hearts. |
| Pack Mule | Thick Skin | You carry 20 Mu more armor before it slows you. |

| Modifier | Socket | Needs | What it does |
| --- | --- | --- | --- |
| Ironfoot | Footing | Grit Teeth | Weak blows neither stagger you nor knock you back. Casts that carry you do not slot or fire, and you walk 15% slower. |
| Mailed | Flow | Shield Wall | Worn armor adds to your stamina bar, a point for each Mu up to 100. Stamina comes back 40% slower. |

### Dodge

Dodge covers sidesteps, blinding, wall movement and going unseen. Sorted by price. Shadow Step, Slip Through and Pocket Sand are the first three skills.

| Skill | Cost | Needs | What it does |
| --- | --- | --- | --- |
| Shadow Step | 20 | | Cast: a fast flanking sidestep of three or four blocks toward the blind side of the nearest thing in front, within nine blocks. A wall stops it short; a blow or bump ends it. Costs 25 stamina. |
| Slip Through | 30 | Running Start | Roll through a blow and whoever struck it loses you for three seconds. Leaves unaware. |
| Pocket Sand | 40 | Shadow Step | Cast: throw the ground at the eyes of a cone. Loose sand blinds three seconds, dirt one and a half, bare stone nothing. Targets lose you and flinch. Leaves disordered. Costs 15 stamina. |
| Vault | 50 | Slip Through | Cast: spring over the body in front, up to three blocks tall, and land behind it, facing its back. A creature loses you for three seconds, or until you hurt it. Leaves unaware. Costs 20 stamina. |
| Hamstring | 50 | Pocket Sand | Cast: a low cut for half a full blow that takes the legs. For four seconds the body crawls and cannot jump or leap; a player gets one second. Its wait starts when that is over. Leaves pinned. Costs 20 stamina. |
| Follow-Through | 60 | Vault | Roll through a blow and your next cast within three seconds costs no stamina. Once every ten seconds. |
| Wall Kick | 70 | Soft Knees | Tap jump in the air facing a wall, within 1.2 s of sprinting or rolling, to kick off it up and back. With the wall beside you instead, the same tap runs you along it for most of a second. Both cost hunger and reset fall distance. See [Wall Kick](Combat.md#wall-kick). |
| Smoke Step | 80 | Quiet Feet | Every roll that swallows a blow kicks up a puff of the ground's own dust or snow. For two seconds anything inside loses you and is blinded, unless at your elbow. Loose ground throws more than stone. Leaves unaware. |
| Afterimage | 80 | Follow-Through | Roll through a blow and you leave a copy of yourself standing there. Whatever was after you goes for the copy for two and a half seconds. Leaves unaware. Rearms on a timer. |
| Vanish | 90 | Smoke Step | Held cast: true invisibility in low light while you keep still or walk crouched. Faster movement, light or a blow you land ends it. Costs 5 stamina to start and a little each second. |

| Attribute node | Needs | What it does |
| --- | --- | --- |
| Running Start | Shadow Step | A straight sprint builds up to 15% more speed over three seconds. A hard turn or a stop lets it go. In roweled spurs the start kicks you off faster. |
| Soft Knees | Vault | You fall two blocks further before it hurts. |
| Quiet Feet | Hamstring | Your steps carry half as far to [sculk](Sculk.md), and creatures notice you from nearer the quieter your held weapon is (stealth 60% or more). An item above the burn line glows and gives no help. |

| Modifier | Socket | Needs | What it does |
| --- | --- | --- | --- |
| Low Guard | Footing | Hamstring | Crouched blows land 25% harder. You walk 15% slower. |
| Fade | Flow | Follow-Through | Trade blows up close with something that is after you, then get eight blocks away, and every cast is ready again. Casts on a timer rearm at half speed until you do. |

### Parry

Parry covers answering a parried blow. The [parry](Combat.md#parry) itself is open to everyone; these skills build on it. Sorted by price. Challenge, Riposte and Return Fire are the first three skills.

| Skill | Cost | Needs | What it does |
| --- | --- | --- | --- |
| Challenge | 20 | | Cast: ring your weapon on your guard. Every hostile within ten blocks turns on you. The weapon takes a point of wear. Costs 15 stamina. |
| Riposte | 30 | Early Hand | A parry marks the attacker for five seconds, and your next melee hit within 1.5 s deals half again as much. Leaves marked. Rearms on a landed parry. |
| Return Fire | 40 | Challenge | A parry in its window turns an arrow or thrown thing back along its path. Bullets are too fast. Any shield parries projectiles for you. The blow wears what turned it. |
| Throwback | 50 | Riposte | A parry with the off hand empty returns the attacker's stagger doubled. It needs a free hand, so no shield or second weapon. Leaves staggered. Rearms on a landed parry. |
| Slip | 50 | Light Touch | A parry on the window's last tick becomes a step-through: you end up behind the attacker, and the blow costs your weapon nothing. Riposte, the mark and the stagger still happen on that parry. Rearms on a landed parry. |
| Sunder | 60 | Throwback | Cast, with a melee weapon: strike what they hold. A raised shield is knocked out of use, whatever you strike wears by your hardness against its, and a staggered creature loses its grip on it. The body takes half a full blow, and your own weapon wears too. Rearms on a parry. Costs 25 stamina. |
| Answer | 70 | Throwback | The first blow after a clean parry is blocked outright. The guard rearms only when you land a blow. |
| Bind | 80 | Slip | Cast, within two seconds of parrying a blow struck by hand: lock weapons with whoever struck it. For three seconds you both stand fast and their blows do nothing; a player is held under a second. Your next cast breaks it. Leaves pinned. Rearms on a timer. Costs 20 stamina. |
| Discharge | 80 | Wind Back | Cast, on the ground: the energy of the last blow you parried, within five seconds, goes into the earth and staggers everyone within five blocks by twice that. A quarter of it hurts them. Reckoning draws on the same blow, so one cast uses it up for both. Leaves staggered. Rearms on a timer. Costs 25 stamina. |
| Reckoning | 90 | Answer | Cast: the energy of the last blow you parried, within five seconds, returns through your weapon on top of a full blow at what you face, staggering it by twice that energy. Leaves staggered. Rearms on a stagger. Costs 30 stamina. |

| Attribute node | Needs | What it does |
| --- | --- | --- |
| Early Hand | Challenge | The parry window of your weapon or shield is a tick longer. |
| Light Touch | Return Fire | Parrying wears your weapon half as much. |
| Wind Back | Bind | Every parry gives back 5 stamina. |

| Modifier | Socket | Needs | What it does |
| --- | --- | --- | --- |
| Reflex | Form | Slip | When you are struck or you parry, one cast in the next second and a half is free and ready, whatever it waits on. This happens at most every four seconds. Casts do nothing at any other time; held casts, Kick and Grab work as always. |
| Banked | Flow | Answer | Stamina you regain builds a bank that adds up to half again to your next melee hit or cast, all blows of that cast included. That one hit or cast empties it, whatever it was. |

### Heavy

Heavy covers launching, slamming, throwing and shoving bodies. Sorted by price. Uppercut, Slam and Planted are the first three skills.

| Skill | Cost | Needs | What it does |
| --- | --- | --- | --- |
| Uppercut | 20 | | Cast: a quick windup, then a rising blow with whatever you hold, launching a body about seven blocks up. Crouch as you cast and you go up with it, ready to Slam it back down. Bare hands and plated fists hit for seven and up; a weapon hits for its own damage. Leaves airborne. A miss staggers you. Costs 25 stamina. |
| Slam | 30 | Uppercut | Cast, on the ground: bring what you hold down. Bare-handed (plated fists count), it works only on a body that is in the air, such as after Uppercut; with a weapon it hits any target. The target takes the blow and a crack runs seven blocks on, staggering by damage and fading with distance. In the air (a clear block below you), bare-handed or not: dive at an airborne body, or forward and down. You ride the first body you meet into the ground, and the landing strikes everything within three blocks, harder the further you fell. A body too heavy throws you off. Leaves staggered. Costs 30 stamina. |
| Planted | 40 | Uppercut | Stand still for a second and your blows and shots land a fifth harder, or two fifths while you are braced. Being braced also keeps an arrow on your sight line and most of the heat out of a gun's spread. Moving loses it. |
| Whirl | 50 | Heavy Hands | Cast: one full turn with whatever you hold, three quarters of a full blow to everything within three and a half blocks. Each body it staggers brings the next turn a second sooner, up to four. Leaves staggered. Rearms on a timer. Costs 30 stamina. |
| Ground Shock | 50 | Deep Roots | A blow of 5 damage or more, from any weapon or a plated fist, shakes the ground: bodies within 2.5 blocks of the target are knocked back and staggered. At most once every three seconds. Leaves staggered. |
| Point Blank | 60 | Planted | A bullet, arrow or bolt that lands within four blocks staggers the target by its own force over the target's mass, so a heavy bore shoves hard. Rearms on a timer. Leaves staggered. |
| Throw | 70 | Whirl | Cast: throw something staggered, airborne or held. The body in reach flies along your look (look up to lob it), and mass decides how far. A wall or creature it hits hurts it. Leaves airborne. It leaves you recovering. Costs 20 stamina. |
| Uproot | 80 | Ground Shock | Cast, on the ground: tear out the block at your feet and hurl it. Light blocks fly far and heavy ones barely, and a harder one hurts more. Soft ground bursts on a body and blinds it; stone or metal staggers it. It comes to rest as a block where you may build, and breaks up where you may not. It has to be a block you could dig, with the tool for it on your hotbar. Leaves staggered or disordered. Rearms on a timer. Costs 25 stamina. |
| Bowling | 80 | Long Arm | A body you throw flies as a ball: every creature it strikes is staggered by its mass (armor counts), and the body takes the knocks and the walls it hits. A high lob counts as a ball when it lands. Leaves staggered. |
| Quake Leap | 90 | Uproot | Cast: vault forward and up, and land hard. The landing staggers everything in reach by your mass (armor counts) and fall height over each target's mass. Leaves staggered. Costs 25 stamina. |

| Attribute node | Needs | What it does |
| --- | --- | --- |
| Heavy Hands | Uppercut | Your casts and ground shocks stagger 20% harder. |
| Deep Roots | Slam | What you send through the ground reaches a block further. |
| Long Arm | Throw | Bodies you throw fly 30% faster. |

| Modifier | Socket | Needs | What it does |
| --- | --- | --- | --- |
| Wind-Up | Form | Planted | Hold a cast key to wind the cast up: a full second's hold makes the cast itself half again as strong and staggers what it hits. A tap is only half as strong, and a real blow taken while winding spoils the cast. A cast picked from the wheel is a tap. Every cast that can wind scales; the table below lists what changes. |
| High Ground | Footing | Slam | Your blows and shots land 10% harder for each block you stand above the target, up to 50%. They land as much weaker from below. |

Wind-Up scales the main effect of each cast by 1.5 on a full hold and 0.5 on a tap. Blows (Slam, Whirl, Uppercut and the like) hit that much harder or softer. Execute's instant kill is the same either way.

| Cast | Normal | Full hold | Tap |
| --- | --- | --- | --- |
| Shield Wall | 3 s | 4.5 s | 1.5 s |
| Unmoved | 4 s | 6 s | 2 s |
| Challenge radius | 10 blocks | 15 blocks | 5 blocks |
| Hook pin | 2 s | 3 s | 1 s |
| Bind | 3 s | 4.5 s | 1.5 s |
| Cauterize health back, searing piece | 12 | 18 | 6 |
| Cauterize health back, burning piece | 6 | 9 | 3 |
| Shadow Step dash | 3.5 blocks | about 5 blocks | about 2 blocks |
| Vault loses you | 3 s | 4.5 s | 1.5 s |
| Chase range | 14 blocks | 21 blocks | 7 blocks |
| Quake Leap landing radius | 4.5 blocks | about 7 blocks | about 2 blocks |
| Frenzy, per combo step | 1 s | 1.5 s | 0.5 s |
| Size Up mark | 15 s | 22.5 s | 7.5 s |
| Exploit bonus | 150% | 225% | 75% |
| Hamstring | 4 s | 6 s | 2 s |
| Pocket Sand blinding, on sand | 3 s | 4.5 s | 1.5 s |
| Flurry with a gun or bow | 3 shots | 5 shots | 2 shots |

The rest scale without a figure on the page. Cauterize takes that much more or less heat from the piece. Throw speed and the Bowling knock follow the hold, and Uproot throws faster and so farther. Coin Flip's coin hangs 1.5 times or half as long. Barge charges longer or shorter and bodies fly harder or softer. Crack Vial uses that much more or less potion, and the potion lasts that much longer or shorter; a potion that acts in one moment still acts once. Flurry with a gun or bow uses that much ammunition. The waits of Unmoved and Hamstring start when their effect ends.

### Pressure

Pressure covers fast chains of blows, kicks and shots. It counts your hits as a **combo**, shown as pips under the crosshair while it runs. Sorted by price. Flurry, Rising Tempo and Kick are the first three skills.

A combo tells six **kinds of hit** apart: cut, pierce, blunt, fist, kick and shot. How the weapon strikes decides its kind, so one weapon can land two kinds in its different styles; a gun or bow in hand shoots, and a gun with a bayonet stabs. Under the pips, a small mark for each of the last four different kinds shows in order, oldest first.

| Skill | Cost | Needs | What it does |
| --- | --- | --- | --- |
| Flurry | 20 | | Cast, with bare hands or any melee weapon: six quick blows on whoever you face, each a quarter of a full one, the last one a stagger. With bare hands a plated glove counts once toward the whole cast. Leaves staggered. Costs 30 stamina. |
| Rising Tempo | 30 | Loose Wrists | Hits build a combo, up to eight. Each step swings you 5% faster. A different kind of hit from the last counts double. It drops 1.5 s after your last hit, but holds while the one you hit is staggered or blinded. |
| Kick | 40 | Flurry | Cast: drive a kick into what is in front, a stagger from your mass (armor counts) against the target's. With three combo steps or more it spends three: any guard breaks and the body goes down for two seconds, whatever it weighs. A body it launches takes damage from what it hits, half again as much from a wall. Kick a wall, or something much heavier than you, and it shoves you back. Your boots shape the blow. Leaves staggered. Costs 10 stamina. See [Kick](Combat.md#kick). |
| Walking Fire | 50 | Kick | Flurry works with a gun or bow in hand: three quick shots, each at the next target in front. Rounds, arrows and barrel heat are spent as usual. |
| Quick Switch | 50 | Long Breath | While a combo runs, swapping to a weapon that strikes another way readies its swing at once; that rearms on a timer. Throw your weapon and the next weapon on the hotbar is in your hand, ready to swing. Hit the body the thrown weapon struck and it flies back. |
| Chase | 60 | Second Nature | Cast: dash straight to the last body you hit, up to fourteen blocks away and in the air too, within five seconds of the hit. The combo holds on the way. Rearms on a landed blow. Costs 15 stamina. |
| Dead to Rights | 60 | Mark and Fire | While [Mark and Fire](#mark-and-fire) is held, the use button queues a sure shot for one combo step. |
| Passing Cut | 70 | Chase | Cast, with a melee weapon: run through the line ahead and strike two bodies you pass, once each. Each step of your combo is one more body, and only the steps you use are spent. The weapon takes two points of wear. Costs 25 stamina. |
| Medley | 80 | Quick Switch | Cast: play back the last four different kinds of hit in your combo, once each, half a full blow apiece. A cut sweeps, a pierce reaches further, a blunt blow staggers, a fist lands twice, a kick shoves and a shot hits from range. The last strike staggers with the force of a full blow, and three kinds or more launch the body. It needs two kinds, forgets them, and keeps the count. Leaves staggered. Rearms on a timer. Costs 30 stamina. |
| Frenzy | 80 | Passing Cut | Cast: spend the whole combo to swing eighty percent faster, one second for each step. With no combo it does nothing. Costs 30 stamina. |
| No Breathing Room | 90 | Medley | At a combo of six or more your hits interrupt: a creature flinches out of its attack, a player loses their swing or charging cast. Once every four seconds on the same target. |
| Mark and Fire | 90 | Walking Fire | Held cast, with a loaded gun: queue up to six shots at chosen body parts, then fire them all. Costs 10 stamina and more while held. See [Mark and Fire](#mark-and-fire). |

| Attribute node | Needs | What it does |
| --- | --- | --- |
| Loose Wrists | Flurry | You swing 10% faster. |
| Long Breath | Rising Tempo | A combo lasts half a second longer after a hit. |
| Second Nature | Rising Tempo | Casts cost 20% less stamina while a combo runs. |

| Modifier | Socket | Needs | What it does |
| --- | --- | --- | --- |
| Neighbors | Form | Chase | A cast readies the next cast along the wheel at once, so the order of your slots is your combo; the last slot readies none. Casts on a timer take half again as long to rearm. |
| Drifter | Footing | Quick Switch | Your blows and shots land up to 25% harder at a full run, and 25% weaker standing still. |

### Mark and Fire

Hold the cast key with a loaded gun in your main hand. The sights snap to the creature nearest your crosshair, within 40 blocks and in sight. You walk at half speed while you hold it.

| Control | What it does |
| --- | --- |
| Left and right arrows, or the mouse wheel | Move the sights to another creature |
| Up and down arrows | Pick the head, chest, legs or feet |
| Attack | Queue a shot at the picked part |
| Use | Queue a sure shot (needs Dead to Rights) |

The screen shows the chance of hitting each part. It is lower for a smaller part and a farther creature. One creature can take several shots. You can queue up to six, and no more than the rounds loaded. A combo holds while the cast is held.

The shots fire when you let go of the key, fill the queue, run out of stamina or reach **6 seconds**. Your view turns to each mark in order, and the shots follow each other faster than the gun's own rate of fire. Each uses a round. A shot that misses goes wide of the body.

| Part hit | Damage | Effect |
| --- | --- | --- |
| Head | 1.5 times | Blinds for 3 seconds |
| Chest | Normal | None |
| Legs | 0.75 times | Slows for 3 seconds |
| Feet | 0.6 times | Staggers for 1.5 seconds |

The cast costs 10 stamina to start and about 4 a second while held. A sure shot costs one combo step, cannot miss its part and does 1.5 times the damage on top of the part's own.

### Finisher

Finisher covers reading a creature and cashing in the openings on it. Sorted by price. Size Up, Exploit and Quiet Kill are the first three skills.

| Skill | Cost | Needs | What it does |
| --- | --- | --- | --- |
| Size Up | 20 | | Cast: read the creature under your crosshair (24 blocks, in sight) for fifteen seconds: armor, toughness, health and what it gives away at that moment. Leaves marked. Costs 15 stamina. |
| Exploit | 30 | Known Quarry | Cast, at something marked, in sight: for three seconds your next other hit on it lands two and a half times as hard. Execute, Quiet Kill and Flashpoint gain nothing from it and leave it standing. Needs marked and uses it up. Rearms on a landed blow. Costs 30 stamina. |
| Quiet Kill | 40 | Size Up | Cast, at something unaware or disordered within four blocks: one blow three times as hard as a full one, or twice on a disordered target, even one with no target. Nobody near who was not already after you notices, and it does not end Vanish. Needs unaware or disordered and uses it up. Rearms on a timer. Costs 25 stamina. |
| Opening | 50 | Quiet Kill | Your blows and shots land harder for each setup on the target: nearly dead 20%, burning 20%, wet 10%, blinded 20%, staggered 30%, pinned 20%, unaware 25%, facing away 25%, marked 10%. Up to 80% together. |
| Coin Flip | 50 | Long Memory | Cast: toss a coin and hit it with a bullet, an arrow or a thrown weapon. A harder coin than what strikes it rebounds the shot to a marked body within 24 blocks, or the nearest one; a softer one is punched through. Cast again while it is up for a second coin, and the shot goes from coin to coin. Uses up a stamped coin and 15 stamina; a coin nothing strikes comes back. Rearms on a landed blow, or 30 s out of a fight. See [Lathe](Lathe.md) for coins. |
| Crack Vial | 60 | Opening | Cast: a potion from your pack smashes on the body at arm's length: a whole dose on that one body, and a small stagger. A water bottle soaks it for ten seconds instead and leaves nothing disordered. Only a real potion leaves it disordered. Costs 15 stamina. |
| Steam Burst | 70 | Crack Vial | Strike a wet body with a hot weapon or gun barrel and the water flashes to steam: everyone within three and a half blocks is scalded by its heat and blinded for three seconds. The weapon cools 80 Tu and the body is dry. Leaves disordered. Rearms on a timer. |
| Flashpoint | 80 | Steam Burst | Cast, at something burning within four blocks: a full blow, and the rest of its fire goes off at once: four damage and one more for each second left, up to twelve. The fire goes out, and everything within three and a half blocks takes half the flash and catches. Needs hot and uses it up. Rearms on a timer. Costs 25 stamina. |
| Execute | 80 | Long Memory | Cast, at something pinned within four blocks: a blow twice as hard as a full one, and death to anything under 30% health. A kill costs no stamina. Bosses only take the blow. Needs pinned and uses it up. Rearms on a timer. Costs 30 stamina. |

| Attribute node | Needs | What it does |
| --- | --- | --- |
| Known Quarry | Size Up | Your blows and shots land 10% harder on anything marked. |
| Long Memory | Exploit | Size Up holds its mark five seconds longer. |
| True Ring | Coin Flip | A coin's rebound finds a body eight blocks further off. |

| Modifier | Socket | Needs | What it does |
| --- | --- | --- | --- |
| Duelist | Flow | Exploit | Your first hit on a fresh target lands half again as hard. Each hit after it on the same one is 10% weaker, down to half. Ten seconds apart makes it fresh again. |
| Cull | Flow | Quiet Kill | While you fight something under half health, casts on a timer rearm twice as fast. They rearm at half speed while it has more. |

## Example chains

- Crouch and cast Uppercut: you rise with the body. Cast Slam in the air to ride it back into the ground. Cast Chase within five seconds of the hit to dash to the body wherever it went.
- Hook drags a body to you and leaves it pinned, so Throw or, with a free hand, Grab can follow, and Execute finishes a pinned body. Hamstring and Bind leave pinned too, as do cobweb, powder snow, berry bushes and honey.
- Barge leaves a body staggered and airborne: Throw or Slam in the air can follow.
- Whirl staggers everything around you, and Throw then works on any of them.
- Vault or Slip Through leaves the creature unaware of you, so Quiet Kill works at once.
- Size Up marks a creature; Exploit then makes your next other hit on it two and a half times as hard.
- Crack Vial with a water bottle soaks a body. A hot weapon on it triggers Steam Burst, which blinds everything nearby and leaves it disordered, so Quiet Kill works on it.
- Flashpoint needs a burning body: fire, lava or a hot weapon sets it up.
- Flurry or Kick staggers a body, which Throw can then pick up.
- Land different kinds of hit (a blade, then a kick, then a shot) and cast Medley to replay them.
- Parry a blow struck by hand, then cast Bind within two seconds to hold the attacker pinned.

## Respeccing

An **Unlearning Token** un-buys every skill and gives the points back. It isn't used up if you hadn't learned anything.

```recipe
feedback:unlearning_token
```

## Skills from gear

A worn curio can **grant** a technique directly, as if you'd learned it. The [Feedbacker](Special_Loot.md#feedbacker) bracer grants its projectile punch and the [Knuckleblaster](Special_Loot.md#knuckleblaster) bracer its heavy punch this way.
