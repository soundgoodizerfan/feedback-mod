# Exosuit

A powered suit built from ordinary modular [armor](Armor.md), or from purpose-built [Exosuit frames](#exosuit-frames), with fittings added at the [Engineering Table](Engineering_Table.md). A [Battery](Battery.md) in the chestplate runs five abilities (strength, jump and dash, plating, night sight and thermal view), and upgrade modules fitted to the pieces add more.

## Building the suit

Make the pieces as described on [Armor](Armor.md), then add parts on the [Fit tab](Engineering_Table.md#fit-tab) of the Engineering Table: the piece in the item slot, the part in an attachment slot (shape each at the bench for its stock first). The fittings:

| Fitting | Made from | Goes on | What it does |
| --- | --- | --- | --- |
| **Servo** | a finished motor ([Dynamotor](Dynamotor.md)) held whole | any piece | Drives the abilities. |
| **Gauge** | a lens | any piece | Without any gauge the suit reports in words; with one it reports in figures, finer with clearer glass. The full step needs hard clear glass; a soft glass scratches and loses some of it. It takes lens or gem stock. |
| **Sensor head** | fiber, 2 cells | helmet | Night sight and thermal view. Its reach follows the lead's electrical conductivity: a better conductor reaches further per cell. It takes fiber, wire or fine wire. |
| **Battery bay** | plates, 2 cells | chestplate | Holds the battery the whole suit runs on, and its plate adds a little armor. |
| **Suit Module** | a finished module built from casing, wiring and attachments | any piece | One upgrade for that piece; see [Upgrade modules](#upgrade-modules). |

A servo's drive and waste come from its motor's rated amps: a motor rated higher drives harder, and a motor short of its full rating wastes more of the power as heat.

## Exosuit frames

Four modular types, **Exo Helm**, **Exo Chest**, **Exo Legs** and **Exo Boots**, are powered frames drawn on the [Blueprint Table](Blueprint_Table.md) like armor and offered only while you hold Robotics Treatise I ([Treatise](Treatise.md)). The drawing takes a **frame** (a Helm, Chest, Legs or Boots Frame, shaped from plate stock) and an **underlayer** lining, which starts as carbon fiber; a frame alone makes no item. The fittings in the table above go on at the Fit tab of the Engineering Table. An unpowered frame works but is heavy and slow; servos and a battery remove that. Pieces mix freely. The piece takes its name from its frame variant, such as Sleek Exo Helm, or from a set name (see [Set names](#set-names)).

| Slot | Frame variants | Sealed variants |
| --- | --- | --- |
| Helm | Sleek, Visored, Angular, Skullcap, Fishbowl, Titan | Visored, Fishbowl |
| Chest | Reactor, Plated, Angular, Harness, Hardshell, Titan | Hardshell |
| Legs | Sleek, Plated, Angular, Strut, Stomper, Titan | none |
| Boots | Sleek, Plated, Angular, Sealed Boot, Talon, Titan | Sealed Boot |

Plated and Angular variants have a higher armor ceiling. Titan is the heaviest and best armored frame, with the highest armor ceiling of all and no seal; unpowered it is very slow, and servos and a battery are what move it. The Titan frame looks like Fallout-style power armor: a helm with a V brow, goggle lenses, a round respirator, filters, side discs, a lamp and an antenna; a flat chest slab with big round pauldrons, twin tanks on the back and a breathing hose on each side running from the back of the helm over the shoulder to the top of a tank (the trim color with a Trim Plate, otherwise the underlayer color); padding at the elbows and waist. Sleek and Angular helms carry the **Hidden Eyes** trait: an enderman does not take your stare as one. Open frames such as Skullcap, Harness and Strut are light with less protection. Fishbowl has the best seal and no deflection.

### Set names

A piece that holds a matching upgrade module (see [Upgrade modules](#upgrade-modules)) takes its set's name in place of its variant name; a reactor chest with a Module Thruster reads **Stark Chest**. Without the module the piece keeps its variant name. The name changes nothing else. The Gapnaut's set has no legs name: legs keep their variant name.

| Set | Helm | Chest | Legs | Boots | Module |
| --- | --- | --- | --- | --- | --- |
| Stark | Sleek | Reactor | Sleek | Sleek | Module Thruster |
| Marine | Visored | Plated | Plated | Plated | Module Plating |
| Mecha | Angular | Angular | Angular | Angular | Module Actuator |
| Gapnaut's | Fishbowl | Hardshell | none | Sealed Boot | Module Filter |
| Brotherhood | Titan | Titan | Titan | Titan | Module Actuator |

### Frame traits

- **Reactor** chest: the battery bay also seats a Nether Star, see [The battery](#the-battery).
- The **Reactor** chest's glowing core is glass tinted by the material of the part in the battery bay; without a battery bay it is plain pale glass.
- **Stomper** legs and **Sabatons** carry **Trample**: a landing from 3 or more blocks slams every creature within 1.5 blocks, throws a shockwave and halves the fall damage you take. Worn together they land one slam.
- **Strut** legs carry **Stride**: you walk 10% faster and step up 0.4 blocks higher while they are worn.
- **Talon** boots carry **Talons**: the grip of hobnails on ice, with audible claws. Sneaking against a wall in the air holds you there and stops the fall; pushing forward then climbs at about 2.4 blocks a second. A powered suit pays for the hold from its battery; with the suit off or unpowered, holding on wears the claws by 1 point a second.

### Helm pane

All four helms take an optional **Pane** of glass (a glass pane, a glass block, a lens or a gem). The pane sets how the window's share of the face holds a hit: a tough glass holds, a weak glass is the thin place in the helm. With no pane the window does nothing.

The window's size comes from the frame. Sleek and Angular helms have a small window, Skullcap a smaller one, Fishbowl a large one. The Visored Frame has a **Window** setting from 10 to 90% of the face, shown in the Shape tab under Visored Frame; the worn glass pane grows and shrinks with it, and a wider window is lighter.

### Sealing

A sealed variant has a **Seal** figure on the Blueprint Table. You are **sealed** while both your head and your chest piece are sealed frames. A sealed wearer takes a twentieth of any gas or fume dose, cannot be choked by a smoke cloud, and under water breathes from an air cylinder fitted to the suit.

A sealed suit sheds its waste heat more slowly, by the mean seal of the four pieces. A heat plate (Module Thermal) and a coolant loop (see [Weight and heat](#weight-and-heat)) offset it.

### Respirator parts on a frame

A helm or chest frame can carry a **filter cartridge** or an **air cylinder**, the parts of a [Respirator](Respirator.md). The suit then gives the respirator's behavior, thin air and fume cut included, without a Face curio.

### Worn look

The dark cubes of the suit take the underlayer's color. Exo chests and their undersuit sleeves end at the wrist and leave the hand bare for a [glove](Accessories.md#glove). A worn [bracer](Accessories.md#bracer) with its Curios visibility on hides the chest's vambraces so the bracer shows. Glass parts (the visor, the dome, the eyes) are see-through, in the Blueprint Table preview as well. The helm's glass takes the color of the fitted pane's material (glass is pale blue); with no pane it is pale blue.

An optional **accent** on any of the four frames is a [Trim Plate](Trim_Plate.md). Each pattern has a powered-frame reading. On the Sleek helm the trim is a faceplate with a different design per pattern, and on the Titan frame it is a paint job on the pauldrons, vambraces, thighs and helm crown, and a badge on the breastplate.

The Plated frames are drawn as a grey vented helmet with a wide visor and a mouth grille, a bulging chest plate, round shoulder pads, bare arms, a belt, trousers in the plate color with big round knee pads in the accent color, and tall boots with two strap plates on the shin. The arms are not armored; the suit's color shows through there.

## The battery

Open the **Suit diagnostic** screen (key `J`) and use **Fit battery** or **Take battery** to seat or remove a [Battery](Battery.md) from your inventory. The diagnostic shows each piece, the charge, the draw, the suit's mass, each servo's drive and loss, and the condition. Without a battery, or with it flat, the suit is dead weight and the plate is plain armor.

The Reactor chest's bay can also seat a **Nether Star**: the screen's Fit button puts one in, and Take returns the battery first, then the star. A seated star burns whenever the suit is worn: it trickles charge into the bay battery and heats the suit, with no off switch. After about ten hours of wear it is spent and the bay is empty. A heat plate or a coolant loop carries the heat off; a sealed suit sheds it more slowly.

Charge the battery by taking the suit's battery out and seating it in a [Charger](Charger.md), or by standing in a [Charging Gantry](Charger.md#charging-gantry) with the suit on.

## Controls

- `V` (hold): the ability wheel, a ring of the five built-in segments plus one for each ability a fitted module gives. Release over a segment to switch that ability on or off, or to fire it if it is a pulse.
- `B` (hold): dash thrust.
- `G` (hold): jet thrust, once Thrust is switched on.
- `J`: the Suit diagnostic screen.

## Abilities

| Ability | Needs | What it does |
| --- | --- | --- |
| **Strength** | servo in the chestplate | Cancels the suit's weight slowdown, raises what a [Backpack](Backpack.md) can carry before it slows you, adds attack damage and block-breaking speed. |
| **Jump / dash** | servo in the leggings or boots | A higher jump and softer landings. Holding dash thrusts you along, mostly sideways, with a short hop off the ground. Thin air (the End) gives less thrust. Draws heavy charge. |
| **Plating** | servo in the chestplate | Raises armor and toughness while on. Each hit it absorbs costs charge. |
| **Night sight** | sensor head | Night vision with a phosphor look. |
| **Thermal** | sensor head | A false-color view of true temperatures. |
| **Thermal mask** | Module Thermal with a controller | A switch you leave on: other wearers' thermal view does not show you. Draws charge all the while. |
| **Thrust** | Module Thruster | Switch it on, then hold `G` to lift on burning fuel from the pack. Thin air (the End) gives less lift. |
| **Burst** | Module Thruster | A pulse: a single burst of thrust along the direction you look. |
| **Ram** | Module Actuator | A pulse: a shockwave that knocks back and hurts everything near. |
| **Scan** | Module Optic with a controller | A pulse: every living thing in a wide ring glows for a while. |
| **EMP** | Module Coil with a cell | A pulse: nearby creatures are slowed, weakened and blinded. A charged [Jar Baton](Jar_Baton.md) in your pack makes it stronger. |
| **Electromagnet** | Module Coil | A switch: pulls loose magnetic items to you while on. |
| **Stride** | Module Actuator | A switch: a short stroke walks faster, a long stroke steps up higher, while on. |
| **Optic** | Module Optic | A switch: a short focal length gives longer reach for blocks and attacks, a long one extends the thermal view, while on. |
| **Dose** | Module Dispenser | A pulse: drinks the first potion bottle in your pack for you. |
| **Vent** | Module Thermal with a motor | A pulse: vents most of the suit's heat at once, which can end a heat cut-out. |

A stronger servo gives a larger effect and draws harder for it. A Module Optic's lens is a stock slot of its own that you choose ([Composed Parts](Composed_Parts.md)).

A segment whose fitting is missing shows hatched and does nothing. A pulse fires once when you release over it, then needs cooling before it fires again. A switch module works only while its segment is on.

### Thermal view

Floor items, hot blocks and machines show at their real [Tu](Units.md), mobs by a body-heat class (warm-blooded, cold-blooded and so on), and lava. Walls block it. The reticle names the temperature of what is nearest the crosshair: a word, or a figure if the suit has a gauge. More fiber in the sensor head reaches farther.

## Upgrade modules

Each of the four pieces takes one **Suit Module**, a finished item built from a casing, wiring, attachments and support parts, shaped at a bench and assembled at the [Engineering Table](Engineering_Table.md) like any other complex item. A module has at most six parts: the casing, the wiring and four others. Modules need a treatise; see [Learning a module](#learning-a-module).

- **Module Casing**: plate, 2 cells. Its material sets the module's weight.
- **Module Wiring**: wire, 1, 2 or 4 cells. The conductor sets how much of what the module draws is wasted as heat, and how many attachments it can feed. Heavier wiring feeds more attachments, up to four, and wastes less.
- **Attachments**: one to four, each is a part of one of ten kinds (Module Optic, Module Filter, Module Thermal, Module Plating, Module Actuator, Module Spring, Module Tread, Module Thruster, Module Coil, Module Dispenser), cut from an ingot, plate or rod and tuned by one setting (focal length, bed depth, thickness, stroke, span, bore, core length or dose). The material sets how strongly the upgrade works. Heat upgrades follow the material's thermal conductivity, sturdy ones its hardness and strength, optic ones its reflectivity, thruster ones its melting point, coils whether it is magnetic and dispensers its corrosion resistance.
- **Support parts**: some upgrades need a **controller** (a circuit), a **power cell** (a [Battery](Battery.md)) or a **motor** (a [Dynamotor](Dynamotor.md)) set beside the attachments, as the table below lists. A better circuit, a higher-capacity battery or a motor rated for more current makes the upgrade stronger. An upgrade whose support part is missing does not work.

A module fits any armor piece. To fit it, put the armor piece in the item slot of the Engineering Table's Fit tab and the module in an attachment slot; it goes into the piece's upgrade place, one per piece. Taking the piece apart on the Repair tab gives the module back whole. The Suit diagnostic screen (`J`) shows the upgrade each piece carries.

A Module Actuator has a **Bore** (in mm, up to 40) that you set on the drawing and cut with a drill. It wants a bore of about 16 mm: the closer the cut is to that size, the stronger the upgrade; far off, it works at about half strength. A part left uncut still works.

Upgrades work whenever the suit is powered. Some upgrades draw charge as they act, as noted. Wheel segments appear only when a fitted part can act: a Module Optic (Optic, and Scan with a controller), Module Actuator (Stride and Ram), Module Thermal (Vent with a motor, Thermal mask with a controller), Module Thruster (Thrust and Burst), Module Coil (Electromagnet, and EMP with a cell) and Module Dispenser (Dose) each give theirs (see [Abilities](#abilities)). Their effects work only through the wheel. Springs, treads, filter breath, heat plates and armored inserts work without charge.

| Attachment | Needs | What it does |
| --- | --- | --- |
| Module Optic | controller for the Scan pulse | One tuned part: a focal length of 20 cm or less gives longer reach for blocks and attacks, a longer one extends the thermal view, while switched on. Glass clarity sets the power; reflective glass clears blindness and darkness. With a live controller held, Scan is a pulse that makes nearby living things glow. |
| Module Filter | none | A cartridge with a porous media slot (charcoal or brick) and a bed depth. A thin bed (3 cm or less) lengthens breath; a deep bed clears poison, nausea and hunger, only while the suit is powered. |
| Module Thermal | none; motor for Vent; controller for Thermal mask | A heat exchanger plate, tuned by thickness. A thin plate (3 mm or less) sheds the suit's heat faster, and sheds more again while a coolant is carried (see below); a thick one cuts fire damage and, while the suit is powered, keeps frost off. The better the metal conducts heat, the harder it works. Held motor: Vent is a pulse that vents most of the suit's heat at once. Held controller: Thermal mask is a switch that hides the wearer from other wearers' thermal view, at a steady draw. |
| Module Plating | none | An armored insert, tuned by thickness. A thin plate (3 mm or less) cuts projectile damage; a thick one cuts blast damage, resists knockback and lets a [Backpack](Backpack.md) carry more before it slows you. A harder, tougher metal works better. |
| Module Actuator | motor | Stroke and bore are tuned. A short stroke (8 cm or less) speeds walking while switched on and draws charge while you move; a long one lifts you over steps. Ram is a pulse: a shockwave that knocks back and hurts everything near. |
| Module Spring | none | Stroke is tuned; the stock must have yield strength. A short stroke kicks the jump higher; a long one adds safe fall and a landing rebound that hurts nearby mobs after a fall of 3 or more blocks. |
| Module Tread | none | Span is tuned. Narrow grips soft ground and webs; wide swims better. |
| Module Thruster | none | A nozzle tuned by bore (8 to 40 mm). It burns fuel drawn from the first fluid container in your pack whose fluid burns, such as a bucket of fuel; the hotter the flame, the harder it pushes. A wide bore pushes harder and burns faster; a nozzle metal with a higher melting point works better. It needs air or a fuel that carries its own oxygen, and with no fuel in the pack nothing fires. Thrust lifts you while `G` is held; Burst is a pulse: a single lump of fuel fired along your look. |
| Module Coil | cell for EMP | An electromagnet tuned by core length. Electromagnet is a switch that pulls only magnetic loose items (iron, steel and the like) to you; an iron-like core carries the field best. A long core (over 8 cm) reaches farther, a short one pulls harder. With a power cell held, EMP is a pulse that slows, weakens and blinds nearby creatures. A charged [Jar Baton](Jar_Baton.md) carried in the pack is emptied into the pulse, which then hits harder, reaches farther and lasts longer; the baton is left empty. |
| Module Dispenser | none | A dosing pump tuned by dose (50 to 500 mB). Dose is a pulse that drinks the first potion bottle in your pack for you and returns the empty bottle; a larger dose lasts longer. A metal that resists corrosion works better. It draws a little charge. |

### Reading a drawing

A module drawing on the [Blueprint Table](Blueprint_Table.md) lists:

- **Wiring feeds N of 4**: how many attachments the wiring can carry current to. Heavier wiring (more turns, a better conductor) feeds more.
- **One line per attachment**, with its strength in percent and its headline: lens reach (blocks), spring fall cut, actuator speed, tread ground grip, filter breath, heat plate fire cut, thruster push, plate blast cut, magnet pull radius or dispenser dose (mB). Hover it for the attachment's trade-off (a short lens against sight with a long one, a stiff spring's jump, a wide tread's water speed, the plate's shot cut and knockback resistance) and, where it draws charge, its cost in Eu.
- **Draws up to N Eu/t, N Mu**: the charge the working attachments draw, added up, and the module's whole mass.
- **Wheel**: the [abilities](#abilities) the held circuit, motor and cell add to the suit's wheel.

A drawing with a motor, controller or cell predicts power as if a middling one were fitted.

### Learning a module

A module is drawn at the [Blueprint Table](Blueprint_Table.md), and assembled at the Engineering Table, only while you hold Robotics Treatise I: Suit Modules ([Treatise](Treatise.md)). A blueprint is optional at assembly; it judges the fit against the drawing, and a [Blueprint Book](Blueprint_Table.md#blueprint-book) in the blueprint slot offers every sheet inside it.

Blueprints come from:

- Rare finds in chests.
- Drawing it yourself at the Blueprint Table and printing it.
- Measuring: take a module apart on the Treatise tab of the Engineering Table with blank paper in the blank slot, and the paper becomes a blueprint of that design.

A module's casing, plating and wiring take [attunements](Enchanting_Table.md#on-a-suit-module) like armor.

### The circuit in a module

A module's controller is a [circuit](Basic_Electronic_Circuit.md), read at the warmth it has.

- **Gain** widens the Scan pulse's reach and the thermal view's range; the more gain, the less each point adds.
- **Noise** makes a scan miss some creatures and smears the distance a shared scan reports. A quiet circuit misses few.
- **Heater.** A circuit with a [tube](Vacuum_Tube.md) draws its heater's current from the suit's battery every moment the suit is powered, which is how the suit keeps it warm. An unpowered suit stops the scan and the heater together; a cold tube gives no gain.
- Without a circuit the thermal view works at its base range and there is no Scan.

### Sharing a scan

Use an [Endernet Upgrade](Endernet_Upgrade.md) in the air while wearing the suit to bond the suit to its [Data Port](Data_Port.md). Each scan posts what it found to the port at the other end, which offers it to a [Controller](Controller.md) as sense channels: **creatures**, **hostile**, **nearest** (blocks) and **reach** (blocks). Each reading spends [Liquid Teleportant](Liquid_Teleportant.md) and bandwidth from the port, more for a greater distance, and works in one dimension only. A reading goes stale after a short while without a new scan. A robot leashed to the same port takes precedence.

## Weight and heat

The suit's mass slows you like heavy armor; strength cancels the slowdown.

The servos waste a share of what they draw as heat, and the suit warms. It sheds heat to the air, faster in water, rain and cold biomes, slower in the Nether. Above **110 Tu** the servos cut out until the suit falls under **80 Tu**; see [Heat](Heat.md).

A thin Module Thermal plate also runs a **coolant**: the first fluid container in your pack holding a cool fluid that has a specific heat (water, glycol, brine and the like) makes the suit shed heat faster, the more so the higher the fluid's specific heat. The fluid drains slowly, in proportion to the heat it carries off. Lava and molten metal do not work as coolant.

## HUD

The suit's diagnostic screen slides its parts in the first time it opens in a session; any click skips that. Every other opening shows everything at once.

A card at the bottom left shows five lamps (ST, JP, PL, NV, TH) for the abilities, one more lamp for each fitted module ability, a charge bar and a heat bar. **PACK OVERLOAD** shows when the [Backpack](Backpack.md) is heavier than you can carry.

## Misuse and hazards

Misuse is what wears the suit. See [Hazards](Hazards.md).

- Holding the dash while the servos are cut out from heat wears the chestplate.
- Dashing into a wall wears the leggings.
- Charging from a line over the battery's case band wears the battery.
