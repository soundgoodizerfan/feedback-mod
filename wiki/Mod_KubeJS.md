# KubeJS Compatibility

With KubeJS installed, a pack's server scripts can add [Engineering Table](Engineering_Table.md) recipes and materials.

A shaped Engineering Table recipe is one call: the result, the pattern rows and a key from letters to ingredients.

```js
ServerEvents.recipes(event => {
  event.recipes.feedback.engineering('minecraft:stick', ['A', 'A'], {A: 'minecraft:oak_planks'})
})
```

The recipe also takes these optional keys: `school`, `minigame`, `fit_order`, `carries_circuit`, `made_of` and `cuts_motes`. A recipe that asks for a hand tool or fasteners, and a shapeless recipe, is written with `event.custom({type: 'feedback:engineering', ...})`, using the same JSON as a datapack recipe.

A material is a data file. A script writes one before the mods load, in the same format as the mod's own material files, and every material needs every figure (a material's [attunement capacities](Materials.md#attunement-capacity) can be left to follow from its other figures):

```js
ServerEvents.generateData('before_mods', event => {
  event.json('feedback:material/my_metal', {})
})
```

The shaped recipes the [Crafting Table](Crafting_Table.md) makes from parts are built in and cannot be scripted.
