# Accessories and Jewelry

Modular pieces worn in [Curios](Mod_Curios.md) slots: belts, bracers, cloaks, cowls, overgarments, quivers, instruments, jewelry and ornaments. What a piece looks like, and for many of them what it does, comes from its parts, shapes and materials. The [glove](#glove) is covered here too.

## Slots

| Slot | Count | Takes |
| --- | --- | --- |
| Head | 1 | [circlet](#circlet), [head ornament](#head-ornament) |
| Face | 1 | [spectacles](#spectacles), [mask](#mask), [Respirator](Respirator.md) |
| Necklace | 1 | [scarf](#scarf), [pendant](#pendant), [amulet](#amulet) |
| Cowl | 1 | [cowl](#cowl) |
| Overgarment | 1 | [overgarment](#overgarment) |
| Body | 1 | [cloak](#cloak) |
| Back | 1 | [back plate](#back-plate), [quiver](#quiver), [back ornament](#back-ornament), [Backpack](Backpack.md) |
| Belt | 1 | [waist belt](#waist-belt) |
| Bracer | 1 | [bracer](#bracer) |
| Bracelet | 2 | [bangle](#bangle), [bead strand](#bead-strand), [instrument](#instrument) |
| Hands | 1 | [glove](#glove), [Exo Gloves](Exosuit.md#exo-gloves) |
| Ring | 2 | [ring](#ring) |
| Charm | 2 | [charm](#charm), [instrument](#instrument), [XP Container](Experience.md#containers) |
| Spellbook | 1 | [Spellbook](Spellbook.md) |

## Making a piece

Each piece is put together like a [modular tool](Tools_and_Weapons.md#putting-one-together). Shape its shaped parts at the [bench for their stock](Tools_and_Weapons.md#making-the-parts), then lay them with the other parts in a crafting grid. A [Blueprint Table](Blueprint_Table.md) drawing sets shapes and measures. [What a Part Slot Takes](What_a_Part_Slot_Takes.md) explains the stock names below.

Most pieces take an optional **accent**, a [Trim Plate](Trim_Plate.md) in the color of its stock. Its shape draws a pattern as light and shade on the trim pieces: bands on cuffs, belts and cloak hems; on an overgarment it is the livery. Rings take none. Circlet, glove, mask and spectacles trims are too small for a pattern and show the color only. A trim cut from a gem keeps its stone and adds mana capacity and flow.

## Using a piece

Put it in its slot. It is drawn on your body, tinted by the materials of its parts. In a pair of slots, the piece in the first one is drawn on the left. A circlet, head ornament, mask or spectacles worn with a helmet is drawn outside it. A circlet or head ornament rises with a tall helmet crown. Under a worn [cowl](#cowl), only horns, antlers, ears and feathers show. A cloak stands off a worn [Backpack](Backpack.md).

For the figures below, a better material gives more, and each effect has a cap. A piece loses wear when what it gives is used, such as a parry, a roll, a fall or a burn. At its last point it gives nothing. See [mending](Tools_and_Weapons.md#when-it-breaks-mending-and-swapping-parts).

## Waist belt

A belt that changes your [roll](Combat.md).

```recipe
feedback:waist_belt
```

- **Waist band** (hide, mat or cord): Plain Band, Wide Band, Double Band or Knotted Sash. Measures: **width** (3 to 15 cm) and, on the Knotted Sash only, **tail** (0 to 40 cm).
- **Belt buckle** (ingot, plate, gem or board): Frame Buckle, Plate Buckle, Ring Buckle or Toggle. A Knotted Sash needs none: on the Blueprint Table a belt with no buckle is drawn as a Knotted Sash, and the band shape you picked returns when a buckle is added.

| Effect | Maximum | What raises it |
| --- | --- | --- |
| Longer roll | +20% | a light buckle, a narrow band |
| Shorter roll recovery | 4 ticks | a tough band, a wide band, a long tail |
| Longer roll invulnerability | 1 tick | a light, hard buckle |

A long tail slows sneaking, by up to 20%. A Wide Band shortens recovery further. A Double Band adds to both distance and recovery. A Knotted Sash rolls farther and recovers less quickly; without a buckle it adds no invulnerability, and its own weight counts in place of the buckle's.

The band is drawn round your waist, and width raises it. The Knotted Sash's tail hangs as the ends of a sash and lengthens with the tail measure. The buckle is drawn in the shape of its variant.

## Bracer

A shell on the forearm for [parrying](Combat.md#parry).

```recipe
feedback:bracer
```

- **Bracer shell** (ingot, plate, sheet, hide or board): Cuff, Vambrace, Splinted or Deflector. Measures: **length** (8 to 28 cm) and **flare** (0 to 4 cm).
- **Strap** (hide or cord).

A harder shell **widens your parry window** (up to +2 ticks). A tougher or harder shell takes a share of each blow off your weapon's joint (up to half), so the weapon parries heavier hits before it takes extra wear.

| Shell | What differs |
| --- | --- |
| Cuff | the widest parry window; no armor |
| Vambrace | half the window; the most armor; the vambrace guard below |
| Splinted | a narrower window than the cuff; the most taken off the joint; a little armor |
| Deflector | no parry window against blows and no armor; a little taken off the joint; [turns spells](#deflector-shell) |

A longer shell takes more off the joint and gives more armor, and slows your swing by up to 5%. A wider flare takes more off the joint and lengthens your roll recovery.

**Vambrace guard:** with your main hand empty, or against a melee blow of 4 damage or less, you take 40% less damage and half the shove. A disarming shot cannot pull away what you hold.

The shell is drawn on the forearm: a Cuff as a plain cuff, a Vambrace as a guard with a flared mouth, a Splinted as a cuff with splints. Length stretches it and flare widens the Cuff, the Splinted shell and the mouth of the Vambrace. The strap shows at the cuff edges and the accent as trim.

### Deflector shell

A deflector shell in any material is worn as a rune-etched vambrace and grants a spell-turning parry. Press **G** (parry) with **nothing in your hand that parries**. A window opens in a 160° cone for 8 ticks (plus up to 2 from a worn bracer's window), followed by 24 ticks of recovery.

How well a spell is turned depends on the shell's material. A spell of one side of an element is turned by the material's [attunement capacity](Materials.md#attunement-capacity) on the opposite side; a mirror spell is turned by the written side's capacity. A material [null](Materials.md#null-materials) to the element turns both sides as if it held the maximum. A spell is turned only if it lands inside its share of the window: the higher the capacity, the longer into the window it still turns. Magic with no element tag counts as Thelema, turned by Moros capacity. Fire, frost and lightning of the plain world are not turned.

- **A solid spell projectile** is sent back at its caster.
- **A beam, aura or curse** is negated.
- **A creature caster** is staggered.

A turned spell wears the bracer by 1 point plus **3 for every point of damage** turned. A spell that cannot be turned wears it more. At its last point it stays in the slot and stops turning spells. Spells from other mods that count as magic are turned the same way.

The three [relic bracers](Special_Loot.md#relic-bracers) are bracers with a relic shell.

## Back plate

A slab on the back that adds **carried mass** (up to 40 Mu). A heavier body staggers for a shorter time.

```recipe
feedback:back_plate
```

- **Back slab** (ingot, plate or board): Round Slab, Kite Slab, Segmented Slab or Spine Guard. Measures: **thickness** (2 to 30 mm) and **span** (20 to 45 cm).
- **Harness** (hide or cord).
- **Accent** (optional; cord, hide, nugget, ingot or gem).

Each slab shape has its own drawing. Span widens the slab and thickness stands it further off the back. The harness shows as straps over the shoulders and down the chest and back. The accent is a trim along the slab's outline.

Denser, thicker and wider slabs carry more. The Segmented Slab is heavier than the Round Slab; the Kite Slab and Spine Guard are lighter. A wide span drags in water and costs swimming speed (**Water drag**, up to 25%). A back plate wears when a creature strikes you.

## Cloak

Cloth hung from the shoulders, over any armor. It cuts **fire and freezing damage** and softens falls, and it slows your walk.

```recipe
feedback:cloak
```

- **Cloak cloth** (hide, mat or cord): Cape, Full Cloak, Half Cape, Split Cape or Ragged Cape. Measures: **length** (40 to 130 cm) and **flare** (30 to 120 cm).
- **Clasp** (ingot, nugget, gem, board or cord).
- **Lining** (optional; loose fill, cord, mat or hide).
- **Accent** (optional; cord, hide, nugget, ingot or gem).
- **Hood** (optional; fabric, skin, mat or cord stock sewn on).

Each cloth shape has its own drawing, and length and flare stretch it. The clasp shows as two studs joined by a chain on the chest. The lining tints the inside face against your back. The accent is a band along the hem that follows the length and flare. A hood makes the cloak a little warmer and mobs see you a little less (0.9 as visible); it stays folded and hidden while a cowl is worn. The drape swings backward when you move and leans when you crouch. It stands out far enough to clear a worn chestplate.

| Effect | Maximum | What raises it |
| --- | --- | --- |
| Less fire and freezing damage | 40% | cloth and lining that conduct heat poorly, length, a fuller cut |
| Less fall damage | 20% | a wide flare, a long cloth |
| Slower walk | 10% | length, weight |

Cloth that takes up water is heavy when wet: in water or rain it slows you by up to 8% more (**Wet weight**). Hide and waxed cloth shed rain. Cloth that burns wears the cloak and keeps you alight longer while you are on fire (**Flame risk**).

The Full Cloak covers the most and the Half Cape the least, with the Split Cape and Ragged Cape between a Half Cape and a Cape.

All worn pieces together cut at most half of fire and freezing damage.

## Cowl

A cloth hood worn in the cowl slot over any helmet, analog or exo. It keeps heat and cold off. A cowl hides head ornaments and circlets.

```recipe
feedback:cowl
```

- **Cowl cloth** (fabric, skin, mat or cord): Hood or Cowl. The Cowl adds a drape over the shoulders and is warmer and heavier. Measure: **neck** (4 to 20 cm).
- **Clasp** (ingot, nugget, gem, board or cord).
- **Lining** (optional; loose fill, cord, mat or hide).
- **Accent** (optional; a [Trim Plate](Trim_Plate.md)). It shows as a band along the brow.

The neck measure sets a band: a **collar** up to 8 cm has no trait, a **hood** up to 14 cm makes mobs judge you 0.9 as visible, and a **cowl** over 14 cm makes them judge you 0.75 as visible and costs 3% walking speed. The trait counts once however many pieces carry it. A better insulating cloth and a lining keep more heat and cold off.

While a cowl is worn, a [cloak's](#cloak) hood stays folded and is not shown.

## Overgarment

A tabard or surcoat worn in the overgarment slot over any chest piece and under a cloak. It keeps a little heat in.

```recipe
feedback:overgarment
```

- **Overgarment cloth** (fabric, skin, mat or cord): Tabard or Surcoat. The Tabard is front and back panels with open sides and is the lightest. The Surcoat is a long closed belted tunic, warmer and heavier. Measure: **length** (40 to 110 cm).
- **Belt** (leather, cord, fabric, ingot or nugget).
- **Lining** (optional; loose fill, cord, mat or hide).
- **Accent** (optional; a [Trim Plate](Trim_Plate.md)). It is the livery: an emblem on the chest and on the hem, in the plate's pattern.

A longer garment keeps more heat in and slows your walk a little. Cloth that takes up water is heavier when wet, and cloth that burns keeps you alight longer.

## Scarf

A scarf worn at the neck. It cuts a little fire and freezing damage and some of the poison from [fumes](Hazards.md#fume-clouds).

```recipe
feedback:scarf
```

- **Scarf cloth** (hide, mat or cord): Wrapped Scarf, Long Scarf, Neckerchief, Fringed Scarf or Draped Scarf. Measures: **length** (40 to 240 cm) and **weave** (1 to 10).

A longer scarf of a poor heat conductor keeps more heat and cold off. A closer weave cuts more of a fume, up to 30%. A weave above 3 costs breath and slows your walk, by up to 4%.

The scarf is drawn at the neck, and length lengthens the Neckerchief and the tails of the other shapes. The Draped Scarf wraps the neck and covers your right shoulder and the top of your arm, and length lengthens how far it hangs, also on the arm cap.

The fume cut does not add to a [Respirator](Respirator.md) with a working filter: the filter's cut applies alone.

## Mask

A mask for the face. It cuts a little fire and freezing damage and gives no air. An [attunement](Enchanting_Table.md#on-a-pendant-circlet-or-mask) on its shell acts on you at half its level.

```recipe
feedback:mask
```

- **Mask shell** (board, sheet or hide): Half Mask, Full Mask, Beaked Mask, Horned Mask, Blank Face or Bandana. Measure: **coverage** (40 to 100%).
- **Tie** (hide or cord).
- **Paint** (optional; lump or loose fill).

The **Bandana** is cloth tied over the nose and mouth, below the eyes. Its shell takes only soft, fibrous stock: cloth, wool, carpets and other mats, leather, hide, and string or other fiber cord.

Every shape is drawn taller with more coverage; on the Bandana the cloth hangs lower. More coverage and a poorer heat conductor keep more off. More coverage also slows your walk, by up to 3%.

Coverage turns away part of the harmful effects of a thrown or lingering potion that reaches your face, up to 80% on a full-coverage shell (**Splash guard**). Each splash wears the mask.

## Spectacles

Lenses that extend your block interaction range while worn, by 2.5 blocks for each point of magnification above 1.

```recipe
feedback:spectacles
```

- **Spectacle frame** (ingot, cord or board): Pair, Monocle, Pince-nez or Visor Band.
- **Lens** (a [lens](Optics.md) or gem). Measures: **focal length** (10 to 60 cm) and **tint** (0 to 10).

A longer focal length and a material that bends light more strongly magnify more. The Monocle and Visor Band magnify a little less.

A darker tint makes the worn lens less see-through. A tint dims your view in first person, and **shortens blindness and darkness**, by up to 80% at the darkest.

## Quiver

A case for arrows and cartridges, worn on the back.

```recipe
feedback:quiver
```

- **Quiver case** (hide, board or sheet): Back Tube, Hip Bag or Bolt Box. Measure: **capacity** (2 to 9).
- **Strap** (hide or cord).
- **Accent** (optional; cord, hide, nugget, ingot or gem).

The Back Tube is a sloped case on a chest sling, the Hip Bag a pouch with a flap on a waist belt, and the Bolt Box a box low on the back on shoulder straps. Capacity grows the case. The accent shows as bands or an outline trim. No arrows show in the case.

Hold the quiver and right-click to open it. It has up to 9 slots, set by the capacity; a Hip Bag holds fewer and a Bolt Box more. A bow or crossbow draws arrows from the worn quiver first. A bigger case slows your walk, by up to 4%. A small case draws bows and crossbows quicker, by a share of the draw time (**Quick draw**).

## Instrument

A small dial worn on the wrist or hung as a charm. Its reading shows in the top left of the screen while worn.

```recipe
feedback:instrument
```

- **Instrument case** (ingot, plate or gem): Round Case, Square Case or Hanging Case.
- **Instrument dial** (ingot or plate): sets what is read.
- **Band** (hide or cord).

| Dial | Reads | Step with a soft dial |
| --- | --- | --- |
| Clock Movement | time of day | about an hour |
| Compass Needle | your heading in degrees (0 is north, clockwise) | about 45° |
| Pressure Capsule | your height, and fair, rain or storm | about 16 blocks of height |

A harder dial metal reads in finer steps. Several worn instruments each show a line.

Worn on the wrist, the case sits on the outside of the wrist on its strap, as a round, square or hanging case, with a clock, compass or pressure dial on its face.

## Pendant

A stone in a setting, worn at the neck for its look. An [attunement](Enchanting_Table.md#on-a-pendant-circlet-or-mask) on its stone acts on you at half its level.

```recipe
feedback:pendant
```

- **Pendant setting** (ingot, nugget or board): Drop, Medallion, Torc or Cage.
- **Chain** (cord or hide), with a chain length.
- **Stone** (gem, lump or nugget), with a stone size.
- **Locket** (optional; gem, lump, nugget or cord): one small keepsake. Its material adds its own attunements.

With a locket, a long chain widens the reach of area effects you carry (lure, scare, taunt and [jewel casts](#ring-and-bangle-casts)) by up to 50% (**Area reach**). A chain in the shortest tenth of its range (20 cm up to about 27 cm) makes a **choker**: area effects you carry act from your head instead of your feet (**Head height**).

The pendant hangs on your chest. Chain length lets it down and stone size grows the stone. The Torc is drawn larger than the other settings.

## Amulet

A stone in a setting, worn at the neck. An [attunement](Enchanting_Table.md#on-an-amulet) on its stone grants a held cast, listed under [Amulet casts](#amulet-casts). It shares the necklace slot with the pendant and scarf.

```recipe
feedback:amulet
```

- **Amulet setting** (ingot, nugget or board): Drop, Medallion, Torc or Cage.
- **Chain** (cord or hide), with a chain length.
- **Stone** (gem), with a stone size.
- **Accent** (optional; cord, hide, nugget or ingot): a [Trim Plate](Trim_Plate.md) in its own material.

## Amulet casts

The stone's attunement grants the same aimed cast as a ring's, at the creature or block you look at; the effects are in the Ring column of [Ring and bangle casts](#ring-and-bangle-casts). The cast goes in a cast slot and is held on its key. Cost, wear, cooldown and charges follow the [ring and bangle rules](Enchanting_Table.md#on-a-ring-or-bangle). Most effects **charge**; some **channel**.

- **Charge**: hold the key to gather, up to about 2 seconds. Each moment held adds up to 2 levels to the cast, and releasing fires it at the level reached. An early release fires at the charge so far. The experience is paid on release, scaled by the level reached. A blow taken while charging breaks the charge and pays nothing.
- **Channel**: while the key is held, the aimed cast repeats every half second. Each pulse costs a quarter of a cast's experience, so 2 seconds held cost one ring cast. It ends on release, when experience runs out or when nothing is aimed at. The cooldown starts when it ends, and the amulet wears one cast's worth for every 4 pulses. [Bead strand](#bead-strand) riders run on each pulse.

Channeled effects, on both sides: Heat, Rile, Gleam, Sponge, Charge, Impulse, Mend, Hunger, Fury, every Ward and every Dowse. One side only: Water Jet (Tide), Bloom and Yank (Scatter) (the side named). Every other effect charges. A gathering ring forms at your chest, in the color of the effect's element, and grows with the charge.

## Circlet

A band round the head, worn for its look, with or without a helmet. An [attunement](Enchanting_Table.md#on-a-pendant-circlet-or-mask) on its stone acts on you at half its level.

```recipe
feedback:circlet
```

- **Circlet band** (ingot, cord or board): Plain Circlet, Tiara, Pointed Crown, Laurel or Halo. Measures: **height** (Tiara and Pointed Crown only) and **points** (Pointed Crown only).
- **Stone** (optional; gem), with a stone size.

## Ring

A ring, worn for its look. Two can be worn. An [attunement](Enchanting_Table.md#on-a-ring-or-bangle) on its stone can grant an aimed cast, listed under [Ring and bangle casts](#ring-and-bangle-casts).

```recipe
feedback:ring
```

- **Ring band** (ingot, nugget or board): Plain Band, Signet, Solitaire, Twisted Band or Coil. Measure: width.
- **Stone** (optional; gem), with a stone size.

Width and stone size set the width and size of the ring's casts.

A gem, attuned or not, set with a ring band makes a ring with that gem as its stone.

A worn ring shows as a single dot just below the arm, in the band's color, or in the stone's color when a stone is set. All band variants look the same.

## Bangle

A rigid band for the wrist, worn for its look. An [attunement](Enchanting_Table.md#on-a-ring-or-bangle) on its inlay can grant a burst cast round you, listed under [Ring and bangle casts](#ring-and-bangle-casts).

```recipe
feedback:bangle
```

- **Bangle band** (ingot, plate or board): Smooth Bangle, Twisted Bangle, Hinged Cuff or Open Bangle. Measure: thickness.
- **Inlay** (optional; gem, nugget or cord), with a stone size.

The bangle is drawn round the wrist in the shape of its variant, the Hinged Cuff with a hinge and the Open Bangle with a gap. Thickness raises the band, and the inlay is a stone set in it.

## Ring and bangle casts

An attunement on a ring's stone or a bangle's inlay grants the casts below: the ring an aimed cast at the creature or block you look at, the bangle a burst round you. The rules for casts are on the [Enchanting Table](Enchanting_Table.md#on-a-ring-or-bangle) page. The table is sorted by attunement name; an attunement and its mirror side are separate rows.

| Attunement | Ring | Bangle |
| --- | --- | --- |
| Adapt | **Teach Skin**: Harden the aimed creature's skin against the last kind of damage it took | **Harden**: Harden yourself against the last kind of damage you took |
| Aloof | **Aloof**: The next first hit the aimed creature takes is cut | **Aloof Self**: The next first hit you take, of any kind, is cut |
| Anchor | **Anchor**: Plant the creature you aim at: it cannot move | **Anchor All**: Plant everything near, you too |
| Arcane Ward | **Arcane Guard**: Give the creature you aim at a guard against raw and arcane magic | **Arcane Guard All**: A guard against raw and arcane magic on you and everything near that is not set against you |
| Baffle | **Earth**: Earth the creature you aim at: its charge is lost and it takes no lightning for a while | **Insulate**: You take no lightning for a while |
| Bait | **Lure**: Lure the creature you aim at to where you aim | **Call Animals**: Animals near come to you |
| Bane | **Bane Bolt**: A bolt that cuts the undead and the many-legged | **Bane Ring**: A ring that drives the undead and the many-legged back and hurts them |
| Bead | **Bead**: Dry the creature you aim at: fire out, frost off | **Push Back Water**: Water is pushed back from around you for a while |
| Blend | **Throw Effect**: Throw one of your potion effects onto the creature you aim at | **Share Effects**: Share your potion effects with everything near |
| Bloom | **Bloom**: Grow the crop or sapling you aim at, or bring a young animal on | **Bloom All**: Grow the crops around you |
| Blunt | **Blunt Pad**: A blunt pad at the creature you aim at: it staggers, little damage | **Ring of Stagger**: Everything near staggers |
| Bore | **Punch**: Punch the hard block you aim at | **Crack**: Crack the hard blocks around you |
| Calm | **Settle**: Settle the creature you aim at: it drops its anger | **Clear Ills**: Clear your poison, nausea, weakness and hunger |
| Charge | **Spark**: A spark at the creature you aim at that jumps on to nearby creatures in metal | **Discharge**: Spend the charge you carry on everything near |
| Chromatic | **Turn Color**: Turn the color of the sheep, bed, wool or glass you aim at to the next | **Burst of Color**: Every sheep near turns a random color |
| Cling | **Glob**: A glob that sticks the creature you aim at and slows it | **Tacky Ground**: Everything near is slowed |
| Cold | **Frost Lance**: Stack freezing on the creature you aim at, or freeze the water or cool the lava you aim at | **Frost Ring**: A ring of frost. Everything near chills and nearby fires go out |
| Conduct | **Call Bolt**: A bolt where you aim in a storm under open sky; elsewhere a short arc at the creature you aim at | **Become a Rod**: Lightning near is drawn to you and charges you instead of hurting |
| Decay Ward | **Decay Guard**: Give the creature you aim at a guard against wither and fate magic | **Decay Guard All**: A guard against wither and fate magic on you and everything near that is not set against you |
| Decoy | **Decoy**: Hostile mobs near the creature you aim at turn on it | **Draw Fire**: Hostile mobs near turn on you; you take less |
| Dowse: Conductive | **Dowse Conductive**: A beam of sparks to the nearest conductive block, and how far it is | **Light Up Conductive**: Every conductive block near shows in sparks |
| Dowse: Dense | **Dowse Dense**: A beam of sparks to the nearest dense block, and how far it is | **Light Up Dense**: Every dense block near shows in sparks |
| Dowse: Flammable | **Dowse Flammable**: A beam of sparks to the nearest flammable block, and how far it is | **Light Up Flammable**: Every flammable block near shows in sparks |
| Dowse: Magnetic | **Dowse Magnetic**: A beam of sparks to the nearest magnetic block, and how far it is | **Light Up Magnetic**: Every magnetic block near shows in sparks |
| Drain | **Drain**: Take the charge the aimed creature carries onto your Charge meter | **Drain All**: Take the charge everything near carries |
| Echo | **Echo**: Repeat the last blow you landed on the creature you aim at | **Double Blows**: Your next few blows land twice |
| Edge | **Cutting Shard**: A thrown cutting shard at the creature you aim at | **Ring of Cuts**: A ring of cuts that hurts everything near |
| Famine | **Famine**: Take food from the player you aim at, or weaken the mob | **Famine All**: Take food from the players near and weaken the mobs near |
| Felling | **Fell**: Fell the tree you aim at | **Fell All**: Fell every trunk within reach |
| Fire Ward | **Fire Guard**: Give the creature you aim at a guard against fire | **Fire Guard All**: A guard against fire on you and everything near that is not set against you |
| Forget | **Forget**: One creature loses its target and its memory of you | **Forget All**: Every creature near loses its target and its memory of you |
| Fracture | **Rend Soul**: Tear at a soul: a kill leaves a shard | **Rend All**: Tear at the souls near, much weaker than Rend Soul |
| Free | **Shake Loose**: The aimed creature drops what it holds | **Break Free**: Shed slowing grabs and webs about you |
| Frost Ward | **Frost Guard**: Give the creature you aim at a guard against frost | **Frost Guard All**: A guard against frost on you and everything near that is not set against you |
| Fury | **Goad**: Goad the creature you aim at: it hits harder and takes more | **Rage**: Pay health for a few seconds of harder blows |
| Gauge | **Read**: Read the creature or block you aim at in words | **Read All**: Read the creatures near in words |
| Give | **Soft Landing**: The creature you aim at lands soft | **Soft Landings**: Every fall near is softened, your armor paying a point of wear |
| Glaze | **Grease**: A grease patch where you aim: what stands on it slides on, and burns longer if it burns | **Grease Round**: Grease all around you |
| Gleam | **Gleam**: Make the creature you aim at glow, so it shows through walls | **Flash**: A flash that dazzles what faces you |
| Grudge | **Release**: The charge you carry spent as one blow at the creature you aim at | **Release All**: The charge you carry released round you |
| Heat | **Heat Dart**: A fire dart at the creature you aim at. It is set alight and hurt; aimed at a block it sets fire where fire can stand | **Flame Ring**: A ring of flame. Everything near burns |
| Hedge | **Hedge**: A small sure bolt | **Hedge Ward**: A small sure ward |
| Hold | **Clamp**: The aimed creature cannot drop what it holds for a while | **Clamp Self**: You cannot drop what you hold for a while |
| Hunger | **Bite**: A ranged bite at the creature you aim at; food flows to you | **Draw Food**: Draw food from everything near |
| Hush | **Hush**: Silence the creature you aim at: no sound, no vibration | **Quiet**: You make no sound or vibration for a while |
| Impulse | **Shove**: Shove the creature you aim at; heavy ones go less far | **Blast**: Blast everything near away; your own fall is softened |
| Intact | **Whole Strike**: Break the block you aim at out whole | **Whole Run**: Your next few breaks come out whole |
| Kin | **Kin**: One undead or many-legged creature forgets you for a while | **Kin All**: The undead and the many-legged near forget you for a while |
| Lag | **Lag**: Hold the aimed creature's next action back | **Put Off**: The damage you take for a few seconds comes due later |
| Liberate | **Liberate**: Tear a soul loose and let it go: damage, and you heal | **Liberate All**: Tear souls loose near, much weaker than Liberate |
| Life Ward | **Life Guard**: Give the creature you aim at a guard against holy and living magic | **Life Guard All**: A guard against holy and living magic on you and everything near that is not set against you |
| Lightning Ward | **Lightning Guard**: Give the creature you aim at a guard against lightning | **Lightning Guard All**: A guard against lightning on you and everything near that is not set against you |
| Lode | **Yank**: Yank the aimed loose item, or a metal item from the aimed hand, toward you | **Draw Items**: Draw every loose item near |
| Lone | **Lone Strike**: A blow that is doubled on a target with no ally near | **Lone Guard**: Guard yourself, only while alone |
| Lore | **Lore Strike**: A ranged strike that yields extra experience | **Swell**: Swell the orbs near |
| Lull | **Lull**: Slow and calm the creature you aim at | **Lull All**: Slow and calm everything near |
| Mark | **Mark**: The creature you aim at glows and the next blow on it hits harder | **Mark All**: Every hostile near glows |
| Mend | **Mend**: Close wear on the item the aimed creature holds, for your experience | **Mend All**: Close wear on all you wear and hold, for your experience |
| Mold | **Scoop**: Scoop the soft block you aim at | **Clear Soft**: Clear the soft blocks around you |
| Momentum | **Launch**: Launch yourself along the look | **Build Speed**: Speed for a while |
| Motor | **Spend**: Spend the charge you carry as force: a heavy blow that throws the aimed creature back | **Stiffen**: Spend the charge you carry to take less damage for a while |
| Nature Ward | **Nature Guard**: Give the creature you aim at a guard against nature magic | **Nature Guard All**: A guard against nature magic on you and everything near that is not set against you |
| Pack | **Pack**: The ally you aim at hits harder for every ally beside it | **Rally**: All allies near hit harder and take less |
| Piezo | **Jolt**: A jolt as large as half the last blow you took | **Arc Back**: Arc back at everything that struck you in the last ten seconds |
| Pliant | **Bend**: The item the aimed creature holds bends at its last point instead of stopping, for a while | **Bend All**: Everything you wear bends at its last point instead of stopping, for a while |
| Prune | **Prune**: Cut one log or leaf clean | **Prune All**: Trim the leaves and outer logs near |
| Pull | **Drag**: Drag the aimed creature to you, or you to a heavier one | **Draw In**: Draw everything near inward |
| Reap | **Reap**: Harvest and replant the ripe crop you aim at | **Reap All**: Harvest and replant the ripe crops around you |
| Recall | **Recall**: Pull your thrown weapon or the item you aim at back to you | **Snap Back**: Snap back to where you stood seconds ago |
| Reservoir | **Pass On**: Pass experience to the player you aim at | **Gather**: Gather every orb near into the stone's store |
| Rigid | **Hold Firm**: The item the aimed creature holds works despite wear for a while | **Hold Firm All**: Everything you carry works despite wear for a while |
| Rile | **Rile**: Speed the creature you aim at | **Rile All**: Speed you and everything near, foes too |
| Ring | **Bell**: A bell strike where you aim; it calls mobs and sculk | **Clang**: A clang that staggers what is near and gives you away |
| Roll | **Roll With It**: The aimed creature is thrown further by blows and hurt less | **Ride Blows**: You ride blows: knocked far, hurt little |
| Scatter | **Fling Metal**: The aimed creature's metal held item is flung away | **Throw Off**: Arrows, tridents and loose metal near are thrown off |
| Shade | **Shade**: Blind the creature you aim at, briefly | **Veil of Shadow**: In low light, hostiles lose you |
| Shed | **Shed**: Throw water and lava back from the spot you aim at | **Hold Fluids**: Water and lava are held a block off you for a while |
| Shun: Conductive | **Shun Conductive**: Shove loose conductive items away from where you aim | **Shun Conductive All**: Clear loose conductive items from around you |
| Shun: Dense | **Shun Dense**: Shove loose dense items away from where you aim | **Shun Dense All**: Clear loose dense items from around you |
| Shun: Flammable | **Shun Flammable**: Shove loose flammable items away from where you aim | **Shun Flammable All**: Clear loose flammable items from around you |
| Shun: Magnetic | **Shun Magnetic**: Shove loose magnetic items away from where you aim | **Shun Magnetic All**: Clear loose magnetic items from around you |
| Sift | **Sift**: Strip one effect from the creature you aim at, a harmful one first | **Shed Harm**: Shed your harmful effects |
| Snap | **Leap**: A flat leap along the look | **Pop Off**: Everything near is popped off its feet |
| Soul Ward | **Soul Guard**: Give the creature you aim at a guard against soul and blood magic | **Soul Guard All**: A guard against soul and blood magic on you and everything near that is not set against you |
| Spill | **Spill**: Burst the experience store the aimed creature holds into orbs, with extra | **Spill Own**: Scatter the experience stores you carry as richer orbs |
| Sponge | **Drink**: Drink the water you aim at, a few blocks of it | **Drink Deep**: Drink the water around you |
| Spook | **Spook**: The creature you aim at flees | **Spook All**: Animals and weak hostiles near flee |
| Spring | **Fling Up**: Fling the aimed creature upward | **Spring Up**: Launch yourself high |
| Stance | **Root**: Root the aimed creature's footing: slow, no knockback | **Unmovable**: You are tough and cannot be knocked back for a while |
| Stand | **Plant Feet**: The creature you aim at cannot be knocked back for a while | **Plant Feet Self**: You cannot be knocked back for a while |
| Temper | **Soft Blow**: A soft blow at the creature you aim at that returns the same health to you | **Calm All**: Everything near strikes softer, and you heal a little |
| Tide | **Water Jet**: A jet of water that douses the creature you aim at and hurts what water hurts | **Drench**: Drench everything near; it is doused and what water hurts is hurt |
| Tithe | **Tithe**: Wear the aimed creature's gear and take experience from it | **Tithe Gear**: Wear your own gear for experience |
| Wager | **Coin Shot**: A coin shot at the creature you aim at: double damage, or it heals | **Toss Up**: A coin flip on everything near |
| Ward | **Gear Ward**: The gear of the creature you aim at takes no wear for a while | **Gear Ward Self**: Your own gear takes no wear for a while |
| Water Ward | **Water Guard**: Give the creature you aim at a guard against water magic | **Water Guard All**: A guard against water magic on you and everything near that is not set against you |
| Wind Ward | **Wind Guard**: Give the creature you aim at a guard against wind magic | **Wind Guard All**: A guard against wind magic on you and everything near that is not set against you |
| Yield | **Rich Strike**: Break the block you aim at; it drops more | **Rich Run**: Your next few breaks drop more |

Discharge, Release, Release All, Spend and Stiffen spend the charge you carry on your Charge meters and do nothing without any. Drain and Drain All take charge from creatures that carry it. Gather stores orbs in the stone's own experience store, which a stone has only when its material holds one, and Spill Own empties the experience stores you carry. A cast that finds nothing to act on costs nothing.

A ring cast draws a tapered streak from your hand to the target in the color of the effect's element, with a spark where it lands; a mirror-side ring draws a jagged bolt instead. A bangle or charm cast draws two rings that expand to the burst radius; a mirror-side one draws rings that close in. A cast that does nothing says why on the action bar in red: still rearming (with the seconds left), too little experience (or mana), nothing to act on, or the curio gone or worn out. Charm triggers give no message.

## Bead strand

Beads strung for the wrist, worn for their look. An [attunement](Enchanting_Table.md#on-a-ring-or-bangle) on a bead makes it a rider on the casts of your rings, bangles and charms.

```recipe
feedback:bead_strand
```

- **Strand clasp** (ingot, nugget or board).
- **Cord** (cord or hide).
- **Beads**, one to five (gem, board or nugget), each its own material.

The strand is a cord round the wrist with the beads strung along it, each in its own color, and the clasp at the join.

### Riders

A strand has no cast of its own. Each attuned bead runs its side's effect again after every ring, bangle or charm cast you make: an aimed effect at the same aim after a ring cast, the burst after a bangle or charm cast. A rider acts at a quarter of the bead's level, at least level 1 and at most level 2. A rider never sets off other riders.

- Each rider adds to the cast's experience cost.
- Each rider that acts wears the strand once.
- Beads of the same side add along the strand and beads of opposite sides cancel.
- Neighboring beads leak into each other, so the order of the beads changes the result.

## Charm

A token hung from your gear, worn for its look. Two can be worn. An [attunement](Enchanting_Table.md#on-a-ring-or-bangle) on its body fires a burst round you when its trigger happens.

```recipe
feedback:charm
```

- **Charm body** (gem, board or lump): Talisman, Foot, Fang or Knot. Measure: stone size.
- **Charm cord** (hide or cord).

Charms hang one on each hip, drawn in the shape of the body. Stone size grows the charm.

### Charm triggers

A worn charm whose body is attuned fires the burst of its attunement's side, as listed in the Bangle column of [Ring and bangle casts](#ring-and-bangle-casts), centered on you. The trigger depends on the body:

| Body | Fires |
| --- | --- |
| Talisman | When you are hurt |
| Foot | On a fall that would hurt |
| Fang | When your health drops under a third |
| Knot | While you are burning or drowning |

The burst fires before the damage or landing that set it off. A charm cast costs experience (or mana), wears the charm and has a cooldown and charges like any other jewel cast, as described on the [Enchanting Table](Enchanting_Table.md#on-a-ring-or-bangle) page. Two charms of the same side and trigger share one pool of charges. A charm takes no cast slot. With too little experience it does nothing. [Bead strand](#bead-strand) riders run after a charm cast.

## Head ornament

Something worn on the head for its look.

```recipe
feedback:head_ornament
```

- **Crest** (board, hide, mat, ingot or gem): Horns, Antlers, Ears, Feather Crest, Ribbon or Pin. Measures: length, spread and curl. Curl is offered on Horns, Antlers, Ears and Feather Crest.

The **Pin** holds a flower at the temple. Its crest is [composed](Composed_Parts.md#slots-you-choose) of two cells: one of crest stock for the pin and one [flower](Flower_Materials.md) in the **Bloom** slot. The Bloom takes only a flower, and the crest is not made until one is in it. The worn bloom takes the flower's color. A Pin crest cannot be [cast](Casting.md#molds).

## Back ornament

Something carried on the back for its look.

```recipe
feedback:back_ornament
```

- **Ornament frame** (board, ingot or long piece): Banner, Wing Frame, Tail or Back Ring. Measures: span and length.
- **Cover** (optional; mat, hide or cord).
- **Accent** (optional; cord, hide, nugget, ingot or gem).

The Banner is a pole and banner standing behind the head, the Wing Frame a pair of raised, spread wings, the Tail a long furred sweep, and the Back Ring an octagon ring behind the head with ribbons. Span and length scale the drawing. The accent is edge trim: the banner's hem and sides, the wing edges, bands at the tail's joints, or beads on the ring.

## Glove

Made at the [Woodworking Table](Woodworking_Table.md): shape a body from leather or carpet stock.

```recipe
feedback:glove
```

Worn in the hands slot, the body keeps warm work and weak shocks off the hand, as far as the material stands it. Add an insulating lining (wool, say) against the hand and it cuts the heat that reaches it, by how poorly its material conducts heat: wool is the middle case, a better insulator than wool lets you hold a hotter piece, and a poorer one (leather, say) a less hot piece. The lining adds a little armor by its material.

The body comes in four shapes. The **standard** body is the base. The **short** body is cut shorter and lets a little more heat through. The **cuffed** body has a long cuff and keeps the most heat off the hand. The **fingerless** body gives finer touch and lets twice the heat reach the hand.

Suit modules on the hands go in [Exo Gloves](Exosuit.md#exo-gloves).

An optional **cuff** (plate or sheet stock, mounted on the body's wrist) adds armor and weight and does not strike. An optional **accent** (nugget, ingot or gem) changes only how the glove looks.

A **metacarpal plate** (shaped from ingot or plate stock, laid over the back of the hand) turns the glove into a fighting glove. By its hardness and density it:

- adds damage to **barehanded swings only** (weapons get nothing, and the fist moves scale with it);
- adds **armor** while worn, by hardness;
- lets a bare hand **parry** a melee blow (the same tight window as the [Feedbacker](Special_Loot.md#feedbacker); projectiles are not parried), wearing the glove as it does;
- **slows your swing** in proportion to its weight: a heavy plate costs attack speed;
- puts what is written on the plate (its [attunements](Enchanting_Table.md), using the blade's effect unless the effect has its own plate row) and its material's blow perks on every barehanded hit.

The plate comes in three shapes. The **knuckle plate** (a bar of four ingots) punches much harder but covers little of the hand, so it adds little armor. The **claw plate** (three prongs from six ingots, ground light) weighs little so it slows the swing least and adds almost no armor. Its blow lands a little softer than a plain plate's, but a barehanded hit opens a bleed (1 damage a second for 5 seconds, not stacking) that counts as your damage, kills included. The [Veil](Skills.md#veil) nodes Clawhold and Opening cut and the [Chaos](Skills.md#chaos) nodes Gouge and Tear straps build on claws. The **gauntlet plate** (ten cells of stock) is a set of large jointed plates over the back of the hand and the fingers. It gives the most armor and slows the swing most.

A gauntlet applies all of the plate's attunements and perks to a hit; knuckles and claws apply half. The body and lining take no attunements.

The plate's metal also counts in the glove's **Corrosion** figure, mixed with the body's by the size of each.

Heat protection comes from the body and lining. A broken glove does nothing.

### Grip and padding

The body's and lining's friction sets the glove's **grip**. A [grapple](Grapple.md) line held under more load than the hand grips (about 120 Mu bare-handed, up to three times that with a perfect grip) burns the hand and shows a red action bar message; the line still holds. After a disarming shot, the dropped weapon cannot be picked up for about 2 seconds bare-handed, sooner with grip and at once with a perfect grip. A [bracer's](#bracer) vambrace still stops a disarm outright. A [Module Actuator](Exosuit.md#grip) in an Exo Glove adds to the grip.

Padding from a soft lining steadies a piece held in the hand while [filing](Hand_Tools.md#filing-a-rod), sawing with hand tools or drilling. A heavy plate or cuff takes the steadiness back.

## Granting techniques

Some gear **grants** techniques while worn, the same as buying the node in the [skill tree](Skills.md#skills-from-gear). The [relic bracers](Special_Loot.md#relic-bracers) do so, and so does the [deflector shell](#deflector-shell), which parries spells.
