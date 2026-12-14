# Spell Guns

A [gun](Guns.md), [flintlock](Guns.md#flintlock), [launcher](Launcher.md) or [Electric Gun](Electric_Gun.md) with a spell part holds one spell. Each round it fires carries the spell and casts it where the round hits. An electric gun casts it where its pulse first strikes a body or block ([below](#electric-guns)).

## The spell parts

| Part | Magic | Holds | Paid in |
| --- | --- | --- | --- |
| [Source Tuner](Source_Tuner.md) | [Ars Nouveau](Mod_Ars_Nouveau.md) | an inscribed spell | Ars mana |
| [Mystic Field Manipulator](Mystic_Field_Manipulator.md) | [Iron's Spells](Mod_Irons_Spells_n_Spellbooks.md) | a spell from a scroll | Iron's mana |
| [Ballistic Soul Channeler](Ballistic_Soul_Channeler.md) | [Goety](Mod_Goety.md) | a focus | souls |

A weapon takes one of the three. It sits on the receiver and is added to a finished weapon on the Engineering Table's [Fit tab](Engineering_Table.md#fit-tab).

## At the point of impact

- The spell goes off where the round strikes a creature or block, or where a delay or proximity round bursts. The pellets of one shell set it off once.
- A spell that acts on its caster, such as a heal or a ward, acts on the **creature struck**.
- A movement spell, such as a teleport or dash, **puts you at the point of impact**. If there is no room for you there, the spell is lost.
- A channelled or held spell runs as a burst of about **1.5 seconds** and costs six beats.
- You pay the cost as the round leaves the weapon. Creative players pay nothing.
- With too little mana or souls (*"Not enough to carry"*), or while the spell is cooling, the round flies as an ordinary round.

The cooldown of an Iron's spell or a Goety focus is its own cooldown plus its cast time.

## The bullet

The bullet's material sets the spell's **strength** and the most it can **carry**, by the material's [attunement capacity](Materials.md#attunement-capacity) for the element of the spell's school. A bullet core counts for part of it. A spell of several schools takes the average.

- **Strength** is 0.5 plus the capacity divided by 40, and at least 0.6. A capacity of 20 casts the spell as written.
- **Most a round carries:** the capacity times **4** for Iron's mana, **8** for Ars mana, **5** for souls.

| School | Element or [mirror side](Enchanting_Table.md#elements-and-capacity) |
| --- | --- |
| Iron's Fire; Goety Nether; Ars Fire | Ember |
| Iron's Ice; Goety Frost | Stasis |
| Iron's Lightning; Goety Storm | Fulgur |
| Iron's Nature; Goety Geomancy; Ars Earth | Loam |
| Goety Wind; Ars Air | Zephyr |
| Iron's Holy; Goety Wild | Anima |
| Iron's Blood; Goety Necromancy; Ars Necromancy | Eidolon |
| Goety Abyss; Ars Water | Brine |
| Iron's Eldritch; Goety Void | Moros |
| Iron's Evocation and Ender; Goety Ill; [Nuclear](Nuclear_Magic.md), including the nuclear foci; any other school and any spell with no school | Thelema |

Evocation and Nuclear count a material's Thelema differently, in a bullet and in [staff](Staff.md#casting) and [spellbook](Spellbook.md#covers) school power:

| Material | Evocation counts | Nuclear counts |
| --- | --- | --- |
| Not [radioactive](Radiation.md) | all of its Thelema | at most **10** |
| Radioactive | 10, plus half of its Thelema above 10 | all of its Thelema |

## Electric guns

An electric gun takes the same three spell parts on its receiver, and only a player's shot casts.

- A pulse has no bullet, so its **strength** and the most it can **carry** read the capacity of the **barrel's metal**, with no core weighted in. A harder or more attuned barrel metal gives more capacity. The same rules and the same school table as [the bullet](#the-bullet) apply.
- A pulse split by a beam splitter casts once.
- The heat pellets of a core breech carry no spell.

## Asking too much

A spell that costs more than the round carries goes wrong:

- An Iron's spell steps down to the highest level that fits, if one does. Otherwise, and for Ars spells and Goety foci, the round flies plain.
- Your whole mana pool or soul store drains.
- The weapon takes [overpressure](Guns.md#overpressure) damage, more the further over you are.
- You take magic damage, from **2** upward with how far over you are, to at most **14**.
