# Gun Parts

A [gun](Guns.md) is **assembled from machined parts**, each made on the workshop machines from the metal you choose. The gun's figures come from the parts you put in.

Parts can also be shaped from stock at the bench for the stock's material (metal at the [Smithing Table](Smithing_Table.md) or [Anvil](Anvil.md) with a [hammer](Hammer.md), wood, bone and leather at the [Woodworking Table](Woodworking_Table.md), cold stock at the [Stonecutter](Stonecutter.md)), at the standard dimensions of their variant (the barrel at its variant's bore, length and wall); a machine then cuts them to any size: the drill grows the bore, the lathe thins the wall and the cutoff wheel shortens the length.

## The parts

Each part is made by one step on a machine, like any other [form](Metals.md#forms). A part is one item (a *Gun Barrel*, say) and the metal it's made of rides on it, shown on its tooltip:

| Part | Made from | By | Work (Wu) | Steel |
| --- | --- | --- | --- | --- |
| **Gun Barrel** | Turned Rod | [Drill Press](Drill_Press.md) | 6 + hardness | 21 |
| **Receiver** | Ingot | Drill Press | 8 + 1.5 × hardness | 31 |
| **Slide** | Plate | [Grinding Wheel](Grinding_Wheel.md) | 6 + hardness | 21 |
| **Bolt** | Rod | Grinding Wheel | 6 + hardness | 21 |
| **Trigger Group** | Drilled Plate | Grinding Wheel | 4 + 0.5 × hardness | 12 |
| **Grip** | Ingot | [Lathe](Lathe.md) | 4 + 0.5 × hardness | 12 |
| **Sight** | Plate | Rolling Mill | 4 + 0.5 × hardness | 12 |
| **Belt Feed** | Plate | Rolling Mill | 4 + 0.5 × hardness | 12 |
| **Box Feed** | Plate | Rolling Mill | 4 + 0.5 × hardness | 12 |

| **Cylinder** | Ground Ingot | Drill Press | 8 + 1.5 × hardness | 31 |
| **Magazine Tube** | Rod | Drill Press | 6 + hardness | 21 |
| **Suppressor** | Cylinder | Lathe | 4 + 0.5 × hardness | 12 |
| **Muzzle Brake** | Magazine Tube | Drill Press | 4 + 0.5 × hardness | 12 |
| **Relief Vent** | Nugget | Drill Press | 4 + 0.5 × hardness | 12 |
| **Barrel Shroud** | Drilled Plate | [Rolling Mill](Rolling_Mill.md) | 4 + 0.5 × hardness | 12 |

A Bolt can also be filed from a rod by hand ([Filing stock](Hand_Tools.md#filing-stock)).

The cutting machines also have to be **harder than the metal**: the drill bit is 78, the lathe bit 150, the grinding wheel 196. So hardened steel (69) parts can be drilled, turned and ground, but netherite (130) is past the drill bit and tungsten carbide (157) past the lathe bit too, so only the grinding wheel cuts them, which rules out anything drilled.

### Grips from bone and wood

The lathe also turns grips from:

| From | Grip | Work (Wu) | Grip friction |
| --- | --- | --- | --- |
| Stick | Wood | 3 | 0.4 |
| Bamboo | Bamboo | 4 | 0.4 |
| Bone | Bone | 6 | 0.5 |

A plastic or rubber ingot turns into a grip as well, with the friction of its material (synthetic rubber 1.2, polyethylene 0.3).

The turned grip is a blank. A gun takes it as a **Gun Grip**, shaped at a bench (a grind) in one of four shapes, each multiplying the friction the hand gets (so less kick, see the table under Grip friction):

| Grip | Cells | Friction |
| --- | --- | --- |
| **Straight** | 1 | x1 |
| **Pistol grip** | 2 | x1.1 |
| **Finger-groove** | 2 | x1.2 |
| **Palm-swell** | 4 | x1.4 |

A fifth shape, the **Mount Grip**, is a lug with no hand in it. A [gun, electric gun, launcher or caster](Exosuit.md#gun-mounts) built with it cannot be fired by hand; it goes whole into a Gun Mount module of an exosuit.

## The stock

A stock is made at a bench from a plate (any metal, polymer or organic material that comes as one) or from planks, in one of three shapes: **fixed**, **skeleton** or **folding**. It takes the kick into your shoulder while you are crouched and still, so the gun kicks less and groups tighter ([Guns](Guns.md#frames-barrels-traits-and-names)). It is optional, and fits any frame.

A stock has a **core** and a **pad**, each a choice of material. The cut it makes shows on the Blueprint Table as **Braced kick** and **Braced spread**. The core holds by its yield strength: a stiffer core carries more of the kick. The pad cushions by softness alone: the softer it is, the more kick it cuts, up to 17% on a fixed stock (a leather pad about 15%, wool 16%, oak 13%, steel 6%). The shape sets the stock's length, and a longer stock cuts more, so a shorter one cuts less than these figures. The pad shows on the gun as wrap bands round the stock, in the pad's material.

## The barrel

The drill press makes a Gun Barrel by piercing a turned rod. A fresh barrel is a **3 mm** pilot bore through a rod **30 mm** across and **0.6 m** long. You cut it to shape, and **each machine changes one dimension** for as long as you keep it working:

| Machine | Changes | Per Wu of work |
| --- | --- | --- |
| Drill Press | widens the **bore** | +0.1 mm |
| Lathe | thins the **outside** | −0.2 mm |
| Grinding Wheel | shortens the **length** | −5 mm |

The **wall** is what's left between the bore and the outside: (outside − bore) ÷ 2.

On the gun the barrel is drawn at its length and outside measure, with a dark bore at the muzzle and a crown band round the end. Rings, fins and vents repeat along it.

Drill until the wall is under **0.5 mm**, or grind it shorter than **5 cm**, and the barrel is **swarf**.

Work per cut is the machine's strength (St) divided by the metal's hardness. For example, a fast drill feed (48 St) on steel (15) is 3 Wu a push, so each push widens the bore by 0.3 mm.

**Without [Calipers](Instruments.md#calipers)** a barrel just says *"A bored barrel. Calipers would say how wide."* With calipers in your inventory you get its bore, wall and length to 0.1 mm.

### Hitting the target

The blueprint names a target bore (one of the calibres 5, 6, 8, 9, 10, 12, 15 and 20 mm), outside diameter and barrel length. Any barrel assembles; one whose size is off the drawing past the tolerance ([Fit and head start](Engineering_Table.md#fit-and-head-start)) gives the gun a fit flaw, a wider spread. What happens in the barrel is about how the cartridge fits:

- A round will only **chamber** if its bore is within **1 mm** of the barrel's real bore.
- **Too loose:** gas leaks past. For every mm loose the round loses 60% of its energy (down to a floor of 30%) and spreads **3° wider**.
- **Too tight:** the round is squeezed. For every mm tight, peak pressure rises by **150%**, which can easily take a gun into [overpressure](Guns.md#overpressure).

Get the bore to within a few tenths of a millimeter of your cartridges.

## Assembling

Lay the gun's parts in the grid of the [Engineering Table](Engineering_Table.md), in any slots, with two [fasteners](Fasteners.md) in the fastener slots: the parts decide the gun. Assembling a gun takes Guns Treatise I ([Treatise](Treatise.md)). A blueprint in the blueprint slot is optional; it judges the fit of the parts against the drawing, skips the torque game and is kept. The parts a gun is made of:

| Part | Role |
| --- | --- |
| Gun Barrel | always; its variant is smoothbore or rifled ([Guns](Guns.md#barrels)); a **second** barrel only on a break action |
| Receiver | always; its variant is the frame: handgun, long gun or machine gun (both need a stock) |
| Slide **or** Bolt | the action; its variant says which: self-loading or automatic (slide); bolt, lever, pump, break, single action, double action, self-loading or automatic (bolt; a bolt action is the standard); a revolver takes a single action (cocked by thumb between shots, groups tighter) or a double action (cocked by the trigger, groups looser) |
| Trigger Group, Gun Grip | always; a grip is wood unless you choose another material; its variant is straight, pistol grip, finger-groove or palm-swell |
| Cylinder, Magazine Tube, Belt Feed or Box Feed | optional: the feed (none means a box magazine on a slide; a bolt or lever with none loads one round by hand, and a Box Feed gives it a box magazine; a break action holds its barrels) |
| Sight | optional: a reflex sight (see-through glass, with a lit dot if illuminated), a [scope](#scopes), a rangefinder (a reflex sight that reads the distance under the crosshair) or a laser sight (hung under the barrel, throwing a red beam to the aimed point, with the iron sights kept); the last two run on a battery loaded into the gun (see [Guns](Guns.md#handling)) (none is iron sights). A sight is a frame and a **lens**: you choose the lens material in its own stock slot, and clearer glass loses less light. A lens takes a plate, pane, gem, shard or ingot. A barrel is a **liner** and a **jacket**: a jacket of a damping material such as sculk steadies the spread, cold and hot. A grip's **wrap** sets the hold and shows on the grip as a sleeve in its own material. The gun has a socket for a thermal fitting, which takes a circuit. A scope with a thermal fitting on its mount shows the thermal view while you aim, and sees heat further the more the scope zooms. See [Composed Parts](Composed_Parts.md) |
| A fitting part | each fitting on the gun, one to a slot, added on the Engineering Table's [Fit tab](Engineering_Table.md#fit-tab) |

**Each part's material is on the part.** A receiver can be a metal or a polymer (a plastic frame): it holds the action, and on a gun without a slide it also holds the breech, so it limits the chamber (see [The chamber](#the-chamber)). The barrel's metal and wall decide the chamber's strength. The rest add their own weight. A double's second barrel has its own metal and bore; two rounds in fires the first barrel, one round fires the second.

### Grip friction

Your hand holds the grip, so the grip's material sets how much friction it gets. Kick goes down as friction goes up:

| Grip surface | Friction |
| --- | --- |
| Iron, steel | 0.6 |
| Bone, copper | 0.5 |
| Wood, bamboo, brass | 0.4 |
| Bronze | 0.3 |

Kick against a steel grip is the baseline: a 0.5 grip kicks about 9% harder, a 0.4 grip about 23% and a bronze grip about 45%. The grip's shape multiplies the hold on top. The surface the hand holds is the grip's wrap where one is fitted, otherwise the grip itself, so only that material counts. Powder guns and [pulse guns](Electric_Gun.md) read the grip the same way.

The other parts read their metal too. A trigger group or receiver that flexes widens the spread, and a stiff metal keeps it tight. A heavier slide or bolt slows the cycle and a lighter one quickens it. A feed way's friction slows the cycle when it is high and frees it when it is low.

## Scopes

While you aim through a scope, the zoomed view shows in a square lens window inside its eyepiece tube, with a reticle. The world round the tube shows at the normal field of view. A scope on an [electric gun](Electric_Gun.md) works the same way. It has three axes:

| Axis | Range | Default | Effect |
| --- | --- | --- | --- |
| **Zoom** | 1.5 to 6 times | 2.5 times | How far the lens window magnifies. |
| **Tube diameter** | 20 to 46 mm | 32 mm | The size of the scope, on the gun and on screen. A wider tube has a bigger lens window with a wider view in it, takes more frame and lens stock, weighs more and is slower to raise. |
| **Eye relief** | 70 to 140 mm | 80 mm | How far your eye sits behind the scope. A near eye gets a bigger lens window with a wider view in it and raises the scope more slowly. A far eye raises it quickly and sees less. |

A narrow tube at a strong zoom gives a **dim lens picture** in poor light. The dimming follows the light where you stand and is mostly slight in daylight. A wider tube or a weaker zoom brightens the picture.

## Fittings

Optional parts change what a gun does. They are machined like other parts and added to a finished gun on the Engineering Table's [Fit tab](Engineering_Table.md#fit-tab). Each weighs what its metal and size weigh, and adds that weight to the gun's kick, balance, heat and one-hand limit.

The metal a fitting is machined in decides what it does. A fitting takes only a metal that states what it needs: a suppressor or shroud needs a heat conductivity, an eddy sleeve an electrical conductor, and every fitting needs a service temperature and a melting point.

| Fitting | Effect |
| --- | --- |
| **Suppressor** | Baffles pull heat from the gas. The metal's heat conductivity sets how much it quiets the report, and its mass how much heat it holds; the heat it keeps in the gun rises with its cut. Copper quiets best; lead and other soft metals soften first. Sculk only hears a suppressed shot close by. |
| **Muzzle Brake** | Cancels part of the gas's share of recoil, as much as its ports let out, and makes the report louder. The gas cuts the ports, so a soft metal wears the gun with every shot (a lead brake spends a gun in a few hundred shots) and steel barely ages it. |
| **Relief Vent** | Opens at a share of the chamber's rating set by its metal's yield strength against the barrel's: a weaker vent opens sooner. While it holds, the chamber sees no more than that, which prevents overpressure damage and a blast in your face. It leaks part of every shot's energy, less the harder its seat; a soft seat wears the gun each time it opens. |
| **Barrel Shroud** | Fins: the barrel sheds heat by the metal's conductivity over its mass, so copper sheds far more than steel. |
| **Eddy Sleeve** | A conducting tube round the muzzle drags the bullet once it has left the barrel, and the lost energy heats the sleeve. Drains **50%** of a **magnetic** bullet's energy at copper's conductivity (steel barely drags; a non-magnetic bullet only a tenth as much). Recoil is unchanged. The bullet leaves slower and quieter: slow it under the speed of sound and the crack goes. Costs muzzle energy and **1.5×** the drained share in extra heat. |
| **Selector Switch** | A switch on the trigger group that adds select fire: semi, burst or full auto, switched in hand. |

A suppressor, a brake and an eddy sleeve all go on the muzzle, so a gun has one of them.

A **bayonet** lands a blow that follows its blade's hardness; the Blueprint Table shows it.

A counterweight, bayonet, bipod, selector switch and resonance weight each add their metal to the gun's mass, so a denser metal makes a heavier gun.

Two fittings that add a trait also read their metal. A **thermal sleeve** takes up a share of the barrel's heat set by its metal's heat conductivity: a poor conductor takes up as little as half, so it closes on the barrel later and both its tightest group and its binding come at a hotter barrel. A **resonance weight** of a denser metal damps more, so a round may stray further from the tuned speed before the group opens; an iron weight is the reference. Both traits' descriptions show the share.

The resonance weight is threaded on the barrel, and its **Position** is drawn from 20 to 90 percent of the barrel's length from the breech, in steps of 10. The further toward the muzzle it sits, the faster the round it tunes the barrel for: about 250 m/s at 20 percent, about 810 m/s at 90 percent. An electric gun's weight works the same way.

### Fitting heat

A fitting takes the barrel's heat. Past its metal's service temperature it softens and what it did fades toward a bare barrel's. At its melting point it **runs off the gun** (*"The X runs off the gun."*) and has to be refitted. The Blueprint Table shows **Fitting wear** (the share of the gun's life a shot wears away through its fittings) and **Fitting limit** (the hottest barrel the weakest fitting survives).

### Fittings shaped from raw stock

These four are shaped at a bench from raw stock, and the material decides what they do. All four act on the shot as you aim it, so the HUD and the spec sheet show the effect. Their effect depends on live heat and light, so the Blueprint Table gloss shows each one's best case: a cold barrel, a dark room. A barrel jacket's gloss shows its cut of the cold spread the same way.

| Fitting | Made of | Effect |
| --- | --- | --- |
| **Obturator** | Leather, or any raw stock such as phantom membrane | A ring that seals a loose chamber (a Flat Ring, a Cup Seal that cuts the most kick, or a Double Ring that tightens the group most). The softer the material, the more it cuts: up to **25%** less kick and **15%** tighter group. Once the barrel is hotter than the material's oxidation temperature it has burned away and leaks: **10%** more kick and **20%** wider group, until the barrel cools. |
| **Hydraulic Buffer** | Something sticky: honey, slime | A sealed chamber of fluid the recoil pushes through. Honey takes kick to **50%** and slows the cycle by **30%**; thinner fluids do less. The fluid thins as the barrel heats and is no use at the round's ignition temperature. |
| **Lit Reticle** | Something luminous, as dust, a block, a rod, an ingot or raw stock: glowstone, redstone | Glowing mineral in the sight, needing no power. A **Dot** shows at light level 7 or less and tightens the group by up to **20%**; a **Ring** shows in dim light (11 or less) and tightens it less; a **Cross** shows only in deep dark (4 or less) and tightens it most. In daylight it does nothing. |
| **Magnetic Sear** | A magnetic metal: iron, steel, nickel | A magnet holds the sear: up to **15%** tighter group and a **10%** quicker cycle, scaled by the metal's [magnetism](Materials.md#magnetism). The pull fades as the barrel warms and is gone at the metal's Curie temperature. A non-magnetic metal does nothing. |

### Spell parts

A [Source Tuner, Mystic Field Manipulator or Ballistic Soul Channeler](Spell_Guns.md) is a fitting on the receiver that gives the gun's rounds a spell. A gun takes one of them.

### Changing a fitting

Add a fitting to a finished gun on the [Fit tab](Engineering_Table.md#fit-tab) of the Engineering Table. A gun takes one fitting to a slot, so to swap a suppressor for a brake, take the gun apart or swap the part in place with another of its own kind on the Repair tab.

### Fire control

A finished, live [circuit](Electronic_Circuit.md) clipped onto the receiver is a **fire control** fitting. It is optional.

- **Spread.** A quiet circuit tightens the group by up to 45%; a noisy one tightens it less, and a dead circuit not at all.
- **The range card.** While the gun is held, a card on the [HUD](Guns.md#the-hud) shows **Range**, **Lead** and **Drop** to what the crosshair is on, in meters, or *No target in range*. Lead is how far ahead of a moving target to aim and drop how far below the line of sight the shot falls; neither counts drag. A noisy circuit gives coarser figures.
- **Rangefinder.** It reaches 64 blocks, longer with the circuit's gain.
- **Heater.** A [tube](Vacuum_Tube.md) in a gun's circuit runs unheated, so it is slower and noisier.

A [Launcher](Launcher.md#fuse-control) takes a circuit for its fuse.

## The chamber

How much pressure a chamber holds is the barrel metal's **yield strength** times the barrel's **wall**, divided by **half the bore**:

> rating (Pu) = yield strength × wall (mm) ÷ (bore (mm) ÷ 2)

A standard round of gunpowder makes **3 Pu**; a chamber rated under the pressure is damaged by it, the further under the worse. A 9 mm chamber with a 3 mm wall holds:

| Barrel metal | Yield strength | 9 mm, 3 mm wall |
| --- | --- | --- |
| Netherite | 100 | 66.7 Pu |
| Hardened Steel | 75 | 50 Pu |
| Tempered Steel | 55 | 36.7 Pu |
| Steel | 12 | 8 Pu |
| Iron | 7.5 | 5 Pu |
| Wrought Iron | 12 | 8 Pu |
| Cast Iron | 14 | 9.3 Pu |
| Bronze | 8 | 5.3 Pu |
| Brass | 6 | 4 Pu |
| Zinc | 5 | 3.3 Pu |
| Copper | 3.5 | 2.3 Pu |
| Gold | 1.5 | 1 Pu |
| Tin | 1 | 0.7 Pu |
| Lead | 0.5 | 0.3 Pu |

Halving the bore doubles the rating; so does going from a 1.5 mm wall to 3 mm. The action then scales it: a bolt's locking lugs rate the same steel 25% higher, a pump or self-loading action holds it as is, a lever rates it 25% lower and a break action 40% lower, so a break gun takes shot and low-pressure rounds while a bolt rifle takes the hot ones.

**The receiver.** On a bolt, lever, pump, break or self-loading gun (any gun without a slide), the receiver holds the breech shut, so it caps the rating at **half its metal's yield strength**, less as the bore gets wider, whatever the barrel could take. A stronger receiver metal lifts the cap; a polymer or soft-metal receiver (lead, tin, polyethylene) holds only weak loads, and the chamber figure turns red when a round is over it. On a slide pistol the slide carries the breech, so the slide's metal sets the cap (higher per unit of yield than a receiver's, and it also falls as the bore widens) and the receiver takes none of the pressure.

A [Hoop](Hoop.md) shrunk onto the gun raises the rating, as the Blueprint Table shows and as the gun fires.

**A softening receiver.** Every receiver material has a service temperature, and the barrel's heat reaches the receiver. Polyethylene softens at **80 Tu**. Each shot fired with the barrel above the receiver's service temperature wears the gun faster, more the further over it runs, so a plastic frame wants a cool barrel.
