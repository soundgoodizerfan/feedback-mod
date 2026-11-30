# Skills

Combat has a **skill tree**, opened with **K**. A skill never locks something you could otherwise do: it either nudges a figure (a wider [parry](Combat.md#parry) window) or opens a **technique** the body could always attempt badly. Nothing is gated on what you're holding by name.


## Points and pools

There are seven trees, each with its own **pool of points**, earned by doing that tree's thing. Spend points on a node with **Learn** in the skill screen. A node needs the nodes it requires to be learned first. Points and learned nodes **survive death**.

### Earning points

| Pool | You earn it by | Points |
| --- | --- | --- |
| Anchor | landing a [parry](Combat.md#parry), per attacker | 10 |
| Veil | a [roll](Combat.md#roll) that dodged a blow struck by something (fire and other sourceless damage don't count), per attacker | 8 |
| Veil | a blow on an unaware creature (asleep, or with nothing targeted): 4 times the weapon's stealth share, so quiet weapons and bare hands pay up to 4 and a heavy plated gauntlet less | up to 4 |
| Brute | any landed blow with a weapon whose strongest suit is heavy-hitting; a blow of 50 Work or more (about 5 damage) pays it from any weapon | 3 |
| Onslaught | any landed blow with a weapon whose strongest suit is quick; a blow landed within 1.5 seconds of your last blow pays it from any weapon | 3 |
| Observation | any landed blow with a weapon whose strongest suit is precise; a placed hit pays it from any weapon: from 6 blocks or more, at three quarters of your reach or beyond, or on a creature you have read with [Size up](#observation), an unaware creature, or one facing away. A bow hit from 6 blocks or more pays 2 | 3 |
| Proficiency | deliberate acts only: aiding an ally, per ally; handling a fume, radiation or risky-food dose, per kind, paying in proportion to the protection you have against it (an unprotected dose pays nothing); eating a well-cooked meal, per food, paying by its quality (cooked through, not charred, not spoiled). Taking a blow pays nothing | 4 |
| Chaos | a new kind of disorder left on a target: burning, armor worn, weapon stripped, knocked into another body, blinded, tripped, pinned, powder-burned, panicked, bleeding (a claw hit stacked on a bleeding creature). Each kind pays once per target and repeats pay less | 8 |

Every landed blow pays the pool of the weapon's strongest suit (the words on its [Suits line](Tools_and_Weapons.md#the-suits-line): heavy-hitting is Brute, quick is Onslaught, precise is Observation), in either hand, for guns, bows, melee weapons, bare hands and plated gloves alike. The swing can add the other pools as the table lists. Each pool pays once per blow.

**Repeats pay less.** Each award is 60% of the previous one from the same target (or attacker), and one repeat is forgotten every 10 seconds. A dummy stops paying; a fresh enemy pays in full. Aid, hazard and meal payouts stop entirely once about two recent ones for the same ally, hazard or food are unforgotten, so standing in a hazard or repeating one food earns nothing. Both hands share the same record for a target, so striking one dummy with two weapons does not pay twice over.

**A chime and a card.** Each payout plays a soft chime that only you hear, pitched differently for each tree, and raises a small card above your hotbar in the tree's color: the tree's name, the points gained since it appeared, your total, and a bar of how close you are to the cheapest skill in that tree you do not own yet. The card leaves a few seconds after the last payout. The colors: Anchor blue, Brute red, Chaos pink, Observation teal, Onslaught orange, Proficiency yellow, Veil violet. A killing blow that paid also sends one small wisp in that color from the fallen creature to you; only you see it, and the "Skill kill wisp" client setting turns it off at once (Reduce motion also hides it). A payout of zero (a fully diminished repeat) gives nothing.

## Techniques, keys and stamina

Many nodes unlock a **cast**: a technique you slot into one of five **cast slots** (keys default to **Z**, **Y** and **G** for the first three; the radial on **C** also fires them) on the Equip tab of the skill screen, then fire with that key. Nodes that are not casts are **riders** (they change what a blow, parry or roll does) or plain **figures** (a number nudged). Nodes in the skill screen show their own icons.

- **Gun casts kick.** Every cast that fires a gun (Fan, Walking fire, Snap volley, Suppressing fire, Quick draw, Called shot, Point blank, Muzzle flash, Disarm shot, and the free shot from Chamber) kicks your view like a pulled trigger, on top of spending the round and heating the barrel. Mark and fire turns your camera to each mark itself and gives no view kick.
- **Stamina** is the one meter. Each cast spends some (its cost is in its description), and spending it [trains a bigger bar](Combat.md#training-stamina). After about a second without spending it refills, and refilling costs a little hunger.
- **Rearm.** A cast that fires is *spent* until its rearm happens: a timer, a landed blow, a landed parry or staggering something. Each node lists its own; a node with none shares the clock of the node it requires.
- Some nodes sit in an **exclusive group**: you can own only one of them at a time (respec to swap). Some need a physical feature on what you hold (a blade, a hooked edge, a shield, a revolver) and do nothing without it; the skill screen reads "Needs a weapon or armor with" and names it. A **hooked edge** is a bearded axe, a war pick or a barbed blade. A **revolver** is any gun with a cylinder.

## The trees

Each tree is a web grown from one root node; the table lists nodes from the root outward.

### Anchor

Anchor: hold ground. Parries, bracing, taking blows without moving, and what you answer with; the Steady limb carries that into work: footing against a pull, a hand crank under load, a braced soldering hand. Pool `anchor`.

| Node | Cost | Needs | Does |
| --- | --- | --- | --- |
| Wider window | 20 |  | Parry window +2 ticks |
| Quick recovery | 30 | Wider window | Parry recovery -4 ticks (shorter) |
| Settle | 30 | Wider window | Parry recovery -2 ticks (shorter) |
| Keen eye | 35 | Settle | Parry window +1 ticks |
| Tight redirect | 30 | Wider window | A turned projectile flies straighter (-1.5 degrees of spread) |
| Challenge | 40 | Quick recovery | Cast: ring your weapon on your guard; every hostile within ten blocks turns on you. The weapon pays a point of wear for the noise. Costs 15 stamina. |
| Hard stagger | 40 | Tight redirect | Parried attackers stagger +25% longer |
| Roll with it | 50 | Quick recovery | A parry on the last tick takes the blow on the weapon's flat: excess force becomes extra stagger on the attacker instead of weapon wear. Price: the late tick. |
| Brace | 60 | Quick recovery | Cast: plant yourself for four seconds. Knockback cannot move you and you can barely walk, and every blow taken is held by your mass (armor counts) against the attacker's: the held share is not taken, it goes into the attacker as stagger, and the held weapon wears for it. Costs 20 stamina. *(once used, rearms on a timer.)* |
| Plate up | 40 | Brace | Brace holds with your worn armor's toughness as well as its mass: each point adds to what holds a blow. |
| Grit teeth | 50 | Brace | Cast: set your body for four seconds. Every blow lands lighter by a share read off the armor you wear: 15% bare, up to 55% in full plate. You are rooted, three tenths slower, while it lasts. Rearms on the clock. *(once used, rearms on a timer.)* |
| Return fire | 60 | Tight redirect | A weapon or shield parry in its window turns an arrow or a thrown thing back along its way, and any [shield](Combat.md#shields) parries projectiles for you. A bullet is too fast to turn. Price: the parry timing, and the blow wears what turned it. |
| Braced | 40 | Brace | Recoil is momentum. Opens the recoil techniques. |
| Grab | 20 | Brace | Take hold of what is in front of you, bare-handed. The same skill as the Brute Grab node: owning either unlocks it, it is bought once with either tree's points, and the other node shows as owned. Human shield builds on it. |
| Human shield | 60 | Grab | Cast: the body you hold takes every blow aimed at you for as long as you hold it. If it dies, so does the cover. Needs a hold (Grab). Costs 20 stamina. *(once used, rearms on a timer.)* |
| Rebuke | 60 | Hard stagger | Counter-strike reflex. A melee blow that reaches you inside your parry window, one the parry did not catch, is answered at once with a short strike at the one who struck, using your swing. Costs 15 stamina. *(once used, rearms on a timer.)* |
| Shield wall | 70 | Brace | Cast, with a shield or blocking item in hand: for three seconds anything that comes at you inside the cone in front is turned back and staggered once, by its mass and speed. Costs 25 stamina. *(once used, rearms on a timer.)* |
| Bash | 50 | Shield wall | Cast, with a shield: drive it into everything just ahead. The heavier the shield, the harder the blow, the shove and the stagger. The shield pays a point of wear. Costs 20 stamina. |
| Phalanx | 50 | Shield wall | Allies standing behind you within three blocks are covered by Shield wall too. |
| Pavise | 60 | Shield wall | Cast, crouched behind a shield: for four seconds every arrow, bolt and bullet that comes at you from the front is stopped, not turned. The shield wears for the force it stops; you cannot leave the spot. Costs 25 stamina. *(once used, rearms on a timer.)* |
| Riposte | 80 | Hard stagger, Tight redirect | After a successful parry, your next melee hit within 1.5 s (30 ticks) deals 1.5x damage. *(once used, rearms on a landed parry.)* |
| Braced fire | 50 | Braced | Shooting braced (crouched against a block, or in the air against a wall) sheds most of the heat bloom of the spread. Price: it needs terrain. |
| Braced draw | 45 | Braced | An arrow loosed braced against terrain (crouched against a block, or on a wall) leaves exactly down your sight line with no scatter. Price: you have to be braced. |
| Throwback | 50 | Riposte | A parry made with the off hand empty returns the attacker's stagger doubled; the riposte window is your free counter. Price: a free hand, so no shield or dual wield. *(excludes Answer, Slip; respec to swap.)* |
| Answer | 60 | Riposte | The first blow after a clean parry is blocked outright. Price: the guard rearms only when you land a blow, so waiting buys nothing. *(once used, rearms on a landed blow; excludes Throwback, Slip; respec to swap.)* |
| Slip | 60 | Riposte | A parry on the window's very last tick turns into a step-through: the blow whiffs and you end up behind the attacker. Price: the last tick is the narrow one, and a missed slip is normal recovery. *(excludes Throwback, Answer; respec to swap.)* |
| Plant feet | 30 | Settle | Crouched, a tether (a grapple line) pulls you 30% less; worn armor mass adds to the hold. Holding against a pull pays a small trickle of Anchor points. |
| Dig in | 40 | Plant feet | Crouched, a tether pulls you a further 20% less. |
| Lee side | 30 | Plant feet | Crouched with a full block against you, a tether pulls you half as hard and knockback is halved. |
| Immovable | 60 | Lee side | Knockback does not move you: it costs stamina instead, more the lighter you are. With too little stamina to pay it, you are moved as anyone is. |
| Crank beat | 30 | Plant feet | Each click on a hand crank whose network carries a load keeps it turning 8 ticks longer, so a slow cadence holds the beat. Cranking a loaded crank pays a small trickle of Anchor points. |
| Bench stance | 30 | Plant feet | Lift the soldering iron crouched and the tip may stray 0.2 of a pad pitch further before a joint bridges. |
| Advance | 70 | Shield wall | Cast: for three seconds walk forward behind a held guard; everything in front is shoved back by the ratio of your mass to its, and the lighter ones are staggered. Needs a shield-type item. Costs 25 stamina. |
| Reckoning | 70 | Riposte | Cast: the energy of the last blow you parried, within 5 seconds, goes back through your weapon as one strike at what you face, staggering it by twice that. It is scaled by that blow only: the harder it hit you, the harder it lands. Rearms when you stagger something. Costs 30 stamina. *(once used, rearms on staggering something.)* |
| Reprisal | 70 | Riposte | Cast: for five seconds every parry you land is answered at once with a blow at whoever struck. Costs 25 stamina. *(once used, rearms on a timer.)* |

### Veil

Veil: act unseen. Rolls, shadow steps, smoke, wall kicks, weapon stealth (quiet weapons, silent kills, hushed guns) and claws (deeper bleeds on the unaware, wall runs along wood and dirt); the Quiet hand limb shrinks how far your steps and hands are heard by sculk and wardens, and steadies a soldering drag. Pool `veil`.

| Node | Cost | Needs | Does |
| --- | --- | --- | --- |
| Backstab | 40 |  | A blow from a quiet weapon (stealth 50% or more) on a creature that has not noticed you, or has its back turned, lands twice as hard, 2.6 times from a crouch. A worn [collar](Armor.md#fittings) takes its share of the extra. |
| Shadow step | 50 | Backstab | Cast: a fast flanking sidestep of three or four blocks toward the blind side of the nearest thing in front of you, within nine blocks. A real dash on the ground: a wall stops it short, and a blow taken or a bump ends it. Costs 25 stamina. |
| Tumble | 25 | Shadow step | Roll goes 1 block further |
| Ambush | 50 | Shadow step | The first blow within three seconds of a Shadow step staggers its target, by the blow over its mass, tripled, whatever it was facing. The step is the opening. |
| Hush the kill | 50 | Ambush | A blow that kills an unaware creature, from a weapon with half its stealth or more, makes no vibration for sculk to hear. |
| Dull edge | 30 | Hush the kill | A weapon with a soft, dull edge (hardness under 2.5) clanks less: its blows carry a fifth nearer to sculk sensors and wardens. |
| Opening cut | 45 | Ambush | Claws on an unaware or back-turned creature open a bleed twice as deep. |
| Pocket sand | 50 | Shadow step | Cast: throw a fistful of the ground at the eyes of a cone: loose sand blinds six seconds, dirt three, bare stone gives you nothing to throw. Targets lose you and flinch. Reads the block underfoot. Costs 15 stamina. |
| Smoke step | 60 | Shadow step | Cast: the roll kicks up dust or snow from the ground you stand on, a small puff in that ground's own color. For two seconds anything inside it loses you as a target and is blinded, unless it is already at your elbow. Loose ground (sand, dirt, snow) throws more than stone. Costs 25 stamina. |
| Hushed step | 30 | Shadow step | Your footsteps carry a quarter nearer to sculk sensors and wardens. Each listener that would have heard you and does not pays a small trickle of Veil points. |
| Concealed carry | 40 | Hushed step | Creatures notice you from nearer while you hold a weapon that is quiet and light (stealth 60% or more, the Suits: quiet word), in proportion to how quiet it is. A held item above the burn line glows and is seen: no help from it. |
| Muffled boots | 40 | Hushed step | Your footsteps carry a further 20% nearer. |
| Soft hands | 30 | Hushed step | Breaking, placing, opening a container and pressing a button carry 30% nearer to sculk sensors and wardens. |
| Quiet drag | 30 | Soft hands | While soldering, the tip may stray 0.15 of a pad pitch further before a joint bridges. |
| Long roll | 20 | Tumble | Roll goes 1 block further |
| Slip past | 35 | Tumble | Roll invulnerability +2 ticks |
| Snap shot | 40 | Tumble | After a roll that swallowed a blow, your next arrow leaves at full draw however briefly you drew. It fades after three seconds. |
| Grit | 40 | Pocket sand | Rider: Pocket sand blinds two seconds longer, and crushed stone underfoot will do. |
| Thick smoke | 40 | Smoke step | Rider: Smoke step kicks up a bigger cloud that lingers longer, most of all on loose ground. |
| Vanish | 70 | Smoke step | Held cast: true invisibility while you keep still and the light is low. In the world it is an uncanny stealthiness that cannot be told from invisibility in the dark. Moving, light or a blow you land ends it. Costs 5 stamina to start and a little for every second held. |
| Far roll | 25 | Long roll | Roll goes 1 block further |
| Long shadow | 40 | Vanish | Rider: Vanish also holds while you walk crouched. |
| Light foot | 30 | Shadow step | Hands back a quarter of the movement-speed penalty your worn armor carries. Armor that slows you less gives less to return. |
| Running start | 40 | Light foot | A straight sprint builds speed, up to a quarter faster after three seconds. A hard turn or a stop lets it go. In [rowelled spurs](Armor.md#fittings) the start of a sprint also gives a 3 second burst of speed, once every 10 seconds. |
| Fleet | 60 | Running start | Cast: a burst of speed for two and a half seconds with a trail of dust. Sixty percent faster with no armor speed penalty; the more speed your worn armor costs, the less of the gain you keep, down to a fifth of it. Costs 20 stamina. *(once used, rearms on a landed blow.)* |
| Wall kick | 70 | Long roll | Tap jump in the air, facing a wall, within 1.2 s of sprinting or rolling on the ground, to kick off it, up and back. Costs 10 stamina; resets fall distance. *(once used, rearms on a timer.)* |
| Wall rebound | 60 | Wall kick | A wall kick keeps its momentum for one more kick off a second wall before you touch ground. Price: it needs a second wall. |
| Wall run | 70 | Wall kick | Cast: with a wall beside you, run along it for most of a second, the wall taking your weight; look steers, crouch drops you. Reads whether a wall is at your side and your sprint. Costs 20 stamina. |
| Clawhold | 50 | Wall run | With claws on your hands, a wall run lasts twice as long along wood, dirt or leaves, which claws bite into. Stone and glass give them nothing to hold. |

### Brute

Brute: overpower. Weight: the bigger hit, the heavier body, the harder push. Pistol-whipping, grabs and throws, haymakers and uppercuts, maces and spears, stomps. Pool `brute`.

| Node | Cost | Needs | Does |
| --- | --- | --- | --- |
| Grab | 20 |  | Take hold of what is in front of you, bare-handed. A worn glove improves it: a longer hold, and heavier targets. Throw, the grip nodes, Haymaker and Uppercut build on it. The same skill as the Anchor Grab node: owning either unlocks it, it is bought once with either tree's points, and the other node shows as owned. |
| Shove | 50 | Grab | Cast, held: hands on a vehicle body. A body no heavier than you and your armor is held up in front of the camera; a heavier one is shoved or dragged along the ground at your mass times your speed, with an equal push back on you. See [Shove and carry](Vehicles.md#shove-and-carry). Costs stamina for work delivered. |
| Momentum | 40 | Heavy butt | A melee blow lands up to 40% harder at a full sprint for an average body: speed times mass, with armor counting. A heavier body gains more, a light one less, and a standing swing gains nothing. |
| Shoulder charge | 60 | Momentum | Cast: a half-second sprint, shoulder first, on the ground. A body well lighter than you is sent flying along the charge and staggered; one near your weight is staggered where it stands and stops you; one much heavier stops you dead and rocks you. Each body is hit once. Costs 30 stamina. *(once used, rearms on a timer.)* |
| Roll with the kick | 60 | Momentum | Shooting with a loose, giving body: every shot kicks the view and shoves the hand less and spreads less. Reads the gun's own kick and spread. |
| Heavy lift | 40 | Shove | You can carry a body up to 1.5 times your weight before it must be shoved. |
| Deadlift | 70 | Heavy lift | You can carry a body up to 2 times your weight. |
| Pistol whip | 15 | Grab | With the [Bare hands](Combat.md#bare-hands) grip, attacking with a held gun swings it as a bludgeon. Damage and recovery follow the gun's mass. *(once used, rearms on a landed blow.)* |
| Firm grip | 25 | Grab | [Grab](Combat.md#grab) holds 1 second longer |
| Mace quake | 60 | Grab | A blow of 5+ damage, from any weapon or a plated fist, shakes the ground: bodies within 2.5 blocks of the target are knocked back and staggered. |
| Breather | 45 | Mace quake | A kill with a modular weapon in your main hand gives back stamina by the weapon's mass: 10 a Mu, between 10 and 40. A heavy weapon earns a deep breath. |
| Quake leap | 60 | Grab | Cast: vault forward and up, and land hard. The landing shoves everything within reach and staggers it by your mass (armor counts) and how far you fell, over each target's own mass. A heavy armored fighter shakes the ground. Costs 25 stamina. |
| Vault | 60 | Quake leap | Cast: spring off the shoulders of the nearest thing in front and land behind it; it is staggered by your mass pushed off it. Costs 25 stamina. |
| Charged kick | 60 | Quake leap | Cast, held, from the ground: draw the leg back and let go for a harder [kick](Combat.md#charged-kick). Works without the Kick skill. Costs 15 stamina, then 16 a second while held. |
| Heavy butt | 25 | Pistol whip | A pistol-whip shoves the target half again as hard. |
| Point-blank draw | 50 | Heavy butt | A bow or crossbow hit within four blocks staggers the target by the arrow's energy over the target's mass: a hard draw shoves a light body, a heavy one hardly moves. Price: you have to be on top of them. |
| Pin by weight | 55 | Firm grip | Cast: kneel on a staggered or line-held body in front of you. It cannot move and takes more damage for about 2 seconds at equal weight, longer if it is lighter than you; a much heavier body throws you off. It ends when you move off, take a hard blow or cast it again. Costs 20 stamina. *(once used, rearms on a timer.)* |
| Iron grip | 45 | Firm grip | [Grab](Combat.md#grab) holds 2 seconds longer |
| Chamber | 50 | Pistol whip | A pistol-whip heavy enough to stagger the target fires a free shot at it. Needs a loaded gun; one stagger, one shot. *(once used, rearms on a timer.)* |
| Stomp | 50 | Quake leap | Cast: your whole weight on the nearest staggered thing in reach, as damage and a fresh stagger. Nothing standing steady will take it. Rearms on a stagger. Costs 20 stamina. *(once used, rearms on staggering something.)* |
| Dual draw | 60 | Pistol whip | The off-hand gun can pistol-whip too, on its own cooldown. |
| Throw | 60 | Firm grip | Release a staggered body you have pulled in (a grab, or a grapple that reached you) past you along your look; mass decides how far, and whatever stands there does the rest. Price: you are left in reach, recovering. Spent until you stagger something. *(once used, rearms on staggering something.)* |
| Whirl | 60 | Mace quake | Cast: a full turn with the held weapon, striking everything in reach at four-fifths of its damage and staggering it by that damage over its mass. Rearms when you stagger something, so it chains off a parry or a kick. Costs 30 stamina. *(once used, rearms on staggering something.)* |
| Cleave | 70 | Mace quake | Cast: raise a heavy weapon (damage 5 or more) and bring it down; the target takes the blow and a crack runs seven blocks on, staggering by the weapon's damage and fading with distance. Costs 30 stamina. *(once used, rearms on a timer.)* |
| Point blank | 70 | Pistol whip | Cast: fire into a body you hold or one already staggered within reach; the round's whole impulse is stagger and, past ten Work to the point, damage. Costs a round and 25 stamina. *(once used, rearms on a timer.)* |
| Vice | 35 | Iron grip | [Grab](Combat.md#grab) holds 1 second longer |
| Brand | 40 | Heavy butt | A whip with the barrel above the burn line sears the target by the barrel's temperature, and the barrel gives up some heat. The more you fired first, the harder it brands. Price: you shot to get it hot, and a hot barrel burns your own hand. *(excludes Muzzle stagger, Bayonet drill; respec to swap.)* |
| Crush | 40 | Stomp | Rider: Stomp hurts half again as much. |
| Muzzle stagger | 50 | Heavy butt | A point-blank shot just after a whip lands its impulse as stagger on the target, over the target's mass: a heavy bore shoves hard, a small one barely. Price: you have to be on top of them; spent until you land a blow. *(excludes Bayonet drill, Brand; respec to swap.)* |
| Bayonet drill | 60 | Heavy butt | With a bayonet lug fitted the swing is a thrust that rides the gun's own cycle, hitting by the bayonet metal's hardness. Price: the lug is a part you must build and carry. *(excludes Muzzle stagger, Brand; respec to swap.)* |
| Bowling | 60 | Throw | Throw upgrade: the thrown body flies as a ball for 25 ticks; everything it strikes is staggered by its mass (body plus armor), and it takes the knocks too. Heavier bodies stagger harder. Price: the body is hurt by each strike. |
| Haymaker | 60 | Grab | Cast: wind up for half a second, then one punch for nine damage, plus the fist damage of a worn glove plate, that shoves a body back by your mass over its. A miss leaves you staggered. Costs 30 stamina. *(once used, rearms on a timer.)* |
| Uppercut | 70 | Grab | Cast, empty-handed: a quick windup, then one punch for seven damage, plus the fist damage of a worn glove plate, that launches a body about seven blocks up. A miss leaves you staggered for a moment. Costs 25 stamina. *(once used, rearms on a timer.)* |
| Rising Uppercut | 60 | Uppercut | Crouch while casting Uppercut and a landed punch drives you up with the body, the same height. Landing from that height is yours to take. A miss still staggers you. |
| Spear vault | 60 | Whirl | A stab landed while sprinting on the ground vaults you up and forward. 2 s cooldown. |
| Punish | 70 | Chamber | Cast: a heavy blow, over twice the weapon's damage, on the nearest thing in reach that is already staggered; nothing standing steady will take it. Rearms on a stagger. Costs 25 stamina. *(once used, rearms on staggering something.)* |
| Spin | 90 | Chamber, Dual draw | Sneak while pistol-whipping to spin: hits every body within 2 blocks, but recovery is 1.5x longer. |
| Hamstring | 60 | Spear vault | Cast: a low cut at what you face, for seven tenths of the weapon's damage, that cripples its legs: slowed hard for four seconds. A fighter that cannot close or flee is a fighter you choose the range against. Costs 25 stamina. |

### Onslaught

Onslaught: relentless rhythm. Fist and kick chains, dual-wield tempo, running gunfire. Pool `onslaught`.

| Node | Cost | Needs | Does |
| --- | --- | --- | --- |
| Jab | 30 |  | Standing on the ground, an unarmed blow reaches a little further. Price: only standing; it is the start of the chain. A move landing soon after the one before it in the chain hits 30% harder. |
| Kick | 20 | Jab | Cast: drive a [kick](Combat.md#kick) into whatever is in front: a stagger from your mass (armor counts) against the target's. What it launches is hurt by what it hits, and your boots shape the blow. Gear can grant it. Wall smash and Breach kick build on it. |
| Lunge | 50 | Jab | A sprinting unarmed blow staggers half again as hard and guards you for a few ticks. Price: you have to be at a run, and it comes after Jab. A move landing soon after the one before it in the chain hits 30% harder. |
| Passing cut | 60 | Lunge | Cast, with a blade: run through the line ahead and cut everything you pass, once each. The blade takes two points of wear. Costs 25 stamina. *(once used, rearms on a timer.)* |
| Rising tempo | 50 | Jab | Always on: with bare hands or a quick weapon (the tempo of a dagger or faster), each blow you land within a second and a half of the last is fifteen percent harder than the one before, to eight deep. A pause breaks the chain. |
| Sweep | 50 | Jab | A standing unarmed blow also strikes everything across a wide arc in front of you at part damage. Price: standing still, and it comes after Jab. A move landing soon after the one before it in the chain hits 30% harder. |
| Walking fire | 50 | Jab | Cast: three rounds from the held gun, each laid on the next target in front of you, so one press sweeps a room. Every round heats the barrel and spends ammo as usual. Costs 30 stamina. |
| Fan | 50 | Walking fire | Cast, with a revolver: slap the hammer and empty the cylinder where you look, faster than any trigger, with a wide spread, a hard kick and a hot barrel. Costs 20 stamina. |
| Pinning Pummel | 50 | Pummel | Rider on Pummel: a target light enough for you to [grab](Combat.md#grab) is held still for all six blows, frozen in mid-air too. If it is still in the air at the last blow, that blow launches it hard the way you look, downward included; lighter bodies fly farther. Targets too heavy to grab are not pinned. |
| Blade flourish | 60 | Jab | A landed blade hit takes 10 ticks off the roll cooldown (parry and kick wait on it too). |
| Follow-through | 50 | Blade flourish | A kill by hand readies your next swing at once and quickens your feet for 2 seconds. |
| Cadence | 40 | Rising tempo | At the Anvil, every three clean blows in a row raise your tempo one step (a pip lights under the beat), and each blow struck at a step lands eight percent more Work, filling what lighter blows left short. A miss drops the tempo to nothing. Clean streaks also earn Onslaught points, fewer for each repeat of the same shape. |
| Deep cadence | 40 | Cadence | Your tempo climbs two steps higher. |
| Steady cadence | 50 | Deep cadence | A loose blow holds your tempo instead of dropping it, once per run. |
| Running bolt | 30 | Walking fire | An open-bolt gun kept firing has 20% less spread and kick |
| Twin reload | 30 | Walking fire | The extra reload time of a gun in each hand is 50% shorter |
| Practised reload | 30 | Twin reload | Every reload beat takes a fifth less time. |
| Quick draw | 50 | Practised reload | Cast: the first gun in your hotbar comes up and fires on the same tick, and stays in your hand. If it cannot fire (empty, unchambered, cycling, no gun in the hotbar) nothing is spent. The snap shot spreads wider the heavier the gun is against your body mass. Costs 20 stamina. *(once used, rearms on a landed blow.)* |
| Dodge charge | 40 | Practised reload | Rolling through an attack clears the gun's cycle wait, so the next shot is ready at once. Price: the roll has to cross a blow, and it rearms on the clock. *(once used, rearms on a timer.)* |
| Spent-case draw | 40 | Dodge charge | Reloading during a roll takes only as long as the roll has left. Price: the reload still needs the roll to be long enough. |
| Wall force | 70 | Kick | Wall smash's hit against a wall staggers +100% more. It works through Wall smash. |
| Wall smash | 60 | Wall force | A foe your kick drives into a wall adds the weight of the armor they wear to the stagger as they hit it. Price: they have to reach a wall. |
| Feint | 50 | Blade flourish | With a one-handed weapon in each hand, an off-hand strike pressed while your main hand is mid-swing cuts in at once at full strength and the target flinches. Price: spent until you land a blow. *(once used, rearms on a landed blow.)* |
| Breach kick | 60 | Kick | A kick on a target already staggered knocks it down; on a steady one it only shoves. Kick what is already broken. |
| Chop | 60 | Lunge | A falling unarmed blow drives the target down. Price: you have to be falling; it follows a Lunge. A move landing soon after the one before it in the chain hits 30% harder. |
| Dropkick | 60 | Kick | Cast, in the air: dive forward and down; the first creature your body strikes in the dive is staggered and carried in front of you until you land, for up to about 4 seconds. The landing is a kick on it and on whatever else is under you, by your mass (armor counts) over its, and it stays staggered for at least 1 second after. It drops free if it strays about 3 blocks away, if you enter water, fly or ride, or if you take a hit of 4 or more damage. A creature more than twice your mass (armor counts) is not carried; you bounce off it. Costs 25 stamina. |
| Pummel | 60 | Lunge | Cast, empty-handed: six quick blows on whoever you face, the last one a stagger. Costs 30 stamina. |
| Snap volley | 60 | Walking fire | Cast: up to three rounds, four ticks apart, each at the next nearest living thing in the forward cone. The gun's own cycle may refuse a follow-up; each round spends ammo and adds heat. Costs 30 stamina. *(once used, rearms on a timer.)* |
| Frenzy | 70 | Rising tempo | Cast: with bare hands or a quick weapon, swing eighty percent faster for five seconds; afterwards three seconds of swinging a third slower, winded. Costs 30 stamina. *(once used, rearms on a timer.)* |
| Catch breath | 30 | Pummel | Every timer rearm takes 1 seconds less |
| Spring heel | 30 | Dropkick | Every timer rearm takes 0.5 seconds less |
| Draw switch | 40 | Feint | Swapping to a weapon of a different build family gives you the swing back at once instead of restarting the recharge. Price: you carry two kinds of weapon, and it rearms on the clock. *(once used, rearms on a timer.)* |

### Observation

Observation: read a creature, then turn its openings, worn armor, terrain and state into damage and advantage. Also aimed shots, coins and weapon reach. Pool `observation`.

| Node | Cost | Needs | Does |
| --- | --- | --- | --- |
| Called shot | 70 | Size up | Cast: the round is aimed not at where the thing under your crosshair is but at where its motion puts it by the time the round arrives. Needs line of sight, forty blocks at most. Costs a round, its heat and 25 stamina. *(once used, rearms on a timer.)* |
| Called draw | 45 | Called shot | Called shot works with a bow or crossbow: call the creature under your crosshair and the next arrow you loose flies at where it will be when it arrives. |
| Quarry mark | 40 | Called shot | A bow or crossbow hit from 6 blocks or more away wounds the target: it bleeds for as long as the arrow carried energy (a hard draw, seconds; a short one, barely) and leaves drops of blood on the ground only you can see, for half a minute. The bleed counts as your damage, kills included. Price: nothing within six blocks, and a dead target is not marked. |
| Disarm shot | 60 | Quarry mark | Cast: a round aimed at the weapon hand of whoever you face within twenty blocks; if it leaves the muzzle, what they held falls at their feet and they flinch by the round's impulse. Costs a round and 25 stamina. |
| Close work | 30 | Called shot | Blows landing inside half your reach recharge the swing faster. Price: at the tip you get nothing. Excludes Far end. *(excludes Far end; respec to swap.)* |
| Far end | 30 | Called shot | Blows landing out at the tip of your reach hit harder, more the more head-heavy the weapon. Price: up close you get nothing. Excludes Close work. *(excludes Close work; respec to swap.)* |
| Tipping point | 50 | Far end | A blow from a precise weapon (precision 50% or more, the Suits: precise word) that lands at the tip of the reach goes past a quarter of the target's armor and does not knock it back. |
| Coin flip | 60 | Called shot | Cast: toss a coin and shoot it. A harder coin than the round rebounds it to the nearest thing within 24 blocks that has a clear line from the coin, seen or not; a softer one is punched through. Heavy coins slow the round. The coin is a spinning square of metal tinted by its material, thrown in a heavy arc; a shot that strikes it holds there for a blink, about as long as the white flash of a parry, with a ringing note before it goes on to the next coin or target. Any parry sends your coin back up. Price: a stamped coin, 15 stamina, and it rearms when you land a blow, or after 30 s out of a fight. *(once used, rearms on a landed blow.)* |
| Dead eye | 70 | Called shot | Cast: for five seconds, your next shot leaves exact, with no spread, and its round counts as twice as hard against armor. Rearms when you land a blow. Costs 25 stamina. *(once used, rearms on a landed blow.)* |
| Held draw | 40 | Dead eye | Holding a full draw for a second steadies the arrow: it leaves exactly down your look. Holding drains stamina, and past five seconds your hands shake and the steadiness is lost. |
| Far sight | 50 | Dead eye | A hard-drawn arrow flies flat for its first second before it starts to drop, so a long shot needs no lead. Price: only a near-full draw, and it drops after the second. |
| Steady walk | 35 | Dead eye | Walking adds half the spread to a shot that it otherwise would. |
| Patient hand | 30 | Dead eye | Every timer rearm takes 1 seconds less |
| Second mark | 60 | Coin flip | The coin cast may be used twice: a second coin goes up while the first is still in the air, with no rearm of its own. A rebound goes into the other coin first, so you can shoot a coin into a coin and on to a target. Price: a second stamped coin and a second 15 stamina, and the shot has to be fast. *(excludes Round the corner; respec to swap.)* |
| Round the corner | 70 | Coin flip | The rebound looks three times as far for a target. Price: it still needs a clear line from the coin, and it gives up the second press. *(excludes Second mark; respec to swap.)* |
| Mark and fire | 90 | Dead eye | Held cast, with a revolver: hold the key and your sights on things, and each beat marks one more of the rounds chambered, a thing can take several. Let go, fill the cylinder or run dry of stamina, and the hammer lets go: you swing round to each mark in turn and put an exact shot in it, two ticks apart. You walk slowly while laying it and have six seconds. Every round still heats the barrel and spends ammo. Costs 10 stamina, then 4 a second while held. |
| Size up | 40 |  | Cast: read the creature under your crosshair (24 blocks, in sight) for 15 seconds. A bracket locks onto each read creature and follows it, with a timer line under it and a card beside it showing its name, live health, armor as small armor icons, toughness as small gold shields, and a chip for each opening it is giving away: facing away, unaware, burning, wet, staggered, just swung or nearly dead, plus a "Weak to" chip per class when you own Right tool. A bracket pulses once an Exploit is armed on it, and a band across it marks the worn piece a Soft spot will hit. Every exploiting skill here works only on a read creature, with any weapon, unless it says otherwise. Costs 15 stamina. *(once used, rearms on a timer.)* |
| Hardness gap | 50 | Size up | Blows land 3% harder for every point your weapon's edge hardness exceeds the mean hardness of the armor the creature wears, up to 40%. No armor, no bonus. |
| Right tool | 55 | Hardness gap | A blow on a read creature lands 30% harder when its class is one the creature is weak to, and the Size up card names the classes it is weak to. Bone (skeletons) is weak to blunt (hammer, digging head, fist, blast); a bare thin hide (no armor worn, armor 2 or less) to pierce (a stab, arrow, bullet); soft worn cloth or leather to slash (a swung blade, claws); cold dry air (cold biome or frozen, not wet) to fire; wet skin to shock. |
| Soft spot | 60 | Hardness gap | Cast: pick the worn piece under your crosshair (head, chest, legs or feet, by height). Your next blow within 3 seconds ignores 4% of it for every point of its armor and toughness, up to 50%. A bare slot costs nothing. Costs 25 stamina. *(once used, rearms on a strike.)* |
| Thread the gap | 50 | Soft spot | A precise weapon's Soft spot blow also staggers the target, longer the more precise the weapon. |
| Opening | 50 | Size up | A blow lands harder for each opening the creature shows: facing away 25%, unaware or asleep 25%, burning 20%, wet 10%, staggered 30%, up to 80%. |
| Exploit | 70 | Opening | Cast: spend the read on one blow. The next hit within 3 seconds lands 50% harder, plus every opening the creature shows, and the read is used up. Costs 30 stamina. *(once used, rearms on a strike.)* |
| Tell | 45 | Opening | A creature that has just swung is open for about 12 ticks: +30%. |
| Pressure point | 60 | Tell | A blow on a staggered creature, or one that has just swung, staggers it by the ratio of your mass to its own. |
| Culling | 40 | Opening | A creature under 30% health is open: +20%. |
| Edge | 55 | Culling | A drop, lava, fire, a magma block or a cactus 1 to 2 blocks behind the creature: +25% and a shove that way. |
| Quench | 60 | Opening | A hot weapon in your hand, or a hot gun barrel, on a wet creature: up to +40%, more the hotter it is. The hit cools the weapon by 80 Tu. |
| Conductor | 50 | Quench | Shock damage on a read creature that is wet or heavily armored (armor value 10 or more): +50%. |
| Case file | 45 | Size up | Every kill of a creature type adds 1% to your blows against that type, up to 20%, read or not. Kept across deaths. |
| Fine eye | 40 | Case file | Every instrument you carry reads one step finer: its step halves, so a thermometer that read to 25 Tu reads to 12.5. The instrument signs the reading as before. |
| Sharper eye | 60 | Fine eye | A second halving of every carried instrument's step. A reading never goes finer than the exact figure the world holds. |
| Pattern | 40 | Case file | After 10 kills of a type, size up lasts twice as long and shows what the creature hits for. |
| Herd read | 40 | Case file | Size up also reads creatures of the same kind within 6 blocks. |
| Read the draw | 40 | Size up | With a clear line of sight, a small spark flickers over a creature drawing a bow or crossbow, or a mob holding a gun with its eyes on someone, within 48 blocks, while it does. Nothing glows and nothing shows through a wall. It needs no read. |
| Read the room | 45 | Herd read | Size up on a player also shows their gun in words: empty, one round left, barrel hot. |
| Spoor | 50 | Case file | Cast: track by real signs. Footprints creatures set down, and blocks broken or placed, within 16 blocks over the last minute show as scuffs of the ground's own dust, for a minute. Only signs that were left show, and only while you were near enough to note them. Costs 20 stamina. *(once used, rearms on a timer.)* |

### Proficiency

Proficiency: survive. Healing, breath, heat, getting out of trouble. Pool `proficiency`.

| Node | Cost | Needs | Does |
| --- | --- | --- | --- |
| Field dressing | 25 |  | Held cast: stand still and hold the key to bind your wounds. Health comes back while you hold it, and stamina drains 25 a second, so 100 stamina buys about four hearts. Moving, taking damage, full health or an empty bar ends it: it is for between fights. Rearms on the clock. *(once used, rearms on a timer.)* |
| Quarry breath | 45 | Field dressing | Killing at range with a bow or crossbow, 6 blocks or more away, gives stamina back by the arrow's energy. |
| Blood up | 35 | Field dressing | Warm muscles: three hits in a row, each within three seconds of the last, with no damage taken between, raise your stamina regain for eight seconds. It heals nothing. Taking a hit breaks the run. Rearms on the clock. *(once used, rearms on a timer.)* |
| Second breath | 40 | Field dressing | Cast: a deep breath that refills stamina to sixty and pauses its regen, as a rest does. Worn armor presses on the chest: heavy plate breathes to about forty. Costs no stamina; rearms when you land a blow. *(once used, rearms on a landed blow.)* |
| Hot clear | 50 | Field dressing | Sneak-reload with the barrel near cook-off ejects the chambered round unfired. Price: it only helps where cook-off is a danger. |
| Last stand | 60 | Field dressing | Taking a hit that leaves you at 3 hearts or less makes the next roll that swallows a blow a free parry: the attacker is staggered and your riposte opens. Price: it takes a hit to arm, and it rearms only by the clock. *(once used, rearms on a timer.)* |
| Quick hands | 25 | Second breath | Every timer rearm takes 0.75 seconds less |
| Callused hands | 30 | Hot clear | Bare hands take the scald band: anything under 300 Tu can be held or touched unhurt. Burning and searing still hurt; gloves and tongs still do better. |
| Shake off | 40 | Last stand | Cast: a hard full-body shake that throws off what a body can shake: fire, dirt in the eyes, anything sticky on the limbs, a daze, a stun. Poison, wither and the like stay. Refused with nothing to shake. Rearms when you stagger something. *(once used, rearms on staggering something.)* |
| Tend | 30 | Field dressing | Held cast: stand still within two blocks of a hurt ally and hold the key to bind their wounds. They mend as fast as Field dressing mends you, and stamina drains from you, 25 a second. Either of you moving, either taking damage, the ally at full health or an empty bar ends it. *(once used, rearms on a timer.)* |
| Worked hands | 35 | Tend | Every stroke of hand work (hammer, file, drill and saw strokes, and each swing of a hand-crafted item) costs 25% less food. |
| Journeyman hands | 50 | Worked hands | Hand work costs another 25% less food, 50% less in all. |
| Fume ward | 35 | Hot clear | A fume dose (soldering, the reflow oven) gives 30% less poison. |
| Slow dose | 40 | Fume ward | The radiation dose you carry clears half again as fast, so the illness steps (hunger, weakness and mining fatigue, wither) end sooner. |
| Iron stomach | 45 | Fume ward | Eating or biting risky food (live organism, toxin, char) gives 40% less of its Hunger, Poison and Nausea. A bite still tells you which class the food is in. |
| Cut loose | 45 | Break free | Cast: cut an ally within five blocks free of every rope someone else has on them (a grab, a hooked weapon) and break the grab on them, staggering the holder by their mass. Costs 20 stamina. *(once used, rearms on a timer.)* |
| Adrenaline | 40 | Quick hands | Stamina regenerates +100% faster while under 30 |
| Break free | 40 | Shake off | Shake off first throws off any rope someone else has on you (a grab, a hooked weapon) and staggers whoever held it, by their mass. Your own grapple is left alone. |
| Steady lungs | 40 | Quick hands | Every timer rearm takes 2 seconds less |
| Cauterize | 60 | Callused hands | Cast: press a hot piece from either hand to the wound. A piece hot enough to burn heals three hearts, one hot enough to sear heals six, and you take that band's burn and catch fire. The piece comes away 200 Tu cooler. Needs something at least burning hot in hand. *(once used, rearms on a timer.)* |
| Sear shut | 50 | Cauterize | A practised hand at Cauterize: the burn it pays is smaller, the piece loses less heat, and the next one comes sooner. |
| Wind back | 50 | Adrenaline | A parry landed while your stamina is under 30 gives 15 back, without pausing regen. Price: you have to be low and still parry; rearms on the clock. *(once used, rearms on a timer.)* |

### Chaos

Chaos: leave targets with what you did to them, and let it spread; deny ground by pinning a lane or leaving fire on the floor. Worn armor stays worn until repaired, a stripped weapon stays stripped, fire passes to the next body, a shoved body knocks into another. Limbs: breakage (Rend, Axe kick, Rending heel, Pry open, Sunder), potion casts (Crack vial, Fume, Cascade, Tainted wound), fire (Searing strike, Forge slam, Kindle, Scorch), scatter (Slide, Barge, Stampede), claws (Gouge, Tear straps), area denial (Burning ground, Overwatch, Suppressing fire), and carrier rounds from the gun, further down the tree (Muzzle flash, Pin down, Powder burn, Barbed shaft). Pool `chaos`.

| Node | Cost | Needs | Does |
| --- | --- | --- | --- |
| Rend | 60 |  | Cast: a short blow that grinds the target's worn armor. Each piece loses durability by your weapon's hardness against that piece's, and your weapon is worn in turn by the hardest piece struck. Nothing worn, nothing happens. Costs 25 stamina. |
| Gouge | 50 | Rend | A claw hit on a creature already bleeding stacks the bleed, up to three, and leaves it in the disorder of bleeding. The claw also runs half a dose of the pack's potion into the wound, drawn from an opened bottle. |
| Tear straps | 45 | Gouge | Claw hits rake the target's worn armor, wearing each piece, and wear the claws themselves a point a hit (never the last). |
| Axe kick | 60 | Rend | Cast: an overhead heel on the nearest thing in front; a raised guard is broken and its bearer staggered by your mass. Costs 25 stamina. *(once used, rearms on a timer.)* |
| Rending heel | 45 | Axe kick | Rider: Axe kick also wears the target's armor, a heel's hardness against each piece's. |
| Crack vial | 55 | Rend | Cast: a potion bottle from your pack is smashed on the body at arm's length, so a whole dose lands on that one body and none of it spreads, and it staggers a little. The first cast opens the nearest live potion bottle, off hand first, and returns a glass bottle; every potion use in this tree draws down its 250 mB. No live potion, no cast. |
| Fume | 60 | Crack vial | Cast: two bottles' worth of dose burst on the floor ahead of you and hang as a mist that doses whatever stands in it, you included. It denies ground; the price is that you are standing on it. |
| Cascade | 60 | Crack vial | Cast: a potion thrown at the body you face breaks on it, and what runs off lands as a second dose on the nearest other body within a few blocks. Spends two doses of potion. |
| Tainted wound | 45 | Crack vial | Rider: Rend also runs a dose of the pack's potion into the target it opens, so the grind carries a status. Without a potion, Rend is unchanged. |
| Pry open | 60 | Rend | A blow landing on a target whose weapon was just beaten (staggered, or guard up) binds that hand; a raised shield is disabled instead. Softer, more worn steel binds longer. Price: only on an opening, and spent until you parry. The opened hand also takes a dose of the pack's potion, if you carry one. |
| Yank guard | 50 | Pry open | Cast, with a hooked edge: catch the guard ahead, within 4 blocks, and drag it aside. A raised shield is knocked out of use; anyone else holding something is pulled off balance. The weapon takes two points of wear. Costs 20 stamina. |
| Careful hands | 40 | Pry open | Taking a worn tool apart (or swapping or removing a part) returns its wearing part as if a quarter less worn, so more of it comes back. Dismantling a worn tool pays a small trickle of Chaos points, once per kind of tool. |
| Clean strip | 50 | Careful hands | A further quarter off the wear a part holds when a tool is taken apart. |
| Tamped charge | 45 | Careful hands | A demolition charge you light blasts at seven tenths of its power: a tighter radius, as the pack and casing allow. A charge going off pays a small trickle of Chaos points, once per place. |
| Sunder | 70 | Pry open | Cast: a heavy blow into the shield or weapon the target holds. A raised shield is split and disabled; a held weapon is worn, and struck from the hand to lie on the ground if yours is half again as hard. Your weapon is worn by theirs. Rearms when you stagger something. Costs 30 stamina. A bottle from your pack is broken across the body it opens, if you carry one. |
| Searing strike | 60 | Rend | Any held item above the burn line sears what a landed blow hits: a blade fresh from the fire, never keyed on what it is. The item cools. Price: a hot hand burns you, and the heat is spent. |
| Forge slam | 60 | Searing strike | Cast: slam a held item above the burn line into the ground. A ring of searing goes out by its temperature, and the item gives up heat to it, more the more it burns. A forge-fresh blade is a bomb for one swing. Costs 30 stamina. |
| Kindle | 55 | Searing strike | Cast: touch a held item above the burn line to the ground ahead. Every flammable block and living thing within two blocks catches fire, burning longer the hotter the item, and the fire passes to bodies beside them. The item cools by what it lit and scalds your hand. Rearms on a landed blow. Costs 20 stamina. |
| Burning ground | 50 | Kindle | Kindle lays its fire on any floor, not only on what burns, and keeps relighting it for as long as the item's heat lasts. The item cools by every spot lit. |
| Scorch | 45 | Kindle | Rider: Kindle and Searing strike leave their targets burning twice as long. |
| Steady barrage | 30 | Scorch | Every timer rearm takes 1.5 seconds less |
| Slide | 50 | Rend | Cast: from a sprint, skid low along the ground; every body in the way is tripped once, staggered by your mass (armor counts). Costs 15 stamina. |
| Barge | 55 | Slide | Cast: a shoulder into the body ahead. It is staggered by your mass (armor counts) and sent along your line, faster the more you outweigh it; whatever it meets is staggered by its own mass at that speed. A body too heavy to move is not shoved. Costs 25 stamina. |
| Stampede | 55 | Barge | Cast: a roar that sends every burning creature within nine blocks bolting away from you at a gallop, carrying their fire into whatever they pass. Rearms when you stagger something. Costs 20 stamina. |
| Muzzle flash | 60 | Barge | Cast: fire the gun as a blast. The round's baked impulse is the stagger of everything in the cone in front, and the flash blinds it. A heavy bore staggers a lot, a light one barely. Costs 30 stamina. |
| Dazzle | 40 | Muzzle flash | Rider: Muzzle flash blinds for six seconds, and the flash lights a mist of potion from your pack where the blast ends. |
| Concussive | 50 | Muzzle flash | Rider: Muzzle flash staggers half again as hard, and the blast drives a dose of the pack's potion into every body it staggers. |
| Pin down | 60 | Muzzle flash | Always on, with a gun: any round you fire that passes close to a living thing slows it hard for two seconds, hit or not. The crack of a near miss is what pins them; area denial from a gun that is not trying to hit. |
| Overwatch | 60 | Pin down | Cast: hold a loaded gun on a lane for five seconds. Every living thing that crosses the aim cone within twenty blocks is pinned as by Pin down, with no shot fired. Each one caught costs 6 stamina; the watch ends if you move off the spot or put the gun away. Costs 25 stamina. *(once used, rearms on a timer.)* |
| Suppressing fire | 65 | Overwatch | Held cast: hold the key and the gun fires a round every few ticks, each laid to one side or the other of your aim and sweeping back and forth across a cone that follows where you look, never on a target. Pin down slows whatever a round passes close to. Every round spends ammo and heats the barrel. Ends on an empty gun, an empty bar or letting go. Costs 20 stamina, then 6 a second while held. *(once used, rearms on a timer.)* |
| Powder burn | 50 | Muzzle flash | A close shot sets the target alight for four seconds. Price: you have to get close, and water or fire resistance puts it out. |
| Barbed shaft | 45 | Powder burn | A close bow or crossbow hit pins the target in place, slowing it hard until it breaks free after five seconds or you strike it. Price: you have to get close. |

## Respeccing

An **Unlearning Token** (paper, an ink sac and an iron nugget, shapeless) un-buys every node and gives the points back. It isn't used up if you hadn't learned anything.

## Skills from gear

A worn curio can **grant** a technique directly, as if you'd bought it. The [Feedbacker](Special_Loot.md#feedbacker) grants its projectile punch and the [Knuckleblaster](Special_Loot.md#knuckleblaster) its heavy punch this way.

## Datapacks

Trees are datapack files (`data/<namespace>/skill_tree/*.json`): a tree name and a list of nodes, each with an id, a cost, the nodes it requires and either a `figure` and `amount` or an `unlock` id; optional `rearm`, `exclusive`, `branch` and `needs_feature`. A pack can add a tree.

## Commands

`/feedback skill grant <tree> <points>` (operators) gives points to test with. `/feedback skill unlock <tree|all>` (operators) owns every node of one tree, or of every tree with `all`, free of cost and without spending points; of nodes sharing an exclusive choice only the first is taken. Trees: `anchor`, `veil`, `brute`, `onslaught`, `observation`, `proficiency`, `chaos`.
