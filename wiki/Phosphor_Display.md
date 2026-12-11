# Phosphor Display

A text screen that a [Feedtape](Feedtape_Language.md) program writes to. Tiles placed side by side join into one larger screen.

## Crafting

```recipe
feedback:phosphor_display
```

The [Computer](Electric_Controller.md#computer) takes a Phosphor Display as a crafting part.

## Screens

Tiles placed in a flat rectangle on a wall, all facing the same way, join into one screen of up to 8 by 8 tiles. Each tile shows 16 columns by 8 rows of text, so the joined screen has 16 columns and 8 rows for every tile across and up. The text is amber. Right-click any tile with a dye to tint the whole screen; the dye is not used up.

## Writing to it

Link the display to a controller with the [Data Connector](Data_Connector.md). The controller names it `display_N` ([Devices](Feedtape_Language.md#devices)), and the program calls:

| Call | Does |
| --- | --- |
| `print(text)` | Adds a line at the bottom; the screen scrolls up when full. |
| `write(row, text)` | Sets one row, counted from 1 at the top. |
| `clear()` | Empties the screen. |
| `width()`, `height()` | The screen's size in characters. |

Text longer than a row is cut off at the row's end.

```
screen = link("display_1")
screen.clear()
screen.write(1, "Furnace")
screen.write(2, "{meter.temperature()}")
```
