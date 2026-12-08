# What a Part Slot Takes

Every material slot of a modular part accepts stock by its **shape** and by its **properties**. A slot that takes a shape and a property takes any material that has both.

## Shapes

A stock item belongs to one shape class. A slot names the shapes it takes, and some part variants, such as the armor [cloth shapes](Armor.md#cloth-shapes), name their own.

| Shape | Items |
| --- | --- |
| long piece | stick, rod, bone, bamboo stalk |
| sheet | plate, pane, foil, paper |
| hide | leather, hide |
| cloth | cloth, wool |
| mat | carpets, polymer mats |
| gem | gem, shard |
| cord | string, wire, chain, fiber, polymer fiber, leather strip |
| lump | ingot, nugget, block, cobble, brick, slug |
| board | any planks, bamboo and nether wood included |
| loose fill | dust, raw plant matter, feathers, flint, polymer foam |

## Properties

Properties are named bands. A band has the same meaning on every slot.

| Property | Bands, lowest to highest |
| --- | --- |
| hardness | yielding, soft, firm, hard, adamant |
| heat conduction | insulator, poor, fair, good, excellent |
| strength | weak, fair, strong, very strong, extreme |
| weight | light, medium, heavy, very heavy |
| heat limit | low, moderate, high, extreme |
| toughness | brittle, tough, very tough |
| electric conduction | poor, good, excellent |

A slot asks for a band, or for a band or better ("at least fair strength"), or for a band or lower ("at most medium weight").

## Uses

A use is a named bundle of properties that slots ask for.

| Use | A material has it when |
| --- | --- |
| cushioning | it is yielding, light or medium in weight and a heat insulator; not food, explosive, corrosive or a fluid |
| fabric | it is yielding, tough and light or medium in weight; not food, explosive, corrosive or a fluid |
| stuffing | it is cushioning, or a fibrous heat-insulating loose matter |
| insulating | it is a heat insulator; not food, explosive, corrosive or a fluid |
| cordage | it is tough; not food, explosive, corrosive or a fluid |
| inert fill | it is medium weight or heavier; not food, explosive, corrosive or a fluid |
| woven | it is fibrous and light or medium in weight; not food, propellant, corrosive or a fluid |
| strap stock | it is cordage and fibrous |
| trim | it is heavy or lighter; not food, propellant, corrosive or a fluid |
| stone for setting | it is at least firm; not food, propellant, corrosive or a fluid |
| structure | it is at least fair in strength and tough; not food, propellant, corrosive or a fluid |
| load-bearing | it is at least strong, tough and of moderate heat limit or better; not food, propellant, corrosive or a fluid |
| heat-bearing structure | it is at least fair in strength, tough and of high heat limit or better; not food, propellant, corrosive or a fluid |
| shell body | it is woven or structural |
| hard edge | it is at least hard; not food, propellant, corrosive or a fluid |

Soft metals such as tin and lead fail cushioning: they are heavy and conduct heat. A [bed](Bed.md) pad takes moss, wool, down, grass, straw, chaff, shavings and leather.

Fibrous materials are wool, leather, hide, polyester, aramid and phantom ripstop. Cloth parts (a cloak, a scarf, a belt, an ornament cover, spellbook pages) take woven stock, so chain, wire, glass fiber, amber and string of metals do not work as cloth. Straps and ties take strap stock.

## Examples

- A rubber foam pad cushions a [bed](Bed.md) and lines armor, a backpack or the lagging of a thermal store; a rubber mat covers a bed or forms a glove body or backpack panel; rubber fiber makes a strap, a binding or a bowstring.
- Handles need to be tough and at least fair in strength.
- Ring, pendant and circlet stones need stone for setting.
- Armor plates take chain, string, sheet, skin, lump, gem or board stock (not wire) that is woven or structural.
- Frames, housings and robot and machine parts need structure.
- Barrels, shells, rotors and crankshafts need load-bearing stock.
- Nozzles, turbine blades, cylinder heads, burner nozzles and a boiler shell need heat-bearing structure.
- Tool tips, dies and bits need a hard edge.
- Windings, coils and leads need good electric conduction; a lamp filament conducts and survives heat.
- Accents (the [Trim Plate](Trim_Plate.md)), clasps and studs take trim.
- Bamboo and nether wood planks fit every board slot.
- A [heat exchanger](Heat_Exchanger.md) fin, a regen jacket, an intercooler and a [dynamotor](Dynamotor.md) cooling plate need good heat conduction.
- A [battery](Battery.md) bay plate and a battery fitting plate on a [backpack](Backpack.md#fittings) need good electric conduction.
- An [electromagnet](Electromagnet.md) yoke must be magnetic.
- A burner flame holder needs a heat limit of moderate or better.
- A lamp ballast needs medium weight or heavier.
- The thermal and coil parts of a suit module need good heat or electric conduction ([Exosuit](Exosuit.md#upgrade-modules)).
- A gauge lens must be transparent.

## Reading a slot

On the [Blueprint Table](Blueprint_Table.md), hover a part's role in the diagram. The tooltip prints **Takes:** with the shapes the slot accepts and **Needs:** with the properties it asks for. Hold **Shift** to read the thresholds behind each band. A material that fails a slot says so on its swatch card and is not listed for that slot.

See [Composed Parts](Composed_Parts.md) for slots you choose and [Materials](Materials.md) for each material's figures.
