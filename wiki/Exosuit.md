# Exosuit

A powered suit built from ordinary modular [armor](Armor.md), or from purpose-built [Exosuit frames](#exosuit-frames), with fittings added at the [Engineering Table](Engineering_Table.md). A [Battery](Battery.md) in the chestplate powers **modules**, each one mechanism that does a different job on each piece it is fitted to, and the plain parts of the suit (plating, springs, treads, heat plates) work without power.

## Building the suit

Make the pieces as described on [Armor](Armor.md), then add parts on the [Fit tab](Engineering_Table.md#fit-tab) of the Engineering Table: the piece in the item slot, the part in an attachment slot (shape each at the bench for its stock first). The fittings:

| Fitting | Made from | Goes on | What it does |
| --- | --- | --- | --- |
| **Gauge** | a lens | any piece | Without any gauge the suit reports in words; with one it reports in figures, finer with clearer glass. The full step needs hard clear glass; a soft glass scratches and loses some of it. It takes lens or gem stock. |
| **Battery bay** | plates, 2 cells | chestplate | Holds the battery the whole suit runs on, and its plate adds a little armor. |
| **Suit Module** | a finished module built from casing, wiring and a mechanism part | any piece, one per upgrade slot | One upgrade; see [Upgrade modules](#upgrade-modules). |
| **Module Plating** | plate stock | any piece | An armored insert; see [Parts of the pieces](#parts-of-the-pieces). |
| **Module Thermal** | plate stock | chestplate, leggings | A heat plate. |
| **Module Spring**, **Module Tread** | rod or plate stock | boots | A spring and a tread. |

A plain armor piece has one upgrade slot. Exosuit frames carry one to four; the count is in the table below. [Exo Gloves](#exo-gloves) carry one or two.

## Exosuit frames

Four modular types, **Exo Helm**, **Exo Chest**, **Exo Legs** and **Exo Boots**, are powered frames drawn on the [Blueprint Table](Blueprint_Table.md) like armor and offered only while you hold the Exosuits Treatise ([Treatise](Treatise.md)). The drawing takes a **frame** (a Helm, Chest, Legs or Boots Frame, shaped from plate stock) and an **underlayer** lining, which starts as carbon fiber; a frame alone makes no item. Each frame is a **profile** that sets the body's shape, weight, armor and upgrade slots (in brackets below); [addons](#suit-addons) dress it. The fittings in the table above go on at the Fit tab of the Engineering Table. An unpowered frame works but is heavy and slow; strength and a battery remove that. Pieces mix freely. The piece takes its name from its frame variant, such as Full Exo Helm, or from a set name (see [Set names](#set-names)).

| Slot | Frame variants (upgrade slots) | Sealed variants |
| --- | --- | --- |
| Helm | Full (2), Half (2), Fishbowl (1), Trapezoid (2) | Full, Fishbowl |
| Chest | Slim (3), Plate (1), Tiered (2), Rig (4), Shell (1), Slab (3) | Shell |
| Legs | Slim (2), Strut (2), Heavy (1), Slab (2) | none |
| Boots | Boot (2), Sealed (1), Heavy (1) | Sealed |

On the helm, **Full** is the base profile: it seals once a view is fitted and carries the **Hidden Eyes** trait, so an enderman does not take your stare as one. **Half** is light and cannot seal. **Fishbowl** is a sealed glass dome with 1 upgrade slot and no deflection. **Trapezoid** is the heaviest helm, with the most plate and no seal; it looks like Fallout-style power armor, with a V brow, goggle lenses, a round respirator, filters, side discs, a lamp and an antenna. Fishbowl has the best seal.

The chest, legs and boots share the same pattern. **Slim** chest and legs and the **Boot** are the base profiles, light and lightly armored. The **Plate** chest has a front breastplate and **Tiered** layered shells, each with more plate. The **Rig** is an open harness with the most slots and no seal, and the **Shell** is sealed with a box on the back. **Slab** chest and legs and the **Heavy** boot are the heaviest, with the most plate. **Strut** legs are open and light. **Sealed** boots seal.

An exo suit protects more through more and thicker plate, and pays for it in mass and [slow](Armor.md#what-it-gives).

### Set names

A piece that holds a matching profile and parts takes its set's name in place of its variant name. A set that lacks a slot leaves that piece with its variant name. Modules count when held in an upgrade slot; a mount is a gun mount module of the named kind.

| Set | Helm | Chest | Legs | Boots |
| --- | --- | --- | --- | --- |
| Stark | Full; Eyes view, Module Optic, Module Program Host | Slim; Module Thruster, any mount | Slim; knee servo, Module Actuator, Module Thruster | Boot; toe cap, Module Thruster, Module Spring |
| Marine | Full; Visor view, chin guard, Module Plating | Plate; pauldron, belt, Module Plating | Slim; greaves, Module Plating | Boot; instep plate, Module Plating |
| Mecha | Full; faceplate, cheek plates, Module Optic, Module Program Host | Tiered; pauldron, Module Actuator | Slim; hip skirt, Module Actuator | Boot; toe cap, Module Actuator |
| Gapnaut's | Fishbowl; Module Filter, Module Optic | Shell; Module Filter, Module Heat Pump, Module Dispenser, heat plate | Strut; heat plate, conduit | Sealed; Module Coil, Module Tread |
| Wastelander's | Trapezoid; Module Optic, Module Filter | Slab; pauldron, Module Dispenser, Module Plating | Slab; Module Actuator, Module Plating | Heavy; Module Tread, Module Spring |
| Bounty Hunter's | Full; T Visor view, Module Optic | Plate; pauldron, Module Thruster, Module Winch, any mount | Slim; hip mount, Module Thruster | none |
| Stalker's | Half; Eyes view, Module Optic | Rig; cloak mask, shoulder mount | none | Boot; talons, toe studs |

### Frame traits

- **Heavy** legs and **Sabatons** carry **Trample**: a landing from 3 or more blocks slams every creature within 1.5 blocks, throws a shockwave and halves the fall damage you take. Worn together they land one slam.
- **Strut** legs carry **Stride**: you walk 10% faster and step up 0.4 blocks higher while they are worn.
- The **Talons** addon, fitted on any boot, carries the grip of hobnails on ice, with audible claws. Sneaking against a wall in the air holds you there and stops the fall; pushing forward then climbs at about 2.4 blocks a second. A powered suit pays for the hold from its battery; with the suit off or unpowered, holding on wears the claws by 1 point a second.

### Helm view

A Full, Half or Trapezoid helm takes an optional **Exo View**, a shaped part made at the part bench from glass stock (a glass pane, a lens or a gem) and fitted in the helm's view slot. The view sets how much of the face is glass:

| Shape | Share of the face that is glass |
| --- | --- |
| Eyes | 10% |
| Goggles | 15% |
| T Visor | 20% |
| Visor | 40%, set from 10 to 90% by its **Window** axis |

The window holds only as well as its glass does: a tough glass holds a hit, a weak glass is the thin place in the helm. A wider window is lighter. The Fishbowl helm ignores the view; its dome, 80% glass, is the window.

With no view the face is open: 15% of it is unarmored and the helm cannot seal, so there is no sealed suit and no respirator seal.

```recipe
feedback:exo_view
```

### Sealing

A sealed variant has a **Seal** figure on the Blueprint Table. You are **sealed** while both your head and your chest piece are sealed frames; a Full helm counts as sealed only with a view fitted. A sealed wearer takes a twentieth of any gas or fume dose, cannot be choked by a smoke cloud, and under water breathes from an air cylinder fitted to the suit.

A sealed suit sheds its waste heat more slowly, by the mean seal of the four pieces. A heat plate (Module Thermal) and a coolant loop (see [Weight and heat](#weight-and-heat)) offset it.

### Respirator parts on a frame

A helm or chest frame can carry a **filter cartridge** or an **air cylinder**, the parts of a [Respirator](Respirator.md). The suit then gives the respirator's behavior, thin air and fume cut included, without a Face curio.

### Worn look

Each frame variant has its own inventory icon, in the frame's color with the underlayer's color on a second layer. A loose frame shows the same icon as the finished piece.

The dark cubes of the suit take the underlayer's color. Exo chests and their undersuit sleeves end at the wrist and leave the hand bare for a [glove](Accessories.md#glove) or [Exo Gloves](#exo-gloves). A worn [bracer](Accessories.md#bracer) or [Exo Bracer](Exo_Bracer.md) with its Curios visibility on hides the chest's vambraces so it shows. Glass parts (the visor, the dome, the eyes) are see-through, in the Blueprint Table preview as well. The helm's glass takes the color of the fitted view's material (glass is pale blue).

An optional **accent** on any of the four frames is a [Trim Plate](Trim_Plate.md). Each pattern has a powered-frame reading. On the Full helm the trim is a faceplate with a different design per pattern, and on the Slab chest, legs and boots it is a paint job on the vambraces and thighs, and a badge on the breastplate. A fitted pauldron takes the chest's trim pattern, and the slab pauldron shows the painted livery.

An air cylinder fitted on the chest shows back tanks with hoses.

### Suit addons

Every exo piece takes optional addon parts at the Blueprint Table, on any profile. An addon is drawn on the worn suit in its own material's color. An addon that repeats a shape the frame variant already draws is not drawn a second time. Most give a small armor share or only add weight; the rest add a fitting's effect (see [Armor](Armor.md#fittings)).

Five addons are shaped parts, made at the part bench from plate, sheet or ingot stock:

| Part | Piece | Variants |
| --- | --- | --- |
| **Exo Faceplate** | helm | jaw, brow |
| **Exo Crest** | helm | one ridge with a **height** axis (20 to 100 mm) |
| **Exo Pauldron** | chest | round, winged, slab |
| **Exo Belt** | chest, legs | plain, wide, buckled |
| **Exo Toe Cap** | boots | round, blunt, spike |

The crest's height band (low, mid, tall) picks the crest's look; a taller crest weighs more. The belt also takes leather or cloth.

| Piece | Addon | What it gives |
| --- | --- | --- |
| Helm | Ear pods, crown vents, grille, crest | Weight only. |
| Helm | Cheek plates, brow band, faceplate, visor frame (plate stock; frame plates around the face) | A small armor share. |
| Helm | Roll cage (two rod or ingot pieces; bars arched over the crown) | Armor and weight; a harder, tougher metal gives more armor. |
| Helm | Chin guard | Works as a collar: a harder metal adds pierce resistance. |
| Helm | Side lamp (lens, gem or glass pane) | Glows while the suit is powered. |
| Helm | Antenna (rod or wire) | Radio links reach further: one antenna about 22% further, a pair on both ends of a link 50%. |
| Helm | Glare brim (ingot or plate) | Blinding and darkness last about 30% shorter, as with a glare curio, and the view is slightly dimmed. |
| Chest | Pauldron | Works as a pauldron: a tougher metal adds armor toughness. [Lends Barge](Skills.md#skills-from-gear). |
| Chest | Spine plate | A small armor share. |
| Chest | Neck ring | Works as a collar. |
| Chest, legs | Conduit (wire with good electrical conduction), belt | Weight only. |
| Legs | Knee servo | Works as a poleyn: a more competent metal raises durability. [Lends Vault](Skills.md#skills-from-gear). |
| Legs | Greaves | Work as a poleyn: a more competent metal raises durability, and they add a little armor. |
| Legs | Hip skirt, shin guard | A small armor share. |
| Boots | Toe cap, sole plate, instep plate | A small armor share. A blunt or spike toe cap [lends Kick](Skills.md#skills-from-gear). |
| Boots | Talons | The grip, slip resistance and wall climb described under [Frame traits](#frame-traits). |
| Boots | Toe studs | Work as hobnails: a higher-friction metal adds knockback resistance. [Lend Kick](Skills.md#skills-from-gear). |
| Boots | Skate blades (ingot or plate) | On ice and other slick blocks you gather speed while pushing, up to about 9 blocks a second. On firm ground they drag and slow you. |
| Boots | Snow plates (ingot or plate) | Walk on top of powder snow like leather boots; sneak to sink. |
| Boots | Insulated sole (ingot or plate) | Magma blocks do no damage. |
| Any piece | Camo netting (wire or sheet) | The wearer shows cooler on a powered suit's [thermal view](#thermal-view). With netting on all four pieces, the wearer may not show at all. |
| Boots | Ankle strap (strong material) | Weight only. |

### Exo Gloves

**Exo Gloves** are the suit's hands, worn in the Curios hands slot and assembled at the [Engineering Table](Engineering_Table.md) (Exosuits Treatise, see [Treatise](Treatise.md)). They hit, armor and share attunements like a plated [glove](Accessories.md#glove), and their upgrade slots hold [suit modules](#upgrade-modules); a plain glove has no upgrade slots.

```recipe
feedback:exo_gloves
```

- **Frame** (required; a Gloves Frame shaped from ingot or plate stock): gives barehanded hit damage, armor and attunement share.
- **Underglove** (required; hide, mat or cloth): sets the grip and how much heat stays off the hand.
- **Lining** (optional), **wrist cuff** (optional; plate or sheet: armor, and a little swing speed lost to its weight) and **accent** (optional; a [Trim Plate](Trim_Plate.md)).
- **Upgrade slots**: suit modules, as many as the frame powers.
- **Addons** (optional): knuckle plates (ingot, plate or nugget) make punches harder; finger plates (plate or sheet) add armor and make the grip stiffer and less sure; a palm boss (ingot or plate) adds a little armor, and a palm-mounted gun aimed by a circuit wanders less off its aim and passes less barrel heat into the suit; a forearm spike (ingot, nugget or gem) makes punches a little harder and [lends Uppercut](Skills.md#skills-from-gear). Harder metal makes each addon's effect stronger.

| Frame | Upgrade slots | Notes |
| --- | --- | --- |
| Slim | 2 | Light; close over the back of the hand. |
| Gauntlet | 1 | Armored to the forearm; the most armor and the heaviest. |
| Claw | 1 | Long finger blades; a barehanded hit opens a bleed (1 damage a second for 5 seconds), as the glove's claw plate does. |

The palm [gun mount](#gun-mounts), the [Module Blade](#blades) and the Module Actuator's [Grip](#grip) go in an upgrade slot of these gloves. Grip, padding and heat protection work as on a [glove](Accessories.md#grip-and-padding).

## The battery

Open the **Suit diagnostic** screen (key `J`) and use **Fit battery** or **Take battery** to seat or remove a [Battery](Battery.md) from your inventory. The diagnostic shows each piece, the charge, the draw, the suit's mass, each module's loss and the condition. Without a battery, or with it flat, the suit is dead weight and the plate is plain armor.

Charge the battery by taking the suit's battery out and seating it in a [Charger](Charger.md), or by standing in a [Charging Gantry](Charger.md#charging-gantry) with the suit on.

## Controls

- `J`: the Suit diagnostic screen. It lists the suit's switches; the number keys `1` to `9` toggle them in the order listed.
- With an [Exo Bracer](Exo_Bracer.md) worn, the diagnostic screen has a **Wrist** button.
- The five **cast keys** fire the suit's casts, which sit in cast slots like any other technique ([Combat](Combat.md#casts-and-stamina)).

## Switches and casts

A **switch** stays on or off until you toggle it on the diagnostic screen. A **cast** is an act you fire once, or hold, with a cast key; a piece grants its casts while worn, they draw charge and heat from the suit, and a cast has a cooldown. Several modules that give the same cast add their charges together.

| Switch | Given by | What it does |
| --- | --- | --- |
| **Optic** | Module Optic in the helm | A short focal length gives longer reach for blocks and attacks, a long one extends the thermal view. |
| **Night sight** | Module Optic in the helm, with clear enough glass | Night vision with a phosphor look. |
| **Thermal** | Module Optic in the helm with sensor fiber | A false-color view of true temperatures; see [Thermal view](#thermal-view). |
| **Stride** | Module Actuator in the legs | A short stroke walks faster, a long stroke steps up higher. Draws charge while you move. |
| **Electromagnet** | Module Coil in the chest | Pulls loose magnetic items to you. |
| **Mag boots** | Module Coil in the boots | Holds you to magnetic blocks, on a floor, wall or ceiling. |
| **Thermal mask** | Module Mask in the chest, with a circuit | Other wearers' thermal view does not show you. Draws charge all the while. |
| **Jet flight** | Module Thruster in the chest or the boots | Hold jump in the air to fly; see [Jet flight](#jet-flight). |

| Cast | Given by | What it does |
| --- | --- | --- |
| **Scan** | Module Optic in the helm, with a circuit | Every living thing in the cone ahead glows for a while, [allies](Combat.md#allies) excepted. |
| **Ram** | Module Actuator in the chest | A shoulder charge: a shockwave that knocks back and hurts everything near. |
| **Dash** (held) | Module Thruster in the legs | Thrusts you along while the key is down, burning fuel. Thin air (the End) gives less thrust. |
| **Burst** | Module Thruster in the boots | A single burst of thrust along the direction you look. |
| **EMP** | Module Coil in the chest, with a cell | Nearby creatures are slowed, weakened and blinded. A charged [Jar Baton](Jar_Baton.md) in your pack makes it stronger. |
| **Vent** | Module Heat Pump in the chest | Vents most of the suit's heat at once, which can end a heat cut-out. |
| **Dose** | Module Dispenser in the chest | Takes a measured dose from a vial in your pack. |
| **Reel** (held) | Module Winch in the chest | Reels a line to what you aim at while the key is down. |
| **Volley** | Module Gun Mount | Every mounted gun fires at once; see [Gun mounts](#gun-mounts). Adds a large step of heat. |
| **Ripple** | Module Gun Mount | The mounted guns fire one after another. |
| **Blades** (held) | Module Blade in an Exo Glove | Swings a pair of blades out from the forearms while the key is down; see [Blades](#blades). |

Ram, EMP and Scan pass over [allies](Combat.md#allies).

A Module Thruster in the chest or the boots also opens [casts for skills you know](Skills.md#casts-opened-by-gear):

- [Rocket Uppercut](Skills.md#rocket-uppercut), with [Uppercut](Skills.md#heavy).
- [Scorch](Skills.md#scorch), with [Slam](Skills.md#afflict).
- [Air Step](Skills.md#air-step), with [Shadow Step](Skills.md#dodge).
- [Afterburner](Skills.md#afterburner), with [Barge](Skills.md#tank).
- [Exhaust Seal](Skills.md#exhaust-seal), with [Cauterize](Skills.md#rally).
- [Skim](Skills.md#skim), with [Slide](Skills.md#dodge).
- [Dogfight](Skills.md#dogfight), with [Chase](Skills.md#pressure).
- [Meteor](Skills.md#meteor), with [Exploit](Skills.md#finisher).
- [Backblast](Skills.md#backblast), with [Return Fire](Skills.md#parry).
- [Long Ball](Skills.md#long-ball), with [Fastball](Skills.md#rally).

Other fittings open casts too: a gun mount ([Return Salvo](Skills.md#return-salvo), [Broadside](Skills.md#broadside), [Split Fire](Skills.md#split-fire)), a Module Blade ([Scissor](Skills.md#scissor), [Mincer](Skills.md#mincer), [Reaper](Skills.md#reaper)), powered Exo Gloves ([Overdrive](Skills.md#overdrive)), a Module Mask ([Warm Body](Skills.md#warm-body)), a battery ([Jump Lead](Skills.md#jump-lead)), a Module Spring ([Pogo](Skills.md#pogo), [Spring Heel](Skills.md#spring-heel), [Pinball](Skills.md#pinball)), a Module Dispenser ([Cloud Nine](Skills.md#cloud-nine) and the other [dispenser casts](Skills.md#dispenser-casts)) and talons ([Cling](Skills.md#cling)).

A powered Module Winch in the chest also opens [casts for skills you know](Skills.md#winch-casts). They heat the suit and draw its charge:

- [Reel In](Skills.md#reel-in), with [Grab](Skills.md#tank).
- [Wrecking Ball](Skills.md#wrecking-ball), with [Throw](Skills.md#heavy).
- [Slingshot](Skills.md#slingshot), with [Vault](Skills.md#dodge).
- [String Up](Skills.md#string-up), with [Size Up](Skills.md#finisher).
- [Chain Gang](Skills.md#chain-gang), with [Drag In](Skills.md#afflict).
- [Rescue Line](Skills.md#rescue-line), with [Step In](Skills.md#rally).
- [Disarm](Skills.md#disarm), with [Riposte](Skills.md#parry).
- [Pendulum](Skills.md#pendulum), with [Wall Kick](Skills.md#dodge).
- [Zipline](Skills.md#zipline), with [Chase](Skills.md#pressure).
- [Harpoon](Skills.md#harpoon), with [Leave It In](Skills.md#heavy) and a barbed weapon.
- [Tow](Skills.md#tow), with [On Your Feet](Skills.md#rally).

A powered Module Coil also opens [casts for skills you know](Skills.md#coil-casts). They heat the suit and draw its charge:

- [Lodestone](Skills.md#lodestone), chest, with [Pick on Me](Skills.md#tank).
- [Slow Cooker](Skills.md#slow-cooker), chest, with [Flashpoint](Skills.md#afflict).
- [Jolt](Skills.md#jolt), chest with a cell, with [On Your Feet](Skills.md#rally).
- [Railcoin](Skills.md#railcoin), chest, with [Coin Flip](Skills.md#finisher).
- [Catch Field](Skills.md#catch-field), chest, with [Return Fire](Skills.md#parry).
- [Rail Run](Skills.md#rail-run), boots, with [Wall Kick](Skills.md#dodge).

A powered Module Heat Pump in the chest also opens [casts for skills you know](Skills.md#heat-pump-casts). They heat the suit and draw its charge:

- [Cold Snap](Skills.md#cold-snap), with [Steam Burst](Skills.md#afflict).
- [Heat Sink](Skills.md#heat-sink), with [Grit Teeth](Skills.md#tank).
- [Cold Barrel](Skills.md#cold-barrel), with [Walking Fire](Skills.md#pressure).

A powered Module Dispenser in the chest also opens [casts for skills you know](Skills.md#dispenser-casts). They heat the suit and draw its charge:

- [Mist](Skills.md#mist), with [Share Dose](Skills.md#rally).
- [Slick](Skills.md#slick), with [Pocket Sand](Skills.md#dodge).
- [Needle](Skills.md#needle), with [Quiet Kill](Skills.md#finisher).
- [Cloud](Skills.md#cloud), with [Panic](Skills.md#afflict).
- [Drip](Skills.md#drip), with [Rising Tempo](Skills.md#pressure).

Strength is always on while the suit is powered and has no switch: a Module Actuator in the chest cancels the suit's weight slowdown, raises what a [Backpack](Backpack.md) can carry before it slows you, and adds attack damage and block-breaking speed.

A module fitted to a piece where its mechanism does nothing gives nothing there, and the diagnostic screen lists it as idle.

### Jet flight

With **Jet flight** on, holding jump in the air lifts you. Every lifting thruster, the chest's backpack jet and the boots' bells, adds its lift to one total. Only the backpack steers: the movement keys move you through the air, up to about sprint speed. Flight burns fuel from the first fluid container in your pack whose fluid burns, and charge. Flames and smoke come out of the bells. Thin air gives less lift.

### Thermal view

Floor items, hot blocks and machines show at their real [Tu](Units.md), mobs by a body-heat class (warm-blooded, cold-blooded and so on), and lava. Walls block it. The reticle names the temperature of what is nearest the crosshair: a word, or a figure if the suit has a gauge. More fiber in the optic's sensor reaches farther.

## Upgrade modules

A **Suit Module** is a finished item shaped at a bench and assembled at the [Engineering Table](Engineering_Table.md) like any other complex item. It is one **mechanism** built from a casing, wiring and one mechanism part, with a Dynamotor, circuit or cell where the mechanism needs one. A design with two mechanism parts is refused. Modules need a treatise; see [Learning a module](#learning-a-module). A module can be drawn and printed at the [Blueprint Table](Blueprint_Table.md): a drawing holds no Dynamotor, circuit or cell, and its figures assume a middling one.

```recipe
feedback:suit_module
```

- **Module Casing**: plate, 2 cells. Its material sets the module's weight.
- **Module Wiring**: wire, 1 to 4 turns. The conductor sets how much of what the module draws is wasted as heat, and how much current it carries: a module wired for less than its mechanism wants runs at that share of its power.
- **Mechanism part**: one of eleven kinds (Module Optic, Module Actuator, Module Thruster, Module Coil, Module Heat Pump, Module Mask, Module Dispenser, Module Winch, Module Gun Mount, Module Program Host, Module Blade), cut from an ingot, plate or rod and tuned by one setting (focal length, stroke, bore, core length, flow, thickness, dose, drum or blade length). The material sets how strongly the upgrade works. Optic ones follow the glass, thruster ones the melting point, coils whether it is magnetic, heat pumps the thermal conductivity, masks how poorly it conducts, dispensers the corrosion resistance, winches the line's strength and blades the hardness of the edge.
- **Support parts**: some mechanisms need a **controller** (a circuit), a **power cell** (a [Battery](Battery.md)) or a **motor** set in the module's motor slot, which takes a [Dynamotor](Dynamotor.md), as the table below lists. A better circuit, a higher-capacity battery or a Dynamotor rated for more current makes the upgrade stronger. The Engineering Table does not make a module whose mechanism needs a support part that is missing, and a support slot the mechanism does not call for cannot be filled (a mounted gun on a mechanism that is not a gun mount).
- **Thermal sensor**: a Module Optic can carry a run of conductive or clear fiber. Each cell lets the suit see heat farther.

To fit a module, put the armor piece in the item slot of the Engineering Table's Fit tab and the module in an attachment slot; it goes into one of the piece's upgrade slots. What it does depends on the piece it sits in (see [Switches and casts](#switches-and-casts)). Taking the piece apart on the Repair tab gives the modules back whole. The Suit diagnostic screen (`J`) shows the module in each slot.

A Module Actuator has a **Bore** (in mm, up to 40) that you set on the drawing and cut with a drill. It wants a bore of about 16 mm: the closer the cut is to that size, the stronger the upgrade; far off, it works at about half strength. A part left uncut still works.

Modules work whenever the suit is powered; some draw charge as they act. An [Exo Bracer](Exo_Bracer.md#modules) also runs the optic (Scan), winch, dispenser and program host.

| Mechanism | Needs | On which piece, and what it does |
| --- | --- | --- |
| Module Optic | circuit for Scan | **Helm:** Optic, Night sight, Thermal (with sensor fiber) and Scan. Glass clarity sets the power; a short focal length is a wide field and short reach, a long one is a narrow field that reaches farther. |
| Module Actuator | Dynamotor in the motor slot | **Chest:** strength and Ram. **Legs:** Stride. A short stroke speeds walking, a long one lifts you over steps. **Exo Gloves:** Grip; see [Grip](#grip). |
| Module Thruster | none | **Chest:** a backpack jet for Jet flight, which steers. **Legs:** Dash. **Boots:** heel bells for Jet flight, and Burst. A nozzle tuned by bore (8 to 40 mm). It burns fuel drawn from the first fluid container in your pack whose fluid burns, such as a bucket of fuel; the hotter the flame, the harder it pushes. A wide bore pushes harder and burns faster; a nozzle metal with a higher melting point works better. It needs air or a fuel that carries its own oxygen, and with no fuel in the pack nothing fires. |
| Module Coil | cell for EMP | **Chest:** Electromagnet and EMP. **Boots:** Mag boots. Tuned by core length: an iron-like core carries the field best; a long core (over 8 cm) reaches farther, a short one pulls harder. A charged [Jar Baton](Jar_Baton.md) carried in the pack is emptied into the EMP, which then hits harder, reaches farther and lasts longer; the baton is left empty. |
| Module Heat Pump | Dynamotor in the motor slot | **Chest:** the coolant loop and Vent; see [Weight and heat](#weight-and-heat). A fast flow moves more coolant and more heat, and draws more current. |
| Module Mask | circuit | **Chest:** Thermal mask. A thicker layer of a poorer conductor hides the wearer better. |
| Module Dispenser | none | **Chest:** Dose. Tuned by dose (50 to 500 mB): a small dose is gentle and frugal, a large one is strong and drains the vial. A metal that resists corrosion works better. It draws a little charge. |
| Module Winch | Dynamotor in the motor slot | **Chest:** Reel. A body lighter than you comes to you; a heavier one or a block brings you to it. The line's material sets the load and the reach; a big drum reels fast and pulls soft. |
| Module Gun Mount | Dynamotor in the motor slot | **Chest, legs, Exo Gloves:** Volley and Ripple; see [Gun mounts](#gun-mounts). |
| Module Program Host | circuit | **Helm** and [Exo Bracer](Exo_Bracer.md): runs a [Feedtape](Feedtape_Language.md) program from a Punch Card; see [Program host](#program-host). |
| Module Blade | Dynamotor in the motor slot | **Exo Gloves:** Blades; see [Blades](#blades). Blade length runs from 20 to 60 cm. |

### Gun mounts

A **Module Gun Mount** holds one gun whole in its mounted-gun slot, and needs a Dynamotor in the module's motor slot. The gun must be a gun, electric gun, launcher or caster built with the [Mount Grip](Gun_Parts.md#grips-from-bone-and-wood) variant of its grip; it cannot be fired by hand. The mount is cut in one of six kinds, which set the piece it works on and the guns it takes by their receiver:

| Kind | Piece | Takes |
| --- | --- | --- |
| Back | chestplate | handgun, long gun, squirt frame |
| Arm | chestplate | handgun, long gun, machine gun, squirt frame, lance frame |
| Shoulder | chestplate | any gun |
| Chest | chestplate | electric handgun |
| Hip | leggings | handgun |
| Palm | [Exo Gloves](#exo-gloves) | electric handgun |

The module refuses a gun its kind does not take. A mount in the wrong piece does nothing.

**Volley** fires every mount at once; **Ripple** fires them one after another. Both sit on the cast keys. A firearm reloads from loose rounds in your pack. An electric gun with no cell of its own draws on the suit's bay battery, or else on the battery fitting of a worn [Backpack](Backpack.md). A caster with an empty tank fills it from the first bucket or tank in your inventory before firing; the emptied vessel stays in its slot. Each mount shot also costs a little suit power. The barrel heat of each shot goes into the suit's heat. A circuit in the module aims at the nearest hostile in sight: its gain sets the range and its noise the aiming error; without a circuit, or with no target, the gun fires along your look. Every shot leaves from the mount's point on the suit.

### Program host

A **Module Program Host** in the helm or an [Exo Bracer](Exo_Bracer.md) holds one printed Punch Card (see [Controller](Controller.md)) whole in its program-card slot and needs a circuit in the module. The program runs on the wearer while the suit or bracer holding it is powered. The circuit sets how fast it steps and how large the program may be ([Capacity](Programming.md#capacity)). A program larger than the circuit allows is refused. The module draws power and makes heat like any module. The program restarts when you log in.

Write the card at the [Programmer](Programming.md). The program reaches the wearer's channels through the `self` table, as `self.health()` or `self.switch_night()` ([Feedtape](Feedtape_Language.md#self)); a channel is named in lower case with underscores.

Senses a program can read:

- health, hunger and stamina, each as a share
- the suit's heat (Tu) and charge (as a share)
- falling speed
- in water, on fire
- from the last [Scan](#switches-and-casts): the number of hostiles and the nearest one's distance
- the state of each of the suit's switches
- the charge of a worn Exo Bracer's battery, as a share (`bracer_charge`)
- during [Mark and Fire](Skills.md#mark-and-fire): whether a creature is picked (`mark_picked`), its distance (`mark_distance`), the hit chance of the chosen part (`mark_chance`) and the marks laid (`mark_count`)

Actions a program can drive:

- each switch of the suit, on or off, if the suit can run it
- the five cast keys. A signal turning on presses the key and fires whatever you have slotted there, a ring or bangle cast included, with every check a key press has (ready, rearm, stamina, charge). A held cast stays held while the signal stays on and is released when it turns off.
- [Mark and Fire](Skills.md#mark-and-fire), with the skill or a running [Targeting](Exo_Bracer.md#targeting) disk. Each acts when its signal turns on: `mark_prev`, `mark_next`, `mark_head`, `mark_chest`, `mark_legs`, `mark_feet`, `mark_lay` and `mark_fire`. All but `mark_fire` start the cast if it is not held, at its usual stamina cost.

Examples: Vent when the suit's heat passes a figure; fire a healing cast when health falls under a share; switch Jet flight on when you fall fast; fire Scan every few seconds and switch Thermal mask on when a hostile is near.

### Blades

A **Module Blade** works only in an upgrade slot of an [Exo Glove](#exo-gloves) and needs a Dynamotor in the module's motor slot. It is built from a body (ingot, plate or rod) and an edge (plate or ingot). Its length sets the band: up to 35 cm is a short blade, longer a long blade.

Holding the **Blades** cast key swings a pair of blades out from the forearms. Swinging them out costs charge and heat and uses one charge of the cast; a second Module Blade is a spare charge, and the cast rests a moment after the last charge. While they are out the suit draws a small steady current and makes a little heat. Letting go of the key, losing power or a heat cut-out puts them back.

With the blades out and an empty main hand:

- Each blow hits harder, more with a longer blade and a harder edge (a steel edge beats copper). The blows count as slash.
- Reach grows with the blade's length, and a long blade swings slower than a short one.
- They cut what a sword cuts (cobweb, leaves, bamboo and the like) at sword speed, and cobwebs drop string.

Holding anything makes the blades do nothing. Each blade hit wears the glove by one point, and more when the target's armor is harder than the edge; each block cut wears it by one point. On the worn suit the housings sit on the back of the forearm and a broad blade unfolds past the fist.

### Grip

A **Module Actuator** in an upgrade slot of an [Exo Glove](#exo-gloves) works the hand while the suit is powered, with no switch, and draws a small steady current. It needs a Dynamotor in its motor slot. Two actuators in one glove add.

- **Long stroke (force):** strokes of [hand work](Hand_Tools.md) (a hammer, file or drill on a held piece, in [Tongs](Hazards.md#clamping-a-piece) or in a [Vice](Vice.md)) land harder. It adds to the glove's [grip](Accessories.md#grip-and-padding): a weapon dropped by a disarming shot can be picked up sooner, and the hand holds a loaded [grapple](Grapple.md) line without burning. It also raises what a [Backpack](Backpack.md#overloading) can carry before it slows you, adding to a chest actuator.
- **Short stroke (speed):** strokes of hand work land faster, and bare-hand digging is faster.

### How modules look

A module in an upgrade slot shows on the worn suit in the color of its casing. A second module of the same kind on one piece shows a second copy beside the first.

| Module | Piece | Look |
| --- | --- | --- |
| Optic | helm | barrel with a lens on the left temple; the lens lights while Optic is on |
| Program Host | helm | card reader on the right with a status lamp, lit while the suit has charge; a held Punch Card sticks out |
| Actuator | chest, legs, Exo Gloves | drums at the back of the shoulders and a spine rod on the chest; thigh pistons on the legs; a servo drum on the front of the wrist with tendon rods on the gloves |
| Thruster | chest, legs, boots | backpack jet with two nozzles and bells on the chest; calf pods on the legs; heel bells on the boots |
| Coil | chest, boots | magnet hoop round the upper chest, lit while Electromagnet is on; sole plates on the boots, lit while Mag boots is on |
| Heat Pump | chest | radiator on the back with fins and coolant lines |
| Mask | chest | emitter studs, lit while Thermal mask is on |
| Dispenser | chest | vial housing on the left chest |
| Winch | chest | drum on the right hip front and a fairlead on the right shoulder |
| Gun Mount | chest, legs, Exo Gloves | hardware by kind with the mounted gun drawn on it: back rails, right forearm hardpoint, right shoulder turret, chest aperture lens, right hip holster; a palm mount's gun is drawn along the left hand |

### Parts of the pieces

Plating, springs, treads, heat plates and filter beds are parts of the suit pieces themselves, fitted at the Fit tab, and work without charge. They show on the worn suit: armor plates, heat plates with fins, filter canisters (helm jaw and chest), springs (back of the knee and heel strut), treads under the boots, and a battery bay slab on the chest's back.

| Part | Goes on | What it does |
| --- | --- | --- |
| Module Plating | any piece | An armored insert, tuned by thickness. A thin plate (3 mm or less) cuts projectile damage; a thick one cuts blast damage and resists knockback. A harder, tougher metal works better. |
| Module Thermal | chestplate, leggings | A heat plate, tuned by thickness. A thin plate (3 mm or less) sheds the suit's heat faster; a thick one cuts fire damage and keeps frost off. The better the metal conducts heat, the harder it works. |
| Module Spring | boots | Stroke is tuned; the stock must have yield strength. A short stroke kicks the jump higher; a long one adds safe fall and a landing rebound that hurts everything within 3 blocks except [allies](Combat.md#allies) after a fall of 3 or more blocks. |
| Module Tread | boots | Span is tuned. Narrow grips soft ground and webs; wide swims better. |
| Module Filter | helm, chestplate | A cartridge with a porous media slot (charcoal or brick) and a bed depth. A thin bed (3 cm or less) lengthens breath; a deep bed clears poison, nausea and hunger, only while the suit is powered. |

### Reading a drawing

A module drawing on the [Blueprint Table](Blueprint_Table.md) lists the mechanism's strength in percent and one headline figure: lens reach, actuator stride, thruster push, magnet pull radius, heat pump flow, dose (mB) or winch pull. Hover it for what the module does on each piece and, where it draws charge, its cost in Eu. It also lists the draw in Eu/t and the module's whole mass.

A drawing with a Dynamotor, controller or cell predicts power as if a middling one were fitted.

### Learning a module

A module is drawn at the [Blueprint Table](Blueprint_Table.md), and assembled at the Engineering Table, only while you hold the Exosuits Treatise ([Treatise](Treatise.md)). A blueprint is optional at assembly; it judges the fit against the drawing, and a [Blueprint Book](Blueprint_Table.md#blueprint-book) in the blueprint slot offers every sheet inside it.

Blueprints come from:

- Rare finds in chests.
- Drawing it yourself at the Blueprint Table and printing it.
- Measuring: take a module apart on the Treatise tab of the Engineering Table with blank paper in the blank slot, and the paper becomes a blueprint of that design.

A module's casing, mechanism part and wiring take [attunements](Enchanting_Table.md#on-a-suit-module) like armor.

### The circuit in a module

A module's circuit is a [circuit](Electronic_Circuit.md), read at the warmth it has.

- **Gain** widens the Scan cast's reach and the thermal view's range; the more gain, the less each point adds.
- **Noise** makes a scan miss some creatures and smears the distance a shared scan reports. A quiet circuit misses few.
- **Heater.** A circuit with a [tube](Vacuum_Tube.md) draws its heater's current from the suit's battery every moment the suit is powered, which is how the suit keeps it warm. An unpowered suit stops the scan and the heater together; a cold tube gives no gain.
- Without a circuit the thermal view works at its base range and there is no Scan.

### Sharing a scan

Use an [Endernet Upgrade](Endernet_Upgrade.md) in the air while wearing the suit to bond the suit to its [Data Port](Data_Port.md). An [Exo Bracer](Exo_Bracer.md) holding a bonded upgrade posts its scans to its own pair. Each scan posts what it found to the port at the other end, which offers it to a [Controller](Controller.md) as sense channels: **creatures**, **hostile**, **nearest** (blocks) and **reach** (blocks). Each reading spends [Liquid Teleportant](Liquid_Teleportant.md) and bandwidth from the port, more for a greater distance, and works in one dimension only. A reading goes stale after a short while without a new scan. A robot leashed to the same port takes precedence.

## Weight and heat

The suit's mass counts toward the walking slowdown of [worn armor](Armor.md#what-it-gives); strength cancels it.

Modules waste a share of what they draw as heat, and the suit warms. It sheds heat to the air, faster in water, rain and cold biomes, slower in the Nether. Above **110 Tu** the modules cut out until the suit falls under **80 Tu**; see [Heat](Heat.md).

A Module Heat Pump in the chest runs a **coolant**: the first fluid container in your pack holding a cool fluid that has a specific heat (water, glycol, brine and the like) makes the suit shed heat faster, the more so the higher the fluid's specific heat. The fluid drains slowly, in proportion to the heat it carries off. Lava and molten metal do not work as coolant. A thin heat plate sheds heat without a pump, and Vent dumps most of the heat at once.

## HUD

The suit's diagnostic screen slides its parts in the first time it opens in a session; any click skips that. Every other opening shows everything at once.

A card at the bottom left shows a lamp for each switch the suit has, a charge bar and a heat bar. **PACK OVERLOAD** shows when the [Backpack](Backpack.md) is heavier than you can carry.

## Misuse and hazards

Misuse is what wears the suit. See [Hazards](Hazards.md).

- Dashing into a wall wears the leggings.
- Charging from a line over the battery's case band wears the battery.
