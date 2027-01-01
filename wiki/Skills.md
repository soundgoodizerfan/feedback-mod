# Skills

Combat skills are learned by climbing **styles**, on the screen opened with **K**. Each level of a style raises an attribute, and many levels also teach a skill or give a modifier.

## Styles

Eight styles sit in two halves.

| Half | Styles |
| --- | --- |
| Defense | [Tank](#tank), [Dodge](#dodge), [Parry](#parry), [Rally](#rally) |
| Offense | [Heavy](#heavy), [Pressure](#pressure), [Finisher](#finisher), [Afflict](#afflict) |

Each style has **20 levels**, learned in order.

**The cap.** In each half you can begin **two** styles. One of them can go to **level 20**, the other to **level 6**, and the other two are closed. The first style you take past level 6 is your main one in that half. Respeccing clears the choice.

### Modifiers

A modifier changes a rule and always carries a downside. A style gives one with level 9 and another with level 15, so modifiers come from a half's main style. A modifier's penalty cuts the whole blow. Modifiers go in three **sockets** at the bottom of the [skill screen](#the-skill-screen): **Form** (what a cast is), **Footing** (how you hold ground) and **Flow** (how casts and stamina come back). A socket holds one modifier, and a modifier cannot be swapped during a fight.

## Levels

Fighting fills a bar toward your next level. Each level you earn is spent on one level of any [style](#styles), and each takes a little more fighting than the one before. You can earn **52** levels, enough for one style at 20 and one at 6 in each half. Earned and spent levels survive death.

The bar fills only from fighting:

- Landing a [parry](Combat.md#parry), per attacker.
- A [roll](Combat.md#roll) or [slide](#dodge) that dodged a blow struck by something, per attacker. Fire and other damage with no source do not count.
- Landing a blow, bullet or arrow on a creature.
- Leaving a kind of disorder on a creature that it did not already have (burning, blinded, pinned, bleeding and the like), once per kind per creature.
- Holding your footing against a [grapple](Grapple.md) line's pull.

Cooking, forging, hazards, salvage and pushing vehicles pay nothing.

**Repeats pay less.** An act pays 60% of its previous payout from the same target, and one repeat is forgotten every 10 seconds. A dummy stops paying; a fresh enemy pays in full. Both hands share one record per target, so striking one dummy with two weapons does not pay twice over.

**Feedback.** A payout plays a soft chime that only you hear and brightens a faint gold glow around the crosshair. The glow swells as the bar fills. When you earn a level, a line under the crosshair says so, with a sound. A killing blow that paid also sends one small wisp from the fallen creature to you; only you see it, and the "Skill kill wisp" client setting turns it off (Reduce motion also hides it).

## The skill screen

**K** opens the **Combat Styles** screen; **Esc** or **K** closes it. It has two tabs, **Styles** and **Equip**. The [cast HUD](Combat.md#cast-hud) is hidden while the screen is open; the Equip tab has the button that changes its layout.

### Styles tab

All eight styles are listed at once, a row each, **Defense** on the left and **Offense** on the right. A row shows:

- The style's name and level, and **Main style** or **Side pick** once that applies.
- What the next level gives, and the next skill after it. A low window leaves out some of these lines; point at the row to read them.
- A **+** button that spends a level on that style. It is grayed while you have none to spend.
- A ladder of twenty rungs, lit as far as you have climbed. A dot marks a rung that teaches a skill or gives a modifier. Levels the cap has shut are gray.

A style that cannot go higher has no **+**, and its row says why. Pointing at a rung tells everything that level gives. Clicking a learned rung with a dot opens that skill on the Equip tab. **Levels left** and the bar for the next level are at the bottom, with your [pair of styles](#pairs-of-styles) under them.

### Pairs of styles

The furthest climbed style of your Defense half and of your Offense half make a pair. The line under **Levels left** names it and says how it plays. While either half has no levels, or its two furthest styles are level, the line gives the [cap](#styles) rule instead.

| Defense \ Offense | Heavy | Pressure | Finisher | Afflict |
| --- | --- | --- | --- | --- |
| **Tank** | Anchor | Brawler | Catcher | Warden |
| **Dodge** | Diver | Skirmisher | Assassin | Saboteur |
| **Parry** | Punisher | Duelist | Counter-Picker | Baiter |
| **Rally** | Crusader | Leech | Field Medic | Caretaker |

### Equip tab

Everything you have learned is listed in the groups **Casts**, **Modifiers**, **Always on** and **From gear**. From gear holds the casts granted by worn rings, bangles, exo modules and [parts that lend a cast](#skills-from-gear), and every skill opened by gear you wear or hold. A cast has a square icon, a modifier a diamond and an always-on skill a circle. The panel of a [cast opened by gear](#casts-opened-by-gear) names its style, level and the skill it grows out of. Toboggan needs no gear and is listed under Casts. The five cast slots and three modifier sockets are along the bottom. A small window scrolls the list.

Clicking an entry describes it in a panel on the right: its style and level, kind, stamina and rearm, socket, the [fight states](#fight-states) it needs and leaves, and its description. Pointing at a state's icon explains it. Pointing at an entry rings the ones it sets up or is set up by.

- **Casts:** click a cast, then a slot; or press a cast key with the cast picked; or drag it onto a slot. With no cast picked, clicking a filled slot clears it. Casts under From gear are slotted the same way.
- **Modifiers:** equip a learned modifier with the panel's **Equip** button, by clicking its socket while it is picked, or by dragging it onto the socket.

## Casts, keys and stamina

Many skills unlock a **cast**: a technique you slot into one of five **cast slots** (keys default to **Z**, **Y** and the grave accent (`` ` ``) for the first three; the radial on **C** also fires them) in the [skill screen](#the-skill-screen), then fire with that key. Other skills work by themselves once learned.

- **Gun casts kick.** A cast that fires a gun kicks your view like a pulled trigger, on top of spending the round and heating the barrel.
- **Stamina** pays for casts. Each spends some (its cost is in its description), and spending it [trains a bigger bar](Combat.md#training-stamina). After about a second without spending it refills, and refilling costs a little hunger.
- **Rearm.** A cast that fires is *spent* until its rearm happens: a timer, a landed blow, a landed parry or staggering something.
- A skill that needs something in your hand does nothing without it; the skill screen reads "Needs" and names it. Casting it without that says so above the hotbar.

Some casts act through your glove, boots, weapon or shield, and change when that piece is [sticky, springy or hot](Combat.md#sticky-springy-and-hot-gear).

## Casts opened by gear

Eighty-seven casts open when you have a skill, learned or [lent by gear](#skills-from-gear), and the gear that suits it (Toboggan needs the skill alone). They cost no level. Each takes its own cast slot, separate from the skill it grows out of. The skill screen gives each one's stamina cost, and a cast rearms on a timer unless its entry says otherwise. Without the skill, the gear's tooltip carries a hint.

[Ironfoot](#tank) bars the casts that carry you: Rocket Uppercut, Scorch, Air Step, Afterburner, Skim, Dogfight, Meteor, Slingshot, Pendulum, Zipline, Shield Surf, Snowplow, Grind, Rail Run, Updraft, Kite, Broadside, Reaper, Pogo, Pinball, Rodeo, Ice Line, Blast Jump, Cling, Kickback, Pole Vault, Skewer, Rotor, Follow the Blade, Burrow, Through the Floor and Toboggan.

The table is grouped by gear.

| Cast | Skill | Gear | Tooltip hint without the skill |
| --- | --- | --- | --- |
| [Rocket Uppercut](#rocket-uppercut) | [Uppercut](#heavy) | An [Exosuit](Exosuit.md) with a Module Thruster in the chest or the boots | "A brawler would find a use for this thrust." |
| [Scorch](#scorch) | [Slam](#afflict) | An [Exosuit](Exosuit.md) with a Module Thruster in the chest or the boots | "Someone who likes breaking the ground could burn it with this." |
| [Air Step](#air-step) | [Shadow Step](#dodge) | An [Exosuit](Exosuit.md) with a Module Thruster in the chest or the boots | "Somebody quick could sidestep in the air with this." |
| [Afterburner](#afterburner) | [Barge](#tank) | An [Exosuit](Exosuit.md) with a Module Thruster in the chest or the boots | "Someone who charges people down would not have to stop." |
| [Exhaust Seal](#exhaust-seal) | [Cauterize](#rally) | An [Exosuit](Exosuit.md) with a Module Thruster in the chest or the boots | "A medic would see a hot iron in this exhaust." |
| [Skim](#skim) | [Slide](#dodge) | An [Exosuit](Exosuit.md) with a Module Thruster in the chest or the boots | "Somebody who knew how could run across a lake with this." |
| [Dogfight](#dogfight) | [Chase](#pressure) | An [Exosuit](Exosuit.md) with a Module Thruster in the chest or the boots | "Somebody who knew how could fight somebody in midair with this." |
| [Meteor](#meteor) | [Exploit](#finisher) | An [Exosuit](Exosuit.md) with a Module Thruster in the chest or the boots | "Somebody who knew how could come down on a marked foe from above with this." |
| [Backblast](#backblast) | [Return Fire](#parry) | An [Exosuit](Exosuit.md) with a Module Thruster in the chest or the boots | "Somebody who knew how could send a volley back where it came from with this." |
| [Long Ball](#long-ball) | [Fastball](#rally) | An [Exosuit](Exosuit.md) with a Module Thruster in the chest or the boots | "Somebody who knew how could send a friend across a battlefield with this." |
| [Reel In](#reel-in) | [Grab](#tank) | An [Exosuit](Exosuit.md) with a Module Winch in the chest, or an [Exo Bracer](Exo_Bracer.md) with one | "A Tank would pull people in with this." |
| [Wrecking Ball](#wrecking-ball) | [Throw](#heavy) | An [Exosuit](Exosuit.md) with a Module Winch in the chest, or an [Exo Bracer](Exo_Bracer.md) with one | "A brawler would swing somebody on this line." |
| [Slingshot](#slingshot) | [Vault](#dodge) | An [Exosuit](Exosuit.md) with a Module Winch in the chest, or an [Exo Bracer](Exo_Bracer.md) with one | "Somebody quick could swing round people on this." |
| [String Up](#string-up) | [Size Up](#finisher) | An [Exosuit](Exosuit.md) with a Module Winch in the chest, or an [Exo Bracer](Exo_Bracer.md) with one | "Someone patient would hang a mark from this line." |
| [Chain Gang](#chain-gang) | [Drag In](#afflict) | An [Exosuit](Exosuit.md) with a Module Winch in the chest, or an [Exo Bracer](Exo_Bracer.md) with one | "A cruel mind would tie two people together with this." |
| [Rescue Line](#rescue-line) | [Step In](#rally) | An [Exosuit](Exosuit.md) with a Module Winch in the chest, or an [Exo Bracer](Exo_Bracer.md) with one | "A medic would pull people out with this." |
| [Disarm](#disarm) | [Riposte](#parry) | An [Exosuit](Exosuit.md) with a Module Winch in the chest, or an [Exo Bracer](Exo_Bracer.md) with one | "A duelist would take weapons away with this." |
| [Pendulum](#pendulum) | [Wall Kick](#dodge) | An [Exosuit](Exosuit.md) with a Module Winch in the chest, or an [Exo Bracer](Exo_Bracer.md) with one | "Somebody who knew how could swing from a ceiling with this." |
| [Zipline](#zipline) | [Chase](#pressure) | An [Exosuit](Exosuit.md) with a Module Winch in the chest, or an [Exo Bracer](Exo_Bracer.md) with one | "Somebody who knew how could string a line for friends to ride with this." |
| [Harpoon](#harpoon) | [Leave It In](#heavy) | A chest Module Winch or an Exo Bracer with one, and a [barbed](Tools_and_Weapons.md#tines-and-barb) weapon in your main hand | "Somebody who knew how could spear a body on a line and reel it in with this." |
| [Tow](#tow) | [On Your Feet](#rally) | An [Exosuit](Exosuit.md) with a Module Winch in the chest, or an [Exo Bracer](Exo_Bracer.md) with one | "Somebody who knew how could pull a slower friend along with this." |
| [Lodestone](#lodestone) | [Pick on Me](#tank) | An [Exosuit](Exosuit.md) with a Module Coil in the chest | "A Tank would pull everyone in iron over with this." |
| [Slow Cooker](#slow-cooker) | [Flashpoint](#afflict) | An [Exosuit](Exosuit.md) with a Module Coil in the chest | "Somebody who likes fire could cook a knight with this." |
| [Jolt](#jolt) | [On Your Feet](#rally) | An [Exosuit](Exosuit.md) with a Module Coil in the chest, with a cell | "Somebody who looks after people could jump-start a friend with this." |
| [Railcoin](#railcoin) | [Coin Flip](#finisher) | An [Exosuit](Exosuit.md) with a Module Coil in the chest | "Somebody who flips coins would try one down this." |
| [Catch Field](#catch-field) | [Return Fire](#parry) | An [Exosuit](Exosuit.md) with a Module Coil in the chest | "Somebody good at parrying could stop bullets with this." |
| [Rail Run](#rail-run) | [Wall Kick](#dodge) | An [Exosuit](Exosuit.md) with a Module Coil in the boots | "Somebody who kicks off walls could fly off iron ones in these." |
| [Cold Snap](#cold-snap) | [Steam Burst](#afflict) | An [Exosuit](Exosuit.md) with a Module Heat Pump in the chest | "Somebody who makes steam could freeze a wet foe with this." |
| [Heat Sink](#heat-sink) | [Grit Teeth](#tank) | An [Exosuit](Exosuit.md) with a Module Heat Pump in the chest | "Somebody who can take a beating could drink fire with this." |
| [Cold Barrel](#cold-barrel) | [Walking Fire](#pressure) | An [Exosuit](Exosuit.md) with a Module Heat Pump in the chest | "Somebody who shoots on the move could keep a barrel cool with this." |
| [Mist](#mist) | [Share Dose](#rally) | An [Exosuit](Exosuit.md) with a Module Dispenser in the chest, or an [Exo Bracer](Exo_Bracer.md) with one | "Somebody who shares a dose could share it with everyone with this." |
| [Slick](#slick) | [Pocket Sand](#dodge) | An [Exosuit](Exosuit.md) with a Module Dispenser in the chest, or an [Exo Bracer](Exo_Bracer.md) with one | "Somebody who throws sand in eyes could grease the floor with this." |
| [Needle](#needle) | [Quiet Kill](#finisher) | An [Exosuit](Exosuit.md) with a Module Dispenser in the chest, or an [Exo Bracer](Exo_Bracer.md) with one | "Somebody who kills quietly could do it with a needle." |
| [Cloud](#cloud) | [Panic](#afflict) | An [Exosuit](Exosuit.md) with a Module Dispenser in the chest, or an [Exo Bracer](Exo_Bracer.md) with one | "Somebody who spreads panic could spread worse with this." |
| [Drip](#drip) | [Rising Tempo](#pressure) | An [Exosuit](Exosuit.md) with a Module Dispenser in the chest, or an [Exo Bracer](Exo_Bracer.md) with one | "Somebody who never stops hitting would never stop drinking with this." |
| [Cloud Nine](#cloud-nine) | [Scar Tissue](#rally) | An [Exosuit](Exosuit.md) with a Module Dispenser in the chest, or an [Exo Bracer](Exo_Bracer.md) with one | "Somebody who knew how could carry a healing cloud into a fight with this." |
| [Shield Surf](Combat.md#shield-surf) | [Slide](#dodge) | A shield in either hand | "Somebody quick on their feet could ride this." |
| [Snowplow](#snowplow) | Shield Surf | A shield in either hand | "Somebody surfing on this could take everyone along." |
| [Discus](#discus) | [Throw](#heavy) | A shield in either hand | "A brawler could throw this." |
| [Grind](Combat.md#shield-surf) | Shield Surf | A shield with a metal rim, in either hand | "Somebody who knew how could ride a handrail with this." |
| [Springboard](#springboard) | [Step In](#rally) | A shield in either hand | "Somebody who knew how could throw a friend over a wall with this." |
| [Bank Shot](#bank-shot) | [Coin Flip](#finisher) | A shield in either hand, with a gun or a weapon to throw | "Somebody who knew how could bounce one shot off a shield through every marked foe with this." |
| [Toro](#toro) | [Challenge](#parry) | A worn [cloak](Accessories.md#cloak) | "Somebody good at parrying could make a bull of a foe with this." |
| [Empty Coat](#empty-coat) | [Afterimage](#dodge) | A worn [cloak](Accessories.md#cloak) | "Somebody hard to hit could leave this standing in their place." |
| [Updraft](#updraft) | [Quake Leap](#afflict) | A worn [cloak](Accessories.md#cloak) | "Somebody who knew how could rise on the heat of a fire with this." |
| [Kite](#kite) | [Vault](#dodge) | A worn [cloak](Accessories.md#cloak) | "Somebody who knew how could glide with this." |
| [Sun Flash](#sun-flash) | [Stare Down](#parry) | A bright shield in either hand or a bright worn chestplate | "Somebody good at parrying could throw the sun with this." |
| [Return Salvo](#return-salvo) | [Answer](#parry) | A suit [gun mount](Exosuit.md#gun-mounts) with a gun in it | "Somebody who knew how could answer a parry with every gun they carry with this." |
| [Broadside](#broadside) | [Planted](#heavy) | A suit [gun mount](Exosuit.md#gun-mounts) with a gun in it | "Somebody who knew how could fire every gun at once with this." |
| [Split Fire](#split-fire) | [Double Booked](#finisher) | A suit [gun mount](Exosuit.md#gun-mounts) with a gun in it | "Somebody who knew how could shoot at several marked foes at once with this." |
| [Scissor](#scissor) | [Bind](#parry) | [Exo Gloves](Exosuit.md#exo-gloves) with a [Module Blade](Exosuit.md#blades) | "Somebody who knew how could catch a weapon between two blades with this." |
| [Mincer](#mincer) | [Flurry](#pressure) | [Exo Gloves](Exosuit.md#exo-gloves) with a [Module Blade](Exosuit.md#blades) | "Somebody who knew how could have their blades follow every blow with this." |
| [Reaper](#reaper) | [Slide](#dodge) | [Exo Gloves](Exosuit.md#exo-gloves) with a [Module Blade](Exosuit.md#blades) | "Somebody who knew how could mow down a crowd at the ankles with this." |
| [Overdrive](#overdrive) | [Frenzy](#pressure) | Powered [Exo Gloves](Exosuit.md#exo-gloves) | "Somebody who knew how could run their suit gloves far past what they were made for with this." |
| [Warm Body](#warm-body) | [Afterimage](#dodge) | An [Exosuit](Exosuit.md) with a Module Mask in the chest | "Somebody who knew how could send heat seekers after a copy with this." |
| [Jump Lead](#jump-lead) | [On Your Feet](#rally) | An [Exosuit](Exosuit.md) with a [battery](Battery.md) in it | "Somebody who knew how could top up a friend in the middle of a fight with this." |
| [Pogo](#pogo) | [Quake Leap](#afflict) | Boots with a Module Spring | "Somebody who knew how could bounce from foe to foe with this." |
| [Spring Heel](#spring-heel) | [Kick](#pressure) | Boots with a Module Spring | "Somebody who knew how could turn a long drop into a kick with this." |
| [Pinball](#pinball) | [Wall Kick](#dodge) | Boots with a Module Spring | "Somebody who knew how could bounce from wall to wall with this." |
| [Rodeo](#rodeo) | [Grab](#tank) | Boots with [spurs](Armor.md#fittings) | "Somebody who knew how could ride a beast into its friends with this." |
| [Ice Line](#ice-line) | [Slide](#dodge) | Boots colder than freezing | "Somebody who knew how could freeze a path across water with this." |
| [Blast Jump](#blast-jump) | [Quake Leap](#afflict) | Boots with a hard sole or plating, and an explosive in either hand | "Somebody who knew how could jump on an explosion with this." |
| [Cling](#cling) | [Wall Kick](#dodge) | Talons, clawed gloves or an ice axe | "Somebody who knew how could hang on a wall with this." |
| [Kickback](#kickback) | [Vault](#dodge) | A loaded [gun](Guns.md) with a strong kick | "Somebody who knew how could fly backward on a gunshot with this." |
| [Emplacement](#emplacement) | [Planted](#heavy) | A [gun](Guns.md) with a bipod | "Somebody who knew how could leave a gun behind and fire it from somewhere else with this." |
| [Crossfire](#crossfire) | [Flurry](#pressure) | A one-handed [gun](Guns.md) in each hand | "Somebody who knew how could empty two pistols into a crowd while on the move with this." |
| [Pole Vault](#pole-vault) | [Vault](#dodge) | A weapon with a long haft, or a [staff](Staff.md) | "Somebody who knew how could vault a wall with this." |
| [Skewer](#skewer) | [Barge](#tank) | A long thrusting weapon | "Somebody who knew how could run a foe through and carry it into a wall with this." |
| [Rotor](#rotor) | [Whirl](#afflict) | A weapon with a wide head | "Somebody who knew how could hang in the air like a spinning seed with this." |
| [Follow the Blade](#follow-the-blade) | [Leave It In](#heavy) | A melee weapon with an ender pearl pommel, or a melee weapon or staff with xenium in it | "Somebody who knew how could step to wherever their weapon went with this." |
| [Toll](#toll) | [Discharge](#parry) | A weapon guard or shield of bronze or bell metal | "Somebody who knew how could ring a parried blow out like a bell with this." |
| [Lightning Rod](#lightning-rod) | [Discharge](#parry) | A rod, or a weapon head or staff, that conducts well | "Somebody who knew how could call the lightning down and keep it with this." |
| [Burrow](#burrow) | [Slip Through](#dodge) | A drill | "Somebody who knew how could tunnel under a foe with this." |
| [Through the Floor](#through-the-floor) | [Pile Driver](#heavy) | A pick or mining hammer | "Somebody who knew how could drop through the floor onto whoever is below with this." |
| [Grave](#grave) | [Undermine](#afflict) | A shovel | "Somebody who knew how could bury a foe to the waist where they stand with this." |
| [Fan](#fan) | [Smoke Step](#dodge) | A shield, shovel or broad hammer | "Somebody who knew how could sweep a cloud of gas back where it came from with this." |
| [Fungo](#fungo) | [Home Run](#heavy) | A charge in the off hand and a weapon in the main hand | "Somebody who knew how could bat a grenade across a field with this." |
| [Powder Keg](#powder-keg) | [Uproot](#afflict) | A charge or explosive block in either hand | "Somebody who knew how could throw a lit keg at a crowd with this." |
| [Chain Reaction](#chain-reaction) | [Flashpoint](#afflict) | A charge or explosive block in either hand | "Somebody who knew how could set off every explosive in the room at once with this." |
| [Spill](#spill) | [Whirl](#afflict) | A bucket or tank of liquid | "Somebody who knew how could throw a bucket of anything over everyone around them with this." |
| [Tripline](#tripline) | [Undermine](#afflict) | String, rope or wire in either hand | "Somebody who knew how could string a line across a doorway for the next one who runs in with this." |
| [Spotlight](#spotlight) | [Challenge](#parry) | A lamp in hand, on your helm or on your pack | "Somebody who knew how could pin a foe in a beam of light with this." |
| [Everything Must Go](#everything-must-go) | [Medley](#pressure) | A [backpack](Backpack.md#fittings) with a bandolier | "Somebody who knew how could throw everything they have with this." |
| [Resupply](#resupply) | [With Me](#rally) | A [backpack](Backpack.md#fittings) with a bandolier, or a worn [quiver](Accessories.md#quiver) | "Somebody who knew how could keep a whole line shooting with this." |
| [Muster](#muster) | [Pick on Me](#tank) | A horn, bell or [instrument](Accessories.md#instrument), held or worn | "Somebody who knew how could call their friends to the fight with this." |
| [Listen](#listen) | [Size Up](#finisher) | Worn armor or a cloak with [sculk](Sculk.md) in it | "Somebody who knew how could hear a foe move behind a wall with this." |
| [Toboggan](#toboggan) | [Slide](#dodge) | None | none |

The casts opened by a Module Thruster burn stamina, fuel from your pack and the suit's charge, with the [Jet flight](Exosuit.md#jet-flight) switch on or off. The suit needs a battery bay. With no power, nothing to burn or no air to burn it in, the cast is refused at no cost. Rocket Uppercut, Scorch, Air Step and Afterburner are also refused while you are staggered, riding or in a liquid.

The thrusters in the chest and the boots add their lift together, and a thruster in the legs adds none. A single thruster is weaker than a pair. The heavier you are, the slower you move, and thin air at height gives less thrust.

### Rocket Uppercut

A held cast: an [Uppercut](#heavy) that, once it lands, carries you and the body up on the suit's thrusters for as long as you hold the key. You lean the way you look. It costs 25 stamina, then 30 a second while you climb, and burns fuel and charge as [Jet flight](Exosuit.md#jet-flight) does. The Jet flight switch can be off.

- The heavier you and the body are together, armor included, the slower you climb. A pair too heavy to lift gets a plain Uppercut, as does letting go before the blow lands.
- The climb ends when you let go, run out of stamina, fuel or charge, overheat the suit, are staggered, hit a ceiling, enter water or lava, or fire another cast, such as [Slam](#afflict) or [Home Run](#heavy).
- A player slips free after 1 second. Someone [Unmoved](#tank) cannot be carried.
- Nothing breaks your fall: land with your own means.

It leaves the body airborne.

### Scorch

A held cast, only in the air: you hover, drifting the way you look, and burn what is up to 6 blocks below you. It costs 15 stamina, then 6 a second. Rearms on a timer.

- Bodies under you are seared again and again. [Allies](Combat.md#allies) are not.
- Flammable blocks catch fire, your own wooden roof included. Snow and ice melt, and plain ice leaves water. A claim can refuse the fires and the melting.
- The suit heats in its own exhaust. A cool suit cuts out after about 9 seconds and you drop.
- A single or weak thruster sinks slowly while it burns.
- It ends when you let go, land, run out of stamina, fuel or charge, are staggered or enter a liquid.

### Air Step

A cast, only in the air: a burst of thrust carries you about 5 blocks sideways, the way you are moving, or to your right if you are not moving. It costs 20 stamina.

- It works once until you land, touch water, climb a ladder or mount something, or until a [Rocket Uppercut](#rocket-uppercut) lands.
- You can still be hit during it, and the fall afterward hurts as usual.
- A wall stops you.

### Afterburner

A held cast: a charge that goes on until you hit a wall, turning slowly toward where you look. It costs 25 stamina, then 20 a second. Rearms on a timer.

- You carry the body you are holding, or the first one you meet that you can lift. Others you meet while carrying are struck aside.
- A body too heavy to lift, or someone [Unmoved](#tank), is struck as [Barge](#tank) strikes and ends the charge. A player with [Catch](#tank) can stop you.
- At a wall, the carried body is staggered and hurt by your speed. An ally, or a player you may not harm, takes neither.
- A player slips free after 1 second, which ends the charge. A creature stays held for the whole charge.
- Off an edge, you lose very little height.
- It also stops when you let go, run out of stamina, fuel or charge, overheat the suit, are staggered or enter a liquid.

### Exhaust Seal

A cast: your exhaust closes a wound, with no hot piece in hand. It heals six hearts to the hurt ally or villager you look at within 3 blocks, and otherwise to you. It costs 15 stamina. Rearms on a timer.

- Whoever is healed takes the burn: two hearts, then fire for about 4 seconds. Fire resistance prevents it, and armor that cuts fire damage softens it.
- It is refused on a wound of two hearts or less, unless the hurt one is immune to fire or has fire resistance.

### Skim

Hold the key while you slide or run fast to skate over water and other liquids, lava excepted. Your thrusters burn a little. Slow to a walk and you sink.

### Dogfight

Cast at a body in the air or above you. Your thrusters carry you to it and hang you beside it while your blows keep landing, and it stays up too.

### Meteor

Cast from well above a body you have marked to dive on it under thrust. The higher you start, the harder you hit. A miss costs you half the fall. Needs marked.

### Backblast

A burst of exhaust sends incoming shots back the way they came, and throws off and burns those close by.

### Long Ball

Cast at an ally to hurl them far with your thrusters. They take no harm from the fall, and can sneak to come straight down.

### Winch casts

Eleven casts run a line from a powered winch: a [Module Winch](Exosuit.md#upgrade-modules) in an exosuit's chest or in an [Exo Bracer](Exo_Bracer.md). A [Line Launcher](Bracer_Fittings.md#line-launcher) or a [grapple](Grapple.md) does not open them.

- They cost stamina and the winch's charge. A suit's chest winch also heats the suit; a bracer's has no heat. With no power the cast is refused at no cost.
- They are refused while you are staggered or riding.
- Where one body is drawn to another, the lighter one moves.
- A line does not reach through walls. You have one out at a time: a new one lets the last go, and a winch cast ends a Reel in progress.
- A [utility blade's right-click](Tools_and_Weapons.md#blade-shapes), [Break Free](#tank) and [On Your Feet](#rally) take a line off a body.
- The reaches below are for the strongest winch line. A weaker line material reaches less.

### Reel In

Draws the foe you look at, up to 10 blocks off, into your hands as a [Grab](#tank) does. One heavier than you, or one riding or ridden, brings you to it, and you hold nothing. One lighter than you but too heavy to grab lands at your feet. It is refused while your hands are full. It costs 20 stamina. Rearms on a timer. Leaves pinned.

### Wrecking Ball

A held cast, with a foe in your hands: the body goes out on the line and swings round you, faster over 3 seconds, striking everyone near. Its mass and speed set how hard it hits. You are slow while it swings. It costs 25 stamina, then 10 a second. Rearms on a timer.

- Let go and the body flies where you look. A creature is thrown that way by itself after 3 seconds.
- A wall stops the body, hurts it and ends the swing.
- A player slips free after 1 second in all, counting the time you held them before the cast.
- A weak winch swings a heavy body slower.

It leaves the body airborne.

### Slingshot

Hooks a body up to 8 blocks off and swings you half round it. You leave with the speed you came with, so run first. A wall ends the swing. It costs 20 stamina. Rearms on a timer.

### String Up

Cast at a body you have marked, up to 12 blocks off, with something solid up to 8 blocks above it. The line goes over that and hoists the body, which hangs pinned for 5 seconds (a player for 1). At the end it is hauled to the top and falls. One too heavy for the winch only stumbles. Breaking the block it hangs from drops it. It costs 25 stamina. Rearms on a timer. Leaves pinned.

### Chain Gang

Ties the foe you look at, up to 10 blocks off, to the foe nearest it, within 8 blocks and in its sight. For 8 seconds (3 with a player) the two stay within 4 blocks of each other, and throwing one drags the other. [Spread](#afflict) passes along the line while they can see each other. A tied player cuts it by striking the other end. It costs 25 stamina. Rearms on a timer.

### Rescue Line

Pulls the ally, villager or golem you look at, up to 10 blocks off, out to you, and they take no fall damage. One heavier than you brings you to them. It costs 20 stamina. Rearms on a timer.

### Disarm

Within 2 seconds of parrying a blow struck by hand, takes the weapon out of the attacker's hands, up to 8 blocks off. It costs 20 stamina. Rearms on a landed parry.

- A creature loses the weapon for good. It comes to you only as often as the creature would have dropped it, and otherwise breaks.
- A player's weapon goes into their pack and cannot be used for 3 seconds. With a full pack it stays in their hand, unusable for that time.

### Pendulum

Hold the key while you look at a block above you. Your line catches it and you swing. Let go to fly off with all your speed.

### Zipline

Cast at a far block to string your line from where you stand. For 8 seconds you, and any ally who jumps up to it, ride toward that block, faster downhill. Sneak to drop off.

### Harpoon

With a barbed weapon in your main hand, throw it into a body on your line. Cast again to pull, and the lighter of you comes to the other. A player can be pulled once. After 8 seconds, or if the line is cut, the weapon comes back.

### Tow

Cast at an ally to offer them a line. If they jump, or look at you and move, they are pulled along behind you for 8 seconds. Sneaking lets go.

### Coil casts

Six casts work through a [Module Coil](Exosuit.md#upgrade-modules): Rail Run through the one in the boots, the other five through the one in the chest. The Electromagnet and Mag boots switches can be off.

- They cost stamina and the suit's charge, and heat the suit. With no charge, or with the suit cut out by heat, the cast is refused at no cost.
- They are refused while you are staggered or riding.
- The core's metal sets how hard Lodestone pulls, Slow Cooker burns, Jolt shocks, Railcoin hits and Rail Run throws. So does the module's wiring: an iron or steel core on four turns of copper wire gives full strength. A copper core, or a single turn of wire, gives half.
- A long core lets Lodestone, Slow Cooker and Rail Run reach farther. A short one makes Lodestone and Rail Run pull harder.

### Lodestone

Drags every foe within about 10 blocks who wears iron, steel or other magnetic armor to you, harder the more they wear. Creatures made of metal, such as iron golems, are taken too. It costs 25 stamina. Rearms on a timer.

- One heavier than you drags you to it instead.
- A player is dragged for 1 second at most.
- Whoever it takes counts as hit by you for [Pick on Me](#tank).
- [Allies](Combat.md#allies) and anyone [Unmoved](#tank) stay where they are.
- Leather, or armor of a metal no magnet holds, gives it nothing to grip.

### Slow Cooker

A held cast, up to 4 seconds, on one body in metal armor within about 8 blocks. The metal heats and burns the wearer, from half a heart a second up to two hearts a second with a full iron set and an iron-cored coil. It costs 15 stamina, then 5 a second. Rearms on a timer.

- The more metal they wear, the harder it burns. Iron and steel heat most, gold and other metals less, and a bare body or leather not at all.
- Armor does not reduce the burn. It goes on for about 3 seconds after you stop, fading.
- Taking the armor off stops it.
- Keep looking at the body: after half a second out of your sight or reach, the hold ends.
- It does not work on someone [Unmoved](#tank).

### Jolt

A shock from your coil, up to 4 blocks. It needs a cell in the module. It costs 15 stamina. Rearms on a timer.

- On an ally, villager or unowned golem you look at who is staggered, it ends the stagger. A player also gets 30 stamina back.
- On a foe it does a small damage that armor does not stop, and staggers one who is wet.

### Railcoin

Fires a metal [coin](Lathe.md) from your pack where you look. The coin is gone. It costs 20 stamina. Rearms on a timer. Leaves marked.

- Iron, nickel and other magnetic metals leave fastest, then good conductors such as copper and gold.
- A heavier coin hits harder.

### Catch Field

A held cast, up to 2 seconds: tridents, and iron or steel bullets, arrows and thrown weapons, that come at you from ahead stop in the air. Let go, or wait out the 2 seconds, and they fly where you look at the speed they came. You walk slowly. It costs 15 stamina, then 5 a second. Rearms on a timer.

- Each shot stopped costs charge by how hard it hits. If the charge runs out, or you are staggered or roll, they fall.
- Lead, copper and stone shot, and plain flint arrows, pass through.
- A caught explosive shell keeps its fuse running.
- A weapon or trident a player threw stays theirs.

### Rail Run

Near an iron or steel block, the coil in your boots throws you off it, about twice as far as a [Wall Kick](#dodge). It takes the block you look at within about 3 blocks, or else one underfoot or beside you. It costs 15 stamina. Rearms on a timer.

- Off a floor it throws you up and ahead.
- Each block throws you once until you land.
- The throw cancels the fall you have built up.
- It is refused while you are [Unmoved](#tank).

### Heat pump casts

Three casts run on a [Module Heat Pump](Exosuit.md#upgrade-modules) in an exosuit's chest.

- They cost stamina and the suit's charge, and heat the suit. With no charge, or with the suit cut out by heat, the cast is refused at no cost.
- The pump's strength sets how long Cold Snap holds, how hot it leaves a weapon, how much Heat Sink takes and how fast Cold Barrel cools. A heat pump of a good heat conductor on four turns of copper wire gives full strength. A finer one adds up to half again to the weapon's heat, Heat Sink's room and Cold Barrel's cooling.

### Cold Snap

Your heat pump draws the heat out of the body you look at, up to 6 blocks off, and puts out any fire on it. It costs 20 stamina. Rearms on a timer.

- A dry body is slowed for 3 seconds.
- A wet one freezes where it stands for 2 seconds (a player for 1) and stays wet. It is left pinned.
- The heat goes into the metal weapon in your hand, which is then hot enough for [Steam Burst](#afflict). It goes into your suit if you hold no metal weapon or the weapon is already that hot.
- A body immune to freezing, or someone [Unmoved](#tank), is refused at no cost.

### Heat Sink

For up to 10 seconds, fire, lava and scalds heat your suit and do you no damage. Cast again to blast what it took out ahead as a scalding cone 5 blocks long. It costs 20 stamina; the second cast is free. Rearms on a timer.

- A full-strength pump takes about 10 hearts of burning, and the cone deals four fifths of what it holds.
- It also goes off by itself when it is full, when the 10 seconds end, or when the suit loses power or overheats.
- The cone burns everyone in it, friends included.
- The blast takes the heat it stored back out of the suit, less what the suit has already shed.

### Cold Barrel

Cast with a gun in your hand. Until your combo drops, each hit you land draws about a third of the gun's heat off and puts some of it into your suit. You have 5 seconds to land the first hit. It costs 15 stamina. Rearms on a timer.

### Dispenser casts

Six casts run on a powered [Module Dispenser](Exosuit.md#upgrade-modules), in an exosuit's chest or in an [Exo Bracer](Exo_Bracer.md). A bracer needs no suit.

- They cost stamina and charge. A suit's chest dispenser also heats the suit. With no power the cast is refused at no cost.
- They use a [potion](Brewing_Stand.md) from your pack, the off hand first, and give the glass bottle back. A dud or faded potion is passed over.
- They take a whole bottle whatever the dispenser's dose setting. With no full bottle left, they use what remains of one already opened.

### Mist

One bottle is split evenly between you and every [ally](Combat.md#allies) in sight within 5 blocks. Up to five of you get a full dose each; with more, each gets less. It costs 20 stamina. Rearms on a timer.

### Slick

For 3 seconds you leave a trail on the ground behind you. Each part of it lasts 8 seconds. It uses the first potion or oil in your pack, the off hand first. It costs 15 stamina. Rearms on a timer.

- A potion trail doses anyone else who steps in it, friend or foe, until the bottle is used up.
- An oil trail makes foes who walk on it slip, stagger and slide on. [Allies](Combat.md#allies) and anyone [Unmoved](#tank) keep their footing.
- Fire, or a burning body, lights an oil trail. The flame runs along it for a few seconds and burns anybody on it, you included.
- Oil means any thick liquid that burns slowly, such as crude oil, heavy oil, diesel, soybean oil, bone oil or soul oil. Kerosene is too thin, and nitroglycerin burns too fast.
- A trail takes a quarter of a bucket of oil, and less makes a shorter one. A vanilla-style bucket, which cannot pour a part, is emptied whole.

### Needle

A whole bottle goes into an unaware body within 3 blocks, lasting up to three times as long as a dose. The body does not notice. It costs 20 stamina. Rearms on a timer. Needs unaware.

### Cloud

A bottle is blown out as a cone of vapor 6 blocks long. It hangs for 4 seconds, drifting the way you blew it, and doses everyone in it, you included. A wall cuts it short. It costs 20 stamina. Rearms on a timer.

### Drip

Until your combo drops, each hit you land gives you a sip of potion, an eighth of a bottle. You have 5 seconds to land the first hit. It ends when you run out of potion or charge. It costs 15 stamina. Rearms on a timer.

### Cloud Nine

A bottle from your pack becomes a cloud that follows you for 8 seconds. You, your allies and any foe inside get small doses of it.

### Toro

A held cast, with a worn cloak: hold the cloak out for up to 2 seconds. You walk slowly and cannot strike. The first foe who strikes you by hand or charges into you runs through the cloak and out behind you, does no damage and is blind for 2 seconds (a player for 1). It costs 15 stamina, then 5 a second. Rearms on a timer. Leaves unaware.

- The cloak takes some wear for each foe it turns.
- Arrows, bullets, blasts and spells still hit you.

### Empty Coat

A cast, with a worn cloak: your cloak comes off and stands where you are for 8 seconds, and whatever was after you attacks it. It costs 20 stamina. Rearms on a timer. Leaves unaware.

- Blows wear the cloak but never break it.
- Right-click it to take it back early.
- After 8 seconds it drops. It also drops if you die, log out or leave the dimension.
- A dropped cloak does not despawn, and for 1 minute only you can pick it up. Picking it up puts it back on if your cloak slot is empty.

### Updraft

Hold the key over fire, lava, a lit campfire, magma or a burning body and your cloak carries you up. The higher you are above the heat, the weaker the lift. You can steer a little by looking.

### Kite

Hold the key in the air to fall slowly and glide the way you look. You keep your speed and lose a little of it over time. You cannot attack while you glide.

### Sun Flash

A cast, by day under open sky: a shield or chestplate of bright metal throws the sun into the eyes of everyone in a cone ahead. They are blind for 2 seconds (a player for 1), and the undead catch fire, helmet or shade or not. [Allies](Combat.md#allies) are not affected. It costs 20 stamina. Rearms on a timer. Leaves unaware.

- Bright metals include aluminum, brass, gold, silver, nickel, chromium, electrum, zinc and platinum. Mirror glass also works. Iron and steel are too dull.
- A [smear](Combat.md#sticky-springy-and-hot-gear) on the shield or chestplate stops it.
- It reaches 10 blocks under a high sun and less under a low one. Rain stops it.

### Discus

A cast, with a shield: throw the shield itself. A heavier shield and a harder rim hit harder. It costs 25 stamina and 1 wear on the shield. Rearms on a timer. Leaves staggered.

- A shield drops at the first body or wall it meets. For 1 minute only you can pick it up, and it does not despawn.
- A springy one (a slime or rubber face or coat) that hits something hard, such as stone or iron plate armor, bounces off. It goes for another foe within 8 blocks, if there is one, and flies back to the hand it left.
- It cannot be thrown while you ride it.

### Snowplow

A cast, while you [Shield Surf](Combat.md#shield-surf): tip the shield's nose up. For 4 seconds up to four bodies you ride into are carried in front of you, and each slows you by its weight. They fly off ahead when the 4 seconds or the ride ends. It costs 20 stamina. Rearms on a timer. Leaves staggered and airborne.

- A body too heavy to ram still stops you, as does someone [Unmoved](#tank).
- A player slips free after 1 second.

### Springboard

Hold while crouched, shield overhead. An ally who lands on your head or jumps off it is thrown high the way they were going and takes no harm from that fall. It works for up to three allies each time.

### Bank Shot

With a shield and a gun or a weapon to throw, your next shot within 3 seconds skips off the shield into a marked foe in sight, then carries on to up to three more marked foes. Needs marked.

### Suit casts

These run on [Exosuit](Exosuit.md) fittings.

### Return Salvo

Within 2 seconds of a clean parry, every gun on your mounts fires at whoever you parried. Rearms on a landed parry.

### Broadside

Every gun on your mounts fires at once where you look, and the recoil throws you backward. While [Planted](#heavy) holds, you stand your ground.

### Split Fire

Each gun on your mounts fires at a different marked body you can see, and guns left over share them. The marks stay. Needs marked.

### Scissor

Cast just after parrying a blow struck by hand. Your suit blades lock their weapon and wear down whichever edge is softer. An empty hand is only staggered. Rearms on a landed parry. Leaves staggered.

### Mincer

For 5 seconds, or as long as your combo holds, your suit blades strike again after each melee blow you land.

### Reaper

You slide with your blades at ankle height. Everything you pass is cut once and its legs are slowed for 2 seconds. Leaves staggered.

### Overdrive

Your powered suit gloves raise your attack speed until the battery runs out or the suit overheats. The suit heats up while they run. Cast again to stop.

### Warm Body

You leave a warm copy of yourself and turn cold. Creatures and thermal sights are drawn to the copy. It uses suit power. Leaves unaware.

### Jump Lead

Hold while looking at an ally close by. Charge flows from your suit battery into their suit, bracer or charged gear, and a little is lost as heat.

### Boot and claw casts

### Pogo

Hold the key: every landing throws you up again and shakes those close by. Let go of sneak just as you land to bounce higher. Two misses in a row end it. You take no fall damage while it runs.

### Spring Heel

While the cast is in a slot, your sprung boots keep the height of your last fall for 10 seconds, and a fall while one is kept hurts half as much. The cast is a kick that releases it all, harder and farther for a higher fall.

### Pinball

For 6 seconds each wall kick is a fifth faster than the last, up to double, and you can kick again without landing.

### Rodeo

Hold at a creature bigger than you to climb on and steer it by looking. It attacks what it meets and soon throws you off, sooner if it is strong. Players, bosses and other players' pets cannot be ridden.

### Ice Line

Hold the key while you slide or run and water under and ahead of you freezes. The ice melts again by itself, within half a minute. Any armor boots are cold enough in a snowy place. Elsewhere chilled boots warm up in a second or two, unless a material in them is cold of itself, such as cursium.

### Blast Jump

With a charge or other explosive in either hand, one goes off under your boots and throws you high. Your sole takes most of the hurt, and a harder sole takes more of it. Bodies close by are hurt and knocked away. No blocks break.

### Cling

Hold the key beside a wall in the air to hang on it. Jump to kick off, or let go to drop. Hanging drains stamina slowly. Glass, ice and other slick faces do not hold you.

### Gun casts

### Kickback

Cast in the air to fire your gun where you look. The recoil throws you the other way. A bolt action or automatic rifle kicks hard enough; a light carbine does not.

### Emplacement

Sets your bipod gun down. Hold attack or use and it fires from there wherever you look, using what is loaded in it. Cast again to take it back. It comes back by itself after 20 seconds or if you go more than 24 blocks away.

### Crossfire

For 3 seconds both guns fire by themselves at the nearest foe in sight while you slide, vault, run or fall, using what is loaded in them. Standing still on the ground ends it.

### Weapon and tool casts

### Pole Vault

Cast at a run to plant your weapon and go up and over, keeping your speed. A longer haft takes you higher.

### Skewer

You charge with your point out. The first body you meet is carried along on it for up to 14 blocks or 2 seconds. At a wall it is pinned for 3 seconds (a player for 1) and hurt by your speed. A body too heavy to carry stops you and takes the blow. Leaves pinned.

### Rotor

Hold the key in the air to whirl your weapon overhead. You sink slowly, drift where you look, and strike bodies beside you with each turn.

### Follow the Blade

Cast while your thrown or lodged weapon is out to go straight to it and take it back in hand. You take no fall damage on the way. A [pommel](Composed_Parts.md) of an ender pearl or a [Synthetic Pearl](Synthetic_Pearl.md) is enough. Xenium is a [Thaumaturge](Mod_Thaumaturge.md) material.

### Toll

Cast after a parry has banked a blow for [Discharge](#parry). It rings out all around as sound, through walls, staggering foes more the closer they are. Creatures hear it. Leaves staggered.

### Lightning Rod

Hold in a thunderstorm under open sky. After 2 seconds lightning strikes you. It does you no harm, and counts as a parried blow that you can give back. The point has to conduct at least half as well as copper.

### Burrow

Cast on soft ground to go under for up to 2 seconds, unseen and safe from blows, and unable to strike, shoot, cast or use anything yourself. You move where you look, and come up under the nearest body, throwing it into the air. Stone ends the dig early.

### Through the Floor

You break the floor under you, three blocks wide, and drop through onto whoever is below, up to three floors or 8 blocks. Only what your tool can mine breaks, and it wears the tool and drops as mining does.

### Grave

Cast at a foe within 4 blocks standing on soft ground. They sink to the waist and are pinned for 3 seconds (a player for 1). In sand, gravel, mud or snow they keep sinking and choke. The ground is not changed. Leaves pinned.

### Fan

One sweep of a broad face drives smoke, gas, vapor, fire and light bodies ahead of you, up to 6 blocks away.

### Thrown and carried casts

### Fungo

You toss the charge from your off hand up and bat it where you look. A heavier weapon sends it farther. It goes off by its own fuse, and one charge is used up.

### Powder Keg

You light the charge or block of explosive in your hand and hurl it. It explodes as it normally would, and one is used up.

### Chain Reaction

Everything explosive within 8 blocks goes off, nearest first, whether it is yours or theirs, along with flammable vapor. Charges, primed blocks, creepers, grenades and gas all count. Nothing you carry is used. A placed explosive goes off only where you could break it.

### Spill

You whirl a measure of liquid out of your bucket or tank in a ring 4 blocks wide. It does what that liquid does on touch: water wets and puts out fire, molten metal burns, oil leaves the ground slick. No liquid is placed, and a bucket is emptied.

### Tripline

Stretches a line to a block you look at within 10 blocks. It lasts 20 seconds and trips the first three foes who run through it; sneaking or walking foes pass. You can have one line at a time. Leaves staggered.

### Spotlight

Hold to shine a beam 14 blocks long where you look. Foes in it are blinded and outlined for you and your allies. Leaves marked.

### Pack, horn and armor casts

### Everything Must Go

You throw one of each thing you can throw from your hotbar, one after another where you look. Pearls stay put.

### Resupply

For 10 seconds, allies close by with no rounds or arrows of their own take them from your hotbar, bandolier and quiver as they reload or shoot.

### Muster

You sound your horn or bell. For 10 seconds allies in earshot see where you are, and every foe you hit is marked for them. Creatures hear it. Leaves marked.

### Listen

Hold while standing still to see everything that moves within 20 blocks, even through walls, and mark the foes. Moving ends it. While you listen, sculk sensors and wardens nearby can hear your heart. Leaves marked.

### Toboggan

Hold the key by a staggered body to ride it along the ground, steering by looking. The ground hurts it the farther you go, and a wall hurts it the faster you go. A player throws you off after 1 second. Needs staggered.

## Heavy and light weapons

Some skills need a heavy weapon or a light one. Every melee weapon is one of the two, set by its weight and reach: more of either makes it heavier. Guns, bows and crossbows are neither.

- **Heavy:** iron and diamond axes, most netherite axes, the mace.
- **Light:** stone tools, most metal swords other than gold ones, bare hands.
- Pickaxes fall on either side.

## Fight states

Moves and the world leave eight **fight states** on bodies: **staggered**, **pinned**, **airborne**, **marked**, **unaware**, **braced**, **hot** and **disordered**. Some skills leave a state, some need one, and a skill that needs a state can **use it up**. A skill that uses up a state your own skill left in the last 5 seconds refunds half its stamina. Styles combine through them: a Tank grab leaves a body pinned, a Heavy throw needs a body that is staggered, airborne or held, Home Run needs one that is airborne and Pile Driver one that is staggered or airborne. Chaining skills adds no damage by itself. Damage bonuses from different skills and modifiers (Opening, Exploit, Known Quarry, Planted, Riposte, Banked, Duelist, Low Guard, High Ground, Drifter) add up; they do not multiply each other. A player is staggered for 1 second at most and then cannot be staggered for 1 second; a weaker stagger does not cut a longer one short. Skills act on other players only where player fighting is on. A cast that finds no body in the state it needs says so above the hotbar.

World sources:

- Cobweb, powder snow, sweet berry bushes and honey pin the body in them.
- A fall of two blocks or more, such as a knock off a ledge, makes a body airborne.
- Fire, lava, magma blocks and other fire damage make it hot.
- A solid block at your back braces you.
- A read from [Size Up](#finisher), a [Coin Flip](#finisher) rebound or a bank moved by Pass It On marks a creature.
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

## The styles

Hitting with a gun, off hand included, and stabbing with a fitted bayonet need no skill. Anyone can [shove or carry a vehicle](Vehicles.md#shove-and-carry).

### Tank

Holding, bracing and absorbing blows.

| Attribute | Each time | Levels | At level 20 | What it does |
| --- | --- | --- | --- | --- |
| Thick Skin | 1 more health (half a heart) | 1, 5, 9, 13, 17 | 5 health | More health. Each point of it also makes your body 4 Mu heavier. |
| Set Feet | 5% | 2, 6, 10, 14, 18 | 25% | Knockback moves you less. |
| Pack Mule | 8 Mu | 3, 7, 11, 15, 19 | 40 Mu | You carry more armor before it slows you. |
| Sure Footing | 5% | 4, 8, 12, 16, 20 | 25% | A stagger holds you less long. |

| Level | Skill | What it does |
| --- | --- | --- |
| 1 | Grab | Cast, bare-handed: take hold of what is in front. The body is pinned while you hold it. A player is held for one second whatever the glove, and a body let go of cannot be grabbed again for five seconds. Someone [Unmoved](#tank) cannot be grabbed. A worn glove gives a longer hold on creatures and lifts heavier targets. Leaves pinned. |
| 3 | Brace | While crouched you are braced: each blow from your front half is held by your mass (armor counts) against the attacker's, by 60% at most (75% with [Back to Back](#rally)) and 30% at least. Knockback from every side cannot move you. The held share goes into the attacker as stagger and wears your weapon. |
| 5 | Human Shield | A body you hold takes every blow aimed at you, for as long as you hold it. If it dies, so does the cover. |
| 7 | Grit Teeth | Every blow an attacker lands on you is lighter by a share read off worn armor (15% bare, up to 55% in full plate), for 10 stamina a blow. With less in the bar it lands whole. Falls and fire are not blows. |
| 8 | Break Free | Crouching into a Brace snaps any rope or grab someone else has on you and staggers the holder by their mass. Your own grapple is left alone. |
| 10 | Barge | Cast: lower a shoulder and charge up to seven blocks. The first body you meet is staggered by your mass (armor counts) and sent flying, faster the more you outweigh it. Holding someone, you ram with them: both masses count, and the charge goes through everyone in the way, hurting them and the one you hold. Leaves staggered and airborne. Costs 25 stamina. |
| 11 | Pick on Me | Every creature or player you hurt deals 40% less damage to everyone but you for six seconds. Each further hit starts the time again. With several fighters on one body, it counts for whoever hit it last. |
| 13 | Shield Wall | Cast, with a shield or blocking item: for three seconds, anything moving at you inside the front cone is turned back and staggered once, by its mass and speed. Leaves staggered. Costs 25 stamina. |
| 14 | Hook | Cast, with a hooked edge (a bearded axe, a war pick, a barbed point): catch the body ahead within five blocks, tear its guard down and drag it to you. It stays pinned for two seconds, half a second for a player. A heavier body drags slower. Leaves pinned. Costs 20 stamina. |
| 16 | Shake It Off | Cast: throw off fire, frost, poison, slowness and a skill's hold on your legs (such as Hamstring, Hook or Undermine), all at once. Cobweb, ropes and grabs stay. It does not fire with nothing to throw off. Rearms on a timer. Costs 20 stamina. |
| 18 | Catch | Crouch facing a charging or thrown body to stop it and hold it, as with [Grab](Combat.md#grab); a charging creature's blow does not land. A creature must be coming at about 5 blocks a second or faster. You can catch twice the weight you can grab. It does not work while you are staggered or already holding something, or against someone [Unmoved](#tank), a boss or a warden. Once every eight seconds. Leaves pinned. |
| 20 | Unmoved | Cast: for four seconds nothing moves or staggers you, and whoever strikes you up close is staggered by your mass (armor counts) over theirs. You still take the damage. No skill moves you while it lasts. Its wait starts when it ends. Leaves staggered. Costs 30 stamina. |

| Level | Modifier | Socket | What it does |
| --- | --- | --- | --- |
| 9 | Ironfoot | Footing | Weak blows neither stagger you nor knock you back. Casts that carry you do not slot or fire, and you walk 15% slower. |
| 15 | Mailed | Flow | Worn armor adds to your stamina bar, a point for each Mu up to 100. Stamina comes back 40% slower. |

### Dodge

Sidesteps, blinding, wall movement and going unseen.

| Attribute | Each time | Levels | At level 20 | What it does |
| --- | --- | --- | --- | --- |
| Running Start | 4% | 1, 5, 9, 13, 17 | 20% | A straight sprint builds up to this much more speed over three seconds. A hard turn or a stop lets it go. |
| Soft Knees | 1 block | 2, 6, 10, 14, 18 | 5 blocks | You fall further before it hurts. |
| Quiet Feet | 12% | 3, 7, 11, 15, 19 | 60% | Your steps carry less far to [sculk](Sculk.md), and creatures notice you from nearer the quieter your held weapon is (stealth 60% or more). An item above the burn line glows and gives no help. |
| Up Again | 5% | 4, 8, 12, 16, 20 | 25% | You can roll again sooner. |

| Level | Skill | What it does |
| --- | --- | --- |
| 1 | Shadow Step | Cast: a fast flanking sidestep of three or four blocks toward the blind side of the nearest thing in front, within nine blocks. A wall stops it short; a blow or bump ends it. Costs 25 stamina. |
| 3 | Slip Through | Roll through a blow and whoever struck it loses you for three seconds. Leaves unaware. |
| 5 | Pocket Sand | Cast: throw the ground at the eyes of a cone. Loose sand blinds three seconds, dirt one and a half, bare stone nothing. Targets lose you and flinch. Leaves disordered. Costs 15 stamina. |
| 7 | Slide | Crouch out of a sprint on the ground to slide about five blocks, as low as a [roll](Combat.md#roll). Shots aimed above you pass over, and hand blows from anything standing well above you miss. It has no invulnerability: low attackers, explosions and fire still hurt. Letting go of crouch, leaving the ground or hitting a wall ends it. Once every two seconds. Costs 10 stamina. |
| 8 | Vault | Cast: spring over the body in front, up to three blocks tall, and land behind it, facing its back. A creature loses you for three seconds, or until you hurt it. Leaves unaware. Costs 20 stamina. |
| 10 | Hamstring | Cast, with a [light weapon](#heavy-and-light-weapons) or bare hands: a low cut for half a full blow that takes the legs. For four seconds the body crawls and cannot jump or leap; a player gets one second. Its wait starts when that is over. Leaves pinned. Costs 20 stamina. |
| 11 | Follow-Through | Roll through a blow and your next cast within three seconds costs no stamina. Once every ten seconds. |
| 13 | Wall Kick | Tap jump in the air facing a wall, within 1.2 s of sprinting or rolling, to kick off it up and back. With the wall beside you instead, the same tap runs you along it for most of a second. Both cost hunger and reset fall distance. See [Wall Kick](Combat.md#wall-kick). |
| 14 | Friendly Fire | A blow you roll or slide away from lands on whoever is behind you, up to three and a half blocks back, or eight for a shot you roll through. Allies are passed over. The one hit blames whoever struck the blow, and its drops count as yours. |
| 16 | Smoke Step | Every roll that swallows a blow kicks up a puff of the ground's own dust or snow. For two seconds anything inside loses you and is blinded, unless at your elbow. Loose ground throws more than stone. Leaves unaware. |
| 18 | Afterimage | Roll through a blow and you leave a copy of yourself standing there. Whatever was after you goes for the copy for two and a half seconds. Leaves unaware. Rearms on a timer. |
| 20 | Vanish | Held cast: true invisibility in low light while you keep still or walk crouched. Faster movement, light or a blow you land ends it. Costs 5 stamina to start and a little each second. |

| Level | Modifier | Socket | What it does |
| --- | --- | --- | --- |
| 9 | Low Guard | Footing | Crouched blows land 25% harder. You walk 15% slower. |
| 15 | Fade | Flow | Trade blows up close with something that is after you, then get eight blocks away, and every cast is ready again. Casts on a timer rearm at half speed until you do. |

### Parry

Answering a parried blow. The [parry](Combat.md#parry) itself is open to everyone.

| Attribute | Each time | Levels | At level 20 | What it does |
| --- | --- | --- | --- | --- |
| Wind Back | 2 stamina | 1, 5, 8, 11, 15, 18 | 12 stamina | Every parry gives back stamina. |
| Light Touch | 10% | 2, 6, 9, 12, 16, 19 | 60% | Parrying wears your weapon less. |
| Hard Stop | 5% | 3, 7, 10, 13, 17, 20 | 30% | Your parries stagger longer. |
| Early Hand | 1 tick | 4, 14 | 2 ticks | The parry window of your weapon or shield is longer. |

| Level | Skill | What it does |
| --- | --- | --- |
| 1 | Challenge | Cast: ring your weapon on your guard. Every hostile within ten blocks turns on you. The weapon takes a point of wear. Costs 15 stamina. |
| 3 | Riposte | A parry marks the attacker for five seconds, and your next melee hit within 1.5 s deals half again as much. Leaves marked. Rearms on a landed parry. |
| 5 | Return Fire | A parry in its window turns an arrow or thrown thing back along its path. Bullets are too fast. Any shield parries projectiles for you. The blow wears what turned it. |
| 7 | Throwback | A parry with the off hand empty returns the attacker's stagger doubled. It needs a free hand, so no shield or second weapon. Leaves staggered. Rearms on a landed parry. |
| 8 | Staff Guard | Held cast, with a [staff](Staff.md#staff-guard): spin the staff before you. Blows, arrows and thrown things from the front count as parried, and a staff with a focus turns spells too. Bullets get through. Costs stamina while held and more for each blow it stops. You walk slowly and cannot strike while it spins. |
| 10 | Slip | A parry on the window's last tick becomes a step-through: you end up behind the attacker, and the blow costs your weapon nothing. Riposte, the mark and the stagger still happen on that parry. Rearms on a landed parry. |
| 11 | Answer | The first blow after a clean parry is blocked outright. The guard rearms only when you land a blow. |
| 13 | Pass Along | Parry a blow struck by hand while you look at another body within twelve blocks, and the blow's damage lands on that body and can stagger it. It blames whoever struck the blow. The attacker is staggered as usual. Allies are passed over. Leaves staggered. |
| 14 | Bind | Cast, within two seconds of parrying a blow struck by hand: lock weapons with whoever struck it. For three seconds you both stand fast and their blows do nothing; a player is held under a second. Your next cast breaks it. Leaves pinned. Rearms on a timer. Costs 20 stamina. |
| 16 | Stare Down | After a parry, the others after you within six blocks and in sight hold their hand-to-hand blows for a second and a half. A drawn bow is lowered, and a player facing you loses their swing charge. Creatures that spit, shoot or cast without drawing anything are not held. The one you parried is not affected, and creepers do not wait. Rearms on a timer. |
| 18 | Discharge | Cast, on the ground: the energy of the last blow you parried, within five seconds, goes into the earth and staggers everyone within five blocks by twice that. A quarter of it hurts them. Reckoning draws on the same blow, so one cast uses it up for both. Leaves staggered. Rearms on a timer. Costs 25 stamina. |
| 20 | Reckoning | Cast: the energy of the last blow you parried, within five seconds, returns through your weapon on top of a full blow at what you face, staggering it by twice that energy. Leaves staggered. Rearms on a stagger. Costs 30 stamina. |

| Level | Modifier | Socket | What it does |
| --- | --- | --- | --- |
| 9 | Reflex | Form | When you are struck or you parry, one cast in the next second and a half is free and ready, whatever it waits on. This happens at most every four seconds. Casts do nothing at any other time; held casts, Kick and Grab work as always. |
| 15 | Banked | Flow | Stamina you regain builds a bank that adds up to half again to your next melee hit or cast, all blows of that cast included. That one hit or cast empties it, whatever it was. |

### Rally

Healing, winning back lost health and covering allies.

| Attribute | Each time | Levels | At level 20 | What it does |
| --- | --- | --- | --- | --- |
| Steady Hands | 5% | 1, 5, 9, 13, 17 | 25% | Field Dressing costs less stamina. |
| Quick to Mend | 5% | 2, 6, 10, 14, 18 | 25% | Healing on you is stronger, whatever it comes from. |
| Slow to Fade | 0.3 s | 3, 7, 11, 15, 19 | 1.5 s | [Loose health](#loose-health) stays loose longer. |
| Good Care | 5% | 4, 8, 12, 16, 20 | 25% | Healing you give others is stronger. |

| Level | Skill | What it does |
| --- | --- | --- |
| 1 | Field Dressing | Held cast: stand still and hold the key to bind wounds: those of the hurt ally, villager or unowned golem you look at within 3 blocks, else your own. Health returns while stamina drains 25 a second (100 stamina gives about four hearts). Moving, damage to you or your patient, full health or an empty bar ends it. Rearms on a timer. |
| 3 | Bounce Back | Health a blow takes stays [loose](#loose-health). Your landed blows win it back: 30% of the damage they deal. |
| 5 | Cauterize | Cast: press a hot piece from either hand to the wound. A burning-hot piece heals three hearts, a searing one six; you take that band's burn and catch fire. The piece cools 200 Tu. Costs 15 stamina. |
| 7 | On Your Feet | Cast: end the stagger of the ally, villager or unowned golem you look at within 4 blocks, and tear off a grab or rope that holds them. A player picked up this way cannot be staggered for a second. With nobody in need, it frees you, for 15 more stamina. Rearms on a timer. Costs 15 stamina. |
| 8 | Share Dose | Cast, with a [potion](Brewing_Stand.md) in either hand: give the whole of it to the ally, villager or unowned golem you look at within 3 blocks. With nobody there, you drink it in one gulp without slowing. A dud is refused. Rearms on a timer. Costs 10 stamina. |
| 10 | Walk It Off | While nothing that is after you is within twelve blocks, your [loose health](#loose-health) comes back by itself, a heart a second. Get clear before it fades. |
| 11 | Back to Back | With an ally within two blocks, their mass (armor counts) adds to yours against knockback and for [Brace](#tank), which then holds up to 75% of a blow. A solid wall at your back counts as your own mass again, on top of an ally's. |
| 13 | Step In | Cast: dash to the ally, villager or unowned golem you look at within 10 blocks. For three seconds, while you stay within five blocks of them, the next blow meant for them lands on you. You can parry or brace it. It moves you, so [Ironfoot](#tank) bars it. Rearms on a timer. Costs 20 stamina. |
| 14 | Fastball | Cast: throw the ally you look at within 3 blocks along your look, farther the lighter they are against you. What they fly into is hurt and staggered by their mass (armor counts). Neither the flight nor the fall hurts them, and the bodies they knock on pass through your allies. A player who crouches, someone [Unmoved](#tank) and a rider cannot be thrown. Villagers and golems are not allies for this. Leaves staggered. Rearms on a timer. Costs 25 stamina. |
| 16 | Scar Tissue | Each blow of the same kind in a row (a bite, an arrow, a blast) hurts 10% less than the last, down to 40% less. Only a blow that hurts counts. A different kind starts again, and so do ten seconds without one. |
| 18 | With Me | [Bounce Back](#loose-health) works for allies within eight blocks of you too. |
| 20 | Not Today | A killing blow leaves you half a heart. Win back three hearts within five seconds, or you fall to what struck you. A countdown under the crosshair shows the hearts and seconds left. Food and Walk It Off heal nothing during it. Another killing blow in that time kills you. Logging out does not save you: the countdown goes on when you come back. It does not stop the void or `/kill`. It can save you once every five minutes. |

| Level | Modifier | Socket | What it does |
| --- | --- | --- | --- |
| 9 | Blood Price | Flow | A cast you lack the stamina for takes the rest from your health: half a heart for every 5 stamina. It leaves you at least one heart. The running drain of a held cast still needs stamina. |
| 15 | Lifeline | Footing | Healing you get is half again as strong. Half of that goes to the nearest hurt ally within eight blocks, and is lost with none near. |

#### Loose health

With [Bounce Back](#rally), or within eight blocks of an ally who has With Me, health a creature's or player's blow or shot takes from you stays **loose** for four seconds and can be won back. Falls and fire leave none. It shows as pale hearts over the empty ones it would fill, which fade as the time runs out. A further blow adds to it and starts the time again. Your landed blows win it back, Walk It Off returns it once you are clear, and Not Today makes all your missing health loose for its five seconds. Winning it back gives no more than was lost, and health healed another way comes off what is loose.

### Heavy

Launching, throwing and staggering bodies.

| Attribute | Each time | Levels | At level 20 | What it does |
| --- | --- | --- | --- | --- |
| Heavy Hands | 6% | 1, 5, 9, 13, 17 | 30% | Your casts and ground shocks stagger harder. |
| Big Grip | 4% | 2, 6, 10, 14, 18 | 20% | Your hands hold more weapon before it [strains](Combat.md#two-hands-or-one-in-each) them. |
| Long Arm | 8% | 3, 7, 11, 15, 19 | 40% | Bodies you throw or bat away fly faster. |
| Fast Reset | 4% | 4, 8, 12, 16, 20 | 20% | Casts on a timer rearm sooner. |

| Level | Skill | What it does |
| --- | --- | --- |
| 1 | Uppercut | Cast: a quick windup, then a rising blow with whatever you hold, launching a body about seven blocks up. Crouch as you cast and you go up with it, ready to Slam it back down. Bare hands and plated fists hit for seven and up; a weapon hits for its own damage. Leaves airborne. A miss staggers you. Costs 25 stamina. |
| 3 | Throw | Cast: throw something staggered, airborne or held. The body in reach flies along your look (look up to lob it), and mass decides how far. A wall or creature it hits hurts it. Leaves airborne. It leaves you recovering. Costs 20 stamina. |
| 5 | Planted | Stand still for a second and your blows and shots land a fifth harder, or two fifths while you are braced. Being braced also keeps an arrow on your sight line and most of the heat out of a gun's spread. Moving loses it. |
| 7 | Leave It In | Cast, with a melee weapon: a full blow that leaves your weapon in the body. The body walks slower, more so the heavier the weapon, and you fight without it. Cast again within five blocks, with the body in sight, to rip it out for half again the damage; that press costs no stamina and waits for no rearm. The weapon drops out by itself after ten seconds (two and a half from a player) or when the body dies. Rearms on a timer. Costs 25 stamina. |
| 8 | Sunder | Cast, with a [heavy weapon](#heavy-and-light-weapons): strike what they hold. A raised shield is knocked out of use, whatever you strike wears by your hardness against its, and a staggered creature loses its grip on it. The body takes half a full blow, and your own weapon wears too. Rearms when you stagger something. Costs 25 stamina. |
| 10 | Double Down | When Uppercut, Slam, Home Run, Leave It In or Pile Driver misses or is blocked, the next of them within two seconds is half again as strong. If that one fails too, you are staggered. |
| 11 | Point Blank | A bullet, arrow or bolt that lands within four blocks staggers the target by its own force over the target's mass, so a heavy bore shoves hard. Rearms on a timer. Leaves staggered. |
| 13 | Can Opener | A melee blow at close to full strength dents the armor it lands on. For five seconds that armor counts for 15% less, up to 40% less with the heaviest weapons. Dents do not add up; the deepest counts. |
| 14 | Home Run | Cast: bat an airborne body within five blocks away along your look. It hangs in the air while you wind up the swing, so it can follow an Uppercut. The swing itself hits for 40% of a full blow. The body flies in an arc: it always rises a little, even if you look level, and there is a limit to how steeply it rises. It flies faster the lighter it is against you and the heavier your weapon, and hurts itself and what it hits as [launched bodies](Combat.md#launched-bodies) do. If it gets out of reach before the swing lands, you are staggered. Needs airborne. Leaves airborne. Rearms on a timer. Costs 25 stamina. |
| 16 | Bowling | A body you throw flies as a ball: every creature it strikes is staggered by its mass (armor counts), and the body takes the knocks and the walls it hits. A high lob counts as a ball when it lands. Leaves staggered. |
| 18 | Through It | A body you kick, throw or bat away goes on through soft blocks, such as glass and planks, if it flies hard enough. Each block breaks, slows it and hurts it. A wall stops it if it is harder than planks, needs a tool, is a block that holds things (a chest, a furnace) or is one you may not break. |
| 20 | Pile Driver | Cast: seize a staggered or airborne body within five blocks, jump, and land on it headfirst. Its own mass, worn armor included, hurts it, more the heavier it is and the farther you fall, and its armor does not reduce this. You can lift up to three times your own mass (armor counts on both sides). It moves you, so [Ironfoot](#tank) bars it. Needs staggered or airborne. Rearms on a timer. Costs 35 stamina. |

| Level | Modifier | Socket | What it does |
| --- | --- | --- | --- |
| 9 | High Ground | Footing | Your blows and shots land 10% harder for each block you stand above the target, up to 50%. They land as much weaker from below. |
| 15 | Wind-Up | Form | Hold a cast key to wind the cast up: a full second's hold makes the cast itself half again as strong and staggers what it hits. A tap is only half as strong, and a real blow taken while winding spoils the cast. A cast picked from the wheel is a tap. Every cast that can wind scales; the table below lists what changes. |

Wind-Up scales the main effect of each cast by 1.5 on a full hold and 0.5 on a tap. Blows (Slam, Whirl, Uppercut and the like) hit that much harder or softer. Execute's instant kill is the same either way.

| Cast | Normal | Full hold | Tap |
| --- | --- | --- | --- |
| Shield Wall | 3 s | 4.5 s | 1.5 s |
| Sun Flash blinding, creature | 2 s | 3 s | 1 s |
| Empty Coat | 8 s | 12 s | 4 s |
| Snowplow | 4 s | 6 s | 2 s |
| Cold Snap on a wet creature | 2 s | 3 s | 1 s |
| Unmoved | 4 s | 6 s | 2 s |
| Challenge radius | 10 blocks | 15 blocks | 5 blocks |
| Hook pin | 2 s | 3 s | 1 s |
| String Up hang, creature | 5 s | 7.5 s | 2.5 s |
| Chain Gang tie, creatures | 8 s | 12 s | 4 s |
| Bind | 3 s | 4.5 s | 1.5 s |
| Cauterize health back, searing piece | 12 | 18 | 6 |
| Cauterize health back, burning piece | 6 | 9 | 3 |
| Shadow Step dash | 3.5 blocks | about 5 blocks | about 2 blocks |
| Vault loses you | 3 s | 4.5 s | 1.5 s |
| Chase range | 14 blocks | 21 blocks | 7 blocks |
| Quake Leap landing radius | 4.5 blocks | about 7 blocks | about 2 blocks |
| Frenzy, per combo step | 1 s | 1.5 s | 0.5 s |
| Size Up mark | 15 s | 22.5 s | 7.5 s |
| Exploit bonus, weapon 50% precise | 150% | 225% | 75% |
| Called Out | 8 s | 12 s | 4 s |
| Hamstring | 4 s | 6 s | 2 s |
| Undermine hold | 3 s | 4.5 s | 1.5 s |
| Panic | 3 s | 4.5 s | 1.5 s |
| Pocket Sand blinding, on sand | 3 s | 4.5 s | 1.5 s |
| Flurry with a gun or bow | 3 shots | 5 shots | 2 shots |

The rest scale without a figure on the page. Cauterize takes that much more or less heat from the piece. Throw speed and the Bowling knock follow the hold, and Uproot throws faster and so farther. Drag In pulls harder or softer, and Walk Away deals more or less damage. Coin Flip's coin hangs 1.5 times or half as long. Barge charges longer or shorter and bodies fly harder or softer. Heat Sink holds more or less heat. Flurry with a gun or bow uses that much ammunition. Fastball throws faster or slower. Shake It Off, On Your Feet, Share Dose, Step In, Reel In, Slingshot, Rescue Line, Disarm, Cold Barrel, Mist, Slick, Needle, Cloud and Drip work the same on a tap and a full hold. The waits of Unmoved and Hamstring start when their effect ends.

### Pressure

Fast chains of blows, kicks and shots. With Rising Tempo your hits count as a **combo**, shown as pips under the crosshair while it runs.

A combo tells six **kinds of hit** apart: cut, pierce, blunt, fist, kick and shot. How the weapon strikes decides its kind, so one weapon can land two kinds in its different styles; a gun or bow in hand shoots, and a gun with a bayonet stabs. Under the pips, a small mark for each of the last four different kinds shows in order, oldest first.

| Attribute | Each time | Levels | At level 20 | What it does |
| --- | --- | --- | --- | --- |
| Loose Wrists | 3% | 1, 2, 6, 13, 17 | 15% | You swing faster. |
| Long Breath | 0.2 s | 3, 7, 10, 14, 18 | 1 s | A combo lasts longer after a hit. |
| Second Nature | 5% | 4, 8, 11, 15, 19 | 25% | Casts cost less stamina while a combo runs. |
| Warmed Up | 4% | 5, 9, 12, 16, 20 | 20% | Stamina comes back faster while a combo runs. |

| Level | Skill | What it does |
| --- | --- | --- |
| 1 | Flurry | Cast, with bare hands or any melee weapon: quick blows on whoever you face, each a quarter of a full one, the last one a stagger. You strike 3.5 times for each swing a second you have, from three to eight blows, so a faster weapon or a [Rising Tempo](#pressure) combo adds blows. With bare hands a plated glove counts once toward the whole cast. Leaves staggered. Costs 30 stamina. |
| 3 | Rising Tempo | Hits build a combo, up to eight. Each step swings you 5% faster. A different kind of hit from the last counts one more step, and so does hitting a different body. It drops 1.5 s after your last hit, but holds while the one you hit is staggered or blinded. |
| 5 | Kick | Cast: drive a kick into what is in front, a stagger from your mass (armor counts) against the target's. With three combo steps or more it spends three: any guard breaks and the body goes down for two seconds, whatever it weighs. A body it launches takes damage from what it hits, half again as much from a wall. Kick a wall, or something much heavier than you, and it shoves you back. Your boots shape the blow. Leaves staggered. Costs 10 stamina. See [Kick](Combat.md#kick). |
| 7 | Quick Switch | While a combo runs, swapping to a weapon that strikes another way readies its swing at once; that rearms on a timer. Throw your weapon and the next weapon on the hotbar is in your hand, ready to swing. Hit the body the thrown weapon struck and it flies back. |
| 8 | Walking Fire | Flurry works with a gun or bow in hand: three quick shots, each at the next target in front. Rounds, arrows and barrel heat are spent as usual. |
| 10 | Chase | Cast: dash straight to the last body you hit, up to fourteen blocks away and in the air too, within five seconds of the hit. The combo holds on the way. Rearms on a landed blow. Costs 15 stamina. |
| 11 | Passing Cut | Cast, with a [light melee weapon](#heavy-and-light-weapons): run through the line ahead and strike two bodies you pass, once each. Each step of your combo is one more body, and only the steps you use are spent. The weapon takes two points of wear. Costs 25 stamina. |
| 13 | Medley | Cast: play back the last four different kinds of hit in your combo, once each, half a full blow apiece. A cut sweeps, a pierce reaches further, a blunt blow staggers, a fist lands twice, a kick shoves and a shot hits from range. The last strike staggers with the force of a full blow, and three kinds or more launch the body. It needs two kinds, forgets them, and keeps the count. Leaves staggered. Rearms on a timer. Costs 30 stamina. |
| 14 | Mark and Fire | Held cast, with a loaded gun: queue up to six shots at chosen body parts, then fire them all. Costs 10 stamina and more while held. See [Mark and Fire](#mark-and-fire). |
| 16 | Dead to Rights | While [Mark and Fire](#mark-and-fire) is held, the use button queues a sure shot for one combo step. |
| 18 | Frenzy | Cast: spend the whole combo to swing eighty percent faster, one second for each step. With no combo it does nothing. Costs 30 stamina. |
| 20 | No Breathing Room | At a combo of six or more your hits interrupt: a creature flinches out of its attack, a player loses their swing or charging cast. Once every four seconds on the same target. |

| Level | Modifier | Socket | What it does |
| --- | --- | --- | --- |
| 9 | Drifter | Footing | Your blows and shots land up to 25% harder at a full run, and 25% weaker standing still. |
| 15 | Neighbors | Form | A cast readies the next cast along the wheel at once, so the order of your slots is your combo; the last slot readies none. Casts on a timer take half again as long to rearm. |

### Mark and Fire

An [Exo Bracer](Exo_Bracer.md#targeting) with a Targeting disk gives this cast without the skill, and a [program](Exosuit.md#program-host) can work it.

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

Reading a creature and hitting its openings.

| Attribute | Each time | Levels | At level 20 | What it does |
| --- | --- | --- | --- | --- |
| Known Quarry | 3% | 1, 4, 7, 13, 17 | 15% | Your blows and shots land harder on anything marked. |
| Long Memory | 2 s | 2, 5, 8, 10, 14, 18 | 12 s | The marks you leave with Size Up and Coin Flip hold longer. |
| Interest | 4% | 3, 6, 9, 11, 15, 19 | 24% | More of the damage you deal a marked body is [banked](#banked-damage). |
| True Ring | 4 blocks | 12, 16, 20 | 12 blocks | A coin's rebound finds a body further off. |

| Level | Skill | What it does |
| --- | --- | --- |
| 1 | Size Up | Cast: read the creature under your crosshair (24 blocks, in sight) for fifteen seconds: armor, toughness, health and what it gives away at that moment. It marks the creature and opens a [bank](#banked-damage) on it. Leaves marked. Costs 15 stamina. |
| 3 | Exploit | Cast, at something marked, in sight: for three seconds your next other hit on it lands harder, more with a precise weapon (two and a half times as hard with one 50% precise, from a little over twice up to nearly three times), and adds your whole [bank](#banked-damage) on the body, past armor. A blocked hit loses both the mark and the bank. Execute, Quiet Kill and Flashpoint gain nothing from it and leave it standing. Needs marked and uses it up. Rearms on a landed blow. Costs 30 stamina. |
| 5 | Quiet Kill | Cast, at something unaware or disordered within four blocks: one blow three times as hard as a full one, or twice on a disordered target, even one with no target. Nobody near who was not already after you notices, and it does not end Vanish. With a loud weapon, such as a metal axe, those near notice it as any blow and it ends Vanish. Needs unaware or disordered and uses it up. Rearms on a timer. Costs 25 stamina. |
| 7 | Weak Point | The body that holds your bank shows a small gold diamond. A hit aimed there banks double. It turns with the body and is hidden while it is on the far side. |
| 8 | Opening | Your blows and shots land harder for each setup on the target: nearly dead 20%, burning 20%, wet 10%, blinded 20%, staggered 30%, pinned 20%, unaware 25%, facing away 25%, marked 10%. Up to 80% together. |
| 10 | Tell | The bracket around a marked creature turns white and doubles just before it strikes, looses a bow or blows up. |
| 11 | Coin Flip | Cast: toss a coin and hit it with a bullet, an arrow or a thrown weapon. A harder coin than what strikes it rebounds the shot to a marked body within 24 blocks, or the nearest one; a softer one is punched through. A rebound that lands on an unmarked body marks it for fifteen seconds, and opens a bank there if you have room for one. Cast again while it is up for a second coin, and the shot goes from coin to coin. Uses up a stamped coin and 15 stamina; a coin nothing strikes comes back. Rearms on a landed blow, or 30 s out of a fight. Leaves marked. See [Lathe](Lathe.md) for coins. |
| 13 | Let It Ride | Every second, a bank grows by 5% of what you put into it, up to double that. It is lost with the mark. |
| 14 | Pass It On | When a marked body dies, half of what is left in its bank goes to the nearest enemy within twelve blocks and marks it. |
| 16 | Called Out | Cast, at something you marked, in sight: every hostile creature and golem within fourteen blocks of it, and every creature on your side there, turns on it for eight seconds. A quarter of the damage they do to it goes in your bank. Needs marked. Rearms on a timer. Costs 30 stamina. |
| 18 | Double Booked | Two marked bodies can each hold a bank. |
| 20 | Execute | Cast, at something pinned within four blocks: a blow twice as hard as a full one, and death to anything with less health left than you have banked on it, bosses included. A kill costs no stamina and takes that much from the bank. Needs pinned and uses it up. Rearms on a timer. Costs 30 stamina. |

| Level | Modifier | Socket | What it does |
| --- | --- | --- | --- |
| 9 | Duelist | Flow | Your first hit on a fresh target lands half again as hard. Each hit after it on the same one is 10% weaker, down to half. Ten seconds apart makes it fresh again. |
| 15 | Cull | Flow | While you fight something under half health, casts on a timer rearm twice as fast. They rearm at half speed while it has more. |

#### Banked damage

A mark holds a **bank**: **30%** of the damage you deal the marked body, plus your Interest. The number is shown under the bracket around the body, and reads **Execute** beside it once the bank covers the health the body has left. [Exploit](#finisher) and [Execute](#finisher) draw on it. The bank is lost when the mark runs out.

One body holds a bank at a time (two with Double Booked), and other bodies can be marked without one. Sizing up another body drops the oldest bank to make room. A mark from a Coin Flip rebound opens a bank only where there is room. Sizing up a body that already holds your bank keeps what is in it.

### Afflict

Casts that stagger, blind, burn or hold several bodies.

| Attribute | Each time | Levels | At level 20 | What it does |
| --- | --- | --- | --- | --- |
| Lingering | 4% | 1, 5, 9, 13, 17 | 20% | Staggers, blindness and fire your casts leave last longer. |
| Wide Circle | 4% | 2, 6, 10, 14, 18 | 20% | Casts that go off around you reach further. |
| Deep Roots | 0.5 blocks | 3, 7, 11, 15, 19 | 2.5 blocks | What you send through the ground reaches further. |
| Fed by It | 1 stamina | 4, 8, 12, 16, 20 | 5 stamina | Each body a cast staggers or blinds gives back stamina. |

| Level | Skill | What it does |
| --- | --- | --- |
| 1 | Whirl | Cast: one full turn with whatever you hold, three quarters of a full blow to everything within three and a half blocks. Each body it staggers brings the next turn a second sooner, up to four. Leaves staggered. Rearms on a timer. Costs 30 stamina. |
| 3 | Slam | Cast, on the ground: bring what you hold down. Bare-handed (plated fists count), it works only on a body that is in the air, such as after Uppercut; with a weapon it hits any target. The target takes the blow. With a [heavy weapon](#heavy-and-light-weapons), a crack also runs seven blocks on, staggering by damage and fading with distance. The crack leaves broken ground for four seconds: a foe who steps onto it stumbles once and walks at half speed while on it. In the air (a clear block below you), bare-handed or not: dive at an airborne body, or forward and down. You ride the first body you meet into the ground, and the landing strikes everything within three blocks, harder the further you fell. A body you slam out of the air, or ride down, takes extra damage from the weight of the armor it wears, which that armor does not reduce. A body too heavy throws you off. Leaves staggered. Costs 30 stamina. |
| 5 | Uproot | Cast, on the ground: tear out the block at your feet and hurl it. Light blocks fly far and heavy ones barely, and a harder one hurts more. Soft ground bursts on a body and blinds it; stone or metal staggers it. It comes to rest as a block where you may build, and breaks up where you may not. It has to be a block you could dig, with the tool for it on your hotbar. Leaves staggered or disordered. Rearms on a timer. Costs 25 stamina. |
| 7 | Drag In | Cast: pull everything in sight within six blocks toward you and off balance. A body heavier than you comes less far. Leaves staggered. Rearms on a timer. Costs 20 stamina. |
| 8 | Ground Shock | A blow of 5 damage or more with a [heavy weapon](#heavy-and-light-weapons) shakes the ground: bodies within 2.5 blocks of the target are knocked back and staggered. At most once every three seconds. Leaves staggered. |
| 10 | Undermine | Cast: the ground under the body you look at within 10 blocks, and under everyone standing within three blocks of it, gives way and holds their legs for three seconds, a quarter of that for a player. The blocks stay as they are. Leaves pinned. Rearms on a timer. Costs 25 stamina. |
| 11 | Steam Burst | Strike a wet body with a hot weapon or gun barrel and the water flashes to steam: everyone within three and a half blocks is scalded by its heat and blinded for three seconds. The weapon cools 80 Tu and the body is dry. Leaves disordered. Rearms on a timer. |
| 13 | Flashpoint | Cast, at something burning within four blocks: a full blow, and the rest of its fire goes off at once: four damage and one more for each second left, up to twelve. The fire goes out, and everything within three and a half blocks takes half the flash and catches. Needs hot and uses it up. Rearms on a timer. Costs 25 stamina. |
| 14 | Panic | Cast: every walking creature (not one that hops or flies) within eight blocks that is staggered, pinned, on fire or under a harmful effect bolts from you for three seconds. Whatever it runs into is hurt and stumbles. It does not move players. Needs staggered, pinned, disordered, hot or a harmful effect. Rearms on a timer. Costs 25 stamina. |
| 16 | Quake Leap | Cast: vault forward and up, and land hard. The landing staggers everything in reach by your mass (armor counts) and fall height over each target's mass. Leaves staggered. Costs 25 stamina. |
| 18 | Spread | A body your casts stagger or disorder passes its fire, harmful effects and stagger to the foes it touches, for as long as each has left. This works for ten seconds after your cast, and a body that catches it can pass it on in that time. |
| 20 | Walk Away | Cast: turn your back on the afflicted in plain sight within ten blocks, and all they had left to suffer comes at once: 1 damage for each second of fire, poison or wither (times the poison or wither level) and half that for each second of stagger or another harmful effect, up to 30 damage. The fire, effects and stagger are used up. Only those behind you count. Rearms on a timer. Costs 30 stamina. |

| Level | Modifier | Socket | What it does |
| --- | --- | --- | --- |
| 9 | Epicentre | Form | Casts that go off around you reach half again as far: Whirl, Drag In, Panic, Walk Away, Quake Leap, the landing of a Slam from the air, [Challenge](#parry) and [Discharge](#parry). Each catches you too and staggers you for under a second. |
| 15 | Hands Off | Form | What your casts leave on a body lasts half again as long. Your hits and shots deal 25% less damage; casts keep theirs. |

## Example chains

The [cap](#styles) decides which of these one player can have at once.

- Crouch and cast Uppercut: you rise with the body. Cast Slam in the air to ride it back into the ground.
- Hook drags a body to you and leaves it pinned, so Throw or, with a free hand, Grab can follow, and Execute can follow on a pinned body. Hamstring, Bind and Undermine leave pinned too, as do cobweb, powder snow, berry bushes and honey.
- Barge leaves a body staggered and airborne: Throw, Home Run, Pile Driver or Slam in the air can follow.
- Whirl staggers everything around you, and Throw then works on any of them.
- Vault or Slip Through leaves the creature unaware of you, so Quiet Kill works at once.
- Size Up a creature and hit it to fill the bank, then cast Exploit: your next other hit lands harder and cashes the bank.
- A hot weapon on a wet body triggers Steam Burst, which blinds everything nearby and leaves it disordered, so Quiet Kill works on it.
- Flashpoint needs a burning body: fire, lava or a hot weapon sets it up.
- Flurry or Kick staggers a body, which Throw can then pick up.
- Land different kinds of hit (a blade, then a kick, then a shot) and cast Medley to replay them.
- Parry a blow struck by hand, then cast Bind within two seconds to hold the attacker pinned.

## Respeccing

An **Unlearning Token** takes back every level of every style and gives them all back to spend. It isn't used up if you hadn't learned anything.

```recipe
feedback:unlearning_token
```

## Skills from gear

Some parts **lend** a cast to a wearer who has not learned its skill:

| Part | On | Cast it lends |
| --- | --- | --- |
| [Hobnails](Armor.md#fittings) | boots | [Kick](#pressure) |
| [Toe studs](Exosuit.md#suit-addons) | exo boots | [Kick](#pressure) |
| [Exo Toe Cap](Exosuit.md#suit-addons), blunt or spike | exo boots | [Kick](#pressure) |
| [Pauldron](Armor.md#fittings) | chestplate | [Barge](#tank) |
| [Exo Pauldron](Exosuit.md#suit-addons), any shape | exo chest | [Barge](#tank) |
| [Poleyn](Armor.md#fittings) | leggings | [Vault](#dodge) |
| [Knee servo](Exosuit.md#suit-addons) | exo legs | [Vault](#dodge) |
| [Claw plate](Accessories.md#glove) | [glove](Accessories.md#glove) | [Flurry](#pressure) |
| [Forearm spike](Exosuit.md#exo-gloves) | Exo Gloves | [Uppercut](#heavy) |
| [Spectacles](Accessories.md#spectacles) that magnify 1.3 times or more | face | [Size Up](#finisher) |

- A lent cast is listed under **From gear** on the [Equip tab](#equip-tab) and slotted like any cast. It has the same stamina cost and rearm as the learned one.
- Each use wears the lending piece by 3 points. With the skill learned, the use costs no wear.
- A lent skill also opens the [gear casts](#casts-opened-by-gear) that grow out of it: a pauldron and a chest Module Thruster give Barge and [Afterburner](#afterburner). Using those wears the lending piece too.
- A broken piece lends nothing. With the piece off, its slotted cast reads "wrong gear" on the [cast HUD](Combat.md#cast-hud).
- The tooltip of the armor, glove or spectacles names the cast ("Grants: Kick").

A worn curio can **grant** a technique directly, as if you'd learned it. A bracer's [fitting](Bracer_Fittings.md) grants its projectile punch, heavy punch or spear throw this way. An [Exo Bracer](Exo_Bracer.md) grants its modules' casts, and Mark and Fire with a Targeting disk.
