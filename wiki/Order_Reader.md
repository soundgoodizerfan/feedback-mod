# Order Reader

A data block that reads a Townstead order sheet and gives a [Controller](Controller.md) or [Computer](Computer.md) its lines. It needs the Townstead mod; see [Townstead](Mod_Townstead.md).

## Crafting

Made at the [Engineering Table](Engineering_Table.md) with a driver and two screws, from an order sheet, a coherer and Fine Copper Wire, with Electrical volume 2. The three ingredients sit in one row, left to right: order sheet, coherer, Fine Copper Wire. The recipe exists only with Townstead installed.

## Using it

Set it against a Townstead order sheet, then link it to a Controller or Computer with the [Data Connector](Data_Connector.md). The block only reads: it changes nothing on the sheet. It refreshes once a second while it is linked.

A [Feedtape](Feedtape_Language.md#devices) program reads these from the linked block, with line numbers counting from 1:

| Reading | Gives |
|---|---|
| `lines()` | How many lines the sheet has. |
| `target(n)` | How many of line n's item the sheet asks for. |
| `stored(n)` | How many of it the village storage holds. |
| `paused(n)` | `true` while line n is paused, otherwise `false`. |
| `item(n)` | The item's name as text. |

```
reader = link("order_reader_1")
clutch = link("clutch_1")

# run the machine behind the clutch while any line is short of its target
short = false
for n = 1, reader.lines() do
    if not reader.paused(n) and reader.stored(n) < reader.target(n) then
        short = true
        print("short: " .. reader.item(n))
    end
end
clutch.set(short)
```
