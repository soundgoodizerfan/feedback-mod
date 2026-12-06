# Accessories and Jewelry

Modular pieces worn in [Curios](Mod_Curios.md) slots: belts, bracers, cloaks, quivers, instruments, jewelry and ornaments. What a piece looks like, and for many of them what it does, comes from its parts, shapes and materials. The [glove](#glove) is covered here too.

## Slots

| Slot | Count | Takes |
| --- | --- | --- |
| Head | 1 | [circlet](#circlet), [head ornament](#head-ornament) |
| Face | 1 | [spectacles](#spectacles), [mask](#mask), [Respirator](Respirator.md) |
| Necklace | 1 | [scarf](#scarf), [pendant](#pendant) |
| Body | 1 | [cloak](#cloak) |
| Back | 1 | [back plate](#back-plate), [quiver](#quiver), [back ornament](#back-ornament), [Backpack](Backpack.md) |
| Belt | 1 | [waist belt](#waist-belt) |
| Bracer | 1 | [bracer](#bracer) |
| Bracelet | 2 | [bangle](#bangle), [bead strand](#bead-strand), [instrument](#instrument) |
| Hands | 1 | [glove](#glove) |
| Ring | 2 | [ring](#ring) |
| Charm | 2 | [charm](#charm), [instrument](#instrument), [XP Container](Experience.md#containers) |
| Spellbook | 1 | [Spellbook](Spellbook.md) |

## Making a piece

Each piece is put together like a [modular tool](Tools_and_Weapons.md#putting-one-together). Shape its shaped parts at the [bench for their stock](Tools_and_Weapons.md#making-the-parts), then lay them with the other parts in a crafting grid. A [Blueprint Table](Blueprint_Table.md) drawing sets shapes and measures. [What a Part Slot Takes](What_a_Part_Slot_Takes.md) explains the stock names below.

Every piece except the instrument and the bead strand also takes an optional **accent** of cord, hide, nugget, ingot or gem.

## Using a piece

Put it in its slot. It is drawn on your body, tinted by the materials of its parts. In a pair of slots, the piece in the first one is drawn on the left. A circlet, head ornament, mask or spectacles worn with a helmet is drawn outside it.

For the figures below, a better material gives more, and each effect has a cap. A piece loses wear when what it gives is used, such as a parry, a roll, a fall or a burn. At its last point it gives nothing. See [mending](Tools_and_Weapons.md#when-it-breaks-mending-and-swapping-parts).

## Waist belt

A belt that changes your [roll](Combat.md).

```recipe
feedback:waist_belt
```

- **Waist band** (hide, mat or cord): Plain Band, Wide Band, Double Band or Knotted Sash. Measures: **width** (3 to 15 cm) and **tail** (0 to 40 cm).
- **Belt buckle** (ingot, plate, gem or board): Frame Buckle, Plate Buckle, Ring Buckle or Toggle. A Knotted Sash needs none.

| Effect | Maximum | What raises it |
| --- | --- | --- |
| Longer roll | +20% | a light buckle, a narrow band |
| Shorter roll recovery | 4 ticks | a tough band, a wide band, a long tail |
| Longer roll invulnerability | 1 tick | a light, hard buckle |

A long tail slows sneaking, by up to 20%. A Wide Band shortens recovery further. A Double Band adds to both distance and recovery. A Knotted Sash rolls farther and recovers less quickly; without a buckle it adds no invulnerability, and its own weight counts in place of the buckle's.

The band is drawn round your waist, and width raises it. The tail hangs as the ends of a sash and lengthens with the tail measure. The buckle is drawn in the shape of its variant.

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

The shell is drawn on the forearm: a Cuff as a plain cuff, a Vambrace as a guard with a flared mouth, a Splinted as a cuff with splints. Length stretches it and flare opens the mouth. The strap shows at the cuff edges and the accent as trim.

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

Denser, thicker and wider slabs carry more. The Segmented Slab is heavier than the Round Slab; the Kite Slab and Spine Guard are lighter. A back plate wears when a creature strikes you.

## Cloak

Cloth hung from the shoulders, over any armor. It cuts **fire and freezing damage** and softens falls, and it slows your walk.

```recipe
feedback:cloak
```

- **Cloak cloth** (hide, mat or cord): Cape, Full Cloak, Half Cape, Split Cape or Ragged Cape. Measures: **length** (40 to 130 cm) and **flare** (30 to 120 cm).
- **Clasp** (ingot, nugget, gem, board or cord).
- **Lining** (optional; loose fill, cord, mat or hide).
- **Accent** (optional; cord, hide or gem).

Each cloth shape has its own drawing, and length and flare stretch it. The clasp shows as two studs joined by a chain on the chest. The lining tints the inside face against your back. The accent is a band along the hem that follows the length and flare. The drape swings backward when you move and leans when you crouch. It stands out far enough to clear a worn chestplate.

| Effect | Maximum | What raises it |
| --- | --- | --- |
| Less fire and freezing damage | 40% | cloth and lining that conduct heat poorly, length, a fuller cut |
| Less fall damage | 20% | a wide flare, a long cloth |
| Slower walk | 10% | length, weight |

The Full Cloak covers the most and the Half Cape the least, with the Split Cape and Ragged Cape between a Half Cape and a Cape.

All worn pieces together cut at most half of fire and freezing damage.

## Scarf

A scarf worn at the neck. It cuts a little fire and freezing damage and some of the poison from [fumes](Hazards.md#fume-clouds).

```recipe
feedback:scarf
```

- **Scarf cloth** (hide, mat or cord): Wrapped Scarf, Long Scarf, Neckerchief, Fringed Scarf or Draped Scarf. Measures: **length** (40 to 240 cm) and **weave** (1 to 10).

A longer scarf of a poor heat conductor keeps more heat and cold off. A closer weave cuts more of a fume, up to 30%. A weave above 3 costs breath and slows your walk, by up to 4%.

The scarf is drawn at the neck, and length stretches its tails. The Draped Scarf wraps the neck and covers your right shoulder and the top of your arm.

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

Every shape but the Bandana is drawn taller with more coverage. More coverage and a poorer heat conductor keep more off. More coverage also slows your walk, by up to 3%.

## Spectacles

Lenses that bring the distance closer while you crouch in first person. It does not apply while you look through a spyglass.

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

Hold the quiver and right-click to open it. It has up to 9 slots, set by the capacity; a Hip Bag holds fewer and a Bolt Box more. A bow or crossbow draws arrows from the worn quiver first. A bigger case slows your walk, by up to 4%.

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

The pendant hangs on your chest. Chain length lets it down and stone size grows the stone. The Torc is drawn larger than the other settings.

## Circlet

A band round the head, worn for its look, with or without a helmet. An [attunement](Enchanting_Table.md#on-a-pendant-circlet-or-mask) on its stone acts on you at half its level.

```recipe
feedback:circlet
```

- **Circlet band** (ingot, cord or board): Plain Circlet, Tiara, Pointed Crown, Laurel or Halo. Measures: height (shows on the Tiara and Pointed Crown) and number of points (shows on the Pointed Crown).
- **Stone** (optional; gem), with a stone size.

## Ring

A ring, worn for its look. Two can be worn. An [attunement](Enchanting_Table.md#on-a-ring-or-bangle) on its stone can grant an aimed cast.

```recipe
feedback:ring
```

- **Ring band** (ingot, nugget or board): Plain Band, Signet, Solitaire, Twisted Band or Coil. Measure: width.
- **Stone** (optional; gem or lump), with a stone size.

The ring is drawn on the finger in the shape of its variant: a Signet with a flat face, a Solitaire with a raised stone setting, a Twisted Band with a twist and a Coil with several turns. Width raises the band and stone size grows the stone.

## Bangle

A rigid band for the wrist, worn for its look. An [attunement](Enchanting_Table.md#on-a-ring-or-bangle) on its inlay can grant a burst cast round you.

```recipe
feedback:bangle
```

- **Bangle band** (ingot, plate or board): Smooth Bangle, Twisted Bangle, Hinged Cuff or Open Bangle. Measure: thickness.
- **Inlay** (optional; gem, nugget or cord), with a stone size.

The bangle is drawn round the wrist in the shape of its variant, the Hinged Cuff with a hinge and the Open Bangle with a gap. Thickness raises the band, and the inlay is a stone set in it.

## Bead strand

Beads strung for the wrist, worn for their look.

```recipe
feedback:bead_strand
```

- **Strand clasp** (ingot, nugget or board).
- **Cord** (cord or hide).
- **Beads**, one to five (gem, board or nugget), each its own material.

The strand is a cord round the wrist with the beads strung along it, each in its own color, and the clasp at the join.

## Charm

A token hung from your gear, worn for its look. Two can be worn.

```recipe
feedback:charm
```

- **Charm body** (gem, board or lump): Talisman, Foot, Fang or Knot. Measure: stone size.
- **Charm cord** (hide or cord).

Charms hang one on each hip, drawn in the shape of the body. Stone size grows the charm.

## Head ornament

Something worn on the head for its look.

```recipe
feedback:head_ornament
```

- **Crest** (board, hide, mat, ingot or gem): Horns, Antlers, Ears, Feather Crest, Ribbon or Pin. Measures: length, spread and curl. Curl does not show on the Ribbon or Pin.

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

A **metacarpal plate** (shaped from ingot or plate stock, laid over the back of the hand) turns the glove into a fighting glove. By its hardness and density it:

- adds damage to **barehanded swings only** (weapons get nothing, and the fist moves scale with it);
- adds **armor** while worn, by hardness;
- lets a bare hand **parry** a melee blow (the same tight window as the [Feedbacker](Special_Loot.md#feedbacker); projectiles are not parried), wearing the glove as it does;
- **slows your swing** in proportion to its weight: a heavy plate costs attack speed.

The plate comes in three shapes. The **knuckle plate** (a bar of four ingots) punches much harder but covers little of the hand, so it adds little armor. The **claw plate** (three prongs from six ingots, ground light) weighs little so it slows the swing least and adds almost no armor. Its blow lands a little softer than a plain plate's, but a barehanded hit opens a bleed (1 damage a second for 5 seconds, not stacking) that counts as your damage, kills included. The [Veil](Skills.md#veil) nodes Clawhold and Opening cut and the [Chaos](Skills.md#chaos) nodes Gouge and Tear straps build on claws.

The plate's metal also counts in the glove's **Corrosion** figure, mixed with the body's by the size of each.

Heat protection comes from the body and lining. A broken glove does nothing.

## Granting techniques

Some gear **grants** techniques while worn, the same as buying the node in the [skill tree](Skills.md#skills-from-gear). The [relic bracers](Special_Loot.md#relic-bracers) do so, and so does the [deflector shell](#deflector-shell), which parries spells.
