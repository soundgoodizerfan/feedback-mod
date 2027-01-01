# Guns

A gun is a **tool type** like a pick or a sword: you make **parts** (a receiver, a barrel, an action, a trigger group, a grip, and any fittings), each of a metal, and put them together at the [Engineering Table](Engineering_Table.md). You make the ammunition yourself at the [Reloading Press](Reloading_Press.md). Everything about how the gun behaves (how hard it hits, how far it throws, how much it kicks, how hot it gets, whether it blows up in your hand) comes from those parts and the round.

A gun burns powder in a chamber and throws a projectile with the gas. The barrel you choose sets how the bore is finished (see [Barrels](#barrels)). The [flintlock](#flintlock) is a chamber gun of its own, made without a blueprint.

## What it looks like

A gun is drawn from its parts, each in its own metal's or wood's color. The barrel is drawn at the length and outside measure it was drilled to, with a dark bore at the muzzle, the stock and forend take the grip's material, and every fitting appears where it mounts (a selector, buffer, belt can or ejection port sits on the receiver's side at any width): a suppressor or brake on the muzzle, a tube under the barrel, a scope or reflex sight on top, a bipod, a bayonet. Wooden parts are drawn in the bark of their wood, softened, metal parts are brushed or plated, and plastic ones are smooth. A hot barrel glows, dull red through orange to yellow as it heats, and lights itself in the dark. A long gun or machine gun shows its grip behind the trigger. A fixed stock starts right behind a pistol, finger-groove or palm-swell grip, which serves as its wrist, and keeps its own wrist behind a straight grip. A long gun or machine gun is held in both hands. In first person your own arms are drawn on the gun: the grip hand always, the support hand when the other hand is empty. The hands work the gun: the grip hand leaves the grip to run a bolt or lever, and the support hand rides a pumped forend, pushes a break action's barrels down, swings out a cylinder, lifts a machine gun's belt cover and pulls and seats magazines. Handguns take their second hand too, if it is empty: it comes in to load a revolver a round at a time (the cylinder turns to each empty chamber and the rounds show standing in it), push a top-break's barrel down, change a pistol's magazine, or slap a fanned revolver's hammer on every shot. The client setting **gunArms** (in the mod's client config) switches the arms off.

In your hands it moves: it kicks back and up on each shot (barely at all when aimed), the slide or bolt carrier snaps back and returns, and a bolt, lever or pump is worked between shots. An empty self-loading gun stays open, for you and for anyone looking at it. Reloading tips the gun over: a magazine drops out and a fresh one goes in, a revolver's cylinder swings out, a break action hinges open, a tube is thumbed full round by round. The gun lags a little behind fast turns, dips when you land, and lowers while you sprint.

## Getting one

1. Optionally, draw the gun on paper at the [Blueprint Table](Blueprint_Table.md) (it takes Guns Treatise I, see [Treatise](Treatise.md)) and print it: a **blueprint** of the gun. It shows the gun's figures (at the reference round) before you make it. A cartridge in the table's test round slot shows how the drawn gun handles that round (see [Round test](Blueprint_Table.md#round-test)).
2. Make the parts: shape them at the bench for their stock (metal at the [Smithing Table](Smithing_Table.md) or [Anvil](Anvil.md), wood, bone and leather at the [Woodworking Table](Woodworking_Table.md), cold stock at the [Stonecutter](Stonecutter.md)) or machine them ([Gun Parts](Gun_Parts.md)).
3. Put the parts in the grid of the Engineering Table with two [fasteners](Fasteners.md), holding Guns Treatise I. You get the **Gun**. A blueprint in the blueprint slot judges the fit of the parts against the drawing and skips the hand work.
4. Make [ammunition](Ammunition.md) and load it.

A ready-made 9 mm steel handgun is also in the creative menu.

A [flintlock](#flintlock) is put together from its parts at the Engineering Table the same way.

## Frames, barrels, traits and names

A gun has one **variant**, told by the **receiver**: its frame, which is only a matter of size.

| Frame | Cells of stock | What makes it different |
| --- | --- | --- |
| **Handgun** | 1 | Held in one hand: kick and spread are the wrist's, unless it has a stock. |
| **Long gun** | 2 | A longer receiver for a long barrel to steady the bullet. A stock is added separately (see below). |
| **Machine gun** | 3 | A heavy frame and an open bolt, built for sustained fire. |

A **stock** is its own part, on any frame, and changes what a gun is like to hold. A **fixed** stock (two cells) is the longest, a **skeleton** one (one cell) shorter, a **folding** one (one cell) the shortest; a longer stock cuts more kick and tightens the group more when braced. How much comes from its materials: a stiff core and a soft pad (see [the stock](Gun_Parts.md#the-stock)); the Blueprint Table shows the cut as **Braced kick** and **Braced spread**. A long gun or machine gun without a stock has no braced bonus and is hard on your hands (see Strain under [Handling](#handling)). A stock is cut from a plate or from planks.

A **foregrip** is a hold for the off hand under the forend of a long gun or machine gun, shaped from a turned grip in any metal, wood or polymer. It works standing or crouched and stacks with a stock. It holds by its material's friction and a stiff frame, and its cut is built into the gun's kick and spread; its shape sets the leverage: a **vertical** post (one cell), an **angled** one (two cells), a **folding** one (two cells) or a **hand stop** (one cell). A handgun frame takes none.

A **bipod** holds the gun by how stiff its legs are, and braces like a stock once it is deployed (see [Options](#options)): crouched and still, its cut shows in **Braced kick** and **Braced spread**. A **counterweight** cancels kick by its share of the gun's mass and slows the cycle; when the bore is worn, a brittle metal slaps worse. A **belt feed** reloads slower on a rougher feed way. A flexing trigger group or receiver widens the spread, where a stiff metal keeps it tight. A heavier slide or bolt slows the cycle and a lighter one quickens it; the friction of the feed way slows or frees the cycle.

What the gun is called (rifle or shotgun, pistol or revolver) follows from the other parts, see [Names](#names).

### Barrels

The **barrel** sets how the bore is finished.

| Barrel | Stock | Notes |
| --- | --- | --- |
| **Smoothbore Barrel** | 1 cell | Bullets scatter more than from a rifled bore |
| **Rifled Barrel** | 2 cells | A single bullet's spread is x0.6 of a smoothbore's; it cannot fire [shot](Ammunition.md#shot-shells) |

**Bore** is one of eight calibres: **5, 6, 8, 9, 10, 12, 15 and 20 mm**, set with a **< >** stepper on the barrel in the Blueprint Table that steps along that list. The [Reloading Press](Reloading_Press.md) seats rounds in the same calibres, so every barrel has a round that fits it; how the real barrel and the round fit is in [Gun Parts](Gun_Parts.md#hitting-the-target).

### Flintlock

A **Flintlock** is a gun made from five parts: a **receiver** (handgun or long-gun frame), a **smoothbore barrel**, a **trigger**, a **grip** and a **lock** (shaped from a rod or an ingot). A **stock**, shaped and fitted as on a gun, gives it bracing. It takes no sights, feeds or fittings. It fires **one round at a time, loaded from the muzzle by hand**, and takes about **2.2 s** between shots. Roughly **one pull in eight flashes in the pan**: a click and a puff of smoke, the charge stays loaded and the pull still costs the cycle. Parts that fit both a flintlock and a gun make a flintlock: a handgun or long-gun receiver, a smoothbore barrel and a flintlock lock, with nothing a flintlock lacks, is a flintlock. A flintlock with a handgun frame is a **flintlock pistol**, with a long-gun frame a **flintlock musket**.

### Traits

A gun's **traits** are read from its parts, and it has as many as its parts show (hold `Ctrl` on the tooltip for what each does):

| Trait | From | Does |
| --- | --- | --- |
| Hammer | lever, pump, break, flintlock | lets a cylinder be fitted |
| Open Gate | a cylinder | on a gun with no other use for the option key, a tap of **V** turns the cylinder one round on, so you pick from a mixed load. |
| Double barrel | a second barrel | crouched, a pull fires both barrels at once for one recoil |
| Select fire | a selector switch | semi, burst or full auto, switched in hand |
| Manual cycle | bolt, lever, pump, break, flintlock | the shooter brings the next round up: the action's time between shots |
| Lockup | bolt, lever, break, single action, double action | how firmly the breech is held shut: a bolt rates the chamber 25% above the barrel's own strength and groups tighter, a lever 25% below, a break action 40% below, a single action holds the barrel's own rating and groups 15% tighter, a double action 10% below and 20% looser. Pump and self-loading actions hold the barrel's own rating |
| Blowback | a slide | only the bolt's mass holds the breech: a round above 3.6 Pu kicks harder and wears the bore faster |
| Gas operated | a bolt-type self-loading or automatic action | a quicker cycle that pressure does not hurt, paid in heat and mass |
| Tube chain-fire | a lever with a tube | rounds in the tube lie nose to primer, and the recoil of each shot drives a bullet onto the primer ahead of it: behind a **pointed** bullet, the round in front goes off inside the tube, hurting you and the gun. Round, flat-nosed and hollow-point bullets are safe |
| Closed bolt | most actions, on a handgun or long gun frame | a round in the hot chamber can cook off |
| Open bolt | a machine gun frame | nothing in the chamber to cook off; the first shot after a pause sprays wider |
| Belt fed | a belt feed | a long reload |
| Braced | a stock | crouched and still, less kick and tighter spread |
| Foregrip | a foregrip | less kick and tighter spread, standing or crouched |


### Names

The **name** on the tooltip, and beside the type name in the Blueprint Table, is read by rule from the frame, action, feed, barrel finish, gauge and traits. The full list, and what gives each name, is under [Guns](Designations.md#guns) on the Designations page. A fitted [Kill Counter](Kill_Counter.md) puts its rank word before the name and shows the gun's kills on the tooltip.

## Controls

| Key | Action |
| --- | --- |
| Attack (left mouse) | Fire |
| Use (right mouse), held | Aim down the sights; the view keeps its walking bob and the sights move with it |
| **R**, held | Reload |
| **V** (Gun option), tap | Step the gun's first switch (see [Options](#options)) |
| **V**, held | Open the option wheel (a gun with two or more switches) |
| **U** | Unload: takes the magazine and the chambered round out |


All of these keys can be rebound under the *Feedback* category in Controls.

**Hold R to reload.**

- A **magazine** gun swaps in the fullest magazine of the right size from your inventory once R has been held for the whole **1.4 s**. Let go early and nothing changes.
- A gun cannot be reloaded until it could fire again: a reload held down during the cycle waits for the cycle to finish.
- A gun with a **tube** loads one loose round every **0.45 s** while R is down, and keeps whatever is in when you let go. A **cylinder** is loaded a round at a time, each counting the moment your free hand seats it (0.45 s a round), and keeps whatever is in when you let go. A revolver cannot be fired while its loading stroke runs, however many rounds are already in; letting go of R ends the stroke at once. A break action's **barrels** are loaded in one stroke: every missing round goes in when the whole motion has finished (**0.5 s** a round), and nothing goes in if you let go early.

Firing or putting the gun away stops a reload.

## Options

A gun carries up to three **switches**, in this order: the **fire selector** (semi, burst or full auto, only the modes the action allows), the **bipod** (folded or deployed) and the **lit reticle** (shutter shut or open). Only the switches the gun has count. The **Gun option** key (V by default) works them: a tap steps the first switch to its next state, and the action bar names the new state.

Hold the key about 0.2 seconds on a gun with two or more switches and a **wheel** opens, one slice per state of each switch. Point at a slice and release to set it. Release over the middle to cancel.

- **Bipod.** Folded, the bipod gives no brace and the gun stays handy; a stock still braces. Deployed, the legs take about a second to come down and half that to stow. The bipod braces only when fully down, with you crouched and still, and turning is slowed to 60% of normal while the legs are out. A gun starts with its bipod folded.
- **Casts.** A gun with a bipod opens [Emplacement](Skills.md#emplacement), a loaded gun with a strong kick [Kickback](Skills.md#kickback), and a one-handed gun in each hand [Crossfire](Skills.md#crossfire).
- **Lit reticle.** With the shutter shut the reticle cuts no spread. A gun starts with the shutter open.
- A [fluid caster](Fluid_Caster.md#pilot) with a pilot flame has the pilot as its first switch.

## The HUD

While you hold a gun, the bottom-right corner shows:

- **Rounds** in the gun: feed plus the one in the chamber. The count turns **orange-red** when the next round puts more pressure on the chamber than it can take (see [Overpressure](#overpressure)).
- **Spare** rounds of the right size you're carrying, loose or in magazines.
- **Barrel**: *cool*, *warm*, *hot* or ***SMOKING***.
- Your **fire mode**.
- With a [fire control](Gun_Parts.md#fire-control) circuit, a card with **Range**, **Lead** and **Drop** to what the crosshair is on.
- A flash in the pan, a cook-off or a chain fire blinks on the ammo card.
- *RELOADING*, *EMPTY*, *NO MAGAZINE* or *SPENT* when one of those applies.

## Tooltip and spec sheet

A built gun's tooltip shows its class name, maker's credit, words, perks, attunements, **Suits** line, loaded rounds and any wear or damage. On a gun with a powered sight it also shows the **sight cell**: how full the loaded battery is, as a word (none loaded, flat, low, about half, most of a charge or full). Holding `Ctrl` lists the parts and fittings, explains the words and gives the sight cell's limits: low is under 20% of the cell, half under 50%, full from 90%.

A gun blueprint's [card](Blueprint_Table.md#recipe-card) shows the drawn spec sheet:

- **Chamber**: the pressure a standard round makes, against what the chamber can hold. Red if the chamber is over its limit.
- **Muzzle**: bullet speed and **energy**, in Work. Energy is what decides damage.
- **Cycle**: the time between shots, and the spread in degrees.
- **Mass**: the gun's weight, and the bullet's.

On a built gun, figures are [printed on it](Instruments.md#printing-a-reading): a Pressure Gauge prints the charge pressure and chamber rating, a Draw Gauge the muzzle speed, muzzle energy, cycle and spread, a Balance Scale the mass and projectile mass, and Calipers the bore, barrel length and wall.

Those figures are for a standard round: the standard [charge](Ammunition.md#charges) for the bore (four gunpowder at 9 mm) behind a lead bullet. Other loads raise or lower them. JEI's material pages list each metal's own figures (hardness, density, melting point) to read against them.

## Damage

**Every 33 Work of energy a bullet still carries when it hits is 1 damage** (half a heart). A gun's muzzle energy is that figure at point-blank range. A standard round from a default steel 9 mm pistol hits for about 6, the damage of a fully drawn vanilla bow.

The bullet's mass changes the shot. The powder's gas shares the push with the bullet, so a heavier bullet takes a larger part of the powder's work and keeps its energy better over distance. Lead and tungsten bullets hit hardest; aluminum is fast and kicks least; gold is heavy but soft.

The damage is the muzzle energy divided as above. A maximum charge in a steel case roughly doubles the energy of a standard one. A brass case is rated 4.5 Pu, and a maximum charge makes 6 Pu, so it is over the case's rating (see [Overpressure](#overpressure)).

Gunpowder burns slowly and a short barrel wastes most of it, which is why a short barrel is so much weaker. A longer barrel hits harder, up to a ceiling the powder charge sets; a wider bore holds more powder and raises the ceiling. See [Ammunition](Ammunition.md#gunpowder).

## Handling

**Spread** starts at **2°** for a medium barrel, scales down with a longer barrel (and up with a shorter one), with a floor of **0.25°**. What you're doing multiplies it:

| Doing | Spread |
| --- | --- |
| Aiming (on the ground, not sprinting) | × 0.4 |
| Crouching | × 0.8 |
| Walking | × 1.6 |
| Sprinting | × 2 |
| In mid-air | × 3 |

**Sights:**

| Sight | Zoom (field of view) | Time to raise | Extra parts |
| --- | --- | --- | --- |
| Iron | 85% | 0.12 s | none |
| Reflex | 80% | 0.15 s | 1 plate |
| Scope | its [zoom](Gun_Parts.md#scopes), less through a less clear lens; in the lens window only | about 0.16 to 0.38 s, by tube diameter and eye relief (about 0.3 s at the defaults) | 2 plates |
| Rangefinder | as a reflex | as a reflex | 1 plate |
| Laser sight | as a reflex | as a reflex | 1 plate |

Aiming looks along the sights. On iron sights the shot goes to the tip of the front post, held level between the two ears of the rear notch; a revolver or an [electric](Electric_Gun.md) handgun has a front blade alone.

A **rangefinder** is a reflex sight, and a **laser sight** hangs under the barrel with the iron sights left in place. Both run on a [Battery](Battery.md) loaded into the gun. Charge the battery at the [Charger](Charger.md), then right-click the gun in your inventory with the battery on the cursor; right-click it with an empty cursor to take the battery out. While the gun is held the sight draws the battery down steadily. A **scope with a thermal fitting** draws **3 Eu/s** from the same battery and shows its thermal view only while the battery has charge. With the battery empty, or none loaded, these sights go dark. Neither changes any figure of the shot.

- The rangefinder prints the distance to what the muzzle points at under the crosshair in first person, in whole blocks, or *no return* past 300 blocks.
- The laser sight throws a red beam from the muzzle to the point aimed at, with a red glowing mote where it lands. Other players see the beam.

**Recoil** throws your view upward. It's the momentum of the bullet plus that of the powder gas, divided by the gun's weight, and scaled by how grippy the grip is (see [Gun Parts](Gun_Parts.md#grip-friction)). Every part adds its weight to the gun, a stock, sight, scope or foregrip included, so fitting one changes the kick at once. A heavy gun with a grippy grip kicks least. Aiming takes 35% off it. A long string of shots climbs up to about twice the first shot's kick by the tenth, and settles when you stop. Gun techniques that fire the gun kick the view the same way (see [Skills](Skills.md)).

**Strain.** A view only turns so far, so kick that is too much for your hands goes into them. Every shot adds its kick in degrees to your strain (aimed shots add less), and the strain drains at 90 degrees a second while you are not firing. When it passes 90 degrees, a view's worth from level to straight up, **the gun leaves your hand** and drops at your feet. Past 180 degrees it also **hurts you**, more the further over you are, and armor does not help. One huge shot does it alone, and so does a long burst from a gun that is merely hard to hold, and the direction you face does not change the strain. A gun with an **Impulse** grip stays in your hand, and the overshoot throws **you** back along the line of the shot instead.

**Cycle** is 90 ms, plus a little for every bit of recoil, plus the action's hand time. Big bores and fast bullets cycle a little slower. **Haste** speeds the cycle and the reload by 20% a level, and Mining Fatigue slows them the same way (down to a fifth at most).

### Balance

A gun has a front and a back. **Ahead of the grip:** the barrel, muzzle devices, a shroud, a bipod and a tube magazine. **Behind it:** the grip, the trigger group, a stock and a hydraulic buffer. The receiver, slide, box magazine and cylinder sit over the grip and count half each way. The heavier the front is against the back, the more **nose-heavy** the gun is. Balance matters only for guns held in one hand (see below); a two-handed gun is held up by the other hand and feels no nose-heaviness.

The Blueprint Table and the tooltip do not show balance. While you hold one in one hand, your view **slowly sinks** as the hand fights to keep the muzzle up. Its shots **spread wider and kick harder**, and harder kick throws the gun from your hand sooner (see Strain above). A **bipod** takes the front's weight off the hand: crouched and standing still, a one-handed gun with one feels none of it.

A long, thick barrel is mostly front, so it is impractical on a gun with nothing behind it. A grip of dense metal, a stock and a counterweight behind the grip (a hydraulic buffer is all back) balance it.

### One hand or two

A gun light enough to carry at arm's length (**4 Mu or less**) and soft enough to recoil against (**6 m/s or less** of recoil speed) can be fired with **one hand**, so you can hold a gun in each hand. Fired one-handed, spread and kick grow by up to 60%, in proportion to how close the gun is to that recoil limit. Heavier guns need both hands.

## Swinging a gun

With the [Bare hands](Combat.md#bare-hands) grip, attacking with a gun swings it as a **bludgeon** and does not fire it. Its mass sets the figures below. With anything else in hand, that grip punches.

| | |
| --- | --- |
| Damage | 1 plus 1 per Mu, up to 10 |
| Time between swings | 4 ticks per Mu, between 8 and 30 |
| Knockback | 0.3 plus 0.08 per Mu |
| Hits | the nearest thing on a short line from your eye |

The slam animation starts at the click, and other players see it too; the blow lands when the swing strikes, a few ticks in. Swinging does not wear the gun. Traits and [material perks](Material_Perks.md) resolve as for any hit.

Swinging a gun needs no skill, and the off-hand gun swings too. A gun with a fitted bayonet thrusts with the bayonet instead, on the gun's own cycle.

## What bullets do

- Damage depends on the energy the bullet still has on arrival. Bullets **slow down in the air and drop** over distance, so far targets take less. A bullet with under 3% of its muzzle energy left falls where it is.
- Bullets travel **much** slower in water.
- A bullet that kills something **keeps going** with whatever energy it has left, and can hit whatever is behind.
- Every shot is a **sound sculk and wardens can hear**, and how far depends on how loud the gun really is: a bare supersonic shot carries furthest (64 blocks), a muffled one less (32), and a suppressed subsonic one only a short way (8). The crack of a supersonic round is the bullet's own speed, so a suppressor alone does not hide it; pair it with a slow load. Skeletons holding guns are heard the same way.
- Every bullet leaves a glowing streak behind it. **Tracers** draw it brighter and warmer, and **incendiary** rounds draw it orange and set targets alight for 5 s and light the ground (see [Ammunition](Ammunition.md#payloads)).

### Hits and effects

- **Living targets:** flesh sprays blood, red for most mobs, green for slimes, purple for endermen. Skeletons throw bone dust. Metal-armored bodies and iron golems throw sparks and ring with a clang.
- **A bullet passing within 3 blocks of another player makes a whiz as it goes by**, once per bullet. Passing within 3 blocks of an animal (any mob that is not hostile, other than the shooter) makes it panic and run, as if the shooter had hurt it. Hostile mobs ignore the near miss.
- **The shooter hears a tick** on every hit on a living thing and a deeper tick on a kill.
- **Blocks:** a bullet that strikes a block throws chips, dust and smoke, plus sparks on hard stone and metal. It leaves a **bullet hole** that fades after about 30 s on solid faces, small for a weak shot and larger for a strong one; its look follows the surface: a chip in stone or metal, a splinter in wood, a crack in glass, a dent in soft earth. Leaves and non-solid faces take none. A ricochet trails sparks.
- **Muzzle:** every firearm shows a muzzle flash and smoke. A gun that works an action (bolt, lever, pump, self-loading, automatic) also ejects its spent case; break actions and flintlocks do not.
- The client setting **bloodEffects** (in the mod's client config) turns off blood and bone dust; sparks and sounds stay.

### Hardness: glass, glancing, armor

What the **bullet** is made of matters when it hits something hard. Hardness figures are on the [Metals](Metals.md#every-metal) page: lead 0.5, copper 4, wrought iron 9, steel 15, cast iron 14. A heavier bullet also pierces armor further: piercing follows the bullet's momentum times its hardness. Steel and tungsten bullets wear the bore faster than soft ones.

- **Blocks that shatter** (glass, obsidian, stone, granite, deepslate) break if the bullet hits with enough momentum, and it carries on, a little slower. The stronger the block, the more momentum it takes: a pistol round breaks glass, a rifle round breaks stone, and granite and tougher blocks need heavier rounds. Blocks that give or bend (dirt, sand, gravel, snow, ice, brick, clay, wood and every metal) stay intact. Protected areas and adventure mode stop this.
- A bullet **softer than the face it hits**, coming in at a shallow angle (more than about 70° from head-on), **glances off** with half its energy. It can glance twice.
- **Armor** is rated by what it's made of: leather 1, gold 2.5, wrought iron 9 (vanilla iron armor), netherite 130, diamond 981. A bullet whose hardness times its momentum is **greater** than the hardest piece someone wears puts a share of the hit straight through, ignoring the armor, and a heavier, faster bullet puts through more. A bullet that does not beat the armor is stopped by it like any hit. Lead pierces only bare skin.
- **Bodies** meet a bullet with their own tissue when nothing is worn over it: skeletons (skeleton, stray, wither skeleton, bogged) are bone, and an iron golem is cast iron. The same rule applies: a bullet harder than that sends a share of its damage through, ignoring armor.
- A **brittle** bullet, one whose metal is hard and weak enough to shatter as a block would (a brittle metal such as chromium, alnico or manganese), **shatters** when it hits a block or a body harder than itself. It breaks into six fragments, thrown back off the face of a block or in every direction off a body, and the round is spent. Iron, steel and lead bullets do not shatter.

## Heat

Every shot warms the barrel, and the barrel cools at a steady rate in between. A steel 9 mm pistol on standard rounds warms about **3.5 Tu a shot** and cools about **6 Tu a second**, so anything faster than a shot every half second or so heats it up. A light gun heats up fast. A heavy gun heats more slowly and also cools more slowly. A hot gun **visibly smokes** in your hand, and other players can see it.

As it heats up:

- Spread opens up, to **2.5×** at the powder's ignition temperature.
- The bore wears faster.
- **Cook-off:** on a gun with a [closed bolt](#traits), if the barrel gets hotter than the powder in the chambered round can stand, that round **fires by itself** in whatever direction you're facing. The blast hurts you (1 heart per four powder, up to 4 hearts), and the gun kicks your view and sounds like a shot you pulled. It keeps happening at the gun's firing rate until the gun is empty or you take the round out. **If the HUD says SMOKING, stop firing and press U.**

| Powder | Cooks off at |
| --- | --- |
| Gunpowder | 300 Tu |
| Blaze Powder (or any blend with it) | 220 Tu |
| Nitrocellulose Dust | 180 Tu |
| Dynamite Dust | 200 Tu |

A gun cools down wherever it is: in your hand, in your hotbar, in a chest. A [Barrel Shroud](Gun_Parts.md#fittings) makes it cool faster; a suppressor makes it heat faster. Fittings take the barrel's heat too, and one that runs hotter than its metal allows softens and then [runs off the gun](Gun_Parts.md#fitting-heat).

## Wear

The bore wears a little with every shot, faster when the barrel is hot and slower the harder the barrel's metal is. The tooltip shows it as **Bore wear**. A worn gun hits less hard and spreads wider, down to a floor: at its worst it delivers **30% less** energy, and wear alone does not stop it working. Fittings wear the gun too: a muzzle brake's ports are cut by the gas, and a relief vent's seat wears each time it opens, more in a soft metal. A **box feed** or **belt feed** can **jam** by chance (*"The feed jams."*): tough feed lips jam less, and a harder-kicking gun jams more. An [Arc Welder](Arc_Welder.md) repairs a worn gun, at the cost of a lower best condition each time. At the [Engineering Table](Engineering_Table.md#repair-tab), **Repair** with a hammer and stock of the barrel's own material takes bore wear off, by the stock's cells over the barrel's cells. Stock repair does not mend [overpressure](#overpressure) damage. To change a fitting, **Take apart** the gun there (the fitting comes back whole) and fit another.

## Overpressure

Every gun's chamber has a **rating**: the pressure it holds. It's the barrel metal's strength times the wall, divided by half the bore, limited by what holds the breech (see [Gun Parts](Gun_Parts.md#the-chamber)). A steel 9 mm with a 3 mm wall holds **8 Pu**; a standard gunpowder round makes **3 Pu**.

Load a round that makes more pressure than the rating, and every shot **damages the gun**: **15% for each whole rating over** (a round at 1.5× the rating costs 7.5% a shot). The tooltip shows *Damaged by overpressure* as a percentage. At 100% the gun is **Spent**: *"the chamber has let go."* It stays in your inventory and cannot fire.

The damage stays on the **barrel**. A barrel taken off the gun keeps it and brings it back when fitted again. Fitting an undamaged barrel clears it ([Swap part](Engineering_Table.md#repair-tab)).

Go **more than 1.5×** over the limit, the chamber's or the cartridge case's, and the blast **hurts you** too: about 3 hearts for every rating past 1.5×, up to 8 hearts.

A round that overpressures the gun turns the [HUD](#the-hud) round count orange-red. A [Relief Vent](Gun_Parts.md#fittings) keeps the chamber under its rating, at a price.

To make a gun that holds more pressure: use a stronger metal, a thicker chamber wall, or a smaller bore. On a gun without a slide the receiver is a limit too (see [Gun Parts](Gun_Parts.md#the-chamber)).

## Squibs

A round that makes less than a tenth of the chamber's rating cannot push its bullet out. The shot is a dull thud and a wisp of smoke, the bullet **lodges in the bore**, and the gun says *"The round did not leave the barrel."* A lodged gun still takes the next round, but firing it is a shot into a stopped barrel: the chamber takes many times the pressure the round makes, so the [overpressure](#overpressure) damage and the hurt to you apply at that pressure, and no bullet leaves.

A [Cleaning Rod](Cleaning_Rod.md) pushes the lodged round out. A light load in a high-rated chamber is how a squib happens.

## Armed skeletons

A few skeletons (and wither skeletons, a little more often) spawn holding an early gun. The gun is as hot as the dimension it is carried in: in the Nether it starts hot, heats as it fires, and can cook off or burst sooner. It may hurt the skeleton holding it.

A skeleton aims, winds up and misses as it always has. A gun with an automatic action fires a short burst of up to 5 rounds, shortened so that feed jams stay rare; every other action fires single shots. It rests a hot barrel until it cools, and does not fire a gun with a round lodged in the bore.

## See also

- [Combat](Combat.md) · [Skills](Skills.md)
- [Engineering Table](Engineering_Table.md) · [Gun Parts](Gun_Parts.md) · [Ammunition](Ammunition.md) · [Reloading Press](Reloading_Press.md) · [Magazine](Magazine.md)
