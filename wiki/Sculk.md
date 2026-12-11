# Sculk

Sculk is a living material you can culture, tap and listen through. A warden's drops start a culture you grow in a dish, the Catalyst Tap and Sculk Relay join sculk to the [XP network](Experience.md), the Data Sensor reads what sculk hears, and what you do (and what your gear does) decides how far sculk hears you.

A warden leaves a **Culture Seed**: the starter for a living sculk culture you keep in a dish. The culture is wetware, fed **XP** and **air**. Fed, it grows and holds a small, high-level store of XP that grows with it. Neglected, it goes quiet, then wastes, and a culture left ripe for long enough calls a warden.

## The warden's drops

A warden drops one **Culture Seed** and one **Relay Organ**, besides the sculk catalyst vanilla gives.

## Culture Dish

```recipe
feedback:culture_dish
```

Use a Culture Seed on an empty dish to start a culture. A dish sits on the [XP network](Experience.md): wire, holders and other nodes that touch it join its run, and the culture eats XP out of its own store, which the run keeps filling.

- **Upkeep.** A living culture eats a little XP all the time, more the bigger it is.
- **Growth.** Below full mass it eats more, as fast as the run can supply, up to about ten minutes for a whole culture. Its store grows with it: a seed's store is a sliver, a full culture's is a sculk container's worth.
- **Air.** The dish breathes any gas from a neighboring block that holds it (a [Gas Tank](Gas_Tank.md), a pipe, the front of a [Electrolyser](Electrolyser.md)), by its oxygen share: [pure oxygen](Chemicals.md#oxygen) at full rate, air at about a fifth as well. It draws a trickle a second; without breathable gas the culture goes pale. The dish's look shows empty, growing, ripe, or ailing (any starved, pale, clotted or shrieking stage).
- **Relay organ.** A ripe culture that sits in the dark (light 3 or less at the dish), in ambient temperature between 10 and 30 Tu (so not in the Nether or the End), breathing and fed, grows a **Relay Organ** and eats extra XP while it does. The organ is ready after about 5 minutes. A hoe cut within about 3 minutes after that also gives the Relay Organ; left longer it overgrows and is spent, and only a cut clears it. While a condition fails an unformed organ slowly shrinks back. Jade shows the organ as forming, ready to cut or overgrown.
- **Ripe.** A full culture is ripe. Use a hoe on a ripe dish to cut it: two sculk blocks, two sculk veins and an Echo Shard, and the culture falls back to a third of its size. A well-fed culture cut before it clots may also bud a spare Culture Seed. XP held above the smaller store spills out as orbs.
- **Where to see it.** Jade names the dish's stage. With an [XP Meter](Instruments.md#xp-meter) carried it also shows mass, air and the store.

## Sculk Grower

A node on the [XP network](Experience.md) that harvests a ripe Culture Dish beside it without a hand.

```recipe
feedback:sculk_grower
```

It works in the dark, in ambient temperature between 10 and 30 Tu, once the run it sits on stands at level 10 or higher. Each harvest spends 20 points from the run. What comes out (the Relay Organ if it is ready, sculk, veins, Echo Shards, maybe a spare Culture Seed) pops above the dish, as with a hoe. The grower holds no XP of its own; the dish's growth sets the pace.

## Neglect

| What is missing | What happens |
|---|---|
| XP | After ten minutes growth stops (dormant). After thirty the culture starts to waste. |
| Air | Pale at once. After a minute the culture starts to die; from full it is gone in about eight minutes. Air returning stops the loss. |
| Harvest | Left ripe for ten minutes, the culture clots and bleeds its store away as orbs. Left twenty minutes more, it buds a shrieker beside the dish, set to summon a warden. |

An atrophied or suffocated culture that dies leaves an empty dish. The dish pulses as it changes stage: faintly when it is ripe, starving or pale, loudly once it clots. Sculk sensors and wardens feel the pulse.

## Catalyst Tap

```recipe
feedback:catalyst_tap
```

It shares its body with the other [taps](Experience.md#crafting-the-taps). A node on the XP network that takes the XP of anything dying within 8 blocks into the run it sits on, as the catalyst takes it in vanilla, without spreading any sculk. What the run cannot hold drops as orbs as usual. Players' deaths are not taken.

## Sculk Relay

```recipe
feedback:sculk_relay
```

Either Relay Organ works, a warden's or a grown one. Every relay within 24 blocks of another joins its run, with no wire between and no line of sight needed, in the same dimension.

## Data Sensor

```recipe
feedback:data_sensor
```

Brass plating frames a sculk window. [Mount](Instruments.md#mounting-an-instrument) it on a [Machine Casing](Machine_Casing.md) or a controller. It listens like a sculk sensor (8 blocks from the space in front of the face, the same vibration frequencies) and holds the last frequency for two seconds. Link it to a [Controller](Controller.md) with a Data Connector and read it from a [Feedtape](Feedtape_Language.md#devices) program: channel 0 is the frequency over 15, channels 1 to 15 are on while that exact frequency was just heard. Like a sculk sensor, it does not hear someone sneaking, and a wool block on the straight line between the vibration and the sensor muffles it.

## Echo crude

A [wellhead](Oil.md#echo-crude-strain) lifting echo crude too fast rings: sculk hears it, grows around the well, and at the second stage sculk sensors and shriekers appear which can summon a warden.

## What sculk hears

Sculk sensors, Data Sensors and wardens react to vibrations. Footsteps, blows, breaking and placing blocks, opening containers and pressing buttons all make them, and a machine part carrying **Ring** makes one every few seconds.

Ways to be heard less or more:

- **Hush** on a tool, weapon, armor piece or machine part silences the vibrations it makes. **Ring** does the opposite: a blow rings, so sculk and wandering hostile mobs notice it. Both are on the [Enchanting Table](Enchanting_Table.md#effects) page.
- The [Veil skill tree](Skills.md#veil) holds the perks that quiet you: Hushed step (footsteps), Soft hands (breaking, placing, containers, buttons), Dull edge (soft, dull weapons clank less) and Hush the kill (a blow that kills an unaware creature makes no vibration). The Quiet hand limb shrinks how far your steps and hands are heard.
