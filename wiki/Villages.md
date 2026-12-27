# Villages

Generated villages can contain market stalls, a plaza with a Market Cross and guild halls, and villagers of one profession form guilds. What villagers buy and sell is on [Villagers](Villagers.md), and trade between villages is the [Depot](Counter.md#depot).

## Stalls and plazas

### What vanilla does

A vanilla village has houses, farms, a bell, a well and job-site buildings.

### What Feedback does

Generated plains, desert, savanna, snowy and taiga villages can contain:

- **Market stalls:** [Counters](Counter.md) the village keeps. The village restocks them each day with the trade of the nearest job site, at the market price plus 25%. Right-clicking the back says the village keeps the stall; it has no till.
- **Stall rows:** several stalls in a line.
- **A plaza center:** a paved square with the bell, a [Market Cross](#market-cross) and a [Ledger Board](Ledger_Board.md).
- **Guild halls:** toolsmith and mason halls where [guilds](#guilds) form (see [Guild halls](#guild-halls)).

Villagers who are farmers plant and harvest the mod's [crops](Crops.md) (not rice or mint) and carry starter seeds.

A [Block Camera](Block_Camera.md) beside a road can report a player carrying Bad Omen, and the raid comes to the village center when a village is within 64 blocks.

## House chests

About 1 chest in 6 in a village house, workshop or temple holds a [blueprint](Blueprint_Table.md) of a random type's starting design: any tool, weapon, armor piece, machine part or similar, except dishes, faces and suit modules. Open it at the Blueprint Table, change it and print it. Villagers sell more blueprints (see [Villagers](Villagers.md#blueprints)). The same chests can hold a [Recipe Card](Prep_Table.md#recipe-cards) in the village's cuisine.

## Guilds

A guild forms among villagers of one profession who work close together. It posts a bigger daily order and shares experience between members.

### How a guild forms

Three or more villagers of one profession with job sites within 16 blocks of each other form a guild, in a guild hall or anywhere else. Jade on a villager shows "Guild of X, N members, tier T".

### What a guild does

- **Guild order:** once a day the guild posts one bigger order. It pays 1.5 times a normal order, needs a piece graded Good or better, and can be delivered at any member.
- **Shared experience:** members share a quarter of each other's delivery experience, up to 6 a day.
- **Extra shop lines:** the guild's tier unlocks extra lines in the shop of the smiths.

| Tier | Needs |
| --- | --- |
| 1 | 3 members |
| 2 | 5 members and a member at level 3 |
| 3 | 8 members and a member at level 5 |

See [Villagers](Villagers.md) for orders and shop lines, and [Guild halls](#guild-halls) for the buildings.

### Guild halls

A guild hall is an enclosed 13 by 11 timber building in the village's biome materials, with a stone course, log posts, windows, a steep gable roof and a door in the south wall. A porch with a hanging lantern and a forecourt with two lamp posts and a stone path lead to the door. A red, blue, white, orange and yellow carpet runs down the aisle. Three job blocks stand along the north wall under windows.

- **Toolsmith hall:** three smithing tables, a hearth with two lit furnaces and a chimney through the roof, two anvils, a water quench pit in the floor, iron-bar tool racks and a stack of iron blocks.
- **Mason hall:** three stonecutters, stone-brick walls, a stockpile of cut stone in one corner, an unfinished chiseled arch on the east wall and blocks waiting by the door.

## Market Cross

A pillar for a paved square. When the square is big enough, the wandering trader sets up there on market day and the village shops harder.

### Obtaining

Market Crosses stand at the centers of plazas in generated villages (see [Stalls and plazas](#stalls-and-plazas)). A broken cross drops itself and can be placed elsewhere.

### Using it

Right-click it to read whether the square counts and how many days until the next market.

### How it works

The cross is active when it stands on a paved, open square: at least 25 road tiles under open sky, with at least 9 tiles that have paving on all eight sides. The cross's own space does not count as paving; a paved 7 by 7 square with the cross in the middle is enough. Path, gravel, cobblestone, stone bricks, bricks and planks count as paving.

Every 8th day is **market day**. On market day:

- The wandering trader sets up at the cross for the day. Vanilla wandering traders appear at random and wander off; here the trader sells at the [counter screen](Villagers.md) from the cross.
- When the village honors you, a second trader sells goods of the region.
- Villagers within 48 blocks of an active cross want 3 more things and make one extra errand.

The [Ledger Board](Ledger_Board.md) Notices tab shows the countdown. [Depots](Counter.md#depot) send their convoys on market day.
