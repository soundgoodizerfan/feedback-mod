# Dropper and Dispenser

A dropper pushes an item out of its inventory, and a dispenser uses one (fires an arrow, empties a bucket, lights a fire charge). A **spring** does the pushing; the redstone signal only releases it.

## Crafting

The dispenser's actuator has its own icon: an iron housing, a plunger arm and a coil spring.

```recipe
feedback:dropper
feedback:dispenser
```

## What vanilla does

A redstone signal makes a dropper drop one item from its inventory, and a dispenser use one. The signal is all it needs.

## What Feedback does

Redstone only carries a **signal**; it cannot push an item out. A signal **releases** a cocked spring, which pushes the item out, and the spring is then **spent**. A signal on a spent spring only clicks.

**Cock it again** by sneaking and using it with an empty hand, or by putting it against a **turning shaft**, which winds it. A new one starts spent.

A dispenser is a dropper with a fitting that uses the item: arrows are fired and buckets emptied, as in vanilla.

Vanilla droppers and dispensers found in the world turn into these.

### Dispenser Actuator

A **Dispenser Actuator** fits into a spring dispenser: use it on the dispenser. When the spring releases, the dispenser then uses the first item in it on the block in front, or on the block beyond an empty cell, the way a hand would, instead of throwing it. It applies bone meal, strikes flint and steel, empties or fills a bucket, shears and places a block. The actuator comes back as an item when the dispenser breaks.

```recipe
feedback:dispenser_actuator
```
