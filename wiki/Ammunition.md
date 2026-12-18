# Ammunition

A cartridge is assembled from:

- a **case**, made of some metal
- a **charge**: powder
- a **projectile**: a bullet, or a nugget for [shot](#shot-shells), with an optional **core** inside a bullet

You can also add a **payload** if you like. You put these together at the [Reloading Press](Reloading_Press.md), at whatever size (bore) you set the press to. A gun takes any cartridge that fits its bore.

Hover over a cartridge to see what it is: size, case metal, bullet metal, what's in the charge and how much pressure it makes against what the case can hold. The tooltip also names the load: **light** (under 50% of the case's rating), **standard**, **heavy (+P)** (from 85%) or **over its case's rating** (shown red). Hold `Ctrl` for the thresholds. More powder in the press is a heavier load. A load under a tenth of the gun's chamber rating [lodges in the bore](Guns.md#squibs).

## Cases

Draw a **metal plate** through a [Wire Drawer](Wire_Drawer.md) to make a **case** of that metal. A case holds **0.75 × its metal's yield strength** in Pu, whatever its size:

| Case | Holds |
| --- | --- |
| Steel | 9 Pu |
| Wrought Iron | 9 Pu |
| Bronze | 6 Pu |
| Brass | 4.5 Pu |
| Copper | 2.6 Pu |

A case weaker than the pressure inside it can hurt you even if the gun is fine. The press shows this before you seat anything. A **Rolled Paper Case** stands in for a metal one and holds almost nothing: see [Paper cases](Reloading_Press.md#paper-cases).

## Bullets

Two ways to make them:

- **Cast them.** Press a bullet into a Clay Blank at a [Casting Table](Casting_Table.md) and pour molten metal into the mold from a crucible. One ingot's worth makes nine bullets. Any metal with a molten form can be cast this way.
- **Hammer them.** Hammer a **nugget** into a bullet, by hand with a [Hammer](Hammer.md) or with a [Mechanical Hammer](Mechanical_Hammer.md).

**Lead** is the usual bullet metal because it's dense (11.3, against iron's 7.9): heavy bullets keep their energy. But lead is soft. A **harder** bullet goes through armor and breaks less on hard faces; a brittle one shatters on a face harder than itself: see [What bullets do](Guns.md#hardness-glass-glancing-armor).

### Bullet shapes

A bullet has a shape. Figures are against a plain round-nose bullet of the same metal.

| Shape | Drag | Hurt | Armor and stone | Glass | Glances off | Bore wear |
| --- | --- | --- | --- | --- | --- | --- |
| **Round nose** | 1 | 1 | 1 | 1 | 1 | 1 |
| **Round ball** | 1.35 | 1 | 0.85 | 1 | more | 0.7 |
| **Flat nose** | 1.15 | 1.1 | 0.9 | breaks more | less | 1 |
| **Pointed** | 0.65 | 0.9 | 1.4 | 1 | a little less | 1.2 |
| **Hollow point** | 1 | 1.45 | 0.55 | a little less | 1 | 1 |

Low drag keeps a bullet's speed over distance. *Armor and stone* is how hard the bullet presents itself, so it decides what it goes through. A hollow point opens on a soft target and hurts more, but armor stops it.

A pointed bullet in a lever's tube chain-fires the round ahead of it ([Guns](Guns.md#frames-barrels-traits-and-names)).

The shape is the bullet you seat: each shape is its own item, a Round Ball, a Flat-Nose Bullet, a Pointed Bullet or a Hollow-Point Bullet of some metal, and the press reads it off the bullet slot. Two ways to get one:

- **Cast it.** A mold pressed from a round ball casts **round balls** the way a bullet mold casts round-nose bullets, several to an ingot's worth. Any metal that melts in a crucible can be cast.
- **Forge it.** Hammer a nugget into any shape, by hand or with a [Mechanical Hammer](Mechanical_Hammer.md). Pointed and hollow-point bullets take more work than round balls and flat noses, and a harder metal takes more again.

### Jacket and core

Put a **nugget** in the press's **core** slot and the bullet becomes a **jacket** (the bullet in the bullet slot) around a **core**. The core gives the bullet its weight in proportion (70% of the volume), and its hardness against armor and stone; the jacket protects the bore. A jacket softer than its core wears the bore less, in proportion to how much softer, down to a third. A hard core in a lead jacket goes through armor like the hard metal and wears like lead.

A **polymer** jacket round a core is a **sabot**: the carrier is light, so the round leaves fast, and it flies with 0.6 of the drag and meets armor 1.2 times harder than the core alone would. Shot has no core.

### Rubber rounds

A bullet of a [polymer](Polymer_Materials.md), such as synthetic rubber, seats in the press as a projectile like a metal one. A round with a polymer projectile is a **rubber round**. Hardness and density come from the polymer, as for any bullet metal.

Two advancements belong to rubber rounds:

- *Restoring Order*: hit another player with a rubber round.
- *Rage Against the Machine*: kill a player who has hit you with a rubber round. The record of who hit whom lasts until the server stops.

## Charges

The charge is loose powder. The press takes **everything** in its charge slots, so the size of the stack you put in is how much powder goes into the round. A case holds only as much charge as its room allows, and the room grows quickly with the bore, up to a ceiling of **40** items:

| Calibre | Most items | Standard gunpowder charge |
| --- | --- | --- |
| 5 mm | 3 | 1 |
| 6 mm | 4 | 2 |
| 8 mm | 7 | 3 |
| 9 mm | 8 | 4 |
| 10 mm | 9 | 4 |
| 12 mm | 12 | 6 |
| 15 mm | 17 | 8 |
| 20 mm | 27 | 13 |

The "standard" gunpowder charge the spec sheets are read against is rounded down to whole items. The same count in a wider case makes less pressure, because the powder has more room.

The powder's energy also caps a shot, however wide the bore or long the barrel, so a big gun costs a lot of powder.

**More charge means more pressure.** More pressure means a faster bullet, but too much is dangerous to the gun and to you. See [Overpressure](Guns.md#overpressure).

### Gunpowder

The standard propellant: **0.75 Pu per item** in a 9 mm case, so a standard four makes **3 Pu**. It's reliable and fairly gentle. It burns slowly, so it needs a long barrel to burn completely: a 0.2 m barrel burns 85% of it, a 0.1 m barrel less than half. Cooks off at **300 Tu**. It comes from wild creepers and from crafting.

```recipe
minecraft:gunpowder
```

Any fuel mixed with saltpeter, and optionally sulfur, in the [Mixer](Mixer.md) gives gunpowder, and the powder carries what went in. Charcoal with a tenth of sulfur is the standard powder above. Sugar makes a fast, weak powder; coke a strong, slow one; more sulfur burns it faster. The tooltip gives a burn word (*Fast-burning*, *Slow-burning* or *Ordinary burn*) and a strength word (*strong*, *weak* or *ordinary strength*), a pressure gauge reads its peak pressure, and powders of the same figures stack. Rounds and [demolition charges](Demolition_Charge.md) use the figures on the stack. The figures below are for the standard powder.

### Creeper Charge

Cut from a [Creeper Sac](Creeper_Pen.md#creeper-sac). It carries its own oxygen, so it burns completely on its own, and its peak pressure is **12 Pu**, four times gunpowder's 3, with a fast burn. A chamber rated below that fails ([Overpressure](Guns.md#overpressure)).

### Nitrocellulose Dust

A smokeless propellant made from paper and acids ([Chemicals](Chemicals.md#nitrocellulose)). Its peak pressure is **5 Pu**, between gunpowder's 3 and the creeper charge's 12, and it burns faster than gunpowder, so it loses less in a short barrel. Cooks off at **180 Tu**, cooler than any other charge.

### Dynamite Dust

A powder made from clay or charcoal soaked in nitroglycerin ([Chemicals](Chemicals.md#glycerol-nitroglycerin-and-dynamite)). Its peak pressure is **9 Pu**, above nitrocellulose's 5 and below the creeper charge's 12, and it burns faster than nitrocellulose. Cooks off at **200 Tu**.

### Blaze Powder

**2.25 Pu per item**, three times gunpowder, but it's pure fuel. On its own it **barely burns**, because it carries no oxygen: a blaze-only round gives about a tenth of its pressure.

### Blends

The press has a **second charge slot** so you can mix two powders. Gunpowder brings spare oxygen and blaze powder needs it: **two gunpowder to one blaze powder** is exactly balanced and burns completely.

| Charge | Pressure |
| --- | --- |
| 4 gunpowder | 3 Pu |
| 2 gunpowder + 1 blaze | 3.75 Pu |
| 4 gunpowder + 2 blaze | 7.5 Pu |
| 6 gunpowder + 2 blaze | 9 Pu |

A blend also burns fast, so it works even in a short barrel. Downsides:

- It's easy to make a round your gun or your case can't hold. Check the press's preview line.
- Blaze powder catches at **220 Tu**, so blended rounds **cook off in a cooler barrel**.

Lean blends (more than one blaze to two gunpowder) don't burn completely and lose much of their punch.

## Shot shells

Put a **nugget** or another kind of shot in the projectile slot and the press makes a **shot shell**. A **smoothbore** barrel fires shells; a rifled barrel cannot, because rifling spins the pellets into a ring.

Shot is its own item. A plain **nugget** seats as buckshot; **Birdshot**, **Large Shot** and **Flechettes** are forged from a nugget the same way bullets are. The pellet count is the bore's projectile volume cut into balls of the shot's size, up to the shot's own limit:

| Shot | Pellet size | Most pellets | Notes |
| --- | --- | --- | --- |
| **Birdshot** | 2.5 mm | 24 | many small pellets, a wider pattern, a gentle bore wear |
| **Buckshot** (a nugget) | 8 mm | 12 | |
| **Large shot** | 12 mm | 6 | few large pellets, a tighter pattern |
| **Flechette** | 3.5 mm | 16 | darts: low drag, a tight pattern, 1.5 times harder against armor and stone |

For example a 12 mm bore throws about 8 buckshot pellets and a 10 mm bore about 4. The pellets share the shell's energy and leave at the same speed, spread in a cone at least **4°** wide however long the barrel.

## Payloads

The **payload** slot is optional. Whatever you put there is carried in the bullet and used up, one per round:

| Payload | Result |
| --- | --- |
| Glowstone Dust or Redstone Dust | **Tracer**: the bullet draws a bright line along its path. |
| Gunpowder or Blaze Powder | **Incendiary / fuse round**: sets whatever it hits on fire for 5 s, and lights fire where it lands if fire spread is on and you're allowed to build there. It also **lights charges**: TNT within a block of where it lands goes up, candles and campfires light, and a creeper it hits starts its fuse. |
| A dust with a **toxic** perk (lead, osmium) | **Gas round**: poisons what it hits and lets a lingering [fume cloud](Hazards.md) go where it lands, once per round. A stronger perk makes a stronger cloud. |
| **Chill** (ice) | Chills what it hits, as powder snow does. |
| **Cling** | Slows what it hits, as honey does. |
| **Radiant** (uranium) | Withers what it hits and outlines it. |
| **Bounce** (slime) | Throws what it hits upward. |
| **Fire aspect** | Sets what it hits alight. |
| **Echo** | Outlines what it hits so you can see it for a few seconds. |
| **Smite** (silver) or **impaling** (prismarine) | **Silvered or barbed round**: extra damage to the undead, or to sea creatures. |
| **Blink** (ender pearl) | **Hop round**: throws what it hits a few blocks in a random direction, further for a stronger perk. |
| **Siphon** (sculk) | A kill with it yields a little extra experience. |
| A brewed **potion** (any bottle that isn't a dud) | **Potion round**: the potion is sealed in a glass vial in the bullet and let go where the round lands, as a [thrown bottle](Thrown_and_Imbued_Potions.md) lets it go, over half the reach. It breaks on the first thing the round meets, and its strength fades on its own clock like any potion's, so an old round is a weak one. The bottle is used up. |
| A lump of something sticky (**slime ball**, **magma cream**, red mud) | **Anchor round**: glues what it hits to the spot for 5 s (Slowness VIII). Slime also **bounces** (below). |
| A strand of **string** (or any fibrous thread) | **Tether round**: trails a line to the hit. A creature is reeled to you, and if the round hits a block it reels *you* to the block. The pull is stronger the further away it is, up to a cap. |
| A **seed** (any item that plants a crop) | **Seed round**: planted on the farmland the round lands on, if the crop can stand there. The round uses up the seed. |
| Slime (**bounce**) fired at a surface within 4 blocks | **Recoil cancel**: the moment you pull the trigger it throws you *backwards along your aim*. Aim down at your feet and you go up; aim straight ahead and you go back. It needs a surface within 4 blocks along your aim. |

## Shells and rockets

A round with no powder is a **shell**, and a round of grain with no case is a **rocket**. A [launcher](Launcher.md) fires them; a powder gun refuses them. See [Rounds](Launcher.md#rounds).

## Loading

Box and belt guns take a [Magazine](Magazine.md). Guns with a cylinder, tube or barrels load loose rounds, one at a time, while you hold **R**.
