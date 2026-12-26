# Crops

Wheat, carrots, potatoes, beetroots, saplings, cactus, sugar cane, cocoa, bamboo and sweet berries. They grow from random ticks and bonemeal, as in vanilla. Feedback changes how often a tick lets them grow.

## What vanilla does

A crop grows at a fixed chance whatever the weather, in any biome or dimension, as long as there is light and the soil is right.

## What Feedback does

- **Weather sets the rate.** The place a crop stands has a temperature: its dimension's ambient, shifted by the biome (a snowy plain is cold, a desert hot, the Nether hotter still). Inside the plant's comfortable band it grows as normal. Outside the band it grows less and less often, down to a quarter of normal.
- **Frost halts growth.** Below the plant's frost line it stops growing. It is unhurt, and it carries on when it warms.
- **Each plant has its own band.**
  - Crops (wheat, carrots, potatoes, beetroots): mild weather, stop below freezing.
  - Saplings: cooler and more tolerant.
  - Cactus, sugar cane, cocoa and bamboo: warm weather; they stop growing in the cold much sooner.
  - Sweet berries: cold weather; they are the plant for a snowy biome.
- **Bonemeal** works in any weather. A crop fed with [Fertilizer](Fertilizer.md), saltpeter or a potassium or phosphate salt grows faster, and weather still sets each growth step.

A heat source under the soil (a lit [Firebox](Firebox.md) or lava under a planter) warms the crop above it a little: a few Tu for every hundred the fire holds over the room. That can bring a warm crop through a cold biome, and scorch one in a hot place.

## Feedback's own crops

Cabbage, onion, garlic, turnip, soybeans, tomato, corn, chile pepper, rice, ginger, black pepper, cucumber and mint grow from seeds through four stages, on farmland (mint also on any dirt). Breaking grass has a small chance to drop a seed. A grown plant drops its food (one or two) and a seed to replant.

- **Cool crops** (cabbage, onion, garlic, turnip, soybeans, mint) like mild to cool weather and take a frost better than wheat.
- **Warm crops** (tomato, corn, chile pepper, ginger, black pepper, cucumber) want warm weather and halt in anything near freezing.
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
| Cucumber | jungle, savanna |
| Mint | river, swamp, forest, birch forest, taiga |

## Mint

Mint grows on any dirt or farmland without tilling, faster on farmland. Its leaves are picked by hand and the plant regrows.

- A grown plant flowers lilac. Use it with an empty hand to pick 1 or 2 [mint](Herb_Materials.md) leaves; the plant drops back to its second stage and grows again.
- A plant you sowed spreads by itself onto open dirt or farmland beside it, up to three blocks from the one sown, and does not replace a plant.
- Wild mint does not spread. Plant its seeds for a bed.
- Village farmers sell mint seeds but do not plant them.

Cucumber shows yellow flowers on its third stage and hanging cucumbers when ripe.

Farmers sell cucumber seeds (4 for 3 emeralds) and mint seeds (2 for 3 emeralds) from trade level 3.

Click a plant with a [thermometer](Instruments.md#thermometer) to read the weather it stands in and how well it is growing there (halted, poorly, slowly, well).
