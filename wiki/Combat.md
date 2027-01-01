# Combat

How melee fighting works: swings, parries, casts, rolls, kicks, grabs and stances. A weapon's reach, mass and balance (see [Tools and Weapons](Tools_and_Weapons.md)) decide its swept hit, its parry and how hard it staggers. A mob's weight comes from its size.

## Keys

All of these can be rebound under the *Feedback* category in Controls.

| Key | Action |
| --- | --- |
| **G** | [Parry](#parry) |
| **Left Alt** | [Roll](#roll) |
| **Z**, **Y**, **`` ` ``** (grave accent) | [Cast slots](#casts-and-stamina) 1, 2 and 3. Slots 4 and 5 are unbound until you set them. |
| **C** | Cast radial: tap to cast the selected technique, hold to choose another |
| **B**, hold | [Stance wheel](#stance-wheel) |
| **.** (period) | Push to talk on a [Radio Set](Radio_Set.md), while one is held |
| **K** | [Combat skills](Skills.md) |
| **O**, hold | [Shove or carry a vehicle](Vehicles.md#shove-and-carry) |
| *(unbound)* | Off-hand attack |

[Kick](#kick) and [grab](#grab) are skills you slot into a cast slot like any other technique. A jump tap against a wall does the [wall kick](#wall-kick).

## Swung weapons hit what they sweep

A blade, [hammer](Hammer.md) or [staff](Staff.md#striking) swing covers a volume in front of you, as long as the weapon's reach. Its half-width is **0.2 blocks plus 0.6 times the weapon's balance** (a spear is a thin deep box, a maul a wide one). A staff's half-width is **0.8 blocks**. **Everything in it is hit**, nearest first and up to **6 targets**, not only the thing under the crosshair, and a swing at empty air still hits something that was standing in the volume. A block between you and the target stops it.

Each extra target takes the weapon's damage scaled by the swing's charge, as vanilla does. Extra targets take no critical hit. Traits and [material perks](Material_Perks.md) apply to each target hit, and every target knocks back a little. The weapon wears once per target landed. [Allies](#allies) in the volume are passed over.

## Allies

Your allies are:

- a player on your scoreboard team;
- with [FTB Teams](Mod_FTB_Teams.md), a player in your party or one your party lists as an ally;
- your tamed animals and your allies' tamed animals.

Two players on different scoreboard teams are not allies, even in one FTB Teams party, so friends who take different teams can fight each other.

These pass over allies:

- weapon swings that [sweep](#swung-weapons-hit-what-they-sweep), [off-hand strikes](#off-hand-weapons) and gun swings;
- area [casts](#casts-and-stamina) ([jewel casts](Accessories.md#ring-and-bangle-casts) included), [Ground Shock](Skills.md#afflict), blade charges, hammer smashes and the Overhead and Line cut weapon traits;
- [landing on a creature](#how-a-hit-feels);
- the ramming of a [Shield Surf](#shield-surf);
- [coin](Skills.md#finisher) rebounds and the [electric gun](Electric_Gun.md)'s arc fork;
- [Exosuit](Exosuit.md#switches-and-casts) pulses, scans and landing rebound;
- the spread of the [Contagion](Material_Perks.md) perk;
- the star a [Starcaller](Mod_Botania.md) blade calls from a swing at a block;
- [Seeking](Mod_Twilight_Forest.md) arrows.

Some [Rally](Skills.md#rally) casts help the one you look at. On Your Feet, Share Dose and Step In work on allies, villagers and unowned golems; Fastball works on allies.

A main-hand blow aimed straight at an ally lands as it does in vanilla. [Kicks](#kick) and explosions still strike allies.

Without FTB Teams, any player can make a team:

| Command | What it does |
| --- | --- |
| `/ally invite <player>` | Asks a player who is on no team to be your ally. |
| `/ally accept` | Joins the player who asked, within a minute of the invitation. |
| `/ally leave` | Leaves your allies. A team left with one player is disbanded. |

The team is an ordinary scoreboard team. A player on a team made with `/team` cannot use these commands to join or invite.

## Parry

Press **G** to open a short window in which a blow aimed at you is turned aside.

**What can parry:** a blade, hammer or [staff](Staff.md#parrying) that isn't broken, in the main hand or else the off hand. A **buckler** parries too (see [Shields](#shields)). A bow, a digging tool, a gun or any other shield does not parry a blow; with the [Return Fire](Skills.md#parry) skill any shield parries projectiles. With a [Sprung Plate](Bracer_Fittings.md#sprung-plate) bracer worn you can parry bare-handed, and so can a bare hand in a [fighting glove](Accessories.md#glove) (melee blows only). The plate has its own window and recovery, and punches any projectile back. Spells (damage of the magic kind) are parried by the [deflector bracer shell](Accessories.md#deflector-shell) worn with nothing parrying in hand; a weapon parry turns only the solid spell projectiles that a mod marks parryable.

A [tapered blade](Tools_and_Weapons.md#blade-shapes) bends past a parry or a raised shield, and part of its blow lands.

**Window and recovery come from the weapon's heft** (its mass, lengthened by its reach):

| Weapon | Window | Recovery |
| --- | --- | --- |
| Dagger (lightest) | about 3 ticks | about 10 ticks |
| Greatsword (heaviest) | about 7 ticks | about 35 ticks |

Heavier and longer weapons have a wider window and a longer recovery. The window is extended by up to 2 ticks to cover latency. The window only covers a **frontal cone**: 35° either side of your look for a pointlike weapon, up to 90° for a head-heavy one.

**When it lands**, the blow is canceled before any trait or perk sees it, and the attacker is **staggered**: held back and slowed to 40% for a time set by the impact of their blow against *their own mass*: 16 ticks for every Work of impact per Mu of their mass, kept between 0.2 and 2 seconds. A blow with no figure of its own counts 10 Work per point of damage. A heavy mob stumbles less than a light one. A staggered creeper has its fuse put out at once and cannot light another until the stagger ends. A parried arrow or other projectile is stopped, and with [Return Fire](Skills.md#parry) it is turned back at 1.5× its speed.

A successful parry shows a ring in front of the parrier and a burst of shards, with a guard clang: steel and gold for a blow or projectile, pale blue for a turned spell. This covers weapons, shields, a [staff and its guard](Staff.md#parrying), a [fighting glove](Accessories.md#glove) and the [deflector bracer shell](Accessories.md#deflector-shell). A projectile punched back by a [Sprung Plate](Bracer_Fittings.md#sprung-plate) has its own effect and sound.

**What it costs:** a clean parry takes **1 point** of wear on your weapon. If the blow was heavier than the weapon's joint is built for (60 Work per Mu of its own mass) it takes 4 more for every whole multiple it was over. A parry that misses leaves you in recovery, open. If you press at a bad moment (still recovering, or on the roll's cooldown) you get a small click and nothing happens.

**Parry bonuses**

- **Riposte** (a [Parry skill](Skills.md#parry)): after a weapon parry, your next melee hit within 1.5 seconds does half again as much damage. This adds to other skill bonuses.
- **Pass Along** and **Stare Down** ([Parry skills](Skills.md#parry)): a parried blow goes on into the body you look at, and the others around you hesitate.
- A worn [bracer](Accessories.md#bracer) widens the window by up to 2 ticks.

A bar under the crosshair shows the window and the recovery.

### Shields

- **Buckler:** parries a melee blow whole on **G** (a 4-tick window), throws the attacker back and costs 1 wear. It guards a narrow arc.
- **Kite shield:** arrows and thrown things that meet the raised face at a slant skid off it and fly on into whatever is that way.
- **Tower shield:** guards every angle while raised. A rectangular face over 75 cm can also be [planted](Tools_and_Weapons.md#other-tools-other-shapes) as cover.

A shield's face sets which it is: a small face is a buckler, a large rectangular one a tower shield, a kite-shaped one a kite shield (see [Names](Tools_and_Weapons.md#names)). Faces come round, kite, heater and rectangular. The held shield is drawn to its shape: the face outline, a rim round it, the boss and the strap, each in its own material.

A shield also opens [casts](Skills.md#casts-opened-by-gear): [Discus](Skills.md#discus) throws it, one faced in bright metal can [Sun Flash](Skills.md#sun-flash), and [Springboard](Skills.md#springboard), [Bank Shot](Skills.md#bank-shot) and [Fan](Skills.md#fan) work with one too.

### Shield Surf

A fighter who has [Slide](Skills.md#dodge) can ride a shield held in either hand. It is a [cast opened by gear](Skills.md#casts-opened-by-gear): slot it, hold its key and slide. The slide costs its usual 10 stamina, and from then on holding the key keeps you on the shield.

| Control | What it does |
| --- | --- |
| Look | Steers, only slightly while in the air |
| Jump | Hops |
| Let go of the cast key | Steps off with the speed you have |

**Speed.** A slicker shield face and slicker ground carry you farther. Ice is fastest, then snow, sand, grass and stone. Downhill gains speed and uphill loses it. You ride up a step of one block.

**Wear.** Hard ground throws sparks and wears the face about 1 point every 8 blocks, sooner on ground harder than the face. Ice does not wear it, nor do sand, snow, gravel, concrete powder, soul sand or the blocks [harmless to your foot](#boots-and-your-foot).

**Ramming.** At speed, each body in your path is hurt, can be staggered and is knocked aside, harder the faster and heavier you are. Each costs you speed by its weight. Something over three times your mass (armor counts), such as an iron golem, stops you dead, as does someone [Unmoved](Skills.md#tank). A player with [Catch](Skills.md#tank) can catch you. The [Snowplow](Skills.md#snowplow) cast carries bodies in front of you.

**Grind.** With a metal rim on the shield, the [Grind](Skills.md#casts-opened-by-gear) cast opens for a fighter who knows Shield Surf. Hold its key in the air or at a run to drop onto a fence, wall, rail, bars or chain and ride along it. Look to pick a turn and jump to leave with your speed. Speed fades on the level and grows going down. Whoever you hit is knocked aside.

While riding you cannot parry or raise a guard, and the hand holding the ridden shield does not strike. The ride also ends at a wall, in water or lava, when you are staggered, when you roll, when you slow to a crawl or when the shield breaks.

## Casts and stamina

Many [skills](Skills.md#casts-keys-and-stamina) are **casts**: techniques you slot into one of five cast slots on the [skill screen](Skills.md#the-skill-screen) and fire with that slot's key, or with the radial (**C**: tap to fire the selected one, hold to pick). Held casts end when you let go of the key. While the radial is open you can still walk, jump, sneak, sprint and switch hotbar slots with the number keys; the camera stays still and the mouse picks the cast.

The radial opens with its five wedges arriving one after another, clockwise, each with a small bounce. A wedge that holds a technique plays a sound for the [style](Skills.md) that teaches it as it lands: a chain for Tank, a stone thud for Heavy, a warped zap for Finisher and Afflict, a sonar ping for Parry, a blade whoosh for Pressure, a chime for Rally, a breath for Dodge. Each such wedge also carries a looping picture in the style's color: rings closing inward (Tank), cracks from the rim (Heavy), jittering shards (Finisher and Afflict), a sweep line with a reticle (Parry), rising embers and slash streaks (Pressure), turning cogs and sparks (Rally), drifting smoke (Dodge). The picture is stronger on the selected and the hovered wedge. With reduce motion on, the wedges appear at once without the bounce or the pictures; the sounds still play.

A cast needs the skill, to be rearmed (each lists its own rearm: a timer, a landed blow, a stagger, a parry) and enough **stamina** (the [Blood Price](Skills.md#rally) modifier pays a shortfall in health). Some casts need a [fight state](Skills.md#fight-states) on the body they hit.

The stamina bar starts at **100** and [grows with training](#training-stamina). A second and a quarter after you last spent any, it refills at about **12 a second** on a bar of 100. A bigger bar refills faster, about 19 a second at 250, but still takes longer to fill from empty: about 8 seconds at 100 and about 13 at 250, once the pause is over. Refilling costs hunger: every 100 stamina refilled is about three quarters of a hunger point, so a faster refill drains hunger faster. A kick spends 10, and most casts 15 to 30.

### Cast HUD

The cast HUD shows your stamina bar and your filled cast slots. It has four layouts:

| Layout | What it shows |
| --- | --- |
| Hero (default) | Large leaning panes of frosted glass in the bottom right corner, with your stamina over them |
| Card | A frosted glass list in the top right corner: a row for each cast with its symbol, name and key, and your stamina at the foot |
| Bar | Small upright glass panes above the hotbar, with the stamina bar on top and your stamina number to its left |
| Strip | Bare symbols in their style's color in the top right corner, with their keys and a thin stamina bar under them |

The button at the top right of the skill screen's [Equip tab](Skills.md#equip-tab), **Cast HUD**, takes the next layout with each click. **castLayout** in `feedback-client.toml` sets it too. Card and Strip sit below the status effect icons. A gun's ammo card, message cards and the stored charge and experience gauges sit above the Hero layout, whose panes are smaller on a small window or a large GUI scale.

The stamina bar has one segment for each 10 stamina (20 if your maximum is over 200) and turns red below a quarter. Hero and Card show your stamina as a large number with the maximum small beside it.

On the Hero and Bar panes, each symbol is white over a strip of its style's color. Jewel and suit casts have no style, so their color is white. In every layout, a jewel cast with no icon shows its first letter. A cast shows its state:

- **On a timer:** dimmed, with the seconds left. On the Hero and Bar panes, light climbs the pane as the timer runs.
- **Waiting on something else:** dimmed, and it names what: land a hit, parry, stagger or wrong gear.
- **Not enough stamina:** dimmed. Card turns the cost and the row's edge red; Hero and Bar turn the bottom strip red.
- **Picked in the cast radial:** its key is gold.

Card shows a cast's stamina cost under its name, except while the cast is waiting.

**castIdleOpacity** in `feedback-client.toml` (1 never fades, 0 hides) is how visible the HUD stays when you have not struck, been struck, cast or spent stamina for **castFadeDelay** seconds.

### Cast feedback

A cast press that does nothing makes a click, and the reason flashes: the stamina bar when you are too tired, otherwise the cast's slot on the HUD. A cast coming off its wait ticks and its slot flashes white. A landing cast has impact: a camera kick, a flash and a sound. Reduce motion calms the camera effects, removes Execute's screen dim and holds Frenzy's red edge still.

Ten casts have their own look and sound:

- **Slam:** cracks run along the ground and blocks hop.
- **Unmoved:** your feet sink into cracked ground and a ring of dust stays while it lasts. A blow against you rings like an anvil.
- **Shield Wall:** a tall see-through shield stands in front of you for as long as the cast holds.
- **Execute:** the screen dims for a blink, one long red cut crosses it, then a low bell sounds.
- **Quiet Kill:** a thin dark line and almost no sound, with one heartbeat only you hear.
- **Frenzy:** a red screen edge and heat off your hands. A heartbeat only you hear speeds up as the time runs out.
- **Shadow Step:** a dark copy stays where you left. It is only a picture and does not distract mobs.
- **Reckoning:** the parried blow glows on your weapon while it is held, brighter for a harder blow. The glow goes dark when Reckoning or Discharge spends it.
- **Medley:** each blow is colored by its kind, with the notes climbing.
- **Whirl:** one ribbon circles you.

### Training stamina

Spending stamina on anything (casts, held casts, kicks) trains the bar. Each point of size it gains takes more spending than the one before, up to a ceiling of **250**. Only the stamina you actually pay counts, so a discounted cost trains by the discounted amount. The action bar reads "Your stamina has grown to" and the size each time it grows. The growth is permanent and survives death. The stamina level itself, the held stance and gun strain start fresh after death or logging out.

## Sticky, springy and hot gear

Some casts act through the piece of gear that does the touching, and take on what that piece is: sticky, springy or hot.

| Casts | What touches |
| --- | --- |
| [Grab](#grab), [Throw](Skills.md#heavy), [Catch](Skills.md#tank) | the worn glove or [Exo Gloves](Exosuit.md#exo-gloves) |
| [Kick](#kick), [Wall Kick](#wall-kick) | the boots |
| [Slam](Skills.md#afflict), [Hook](Skills.md#tank) | the weapon |
| [Brace](Skills.md#tank) | the shield, or the weapon with no shield |
| [Barge](Skills.md#tank) | the shield, or the chestplate with no shield |

### Sticky and springy materials

| Materials | Nature |
| --- | --- |
| Slime, natural rubber, synthetic rubber | sticky and springy |
| Honey, magma cream, collagen, coated cloth, mud, red mud | sticky |

A piece has a material's nature when its striking or covering part is made of it: a tool's head, a glove's body, a boot's plate, an exo frame or a shield's face.

You can also smear a material on a [hafted tool](Hafted_Tool.md), glove, Exo Gloves, boots, exo boots or shield. Hold the gear in one hand and the material (a honey bottle or slime ball, say) in the other, then sneak and use. One item is used up, and a honey bottle leaves its glass bottle. A smear takes the place of the gear's own material for these casts and lasts **12 uses**; the tooltip shows the material and the uses left. A use is spent when a cast sticks or bounces something. Smearing again replaces the smear. A smear and a [potion soak](Thrown_and_Imbued_Potions.md#imbuing) replace each other. Using the gear on a water source washes the smear off.

Every springy material is also sticky. For a thrown body, a caught body and a kick, a piece of both natures sticks to what moves slower than about **20 blocks a second** and throws back what is that fast or faster. Brace and Wall Kick are springy at any speed.

### What sticky gear does

- **Grab** holds a creature 2 seconds longer, and it takes a hit of 8 or more damage to break the hold. Letting go or [throwing](Skills.md#heavy) happens half a second after you ask.
- Grabbing something too heavy to hold sticks your hand to it, and it drags you along for a second.
- A **thrown** body hangs on the wall it hits for 3 seconds, staggered and pinned. A player hangs for 1 second and cannot be stuck again for 5 seconds.
- A **kick** pulls the body back in front of your foot and staggers it for at least half a second. A body 1.5 times your mass or more is kicked as usual.
- **Hook** pins a creature twice as long, and leaves you recovering for half a second.

Sticky gear does not stick to [allies](#allies). Hook's longer pin does not apply to players.

### What springy gear does

- A fast **thrown** body bounces off walls, up to 3 times, and a slower one hangs there. Each bounce does half damage, and so does every hit a [bowled](Skills.md#heavy) body from springy gloves makes on a creature.
- **Catch** sends a fast body back the way it came, where it does half a thrown body's damage. A slower one is caught and held.
- **Brace** throws whoever strikes you by hand back off you, harder the faster they came and less the heavier they are. It staggers them half as much.
- **Wall Kick** gives one more kick off a wall you face before you land, without sprinting again.

### What hot gear does

A piece at 100 Tu or more burns by its [temperature band](Hazards.md#holding-a-hot-piece). Each burn takes heat out of the piece. Allies are not burned.

- **Slam:** the crack of a [heavy weapon](Skills.md#heavy-and-light-weapons) struck from the ground burns whoever stands on it, once a second. Slam from the air opens no crack.
- **Grab:** hot gloves burn the held body once a second.
- **Throw:** hot gloves burn the body once. At 300 Tu or more it is set alight, and it lights what it strikes.
- **Barge:** a hot shield or chestplate burns the body it meets, unless you are ramming with a held one.

Hot gear can burn you too: see [hot gloves](Hazards.md#gloves) and [hot tool heads](Hazards.md#holding-a-hot-piece).

## Roll

Press **Left Alt** to roll in the direction you are moving (forward if you aren't).

- The whole 8-tick roll is **invulnerable**: it cancels all damage, fire and other ticking damage included, except the void and `/kill`.
- It slides about **3 blocks** on flat ground.
- For the roll and its recovery your body is low: the hitbox drops to crawl height (0.6 blocks) at the same width, and the camera drops with it. You roll under a one-block gap, and shots aimed at your head pass over. When the recovery ends you stand again if there is headroom, and stay low until there is.
- Afterwards you're open for **12 ticks** of recovery, then there is a **30 tick cooldown** before you can roll, kick *or* parry again.

A [waist belt](Accessories.md#waist-belt) lengthens the roll and shortens recovery. Dodging a real blow counts toward a [style level](Skills.md#levels). With [Friendly Fire](Skills.md#dodge), a melee blow or shot you dodge goes on into whoever is behind you.

The [Slide](Skills.md#dodge) skill adds a low slide, started by crouching out of a sprint.

### Wall Kick

A skill of the [Dodge style](Skills.md#dodge). Sprint on the ground or roll, then jump; tap jump again in the air while facing a wall, within **1.2 seconds** of the sprint or roll, and you kick up and away from it. It costs some hunger and uses up the momentum, so you have to touch down and sprint again before the next, and it resets your fall ([springy boots](#what-springy-gear-does) give one kick more). With the wall beside you instead, the same tap runs you along it for most of a second.

## Kick

A skill ([Pressure style](Skills.md#pressure)) you slot into a cast slot. It kicks whatever is in front of you, low (about waist height, so under a raised shield's face), within 1.6 blocks. A block in front of a creature takes the kick. You can't kick while holding someone.

- A bare kick does **2 damage**. A hard [boot](#boots-and-your-foot) adds more, and [spurs](Armor.md#fittings) make a kick draw blood.
- It **shoves** by the kick's impact against the target's mass, and **staggers** a free target only if the stagger comes to at least half a second. A very heavy target, such as an iron golem under a plain kick, is only shoved. The kick carries 1 Work for every Mu of your own mass (armor counts, so a heavy fighter kicks harder) and 6 for every Mu of your boots, plus 20 for the foot.
- A target with a **raised shield loses its guard**: the shield goes on cooldown (1 to 5 seconds, longer the lighter the target) and the target staggers at least half a second.
- A kick costs 10 stamina and shares the 30 tick cooldown with the roll and the parry. The kick is a front push kick lasting about half a second: the leg snaps out level ahead, the torso leans back and the arms counterbalance, mirrored for a left-handed player. In first person your own leg swings up into view, with the leggings and boots you wear on it, and your held items stay on screen.
- [Sticky boots](#what-sticky-gear-does) pull the body back to you.
- A ring of dust bursts from the point of contact, bigger and faster the harder the hit. A struck block throws chips of itself into it.

### Launched bodies

A kicked, thrown or batted ([Home Run](Skills.md#heavy)) creature takes further damage when it **hits a wall or another creature**, more the heavier it is and the faster it is going at that moment. A wall counts half again as hard, and the armor the creature wears adds to its stagger. Worn armor makes a thrown or batted creature fly less far, and adds to the damage it takes from a wall. With [Through It](Skills.md#heavy), it can break through soft blocks. A hit that is large for its mass also staggers it. For a thrown or batted body, and any body it knocks on, these impacts do much less damage than a kicked body's at the same speed, and stagger just as hard. A body that comes to rest without hitting either takes no impact damage, and landing is ordinary fall damage. [Sticky and springy gloves](#sticky-springy-and-hot-gear) change what a wall does to a thrown body.

Two creatures that collide share the blow, and the one struck is sent on, so it can strike another in turn. Its drops and experience count as yours.

An ally thrown with [Fastball](Skills.md#rally) takes no damage from the flight or the fall, and what they strike takes the whole impact. The bodies they knock on pass through your allies.

A launched body (kicked, thrown or batted) leaves a trail of dust, and kicks up the ground it skids over. One launched hard tumbles end over end in flight. The tumble is visual only.

### Recoil

Kicking a **block** within reach throws you back. So does kicking a creature at least **1.5 times your mass** (armor counts on both sides), harder the heavier it is. Recoil works in the air too. Fall damage still applies.

### Boots and your foot

- **Weight** adds to the kick's Work, so heavier boots hit harder.
- **Hardness**, from the material of the boot's plate, adds damage. A heavier hard boot adds more.
- **Hurting your foot:** striking something harder than your boot hurts you, more the harder it is and the bigger the kick. A bare foot counts as very soft. What you strike is the block, or the creature's raised shield or its chest and leg armor. Iron golems and shulkers are hard bodies. A creature with none of these is harmless to your foot.
- **Soft blocks are harmless to your foot:** wool, carpet, leaves, beds, dirt, sand, snow, hay bales, slime blocks, honey blocks and sponges.
- **Wear:** a kick against something at least half as hard as your boot wears it by 1 point, and against something harder than the boot by 2. A broken boot protects no better than a bare foot and keeps its weight.

## Grab

A skill ([Tank style](Skills.md#tank)) you slot into a cast slot: pressing it takes hold of something within 2 blocks, pressing it again lets go. It costs no stamina. A glove in the Curios *hands* slot ([leather gloves](Hazards.md#gloves) will do) improves the grab.

A grab is a **short rope** (1.5 blocks). The held thing is pinned close, can't parry or roll, and **takes 25% more damage**. The hold ends when:

- you press it again,
- the hold runs out: **3 seconds**, plus 2 more with a glove (a player is held for 1 second whatever the glove),
- it gets more than 3 blocks away (you rolled, or one of you was flung),
- you take a single hit of 4 or more damage,
- either of you dies or leaves.

**A thing more than twice your weight cannot be held**: it yanks you toward it instead. A glove raises that to three times. A body let go of cannot be grabbed again for 5 seconds, and someone [Unmoved](Skills.md#tank) cannot be grabbed. [Sticky and hot gloves](#sticky-springy-and-hot-gear) change the hold.

With the [Catch](Skills.md#tank) skill, crouching in the path of a charging or thrown body puts it in your grip.

Throw is a [Heavy](Skills.md#heavy) cast that hurls a body in reach that is held, staggered or airborne, along your look, farther the lighter it is against you, and leaves it airborne. Looking up lobs it high, up to about the height of an Uppercut; level or downward aim gives a small hop. A thrown body hurts itself and what it hits, less than a kicked one does ([Launched bodies](#launched-bodies)). It leaves you recovering for 14 ticks. With *Bowling* the thrown body flies as a ball: creatures it strikes are staggered by its mass, a wall hurts it, and a high lob counts as a ball when it lands. *Human Shield* is a [Tank](Skills.md#tank) skill that needs a hold.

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

The style ring lists only the styles the weapon in your hand offers, plus Auto. Every whole [hafted tool](Hafted_Tool.md) also offers **Throw**: with it chosen, hold use and release to [throw](Tools_and_Weapons.md#throw) the weapon, and the attack key strikes with the best melee style. A style the next weapon does not offer falls back to Auto for that weapon, the off hand included. Forcing a style the build fits poorly costs damage, down to half; Auto never costs. Mobs and guards always use Auto.

The heads decide the styles; each is described under [Strike styles](Tools_and_Weapons.md#strike-styles). Each style has its own swing animation: chop is an overhead vertical swing in two hands, sweep a low swipe or a spin.

## Off-hand weapons

You can **dual wield**. Right-click with a blade, hammer or hard-hitting digging head (damage 3 or more) in the off hand and the click is free (a chest still opens, a shield still blocks) and the off hand swings, by its *own* damage, speed and reach, with its own cooldown, its own traits and perks, and its own wear. An off-hand chop knocks a blocking player's shield down and an off-hand hook pulls the target toward you. While the main-hand weapon's style is [Throw](Tools_and_Weapons.md#throw), right-click throws it and the off hand does not swing on the click. There is also an **Off-hand attack** key, unbound by default. The off-hand swing hits one target along your look, and its blow wears the off-hand weapon. [Guns](Guns.md#swinging-a-gun) swing the same way with the Bare hands grip.

## Bare hands

With the **Bare hands** grip you fight with your fists whatever you are holding: both hands count as empty, and **left click** punches with the main fist and **right click** with the off fist, each on its own recharge. Pick another grip to put the weapons back in play. A fighting glove adds damage to every punch.

## How a blow is worked out

A blow starts from the weapon's base damage. The attacker's flat bonuses are added first: weapon attunements such as extra damage, [material perks](Material_Perks.md) such as Smite, fist and charge bonuses, and weapon and bow traits. The attacker's multipliers then scale that total: where the strike landed, stance, tempo, backstab and stab. Skill bonuses (Opening, Exploit, Known Quarry, Planted, Riposte, Banked, Duelist, Low Guard, High Ground, Drifter) add up with each other and do not multiply one another; a modifier's penalty cuts the whole blow. The defender's reductions come last and scale the whole blow that arrives: wards, deflect, damp, tether vulnerability, Stoneskin, suit modules and armor traits. A perked or attuned weapon therefore gains from backstab, and every defender ward reduces its bonus along with the rest.

## Tethers

A **tether** is a line that holds a living thing. A [barbed](Tools_and_Weapons.md#tines-and-barb) blade, a [grapple](Grapple.md) hook and a grab are all tethers. A tethered creature takes extra damage while held, and with several tethers only the **largest** extra applies: two barbs in one mob wound it as much as one. When one lets go, the other's bonus stays.

## How a hit feels

**Landing on someone.** A fall of two blocks or more that ends on a creature lands on it, not the ground: it takes the fall by your share of the two masses (armor counts) and is staggered by the drop's energy, and you take half the fall damage.

Landing a parry gives an **impact frame**: a one-to-two-frame white flash, a camera roll and field-of-view pop, sparks, and a sound that's heavier for a heavy blow. The two fighters get all of it; bystanders within 16 blocks get a third of the flash. Missed windows thud dully, a press you can't use clicks, and a faint tick tells you when you're free again.

Fighters also move: the arm raises for a parry (a dagger fast, a greatsword slow and low), you tumble through a roll, and a stagger recoils the body.

## The Wither

A lit beacon within 20 blocks feeds a Wither: Regeneration and Strength by the beacon's pyramid level, Speed from level 2, and it takes 15% less damage for each level (at most 60%) and looses extra volleys of skulls, more often the higher the level. Only the strongest beacon counts. Cover or break the beam and the help ends.

## See also

[Skills](Skills.md) · [Accessories and Jewelry](Accessories.md) · [Bracer Fittings](Bracer_Fittings.md) · [Special Loot](Special_Loot.md) · [Grapple](Grapple.md) · [Material Perks](Material_Perks.md) · [Tools and Weapons](Tools_and_Weapons.md) · [Guns](Guns.md) · [Jar Baton](Jar_Baton.md) · [Better Combat](Mod_Better_Combat.md) · [Kill Counter](Kill_Counter.md)

## The upswing

A blade, hammer, staff or bare hand does not strike the instant you click. The swing winds up first, and the blow lands at the clip's strike, a fraction of the way through the swing: quick for a dagger, late for a maul. The next swing waits until the weapon is about half recharged, and a stagger or a parry, roll or kick during the windup cancels it.

## Slash trail

A blade leaves a trail in the air: an arc for a slash, a thrust streak for a stab. A staff's two sweeps leave an arc too. It appears when the blow lands and takes the color of the weapon's main part material.

## Two hands, or one in each

On **Auto grip** a blade, a hammer or a digging-head weapon of damage 3 or more (a war pick, an axe, a scythe) takes both hands when its weight and length ask for it; a head-heavy build counts as heavier. A two-handed grip shuts the off hand: no off-hand strike, no dual wielding. A one-handed weapon of those kinds in each hand lets you **dual wield**: left click always swings your main hand and right click your off hand, each with its own swing, and you attack about a fifth faster. The off hand's own attack speed sets its pace. Holding the click does not repeat a swing: let go and press again.

You can force a grip on the [stance wheel](#stance-wheel). A weapon too heavy for the grip that holds it (a heavy weapon in one hand, or a huge one even in two) **strains** you, more the further over it is: it swings slower, parries with a narrower window and a longer recovery, and each blow costs stamina. The strike style fits the grip worse too, so the blow does less damage ([Strike styles](Tools_and_Weapons.md#strike-styles)).

A two-handed weapon is also held differently when you are not swinging: a swinging blade across the body, a stabbing one at the ready, a bow or crossbow braced.
