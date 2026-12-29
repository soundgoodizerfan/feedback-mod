# Composed Parts

A part can be made of **several materials**. Each material sits in its own **slot** of the part: a blade has a body and an edge, a scope has a frame and a lens. The first slot is the part's main material; the others are extra.

## Slots you choose

When a part has a slot you choose, the part bench shows **one more stock slot** for it. Put the main stock in the center and the extra material in its own slot; the bench takes each slot's share of the cost from its own pile. A slot left empty is cut from the main stock; the Bloom slot has to be filled. On the [Blueprint Table](Blueprint_Table.md) the part panel shows a **material stepper** for each such slot, and the drawing pins those materials.

| Slot | On | What it does |
| --- | --- | --- |
| **Edge** | blade, axe, hoe, hammer head, pickaxe, shovel, sickle, file head, saw blade, shears blade | A harder material inlaid along the cutting edge of a softer body. The edge sets how well it bites; the body behind it sets how well it holds. |
| **Lens** | gun sight, pulse gun sight, suit optic module | The glass of a scope. Its clarity decides how much light the scope loses at its zoom. |
| **Media** | suit filter bed | The porous packing of a cartridge, charcoal or brick. How open it is decides how strongly the filter works. |
| **Jacket** | gun barrel | A second layer around the liner. A jacket of a damping material (sculk) steadies the spread, cold and hot. |
| **Anode and cathode** | battery plates, galvanic cell anode | The two electrodes, each of its own metal. A battery cell's charge per ingot depends on the pair ([Battery](Battery.md)); a galvanic cell's current follows the gap between the two metals' electrode potentials. |
| **Back** | bow limbs, crossbow prod | A backing on the limb: its stiffness joins the core's by share, so a stiffer back draws harder and shoots faster. |
| **Balls** | bearings (in the [Dynamotor](Dynamotor.md)) | The friction of the balls scales the bearing's drag. |
| **Wrap** | gun grip | The wrap sets the hold. |
| **Padding** | bed mattress | The padding sets the [comfort and warmth](Bed.md). |
| **Frame and core** | [staff focus](Staff.md#focus-frame-and-core) | The frame is the main material and holds the head. The core decides the school power the focus lends. |
| **Bloom** | [head ornament](Accessories.md#head-ornament) crest in the Pin shape | The flower the pin holds. It takes only a flower. |

Each slot's material adds mass by its share of the part.

Each slot accepts stock by shape and by property; see [What a Part Slot Takes](What_a_Part_Slot_Takes.md).

## Fixed materials

Most other parts carry a slot whose material is fixed: the lining of a boiler, vessel or tank, the valves of a cylinder head, the surface of a machine part or fitting, the leather wrap of a binding, pommel or tip, the facing of a shield, the pad of a stock. It takes a share of the stock you put in, with no extra stock slot.

## Axes

Counts and sizes are **axes**, set with a stepper and a slider on the Blueprint Table, and with the same pair in the part bench's axis panel: engine cylinders and compression, propeller blades and pitch, transmission gears, dynamotor size and turns, vial volume, backpack capacity, binding wraps, pommel weight, tip thickness, hand crank arm length, fuse delay, flywheel rim mass, shield rim width, beam lens count, staff rod length, spellbook spell slots, battery cell size and cell count, blade length, width, thickness, tines and barb, hammer head size and edge length, and the one setting of each suit module mechanism (see [Exosuit](Exosuit.md#upgrade-modules)). See [Armor](Armor.md#axes-aiming-and-names) for how aiming works. The [Telescope](Telescope.md) is three parts put together in a crafting grid; only the objective has an axis, its magnification.

## How a part looks

A part's icon, and the part held or lying on the ground, shows the layer it is on a tool, drawn without a haft. Head parts (axe, pickaxe, shovel, hoe, hammer, sickle, blade, file, screwdriver bits) show their head shape at the size they were made to, so the measurements show before the part is put on a tool. Every head is drawn to the same scale, on the finished tool and as a loose part.

- **Length.** An axe, pickaxe, shovel, hoe, hammer or sickle head is wider with a longer edge and narrower with a shorter one. A blade, file, screwdriver bit (by its shank length) or pry bar grows longer away from the grip. A shorter blade is its whole shape drawn smaller and slimmer, so a variant such as the bowie or skinning blade keeps its outline. Knife and sword blades under about 45 cm look about the same length.
- **Shears.** Shears and a loose Shears Blade come in four drawn lengths by blade length: short up to 8 cm, usual up to 14 cm, long up to 19 cm and longest above that.
- **Head size.** A larger head is taller along the haft and a smaller one shorter. Pickaxe (plain, prospector's and miner's), hoe (plain, rake and kama), sickle and reaping hook heads have their own drawing when large. Pickaxe, plain hoe, rake, plain sickle and reaping hook heads smaller than the default look like the default.

A blade also shows its **width** and **thickness**, on the finished tool and as a loose part. A wider blade has a broader face and a longer point, in the inventory icon too; tridents, pitchforks and harpoons look the same at any width. A thicker blade is deeper when held, which the icon does not show. A curved blade bends along its whole length, more the longer it is. A tapered blade narrows evenly from guard to tip, and a leaf blade swells along its length to a long point.

Two sickle heads or two reaping hook heads on one haft are drawn as two whole hooks back to back.

The icon of a long tool or head part is drawn smaller as a whole to fit the slot, with the same length, width and haft proportions it has when held.

The sword guard and the binding show their layer in their variant (crossguard, knuckle, wrapped and so on). Every part is tinted by its material.
