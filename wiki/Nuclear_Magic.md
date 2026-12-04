# Nuclear Magic

Radiation spells for [Iron's Spells](Mod_Irons_Spells_n_Spellbooks.md), as the **Nuclear** school, and for [Goety](Mod_Goety.md), as **nuclear foci**. Each mod has its own list, and a spell found in both works differently in each.

## Dose

The spells deal damage and give a [radiation](Radiation.md) dose. Armor and a radiation ward lower the dose. A player adds it to their own running dose. Other creatures turn **Irradiated** for a time that grows with the dose, losing 1 health every 2 seconds.

Doses and sizes in the tables are at ordinary strength; they grow with the caster's power and the spell's level or potency.

## Sights and sounds

Each nuclear spell and focus has its own visual effect, such as beams, rings, bursts or glowing motes, and its own sound with a subtitle.

What stays in the world is marked:

| Left behind | Marking |
| --- | --- |
| Fallout Cloud | Drifting green motes and a ring at its edge |
| Tainted ground | A green ring at its edge and green motes |
| Hot spot | A green glow on the ground, a ring at its edge and smoke |
| Meltdown pool | An orange glow, flames and an arc from the caster |
| Cherenkov Step trail | Blue glows and motes |
| Fission Bomb orb or core | A green glow that pulses and ticks, with the ticks quickening in the last second; a core also has lines drawing in toward it |

Some effects tint your screen or shake your view:

| Cause | Screen tint | View shake |
| --- | --- | --- |
| Criticality Flash nearby, your own included | White | yes |
| Fission explosion nearby | Pale green | yes |
| A dose-storing ward let out nearby | Green | yes |
| Another caster's dart, spray, beam, bolt, chain, Half-Life or Transfusion striking you | The color of the effect | yes |
| Your own Gamma Lance | none | slight |
| Standing in a cloud, tainted ground or a hot spot | Faint green | no |
| Standing in a Cherenkov Step trail | Faint blue | no |

The tint and shake from a flash, explosion or released ward weaken with distance. The **Reduce motion** client setting removes the shake and leaves only a weak tint.

## Ghouls

Both mods raise ghouls. A ghoul gives a dose of 6 Ru s each second to its target when beside it, and drops nothing.

A spell dose heals a ghoul or [Super Mutant](#super-mutant), from either mod, by 1 health per 20 Ru s. Goety ghouls also feed on the radiation of ore, spills and [reactors](Fission_Reactor.md) around them.

Your own spells do no damage to your ghouls or your Super Mutant.

## Iron's Nuclear school

Iron's Scroll Forge writes nuclear scrolls with a [Block of Uranium Glass](Glass_Materials.md#uranium-glass-block) as the school focus. The school has its own **Nuclear Spell Power** and **Nuclear Magic Resistance** ([Nuclear Gear](Nuclear_Gear.md)). It holds the spells below and [Geiger Sight](Utility_Magic.md).

| Spell | Effect | Dose (Ru s) |
| --- | --- | --- |
| Alpha Dart | A dart that hits the first creature within 14 blocks | 8 |
| Beta Spray | Hits every creature in sight in a cone 6 blocks long | 14 |
| Gamma Lance | A beam 32 blocks long through every creature in its line; each level above 1 adds 10% to its length | 90 |
| Neutron Bolt | One creature within 24 blocks; 70% of the damage goes through armor, and it is Irradiated for about 8 seconds | 60 |
| Criticality Flash | A burst 5 blocks around you that blinds for 2 seconds; you take a dose of 25 | 120 |
| Chain Reaction | Hits a creature within 24 blocks and jumps up to 4 times to another within 7, each hit 25% harder | 24 per hit |
| Fission Bomb | A thrown [orb](#fission-bomb-orb) that explodes after 3 seconds | up to 220 |
| Decay Ward | [Washes out dose and wards](#decay-ward) you or an ally | none |
| Irradiated Ghoul | Raises [ghouls](#irons-ghouls) that fight for you | 6 each second to a target beside them |
| Cherenkov Step | A dash of up to 8 blocks along your look, leaving a trail for 5 seconds | 12 each half second in the trail, you included |

Mana and damage are given at level 1, with the gain per level in brackets.

| Spell | Lowest rarity | Levels | Cast | Mana | Damage | Cooldown |
| --- | --- | --- | --- | --- | --- | --- |
| Alpha Dart | Common | 10 | instant | 10 (+2) | 4 (+1) | 1 s |
| Beta Spray | Uncommon | 8 | instant | 22 (+3) | 4 (+1) | 4 s |
| Gamma Lance | Rare | 6 | 1 s | 55 (+10) | 10 (+2) | 12 s |
| Neutron Bolt | Uncommon | 8 | instant | 30 (+5) | 9 (+2) | 8 s |
| Criticality Flash | Epic | 5 | instant | 80 (+15) | 10 (+2) | 30 s |
| Chain Reaction | Rare | 8 | instant | 45 (+8) | 5 (+1) | 15 s |
| Fission Bomb | Legendary | 4 | 1.5 s | 150 (+25) | 28 (+6) | 60 s |
| Decay Ward | Uncommon | 5 | instant | 40 (+8) | none | 30 s |
| Irradiated Ghoul | Rare | 6 | 1.5 s | 60 (+10) | 4 (+1) | 90 s |
| Cherenkov Step | Common | 5 | instant | 25 (+4) | none | 8 s |

### Fission Bomb orb

The cast throws an orb that falls as it flies and counts down for 3 seconds. Cast the spell again to set it off early; this second cast is instant. An orb thrown from a scroll goes off only on its countdown.

The explosion's damage and dose fall off to 7 blocks, you included. It breaks blocks if Iron's spell griefing setting allows.

### Decay Ward

The ward goes on an ally you are looking at within 24 blocks: a player, a teammate, your pet or your summon. With none in view it goes on you. It removes Irradiated, washes out 250 Ru s, and for 30 seconds blocks spell doses, clears held dose ten times faster and adds absorption.

### Iron's ghouls

One cast raises 1 ghoul at levels 1 and 2, 2 at levels 3 and 4, and 3 at levels 5 and 6. They glow, follow and defend you, and last about 60 seconds at level 1, longer with level and spell power. Cast the spell again to dismiss them.

## Goety nuclear foci

Nuclear foci are Void spells, so void robes and crowns help them. Cast one from a wand or staff, or load it into a [Ballistic Soul Channeler](Ballistic_Soul_Channeler.md).

| Focus | Effect | Dose (Ru s) |
| --- | --- | --- |
| Gamma Lance | A [held beam](#held-gamma-lance) 32 blocks long through every creature in its line | 30 each half second |
| Fallout Cloud | A cloud 3.5 blocks in radius where you look, for 10 seconds, dealing a quarter of the damage each half second to everything in it, you included | 18 each half second |
| Meltdown | Held: a pool 2.5 blocks in radius where you look that [heats](Heat.md) toward 1600 Tu what lies in it | 10 each half second |
| Fission Bomb | Plants a [core or hot spot](#fission-core) where you look | up to 220 from the core |
| Decay Ward | [Stores your dose](#dose-storing-ward) in the focus and wards you | what the focus holds, when released |
| Half-Life | A creature within 24 blocks loses half its current health through armor, up to four times the spell's damage, and its effects lose half their time | none |
| Irradiated Ghoul | Raises a [ghoul](#goety-ghouls) that serves you | 6 each second to a target beside it |
| Contamination | [Taints the ground](#contamination) where you look | 4 each half second |
| Transfusion | [Moves your dose](#transfusion) into a creature | up to 300 |

| Focus | Souls | Cast | Cooldown | Damage | Enchantments |
| --- | --- | --- | --- | --- | --- |
| Gamma Lance | 7 per half second | held | - | 6 | Potency, Range |
| Fallout Cloud | 32 | 1.5 s | 20 s | 8 | Potency, Range, Radius, Duration |
| Meltdown | 4 per half second | held | - | 4 | Potency, Range, Radius |
| Fission Bomb | 96 | 3 s | 60 s | 34 | Potency, Range, Radius, Duration |
| Decay Ward | 24 | 1 s | 30 s | none | Potency, Radius |
| Half-Life | 56 | 1 s | 40 s | 8 | Potency, Range |
| Irradiated Ghoul | 36 | 2 s | 10 s | 5 | Potency, Range |
| Contamination | 40 | 1.5 s | 30 s | none | Range, Radius, Duration |
| Transfusion | 12 | 0.75 s | 5 s | none | Potency, Range |

Each point of Potency adds 1 damage and strength to the spell. Each level of Range adds 15% to reach, of Radius 20% to width, and of Duration 30% to how long what the spell leaves lasts.

### Held Gamma Lance

The beam drags toward where you look, so a quick turn leaves it behind for a moment. You take a dose of your own while you hold it: 5 Ru s in the first half second, and 1.25 Ru s more in each half second after that. Letting go resets it. Fired from a [spell gun](Spell_Guns.md), each beat is a straight beam without the drag.

### Fission core

A cast plants a core that pulls in creatures within 7 blocks, harder as it counts down, and explodes after 3 seconds. Damage and dose fall off to 7 blocks, you included. It breaks blocks if the mob griefing game rule is on.

Cast while crouched to leave a **hot spot** with no explosion: for 30 seconds, everything within 3 blocks, you included, takes a dose of 10 Ru s each half second. It also takes 1 damage each half second.

### Dose-storing ward

A cast draws your running dose into the focus, which holds up to **1000 Ru s**. For 30 seconds it also blocks spell doses, clears held dose ten times faster and adds absorption. A focus with a dose in it reads *Holding a dose*.

Cast while crouched to let the whole store out. Every other creature within 5 blocks takes it as a dose, and 1 damage per 50 Ru s.

### Goety ghouls

A Goety ghoul is a permanent servant, commanded and kept like Goety's other zombie servants. You can have up to **4**, and the focus cannot be cast while you have that many. The sun does not burn it.

### Super Mutant

A Goety ghoul that has taken in **1500 Ru s** turns into a Super Mutant. You can have one at a time. It is **2.4 blocks wide and 3.2 tall**, and a ghoul in a space too tight for that stays a ghoul until it has room.

It is hunched and heavy, with mottled yellow-green skin and scrap gear: a chest grille, a tire on one shoulder, bracers, a plated belt and boots.

- It has 150 health and moves slowly. It charges hunched and strikes with hooks, alternating arms.
- Its footsteps thud, kick up dust and shake the view of anyone close.
- It takes about 2 seconds to grow out of a ghoul, standing still.
- On taking a new target it may roar, standing still for about 1 second. It does this at most once every 20 seconds.

#### Ground slam

Every 6 seconds or so it can slam the ground at a target within 12 blocks. It raises its fists, and they land about 0.8 seconds later. A wave then runs along the ground in a straight line toward where the target stood when the fists began to rise, and can carry a little past that spot, so you can step out of its path. The wave deals 10 damage to what it meets and throws it into the air. It breaks no blocks, and the slam shakes nearby views.

The Super Mutant stands still through the wind-up and its recovery. Striking it down during the wind-up cancels the slam.

#### Being struck down

- Struck down, it drops to its knees, topples onto its back and lies twitching for 10 seconds. While down it takes damage only from fire.
- It then gets up with half its health, standing still for about 2.5 seconds.
- It stays dead if the killing blow is fire, if it is burning when it falls or while it lies, or if you light it while it is down with a flint and steel or a fire charge.

### Contamination

The cast taints ground 4 blocks in radius for 60 seconds. Everything on it takes the dose, you included. A mob that dies there rises as your ghoul while you have fewer than 4. Players and tamed or summoned creatures do not rise.

### Transfusion

The cast moves up to 300 Ru s of your running dose into a creature within 24 blocks and deals it 1 damage per 30 Ru s moved. With no dose, it does nothing.

### Making the foci

Each is made in a Goety magic ritual activated with an Empty Focus. The foci exist only with Goety installed.

| Focus | Ingredients |
| --- | --- |
| Gamma Lance | 3 Uraninite Dust, 2 Lead Plates, Block of Uranium Glass, Awakened Emerald |
| Fallout Cloud | 3 Uraninite Dust, Lead Plate, Gunpowder, Grave Dust |
| Meltdown | 4 Uraninite Dust, Lead Plate, Magma Block, Blaze Rod |
| Fission Bomb | 5 Uraninite Dust, TNT, Lead Plate, Awakened Emerald |
| Decay Ward | 4 Lead Plates, Block of Uranium Glass, Awakened Emerald |
| Half-Life | 2 Uraninite Dust, Lead Plate, Clock, Fermented Spider Eye, Awakened Emerald |
| Irradiated Ghoul | 2 Uraninite Dust, Lead Plate, Rotten Flesh, Sand, Grave Dust |
| Contamination | 3 Uraninite Dust, Lead Plate, Grave Dust, Coarse Dirt |
| Transfusion | 2 Uraninite Dust, Lead Plate, Glass Bottle, Fermented Spider Eye, Awakened Emerald |
