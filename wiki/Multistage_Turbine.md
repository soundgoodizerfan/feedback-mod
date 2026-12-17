# Multistage Turbine

Several **Turbine Stages** in a row on one shaft, each running on the exhaust of the one before. The late stages take work from steam that a lone [Steam Turbine](Steam_Turbine.md) cannot use.

## Crafting

```recipe
feedback:turbine_stage
```

## Building it

Place Turbine Stages touching end to end along the shaft, all facing the same axis. A shaft connects at both ends of the row. Feed the first stage steam from a [Boiler](Boiler.md) or a [Pipe](Pipe.md); each later stage pulls the previous stage's exhaust from the stage touching it, like a [Condenser](Condenser.md) does.

## Using it

- A stage does nothing until it has **blades**. **Right-click a stage with an item made of a material** (a plate or bar, for example) to fit it as blades. **Sneak and right-click with an empty hand** to take the blades out.
- **Right-click with an empty hand** to read the blades' condition and whether the steam in the stage is wet.
- A stage runs on steam of **100 Tu** or hotter, and gives up to **48 Su** with new blades. Its output falls as the blades wear. Speed and steam use match the Steam Turbine.

## Misuse

Steam under **130 Tu** is wet: droplets pit the blades of the stage it reaches. A blade of a harder material (higher yield strength) wears more slowly. Worn blades give less power, down to a fifth of their condition at worst.
