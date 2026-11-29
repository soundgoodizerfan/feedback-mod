# Crops

Wheat, carrots, potatoes, beetroots, saplings, cactus, sugar cane, cocoa, bamboo and sweet berries. They still grow from random ticks and bonemeal works as before. Feedback changes how often a tick lets them grow.

## What vanilla does

A crop grows at a fixed chance whatever the weather, in any biome or dimension, as long as there is light and the soil is right.

## What Feedback does

- **Weather sets the rate.** The place a crop stands has a temperature: its dimension's ambient, shifted by the biome (a snowy plain is cold, a desert hot, the Nether hotter still). Inside the plant's comfortable band it grows as normal. Outside the band it grows less and less often, down to a quarter of normal. Nothing is forbidden; it is a rate.
- **Frost halts, never kills.** Below the plant's frost line it stops growing. It is not hurt, and it carries on when it warms.
- **Each plant has its own band.**
  - Crops (wheat, carrots, potatoes, beetroots): mild weather, stop below freezing.
  - Saplings: cooler and more tolerant.
  - Cactus, sugar cane, cocoa and bamboo: warm weather; they stop growing in the cold much sooner.
  - Sweet berries: cold weather; they are the plant for a snowy biome.
- **Bonemeal ignores weather**, as it always did. [Fertilizer](Fertilizer.md) does not: a fed crop grows faster, but weather still sets each growth step.
- A modded crop follows the same rule if it is added to one of the plant block tags (`feedback:warm_plants`, `feedback:cold_plants`, or the vanilla crop tags), or has its own line in `data/<namespace>/crop_climate/`.

A heat source under the soil (a lit [Firebox](Firebox.md) or lava under a planter) warms the crop above it a little: a few Tu for every hundred the fire holds over the room. That can bring a warm crop through a cold biome, and scorch one in a hot place. A crop with a light need (a modded one, by its climate line) grows slower the dimmer its place is right now, so night and storms slow it.

## Feedback's own crops

Cabbage, onion, garlic, turnip, soybeans, tomato, corn, chile pepper, rice, ginger and black pepper grow from seeds on farmland through four stages. Breaking grass has a small chance to drop a seed. A grown plant drops its food (one or two) and a seed to replant.

- **Cool crops** (cabbage, onion, garlic, turnip, soybeans) like mild to cool weather and take a frost better than wheat.
- **Warm crops** (tomato, corn, chile pepper, ginger, black pepper) want warm weather and halt in anything near freezing.
- **Rice** wants the same warmth and standing water within two blocks: without water it grows at its slowest rate.

## Wild crops

Each of Feedback's own crops also grows wild, as fully grown patches of a few plants on grass and dirt (any dirt-type block, including podzol, mud and rooted dirt). A wild plant roots in any of them; a plant you sow needs farmland. Break a patch for its food and seed, and replant the seed on farmland.

| Crop | Biomes |
| :--- | :--- |
| Cabbage, onion | plains, meadow, forest |
| Garlic | taiga, windswept hills |
| Turnip | taiga, plains, meadow |
| Soybeans | plains, meadow, savanna |
| Tomato, corn | plains, meadow, savanna |
| Chile pepper | desert, badlands, savanna |
| Rice | swamp, mangrove swamp, river |
| Ginger, black pepper | jungle |

Click a plant with a [thermometer](Instruments.md#thermometer) to read the weather it stands in and how well it is growing there (halted, poorly, slowly, well).
