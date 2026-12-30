# Hazards

Hot items and blocks, boiler pressure, live wire, toxic gas and thin air hurt you. This page lists each danger, what it costs and what protects against it.

## Hot things

### Holding a hot piece

A hot item **in either hand** hurts you **twice a second** while it's hotter than you can handle. In your pockets, your hotbar or a chest it does nothing; only what you're holding counts.

There are three bands:

| Item temperature | Band | Damage, twice a second | Also |
| --- | --- | --- | --- |
| 100 Tu (water boils) | **Scald** | ½ heart | |
| 300 Tu (wood chars) | **Burn** | 1 heart | sets you alight for 2 s |
| 700 Tu (first red glow) | **Sear** | 2 hearts | sets you alight for 4 s |

You'll see *"Too hot to hold."*

The head of a [hafted tool](Hafted_Tool.md) reaches your hand through its haft. A haft that insulates keeps the heat off as a [tongs](#tongs) grip does (a wooden one up to 1320 Tu); a metal haft does nothing.

A [Smelter's blood](Brewing_Stand.md) draft raises what a bare hand holds by 150 Tu for a while. It raises the bands for bare skin only; a piece hotter than the raised ceiling burns as usual.

### Touching a hot block

Right-click a hot block (a crucible, a furnace, a hot cable, anything with a temperature) with a bare hand and you take one hit from the same table, *"Too hot to touch."* The click still does what it normally does.

### Protection

**Fire Resistance** protects you from all of it. Gloves and tongs also protect:

- **[Gloves](#gloves)**: a leather or cloth hand covering; always on, covers warm work.
- **[Tongs](#tongs)**: take up a hand, cover glowing work.

## Gloves

A [glove](Accessories.md#glove) has a leather or cloth body (wool carpet, shaped at the [Woodworking Table](Woodworking_Table.md)); a metacarpal plate on it adds punch and armor but protects from neither heat nor shock.

```recipe
feedback:glove
```

Wear them in the **hands** slot (from Curios).

A glove sits against your palm, so you feel a **quarter** of how much hotter a piece is than the room. Wool stands 100 Tu, so in wool gloves you can hold things up to **about 340 Tu**, warm work below a red glow. Over that, the gloves give no protection.

A glove is rated to a band by its body and lining materials, the better of the two: dry wool and leather stop **LV** shocks only, while a rubber body or lining stops up to **HV**. See [Shock](#shock).

A glove that is hot itself burns the hand inside it from 100 Tu, by the bands above. Only an insulating [lining](Accessories.md#glove) raises that.

Gloves don't wear out. A glove in the hands slot is also what lets you [grab](Combat.md#grab) something, and a [blaze rod](Material_Perks.md) weapon burns a bare hand like any hot piece.

## Tongs

```recipe
feedback:tongs
```

The tool is a striking hand tool such as a [Hammer](Hammer.md), and the pieces go in any arrangement in a crafting grid. Both **rods** must be of one metal and at its working temperature; the hammer loses one point of wear. The tongs are made of exactly those rods and that **grip**: the tooltip shows *Grip* and *Arms*.

Hold the tongs in **one hand** and the hot piece in the **other**. Tongs put an arm's length between you and the work, so you feel only **a tenth** of the excess. Their limit is the lower of two things:

- **The grip**, which has to insulate. A metal grip does not. Wood and bamboo stand 150 Tu, bone 200 Tu.
- **The arms**, which give out at their metal's melting point.

| Grip | Arms | Safe up to | |
| --- | --- | --- | --- |
| Wood or bamboo | Iron | 1320 Tu | yellow heat: hot-working steel (900–1100 Tu) |
| Bone | Iron | 1538 Tu | iron's melting point: steel fresh from the crucible |
| Bone | Steel | 1450 Tu | steel's melting point |
| Any | Copper | 1085 Tu | copper's melting point |
| Any | Brass | 930 Tu | |

So for **steel straight out of the crucible** (1350–1410 Tu) you want **bone-gripped tongs with iron or steel arms**. Wooden grips are fine once the steel has cooled into its working window.

Holding tongs when the piece isn't hot enough to need them: *"Not hot enough to need them."* Tongs do nothing against electricity. They don't wear out.

### Clamping a piece

Tongs hold **one item** between the jaws, like a bundle. In any inventory, right-click a carried item onto the tongs, or the tongs onto an item, to clamp it. Right-click the tongs with an empty cursor to take the piece out; tongs on the cursor also unload onto an empty slot. The tooltip shows *Holding* and the piece's name, marked *(hot)* when it is. The piece keeps cooling in the jaws, and the hand burns only if the piece is hotter than the tongs' limit, checked about twice a second as for a held stack.

With a [Hammer](Hammer.md), [File](Hand_Tools.md#file) or [Hand Drill](Hand_Tools.md#hand-drill) in one hand and loaded tongs in the other, hold right-click to work the clamped piece where it is: each stroke changes it in the jaws.

### Reheating in the fire

With a piece in the jaws, **sneak and right-click a [Firebox](Firebox.md)** to lay the piece in the flame, or **right-click it with empty jaws** to take the laid piece out into them. Or hold right-click with the loaded tongs, looking at a lit heat source such as a Firebox within 4.5 blocks: the piece warms toward the fire's temperature in the jaws, and the other hand stays free for a hammer.

### Lifting a skillet

Hold right-click with the tongs on a [Skillet](Skillet.md) within 4.5 blocks, looking at it, to take the pan by its handle and lift it off the fire. Release to set it down. A pan hotter than the tongs' limit burns your hand once a second while you hold it.

Grips are turned on the [Lathe](Lathe.md) from a stick, a bone or a bamboo stalk. Rods come from the [Rolling Mill](Rolling_Mill.md).

## Steam

A [Boiler](Boiler.md) with nowhere to send its steam builds pressure:

- **Weeping:** above 3.5 Pu (on a shell with a 5 Pu danger line; see [Boiler](Boiler.md#designing-and-building)) its seams leak. It hisses, vents a cloud, and **scalds** anyone within about 1.5 blocks for 1 heart at a time.
- **Bursting:** a boiler that keeps climbing explodes, wrecking blocks and scalding everyone within 4 blocks for 4 hearts.

Gloves do not stop steam. **Fire Resistance** does.

## Shock

Two things are live to the touch:

- **Bare cable** carrying current. Cable becomes bare when its insulation burns off from overloading. See [Copper Cable](Copper_Cable.md#overloading).
- A **[Leyden Jar](Leyden_Jar.md)** rated MV or more and holding charge, and a charged [Battery](Battery.md) with a case rated MV or more.

Walking into one shocks you twice a second; right-clicking one shocks you once. Damage goes by the band of the line:

| Band | Damage |
| --- | --- |
| LV | ½ heart |
| MV | 1 heart |
| HV | 2½ hearts |
| UHV | 5 hearts |
| EHV | 10 hearts |
| Trunk | 20 hearts |

A shock that comes as a discharge (a jar's burst, a creeper's blast, an arc) also scales with the Eu in it: a small discharge does less than a whole packet of its band, a big one up to four times as much. Discharges carry a band too: a creeper's blast shocks at EHV, the arc of an overcharged weapon at UHV, and the arc of piezo armor steps up from LV with the force of the hit it answers.

A [Leyden Jar](Leyden_Jar.md#hazards) fed a band above its rating cracks: it shatters and shocks every living thing within 3 blocks at its own band. Gloves rated for that band stop it.

A [Static ground](Brewing_Stand.md) potion cuts shock damage to two fifths while it lasts, and warms any metal held in your hands.

**Armor gives no protection from shock.** A glove stops every shock up to the band it is rated for. They also stop the arc of an [electric gun](Electric_Gun.md#misuse-and-hazards) fired in water or rain, as long as the gun's battery is within what they stop.

Right-clicking a bare live wire with a [Galvanometer](Instruments.md#galvanometer) or [Electroscope](Instruments.md#electroscope) is a hand on the wire: you get the reading and it shocks you. A glove rated for the band stops it.

## Arc flash

A [Breaker](Breaker.md#arc-flash) that opens under heavy current on an EHV line or higher flashes: everything living within 3 blocks takes hot damage and catches fire. A player insulated for that band is spared. A breaker near its trip current in those bands hums and sparks first.

## Battery runaway

A lithium-ion [Battery](Battery.md#thermal-runaway) that overheats, overcharges or is drawn hard while cold plated burns its charge as heat, lights the air beside it and sets neighboring batteries off. Water makes it worse; sand beside it eases it.

## Fume clouds

A toxic gas that has nowhere to go hangs as a **cloud** about 3 blocks across where it was let go. [Osmium tetroxide](Chemicals.md#osmium-tetroxide) makes one when a [Reactor](Reactor.md) has no room for it, when osmium powder is heated without its protective gas (see the [Heavy Core](Heavy_Core.md#making-it)), and when a batch of toxic [dust](Materials.md#dust) finishes in an open vessel, such as [Gold Amalgam](Ore_Processing.md#gold-by-amalgam) retorted in the open. Fine dust of a fuel such as coal or sulfur in an open vessel at its ignition temperature flashes and lights the air above it.

A fire in a closed room also makes fumes: sulfur dioxide from coal and carbon monoxide from a fire short of air ([Chemistry](Chemistry.md#combustion-fumes)).

When a gas denser than air, such as chlorine or sulfur dioxide, is vented from a vessel or [Reactor](Reactor.md), its cloud settles to the floor below.

A [Fluid Caster](Fluid_Caster.md#gases) throwing a toxic fluid hotter than its boiling point leaves the same kind of cloud, and one that burns leaves a vapor a flame sets off.

Staying inside builds up exposure, and leaving lets it drain, twice as fast. First the eyes sting and the head swims (nausea); then the sight goes (blindness); then the lungs burn and you take slow damage. The damage stops with **one heart** left. A [Respirator](Respirator.md) worn in the Face slot cuts the poison from any fume to a fifth. A [scarf](Accessories.md#scarf) cuts a smaller share. A [sealed suit](Exosuit.md#sealing) cuts the dose to a twentieth and cannot be choked by smoke clouds. A sealed vessel with room in its tank keeps its gas in.

A molten fluid is as toxic and flammable as the material it is made of: molten lead poisons like lead.

### Leaking vessels

A toxic fluid carried in a vessel that is not sealed, such as a Copper Bucket of it, leaks when the vessel is inside another container: in a worn [Backpack](Backpack.md), in a shulker box or bundle you carry, or in a [set-down backpack](Backpack.md#setting-it-down), chest, barrel or other block inventory near you. The container lets go a fume cloud, strong as the fluid is toxic. Respirator cylinders, [Fluid Caster](Fluid_Caster.md) tanks and potion bottles are sealed. A vessel loose in your inventory does not leak.

## Thin air

Where the air carries less than half of the breathable air at sea level (about y 192 in the Overworld, and everywhere in the [Gap](The_Gap.md)), your air bar drains. A breath sound, nausea and darkness come first, then the bar empties and you take damage. A [Respirator](Respirator.md) or the air of a sealed cabin (see [Air Valve](Air_Valve.md)) gives breath back. A sealed suit with an air cylinder breathes from it the same way.

## Creeper charge

A [Creeper Sac](Creeper_Pen.md#creeper-sac) or Creeper Charge goes off in fire or lava, and goes off all at once when the player carrying them takes fire, blast, lightning or fall damage. A [Creeper Pen](Creeper_Pen.md#misuse-and-hazards) at full reserve blows after a 30 second warning.

## Wards

A [brewed](Brewing_Stand.md) ward lets only part of one kind of hazard through and costs something else while it lasts. Antivenom cuts poison damage to two fifths and slows stamina refilling; Static ground cuts shock damage to two fifths and warms held metal; Heat ward shields from fire at the price of colder cold; Radiation ward lets a little over half of the dose through and slows all healing.

## When you're away

Time passes for blocks while you are away. A crucible over a lit [Firebox](Firebox.md) in a chunk you walked away from **burns its fuel and cools** over that time. See [Heat](Heat.md#while-youre-away).

## Ringing crude

A wellhead lifting [echo crude](Oil.md#echo-crude-strain) faster than about 30 RPM effective speed makes the crude ring, then shriek, then burst. Sculk hears the first two stages and answers; the burst is an explosion that grows with the casing depth. Slowing the lift or adding [flywheel](Flywheel.md) mass reverses it.
