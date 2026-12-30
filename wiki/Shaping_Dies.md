# Shaping Dies

A die holds the shape of one small part. Seated in a bench's die slot, it lets a form step make that part from stock. Each die is named for the piece it forms and the metal it is made of (for example *Steel Bullet Die*).

## Crafting

A die is sunk at the [Engineering Table](Engineering_Table.md). Put one **ingot** of a die-stock metal and one **piece of the form to copy** (the master) in the grid, with a [file](Hand_Tools.md#file) as the tool. The result is that piece's die in the ingot's metal. It needs Machine Shop Treatise II ([Treatise](Treatise.md)).

```recipe
feedback:steel_bullet_die
```

The first die of a family has no master piece to copy; [cut it by hand](#cutting-the-first-die). Die-stock metals are cast iron, wrought iron, bronze, steel and its tempered, hardened, manganese and stainless relatives, tungsten, tungsten carbide, titanium carbide, cermet, chromium, cobalt and titanium.

## Cutting the first die

Clamp a die-stock ingot in a [Vice](Vice.md) and right-click the vice with an empty hand. A screen lists every die family; picking one marks the ingot, and its tooltip reads *To be cut into: <die>*. Sneak and right-click the vice with an empty hand to take the ingot out. Hold right-click on the vice with a hafted tool whose head is a [file](Hand_Tools.md#file) harder than the ingot to cut it into that family's die, made of the ingot's metal. Without Machine Shop Treatise I or II in your inventory, in a binder or on a shelf touching the vice, the vice refuses with a message in the action bar. A die you cut while you lack Treatise II is marked **Proven** and works as a die. Put it in the specimen slot of the Engineering Table's [Treatise tab](Engineering_Table.md#treatise-tab) with a [Blank Treatise](Treatise.md#blank-treatise) to write Treatise II. The parts of the die are measured with calipers, as for any [specimen](Treatise.md#obtaining), and the die is used up.

A part pressed from that die serves as the master for sinking more dies of the family at the Engineering Table.

## Using it

Put the die in the **Die** slot of a [Smithing Table](Smithing_Table.md) or [Anvil](Anvil.md), or seat it in a shop machine or vice that has a die slot. A step that names a die family shows up in the fan only with that die seated; the plain step of each group needs no die.

| Die | Makes | From | By |
| --- | --- | --- | --- |
| Round Ball, Bullet, Pointed Bullet, Flat Nose Bullet, Hollow Point Bullet, Birdshot, Large Shot, Flechette | the matching shot or bullet | nugget | blows |
| Belt Feed, Box Feed, Sight, Sculk Jacket | the matching part | plate | rolling |
| Gun Stock, Lens | the matching part | plate | grinding |
| Bayonet, Bipod, Machine Bolt, Screw | the matching part | rod | turning |
| Fibre | fibre | rod | drawing |
| Counterweight, Resonance Weight, Foam, Insulation, Receiver, Foregrip, Eddy Sleeve, Selector Switch, Green Compact, Swarf | the matching part | the stock that step takes | the step's own process |

Steps that make a rivet, pipe, slide, turned rod, bolt, wire, ground ingot, substrate, blank music disc, solder wire, thermal sleeve, relief vent, crushed stock, cut thread rod or gun grip run with the die slot empty. The [Swage Block](Swage_Block.md) and [Draw Plate](Draw_Plate.md) are dies of the same kind for rods and wire.

## How it works

- The die must be at least as hard as the stock. A softer die refuses with *The die is too soft for this metal*.
- Each piece made wears the die by one point, shown on its durability bar. A worn-out die refuses with *The die is worn out*.
- The metal's own rules for heat and for the hammer apply as at any bench ([Smithing Table](Smithing_Table.md#what-feedback-does)).
