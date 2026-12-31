# Feedtape Language

**Feedtape** is the text language every [Controller](Controller.md), [Electric Controller](Electric_Controller.md) and [Computer](Computer.md) runs, and the language a [robot](Robots.md) or an [Exosuit program host](Exosuit.md#program-host) runs. It looks like Lua: variables, numbers with units, `if`, loops, functions, tables and `when` handlers. Programs are written at the [Programmer](Programming.md).

Every controller understands the whole language. Hardware changes how much a program can hold and how much it does per tick (see [Capacity](Programming.md#capacity)); a slower controller runs the same program more slowly.

## A first program

```
# open the damper when the furnace runs hot
meter = link("furnace_1")
damper = link("damper_1")

when meter.temperature() > 400Tu
    damper.on()
end

when meter.temperature() < 380Tu
    damper.off()
end
```

`#` starts a comment. The two `when` handlers form a band: on above 400 Tu, off below 380 Tu, unchanged in between.

## Values

| Kind | Examples | Notes |
| --- | --- | --- |
| Number | `12`, `0.5`, `400Tu`, `10s`, `200 mB` | One number type. A unit may follow the figure. |
| Boolean | `true`, `false` | A number is not a boolean: `0` is not `false`. |
| Text | `"hello"` | `..` joins text; `{name}` inside a string inserts a value: `"Temp: {t}"`. |
| Table | `{ stuff = 100, whatsits = 25 }`, `{1, 2, 3}` | Key-value or list. `things.stuff` reads a field. |
| Function | `function f(x) ... end` | Can be stored in a table. |
| `none` | `none` | A reading that is not there. `x ?? 0` gives `x`, or `0` when `x` is `none`. |

### Units

A number may carry a unit such as `Tu`, `Pu`, `Su`, `RPM`, `mB`, `Qu`, `A` or `mm`. Times are `t` (ticks), `s`, `m` and `h`. Adding, subtracting and comparing need the same dimension: `10s + 2m` works and `10s + 20Tu` is a compile error. Units of one dimension convert on their own. `num(x)` strips the unit and `n * 1s` gives one, so a temperature becomes seconds as `num(t) * 1s`.

## Statements

- **Assignment:** `x = 5`, with `+=`, `-=` and `*=`. A variable set at the top of the program lasts across ticks and is saved with the controller; a variable made inside a function is local to it. `global x` inside a function makes `x` a top-level variable.
- **const:** `const LIMIT = 400Tu` cannot be reassigned.
- **if:** `if cond then ... else if cond then ... else ... end`. `if hot then "vent" else "hold"` also works inside an expression.
- **while:** `while cond do ... end`.
- **for:** `for i = 1, 10 do ... end` (an optional third figure is the step) and `for key, value in things do ... end`. `break` and `continue` work in both loops.
- **function:** `function name(a, b) ... return a + b end`.
- **match:** `match state` followed by `case "heating"` arms (several values may be separated by commas), an optional `else` arm and `end`.
- **when:** `when cond ... end`, described below.
- **sleep:** `sleep(30s)` pauses the code that calls it; handlers and the rest of the controller keep running.
- **print:** `print("text", value)` adds a line to the controller's [messages](Programming.md#messages).
- **assert and pcall:** `assert(cond, "message")` stops the program with the message. `pcall(f)` runs a function and catches its error.

Operators, from loosest to tightest: `or`, `??`, `and`, comparisons (`< > <= >= == !=`), `..`, `+ -`, `* / // %`, `not` (or `!`, so `!(ready())` is the same as `not ready()`) and unary `-`, `^`. `/` divides (`7 / 2` is 3.5), `//` rounds down (`7 // 2` is 3), `%` is the remainder and `^` the power. `and` and `or` stop early, so `s.present() and s.temperature() > 400Tu` does not read a lost device.

### Tables copy

`b = a` makes `b` its own copy of the table; changing `b` leaves `a` alone, and nested tables copy whole. `b = share(a)` makes `b` another name for the same table.

### when

`when cond` runs its block each time the condition turns from false to true. A `when` stays live while the main code is busy or sleeping. It sits at the top level of the program, not inside a function or loop, and starts watching when the program starts; a condition that is already true then fires once. Handlers queue and run one at a time, before the main code each tick. Two handlers rising on one reading run in the order written. A full queue (64 events) drops its oldest event; `self.dropped` counts the drops.

Conditions are checked when a reading changes. There is no built-in deadband: write a pair of handlers, as in the first program.

## Library

| Group | Functions |
| --- | --- |
| Text | `len`, `sub`, `upper`, `lower`, `contains`, `split`, `pad` |
| Tables | `len`, `add`, `remove`, `has`, `sort`, `min`, `max`, `share` |
| Numbers | `min`, `max`, `abs`, `clamp`, `round`, `floor`, `ceil`, `sqrt`, `lerp`, `map`, `random` |
| Conversion | `num`, `text`, `type`, `unitof` |
| Flow | `sleep`, `assert`, `pcall`, `error`, `print` |
| Devices | `link`, `find` |
| History | `avg(reading, 10s)`, `delta(reading, 10s)` |
| Paging | `page(text)` |

`page(text)` sends a line to the wearer of an [Exo Bracer](Exo_Bracer.md#pager) paired with a linked [Data Port](Data_Port.md), and gives `true` when it went.

A measured value in text shows no more digits than its instrument can resolve.

## Devices

A controller names each linked block `kind_N` (for example `furnace_1`, `damper_2`) when the link is made. `link("name")` returns that device, or `none` when no such link exists. Names belong to the controller: two controllers can call one block different things. Rename a link in the [Computer's](Computer.md#blobs) Links window (click the name, type, press Enter), or use a **Name Tag** on the block. A dye color on a link stays and can be used as a filter.

`find{ dimension = "Tu", kind = "furnace", signal = "temperature", color = "red" }` returns a list of the linked devices that match the fields given; any field may be left out.

A device answers these:

| Method | Gives |
| --- | --- |
| `present()` | `true` while the device is linked and loaded. |
| `name()`, `kind()` | Its name and its kind. |
| `signals()` | A list of the signals it reports. |
| `on()`, `off()`, `set(bool)` | Switch it. Only blocks that can be switched. |
| `engaged()` | Whether it is currently on. |
| `level(channel, x)`, `channels()` | For parts with a range, such as an engine's throttle: set a channel from 0 to 1, and list the channels. |
| `pulse(channel, up)` | Step a part that moves in steps, such as a [Control Rod](Control_Rod.md). |
| *signal name*`(channel)` | A reading, for example `meter.temperature()`. The channel number is for devices with several keyed readings and may be left out. |
| `get("name")`, `set("name", value)` | On a linked controller with a [Library Rack](Programming.md#library-rack): read or write one of its top-level variables. |
| `print(text)`, `write(row, text)`, `clear()`, `width()`, `height()` | On a [Phosphor Display](Phosphor_Display.md). |

A reading from a device that is unlinked, broken or in an unloaded chunk is `none`. Arithmetic on `none` stops the handler that did it, with a message, and the rest of the program keeps running.

A reading is the last value the instrument published, at that instrument's own rate and step, with the reading controller's circuit noise added; see [Instruments](Instruments.md). A reading is sent to the program when it changes, which is when a `when` condition is checked. `avg` and `delta` keep a short history of samples at that rate, and the history takes memory.

## self

`self` is the controller's own table:

| Name | Gives |
| --- | --- |
| `self.clock` | Ticks the controller has run. |
| `self.memory` | Memory cells still free. |
| `self.dropped` | Events dropped from a full queue. |

`argv` is a table of the words typed after the program's name when a Computer's Terminal started it (`run heat 400 fast` gives `argv[1]` as `"400"`); it is empty otherwise.

On a [robot](Robots.md) or a [program host](Exosuit.md#program-host) on a suit or [Exo Bracer](Exo_Bracer.md), `self` also holds the body's channels, named in lower case with underscores: `self.walk()` or `self.turn_left(false)` act, and `self.solid_ahead()` or `self.charge()` read.

## Errors

A compile error is underlined in the editor with its message. A program with errors can still be printed; the controller does not run it and shows the first error. A running program that runs out of memory or recurses too deeply stops with a message.
