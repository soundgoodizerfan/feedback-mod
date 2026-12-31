# Third-Party Licenses

> The design documents (`feedback_philosophy.md`, `feedback_mechanics.md`, everything under `docs/`), `CLAUDE.md` and `TODO.md` are kept in a private repository and are not part of this one; names of them in this repository, including source comments, refer to those private files.


## Feedback is GPL-3.0 (code) and CC0 (original assets)

See `LICENSING.md` for why. The consequence for this file is that **the answer changed**:
the earlier version of this table said no copyleft source could be used at all, because the
project was All Rights Reserved by default and ARR cannot satisfy any copyleft licence's
terms. That was true, and it was the wrong position to be in by accident.

Under GPL-3.0 all three reference mods are legally available to adapt. What has not changed
is the working rule, which is stricter than the law on purpose: **prefer reading the design
and writing the code.** A borrowed implementation carries borrowed assumptions, and this mod
departs from all three of these deliberately.

## The table

| Mod | Licence | May we adapt its **code**? | Route, and what it obliges |
| :--- | :--- | :--- | :--- |
| **Create** | MIT | **Yes** | Permissive. Preserve the notice, state the origin |
| **Create (mechanical press, water wheel, clutch rendering)** | MIT (code), All Rights Reserved (assets) | **Yes** | Permissive. Preserve the notice, state the origin. Read at `mc1.21.1/dev` (commit `4148fd8`) for kinetic block rendering (2026-11-18). *Taken as design:* a moving part drawn as a separate partial model over a static body; offset from a 0..1 progress lerped with partial tick, with a fall on a cube law and a linear return; a clutch drawn as separately-turning halves; a water wheel authored with its axle on Y. *Rejected:* its machine-owned running-tick counter (the hammer's phase comes from the crank linkage's network angle), wall-clock angle formula, `rotateToFace` instancing, Flywheel instancing for a single head, redstone `POWERED` clutch swap, plank-id sprite swap, and all assets. Nothing copied |
| **GregTech CEu Modern** | LGPL-3.0 | **Yes** | LGPL-3.0 §2 permits conveying under GPL-3.0. Note the one-way street: they could not take ours |
| **TerraFirmaCraft** | EUPL-1.2 | **Yes** | Via EUPL Article 5 — its Appendix lists GPL v3 as a Compatible Licence, so a derivative may be distributed under GPL-3.0. **Record the election** wherever it is used |
| **Create (potion fluid)** | MIT (code), All Rights Reserved (assets) | **Yes** | Permissive. Preserve the notice, state the origin. Read at `mc1.21.1/dev` (commit `4148fd8`) for potion-as-fluid (2026-11-16). *Taken as design:* one virtual fluid with the variety held in a data component on the `FluidStack` and merging only on equal components; a fixed amount per bottle with a fill that checks the amount and a drain that only shrinks the item on execute; tint and name read from the stack. *Rejected:* its flat-rate full-effect open-pipe exposure, per-fluid effect-handler registry, vanilla `PotionContents` and `Items.POTION` carriers, water-bottle-to-`Fluids.WATER` special case, hard-coded item-id bottle branches, the machine-owned potion mixing recipes, and all assets. Nothing copied |
| **Create (sandpaper hold-use)** | MIT (code), All Rights Reserved (assets) | **Yes** | Permissive. Preserve the notice, state the origin. Read at `mc1.21.1/dev` (commit `4148fd8`) for hold-use hand work (2026-11-22). *Taken as design:* the in-progress workpiece held in a data component on the tool so a release gives it back with no wear; mutation only on the server; per-tick use effects from the workpiece's item with a periodic sound counted from ticks used. *Rejected:* its fixed 32-tick duration and flat durability, the `LivingEntity` mixin and accessor, the recipe-type lookup by input stack, item-entity pickup, the `useOn` strip path, and all assets including the sanding sounds. Also read for the first-person draw of the held workpiece (commit `37ea4af`, 2026-11-25). *Taken as design:* the workpiece read off the tool's own data component on the client and drawn in front of the view while the tool is used; a dip timed from the use ticks and partial tick, mirrored by hand side. *Rejected:* its item-renderer (BEWLR) and model-wrapper route, the fixed 32-tick eat cycle, the flat bob amplitude, the GUI sprite of the workpiece, the JEI fake clock, the fixed paper tuck-aside pose. Nothing copied |
| **Create (logistics network)** | MIT (code), All Rights Reserved (assets) | **Yes** | Permissive. Preserve the notice, state the origin. Read at `mc1.21.1/dev` (commit `37ea4af`) for warehouse storage (2026-11-25). *Taken as design:* one index as a union over independent stores keyed on stack equality; a request held per source until delivered. *Rejected:* any chest joining the index, frequency wireless, address strings, packages as entities, factory gauges, flat configured capacities and cycle times, and all assets. Nothing copied |
| **Applied Energistics 2** | LGPL-3.0 | **Yes** | LGPL-3.0 §2 permits conveying under GPL-3.0. Read at 1.21.1 (commit `67d2a9b`) for warehouse storage (2026-11-25), design only. *Taken as design:* stock carried on the broken storage item's data component; ledger keys of item plus components. *Rejected:* instant distance-free grid, channels, cell tiers and upgrade cards, autocrafting, void and fuzzy cards, power drain, and all assets. Nothing copied |
| **GuideME** (Applied Energistics team) | LGPL-3.0 | **Dependency, not adapted** | The in-game guide (Unified Theory). Shipped unmodified, jar-in-jar, from Maven Central (`org.appliedenergistics:guideme`); its source is at https://github.com/AppliedEnergistics/GuideME and is LGPL-3.0, which allows linking from this GPL-3.0 mod. Our pages are the wiki converted at build; GuideME bundles Apache Lucene, SnakeYAML, Directory Watcher and FlatBuffers (Apache-2.0) and a micromark-based markdown parser (MIT). Nothing copied |
| **MrCrayfish's Furniture Mod: Refurbished** | MIT | **Yes** | Permissive, same as Create. Preserve the notice, state the origin |
| **PneumaticCraft: Repressurized** | GPL-3.0 | **Yes** | Same licence as this project, code and assets both — the most direct route read all session. Assets still never used, per this project's own universal-no rule, not because the licence would forbid it |
| **RetroSFM** | MIT | **Yes** | Permissive, same as Create. Preserve the notice, state the origin |
| **Super Factory Manager** | MPL-2.0 | **Yes** | No per-file "Incompatible With Secondary Licenses" notice found, so combinable under GPL-3.0 per MPL §3.3/§10.4's default. Design taken for the program text form and for data binding (2026-11-17): pipeline shape, tolerant lexer, grammar-driven completion, canonical pretty-printer; a program naming a request that a separate binding resolves; no code copied — see below |
| **CC: Tweaked** (with its **Cobalt** VM, MIT) | MPL-2.0 | **Yes** | Design only (2026-12-10), for the Feedtape runtime: frames as data, pausing at any instruction, game-tick timers, a bounded event queue; threads, wall-clock slices and killing long code rejected. Design only (2026-11-17), for a Computer's internal disk: an id-keyed external store with only the id in the block, the id carried on the item, lazy allocation, one shared media abstraction. No code copied and its source was not read for this change (the design is as the computer-storage spec recorded it); see below |
| **PowerGrid** | Apache-2.0 (`architectury-1.21.1/dev`, commit `0938be0`) | **Yes** | Permissive and GPL-3.0-compatible one way. Preserve the notice, state the origin if code is ever copied. Read for vacuum tubes (2026-11-16); design only, nothing copied. Assets never |
| **Silent Gear** | MIT | **Yes** | Permissive. Preserve the notice, state the origin. Read for modular items; design taken. **Textures copied as placeholders (2026-10-21, user ruling)** -- the repo's MIT licence covers them; see *Textures* below |
| **Tinkers' Construct** | MIT | **Yes** | Permissive. Only a 1.20.1 source exists, so any port is to 1.21 data components. Read for modular items; design taken, nothing copied |
| **Tinkers' Construct** (smeltery and casting, 2026-12-01) | MIT (read at its `1.20.1` branch; no 1.21.1 branch exists) | **Yes** | Design only, no code or assets copied: a blank pressed with a pattern that comes back, the table and basin split, the pour amount set by the mold at the first pour, a faucet that reads a drain behind it and fills the block below, and a drain as a wall block. Rejected: a registered cast item per shape, a pattern mapped to a fixed result, a placeholder ingot, a flat fluid cost per type, a hand-typed cooling time, fuel as a flat rate. |
| **Dimensional Sable** | MIT | **Yes** | Required dependency (not shipped, Modrinth maven); its public `SubLevelWarper` API is called, nothing copied. Players install it |
| **Nord** (colour palette) | MIT, Sven Greb (https://github.com/nordtheme/nord, `develop`, `src/nord.scss`) | **Yes** | The sixteen colour numbers, used as plain constants for the colour screen's `Swede` palette and the Desktop themes' slate (2026-12-13). Preserve the notice: copyright (c) 2016-present Sven Greb. No file, port or artwork copied; the role each colour plays is this mod's own |
| **Catppuccin** (colour palette) | MIT, Catppuccin (https://github.com/catppuccin/palette, `palette.json`, Mocha flavour) | **Yes** | Colour numbers only, as plain constants for the colour screen's `Mochat` palette (2026-12-13). Preserve the notice: copyright (c) 2021 Catppuccin. Nothing else copied |
| **Gruvbox** (colour palette) | MIT/X11 per its README (https://github.com/morhetz/gruvbox, `colors/gruvbox.vim`; the repository ships no licence file) | **Yes** | Colour numbers only, as plain constants for the colour screen's `Gruvebin` palette (2026-12-13). Credit morhetz and link the source. Nothing else copied |
| **Sable Scaling** | MIT | **Yes** | Required dependency (not shipped, Modrinth maven); its public `SubLevelScale` API is called, nothing copied. Needed on both sides: it extends Sable's pose wire format |
| **Genesis** (jamesgreen26) | Apache-2.0 | **Yes** | Design only, nothing copied or depended on. Notices only if code is ever copied |
| **Backported Spears** (Unknowneth) | CC0 1.0 (the repository's `LICENSE`; CurseForge says Public Domain, Modrinth says MIT: all permissive and GPL-compatible, CC0 is the file in the source) | **Yes** | No obligation; attribution kindly. Cloned to `../Backported-Spears-reference` on its `1.21.1` branch (NeoForge 21.1.215, **yarn mappings and Mixins**, so nothing pastes into this Mojang/Parchment project as is). Read for the spear's charge behaviour (spec 5.4); **design only, no code taken** (the spear's charge is written fresh with Mojang names; its stab swing curve and hold-up pose, a raise then sway, are the design behind `client/SpearClient.stab` and `phase`, written anew); record each site here if code is adapted later |
| **Spartan Weaponry** (ObliviousSpartan) | Apache-2.0 (code; read at its `1.20.1` branch, no 1.21.1 one exists) | **Yes** | Permissive and GPL-3.0-compatible one way. Preserve the notice, state the origin. Read for thrown modular weapons; design taken, nothing copied. Assets never |
| **TacZ** (Timeless and Classics: Zero) | GPL-3.0 (code; read at its `1.20.1` branch, commit `b482eff`; assets have their own terms and are never used) | **Yes** | Same licence as this project. Read for gun feel (spec 7.1, 2026-10-12) and for attachments and ammunition (spec 13, 2026-10-21); design taken, nothing copied |
| **Create Big Cannons** | MIT (code, `LICENSE-MIT.md`), CC BY-NC-SA 4.0 (handmade textures and models: never used) | **Yes** | Permissive. Preserve the notice, state the origin. Read at `create-v6-1.21.1` (commit `46a5d2a`) for launchers, charge failure and explosive shells (2026-10-23); design taken, nothing copied. Assets never -- see *Create Big Cannons* below |
| **Project: War Dance** (Jackiecrazy) | Unclear: `gradle.properties` says MIT, `LICENSE.txt` is the Forge MDK's LGPL 2.1, the CurseForge page says CC BY-NC (author's report 2026-10-24) | **No** | Treated as CC BY-NC, which cannot sit in a GPL-3.0 work. Read at `rework` (commit `3f44e2c`, 1.20.1) for skill content; design only, nothing copied -- see *Project: War Dance* below |
| **Thaumaturge** (Leclowndu93150; an unofficial Thaumcraft port) | Custom "Thaumaturge License", source-available (public to read, no publishing of it or of modified versions; MIT on dormancy); read at `1.21.1`, commit `999486b` | **No** | Design read only (the research table's hex note board); **nothing copied**, no asset used. *Taken:* a per-entry authored difficulty that scales the board, a visible line between linked cells, a rule that protects the roots when cells are removed. *Rejected:* composition-based linking (a compound contains a component, from a code table; Feedback links concepts that share a visible trait), the aspect pool and combine economy, no feedback on a wrong placement, no guarantee a board can be finished (Feedback's plans are checked by `scripts/check_research_plans.py`), a chance-based refund as the cost |
| **Artifacts** (ochotonida) | MIT (read from the shipped 13.2.5 jar) | **Yes** | Interop hook only (`mixin/artifacts/PickaxeHeaterMixin`). *Taken:* the `ArtifactHooks` class, `applySmeltOresAbility` and its smelting lookup as an injection point. *Rejected:* its code and the recipe swap. |
| **Simple Voice Chat** (Henkelmax; addon API `de.maxhenkel.voicechat:voicechat-api`) | All rights reserved (the mod); the API is published for addons and its documentation states no further terms; the author's template repos are MIT | **No** | Compile-only dependency on the published API (never bundled or shaded); the plugin entry, microphone packet event and static channel model are used as documented. Nothing of the mod's source or assets was read or taken. Rejected: any code or asset of the mod, packet-level volume or noise (the API has none: the radio drops packets instead of decoding them) |
| **FTB Teams** (FTB; `dev.ftb.mods:ftb-teams-neoforge`) | All rights reserved; the API package is published for other mods to call | **No** | Compile-only dependency (never bundled or shaded). `compat/ftbteams` asks which party a player is in and what rank it gives another. The API's signatures and its rank lookup were read to call them correctly; no code or asset was taken. Rejected: counting an invited player as an ally, since an open party calls every stranger invited |
| **Tetra** | All Rights Reserved (no public source) | **No** | Design read from its public wiki only; nothing adaptable, nothing copied |
| **Create Simulated (Aeronautics)** | MIT (code), All Rights Reserved (assets) | **Yes** | Permissive. Preserve the notice, state the origin. Read for vehicles; designs taken (the steering servo's gains; per-element lift and drag; the Contraption Diagram, 2026-11-15: opt-in per-body force recording with a one second mean, point forces in the body's frame, gravity added from mass, direction clustering for merged arrows, magnitude-scaled arrows with an in-or-out-of-page glyph, an orthographic real-block drawing through Sable's section dispatcher into a Veil framebuffer, redrawn about twelve times a second; *rejected:* its Sable force-group registry, one-step snapshots, Veil light-texture and dispatcher mixins, Flywheel embedding, its shader, palette and dither assets, sticky note, paper animation, greebles and recipe), nothing copied |
| **Create TwisterMill** (proventuremods) | MIT. Read at `neoforge-1.21.1`, commit `3b10d2b` | **Yes** | Permissive. Preserve the notice, state the origin. Design only, no code or assets taken: reading a Sable body's spin about the bearing axis relative to its parent at the end of a physics step, and the idea of tagging a measurement with an identity epoch. *Rejected:* RPM to flat Su generation with no reaction torque (free energy), the config Su factor, the averaging window and publish gate, Create's kinetic coupling and mixins. Used for the Coupling Sleeve (2026-11-17) |
| **Aeronautics Utility Objects** (userenxv) | CC BY-NC 4.0 | **No** | NonCommercial is incompatible with GPL-3.0. Not read, nothing taken |
| **Farmer's Delight** (vectorwing) | MIT (`mod_license`). Its 1.3.4 jar | **Yes** | Optional compat, no dependency. Item ids, recipes and food figures read as data to turn its meals into our dishes; its two effects are looked up by id. No code or asset taken |
| **Cuisine Delight** (Minecraft-LightLand) | LGPL-2.1 (`LICENSE`, `mod_license`; "or any later version"). Read at `1.21`, commit `c49e2d7` | **Yes** | LGPL-2.1 §3 allows converting a copy to the ordinary GPL. Design only, nothing copied, assets never. Hard-depends on Farmer's Delight. See *Food* |
| **ModularDelight** (Wintooo) | MIT. Read at `master`, commit `fc27e93`; **Fabric 1.20.1, not 1.21.1** | **Yes** | Permissive. Design only, nothing copied (it could not be ported anyway), assets never. See *Food* |
| **Firmalife** (eerussianguy) | MIT. Read at `1.21.x`, commit `c1b2edf9`. A few spots are marked "copied from TFC" (EUPL): never taken | **Yes** | Permissive for its own code. Design only, nothing copied, assets never. Its decay engine is TerraFirmaCraft's, not its own. See *Food* |
| **Grappling Hook Mod** (yyon) | GPL-3.0 (`LICENSE`; read at `1.21.1`, commit `3539c57`, cloned to `../grapplemod-reference`) | **Yes** | Same licence as this project. Design only, no code pasted, assets never. See *Grappling Hook Mod* |
| **Thaumaturge** (Leclowndu93150) | Custom "Thaumaturge License": source-available, publishing barred, converts to MIT if the author goes dormant (read at `1.21.1`, commit `990e745ef`) | **No** | Optional compat, no dependency. Reading and studying are permitted (§2.1); publishing the mod or a modified version is not (§3.1), so nothing of it is copied or shipped. *Taken (interop only):* the data-map file format (`data/thaumaturge/data_maps/item/base_aspects.json` and `entity_type/entity_aspects.json`, key to a list of `{aspect, amount}`) the aspect ids, and the block-tag names `thaumaturge:taint_conversion_immune`, `thaumaturge:portable_hole_blacklist`, the dimension id `thaumaturge:outer_lands` (keys for our own ambient and air tables), the fluid id `thaumaturge:flux_goo` (our own material and reaction row that load only under `mod_loaded`), the names and signatures of four public static `api.aura.AuraHelper` methods (`getFluxSaturation`, `getFlux`, `drainFlux`, `addFlux`, called by method handle; no code copied), the public capability `api.essentia.EssentiaCapabilities.STORAGE` and the signatures of `IEssentiaStorage.contents`/`extract` and `AspectList.totalAmount`/`aspects` (same, by method handle), `thaumaturge:physical_flux`, `thaumaturge:unsafe_landing` and `thaumaturge:flux_scrubbable` (our own datagen lists Feedback machine blocks in it), written as our own JSON that loads only under `neoforge:mod_loaded`; and, for material compat, its item ids (`thaumaturge:cluster_*`, `thaumaturge:rare_earth`, `thaumaturge:fabric`, `thaumaturge:mirrored_glass`) and common-tag names (`c:gems/quicksilver` and the like) named in `accepts` of our own material files, read only for intent about what each thing is. The public item capability `EssentiaCapabilities.CONTAINER` with the interface `IItemEssentia`, and that `AspectIndex.of(ItemStack)` asks it first, plus `AspectList`, `AspectInstance` and `Aspects.resolve` (compiled against its API classes built locally and never shipped, as `compat/thaumaturge/api` does; our modular items answer the capability read-only with aspects from their own materials). For research and crafting (2026-12-01): the `research_entry` datapack format, the Arcane Workbench recipe formats (`thaumaturge:arcane_workbench_shaped`/`_shapeless`, `research` gate, `crystals`), its research entry ids as parents, its item ids used as ingredients, and the narrative voice of its book, read from its English text so our own entries could be written to match (no sentence copied). *Rejected:* its code, assets, textures, translations and every aspect value (ours come from our material figures and our own pins) Thermal hooks (2026-12-03, `mixin/thaumaturge/CrucibleHeatMixin`, `ThaumatoriumHeatMixin`): class and method names, the heat tag test, the Crucible's `heat` count and the Thaumatorium's `work` call as injection points; nitor ids tagged as flame. Bellows hook (`mixin/thaumaturge/ArcaneBellowsMixin`): class name and `boostFurnace`. |
| **Ars Nouveau** (Bailey Holl) | All Rights Reserved from commit `838e8ed1` (2026-11-27); code LGPL-3.0 through 5.13.5; assets ARR; the owner gave permission for compatibility; read at 5.14.0, commit `a407067`, compiled against a local copy of the 5.13.3 release jar (`libs/`, never committed, never shipped) | **No** | Compatibility only, no dependency; every Ars type is in `compat/ars/api`, reached by reflection when the mod is loaded, and the Source capability by method handle (`compat/ars/SourceAccess`). *Taken (interop only):* the public Source capability `ars_nouveau:source` and the signatures of `ISourceCap.getSource/getSourceCapacity/extractSource`; the spell-resolve capability `BLOCK_SPELL_RESOLVE_CAP` and `IResolveListener` (the Spell Receiver); the `AbstractEffect` extension points, `GlyphRegistry.registerSpell` and the glyph id and lang-key conventions (the Glyph of Gauge); the `ars_nouveau:glyph` recipe format; the guide book's `ReloadDocumentationEvent`, `DocEntryBuilder` and `DocumentationRegistry.registerEntry`, with its plain manual voice as a style to match; the `ars_nouveau:armor_perks` component, `ArmorPerkHolder`, the perk interfaces and the two mana attributes, with the figures of `AnimatedMagicArmor.getDefaultAttributeModifiers` (30 a tier, 1 a tier) as interoperating numbers; `EnchantmentRecipe.doesReagentMatch` as an injection point; item, block and entity ids named in material files and tags; the damage-type ids. *Rejected:* its code, assets, translations and textures, its Source network search, its armour class, copies of its armour models (a converted piece is drawn by Ars's own renderer from the installed mod, `client/item/GearModels`), set bonuses by item identity, its mana, and every spell value For the spell guns (read at the same commit): `SpellBow`'s scribing methods called on Ars's own item, `SpellResolver` casting and cost calls, `ScribesTableInteractEvent`, `SpellModifierEvent`; its bow class, projectile entities and discount interface rejected. |
| **Ars Nouveau glyph tablet** (Bailey Holl) | Assets All Rights Reserved. The Ars Nouveau team's view, given on their Discord to the author (2026-12-03): a mod that extends Ars Nouveau may read and build on its code and rework its base assets for its Ars Nouveau features | Yes, for Ars Nouveau features only | *Taken:* the glyph tablet and its rim colours, reworked as the base of `textures/item/glyph_*.png` (source `art/ars_glyphs.px.js`). Every symbol is original |
| **Immersive Armors** (Luke100000) | GPL-3.0; read on the `1.21.1` branch, commit `9633cd8` | Code yes; assets no | No dependency. *Taken (design only, 2026-12-28):* raised cut-out layers for small details and tilted plates standing off the body on worn armour (`client/item/GearGeo`). *Rejected:* its fixed named sets, decorative gears and items, capes, and all code, models and textures. |
| **GeckoLib** (Gecko) | MIT; compiled against 4.9.6, never shipped | Permissive | Optional, no runtime dependency. *Taken (interop only):* `GeoRenderProvider`, `GeoArmorRenderer` and the order its armour hook calls them in (`compat/geckolib/GeoWorn`), and `ItemArmorGeoLayer.preRender` as an injection point. *Rejected:* its internal hook, code and assets |
| **Iron's Spells 'n Spellbooks** (iron431) | All Rights Reserved; its licence permits modpacks and code that uses it as a dependency (addons, datapacks); read at the `1.21` branch, release 3.16.3, compiled against a local copy of that jar (`libs/`, never committed, never shipped) | **No** | Compatibility only, no dependency; Iron's types appear only in `compat/irons/api`, reached by reflection when the mod is loaded. *Taken (interop only):* the attribute ids `max_mana`, `mana_regen`, `spell_resist` (read by registry id), the public events `SpellPreCastEvent`, the player's `MagicData` mana and `Utils.serverSideCancelCast`, the item ids (`mithril_ingot`, `mithril_scrap`, `arcane_essence`, `magic_cloth`) named in material files, the armour item ids it converts, and the damage-type ids. *Rejected:* its code, assets, translations, spell values, its mana economy and any max-mana lining *Also taken (interop only, 2026-12-02):* the ids of hellrazor, misery, boreal blade, twilight gale, legionnaire flamberge, infernal sorcerer chestplate and tarnished helmet; spell ids and the levels those weapons hold; `SpellRegistry.getSpell`, `ISpellContainer.createImbuedContainer`/`set`, `ThrownSpear`, `ImmolateEffect.addImmolateStack`. Abilities run as Iron's own code; attribute figures are Feedback's. *Rejected:* re-implementing any spell or effect. Thermal hook (2026-12-03, `mixin/irons/AlchemistCauldronHeatMixin`): the cauldron class name, `isBoiling` and the brewing time in `serverTick`; (2026-12-27, `mixin/irons/BloodCauldronHeatMixin`, checked against the 3.16.5 jar) `BloodCauldronBlock.attemptCookEntity` and its campfire test, which is rejected, and the intervals in `BloodCauldronBlock.entityInside` and `ServerPlayerEvents.onLivingTick` (`mixin/irons/CauldronBloodingMixin`). For the spell guns and the nuclear school (read at release 3.16.4 source, built against 3.16.3): the spell, school, attribute and damage APIs, `ISpellContainer`, `MagicData`, cooldown and mana calls, `SpellBook`, `StaffItem` and `UpgradeOrbItem` as base classes, spell ids in our tags, the rune and upgrade-orb recipe layout; none of its spells, figures, art or code copied. Worn looks (2026-12-28): a converted armour piece is drawn by Iron's own renderer from the installed mod; the class and method names of `ArmorCapeLayer` as an injection point and `IDisableJacket`; no model or texture copied. |
| **Iron's Spells 'n Spellbooks art** (iron431) | Assets All Rights Reserved. The author checked with Iron's (2026-12-03): using its assets is okay for compatibility | Yes, for Iron's Spells features only | *Taken:* the netherite spellbook sprite, greyed and split into cover, page and bookmark tint layers (the bookmark slimmed), as the base of `textures/item/modular/spellbook_*.png` (source `art/irons_book_base.py`). The corner fittings, emblem and shape layers are original. *Also taken (2026-12-03, for the staff and worn spellbook):* the lightning rod staff model's shaft, pommel and block head measures and display transforms, and the head shapes of the artificer cane, ice staff, blood staff and graybeard staff, redrawn as boxes in `client/item/StaffRenderer`; the hip placement of `SpellBookCurioRenderer` (`client/item/CurioRenderers`). *Also taken (2026-12-03, for the 3D spellbook):* the iron spellbook's 64 px model sheet, greyed with its fittings flattened (`textures/item/spellbook/book.png`), and the board, spine, page and open-leaf boxes, UVs and display transforms of `template_spell_book_model` and `template_spell_book_model_open` (`art/spellbook_model.py`, `models/item/spellbook_3d/`); the shape boxes and addons are original. *Rejected:* its staff textures and model files, and its figures |
| **Ars 'n Spells** (otectus) | GPL-3.0 | Interop names only | No API and no dependency; no class of it is called. *Taken:* its config key `mana_unification_mode` and mode names (`iss_primary`, `ars_primary`, `hybrid`, `separate`, `disabled`), read from its config file as text; that it counts any `irons_spellbooks` mana modifier as native gear, so Feedback's linings are plain Iron's attribute modifiers with Feedback-namespaced ids. *Rejected:* its mixin approach to the unified pool and its ceiling guard; no code taken |
| **Goety** (Polarice3; the Vivideru 1.21.1 port) | MIT for `com/Polarice3/**` and the upstream resources; Vivideru's own additions are All Rights Reserved and were not read (read at port `3.2.3`, commit `10e104d`) | **No** | Optional compat, no dependency, no compile-time link. Reading permitted for the MIT part. *Taken (interop only):* item ids (`goety:cursed_ingot`, `dark_ingot`, `pale_steel_ingot`, the metal blocks, the dark and black iron and cursed knight and paladin armour, `dark_*` tools, `magic_emerald`) named in our own material files, recipe and tag names, damage type ids listed in our own tags, the `goety:ritual` recipe format (`craftType`, `ritual_type`, `activation_item`, `soulCost`) for our own recipes, the counts and ranges of the forge, magic and geoturgy ritual structure tests (re-run over block tags), the names and signatures of `SEHelper.getSoulGiven` and `increaseSouls`, `LichdomHelper.isLich`, `CursedCageBlockEntity.getSouls`, `getItem` and `decreaseSouls`, `ITotem.increaseSouls`, `currentSouls` and `maximumSouls` (all called by method handle), the event class names `StartMagicEvent` and `CastMagicEvent`, and the names `SEHelper.soulDiscount`, `RitualRequirements.getStructures` and `BrewCauldronBlockEntity.checkFire` as mixin injection points; the Cursed Cage contract (a consumer reads the block below it). *Rejected:* its code, assets, textures, translations, the `ISoulDiscount` and `ISoulRepair` interfaces on a Feedback item, soul repair, persist-through-break armour, the vanilla-class structure tests, and every figure (ours come from our material files) *Taken since (design, MIT `com/Polarice3/**`, Copyright (c) 2023 Polarice3, 2026-12-02), over what is rejected above:* the Blade of Ender hop, sprint charge, rests and void marking, the full-swing void slash and scythe slash, sapping, the hammer smash reach and the Bonehead pull reach; entity and effect ids, the slashes' saved keys, `ScytheSlash#setDamage`. *Rejected:* damage figures, souls per hit, the slash base class derived from Iron's. `mixin/goety/CauldronFireMixin` replaces `checkFire`'s block class test with the temperature that reaches the cauldron, and scales `heatTime` and `drainSouls` in `tick` by it; `mixin/goety/CauldronScaldMixin` does the same to the `hurt` call in `BrewCauldronBlock.entityInside`. `mixin/goety/BurrowingHeatMixin`: `breakBlocks`, its argument order, drop and recipe lookups. Servant hooks (`mixin/goety/*Servant*Mixin`): the two servant classes, their furnace goals, `isFurnace`, `canSmelt`, `canCook`, `smelt`, `setFurnaceLit`, `MobFurnaceGoal.furnace`. Weapon hooks (2026-12-27, `mixin/goety/*ServantWeaponMixin`, `SwordFocusMixin`, `SwordProjectileDamageMixin`, checked against the 3.2.4 jar): the four servant classes, `mobInteract`, `isMainWeapon`, `SwordSpell.conditionsMet` and `SpellResult`, `SwordProjectile.onHitEntity`; its item-class tests and default damage rejected. While checking, the bytecode of Vivideru's `WeaponDamage` was looked at to learn which figure a thrown sword uses; none of it is used. For the foci and soul channeler (`com/Polarice3` only, compile-only against the release jar in `libs/`): `MagicFocus`, `IFocus`, `ISpell`, `Spell`, `IChargingSpell`, `SpellStat`, `SpellType`, `WandUtil.getStats`, `SEHelper`; ritual recipe format; focus ids in our tags. No addon studied; patching its school enum rejected. *Also taken (compiled against, nuclear ghouls and foci):* the `ZombieServant` and `Summoned` servant classes extended, `ZombieServantRenderer` and the `ModEnchantments` focus enchantment keys. *Rejected:* its summon spells and its art for them. |
| **Minecraft Comes Alive Reborn** (Luke100000 and contributors, `net.conczin.mca`) | GPL-3.0; read at the `1.21.1` branch, commit `1349336`, and the 7.8.4 release | **No** | Optional compat, no jar shipped; compile-only against a local release jar for the Townstead package alone, reflection everywhere else; Feedback is GPL-3.0 as well. *Taken (interop only):* item, entity and block ids (`mca:rose_gold_ingot`, `rose_gold_dust`, `rose_gold_block`, the baby items, the villager and zombie villager types) in our own material, tag and thermal-row files; the `building_types`, `gifts` and `tasks` data formats for our own files; class and method names reached by reflection (`VillagerEntityMCA`, `VillagerBrain.getMemories`, `getMemoriesForPlayer`, `Memories.getHearts`, `modHearts`, `CriterionMCA.BABY_SMELTED` and `BABY_SIRBEN_SMELTED` with their `trigger`, `InteractScreen`'s `villager` field, `VillagerLike.asEntity`, the `gui.button.trade` key); as `@Pseudo` mixin points the `interactAt` method of the villager, `Chore#matchesTool` and `BreedableRelationship#handleDynamicGift`; that method's gift formula (`pow(figure, 1.25) * 2`), its gift type ids (`swords`, `hoes`, `shovels`, `pickaxes`) and the `GiftType(Item, int, ResourceLocation)` constructor, so a hafted tool is priced on the same scale. *Rejected:* its item-class tests for a gift, its code, assets, textures, translations, trade offers, building scan, chore design, village reputation and its furnace mixin (the baby smelting advancement is fired by our own vessel hook instead). |
| **Townstead** (AetherianArtificer, `com.aetherianartificer.townstead`) | GPL-3.0; read at commit `b1fa0a44` (0.8.2) | **No** | Optional compat, compile-only against a local release jar that is never committed or shipped; Feedback is GPL-3.0 as well. *Taken (interop only):* block and item tag ids, the workstation, building type, career provider, work job and consumable data formats, the station adapter, supply line and product kind signatures, its public work query API. *Rejected:* its assets and text, its temperature model, and stations that swap items by recipe list; `profession.json` for the Cook and the Climatologist and seven building type files are replaced with the same data plus Feedback. No code or asset is copied. |
| **Mca x Tacz Compat** (`nam001102/mcaxtacz`, CurseForge 1734151, Sluggy1001) | Conflicting: the repository's build file says All Rights Reserved and carries no LICENSE file; the CurseForge page says MIT. Author ruling 2026-12-19: the CurseForge page is authoritative, so MIT | **Design only; nothing copied** | Preserve the notice, state the origin. Read at its default branch for the village guards' gun use (2026-12-19). *Taken as design:* a guard shoots in bursts then pauses, the player hands a gun and rounds over by right-click, a guard out of rounds takes rounds from a container, a gun-bash is allowed (site comments: `weapon/GunUse`, `compat/mca/GuardGuns`). *Rejected:* a free magazine on handover, its tick-event driver with wall-clock timers and static per-UUID maps, snapping the body's rotation, erasing the walk target, a fixed 48-block range, no line-of-sight or friendly-fire check, chat spam, a gun that does not drop, TACZ ids, all code and assets. |
| **Fallout** (Bethesda), super mutant | Not read: no asset opened; pictures shown by the author | **No** | Design only, a homage by name: yellow-green mottled hide, heavy muscle, a grimace and scrap gear, drawn as our own pixels and boxes (`compat/goety/api/SuperMutantModel`). Nothing copied, assets never. |
| **Mutant Creatures** | Not read: no source, jar or asset opened | **No** | Design only, as a player knows it: the mutant zombie's ground slam and getting up unless burned, followed by the super mutant (`compat/goety/api/SuperMutant`), and the general hulking silhouette from a screenshot, built as our own boxes (`SuperMutantModel`) with a retiled vanilla skin. Nothing copied, assets never. |
| **Malum** (SammySemicolon) and **Lodestone** | Malum: declared LGPL-3.0-or-later, but the released 1.8.2 jar states All Rights Reserved; Lodestone: LGPL-3.0 as declared, not read | **No** | Optional compat, no dependency, no compile-time link. Interop names only. *Taken:* item ids (`malum:soul_stained_steel_*`, `hallowed_gold_*`, `malignant_pewter_*`, `block_of_*`, the nine `*_spirit`, `arcane_charcoal`) named in our own material files, damage type ids listed in our own tag, and by method handle (`compat/malum/MalumCompat`, the one class to swap for 1.9.0) the attachment `MalumAttachmentTypes.LIVING_SOUL_INFO` and `LivingSoulData.setExposed()`, `shouldDropSpirits()`, `isSoulless()`, `MalumAttachmentTypes.SOUL_WARD` and `SoulWardData.getSoulWard()`, the events `ModifySoulWardPropertiesEvent` (getters and setters of the two absorptions) and `SetupMalumCodexEntriesEvent`, the codex classes `HeadlineTextPage`, `TextPage`, `PlacedEntryAcceptor` and `ProgressionEntryObject.setIcon`, `FurnaceAccelerationRiteEffect.applyEffect` as an injection point, the `malum:spirit_infusion` recipe format and the codex lang key pattern. *Rejected:* its code, assets, textures, translations, the `malum:soul_shatter_capable_weapon` item tag (a tag would give every modular build the effect), its spirit, rite, soul ward and codex systems, and every figure `mixin/malum/SmeltingRiteMixin`: class, `applyEffect` and its recipe lookup. |
| **Twilight Forest** (Team Twilight) | LGPL-2.1 (read at branch `1.21.1`, commit `9892452`; release 4.8.3345) | **No** | Optional compat, no dependency, no compile-time link. *Taken (interop only):* item, block, tag and damage type ids named in our own data; the class, field and method names of its fiery tool loot modifier, fire jet, drying rack, ice bomb and cinder furnace, `ToolEvents`, `CharmEvents` and upper goblin knight as injection points (`mixin/twilightforest/`), its giant dig attachment by name (`compat/twilight/GiantDig`); behaviour and figures of its gear abilities, written afresh (`compat/twilight/TwilightPerks`). *Rejected:* its smelting swap, fixed drying time, and cinder logs buying speed and output. No code or asset copied. |
| **Occultism** (klikli-dev) | MIT (code, `LICENSE`; read at `version/1.21.1`, commit `1ff75fa`). `THIRD_PARTY_NOTICES.md` lists other terms for some parts; assets never copied | **Yes** | Optional compat, no dependency. Permissive. *Taken (interop only):* item, entity and recipe ids named in our own JSON under `neoforge:mod_loaded` (`forms` and `accepts` of materials, ritual ingredients, mob tags); the `occultism:ritual` recipe format and the generic `occultism:ritual_dummy/custom_ritual_craft` item for an addon ritual; the names of `getUsedItemTypes`, `getMaxItemTypes`, `getLinkedStorageController` and the protected `usedTotalItemCount`/`maxTotalItemCount` fields, read by reflection for the Matrix Tally (no compile dependency); the public data component `occultism:otherworld_tool_tier` (set by registry lookup on a modular tool with an iesnium part); the recipe paths of its netherite dust smelting and blasting rows, overridden with a false condition. *Rejected:* its item-identity checks for the iesnium pickaxe and knife (not hooked), type-count storage as a model for the Warehouse, miner ore generation, ritual crafting for technological items, all code and assets. The Dictionary of Spirits entries are our own JSON in Modonomicon's format, loaded under its `load_condition` (see the Modonomicon row) `mixin/occultism/SmelterJobMixin`: `SmelterJob` class, `update`, `onInit`, `itemsToPickUp`, `SpiritJob.entity`, spirit entity ids. `compat/ForeignCampfires`: the `spirit_campfire` block id and the fact that it is a vanilla campfire block. |
| **Botania** (VazkiiMods and contributors; official `1.21.1-porting` branch) | Botania License (`LICENSE.txt`): attribution, no charging for distribution, copyleft on used code and assets, API code only verbatim | **No** | Optional compat, no dependency. Source, data and lexicon read at commits `1c06e13` and `21fd12a` (reading allowed by author ruling 2026-12-01). *Taken (interop only):* the capability id `botania:exoflame_heatable`, the interface name `ExoflameHeatable` and its four method names, answered through a reflective proxy (the furnace handler and its figures rejected); item, block, entity, advancement and tag ids named in our own JSON under `neoforge:mod_loaded` (`forms` and `accepts` of materials, mob tags); the mod's recipe-type names and formats as reading notes. *Rejected:* its code, assets, lexicon text, recipes and every figure (ours are authored); the API code is neither copied nor compiled against so far. Bellows hook (`mixin/botania/ManatideBellowsMixin`): class name, `commonTick`, the `moving` stroke field. `mixin/botania/MoltenCoreRodMixin`: class, `onUseTick` and its recipe lookup. |
| **Relic weapon sprites** (Iron's Spells 'n Spellbooks, Goety, The Aether, Botania, Malum, Ars Nouveau) and the **GregTech CEu Modern** crowbar | As their own rows; the Aether's assets and GregTech's (LGPL-3.0) were only looked at | Design only | Looked at for silhouette and colours when drawing the relic heads `textures/item/hafted/head_*_relic_*.png`, `textures/item/hafted/solid/hammer_relic_*.png` and the pry bar head. Every pixel is our own (sources `art/derive/*.json`, `art/hafted_solid.py`); nothing copied |
| **Modonomicon** (klikli-dev) | MIT (code; read at `version/1.21.1`) | **Yes** | Permissive. *Taken:* the entry and page JSON format and the `load_condition` / `modonomicon:entry_read` condition names, read from its `BookDataManager` to confirm that an entry file under another mod's book namespace is merged and that `neoforge:conditions` is not read (its own `load_condition` is). No code or asset copied. |
| **Hex Casting** (petrak@ / FallingColors; `hexcasting`) | MIT (`LICENSE.txt`); read at `1.21` branch, commit `b6d35d68` | **Yes** | Permissive. Data only so far: item and block ids, tags (`hexcasting:slate_blocks`, `edified_logs`, `edified_planks`) and the recipe shape of `directrix/empty` are named in our own data (materials `slate`, `edified`, the amethyst forms, the directrix override). No code, no asset taken. *Taken:* action, mishap and circle-component conventions as design for the unbuilt desk (Java waits for 0.12). *Rejected:* patterns that read machines directly, a mid-cast program step, a media energy bridge |
| **Apotheosis, Apothic Enchanting, Apothic Attributes, Apothic Spawners, Placebo** (Shadows-of-Fire; `apotheosis`, `apothic_*`, `placebo`) | MIT code (assets All Rights Reserved: none copied; the raven table's model and name are referenced by id from the installed mod); read at branch `1.21`, commits `84e27e7`, `eebc552`, `d596c09`, `fa52d69`, `c3646b6` | **Yes** | Permissive. Interop only, by registry id and reflection with no compile-time dependency: component ids, `EnchantmentTableStats.gatherStats`, `InfusionRecipe` lookups and assembly, `ReactiveSmithingRecipe.onCraft`, `EnchLibraryTile.getLevelsMap`, the `loot_category` registry and `LootCategory` constructor, `GetEnchantmentLevelEvent` for virtual levels, item and recipe ids. Data files override or disable some of their recipes under load conditions. No code or asset copied; our raven table parents `apothic_enchanting:block/raven_enchanting_table` and uses the lang key `block.apothic_enchanting.raven_enchanting_table`, both loaded from the player's own copy. *Taken:* the gun affixes and gems (their ranged and melee affix and core gem data files re-pointed at `feedback:gun`, values kept), the affix loot controller call, the room-stat model (Eterna, Quanta, Arcana, Clues, blacklist), the infusion requirements, the smithing reaction hook, the library level map. *Rejected:* their random table roll (our sigil game stays), lapis cost, sized-upgrade smithing, vanilla enchantments on modular gear, their menus and their salvage of vanilla gear |
| **Inventory Sorter** (cpw) | GPL-3.0 (read at its 1.21 line, commit `1e95ce1`) | Yes | Interop only: the `containerblacklist` IMC message protocol (a menu type id) is sent for Feedback's role-slot screens, and a mixin into `InventoryHandler.ItemStackComparator.compare` lets near-identical food merge in a sort; no code copied, no assets. *Rejected:* its first-seen-stack merge result (both stacks take the worse food state instead), a mixin into its stack-key hash and its move-matching check |
| **Inventory Profiles Next** (blackd) | AGPL-3.0 (read at `all-in-one`, commit `a0b16d9`, with the author's explicit permission) | No | Design only, nothing copied, no assets. *Taken as design:* a per-menu declaration of storage against everything else, and a thin adapter per sorter over it (`compat/MenuRoles`); the folder (`config/inventoryprofilesnext/integrationHints/`), flat class-name JSON shape and `ignore` field of its hint files, written as generated output (`compat/ipn/IpnCompat`). *Rejected:* its default (an unknown menu is sortable storage), class-name JSON as the primary mechanism, vanilla stack math as the sort basis, its annotations as a compile dependency and its hint table for other mods. |
| **LambDynamicLights** (LambdAurora) | Lambda License (custom; not on the adaptable list; read at branch `1.21`, commit `c2e10b8`, with the author's explicit permission, design only) | No | Design only, nothing copied, no assets. Compile-only dependency on its published API jar (unpacked from the mod's jar into `build/`, never committed or shipped), loaded behind a mod-loaded check (`compat/lambdynlights`). *Taken as design:* an integer light level 0 to 15 per stack over every equipment slot and dropped item entities; the legacy static entity handler registration. *Rejected:* its item JSON match (a flat rate: a cooled ingot would glow like a hot one), its initializer entrypoint, colour (it has none). |
| **Iris** (IrisShaders) | LGPL-3.0 (read at its 1.21.1 branch, commit `12ea3bf`) | Yes | Interop only: the public `IrisApi.isShaderPackInUse` is called by reflection so the plain flame is drawn under a shader pack; no code copied, no assets. *Rejected:* its `SkipList` (internal, not API), mixin overrides, `IrisItemLightProvider` |
| **Legendary Survival Overhaul** (sfiomn; 1.21.1 NeoForge build, Modrinth `AZzEduN3`) | Unclear: Modrinth jar and `gradle.properties` say MIT, CurseForge says All Rights Reserved, its repository holds stock Forge MDK licence text; treated as free by the author's ruling 2026-11-23, to be changed if the author of LSO objects | **No** | Interop only: compile-only against its public `api` package (`ModifierBase`, `ThirstUtil`, `TemporaryModifierGroupEnum`) and its `AttributeRegistry` and `TemperatureModifierRegistry`, and its `thirst/blocks` datapack format; a Feedback modifier is added to LSO's modifier register so its body temperature follows Feedback's room. No code or assets copied. *Rejected:* its thermometer and canteen items, wetness and body damage `mixin/lso/ThermalBlockEntityMixin`: `AbstractThermalBlockEntity`, `CoolerBlockEntity` and `isLit`. |
| **Serene Seasons** (TheAdubbz) | All Rights Reserved (public API only, no code read) | **No** | Interop only: the public `SeasonHelper.getSeasonState(level).getSeason()` is called by reflection to shift the Overworld's ambient temperature by season; nothing copied. *Rejected:* its snow/rain temperature offset (internal, not API) |
| **Xaero's Minimap** (xaero96) | All Rights Reserved, closed source (jar published for other mods on the author's Maven) | **No** | Interop only: the public jar's waypoint chain (`BuiltInHudModules.MINIMAP` to `WaypointSet.add(Waypoint)`, 6 classes) was read as signatures with `javap` (no source exists to read) and is called by reflection from the client so a survey reading can be pinned; nothing copied or bundled. *Rejected:* its GUI, rendering and io internals |
| **Applied Energistics 2** | LGPL-3.0 (`appeng/api` MIT; textures and models CC BY-NC-SA, none used) (read at its 1.21.1 branch, commit `67d2a9b`) | Yes | Design and tag names only: the common tags AE2 publishes (`c:gems/certus_quartz`, `c:gems/fluix` and their dust tags) are what the two conditional materials accept; its key-type and cell extension points were read and none built. *Rejected:* a custom gas key type (experimental API), ME network logistics, all AE2 assets |

**Assets are a separate question and the answer there is still no, universally.** Create's are
All Rights Reserved. GregTech's are third-party resource-pack imports (Gregtech: Refreshed,
ZedTech, TecTech) carrying their own terms. No texture, model or sound from any of them may
be used here, ever, whatever their code licence says.

Nothing in this repository is currently adapted from any of them. Every entry below records a
design debt, not copied code — which is worth keeping true, and worth noticing if it stops
being true.

## Create

Parts of Feedback's rotation network are derived from **Create**, specifically the
algorithm in `RotationPropagator` and `KineticNetwork` — source ownership, network
overpowering, conflict handling and the flicker counter. The code is rewritten rather
than copied, but the design is theirs and the debt is real.

Create's **code** is MIT licensed. Create's **assets** (everything under
`src/main/resources/assets/`) are *All Rights Reserved* — **no texture, model or sound
from Create may be used in this project, ever.**

Reference checkout lives outside this repository at `../Create-reference`
(branch `mc1.21.1/dev`). It is reference material, not a dependency.

The crosshair HUD (`client/AimHud`, 2026-11-11, read at commit `4148fd8`) takes its design from
Create's Engineer's Goggles overlay (`GoggleOverlayRenderer`): a GUI layer that checks the
crosshair's target each frame, a card offset from the crosshair's centre and clamped in view, and a
short slide in when it appears. **Rejected:** building the card from the client's block entity
every frame (a reading here is one click composed on the server, held while aimed), the goggles'
item gate, the tooltip-box look (a dial is drawn instead), the per-frame list and colour
allocation, and the value-settings screen's mouse warp. Create draws no line to the cursor while
linking, so the link line has no source. Nothing copied.

```
MIT License

Copyright (c) The Create Team / The Creators of Create

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

## TerraFirmaCraft

**EUPL-1.2 — adaptable, but only through Article 5, and the election must be recorded.**

EUPL-1.2 is strong copyleft: adapting TFC source obliges the derivative to be released under
the EUPL *or* under one of the Compatible Licences its Appendix lists. GPL v3 is on that list
— see `LICENSING.md`.

So the route exists, and it has a condition attached: relicensing a EUPL derivative to
GPL-3.0 is an **election this project makes**, and it should be traceable to the file that
prompted it rather than assumed globally. Nothing here has needed it yet.

Everything below was taken before that route was open, and is therefore what was never
copyrightable in the first place: the **ideas** — that an item's heat is best stored as a temperature plus
a timestamp and computed lazily, that forge colours make the right adjective scale, that
fuel is data rather than code. Those are read, understood, and then written from scratch
against this mod's own model, which is a materially different thing from adapting source.

Concretely, what TFC informed, with the reasoning recorded at each site:

- `ItemHeat` — the stamp-and-timestamp approach to workpiece heat. Arrived at
  independently here and then **confirmed** by TFC's `HeatComponent`, which stores
  `(capacity, lastTemperature, lastTick)` for the same reason. Convergence on an
  obvious-in-hindsight solution, not derivation.
- `Heat.cooled` — cooling switched from exponential to **linear** after reading TFC's
  `HeatCapability.adjustTemp`. See that method's own note for why; it is a game-design
  argument, not a physics one.
- `Readout.temperature` — the band structure and the idea of a **maximum visible
  temperature** come from TFC's `Heat` enum. The bands themselves are re-derived from
  blacksmithing colour references rather than copied, and the count and boundaries differ.
- `Fuel` / the former `fuel/` datapack table — the shape `(ingredient, duration, temperature)`
  was TFC's `Fuel` record. Retired 2026-10-20: the figures (duration, temperature) now sit
  in each material's `combustion` block and the ingredient key is gone (mechanics 5.7).
- Melting and casting, as a two-step split (item heats to a fluid in a vessel's tank; the
  fluid cools in a mold item back to a solid) — read from TFC's `CrucibleBlockEntity` /
  `HeatingRecipe` / `CastingRecipe` / `IMold`. Idea only, not code: `ThermalProcess`
  gained an optional fluid result rather than copying `HeatingRecipe`, because melting
  turned out to already be the same question `ThermalProcess` answers (see
  `ThermalProcessCategory`'s own doc); the mold reuses this mod's existing `ItemHeat`
  rather than TFC's separate `IHeat`/`IMold` capability pair. `Casting` stays its own
  table rather than folding in, for reasons recorded at its own class doc.
- **Alloying** (`process/AlloyRange`, `AlloyRecipe`, `AlloyTable`, `AlloyMix`; bronze and
  brass) — the ratio-window shape, where an alloy is defined by an acceptable composition
  range per metal rather than a fixed recipe, is TFC's `AlloyRange`/`AlloyRecipe`/
  `FluidAlloy`. Idea only, not code: Feedback's version is written fresh against its own
  table conventions (a plain `Codec`, no `StreamCodec`, matching `Casting`'s own
  "no JEI card yet, server-only" reasoning rather than TFC's networked, JEI/EMI-integrated
  version). What was *not* taken: TFC lets an unmatched mix sit as a generic "unknown
  alloy" fluid with its own stats; Feedback's `AlloyMix#resolve` reports empty instead,
  because an unnamed fluid with a fabricated stat block would mean inventing a fifth
  material the roster doesn't have, where "nothing pours out yet" needs nothing new at all.

TFC's **assets** are, as with Create, not ours to use. The molten-metal fluids' own
placeholder textures are vanilla's lava textures, tinted — never TFC's or Create's.

Reference checkout lives outside this repository at `../TFC-reference`. It is reference
material, not a dependency, and it must never become one without the licence question
being settled first.


### Ore vein distribution (2026-11-17)

Read on `1.21.x` at commit `8dbb10c7` (`world/feature/vein/`: `VeinFeature`, `IVeinConfig`, the vein configured features and the per-biome vein tags), for how ore deposits are chosen, gated by host rock and biome, and signposted. Nothing copied; `OreVeinFeature` carries the site comment.

**Taken as design, written from scratch:**

- Host rock as a gate on where ore may sit (here the `host` and `deepslate_host` block tags in an `OreVein`, which already existed; confirmed, not derived).
- The depth gate on indicators: only a vein whose top lies near the surface shows a sign (`indicator_depth`; compared with `outcrop`, no change needed).

**Rejected, and why it matters:**

- **Per-chunk selection at 1/`rarity` with no budget.** A deposit type is rolled independently of every other. Feedback draws a fixed number of vein slots per region and picks among deposits by weight, because a budget is what makes abundance relative, derivable from a material figure, and scalable by province.
- **Host maps keyed by literal block id** (ore state looked up from the rock block). Feedback keeps tags and properties, so another mod's stone works.
- **Biome allow-list tags** (a biome includes the tag listing the veins allowed there). Feedback's biome influence is a factor on a deposit's weight, continuous and per deposit.
- **Hand-written rarity per file** and **surface, normal and montane copies of one ore.** Feedback derives weight from the material's `abundance` and spreads one deposit over a depth window.

**Not in TerraFirmaCraft at all, so invented here:** weighted slot budgets, ore provinces (`worldgen/Provinces`), companion deposits, and abundance-derived rarity.

### Catching a block up across an unloaded gap (2026-10-14)

Read on the `1.21.x` branch (the one matching the target version), per the standing rule:
`AbstractFirepitBlockEntity#onCalendarUpdate` and `HeatCapability#consumeFuelForTicks`.

**Taken as design, written from scratch:** the shape of burning fuel across a gap -- spend the piece alight first, then the stack in order, and hand back a remainder of unaccounted ticks, so a fuel that outlasts the gap leaves its piece partly burned and one that does not leaves the fire out. `FireboxBlockEntity#burnAcross` and the vessel's are that, over our own fuel figures (once a `fuel/` table, now material `combustion`).

**Not taken, and why it matters:**

- **The calendar.** TFC drives catch-up from a global calendar that players' clocks advance. Feedback has no calendar and does not want one: a block records the game time it was saved at and asks how long it was away on load. One `long` in its tag, no registry of tickables.
- **Cooling instantly.** When TFC's fuel runs out across a gap it extinguishes the fire and calls `coolInstantly()`, setting the contents to ambient outright. That is a cliff where the thermal model has a curve, and it throws away how long the fire was actually lit. Here the body relaxes towards the flame for the lit part of the gap and towards the room for the rest, in closed form (`Heat.relax`), so a crucible that was lit for most of the gap is warm and one that was lit for none is cold, and nothing has to be invented to say which.
- **Doing nothing while fuel remains.** TFC leaves temperature untouched when the fuel outlasts the gap. Ours relaxes it towards the flame, so a vessel left over a fire for ten minutes is hot, not frozen at the temperature it had when the chunk went.

## GregTech CEu Modern

**Read for design. LGPL-3.0, which is weak copyleft — and "weak" is about linking, not
about copying.**

This is the distinction that catches people out, so it is worth stating plainly. The LGPL
exists so that a closed or differently-licensed program may **link against** a library
without itself becoming LGPL. That permission is about *use across an interface*. It is not
permission to paste the library's source into your own tree: copied or adapted code is a
"modified version of the Library" under §2, and it carries the LGPL with it.

So the practical answer is the same as TerraFirmaCraft's — **write every line from scratch**
— but the legal route differs, and one genuinely different option exists that does not for
TFC: Feedback *could* legitimately take GTCEu as a jar dependency without relicensing. We do
not want that, for the same reason we do not depend on Create: this mod's point of departure
from GregTech is architectural, and depending on GregTech to describe it would be absurd.

That option is only on the table at all because Feedback is now GPL-3.0. While it was All
Rights Reserved, even the linking permission was unusable -- ARR and LGPL cannot be combined
in a distributed work. The relicence opened a door we have chosen not to walk through.

### What is worth studying, and why it is worth studying early

The cover system, the design behind `fitting/`. GTCEu
splits it three ways, and the split is the lesson rather than any individual class:

- `api/cover/CoverDefinition` — the registry entry. What kinds of cover exist.
- `api/cover/CoverBehavior` — one attached instance, which knows its **holder** and its
  **attached side**, and nothing else about the world.
- `ICoverable` — the host. What it means for a block to accept covers at all.
- `IIOCover`, `IUICover` — optional capability interfaces a cover opts into, rather than a
  base class that every cover pays for.

That last point is the one that maps straight onto this project. It is the same shape as
`Instrument`: declare a small number of things, and every existing display already knows what
to do with you. The reason to build it **before** a second cover needs it is the same reason
`Instrument` was built before the thermometer existed — a high fixed cost paid once beats no
fixed cost and a medium variable cost paid per feature, and the crossover is earlier than it
feels.

**Not called "cover."** GTCEu's cover is one shape: a sided I/O filter. Feedback needed three
that don't share a shape — a sided read-only `Sensor`, an unsided `Upgrade`, and a sided
addon-shaped `Adapter` that grants a second energy type — so the umbrella got its own name,
`Fitting`, rather than stretching GTCEu's word over a wider thing than it names there. See
`CLAUDE.md`'s `fitting/` row for the naming.

### Taken: ore as host stone plus tinted overlay

Ore look (2026-10-22, read at branch `1.21`, design only): GTCEu builds each ore model from a base-stone child and a greyscale overlay tinted by material colour. Feedback's `ore_layered` model does the same as a static two-element JSON, tinted by `FormTint`. **Not taken:** runtime-generated models in a dynamic resource pack, Registrate, emissive layer, icon-set enum, second tint layer (add when an ore needs two tones). No GregTech texture used. Overlays are cut from Mojang's own ore textures (user ruling, 2026-10-22) or generated by script.

### Taken: a hand tool that survives the craft

`item/HandToolItem`, `item/HandHammerItem`, `item/HandToolCrafting`,
`process/HandDeformationRecipe`.

GregTech's crafting-table tools are not a recipe type and not a special ingredient. A tool is
an ordinary ingredient matched by tag, and the entire mechanism is that its **crafting
remainder is itself, one point more damaged** -- `IGTTool#definition$getCraftingRemainingItem`
copies the stack, damages it, and returns it, so vanilla's own `Recipe#getRemainingItems`
does the rest. Feedback's Hand Hammer works exactly that way, on NeoForge's
`Item#getCraftingRemainingItem(ItemStack)`.

Design read, code written here. Nothing was copied; the file is nine lines of logic and the
shape is the borrowed part.

**Partly taken:** that hand tools are a *kind* of thing rather than a list of unrelated items.
GregTech's `GTToolType` is a real abstraction and it is right to have one. Feedback's version
is `HandToolItem`, a superclass declaring a strength, a sound and the durability rule, and the
recipe matches `instanceof HandToolItem`.

**Deliberately not taken:** the indexing apparatus around it. GTCEu addresses its nine tools by
a character symbol in a recipe pattern (`'h'` is a hard hammer) and matches them through
`craftingTags`, which is the right answer when tools appear as ingredients in dozens of
authored recipes and pure overhead when there is one dynamic recipe that accepts any of them.
Nor is there a registry of which tools perform which operations: a tool that does not strike
declares `0` St and is refused by the material's own hardness floor, so the strength is the
whole answer.

**Also taken, and then moved:** GregTech plays its tool's sound from inside
`definition$getCraftingRemainingItem`. Feedback plays it from `ItemCraftedEvent` instead --
same idea, but a side effect hidden in a getter that both logical sides call is a worse place
for it than an event that fires once when a craft actually happens.

**Deliberately not taken from TerraFirmaCraft either**, which solves the same problem with an
anvil block and a forging minigame. That is a much larger and much better mechanic than this
slice wants -- hand work here is meant to be *tedious*, not skilful, because philosophy 7
says automation makes a process practical rather than unlocking it. A hand route that was fun
would compete with the machine instead of motivating it.

The one thing Feedback does that neither does: the craft is **not** the finished product. A
blow adds `Fu` to the workpiece and hands the same workpiece back, so five crafts make a
plate and a sixth makes foil. GregTech's tool recipes are ordinary atomic crafts, which is
why theirs cannot overshoot and ours must.

### What was looked at and rejected

**Machine maintenance.** GregTech charges a flat chance of a fault per hour a machine runs,
repaired with a wrench and a duct tape. Considered as the model for Feedback's hammer wear
and declined, because it is a tax on *uptime* and carries no information: a perfectly built
line accrues it at exactly the same rate as a badly built one, so the only thing the player
learns from a maintenance fault is that time has passed.

Feedback's wear is the inverse and is deliberately unprecedented as far as either of us
knows. It accrues **only** on force that could not go into the work — a workpiece too cold to
move, a blow under the material's hardness floor, a drive geared past what the machine's
construction can take. A correctly built line therefore never wears at all, ever, and a worn
hammer is not a bill but *evidence*, pointing at a specific mistake the player can go and
find. That is the same thing this mod does everywhere else: consequence follows from the
physics being wrong rather than from a clock.

### Materials and form steps: the shape, not the code

Read: `api/data/chemical/material/` (`Material`, `PropertyKey`, `MaterialProperties`,
`MaterialFlag`) and `data/recipe/generated/WireRecipeHandler` on the `ref-1.21.1` branch.

**Taken as design:** a material is a bag of optional typed properties, null-checked by whichever
system needs one, so adding a figure costs nothing until something reads it. An item is a
*(form, material)* pair, and a recipe for a form is generated from a per-form rule applied to one
material scalar (`duration = mass * k` in theirs; `base + slope * hardness` in
`process/FormStep`). Written fresh as `process/Material`, `FormStep`, `FormTable`.

**Not taken:** the flag layer (`GENERATE_PLATE` and friends) -- a form exists for a material iff
the material lists an item for it. Their per-form rule is a Java handler; ours is data, so a pack
can add a form without code. Voltage/EU scaling, and recipes owned by a machine type.

### Ore worldgen (read 2026-10-22, ref-1.21.1 commit 23d7ee00)

Read: the ore definition (`GTOreDefinition`) and the vein generators. Nothing was copied; the
feature, record and table were written from the design.

**Taken:** the datapack-defined vein record with trimmed fields (density, cluster size,
height range, dimension filter, biomes, and a host rule for what it may replace; a per-chunk
`count` stands where theirs has a weight), and the density concept (a blob's chance per candidate
block to become ore, so a vein is lean or rich).

**Also taken (stance, 2026-10-22):** removing the vanilla ores from world generation wholesale and
generating the mod's own ore blocks in their place, as GTCEu does. Nothing copied; the vanilla
placed features are removed by a NeoForge biome modifier and the deposits are Feedback's own data.

**Not taken, and why:**
- The `ChunkGenerator.applyBiomeDecoration` mixin. Vanilla's placed feature and a NeoForge biome
  modifier reach the same step with no mixin to break on a Minecraft update.
- The grid of veins with cached blobs and a single weighted pick per layer. It lets a vein exceed
  a chunk; a graphite blob does not need that. Revisit if a deposit ever does.
- About fifteen per-stone ore prefix blocks. Feedback has stone and deepslate, two blocks.
- Bedrock-ore and fluid veins with depletion: depletion is a flat-rate wear, which Feedback rejects.
- EU-powered prospecting: a prospecting instrument here is a read-only reading, not powered by `Eu`.
- `OreProperty`-style tiering: a hard gate is a hardness comparison, never a number on the ore.
- The Veined, Geode, Dike and Cuboid generators: one blob shape in v1.
- Surface indicators: deferred (mechanics §9.5).

### The boiler and turbine

Read for `machine/boiler/` and `machine/steamengine/`, the mod's first bridge between two energy
types. The default checkout tracks the `7.5.3` tag, which targets 1.20.1; this reading was done
against the `1.21` branch instead (confirmed against `1.21.1` in its own `gradle/libs.versions.toml`
before reading, not assumed from the branch name), since Feedback targets 1.21.1 and the two
branches diverge in ways that matter for a multiblock/capability system. See `FTuning`'s
`--- the boiler ---` section for the full design account; the licence-relevant summary:

- **Taken:** `LargeBoilerMachine` and `LargeTurbineMachine`/`RotorHolderPartMachine` are already
  separate multiblocks joined only by a Steam fluid crossing hatches. Design read, not code —
  Feedback's boiler and engine are two ordinary block entities, not multiblocks, and the fluid
  crosses through NeoForge's `Capabilities.FluidHandler`, not a hatch. What carried over is the
  shape of the split itself: a boiler that only knows its own temperature and a consumer that
  only knows Steam, with nothing else in the middle.
- **Taken:** `LargeBoilerMachine#updateCurrentTemperature` gates steam production on the boiler's
  own temperature clearing a floor before draining water — the same shape as
  `FTuning.BOILER_WORKING_TU`.
- **Taken:** `RotorHolderPartMachine`'s asymmetric speed ramp (`SPEED_INCREMENT` up,
  `SPEED_DECREMENT` down, both flat, never snapping) needed nothing new on Feedback's side — it
  is the same momentum `RotationNetwork`'s inertia already provides for every other source, so
  the read confirmed a shape already built rather than adding one.
- **Not taken: EU as the output.** GTCEu's turbine produces electricity because everything in
  GTCEu eventually funnels there. Feedback's engine outputs `Su`/`Rpm` on a plain `RotationNode`
  — mechanical, full stop — because philosophy §10 says Mechanical never has to become Electrical.
- **Not taken (yet): the rotor as a physical, damageable item** (`TurbineRotorBehaviour`).
  Philosophy's "upgrades are physical components" independently wants exactly this, and it is
  deferred rather than declined — `FTuning.STEAM_ENGINE_CAPACITY_SU` is a flat number standing in
  for a rotor that does not exist yet, the same way `HAND_CRANK_CAPACITY_SU` once stood in for
  gearing before the cog existed to make it real.
- **Not taken (yet): the exploding boiler.** `feedback_philosophy.md` §14 already names this as
  good precedent for a genuine hard-gate consequence. Left out because nothing in Feedback's
  boiler can currently be over-restricted — there is no failure state to explode into, and
  building the punishment before the mistake it punishes is possible would be backwards.

### Electricity: design only, nothing built

Read for `feedback_mechanics.md` §6 (study of `GTValues`, `EnergyNet*`, `Insulation`,
`WireProperties`, `CableBlockEntity`, `TransformerMachine`, `NotifiableEnergyContainer` and the
recipe `EURecipeCapability` on the `ref-1.21.1` branch). No code adapted.

- **Taken as design:** voltage as a few named, geometrically spaced steps; energy as a
  `(voltage, current)` pair; cable loss as a flat voltage drop per block per amp (distance becomes
  a cost and voltage a lever with no resistance variable); a cable carrying its own temperature
  with excess load as the heat input; insulation as a separate layer that fails before the
  conductor; a transformer as a discrete step with voltage and current trading at constant
  product; caching routes until topology changes.
- **Not taken:** tier as the progression ladder (15 of them, every recipe keyed to one); EU as the
  denomination of every recipe, steam and fuel as EU payment, overclock by tier and the FE
  converter (the universal-currency chain, philosophy §10); explosion on over-voltage; a stored-EU
  buffer in every machine; nearest-first push routing as the model (its invisible starvation);
  item batteries as a tool-charging currency.

Reference checkout lives outside this repository at `../GregTech-Modern-7.5.3`. Reference
material, never a dependency.

**Slice 8 phase 1 (basic electronics), read 2026-10-23 on branch `1.21` for early-circuit design.**
**Taken:** component slots as property tags (a probe asks for a crystal by `piezo_coupling`, not
by id) and the yield-ladder idea (an instrument improves yield and unlocks nothing). **Rejected:**
circuit tier = voltage tier, the wafer/boule chain, SMD multipliers, the cleanroom gate, the
flat-fluid solder tax. No code copied.


### Taken: how a native KubeJS integration is shaped (2026-11-26, branch `1.21`, commit `ddc74f1`)

Read for design only; nothing copied, no assets. Taken as design: KubeJS as an optional soft dependency, its plugin discovered by a text file, KubeJS types kept in one isolated package, and a recipe schema declared per recipe type. Rejected: a startup registry event and Java material builders (Feedback materials are reloadable datapack JSON, so scripts write them with KubeJS's own data generator), Java class bindings (they would expose machine internals), and custom recipe components (Feedback recipes are plain codec JSON). Feedback ships its schema as KubeJS's data-only `kubejs/recipe_schema` JSON, so no plugin class and no compile dependency exist at all.

## MrCrayfish's Furniture Mod: Refurbished

Read for the data-link system's node/connection graph and select-then-connect tool
interaction (`control/data/`) — a link between two data-link endpoints is invisible, has no
block or entity in the world, and is made by right-clicking one endpoint and then another
with a tool. That whole shape is CFM-Refurbished's `electricity` package: `IElectricityNode`
(the capability a block entity implements), `Connection` (a resolved-on-demand pair of
positions, not a cached live reference), and `LinkManager` (the per-player pending-selection
state machine behind its Wrench item).

**Taken:** the three-part split above, and the state-machine shape in `LinkManager`
(`DataLinkManager` here) — first interaction remembers a node, second interaction attempts a
link, no in-world representation at any point.

**Widened, not copied:** CFM keys a node by `BlockPos` alone — one node per block entity.
Feedback's `DataNodeRef` adds an optional `Direction`, because a `Fittable` holder can carry
several sensor fittings, one per side, each needing its own node identity; CFM's furniture
never has more than one electrical connection point per block, so it never needed this.

**Deliberately not taken:**
- The electricity/power semantics — `ISourceNode`/`IModuleNode`, overload, powerable-zone
  radius. A data link never carries current; it just lets a reading be asked for. There is no
  "powered" state to propagate and nothing to overload, so none of that machinery has an
  analogue here.
- Sub-block node raycasting (`NodeHitResult`, the custom `traverseBlocks` walk in
  `WrenchItem`). CFM needs it because several of its electricity nodes can share one block.
  Feedback's sided fittings map exactly onto vanilla's own block-face hit result, so the
  connector tool uses plain `UseOnContext#getClickedFace()` instead — simpler because the
  read changed the shape of the problem, not just the names in it.

**On the renderer, a correction mid-session.** The repository's default branch (`26.1.2`)
draws nodes and links through walls with a separate GPU frame-graph texture target
(`ElectricityRenderer`, `FrameGraphBuilder`/`RenderPipelines`) that targets a newer Minecraft
than Feedback's 1.21.1 and has no equivalent on this toolchain — that was checked, correctly,
and correctly rejected as unportable. What was wrong was stopping there: the mod also has a
`1.21.1` branch, not fetched on the first pass, whose renderer is a completely different and
much older implementation — plain `BlockEntityRenderer`s (`ElectricBlockEntityRenderer`)
queuing draws into a small deferred list (`DeferredElectricRenderer`) that gets flushed once a
frame, via ordinary `Tesselator`/`BufferBuilder`/`RenderSystem` calls, into
`mc.levelRenderer.entityTarget()` — the same render target vanilla already uses for a glowing
entity's outline. That trick is exactly what makes it visible through a wall, and it needs
nothing this toolchain lacks. **Taken**, once the right branch was actually read:

- `DeferredDataRenderer` — the queue-then-flush shape of `DeferredElectricRenderer`, and the
  `entityTarget()` render-through-walls trick itself
- `DataNodeRenderer` — the shape of `ElectricBlockEntityRenderer`: a small box per node, a
  thin rotated box per connection, both only drawn while the connector tool is held
- `DataLinkFrame` — the `RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES` hook that flushes
  the deferred queue once a frame, camera-translated, straight from `NeoForgeClientEvents`

**Not taken:** the hover/selection highlight colours (`LinkHandler`'s success/error/default
link colour, the "you have this node selected" render state) and the powerable-zone shape
overlay. Both are real polish on top of a working link graph, not load-bearing for the tech
demo's actual claim — that a link is genuinely invisible except with the tool in hand — so
building them now would have been reaching past what this pass needed to prove.

```
MIT License

Copyright (c) 2024 MrCrayfish

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

Reference checkout lives outside this repository at
`../MrCrayfishFurnitureMod-Refurbished`, on the `1.21.1` branch (matching this mod's own
toolchain — the repository defaults to `26.1.2`, which is a different Minecraft version with a
materially different renderer; check out the branch that matches before reading, not after).
Reference material, never a dependency.

## RetroSFM

Cloned (`../RetroSFM-reference`, branch `1.21.1` — the repo's default is `main`, and a `26.1.2`
branch exists too) and read for the Programmer's node canvas. RetroSFM is a blueprint-style
node editor over Super Factory Manager that generates SFML text: the Steve's Factory Manager
look on a modern codebase, which the 1.7.10 original was not worth reading for.

**Taken, as design, written fresh in `control/programmer/ProgrammerScreen`:** the camera
(pan, zoom about the cursor, frame-all), a per-node pin layout hit-tested pin by pin, drag-from-pin
wiring with compatible-pin highlighting, a right-click palette that — when a wire is dropped on
empty canvas — is filtered to cards that can attach and wires the new one in, click/shift/box
selection with group drag, alt-click to cut a pin or wire, horizontal-tangent bezier wires, and
undo/copy/paste over a client-side copy committed in one go.

**Not taken:** the inspector dock (a Feedback card has at most one setting, edited in place on
the card), the SFML preview and text import (a `ProgramGraph` has no text form), snap-to-grid,
UUID node ids (`ProgramGraph` already numbers its nodes), and its static, cross-screen clipboard
(here the clipboard dies with the screen, and copy is off on a printed card — see
`docs/specs/feedback_controller_spec.md`'s Programmer GUI note).

MIT (`LICENSE`, © 2026 Saereth). No code copied, so nothing to preserve yet; if any is ever
adapted, this entry is where the notice goes.

## Super Factory Manager

Cloned (`../SuperFactoryManager`, branch `1.21.1` — verified against `gradle.properties` before
relying on it) and browsed while scoping the controller design, then set aside: it's a genuine
domain-specific *language* for logistics automation, with its own grammar, parser, and a VS Code
language-extension package — solving item/fluid routing, not "read a quantity and switch a
supply," and built at the complexity of a real compiler where `docs/specs/feedback_controller_spec.md` §1
deliberately draws a ceiling. Nothing taken; see that document's §6 for the full reasoning.

MPL-2.0 (`LICENSE.txt`), no per-file "Incompatible With Secondary Licenses" notice found in the
source read, so under MPL §10.4 the code remains available under GPL-3.0 as a Secondary
Licence — a real route, just not one walked, same as GregTech's linking-only route was never
walked either.

**Read again for the program text form (`control/program/text`, 2026-11-17), branch `1.21.1`, commit `46cd99155`. Design only, no code or assets copied.**
**Taken:** the compile pipeline's shape (a tolerant lexer that never throws, a typed syntax tree, lowering to the graph, the graph's own
edit-time and print-time checks, then lints, every finding with a line and column); grammar-driven completion of keywords, port and link names
and declared variables, reading the text only; a canonical pretty-printer so the graph stays the source of truth and the text is a view
(printing is idempotent); case-insensitive keywords and `--` comments; declarative single assignment (order irrelevant, types inferred, a cycle
an error unless it passes through a delay). **Rejected:** imperative `if/else` and sequential IO, resource-id, tag and label routing (the text
never names an item or a block), the `every` trigger (time is a delay card), path-simulation linting (2^n), config-tunable caps (caps stay the
fitted upgrades' `ControllerLimits`), and every asset. The comments at the code sites are `TextLexer`, `TextCompiler` and `TextCompletion`.

**Read a third time for data binding (`control/data`, `control/controller`, `control/program`, 2026-11-17), branch `1.21.1`, commit `46cd99155`. Design only, no code or assets copied.**
**Taken:** a program names what it asks for and a separate binding resolves it, so the same program runs against whatever is bound (`LabelPositionHolder`,
`LabelAccess`: here the Controller's links and `DataRequest`); a binding tool with an active tag, toggle and pick-cycle (`LabelGunActions`: here the Data Connector's
paint mode, with the dye in the other hand as the active color); lints for a request that matches nothing. **Rejected:** free-text string labels (a kind is a
block tag and a color one of sixteen dyes), position maps and disk push/pull snapshots (links live in `DataLinkStore`, keyed by node and kept live), capability
probing as what a block is (a data block declares its signals and kinds), a silent unordered union of matches (a program names each
device it reads or drives), slot and side qualifiers, round-robin as a default, and every asset. The code sites are
`DataRequest.Candidate`, `DataSpec` and `ControllerCore`.

## PowerGrid (vacuum tubes, 2026-11-16)

Read at `architectury-1.21.1/dev`, commit `0938be0`, Apache-2.0, for the tube family of the circuit (`process/Tube`,
`modular/bake/TubeDesign`, `process/Circuit`). Design only: no code and no assets copied.

- **Taken:** a tube's emission depends on its heater's temperature, so a cold tube is slow and noisy, never off
  (a circuit's tube figures follow its stack's `ItemHeat`; warm-up is a cost, not a branch on presence); heater
  power derives from the emitter's size (a tube's standing power); a tube's character (diode, triode, pentode,
  thyratron) is computed from built geometry and materials (grid count, gas fill), never from per-type ids.
- **Rejected:** typed continuous knobs on a component (figures here come from measurements set when the part is cut
  and from the materials), the SPICE/MNA per-tick solver, overheat destroying a part (a circuit's `scorch` and
  `fused` stay its only overrun paths), id-keyed component assembly (a tube is mounted by its component, a board's
  parts are matched by property or tag), voltage and watt displays (bands only), and every asset.

## PneumaticCraft: Repressurized

Read for the controller/program-graph design in `docs/specs/feedback_controller_spec.md` — the drone
programming system's `IProgWidget`/`ProgWidget` hierarchy: a card as a typed node with declared
inputs and outputs, a numeric condition reading a live value through a `getCount()`-shaped
accessor, and validating a program before it's usable (`addErrors()`) rather than failing at
runtime.

**Taken:** the node-as-typed-contract shape, and the live-value-accessor and
validate-before-use ideas named above. **Deliberately not taken:** PNC's jump-based control flow
(`ProgWidgetConditionBase.getOutputWidget` calling `ProgWidgetJump.jumpToLabel`) — real branching
power, and exactly what Feedback's controller spec rules out on purpose (philosophy §13: the
controller is a switch, never a dial); the drone/`Goal`/AI domain entirely, since nothing here
moves; and PNC's puzzle pieces being individually-crafted physical items per placement, rather
than drawn from a palette. See `docs/specs/feedback_controller_spec.md` §7 for the full account.

**Read a third time, for robots (`docs/specs/feedback_mobile_programs_spec.md`, `robot/RobotEntity`) (`1.21` branch, `824ad514e`).**
**Taken (design only, no code or assets):** a program step every N ticks with movement at full rate
(`DroneAIManager.TICK_RATE`); the real break pipeline with a cancellable pre-break event
(`DroneAIDig`); death packing program, parts and charge into the dropped item (`DroneEntity.die`);
an opt-in costed chunk-loading upgrade (planned, not yet built). **Rejected:** id-based item and
block filter widgets, loot-drop-match block validity, jump/label control flow, teleporting when
stuck, owner-UUID gating, pressure as the only power, exact-coordinate navigation without drift,
and a fake player per drone (one shared per level here).

**Read a fourth time (`1.21` branch, `824ad514e`) for the Network app and the program text form (2026-11-17): read, nothing taken yet.** Its Remote layout (a versioned list of widgets, each bound to a node or channel address, with the server checking the sender) is noted as an idea for a later remote-control panel; nothing in the Network app or the text form uses it.

**Read a fifth time (`1.21`, `824ad514e`) for fleet coordination (roadmap MP5).** **Taken (design only, no code or assets):** a per-level claim map with auto-expiry and refresh-on-work (`DroneClaimManager`), a claim-aware dock filter, a fixed step cadence, a per-search work cap, shared named variables as the sharing path. **Rejected:** anonymous claims, per-goal claim opt-in, automatic dock-seeking, teleporting when stuck, an admin kill switch as the only lag control, owner gating.

**Read a second time, for `PressureVesselBlockEntity` (`TODO.md` §5e as of `50b93c6`) — user-directed rather than
surveyed, since `Pu` had no prior implementation to weigh options against.** `IAirHandler`'s
`pressure = air / volume` (an amount over a fixed volume, computed on read rather than stored) and
`PressureTier`'s danger/critical thresholds with risk climbing linearly between them
(`MachineAirHandler#addAir`) are both taken as design, rewritten fresh against this mod's own
`Blown`/`Pu` types. **Not taken:** volume upgrades, the safety-valve venting state machine, and
the cross-chunk leak/render sync machinery — Feedback's vessel has one fixed volume and a single
constant bleed instead, since nothing yet gives the player a reason to want a bigger one or to
vent it deliberately.

GPL-3.0, code and assets both, per its own `LICENSE` file — this project's own licence exactly,
the most direct legal route of anything read this session. The house rule still applies (read
the design, write the code), and the universal no-assets-from-anyone rule still applies
regardless of what this licence would permit.

Reference checkout lives outside this repository at `../pnc-repressurized`, on the `1.21`
branch (which is Minecraft 1.21.1 exactly — verified via `gradle.properties` before relying on
it, per the correction recorded above for MrCrayfish's Furniture Mod). Reference material,
never a dependency.

## Create Big Cannons (launchers and explosives, 2026-10-23)

Read at `../CreateBigCannons-reference`, branch `create-v6-1.21.1`. CBC has no non-powder launcher, no
placeable demolition charge and no grenade, so the spring and steam launchers took nothing from it.

**Taken (design only):** failure explosion scaled by the charge actually loaded (the demolition charge's
power goes as its packed filler, `DemolitionChargeBlockEntity`); an arming delay before a fuse can act
(`FTuning.DEMO_ROUND_ARM_TICKS`: an explosive round is a dud point blank); a failure mode that is a named
choice and not a number. **Rejected:** dice-roll failure chances (Feedback fails by computed margin), flat
per-shell explosion power (power is derived from the filler's blend, `Cartridge.Blend`), fuse sliders and
config toggles, the per-block armour table (the blast uses vanilla blast resistance).

Read again 2026-11-16 (commit `46a5d2a`) for lobbed shells, fuze kinds and cluster bursts. **Taken (design
only, no code):** a fuse as a part that carries its own kind and delay and answers the flight's events
(`Cartridge.Fuse`, `GunShots.step`: a timer, a stop, a hit a body is passed through by, a sensing sweep ahead of
the shell); inertia (fires on penetration) and proximity (arm time, then a look ahead) as fuse kinds; a cluster
shell bursting into its pellets (`GunShots.scatter`, as swept shots, not an entity of sub-projectiles). **Rejected:**
every per-id property sheet, flat per-shell power and damage, slider-set fuzes and config chances, dice-roll misfire
and squib, whole-gun destruction, charge count as speed. CBC has no rockets, motors or non-powder seats: those took nothing.

## Silent Gear, Tinkers' Construct and Tetra (modular items, 2026-10-15/16)

Read for the modular items design (the `modular/` package), after the author named the
shape: parts with materials, baked figures, a bench. **No code or asset was copied from any of
the three**; each idea below is rewritten against this mod's own material table, and the site
that uses it says so in its comment.

**Silent Gear (MIT, 1.21.1 branch).** *Taken:* parts held on the stack with the stats baked and
cached on change (`GearConstructionData`, `GearData.recalculateGearData` -- the gun already did
the same); gear types as data with a parent chain (`GearType`); harvest by block tag
(`GearDiggerTool`, writing vanilla's `TOOL` component from the stats); stepwise degradation as
an item wears (`GearHelper`); the tooltip showing a stat with the reason behind it
(`GearComponentTooltips`). *Rejected:* hand-authored stats per material per part (every figure
here is derived from `material/*.json`); random **grades** and the `rarity` stat (luck is not a
property); the hidden 0.1-2.0 **synergy** scalar (a continuous knob nobody can see).

**Silent Gear, crafting-table part swap (2026-11-13).** *Taken:* design of `GearPartSwapRecipe`: one shapeless code recipe, one finished item plus replacement parts, the old part returned in the grid (`ModularSwapRecipe`). *Rejected:* per-type `maxPerItem`/`supportsPart` slot choice, the `destroy_swapped_parts` toggle, repair-kit and mod-kit items, item-id part and material lookups, the `REPAIR_EFFICIENCY` scalar, wear carried onto the removed head.

**Tinkers' Construct (MIT, 1.20.1 only).** *Taken:* tool definitions as data listing parts and
actions; **broken, not destroyed** (`tic_broken` -- an item stops one point short and acts as an
empty hand); one sprite per part tinted by material (`ToolModel`, the technique and not its
textures, which are ours drawn from scratch); the idea that a tool station takes parts in and
gives a tool out. *Rejected:* the modifier catalogue (sharpness bought with quartz is a flat
bonus with no physical cause); `percent` handle bonuses and continuous per-part `scale`; the Part
Builder's pattern-plus-"material value" (parts come from Feedback's own forming, casting and
machining); and **repair keyed on (tool id, material id)**, which is identity -- repair here is
by property, the stuff the wearing part is made of. Not ported: `InfoPanelScreen` and
`TooltipBuilder` (the stat panel depends on Mantle, whose licence was not checked); tooltips here
are adjectives, so there was nothing to port.

**Tetra (no public source).** Design read from its wiki: the **integrity** budget (a capacity
parts spend and handles provide) is taken as an idea and given a cause -- the joint carries the
head's leverage, and one over its capacity works loose -- and **mutually exclusive improvement
groups** are the discrete choices (one per axis). Nothing else.

## Project: War Dance (skill content, 2026-10-24)

**Read at `origin/rework` (commit `3f44e2c`, Minecraft 1.20.1, cloned to `../WarDance-reference`); no 1.21.1 branch exists.** Licence treated as **CC BY-NC** (the author's report of the CurseForge page; the repo's own files disagree, see the table). NC is incompatible with GPL-3.0 code, so **no code, text, skill names, numbers or assets were taken.** Read for the *content* of a skill tree.

*Taken, as mechanic shapes restated from scratch:* a trigger with swappable payoff variants; a rearm that shortens with the play the skill asks for; two-stage marks that are built and then cashed in; payoffs that read a state (target stagger, an empty off hand, airborne, sprinting) and not a number; a price carried by the risky variant; a stance chain where each move's condition is the last move's result. *Rejected:* spirit, might and adrenaline as a universal currency (Feedback's costs are physical acts), percent-per-health-lost scaling and effectiveness dials (free scalars), magic skills with no physical cause, identity checks on a skill, and the colour cap on equipped styles.

## SableBarehanded (shove and carry, 2026-10-29)

**GPL-3.0 (JuaanP), read at `master` commit `9e84d99`, cloned to `../SableBarehanded-reference`.** Design only; **nothing copied.** *Taken:* the server-authoritative grab flow (the client only says the key is down; the server resolves the body from the hit position, checks reach and mass, and rejects tiny bodies) and dropping the hold on over-tension or when the player stands on the body. *Rejected:* the constraint-motor levitation of heavy bodies (heavy bodies are shoved by impulse and resisted by tires and brakes through Sable), config dials, potion strength, food exhaustion, the speed modifier and the log-mass force curve.

## Space prototype (Dimensional Sable, Sable Scaling, Genesis; 2026-11-15)

**Dimensional Sable (MIT, hollow-egg, v1.1.0) and Sable Scaling (MIT, v1.2.0)** are required runtime dependencies; `space/SpaceTravel` calls `SubLevelWarper.warpConnectedSubLevels` and `SubLevelScale.apply`. Nothing is copied. **Genesis (Apache-2.0, `1.21.1` branch, commit `ba58a78`, cloned to `../Genesis-reference`)** was read for design only. *Taken from Genesis:* zero gravity as Sable's per-dimension physics data, a whole connected chain moving in one call, removing the old body only after the new one loads. *Rejected:* Pehkui per-entity scaling, altitude-constant travel triggers, the cube-planet celestial registry, flat heat falloff, id-keyed entity checks, the Rapier cluster-frame mixins.

## TacZ (guns, 2026-10-12, 2026-10-21 and 2026-11-05)

**GPL-3.0, read at its `1.20.1` branch (commit `b482eff`); no 1.21.1 branch was checked.** Read for how a gun *feels* (spec 7.1, earlier) and, 2026-10-21, for how it models attachments and ammunition (spec 13). **No code was copied.** The earlier feel read was not recorded here when it was made; this entry covers both.

*Taken:* the idea of folding installed parts into one cached figure set when something changes and reading it at the shot (already how the baked gun works); capacity in discrete steps; a melee block on a bayonet-style part; a blow split into a normal part and a piercing part by a fraction (to be the round's own figure). *Rejected, and why it matters:* attachments that rewrite the round's damage, speed, pierce, armour ignore, ignite and explosion (a grip can set a bullet alight, so the owner of a property is nobody), bullet figures stored in the gun's data with the ammunition item only an id (so there are no ammunition variants), an extended magazine standing in for a slug load, free-scalar and scripted modifiers, and compatibility by id lists. Feedback's rule is the opposite on each (spec 13.1). *Not read:* Point Blank (no public source).

**2026-11-05, gun animation, read at its `1.21.1` branch (commit `7f5b112`; code GPL-3.0, its assets CC BY-NC-ND and never used).** Design only, nothing copied; the code is `client/gun/GunMotion`. *Taken:* the shot kick on the held model as a timestamp, a fast rise, an ease-out-cubic decay over about 0.3 s, a small random twist, almost none of it when aimed; turn lag squashed by `tanh` so a flick leans the gun and no more; a dip on take-off and landing; a springy aim; a slide that snaps back, returns slower and bounces once, held open on an empty self-loader. *Rejected:* per-gun keyframe clips and the per-gun Lua state machine (a gun assembled from parts has no single model to author clips for, so every motion here is built in code from the action, the feed and the gun's figures), the fixed 0.18 s slide cycle (here it follows the gun's own cycle, and a manual action takes its action's own time), the threaded second-order dynamics class (a per-frame spring), its Bedrock bone models and first-person arm rendering.

## Scorched Guns (gun model proportions, 2026-11-06)

**GPL-3.0 (ribs498, `mods.toml`), read at `master` commit `d0daef8` (Minecraft 1.20.1; no 1.21.1 branch exists), cloned to `../ScorchedGuns-reference`.** Read for numbers only; **no model, texture or code copied** (its assets are never used). *Taken:* the proportions of a Minecraft gun model, which `client/gun/GunView` and `GunDraw` follow: a pistol about 9 px long and 5 tall, a long gun 24 to 30, receivers 1.5 to 2 px wide, barrels 1.25 to 1.5 px square, stocks about 6 px, everything on a quarter-pixel grid at 2 texels per pixel; its display transforms (scale 1 in first person, 1.3 in third, the grip raised and set toward the middle of the screen in first person), from which the grip positions in `GunRenderer` are worked out. Its first-person hand code (`GunRenderingHandler.onRenderOverlay`, `applyBobbingTransforms`, the aim translation), design taken and written anew in `client/gun/GunMotion.onHand`: cancel vanilla's hand draw and draw the gun from the hand pivot; undo vanilla's view bob on the hand and put back only the share left by the aim, so a sighted gun stays still while walking; aim by moving the gun until its sight's eye point is the camera (vanilla's hand offset taken out, then the eye point's offset), so the eye looks down the sights; a little roll through the raise; the other hand's item dropped while aiming. *Taken later (2026-11-06):* first-person arms are drawn on the gun (`client/gun/GunArms`: the vanilla arm model placed so the forearm points at the grip, and at the forend for a long gun); design only, written anew. *Taken later (2026-11-09):* third-person long-gun stance (`client/GunStance`): a body yaw offset toward the gun side, shooting arm along the look direction with a ready drop that goes level when aimed, support arm on the gun; its `WeaponPose`/`TwoHandedPose` design (up, forward and down variants with a body yaw offset), the arm angles solved from geometry instead of copied. Its melee 'banzai' pose rejected. *Rejected:* one fixed model per gun with attachment sub-models and per-gun authored sight cameras (Feedback works the eye point out from the drawn parts), its config dials.

## Spartan Weaponry (thrown modular weapons, 2026-10-21)

**Apache-2.0, read at its `1.20.1` branch (commit `e45342c`); no 1.21.1 source from the author.**
Read only for how a thrown weapon behaves as an entity (`ThrowingWeaponEntity`,
`ThrowingWeaponRenderer`, the throw path of `ThrowingWeaponItem`), for `modular/ThrownWeapon`,
`modular/Throwing` and `client/ThrownWeaponRenderer`. **No code was copied; each idea below is
written again** against this mod's baked figures, and the sites say so.

*Taken:* the thrown weapon is a vanilla `AbstractArrow` (flight sweep, drag, sticking in a block,
shaking, pickup by touch inherited); a blow that fails to hurt (blocked, immune) bounces the weapon
off and it keeps flying, and only a landed blow spends it; the steered return (damped velocity plus
a pull to the thrower's eye, so it arcs) with a sound; launch speed scaled by how long the wind-up
was held; the renderer's pose (the model laid along the velocity, its diagonal turned onto the
flight axis). *Rejected:* every enchantment-keyed behaviour (Loyalty, Hydrodynamic, Propel,
Razor's Edge, Incendiary: identity and not a baked figure), the ammo-stack UUID merging, the random
crit on top of a figure, a flat 1 durability per hit, and per-item damage and velocity constants
(every figure here is derived from the item's baked design). *Added here, not theirs:* tumbling
(the hatchet's blow depends on how far it has turned), the rope and reel (the harpoon), wear from
striking a block harder than the edge takes.

## Truly Modular / Modular-Item-API (modular items, 2026-10-20)

**PolyForm Shield 1.0.0 -- source-available, not open source, not GPL-compatible.** Read for
the modular items design as a **design-only** read (author's ruling): its docs and
structure, no code kept, no code ported, no key names, lang strings or assets. Nothing adaptable,
ever. *Taken as ideas:* a before/after figure comparison when swapping a part; a stat shown with
its cause. *Rejected:* authored stat expressions, the synergy rule engine, an unbounded module
tree, free cosmetic knobs, item-id converters, foreign-tier import. Detail in spec §9.

## Create Simulated (vehicle steering, 2026-10-20)

`Creators-of-Aeronautics/Simulated-Project`, `main`, cloned to `../Simulated-reference`; code
MIT, assets All Rights Reserved. First read for the vehicles spec (section 5, *Prior art read*).

**Taken, design only:** its swivel bearing drives a `Rotary` joint to an angle with Sable's
`setMotor`, and scales the servo's stiffness and damping by the turning body's inertia, so a
heavy part settles as fast as a light one. Feedback's steered hinge does the same
(`FrameBlockEntity#steer`, `FTuning.STEER_SERVO_RATE`), measured about the kingpin.

**Not taken:** its config-set stiffness with no force limit. Feedback's servo is capped at the
driver's arm (`FTuning.STEER_ARM_SU`), and that cap is the whole point: steering is heavy at
rest because the tire's scrub beats the arm, not because a rule says so.

**Second read, vehicles beyond cars (2026-10-20), `main`, MC 1.21.1, commit 8d482a5.** Nothing
copied. *Taken as ideas:* the flood-filled airtight envelope with a fill lag and a visible leak
(lift from gas density difference here, not a strength constant); sail count setting a propeller's
blades and radius; a passive pendulum hinge keeping a thrust axis upright; friction read from the
block under a tire, and a tire carried as item data; a named assembly failure on the lever;
settings copied by clipboard; altitude, velocity and gimbal sensors; a spring that snaps when
overextended. *Rejected:* levitite (permanent lift with no input), scroll values and 0-15 signals
as dials for gas and suspension, a fuel-free burner, docking that passes energy and fluid as a
universal currency, the primary-assembler lock (a gate with no physical cause).

**Wings and lift (2026-10-29), same repository.** *Taken, design only:* force from the air speed at
each element's own position (body velocity plus spin cross arm), applied there so torque about the
centre of mass makes pitch, roll and weathervane stability, and force scaled by air density.
*Not taken:* config floats per block type, the Sable lift-provider block interface (a block
interface; Feedback's wings are frame plates), linear lift and drag, levitite. Simulated has no
stall, rudder or keel code, so the stall angle from thickness, the flat-plate post-stall collapse
and any water surfaces are Feedback's own. No code copied (`vehicle/drive/Wings`).

**Rotary Bearing and Ring Gear (2026-11-02), same repository.** *Taken, design only:* the swivel
bearing's drive -- a `Rotary` joint whose motor is a position servo chasing a target angle advanced
by the input speed each tick, gains scaled by the turned body's inertia about the axis, contacts
off between the two sides, and the target reset from the bodies' orientations when the joint is
remade. *Not taken:* its config figures, its link block and its plate-on-a-sub-level assembly;
Feedback assembles what is in front of the bearing as the Lift does. No code copied
(`machine/bearing/RotaryBearingBlockEntity`). Create's mechanical bearing (MIT) for the use:
assemble, turn, put back.

## SummerCraft (engine sounds, 2026-10-20)

The author's own mod (`../summercraft`). Its twelve engine recordings (inline-4, V6, V8, four
loops each, synthesised by that repo's `tools/engine_synth.py`) are copied unmodified to
`assets/feedback/sounds/engine/`, and `client/BlockLoops` follows `CarSounds`' design: equal-power
crossfade between the two loops either side of the current revs, each pitched by RPM. Same
owner, so no licence is owed.

## Food (Cuisine Delight, ModularDelight, Firmalife; 2026-10-24)

Read by `prior-art-reader` agents for `docs/specs/feedback_food_spec.md`; clones at `../Cuisine-Delight-reference`, `../ModularDelight-reference`, `../firmalife-reference`. **No code, text, numbers or assets were taken.**

*Taken, restated from scratch:* state carried on the item with a lazy `gameTime` clock evaluated on read and no per-tick scan (Cuisine Delight, Firmalife); stage-to-visible-item swap (Cuisine Delight); a meal as a list of parts baked once into a component (ModularDelight); preservation applied by the place and stripped on extraction (Firmalife), reworked into a drifting thermal volume; an oven as a crucible with a temperature window and a burn-to-nothing overrun (Firmalife); a timer that resets on interruption (Firmalife).

*Rejected:* a 0-100 score, variety bonus and food-category enum (free scalar plus identity, Cuisine Delight); a plate or dish recipe table and item-keyed machine recipes (Firmalife, Cuisine Delight); named traits as flat decay multipliers (Firmalife); fuel whitelists to produce a bad result (Firmalife); a boolean heat source with a fixed cook time (Cuisine Delight, ModularDelight); nutrition halved and averaged from vanilla (ModularDelight); tag lists of item ids that assign one property (ModularDelight); enchantments as cook speed (Cuisine Delight); an in-memory per-player effect map (ModularDelight). Hazard classes (heat-killed pathogen against heat-stable toxin) and moisture as the single axis have no precedent in any of the three.

### Cold room (Firmalife, 2026-11-03)

Read by a `prior-art-reader` agent at `../firmalife-reference` (MIT, branch `1.21.x`, commit `103df10`) for the walk-in cold room in `machine/refrigeration/ColdRoom`. **No code, text, numbers or assets were taken.**

*Taken, restated from scratch:* a bounded 6-direction flood fill from the owning block against a wall predicate, the interior kept as a position set, a block count shown to the player, the owner polling slowly instead of scanning every tick.

*Rejected:* the wall block tag (walls here are by shape, their leak by material conductivity); the boolean room that sets fixed decay multipliers (the room is a temperature the food settles at); cold chosen by biome (here a pump on a wire, hotter radiator and all); a hard "invalid cellar" fail (a gap raises the leak); a manual right-click to scan.

## Textures

**Unless listed as an exception below, every texture under `assets/feedback/textures/` is taken or adapted from [malcolmriley/unused-textures](https://github.com/malcolmriley/unused-textures) by Malcolm Riley, licensed [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).** Some files are unmodified copies (`.mcmeta` included); others are adapted: greyscaled, tinted, cropped or recoloured (the greyscale `entity/propeller_blade.png` (luminance-only, brightened copy of `blocks/steel_block.png`, tinted per blade material at runtime), `item/form/*`, `item/modular/grey/*` and `block/molten_metal` sprites are luminance-only copies that `client/FormTint` tints per material at runtime). Changes were made to the adapted files; no endorsement by Malcolm Riley is implied. The CC BY 4.0 licence covers those files only; it does not relicense Feedback's own art, which stays All Rights Reserved.

The `credits` line in `neoforge.mods.toml` repeats this credit. Only the exceptions are listed below, and a file in an exception list is not covered by the statement above.

**These stay placeholder.** They exist so the roster reads as distinct objects in game; they are not the mod's art direction, and each is expected to be replaced. Removing a row here when its file is replaced is part of that change.

### Other texture repositories

Reference clones live outside the repo at `../Texture-reference` (reference material, never a dependency).

| Repository | Licence | Status |
| --- | --- | --- |
| [malcolmriley/unused-textures](https://github.com/malcolmriley/unused-textures) | **CC BY 4.0** | **In use**, the blanket statement above. Credit: Malcolm Riley |
| [Auseawesome/Minecraft-Textures](https://github.com/Auseawesome/Minecraft-Textures) | CC0 | Cloned, nothing used yet. No conditions |
| [cleannrooster/forg-cleannrooster-assets](https://github.com/cleannrooster/forg-cleannrooster-assets) | MIT | **In use**, the skill-tree icons (below). Notice must be preserved; covers only that repo's own assets |
| [SilentChaos512/Silent-Gear](https://github.com/SilentChaos512/Silent-Gear) (`1.21.1` branch) | **MIT** (Copyright (c) 2018 SilentChaos512) | **In use**, modular tool layers (below). Copied unmodified. Notice preserved here |
| [Foreck1/foreck-textures](https://github.com/Foreck1/foreck-textures) | CC BY 4.0 | Cloned, nothing used yet. Credit: Foreck |
| [Futureazoo/TextureRepository](https://github.com/Futureazoo/TextureRepository) | **CC BY-NC-SA 4.0** | **Rejected, not cloned into the reference dir.** NonCommercial blocks any monetised use; ShareAlike would force every adapted texture under CC BY-NC-SA, which cannot coexist with this project's All Rights Reserved assets. "Free to use" in its README is not the same as usable here |

**Why these are acceptable when the mods' assets are not:** each was published by its author under a licence that grants reuse, and none of the permissive ones (CC0, MIT, CC BY) restrict the project's own asset licensing; attribution is the only debt.

### Exception: Silent Gear (MIT)

Unmodified copies of `src/main/resources/assets/silentgear/textures/item/<type>/<file>.png` in `SilentChaos512/Silent-Gear`, MIT, Copyright (c) 2018 SilentChaos512. Greyscale layers, tinted per part by `client/ModularClient`. Files under `textures/item/modular/`.

MIT notice (Silent Gear): (The MIT License) Copyright (c) 2018 SilentChaos512. Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions: the above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software. THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.

| Feedback file (`modular/`) | Source (`<type>/<file>`) |
| --- | --- |
| `shears_0` | `shears/main_generic_hc` (redrawn: blades and loops one layer) |
| `shears_1` | `shears/rod_generic_hc` (redrawn: pivot only) |

### Exception: cleannrooster/forg-cleannrooster-assets (MIT)

The 114 skill-tree node icons `textures/gui/skill/*.png` are copies from that repository's `spell/` folders, unmodified except for the 45 that stand on the style ladders, which are tinted into their style's hue; the per-file tables and the animation clip are in the two cleannrooster sections further down. Credit: cleannrooster.

### Exception: Minecraft's own textures (Mojang)

Copied or derived from Minecraft 1.21.1's textures (Mojang AB assets, reused by the author's ruling):

- `block/ore/{coal,copper,deepslate_coal,deepslate_copper,deepslate_diamond,deepslate_emerald,deepslate_gold,deepslate_iron,deepslate_lapis,deepslate_redstone,diamond,emerald,gold,iron,lapis,nether_gold,nether_quartz,redstone}.png`: vanilla ore textures with the stone background removed (the ore pixels are unchanged), used as overlays.
- `block/creeper_pen_creeper.png`: the vanilla creeper texture.
- `entity/ghoul.png`: the vanilla zombie skin, recoloured by region.
- `entity/super_mutant.png`: our own pixels, with the light and dark grain of one patch of the vanilla zombie skin.
- `block/lead_chest.png`: the vanilla chest texture, recoloured.
- `block/casting_table_leg.png`: the vanilla cobblestone texture, unchanged.
- `item/copper_bucket.png`: the vanilla bucket, recoloured.
- `item/coke.png`: the vanilla coal sprite, recoloured grey with three pores drawn in (`art/coke.py`).
- `item/clay_blank.png`: the vanilla iron ingot sprite, recoloured to a clay blue-grey, its outline softened and its corners trimmed (`art/clay_blank.py`).
- `item/brick_bucket.png`: the vanilla bucket, recoloured to the vanilla brick item's ramp with mortar courses drawn in (`art/brick_bucket.py`).
- `item/unified_theory.png`: the vanilla book, its cover recoloured darker with string stitches and an ink smudge drawn in (`art/unified_theory.py`).
- `item/treatise_{aerospace_1..4,chemical_1..3,electrical_1..4,experience_1..3,materials_1..3,mechanical_1..2,nuclear_1,robotics_1..2,weapons_1..3}.png`: the vanilla book, its cover recoloured per research school with one brass pip drawn per volume (`art/treatise_covers.py`).
- `item/form/lump.png`, `item/form/raw.png`: the vanilla raw iron sprite, recoloured (greyscale form sprites tinted at runtime).
- `item/creeper_sac.png`: `items/mobdrop_venomsac.png` from malcolmriley/unused-textures (CC BY 4.0, Malcolm Riley), recoloured green-grey.
- `item/part/spellbook_pages.png`, `item/part/spellbook_ribbons.png`: redrawn in grey after `items/book_page_written.png` (slant and writing marks) and `items/part_leather_strap_2.png` (the folded strap) from malcolmriley/unused-textures (CC BY 4.0, Malcolm Riley), tinted per material at runtime.
- `item/tallow.png`: `items/material_blob_tallow_2.png` from malcolmriley/unused-textures (CC BY 4.0, Malcolm Riley), unmodified.
- `item/material_sulfur.png`, `item/material_saltpetre.png`: `items/material_crystal_sulfur_fancy.png` and `items/material_crystal_salt.png` from malcolmriley/unused-textures (CC BY 4.0, Malcolm Riley), unmodified.
- `block/creeper_pen_creeper_charged.png`: recolour of `block/creeper_pen_creeper.png` to blue-white.
- `block/redstone_receiver_side.png`, `block/redstone_receiver_front.png`: darkened `block/housing_iron.png`, the front with a pxl-drawn window.
- `item/modular/grey/part_charge_casing_shaped.png`: `part_metal_gasket.png` with a pxl-drawn cone liner added.
- `block/{trade,ore,catalyst,smelter}_tap_front.png`: darkened `block/housing_iron.png` with pxl-drawn sensor motifs; `block/disenchant_stone_{top,side}.png`: pxl-drawn, original.
- 2026-11-20 cube block textures (reactor, chemical plant, workbench, electric families, gas cells): pxl-drawn originals, composited on `block/plank_plywood.png` (Malcolm Riley, CC BY 4.0) for the wooden bench faces: `block/{coolant_channel,coolant_port,fuel_channel,radiator_panel,graphite_moderator,neutron_reflector,scram_trip,control_assembly,electrolyser,hydride_bed,shock_capsule,crystal_holder,air_valve,gas_cell_cloth,gas_cell_rubber}.png`, `spent_fuel_pool_{side,top}`, `prep_table_{top,side}`, `research_table_side`, `woodworking_table_top`, `ledger_board_side`, `counter_front`, `depot_{end,side}`, `data_sensor_{side,top,bottom}`, `sculk_relay_{side,top}`, `whisker_{side,top,bottom}`, `strike_post_{end,side}`.
- `item/modular/grey/xp_crystal.png`: `items/material_crystal_beryl.png` from malcolmriley/unused-textures (CC BY 4.0, Malcolm Riley), reduced to luminance (greyscale, tinted per material at runtime); `item/xp_glow.png`: pxl-drawn original.
- 2026-11-20 part and block sprites: `item/modular/grey/part_note_body.png` is Minecraft 1.20.1's `block/note_block.png` reduced to luminance (Mojang's assets, shipped modified inside a mod); the 16 `part_voice_*.png`, `part_dispenser_actuator.png`, `part_piston_cylinder.png`, `part_piston_rod.png` and the `block/piston_{side,top,bottom,inner}_grey.png` textures are pxl-drawn or texgen-made originals (the iron plating ramp is sampled from vanilla's iron block).
- `item/form/dust.png`: `items/material_dust_generic.png` from malcolmriley/unused-textures (CC BY 4.0, Malcolm Riley), reduced to luminance (greyscale form sprite tinted at runtime).
- `item/form/foam.png`, `item/form/mat.png`: `items/material_fleece_white_2.png` and `items/material_fleece_white.png` from malcolmriley/unused-textures (CC BY 4.0, Malcolm Riley), reduced to luminance and stretched to the light range of the other `item/form/*` sprites (greyscale form sprites tinted at runtime).
- `item/form/coil_spring.png`: `items/part_metal_spring.png` from malcolmriley/unused-textures (CC BY 4.0, Malcolm Riley), reduced to luminance and stretched to the light range of the other `item/form/*` sprites (greyscale form sprite tinted at runtime).
- `block/copper_winding.png`: `blocks/copper_coil_side.png` from malcolmriley/unused-textures (CC BY 4.0, Malcolm Riley), the dark left edge dropped and the windings tiled across the width.
- `block/string_winding.png`: `blocks/device_rope_plain.png` from malcolmriley/unused-textures (CC BY 4.0, Malcolm Riley), brightened.
- `item/mold_*_mold.png` for the axe, hammer, hoe, pickaxe, shovel, sickle, saw blade, glass pane and ingot molds are unmodified copies of `items/part_mould_*.png` from malcolmriley/unused-textures (CC BY 4.0, Malcolm Riley); `mold_ball_mold`, `mold_bullet_mold`, `mold_glass_bottle_mold`, `mold_glass_block_mold` and `mold_atomising_mold` are `items/part_mould.png` with the product's silhouette carved into the pit.
- `item/levitation_sleeve.png`: `items/part_diamond_bearing.png` from malcolmriley/unused-textures (CC BY 4.0, Malcolm Riley), reduced to luminance (greyscale sprite tinted at runtime by the sleeve material).

### Exception: Feedback's own art (CC0)

Not from any source above. Rights: the project's, released under CC0 1.0.

- Crops: `block/<crop>_crop_stage{0,1,2,3}.png` for `<crop>` in `cabbage`, `chile_pepper`, `corn`, `garlic`, `ginger`, `onion`, `pepper`, `rice`, `soybean`, `tomato`, `turnip`.
- Crop items: `item/<crop>.png` and `item/<crop>_seed.png` for `cabbage`, `chile_pepper`, `corn`, `garlic`, `ginger`, `onion`, `pepper`, `rice`, `soybean`, `tomato`, `turnip`.
- Cooked foods: `item/french_fries.png`, `item/fried_egg.png`, `item/mashed_potatoes.png`, `item/potato_chips.png`.
- Ore overlays: `block/ore/overlay_{chunk,cluster,lump,speck}.png`, `block/ore_overlay_{0,1,2,3}.png`.
- Modular layers not from Silent Gear: `item/modular/{bow_0,bow_1,cleaver_0,cleaver_1,crossbow_0,crossbow_1,crossbow_2,crossbow_3,hand_hammer_0,hand_hammer_1,hand_knife_0,hand_knife_1,sawblade_0,shield_0,shield_1,shield_2,spatula_0,spatula_1,spoon_0,spoon_1,twin_0,twin_1,twin_2}.png`.
- Armour item icons: `item/modular/{helmet_0,chestplate_0,leggings_0,boots_0}.png` are Minecraft's own `iron_helmet`, `iron_chestplate`, `iron_leggings` and `iron_boots` item sprites (Mojang, from the 1.21.1 client assets), desaturated to greyscale (luminance, alpha kept) so the modular item model can tint them by the plate's material like the other modular layers. Derived from Mojang's art, not Malcolm Riley's; see the note below.
- Status effect icons: `mob_effect/{featherstep,heat_ward,quench,second_wind}.png`.
- Item icons drawn in pxl (`art/simple_items.px.js`): `item/{library_rack,physics_wand,arc_welder}.png`.
- Instrument icons drawn in pxl (`art/instruments_t2.px.js`): `item/{manometer,bourdon_standard,multimeter,photomultiplier,leaf_detector}.png`.
- Instrument icons drawn in pxl (`art/instruments_t3.px.js`): `item/{scintillation_counter,analytical_balance,indenter,flyball_tachometer,strobe_tachometer,torque_arm}.png`.
- Item icons drawn in pxl (`art/batch4_items.px.js`): `item/{vis_coil,spirit_gauge,colour_screen}.png`; (`art/hoop_form.px.js`): `item/form/hoop.png`.
- Food icons drawn in pxl (`art/food.px.js`): `item/{salt,jar,jar_contents,roasted_pumpkin,meal_bowl,meal_liquid,meal_first,meal_second,meal_broth,cooked_noodles,flatbread,flatbread_dough,pastry_dough,pastry_shell,loaf,bread_roll}.png`, `item/modular/dish/{plate,flat,wrap}*.png`, `item/modular/dish/bowl_*.png`, `item/modular/dish/{bread_bits,pie_finish}.png`. In the same file, `item/dough.png` takes its silhouette from `items/food_dough.png` of malcolmriley/unused-textures (CC BY 4.0, Malcolm Riley), and `item/modular/dish/soup_*.png` and the other `item/modular/dish/pie_*.png` are derived from vanilla's bowl, mushroom stew and pumpkin pie, `item/modular/dish/bread_crust.png` from its bread, and `item/noodles.png` is vanilla's string recoloured.
- Food slices drawn in pxl (`art/food_slices.px.js`): `item/food_slice_{bread,fish,meat,mince,round,wedge,wedge_flesh}.png`.
- Armour layers: `models/armor/modular_layer_1.png`, `models/armor/modular_layer_2.png`.
- `entity/feedbacker_skin.png` is a supplied Minecraft skin; see Skins below.

## Wiki backdrop

`wiki-site/backgrounds/workshop.jpg` is the author's own in-game screenshot (2026-12-01), scaled up and blurred; what it pictures is Minecraft's (Mojang).

## Wiki fonts

| File | Source | Licence |
| --- | --- | --- |
| `wiki-site/fonts/minecraft-regular.otf`, `minecraft-bold.otf` | [Minecraft Font](https://www.fontspace.com/minecraft-font-f28180) by Jacob Debono (JDGraphics), unmodified, renamed (2026-12-01) | Listed as Public Domain on FontSpace; the files' own metadata says "Free for Commercial Use", copyright 2017 Jacob Debono. The letter shapes follow Minecraft's own font (Mojang) |

`minecraft-extra.ttf` and `minecraft-mono.ttf` are built by `wiki-site/make_fonts.py` from Minecraft's own bitmap font sheets (Mojang).

## Sounds

| File | Source | Licence |
| --- | --- | --- |
| `assets/feedback/sounds/combat/feedbacker_parry.ogg` | the parry sound from ULTRAKILL (Hakita, New Blood Interactive), supplied by the author from `Ultrakill_parry.mp3` (the first 285 ms of silence trimmed 2026-10-24, so the sound starts when the punch lands) | **Not licensed to us; kept on purpose** (author ruling, 2026-10-22). An explicit reference to ULTRAKILL's parry in the Feedbacker, which the author holds to be fair use, with precedent for such homages. Fair use is a defence rather than a permission, so this stays a ruling to revisit if the rights holder objects. |
| `assets/feedback/sounds/music/fixit/*.ogg`, `assets/feedback/sounds/music/disc/fixit.ogg` (the same parts mixed at full length) | composed for Feedback by its author in FL Studio (2026-12-29), rendered with a soundfont of Minecraft's note block sounds (Mojang) and the trombone of the SGM v2.01 soundfont (David Shan); the crashes are a stock FL Studio sample (Image-Line) and the thunk is a Hanna-Barbera cartoon sound effect; cut to eight bars and made mono | the composition is Feedback's own; no license text for SGM v2.01 has been found; Image-Line's manual says most FL Studio samples are cleared for commercial use; the Hanna-Barbera library is sold under license by Sound Ideas and no free release of the thunk has been found |
| `assets/feedback/sounds/music/hack/*.ogg`, `assets/feedback/sounds/music/disc/hack.ogg` (the same parts mixed at full length) | composed for Feedback by its author in FL Studio (2026-12-29) with FL Studio's own instruments (3x Osc, FL Keys), its stock drum samples (Image-Line) and the SGM v2.01 soundfont (David Shan); cut to loops and made mono | the composition is Feedback's own; no license text for SGM v2.01 has been found; Image-Line's manual says most FL Studio samples are cleared for commercial use |
| `assets/feedback/sounds/cooking/bgm_great.ogg`, `bgm_success.ogg`, `bgm_fail.ogg`, `fanfare_success.ogg`, `fanfare_fail.ogg` | the cooking-result music and jingles from The Legend of Zelda: Breath of the Wild (Nintendo), supplied by the author as `BGM_CookingGreat.wav`, `BGM_CookingSuccess.wav`, `BGM_CookingFail.wav`, `Cookset_SuccessGreat.wav` and `Cookset_Fail.wav`, converted to Ogg Vorbis unchanged otherwise (2026-10-24). Played by the Prep Table's pour minigame (`client/PrepPourScreen`, `FSounds.COOKING_*`): the music while a pour is judged, then a fanfare as the result is shown | **Not licensed to us; kept on purpose** (author ruling, 2026-10-24). A homage to Breath of the Wild's cooking: five short sounds in a free mod that is not sold and does not compete with the game. That is the author's judgement, not a permission: Nintendo has not licensed these to us, and fair use is a defence rather than a grant. This stays a ruling to revisit, and the files are to be replaced or removed if the rights holder objects. |

### Soundza (library sounds, added through the soundza MCP)

Free sound library, `https://soundza.com`, used through its MCP (`.mcp.json`; workflow in `.claude/skills/add-sound/`). Licence: the **Soundza Standard License** (`https://soundza.com/license`, read 2026-11-12; terms `https://soundza.com/terms`), a custom licence, not CC0 or CC BY.

- Commercial use, royalty-free, perpetual, no attribution required for a sound. Soundza asks a credit to soundza.com once the project is public: a line in the README and on the mod page.
- A sound may be shipped inside a game as part of a New Work and may be modified. It may not be offered as a standalone file or production element, and must not be the primary value of the work. So every Soundza sound is trimmed, converted or layered before it is added, never shipped as downloaded.
- Not allowed: training or fine-tuning any AI model on them, uploading them to sound marketplaces, claiming to have made them.
- Soundza sets removals: `GET /v1/removals` is checked at least monthly, and a listed sound is deleted from the repo and the next release.
- No warranty or indemnity. The library holds user-uploaded and AI-generated sounds; each row records `ai_content` and the creator.

Log every file here. Row: path, Soundza id, creator and title, download date, `ai_content`, what was done to it.

| File | Soundza id, creator, title, date | AI | Edit | Licence |
| --- | --- | --- | --- | --- |
| `assets/feedback/sounds/machine/electromagnet_hum.ogg` | Soundza `cmvl6iev0o13n8bkfxnsb3d9i`, no creator listed, "AC Power Hum Dark", and Soundza `cmv5o1bxk02hp06l4r3w8frog`, no creator listed, "Space Station Hum Loop 3", both 2026-11-14 | no, no | two hums layered: the 1 s steady 50 Hz hum looped to 2.2 s and low-passed at 320 Hz, the station hum cut to 2.2 s, low-passed at 520 Hz and mixed in at 0.6; faded in and out, mono, normalised to -24 LUFS | Soundza Standard License |
| `assets/feedback/sounds/gun/shot_light_0.ogg`, `_1`, `_2` | Soundza `cmvpw0bb2ya1sl982a4ej21gw`, no creator listed, "Pistol Shot", 2026-11-12 | no | converted mono ogg, trimmed, loudness normalised; three takes of the one recording (re-pitched 0.97 / 1.0 / 1.035, EQ shifted), re-pitched again in game | Soundza Standard License |
| `assets/feedback/sounds/gun/shot_heavy_0.ogg`, `_1`, `_2` | Soundza `cmvpw9k9augibke37ww42iwyw`, no creator listed, "AR15 Rifle Shot", 2026-11-12 | no | converted mono ogg, trimmed, loudness normalised; three takes of the one recording (re-pitched 0.97 / 1.0 / 1.035, EQ shifted), re-pitched again in game | Soundza Standard License |
| `assets/feedback/sounds/gun/reload_chamber.ogg` | Soundza `fhzqldhod2ca1pkwse4nkwqc`, no creator listed, "Bullet Chamber Click", 2026-11-12 | no | converted mono ogg, trimmed, normalised, re-pitched in game | Soundza Standard License |
| `assets/feedback/sounds/gun/reload_cock_short.ogg` | Soundza `mdblupcktr09vwygq0yc3awe`, no creator listed, "Short Gun Cock Click", 2026-11-12 | no | same | Soundza Standard License |
| `assets/feedback/sounds/gun/reload_cock_quick.ogg` | Soundza `rrru4xnjrzyu9xt202gvogpt`, no creator listed, "Quick Gun Cock", 2026-11-12 | no | same | Soundza Standard License |
| `assets/feedback/sounds/gun/reload_slide.ogg` | Soundza `jav0n4h85ifg0jz9pw1aucm1`, no creator listed, "Metal Slide Whoosh", 2026-11-12 | no | same | Soundza Standard License |
| `assets/feedback/sounds/gun/reload_clip.ogg` | Soundza `cmvr30lqn2sqmsey9uv8z9kyx`, no creator listed, "Light Mechanical Clip Reload", 2026-11-12 | no | same | Soundza Standard License |
| `assets/feedback/sounds/gun/dry_click.ogg` | Soundza `r1wuv8hrtvqxpmmkg993j5s0`, no creator listed, "Empty Gun Click", 2026-11-12 | no | trimmed from 19.9 s to the first 0.4 s after silence, converted, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/vent_0.ogg`, `_1.ogg` | Soundza `cmv0ggpwp0crg1oddc2p4tlfq`, no creator listed, "Coffeemaker Steam Hiss", 2026-11-12 | no | two cuts of the steady hiss (from 1.0 s and 3.2 s, second pitched down 7%), faded in and out, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/burst.ogg` | Soundza `cmvov0amnw6jw72eeyvuoyd4u`, no creator listed, "Big Explosion Burst", 2026-11-12 | no | trimmed to 1.6 s, converted, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/cook_off.ogg` | Soundza `cmvos5d7qieynp665ntttmkpx`, no creator listed, "Short Firecracker Burst", 2026-11-12 | no | trimmed, converted, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/whiz.ogg` | Soundza `uawyk39p02u7f5nvb8ilis4b`, no creator listed, "Spinning Bullet Whoosh 4", 2026-11-12 | no | trimmed to 1.2 s, converted, normalised, pitched in game | Soundza Standard License |
| `assets/feedback/sounds/gun/ricochet.ogg` | Soundza `whcs8pc4ora3hjf0f0v1h3tj`, no creator listed, "Sharp Metal Ping in G Minor", 2026-11-12 | no | trimmed, converted, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/flame.ogg` | Soundza `cmvl5scb7emqdt09c7rqrimyp`, no creator listed, "Fire Flare Whoosh", 2026-11-12 | no | stereo folded to mono, trimmed, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/pan_flash.ogg` | Soundza `cmvl5l05k9y5z9derlwqjt6wu`, no creator listed, "Torch Ignite Flame", 2026-11-12 | no | resampled from 96 kHz, trimmed, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/draw.ogg` | Soundza `cmvr5uzocb10oywr7slcs2p0t`, no creator listed, "Pistol Holster Draw", 2026-11-12 | no | stereo folded to mono, trimmed, normalised, pitched down for holstering | Soundza Standard License |
| `assets/feedback/sounds/gun/latch.ogg` | Soundza `x60jf5gm22a4j904aycu2t1h`, no creator listed, "Metal Latch", 2026-11-12 | no | stereo folded to mono, trimmed, normalised, pitched down at the Press | Soundza Standard License |
| `assets/feedback/sounds/gun/mode_click.ogg` | Soundza `it5olv0kmgr1c2cmb7tgcm3z`, no creator listed, "Gun Safety Click", 2026-11-12 | no | trimmed from 10.8 s to the first 0.3 s after silence, converted, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/butt.ogg` | Soundza `cmvib4c9u77l6o05u644dyc3i`, no creator listed, "Metal Armor Clank", 2026-11-12 | no | trimmed, converted, normalised, pitched by gun mass | Soundza Standard License |
| `assets/feedback/sounds/gun/press_pour.ogg` | Soundza `cmvl80fqq0qcfpv247kacn2i9`, no creator listed, "Gravel Pour Into Metal Cup", 2026-11-12 | no | stereo folded to mono, trimmed, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/casing_0.ogg` | Soundza `e8dzyhu4cs1t4cczeoffztfo`, no creator listed, "Metallic Case Drop", 2026-11-12 | no | trimmed to 1.0 s, converted, normalised, pitched in game | Soundza Standard License |
| `assets/feedback/sounds/gun/casing_1.ogg` | Soundza `alipporgods91vknn3cliyyw`, no creator listed, "Metallic Bullet Drop 2", 2026-11-12 | no | trimmed to 1.0 s, converted, normalised, pitched in game | Soundza Standard License |
| `assets/feedback/sounds/gun/pulse_shot_0.ogg`, `_1.ogg` | Soundza `cmvl68vo3tl2v0kppofo1ykb0` "Electrical Fault Zap Short", `cmvl6kqmidl7q88v7v3s06sft` "Electric Zap Hit", `cmtm71pa2dlulanj48dmmnofu` "Raw Explosion Hit"; no creators listed, 2026-11-12 | no | three layered: the two zaps trimmed and pitched, the explosion low-passed at 320 Hz as the body; two takes at 1.0 and 0.9 pitch; mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/pump_heavy_0.ogg`, `_1.ogg` | Soundza `cmvpw5mdbejk1jh9wvqruf4fx` "Shotgun Reload", no creator listed, 2026-11-12 | no | blast cut away, the cocking tail kept (0.45 s on); second take pitched down 6%; mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/pump_quick.ogg` | Soundza `exxnljmbtfdz7l6pqsr7ht6d` "Long Slow Gun Cock", no creator listed, 2026-11-12 | no | first stroke only (0-0.48 s), faded out, pitched down 4%, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/shot_suppressed.ogg` | derived from our own recording, no Soundza sound | no | low-passed at 1.8 kHz, softened, faded; no new library sound | n/a |
| `assets/feedback/sounds/gun/hit_flesh_1.ogg`, `_2`, `_3` | Soundza `cmviabb3h3e5vea48zzxxee4g`, no creator listed, "Wet Impact Flesh Hit", 2026-11-12 | no | converted mono ogg, trimmed, low-passed, loudness normalised; three takes of the one recording (re-pitched 0.92 / 1.0 / 1.1) | Soundza Standard License |
| `assets/feedback/sounds/gun/hit_armour_1.ogg`, `_2`, `_3` | Soundza `cmvib8np21p61i9czwyh63ztu` "Metal Armor Block" layered with `cmuymqzse000h06n5uykvmpnd` "Light Armor" (the second re-pitched up and quieter), no creators listed, 2026-11-12 | no | mono ogg, two layers mixed, trimmed, normalised; three takes (re-pitched 0.9 / 1.0 / 1.12) | Soundza Standard License |
| `assets/feedback/sounds/gun/hit_marker.ogg` | Soundza `cmv5n0d7m013q06l4kqtau4a0` "Tick 4" layered with `cmv5n0d7m013p06l4zl2vjk47` "Tick 2" (re-pitched down), no creators listed, 2026-11-12 | no | mono ogg, two layers mixed, trimmed, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/hit_kill.ogg` | same two ticks, 2026-11-12 | no | both re-pitched down to about half, mixed, echo added, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/egun_charge.ogg` | Soundza `cmvl5y91unbtibpah2pg5h3m7` "Electric Charge Buildup" layered with Soundza `cmv0i6i8f01es06l8zeko8cis` "Electric Power Up", no creator listed, 2026-11-13 | no | slice of the buildup sped up 4x, mixed with the power-up shimmer (faster, pitched up), faded, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/egun_spin.ogg` | Soundza `cmv5o1bxk02hi06l4ph0110q1` "Electricity Loop" layered with Soundza `cmukhw12zchlnfrswmrsxo5cr` "Toy Electric Motor Spin", no creator listed, 2026-11-13 | no | two slices mixed, low-passed, crossfaded into a seamless loop, mono; pitch and volume follow the spin in game | Soundza Standard License |
| `assets/feedback/sounds/gun/egun_cell_in.ogg` | Soundza `cmukd12m4g9vicnwfsu84ndb2` "Jack Plug Insert" layered with Soundza `cmv5mx2p1008w06l44cimlw81` "Lockbox Key Insert 2", no creator listed, 2026-11-13 | no | plug cut to 0.6 s over the key click pitched down 15%, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/egun_cell_out.ogg` | Soundza `cmukd12m4g9vicnwfsu84ndb2` "Jack Plug Insert" layered with Soundza `cmv5mx2p1008w06l44cimlw81` "Lockbox Key Insert 2", no creator listed, 2026-11-13 | no | plug reversed over the key click pitched down 30% and delayed, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/egun_flat.ogg` | Soundza `cmvl67ogefvi2yvo8qx577rf4` "Electric Noise Zap", no creator listed, 2026-11-13 | no | 0.35 s slice, pitched down 20%, low-passed, faded, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/combat/cast_punch_0.ogg`, `_1`, `_2` | Soundza `cmviagkpmupanw2cy0kylnn8x` "Body Punches and Hits" layered with Soundza `cmvia7p83xtw8o2zvqweoz31k` "Deep Punch Thud", no creators listed, 2026-11-27 | no, no | three different hits cut out of the 15.7 s collection (0.4 s each, high-passed at 80 Hz) with the thud cut from its own onset (0.16 s in) under them, low-passed at 600 Hz; re-pitched 1.0 / 0.94 / 1.06, mixed, faded, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/combat/cast_whoosh_0.ogg`, `_1` | Soundza `cmujf7pu9quz9w3a7xfrhofyt` "Fast Air Whoosh" layered with Soundza `cmw7o5ji1e2x3rub9t2r7tq30` "Quick Dash Whoosh", no creators listed, 2026-11-27 | no, no | air whoosh trimmed from its swell with the dash whoosh under it; second take pitched up 15% / dash down 15%; faded, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/combat/cast_slam.ogg` | Soundza `cmujfj249qoihsspc4q3yzwqj` "Dark Boom Impact" layered with Soundza `cmvia7p83xtw8o2zvqweoz31k` "Deep Punch Thud", no creators listed, 2026-11-27 | no, no | boom cut to 1.0 s and low-passed at 2.5 kHz, thud cut from its onset, pitched down 20% and low-passed at 450 Hz; mixed, faded, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/combat/cast_surge.ogg` | Soundza `cmvjp7aggjaxdapqczkuen6mw` "Dark Sci-Fi Charge Up" layered with Soundza `cmujfj249qoihsspc4q3yzwqj` "Dark Boom Impact", no creators listed, 2026-11-27 | no, no | rising end of the charge-up (0.45 s on) with the boom's first 0.5 s pitched down 35% and low-passed at 600 Hz as the hit under it; mixed, faded, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/combat/cast_lock.ogg` | our own `gun/mode_click.ogg` and `gun/latch.ogg` (Soundza `it5olv0kmgr1c2cmb7tgcm3z` "Gun Safety Click" and `x60jf5gm22a4j904aycu2t1h` "Metal Latch", see above), 2026-11-27 | no | click pitched up 10% with the latch pitched down 10% and delayed 50 ms under it; faded, mono, normalised; no new library sound | Soundza Standard License |
| `assets/feedback/sounds/combat/cast_slash_0.ogg`, `_1` | Soundza `cmvibjpbkxdnwqn8rv6y4j6ag` "Flesh Slice Whoosh", Soundza `rob33slyxifhax0lup22e4qr` "Knife Slice 2" and Soundza `cmujf7pu9quz9w3a7xfrhofyt` "Fast Air Whoosh", no creators listed, 2026-11-27 | no, no, no | three layered: the flesh slice as the body (high-passed at 130 Hz, lift at 450 Hz), the knife slice high-passed at 500 Hz as the bite, the air whoosh low-passed at 1.8 kHz and mixed in very low for a little weight; soft-clipped, then a short room reverb (convolution with a decaying noise burst we generate); second take pitched (0.92 / 1.12); faded, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/combat/cast_veil.ogg` | Soundza `cmvjpgqofcy99mqz094dkyrc6` "Poof Into Smoke" layered with Soundza `cmujf7pu9quz9w3a7xfrhofyt` "Fast Air Whoosh", no creators listed, 2026-11-27 | no, no | poof pitched down 30%, air whoosh pitched down 25% and low-passed at 1.6 kHz under it; faded in and out, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/combat/cast_mend.ogg` | Soundza `cmv5p0bmj00lu06l5smf0v89t` "Rip" layered with Soundza `cmvr5puo6zd9adpo75fhrnm4a` "Clothes Rustling Short", no creators listed, 2026-11-27 | no, no | cloth tear pitched down 15% (a bandage torn) over 0.9 s of fabric rustle, low-passed at 5 kHz; faded, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/combat/cast_guard.ogg` | Soundza `cmvib8uukzu202ro96i4yj33q` "Armor Block", Soundza `cmvib9k7s026ofsqqiauupns9` "Steel Chain Plate Drop" and Soundza `cmw7qst9g0jgddxeiveyyhzof` "Heavy Impact Thud", no creators listed, 2026-11-27 | no, no, no | three layered, all pitched up: the armour clang as the main strike (0.19 s on, pitched up 30%, high-passed at 250 Hz, 4.5 kHz lift), the plate drop's impact pitched up 20% at 40% level for clatter, the thud pitched up 15%, low-passed at 900 Hz at about a fifth level; soft-clipped, then a short metallic ring tail (convolution with a band-passed 2.5 to 8 kHz noise burst we generate, decaying over about 0.8 s), faded, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/combat/cast_shatter_0.ogg`, `_1` | Soundza `cmsf4reqo001b04juhzolh5t6` "Glass Breaking" layered with Soundza `cmvr4w80rncgitsblvdyu16td` "Glass Vial Shatter", no creators listed, 2026-11-27 | no, no | break cut to 0.9 s / 0.7 s with the vial's shatter and splash under it (resampled from 96 kHz); two takes (pitch 0.95 and 1.12), faded, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/combat/cast_crack.ogg` | Soundza `cmvl88ntheitfaspdk5m1akni` "Stone Crash Impact" layered with Soundza `cmvl8ekgokjqsl165llzpae2k` "Rock Break", no creators listed, 2026-12-22 | no, no | crash pitched down 15%, break pitched down 25% under it at 0.6; mixed, cut to 1.6 s; faded, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/combat/cast_root.ogg` | Soundza `cmvl83i5lcig3mzso6rqlgpsd` "Heavy Stone Push" layered with Soundza `cmvl83dkl5j1ozubuhqwx39x0` "Stone Scrape Drag", no creators listed, 2026-12-22 | no, no | push pitched down 20%, scrape pitched down 30% under it at half level; low-passed at 4 kHz, cut to 1.4 s; faded, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/combat/cast_anvil.ogg` | Soundza `cmx5jfro32de3jklmqjbthh8e` "Blacksmith Hammer Strike", no creator listed, 2026-12-22 | no | the first strike cut out, pitched down 20%, short echo added; faded, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/combat/cast_wall.ogg` | Soundza `cmvr3382e6m9p6ibnjv7fgkh2` "Heavy Gate Slam with Courtyard Echo" layered with Soundza `cmtkhh02q1mq87niprjy4e5an` "Deep Industrial Impact", no creators listed, 2026-12-22 | no, no | gate cut from its slam and pitched down 15%, impact pitched down 10% under it at 0.6; cut to 1.5 s; faded, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/combat/cast_bell.ogg` | Soundza `ii7zu8ze1bmorp35tnxurnqn` "Hard Metallic Bell Hit", no creator listed, 2026-12-22 | no | pitched down 50% over a second copy pitched down 65%, echo added for a 2 s toll; faded, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/combat/cast_hush.ogg` | Soundza `cmv5mzdr700uz06l4uwb0n52s` "Knife Sheathe", no creator listed, 2026-12-22 | no | pitched down 15%, low-passed at 5 kHz, cut to 0.5 s; faded, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/combat/cast_heart.ogg` | Soundza `cmve063razfhpvghgxvdbbtzc` "Deep Heartbeat Hit", no creator listed, 2026-12-22 | no | pitched down 10%, low-passed at 500 Hz; re-pitched again in game; faded, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/combat/cast_breath.ogg` | Soundza `cmx8c9rbws6iun8v4mzok0518` "Breath Inhale", no creator listed, 2026-12-22 | no | pitched up 10%, high-passed at 120 Hz, cut to 1 s; faded, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/combat/cast_whirl.ogg` | Soundza `cmwx9mnmu00pc08jpwzvd1xsz` "Blade 2", no creator listed, 2026-12-22 | no | pitched up 10%, cut to its first 0.55 s; faded, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/egun_refill.ogg` | Soundza `cmujgkdir0d6az57rbe7iwhsh` "Bright Notification Chime", no creator listed, 2026-11-13 | no | pitched down 15%, echo, faded, mono, quietened | Soundza Standard License |
| `assets/feedback/sounds/gun/egun_power_on.ogg` | Soundza `cmv0i6i8f01et06l8exyy3emc` "Electric Power Down" layered with Soundza `cmvl6hzhtig134ug4ku2f1bmz` "Soft Digital Whoosh", no creator listed, 2026-11-13 | no | power-down slice reversed so it rises, low-passed, under the whoosh pitched down 10%, faded, mono | Soundza Standard License |
| `assets/feedback/sounds/gun/egun_power_off.ogg` | Soundza `cmv0i6i8f01et06l8exyy3emc` "Electric Power Down" layered with Soundza `cmvl6hzhtig134ug4ku2f1bmz` "Soft Digital Whoosh", no creator listed, 2026-11-13 | no | power-down slice low-passed under the whoosh pitched down 30%, faded, mono | Soundza Standard License |
| `assets/feedback/sounds/gun/egun_bank.ogg` | Soundza `cmvl67ogefvi2yvo8qx577rf4` "Electric Noise Zap", no creator listed, 2026-11-13 | no | first 0.7 s chopped with a 38 Hz tremolo, pitched down 10%, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/egun_dynamo.ogg` | Soundza `cmukhw12zchlnfrswmrsxo5cr` "Toy Electric Motor Spin" layered with Soundza `cmv5mx2p1008w06l44cimlw81` "Lockbox Key Insert 2", no creator listed, 2026-11-13 | no | first 0.9 s of the spin low-passed under the key click pitched down 40%, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/egun_tether.ogg` | Soundza `cmvl6luz5xk0y09uxqjbc9369` "Electrical Buzz Static", no creator listed, 2026-11-13 | no | 0.6 s slice band-passed 200 Hz to 3 kHz, faded, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/egun_split.ogg` | Soundza `cmvjoblok352khvw7h4mcpbfq` "Magic Missiles Launch", no creator listed, 2026-11-13 | no | first 0.7 s high-passed at 400 Hz, faded, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/egun_fork.ogg` | Soundza `cmvl67ogefvi2yvo8qx577rf4` "Electric Noise Zap", no creator listed, 2026-11-13 | no | 0.6 s slice pitched up 25%, double echo, faded, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/egun_hit_body.ogg` | Soundza `cmvl67ogefvi2yvo8qx577rf4` "Electric Noise Zap", no creator listed, 2026-11-13 | no | 0.4 s slice pitched down 15%, low-passed, faded, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/egun_hit_block.ogg` | Soundza `cmvl67ogefvi2yvo8qx577rf4` "Electric Noise Zap" layered with Soundza `cmv5mx2p1008w06l44cimlw81` "Lockbox Key Insert 2", no creator listed, 2026-11-13 | no | 0.35 s slice pitched up 10% and high-passed over the key click pitched down 25%, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/egun_pellet.ogg` | Soundza `cmvjoblok352khvw7h4mcpbfq` "Magic Missiles Launch", no creator listed, 2026-11-13 | no | 1 s slice pitched down 20%, low-passed, faded, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/egun_pellet_hit.ogg` | Soundza `cmvl67ogefvi2yvo8qx577rf4` "Electric Noise Zap" layered with Soundza `cmvjoblok352khvw7h4mcpbfq` "Magic Missiles Launch", no creator listed, 2026-11-13 | no | zap slice low-passed at 900 Hz and pitched down 20% over a low-passed tail of the launch, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/egun_cutoff.ogg` | Soundza `cmvl6ffr1xmhh7nw34twrq8l7` "Dark Sci-Fi Power Down" layered with Soundza `cmv5mx2p1008w06l44cimlw81` "Lockbox Key Insert 2", no creator listed, 2026-11-13 | no | first 0.7 s faded and pitched up 20% over the key click pitched down 20%, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/egun_hot_lock.ogg` | Soundza `cmvl6ffr1xmhh7nw34twrq8l7` "Dark Sci-Fi Power Down" layered with Soundza `cmv5mx2p1008w06l44cimlw81` "Lockbox Key Insert 2", no creator listed, 2026-11-13 | no | first 1.1 s pitched down 25%, low-passed, over the key click pitched down 45%, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/egun_overheat.ogg` | Soundza `cmvl6luz5xk0y09uxqjbc9369` "Electrical Buzz Static", no creator listed, 2026-11-13 | no | 1 s slice high-passed at 500 Hz with an 0.8 s fade-in so it rises, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/egun_shock.ogg` | Soundza `cmvl67ogefvi2yvo8qx577rf4` "Electric Noise Zap" layered with Soundza `cmvl6luz5xk0y09uxqjbc9369` "Electrical Buzz Static", no creator listed, 2026-11-13 | no | first 0.8 s of the zap over a 0.8 s slice of the buzz at half level, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/egun_zoom.ogg` | Soundza `cmv0i6i8f01es06l8zeko8cis` "Electric Power Up", no creator listed, 2026-11-13 | no | 0.9 s slice pitched down 30%, low-passed, faded in and out, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/egun_blip.ogg` | Soundza `cmvcmg962fgioul3nwtiwxjwt` "Futuristic UI Blip", no creator listed, 2026-11-13 | no | two copies pitched 1.3 and 1.6 offset 60 ms, faded, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/shot_smoothbore_1.ogg` | Soundza `cmvpw7cuxe4a7fepekqvcx6mt`, no creator listed, "Shotgun Shot Crisp", 2026-11-19 | no | pitched down 10 percent, converted to mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/shot_smoothbore_2.ogg` | Soundza `cmvpwakpgtli97vbnqg7tarez`, no creator listed, "Remington 870 Shotgun", 2026-11-19 | no | trimmed to 0.8 s with a fade, pitched down 8 percent, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/hit_stone.ogg` | Soundza `cmv5o3mqs02np06l4c341oqiw` and `cmv5myxln00re06l4mn7r1d1k`, no creator listed, "Rock Hit 1 and Stones 4", 2026-11-19 | no | layered (the second trimmed to 0.25 s, quieter), mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/hit_metal.ogg` | Soundza `cmv5o3mqs02mx06l4snfeezy8`, no creator listed, "Metal Falling 3", 2026-11-19 | no | pitched up 30 percent, trimmed to 0.3 s with a fade, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/hit_wood.ogg` | Soundza `cmv5o3mqs02nw06l48e1chyni`, no creator listed, "Wood Hit 1", 2026-11-19 | no | pitched down 15 percent, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/hit_glass.ogg` | Soundza `cmv5o3mqs02m606l4d9e7h7w1`, no creator listed, "Glass Breaking 1", 2026-11-19 | no | trimmed to the first 0.3 s with a fade, pitched up 10 percent, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/hit_soft.ogg` | Soundza `cmvl7xuizwcgdfmn86isk75cm`, no creator listed, "Rock Hit Dirt Impact", 2026-11-19 | no | trimmed from 1.5 s to 0.5 s with a fade, pitched up 15 percent, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/stock_open.ogg` | Soundza `x60jf5gm22a4j904aycu2t1h`, no creator listed, "Metal Latch", 2026-11-19 | no | pitched down 15 percent, mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/gun/bipod_deploy.ogg` | Soundza `cmv5mzdr700ur06l4ltoaazjx` and `cmv5o3mqs02mx06l4snfeezy8`, no creator listed, "Metal Handcuffs Lock 2 and Metal Falling 3", 2026-11-19 | no | layered (the lock trimmed to 0.5 s; the clang trimmed to 0.25 s, pitched down 20 percent, delayed 140 ms), mono, normalised | Soundza Standard License |
| `assets/feedback/sounds/terminal/app_key.ogg` | Soundza `cmukcw3uhdxlbqeqotebabmhg` "Mechanical Keyboard Keystroke", no creator listed, 2026-11-17 | no | re-pitched 0.8, mono, normalised to -22 LUFS | Soundza Standard License |
| `assets/feedback/sounds/terminal/app_deny.ogg` | Soundza `cmujgouuydwtkv2uiqv8j4cqr` "Access Denied Buzz", no creator listed, 2026-11-17 | no | re-pitched 0.7, low-passed at 2.4 kHz, mono, normalised to -20 LUFS | Soundza Standard License |
| `assets/feedback/sounds/terminal/app_hack.ogg` | Soundza `cmvjp6944xq99a9279bj26olo` "Short Laser Charge Up", no creator listed, 2026-11-17 | no | re-pitched 1.1, high-passed at 200 Hz, normalised to -20 LUFS | Soundza Standard License |
| `assets/feedback/sounds/terminal/app_found.ogg` | Soundza `cmukcc2txkea6expgzboxjtzq` "Synth Power-Up Ascending", no creator listed, 2026-11-17 | no | re-pitched 0.85, faded out over 0.5 s, mono, normalised to -18 LUFS | Soundza Standard License |
| `assets/feedback/sounds/notebook/card_deal.ogg` | Soundza `cmuke7x6ec5fz1afi31x1jw66` "Playing Card Deal", no creator listed, 2026-11-18 | no | re-pitched 1.08, mono, normalised to -22 LUFS | Soundza Standard License |
| `assets/feedback/sounds/notebook/card_play.ogg` | Soundza `cmv0il4an008w06l5fcehf274` "Card Place 1", no creator listed, 2026-11-18 | no | re-pitched 0.95, mono, normalised to -20 LUFS | Soundza Standard License |
| `assets/feedback/sounds/notebook/card_burn.ogg` | Soundza `cmv0gp82z008306i90mgj38f5` "Paper Crumple 1", no creator listed, 2026-11-18 | no | cut to 1 s, re-pitched 1.1, faded out, mono, normalised to -22 LUFS | Soundza Standard License |
| `assets/feedback/sounds/notebook/page_found.ogg` | Soundza `cmvr5wf48wesazniiz82gr124` "Page Turn Long Crisp" and Soundza `cmvcmgxpuvpqbjdx0i99c21ia` "Glockenspiel Success Chime", no creators listed, 2026-11-18 | no, no | two layered: the page turn re-pitched 0.95, the chime cut to 1.8 s, re-pitched 0.95 and delayed 250 ms; faded out, mono, normalised to -18 LUFS | Soundza Standard License |
| `assets/feedback/sounds/radial/anchor.ogg` | Soundza `cmv5myxln00pk06l4k2n4ezfs`, no creator listed, "Chain 2", 2026-11-26 | no | re-pitched to 0.78, echo added; silence trimmed, mono ogg, normalised to -18 LUFS (cast radial wedge sound) | Soundza Standard License |
| `assets/feedback/sounds/radial/brute.ogg` | Soundza `cmv5myxln00re06l4mn7r1d1k`, no creator listed, "Stones 4", 2026-11-26 | no | re-pitched to 0.6, bass lifted; silence trimmed, mono ogg, normalised to -18 LUFS (cast radial wedge sound) | Soundza Standard License |
| `assets/feedback/sounds/radial/chaos.ogg` | Soundza `cmvl6li3vnm290a2qraorzgvw`, no creator listed, "Digital Zap", 2026-11-26 | no | re-pitched to 0.9, vibrato (18 Hz) added; silence trimmed, mono ogg, normalised to -18 LUFS (cast radial wedge sound) | Soundza Standard License |
| `assets/feedback/sounds/radial/observation.ogg` | Soundza `cmujgk0w3z23uz7qcnnl2rvd3`, no creator listed, "Ping", 2026-11-26 | no | re-pitched to 0.7, long echo added; silence trimmed, mono ogg, normalised to -18 LUFS (cast radial wedge sound) | Soundza Standard License |
| `assets/feedback/sounds/radial/onslaught.ogg` | Soundza `cmv5myxln00pe06l4oyydaroa`, no creator listed, "Blade 3", 2026-11-26 | no | re-pitched to 0.85; silence trimmed, mono ogg, normalised to -18 LUFS (cast radial wedge sound) | Soundza Standard License |
| `assets/feedback/sounds/radial/proficiency.ogg` | Soundza `cmujgjvu4qv4wjkdblnmiv3sa`, no creator listed, "Beep Ping", 2026-11-26 | no | re-pitched to 1.5, short echo added; silence trimmed, mono ogg, normalised to -18 LUFS (cast radial wedge sound) | Soundza Standard License |
| `assets/feedback/sounds/radial/veil.ogg` | Soundza `cmv0gp82y006x06i9qjh30aos`, no creator listed, "Shh 1", 2026-11-26 | no | re-pitched to 0.8, echo added; silence trimmed, mono ogg, normalised to -18 LUFS (cast radial wedge sound) | Soundza Standard License |

## Skins

| File | Source | Licence |
| --- | --- | --- |
| `assets/feedback/textures/entity/feedbacker_skin.png` | a Minecraft skin supplied by the author; only its right arm is drawn, as the Feedbacker's sleeve | Author's own supply; creator and licence not recorded. Confirm before any public release. |
| `assets/feedback/textures/entity/knuckleblaster_skin.png` | the left arm (base and outer layer) of a V2 ULTRAKILL Minecraft skin from Planet Minecraft (`V2-Ultrakill-on-planetminecraft-com.png`), supplied by the author; only the left arm is kept, drawn as the Knuckleblaster's sleeve | Creator and licence not recorded. Confirm before any public release. |
| `assets/feedback/textures/entity/whiplash_skin.png` | the Knuckleblaster's skin arm (above) with every saturated pixel's hue turned a third of the way round the wheel, so red reads green; no pixel redrawn | As the Knuckleblaster's skin: creator and licence not recorded. Confirm before any public release. |
| `assets/feedback/textures/entity/pip_boy_skin.png`, `assets/feedback/textures/item/pip_boy.png` | drawn for Feedback in pxl; the idea of a wrist computer is Fallout's, no asset of it is used | Original art |

### cleannrooster/forg-cleannrooster-assets (skill tree icons, 2026-10-23)

Free for any use including commercial, attribution appreciated, covers only what that repo holds (its README). Copied unmodified, tree-node icons for the `K` skill screen. Credit: cleannrooster.

| Feedback file | Source path |
| --- | --- |
| `textures/gui/skill/wider_window.png` | `spell/64/prepare64.png` |
| `textures/gui/skill/quick_recovery.png` | `spell/64/time_dilate.png` |
| `textures/gui/skill/tight_redirect.png` | `spell/64/homing.png` |
| `textures/gui/skill/hard_stagger.png` | `spell/64/skullcrusher64.png` |
| `textures/gui/skill/riposte.png` | `spell/64/devastating_cut64.png` |
| `textures/gui/skill/long_roll.png` | `spell/64/blink.png` |
| `textures/gui/skill/extra_iframes.png` | `spell/64/overload.png` |
| `textures/gui/skill/wall_kick.png` | `spell/64/upheaval.png` |
| `textures/gui/skill/pistol_whip.png` | `spell/64/buckshot.png` |
| `textures/gui/skill/chamber.png` | `spell/64/amethystburst.png` |
| `textures/gui/skill/dual.png` | `spell/battlemage/replicating_missile.png` |
| `textures/gui/skill/spin.png` | `spell/soulwarden/seismic_cry.png` |
| `textures/gui/skill/blade_edge.png` | `spell/64/cleave64.png` |
| `textures/gui/skill/blade_flourish.png` | `spell/battlemage/frost_fan.png` |
| `textures/gui/skill/mace_weight.png` | `spell/64/glacialhammer.png` |
| `textures/gui/skill/mace_quake.png` | `spell/64/slam64.png` |
| `textures/gui/skill/spear_reach.png` | `spell/64/spear_throw.png` |
| `textures/gui/skill/spear_vault.png` | `spell/64/vaulting_slam64.png` |
| `textures/gui/skill/iron_grip.png` | `spell/soulwarden/heavy_strike.png` |

Animation clip (2026-10-23, same licence as above, copied unmodified): `assets/feedback/player_animations/slice.json` is `anim/ability/slice.json`, played by `client/SwingClips` through playerAnimator.

### cleannrooster/forg-cleannrooster-assets (skill icons, batch 2, 2026-10-24)

Same source and licence as the batch above (free for any use, attribution appreciated, credit cleannrooster). Copied unmodified, one icon per skill node that had none. Node icons for the seven trees. A third batch (2026-11-20) gave the last 89 nodes an icon from the repo's unused `spell/` files; related nodes share an icon when they share a figure (fine_eye and sharper_eye).

| Feedback file | Source path |
| --- | --- |
| `textures/gui/skill/roll_with_it.png` | `spell/soulwarden/pilgrimage.png` |
| `textures/gui/skill/brace.png` | `spell/soulwarden/ancestral_guardian.png` |
| `textures/gui/skill/shield_wall.png` | `spell/64/glacier.png` |
| `textures/gui/skill/advance.png` | `spell/64/sonicboom.png` |
| `textures/gui/skill/settle.png` | `spell/soulwarden/ancestral_totem.png` |
| `textures/gui/skill/challenge.png` | `spell/legacy/challenge.png` |
| `textures/gui/skill/throwback.png` | `spell/64/scorching_ray.png` |
| `textures/gui/skill/answer.png` | `spell/legacy/reengage.png` |
| `textures/gui/skill/slip.png` | `spell/legacy/frost_burst.png` |
| `textures/gui/skill/reckoning.png` | `spell/64/supernova.png` |
| `textures/gui/skill/reprisal.png` | `spell/64/eldritch_blast.png` |
| `textures/gui/skill/rebuke.png` | `spell/legacy/rebuke.png` |
| `textures/gui/skill/return_fire.png` | `spell/64/arcane_launch.png` |
| `textures/gui/skill/braced.png` | `spell/legacy/bulwark.png` |
| `textures/gui/skill/braced_fire.png` | `spell/battlemage/frost_glyph.png` |
| `textures/gui/skill/human_shield.png` | `spell/legacy/protect.png` |
| `textures/gui/skill/muzzle_stagger.png` | `spell/64/sonicboom.png` |
| `textures/gui/skill/bayonet.png` | `spell/legacy/knife_throw.png` |
| `textures/gui/skill/point_blank.png` | `spell/legacy/focus_shot.png` |
| `textures/gui/skill/grab.png` | `spell/legacy/beartrap.png` |
| `textures/gui/skill/throw.png` | `spell/legacy/throwbomb.png` |
| `textures/gui/skill/bowling.png` | `spell/legacy/monkeyslam.png` |
| `textures/gui/skill/punish.png` | `spell/64/power_word_kill.png` |
| `textures/gui/skill/stomp.png` | `spell/legacy/collapse.png` |
| `textures/gui/skill/cleave.png` | `spell/legacy/cleave.png` |
| `textures/gui/skill/whirl.png` | `spell/legacy/whirlingblades.png` |
| `textures/gui/skill/hamstring.png` | `spell/legacy/eviscerate.png` |
| `textures/gui/skill/quake_leap.png` | `spell/64/flame_geyser.png` |
| `textures/gui/skill/brand.png` | `spell/64/combustion.png` |
| `textures/gui/skill/overheat.png` | `spell/64/greater_combust.png` |
| `textures/gui/skill/scorch.png` | `spell/64/scorching_agony.png` |
| `textures/gui/skill/pin_down.png` | `spell/64/snare.png` |
| `textures/gui/skill/muzzle_flash.png` | `spell/64/arcane_nova.png` |
| `textures/gui/skill/dazzle.png` | `spell/soulwarden/soulflare.png` |
| `textures/gui/skill/concussive.png` | `spell/battlemage/fire_burst.png` |
| `textures/gui/skill/wide_pin.png` | `spell/64/frozen_resonance.png` |
| `textures/gui/skill/held_pin.png` | `spell/64/deep_chill.png` |
| `textures/gui/skill/rending_heel.png` | `spell/legacy/lightningslash.png` |
| `textures/gui/skill/searing_strike.png` | `spell/battlemage/flame_torrent.png` |
| `textures/gui/skill/forge_slam.png` | `spell/64/greater_fireball.png` |
| `textures/gui/skill/pry_open.png` | `spell/soulwarden/spiderlightning.png` |
| `textures/gui/skill/marked_rounds.png` | `spell/64/agonizingblast.png` |
| `textures/gui/skill/disarm_shot.png` | `spell/64/magic_missile.png` |
| `textures/gui/skill/slide.png` | `spell/legacy/lightningstep.png` |
| `textures/gui/skill/steady_barrage.png` | `spell/legacy/riflebarrage.png` |
| `textures/gui/skill/called_shot.png` | `spell/battlemage/aether_ray.png` |
| `textures/gui/skill/dead_eye.png` | `spell/64/enders_gaze.png` |
| `textures/gui/skill/coin_flip.png` | `spell/battlemage/sky_shard.png` |
| `textures/gui/skill/second_mark.png` | `spell/battlemage/sigil_of_consumption.png` |
| `textures/gui/skill/round_the_corner.png` | `spell/battlemage/lightning_tendrils.png` |
| `textures/gui/skill/mark_and_fire.png` | `spell/legacy/detonate_mines.png` |
| `textures/gui/skill/recoil_vault.png` | `spell/legacy/vaulting_slam.png` |
| `textures/gui/skill/keen_eye.png` | `spell/battlemage/arcanopulse.png` |
| `textures/gui/skill/far_end.png` | `spell/64/icestorm.png` |
| `textures/gui/skill/close_work.png` | `spell/legacy/spellstrike.png` |
| `textures/gui/skill/vault.png` | `spell/legacy/phoenix_dive.png` |
| `textures/gui/skill/patient_hand.png` | `spell/legacy/meditate.png` |
| `textures/gui/skill/jab.png` | `spell/legacy/flicker_strike.png` |
| `textures/gui/skill/lunge.png` | `spell/legacy/flame_slash.png` |
| `textures/gui/skill/sweep.png` | `spell/legacy/amethyst_slash.png` |
| `textures/gui/skill/chop.png` | `spell/legacy/finalstrike.png` |
| `textures/gui/skill/uppercut.png` | `spell/legacy/skullcrusher.png` |
| `textures/gui/skill/flurry.png` | `spell/legacy/featherstorm.png` |
| `textures/gui/skill/rising_tempo.png` | `spell/soulwarden/galvanize.png` |
| `textures/gui/skill/frenzy.png` | `spell/battlemage/tempest.png` |
| `textures/gui/skill/catch_breath.png` | `spell/legacy/coldbuff.png` |
| `textures/gui/skill/spring_heel.png` | `spell/legacy/bolster.png` |
| `textures/gui/skill/kick.png` | `spell/legacy/feather_lash.png` |
| `textures/gui/skill/breach_kick.png` | `spell/legacy/shield_charge.png` |
| `textures/gui/skill/dropkick.png` | `spell/legacy/phoenix_down.png` |
| `textures/gui/skill/axe_kick.png` | `spell/legacy/divine_smite.png` |
| `textures/gui/skill/wall_force.png` | `spell/legacy/siege_cascade.png` |
| `textures/gui/skill/wall_crush.png` | `spell/legacy/manastorm.png` |
| `textures/gui/skill/feint.png` | `spell/legacy/lights_out.png` |
| `textures/gui/skill/draw_switch.png` | `spell/legacy/pocket_mortar.png` |
| `textures/gui/skill/swing.png` | `spell/legacy/eldritchblast.png` |
| `textures/gui/skill/snap_volley.png` | `spell/legacy/laytrap.png` |
| `textures/gui/skill/walking_fire.png` | `spell/legacy/fire_burst.png` |
| `textures/gui/skill/quick_hands.png` | `spell/legacy/prepare.png` |
| `textures/gui/skill/steady_lungs.png` | `spell/legacy/defiance_of_destiny.png` |
| `textures/gui/skill/adrenaline.png` | `spell/legacy/righteous_fervor.png` |
| `textures/gui/skill/shake_off.png` | `spell/32/monkeyreflect.png` |
| `textures/gui/skill/cauterize.png` | `spell/64/flameray.png` |
| `textures/gui/skill/wind_back.png` | `spell/64/ice_nova.png` |
| `textures/gui/skill/grit_teeth.png` | `spell/battlemage/word_of_pain.png` |
| `textures/gui/skill/break_free.png` | `spell/64/icebarrage.png` |
| `textures/gui/skill/callused_hands.png` | `spell/64/combust.png` |
| `textures/gui/skill/sear_shut.png` | `spell/battlemage/ignition.png` |
| `textures/gui/skill/blood_up.png` | `spell/legacy/rally.png` |
| `textures/gui/skill/breather.png` | `spell/legacy/whirling_assault.png` |
| `textures/gui/skill/last_stand.png` | `spell/legacy/soul_of_vengeance.png` |
| `textures/gui/skill/hot_clear.png` | `spell/legacy/fire_spellstrike.png` |
| `textures/gui/skill/dodge_charge.png` | `spell/legacy/arcane_blink.png` |
| `textures/gui/skill/spent_case_draw.png` | `spell/legacy/arcane_burst.png` |
| `textures/gui/skill/field_dressing.png` | `spell/legacy/consecrate.png` |
| `textures/gui/skill/second_breath.png` | `spell/legacy/encore.png` |
| `textures/gui/skill/shadow_step.png` | `spell/legacy/arcane_barrage.png` |
| `textures/gui/skill/ambush.png` | `spell/legacy/deathchill.png` |
| `textures/gui/skill/quiet_roll.png` | `spell/legacy/thesis.png` |
| `textures/gui/skill/slip_past.png` | `spell/legacy/arctic_armor.png` |
| `textures/gui/skill/smoke_step.png` | `spell/64/scorchingwind.png` |
| `textures/gui/skill/thick_smoke.png` | `spell/legacy/combustion.png` |
| `textures/gui/skill/vanish.png` | `spell/legacy/icenova.png` |
| `textures/gui/skill/long_shadow.png` | `spell/legacy/frostgrasp.png` |
| `textures/gui/skill/pocket_sand.png` | `spell/legacy/frostslash.png` |
| `textures/gui/skill/grit.png` | `spell/legacy/reverberation_brand.png` |
| `textures/gui/skill/wall_smash.png` | `spell/legacy/dynamo.png` |
| `textures/gui/skill/far_roll.png` | `spell/legacy/disengage.png` |
| `textures/gui/skill/wall_run.png` | `spell/legacy/echoes1.png` |
| `textures/gui/skill/wall_rebound.png` | `spell/legacy/echoes2.png` |
| `textures/gui/skill/braced_draw.png` | `spell/deprecated/copy/sniper.png` |
| `textures/gui/skill/plant_feet.png` | `spell/soulwarden/bind.png` |
| `textures/gui/skill/dig_in.png` | `spell/soulwarden/maelstromtotem.png` |
| `textures/gui/skill/plate_up.png` | `spell/deprecated/copy/resonating_shield.png` |
| `textures/gui/skill/phalanx.png` | `spell/deprecated/copy/divine_intervention.png` |
| `textures/gui/skill/pavise.png` | `spell/deprecated/copy/shield_throw.png` |
| `textures/gui/skill/lee_side.png` | `spell/deprecated/malformed/whirling_64.png` |
| `textures/gui/skill/point_blank_draw.png` | `spell/deprecated/copy/mark_of_vengeance.png` |
| `textures/gui/skill/shove.png` | `spell/64/sharedsuffering.png` |
| `textures/gui/skill/rising_uppercut.png` | `spell/deprecated/copy/skyward_strike.png` |
| `textures/gui/skill/roll_with_kick.png` | `spell/deprecated/copy/phoenixdive.png` |
| `textures/gui/skill/rend.png` | `spell/deprecated/copy/amethystslash.png` |
| `textures/gui/skill/sunder.png` | `spell/legacy/devastating_cut.png` |
| `textures/gui/skill/kindle.png` | `spell/deprecated/copy/flickering_flame.png` |
| `textures/gui/skill/barge.png` | `spell/deprecated/copy/overpower.png` |
| `textures/gui/skill/stampede.png` | `spell/deprecated/copy/seismic_cry.png` |
| `textures/gui/skill/powder_burn.png` | `spell/deprecated/copy/flame_burst.png` |
| `textures/gui/skill/barbed_shaft.png` | `spell/deprecated/copy/exploding_feathers.png` |
| `textures/gui/skill/gouge.png` | `spell/deprecated/copy/searingblade.png` |
| `textures/gui/skill/tear_straps.png` | `spell/legacy/xslash.png` |
| `textures/gui/skill/burning_ground.png` | `spell/deprecated/copy/flaming_cascade.png` |
| `textures/gui/skill/overwatch.png` | `spell/invocation/gon.png` |
| `textures/gui/skill/suppressing_fire.png` | `spell/deprecated/copy/spitfire.png` |
| `textures/gui/skill/crack_vial.png` | `spell/legacy/place_mortar.png` |
| `textures/gui/skill/fume.png` | `spell/soulwarden/tendrils.png` |
| `textures/gui/skill/cascade.png` | `spell/projectile/wave.png` |
| `textures/gui/skill/tainted_wound.png` | `spell/legacy/arcaneflourish.png` |
| `textures/gui/skill/quarry_mark.png` | `spell/invocation/gon2.png` |
| `textures/gui/skill/size_up.png` | `spell/64/runic_invocation.png` |
| `textures/gui/skill/hardness_gap.png` | `spell/64/shatter.png` |
| `textures/gui/skill/right_tool.png` | `spell/deprecated/copy/magnify.png` |
| `textures/gui/skill/soft_spot.png` | `spell/deprecated/copy/shatter.png` |
| `textures/gui/skill/opening.png` | `spell/deprecated/copy/frostblink.png` |
| `textures/gui/skill/exploit.png` | `spell/deprecated/copy/fireoverdrive.png` |
| `textures/gui/skill/tell.png` | `spell/invocation/heo.png` |
| `textures/gui/skill/pressure_point.png` | `spell/deprecated/copy/sonic_strike.png` |
| `textures/gui/skill/culling.png` | `spell/battlemage/drain_essence.png` |
| `textures/gui/skill/edge.png` | `spell/deprecated/copy/gleamingblade.png` |
| `textures/gui/skill/quench.png` | `spell/deprecated/copy/mass_hypothermia.png` |
| `textures/gui/skill/conductor.png` | `spell/deprecated/copy/lightningoverdrive.png` |
| `textures/gui/skill/case_file.png` | `spell/deprecated/copy/echoes.png` |
| `textures/gui/skill/pattern.png` | `spell/invocation/deathchill.png` |
| `textures/gui/skill/herd_read.png` | `spell/invocation/heo2.png` |
| `textures/gui/skill/read_the_room.png` | `spell/invocation/rah.png` |
| `textures/gui/skill/spoor.png` | `spell/invocation/rah2.png` |
| `textures/gui/skill/read_the_draw.png` | `spell/deprecated/copy/echofall.png` |
| `textures/gui/skill/far_sight.png` | `spell/soulwarden/soulfirebastion.png` |
| `textures/gui/skill/called_draw.png` | `spell/deprecated/copy/dagger_toss64.png` |
| `textures/gui/skill/held_draw.png` | `spell/deprecated/copy/frostvert.png` |
| `textures/gui/skill/tipping_point.png` | `spell/deprecated/copy/sigil_of_hope.png` |
| `textures/gui/skill/thread_the_gap.png` | `spell/deprecated/malformed/floujrish.png` |
| `textures/gui/skill/pummel_pin.png` | `spell/deprecated/copy/grandstanding.png` |
| `textures/gui/skill/twin_reload.png` | `spell/legacy/frost_spellstrike.png` |
| `textures/gui/skill/running_bolt.png` | `spell/deprecated/malformed/maelstrom.png` |
| `textures/gui/skill/practised_reload.png` | `spell/invocation/onearcane.png` |
| `textures/gui/skill/quick_draw.png` | `spell/deprecated/copy/voltaic_burst.png` |
| `textures/gui/skill/quarry_breath.png` | `spell/deprecated/copy/lesser_divine_smite.png` |
| `textures/gui/skill/tend.png` | `spell/deprecated/copy/healing_feathers.png` |
| `textures/gui/skill/cut_loose.png` | `spell/deprecated/malformed/arcane_force.png` |
| `textures/gui/skill/fume_ward.png` | `spell/64/armageddon.png` |
| `textures/gui/skill/slow_dose.png` | `spell/invocation/freezeaura.png` |
| `textures/gui/skill/iron_stomach.png` | `spell/deprecated/copy/oath_of_grace.png` |
| `textures/gui/skill/snap_shot.png` | `spell/deprecated/copy/seraph_strike.png` |
| `textures/gui/skill/hushed_step.png` | `spell/deprecated/malformed/frostbloom0.png` |
| `textures/gui/skill/muffled_boots.png` | `spell/invocation/twoarcane.png` |
| `textures/gui/skill/soft_hands.png` | `spell/deprecated/copy/snuffout.png` |
| `textures/gui/skill/light_foot.png` | `spell/deprecated/copy/frostflourish.png` |
| `textures/gui/skill/running_start.png` | `spell/deprecated/copy/flourish.png` |
| `textures/gui/skill/fleet.png` | `spell/deprecated/malformed/tempest.png` |
| `textures/gui/skill/concealed_carry.png` | `spell/deprecated/copy/frostoverdrive.png` |
| `textures/gui/skill/hush_the_kill.png` | `spell/invocation/nullinvoke.png` |
| `textures/gui/skill/dull_edge.png` | `spell/deprecated/copy/frozenblade.png` |
| `textures/gui/skill/clawhold.png` | `spell/battlemage/devastation.png` |
| `textures/gui/skill/opening_cut.png` | `spell/deprecated/copy/flameslash.png` |

### KosmX/minecraftPlayerAnimator (`1.21` branch, `../PlayerAnimator-reference`)

**MIT** (Copyright (c) 2022 KosmX). Used as a dependency, not copied: `dev.kosmx.player-anim:player-animation-lib-forge:2.0.4+1.21.1`, jarJar'd. API read from its source and README; nothing taken.

19 of the 24 emote-format clips from `anim/ability` (cleave, flourish, whirl, stabend and fist_flurry_right were tried and removed) are in `assets/feedback/player_animations/`, copied unmodified (2026-10-23). `shield_bash.json` is not emote format and was not copied.

### Better Combat (Zsolt Molnar, all rights reserved; `../BetterCombat-reference`, 1.21.1 branch)

**Nothing of it is copied, bundled or shipped; it is a required mod that players install** (`neoforge.mods.toml`, client side; pinned in the test pack by `build-and-deploy.sh`). `client/UpswingSwing` calls its `PlayerAttackAnimatable` (compile-only dependency) to play its clips with its own upswing gearing, and plays its sounds by event id, and calls its `playAttackParticles` with our own placements (keyed by clip, read from its trail design, nothing copied; its `TrailParticles` table of placement values and its other particle code rejected) and a colour from the weapon's material; `SwingClips` and the Feedbacker parry use its punch. Its attack rules (weapon-attributes files, hitboxes, timing, the attack key) are not used: our code decides them. The README invites mods to integrate through its JSON API and to reference its bundled clips; this is a deeper, Java-level use of the same pieces, and the author's ruling on it has not been asked (author's decision 2026-10-24: proceed, with the notice below). A log warning and a once-per-session chat line say to report problems to Feedback, never to Better Combat. `LICENSING.md` carries no §7 exception for it yet.

### Croptopia (`development` branch, `../Croptopia-reference`)

**MIT** (Copyright (c) 2020 Thonk, Rainbowcraft2). Sprite files only, copied unmodified (2026-10-25) for named foods; no code taken.

| Ours (`assets/feedback/textures/item/`) | Croptopia (`assets/croptopia/textures/item/`) |
|---|---|
| `french_fries.png` | `french_fries.png` |
| `potato_chips.png` | `potato_chips.png` |
| `mashed_potatoes.png` | `mashed_potatoes.png` |
| `tomato.png` | `tomato.png` |
| `onion.png` | `onion.png` |
| `garlic.png` | `garlic.png` |
| `cabbage.png` | `cabbage.png` |
| `corn.png` | `corn.png` |
| `rice.png` | `rice.png` |
| `steamed_rice.png` | `steamed_rice.png` |
| `soybean.png` | `soybean.png` |
| `chile_pepper.png` | `chile_pepper.png` |
| `ginger.png` | `ginger.png` |
| `pepper.png` | `pepper.png` |
| `salsa.png` | `salsa.png` |
| `turnip.png` | `turnip.png` |
| `block/cabbage_crop_stage0.png` | `block/cabbage_crop_stage0.png` |
| `block/cabbage_crop_stage1.png` | `block/cabbage_crop_stage1.png` |
| `block/cabbage_crop_stage2.png` | `block/cabbage_crop_stage2.png` |
| `block/cabbage_crop_stage3.png` | `block/cabbage_crop_stage3.png` |
| `item/cabbage_seed.png` | `item/cabbage_seed.png` |
| `block/onion_crop_stage0.png` | `block/onion_crop_stage0.png` |
| `block/onion_crop_stage1.png` | `block/onion_crop_stage1.png` |
| `block/onion_crop_stage2.png` | `block/onion_crop_stage2.png` |
| `block/onion_crop_stage3.png` | `block/onion_crop_stage3.png` |
| `item/onion_seed.png` | `item/onion_seed.png` |
| `block/garlic_crop_stage0.png` | `block/garlic_crop_stage0.png` |
| `block/garlic_crop_stage1.png` | `block/garlic_crop_stage1.png` |
| `block/garlic_crop_stage2.png` | `block/garlic_crop_stage2.png` |
| `block/garlic_crop_stage3.png` | `block/garlic_crop_stage3.png` |
| `item/garlic_seed.png` | `item/garlic_seed.png` |
| `block/turnip_crop_stage0.png` | `block/turnip_crop_stage0.png` |
| `block/turnip_crop_stage1.png` | `block/turnip_crop_stage1.png` |
| `block/turnip_crop_stage2.png` | `block/turnip_crop_stage2.png` |
| `block/turnip_crop_stage3.png` | `block/turnip_crop_stage3.png` |
| `item/turnip_seed.png` | `item/turnip_seed.png` |
| `block/soybean_crop_stage0.png` | `block/soybean_crop_stage0.png` |
| `block/soybean_crop_stage1.png` | `block/soybean_crop_stage1.png` |
| `block/soybean_crop_stage2.png` | `block/soybean_crop_stage2.png` |
| `block/soybean_crop_stage3.png` | `block/soybean_crop_stage3.png` |
| `item/soybean_seed.png` | `item/soybean_seed.png` |
| `block/tomato_crop_stage0.png` | `block/tomato_crop_stage0.png` |
| `block/tomato_crop_stage1.png` | `block/tomato_crop_stage1.png` |
| `block/tomato_crop_stage2.png` | `block/tomato_crop_stage2.png` |
| `block/tomato_crop_stage3.png` | `block/tomato_crop_stage3.png` |
| `item/tomato_seed.png` | `item/tomato_seed.png` |
| `block/corn_crop_stage0.png` | `block/corn_crop_stage0.png` |
| `block/corn_crop_stage1.png` | `block/corn_crop_stage1.png` |
| `block/corn_crop_stage2.png` | `block/corn_crop_stage2.png` |
| `block/corn_crop_stage3.png` | `block/corn_crop_stage3.png` |
| `item/corn_seed.png` | `item/corn_seed.png` |
| `block/chile_pepper_crop_stage0.png` | `block/chile_pepper_crop_stage0.png` |
| `block/chile_pepper_crop_stage1.png` | `block/chile_pepper_crop_stage1.png` |
| `block/chile_pepper_crop_stage2.png` | `block/chile_pepper_crop_stage2.png` |
| `block/chile_pepper_crop_stage3.png` | `block/chile_pepper_crop_stage3.png` |
| `item/chile_pepper_seed.png` | `item/chile_pepper_seed.png` |
| `block/rice_crop_stage0.png` | `block/rice_crop_stage0.png` |
| `block/rice_crop_stage1.png` | `block/rice_crop_stage1.png` |
| `block/rice_crop_stage2.png` | `block/rice_crop_stage2.png` |
| `block/rice_crop_stage3.png` | `block/rice_crop_stage3.png` |
| `item/rice_seed.png` | `item/rice_seed.png` |
| `block/ginger_crop_stage0.png` | `block/ginger_crop_stage0.png` |
| `block/ginger_crop_stage1.png` | `block/ginger_crop_stage1.png` |
| `block/ginger_crop_stage2.png` | `block/ginger_crop_stage2.png` |
| `block/ginger_crop_stage3.png` | `block/ginger_crop_stage3.png` |
| `item/ginger_seed.png` | `item/ginger_seed.png` |
| `block/pepper_crop_stage0.png` | `block/pepper_crop_stage0.png` |
| `block/pepper_crop_stage1.png` | `block/pepper_crop_stage1.png` |
| `block/pepper_crop_stage2.png` | `block/pepper_crop_stage2.png` |
| `block/pepper_crop_stage3.png` | `block/pepper_crop_stage3.png` |
| `item/pepper_seed.png` | `item/pepper_seed.png` |
| `item/cucumber.png` | `item/cucumber.png` |
| `item/cucumber_seed.png` | `item/cucumber_seed.png` |
| `block/cucumber_crop_stage0.png` | `block/cucumber_crop_stage0.png` |
| `block/cucumber_crop_stage1.png` | `block/cucumber_crop_stage1.png` |
| `block/cucumber_crop_stage2.png` (modified: flowers drawn on) | `block/cucumber_crop_stage2.png` |
| `block/cucumber_crop_stage3.png` (modified: fruit drawn on) | `block/cucumber_crop_stage3.png` |
| `fried_egg.png` | `sunny_side_eggs.png` |

Mob-effect icons (2026-10-30), all from `malcolmriley/unused-textures` (CC BY 4.0, Malcolm Riley) as placeholder art for the potion effects. The four marked "cropped" are single 18x18 icons cut from `gui/hud_potions.png`, otherwise unmodified.

| Feedback file | Source path |
| --- | --- |
| `textures/mob_effect/adrenaline.png` | `items/mobdrop_heart.png` |
| `textures/mob_effect/winded.png` | `items/mobdrop_ghastbladder.png` |
| `textures/mob_effect/fine_palate.png` | `items/alchemy_illicit_pharma_herb.png` |
| `textures/mob_effect/antivenom.png` | `items/alchemy_illicit_pharma_syringe.png` |
| `textures/mob_effect/radiation_ward.png` | `items/alchemy_illicit_pharma_pills.png` |
| `textures/mob_effect/assay.png` | `items/artifact_bullion.png` |
| `textures/mob_effect/steady_hand.png` | `items/artifact_amulet.png` |
| `textures/mob_effect/smelters_blood.png` | `items/artifact_ammolite.png` |
| `textures/mob_effect/haste.png` | `items/artifact_star.png` |
| `textures/mob_effect/green_thumb.png` | `items/seeds_generic_sprouting.png` |
| `textures/mob_effect/static_ground.png` | `items/artifact_lodestone.png` |
| `textures/mob_effect/heat_ward.png` | `gui/hud_potions.png` (cropped, second icon) |
| `textures/mob_effect/quench.png` | `gui/hud_potions.png` (cropped, fourth icon) |
| `textures/mob_effect/second_wind.png` | `gui/hud_potions.png` (cropped, fifth icon) |
| `textures/mob_effect/featherstep.png` | `gui/hud_potions.png` (cropped, seventh icon) |
| `textures/mob_effect/thornskin.png` | `items/alchemy_illicit_pharma_resin.png` |
| `textures/mob_effect/springheel.png` | `items/armor_boots_wicker.png` |
| `textures/mob_effect/slipstream.png` | `items/mobdrop_silverfishdust.png` |
| `textures/mob_effect/stoneskin.png` | `items/armor_chest_pewter.png` |


## KaleidoscopeCookery (design only)

Studied 2026-11-01 (BSD-3 code, CC BY-NC-SA assets, 1.21.1-neoforge). Taken: the idea that a held tool plus right-click is the whole cooking interface and that cookware shows its state in the world (pan items, particles, sound). Rejected: per-cookware recipe types, hidden quality ratios, fixed stir counts and phase timers, infinite-fuel stoves. No code or asset used (`machine/skillet/`, `client/SkilletRenderer`).

## Belt cleat and still band (2026-11-05)

From `malcolmriley/unused-textures` (CC BY 4.0, Malcolm Riley). `textures/block/belt_cleat.png` is an unmodified copy of `items/material_bar_rubber.png`; `textures/block/conveyor_belt_still.png` is the first 16x16 frame of the animated `conveyor_belt.png`, cropped, shown while a belt is stopped.

## Ore ladder forms (2026-11-05)

From `malcolmriley/unused-textures` (CC BY 4.0, Malcolm Riley). The three form sprites are luminance-only copies (greyscaled and stretched to the light range of the other `item/form/*` sprites, so `client/FormTint` can tint them per ore); `red_mud.png` is an unmodified copy.

| Feedback file | Source path |
| --- | --- |
| `textures/item/form/crushed.png` | `items/chunk_raw_ore_1.png` (greyscaled) |
| `textures/item/form/concentrate.png` | `items/material_dust_clay.png` (greyscaled) |
| `textures/item/form/tailings.png` | `items/material_dust_dark_ash.png` (greyscaled) |
| `textures/item/red_mud.png` | `items/dust_red_metal.png` |

`textures/item/belt_module_hood.png` is an unmodified copy of unused-textures `items/material_plastic_sheet.png`; `textures/item/belt_module_linear.png` of `items/part_electronic_coil_copper.png` (CC BY 4.0, Malcolm Riley).
| `textures/block/liquor.png` (+ `.mcmeta`) | `fluids/fluid_strange_gray.png` (unmodified; tinted per liquor at runtime) |
| `textures/item/rare_earth_residue.png` | `items/material_dust_demersal.png` (unmodified) |

Greyscale item sprites (2026-11-06), luminance-only copies that `client/ModularClient` and `client/FormTint` tint per material. `item/modular/grey/charge_dynamite.png` is `items/tool_dynamite.png` from malcolmriley/unused-textures (CC BY 4.0, Malcolm Riley). `item/modular/grey/vanilla_{iron_ingot,copper_ingot,gold_ingot,netherite_ingot,netherite_scrap,gunpowder,glass_bottle,stick,bowl}.png` are the Minecraft 1.21.1 item textures of those names, reduced to luminance and stretched to full brightness (Mojang's assets, shipped modified inside a mod for the game).

`item/form/paper_case.png` (2026-11-06) is a copy of `item/form/case.png` (a luminance-only sprite from malcolmriley/unused-textures, CC BY 4.0, Malcolm Riley), kept as a stand-in for the paper cartridge case until it gets a sprite of its own; it is tinted per material at runtime.

## Grappling Hook Mod

yyon's mod (GPL-3.0, `1.21.1` branch, commit `3539c57`, read 2026-11-07) for the grapple's feel. Design only; the code is written fresh against Mojang names and Feedback's rules.

**Taken (the idea):** the line as a list of bends round block edges with the pendulum hung from the nearest one (`SegmentHandler`; here `combat/tether/RopeWrap`, a different algorithm: nearest box edge to the blocked segment, no recursion); a motor that ramps up (here a winch drum spin-up); slowing near the anchor; direction input while swinging and keeping momentum through air drag (`AirfrictionController`); jumping off the rope; two hooks balanced rather than solved in turn. Sites say so: `RopeWrap`, `client/GrappleSwing`.

**Not taken:** the whole customization record, modifier GUI and ten upgrade items (free scalars with no physical cause; Feedback's fittings are parts); block-id attach lists (identity); the flat infinite motor, look-steered "smart motor", rocket, forcefield, ender staff, wall-run, slide and double-jump enchantments (no mechanism behind them); hook magnet aim assist; `phaserope` and `sticky` toggles (they patch a missing rope model); its entity yank (Feedback's entity anchors, mass-based drag and Throw replace it); its trusting client position sync (strain and parting stay on the server); auto-attach when the bent line runs out.

Village freight (2026-11-07), from `malcolmriley/unused-textures` (CC BY 4.0, Malcolm Riley): `textures/item/depot_link_card.png` is an unmodified copy of `items/part_punchcard_written_2.png`. The Ledger Board, Market Cross and village pieces use Minecraft 1.21.1 block textures by name (Mojang assets, referenced not copied).

Shield look (2026-11-09): `textures/entity/modular_shield.png` is Mojang's `shield_base_nopattern.png` desaturated to greyscale so the face, rim and grip materials can tint it (a Mojang asset, used as the ore overlays are).

Worn armour look (2026-11-09): `textures/models/armor/modular_layer_1.png` and `modular_layer_2.png` are Mojang's `iron_layer_1.png` and `iron_layer_2.png` desaturated to greyscale and brightened so the plate's dye colour tints them (Mojang assets, used as the ore overlays are). `textures/models/armor/modular_gear_layer_1.png` and `modular_gear_layer_2.png`, the surface of the worn extra pieces, and the per-variant `modular_shell_*.png` and `modular_var_*.png` sheets with their `_accent` overlays, are written by `art/armour/sheets.py`: the shell outlines of the plate variants follow the same iron layers, and every surface is painted by us in `art/armour/paint.px.js` (the mail weave follows the open chequer of Mojang's chainmail, no pixels copied).

- `item/form/machine_bolt.png`, `item/form/rivet.png`, `item/form/screw.png` (fastener form sprites): `items/part_metal_bolts.png`, `items/part_plate_rivets.png` and `items/part_plate_rivets_2.png` from malcolmriley/unused-textures (CC BY 4.0, Malcolm Riley), reduced to luminance (greyscale form sprites tinted at runtime). Placeholder art.
- `item/form/rolled_screw.png`, `item/form/cut_screw.png`, `item/form/rolled_machine_bolt.png`, `item/form/cut_machine_bolt.png` (thread-form fastener sprites): unmodified copies of `item/form/screw.png` and `item/form/machine_bolt.png` above (same source and licence). Placeholder art until the art batch.

- `textures/block/engineering_table_top.png` (Engineering Table top): unmodified copy of `blocks/device_workbench_top.png` from malcolmriley/unused-textures (CC BY 4.0, Malcolm Riley). Placeholder art; the sides reuse `metal_steel_block.png`.
- `textures/block/auto_engineer_side.png`, `textures/block/auto_engineer_top.png` (Auto Engineer): unmodified copies of `blocks/device_gearbox_sides.png` and `blocks/device_gearbox_ends.png` from malcolmriley/unused-textures (CC BY 4.0, Malcolm Riley). Placeholder art; the bottom reuses `metal_steel_block.png`.

- `textures/item/hafted/handle_*` and the vanilla-shaped `head_*` layers (haft, pickaxe, axe, shovel, hoe, sword and maul heads and their mirrored sets): derived from Minecraft's own `stick`, `bone`, `iron_pickaxe`, `iron_axe`, `iron_shovel`, `iron_hoe`, `iron_sword` and `mace` item textures (greyscaled, cut into layers); Minecraft assets are reused as the author allows. The remaining hafted layers are original art.

Pulse gun part icons (2026-11-12), all from `malcolmriley/unused-textures` (CC BY 4.0, Malcolm Riley), reduced to luminance with alpha kept so `client/ModularClient` tints each by its part's material: `item/modular/grey/part_pulse_capacitor.png` (`items/part_electronic_capacitor_1.png`, the seat), `part_governor_valve.png` (`items/part_electronic_thermionicvalve_1.png`, the heat governor), `part_pump_inductor.png` (`items/part_electronic_inductor.png`, the pump charge), `part_zoom_coil.png` (`items/part_electronic_coil_copper.png`, the zoom charge) and `part_heat_gauge.png` (`items/part_electronic_condenser.png`, the heat gauge). The hold-charge trigger and the beam lens reuse the existing `part_metal_spring.png` and `gem_lens.png` sprites.

Stand-in art pass (2026-11-13), from `malcolmriley/unused-textures` (CC BY 4.0, Malcolm Riley). Suit module part icons, luminance-only copies (stretched to 40..255, alpha kept) that `client/ModularClient` tints per material: `item/modular/grey/part_electronic_motor_1.png` (`items/part_electronic_motor_1.png`, actuator), `part_chainlinks.png` (`items/part_chainlinks.png`, tread), `part_cheesecloth_bag.png` (`items/part_cheesecloth_bag.png`, filter), `part_cannister.png` (`items/part_cannister.png`, thruster), `part_electronic_coil_copper.png` (`items/part_electronic_coil_copper.png`, coil), `tool_oilcan.png` (`items/tool_oilcan.png`, dispenser). The other module icons reuse existing grey sprites (`gem_lens`, `part_metal_spring`, `part_metal_alloy_sheet_2`, `part_metal_plate_heavy_cladding`). `textures/item/alchemy_pot_ceramic.png` and `alchemy_pot_sealed.png` are unmodified copies of the same-named `items/` files (soup crock and dish crock). Placed bed: `textures/block/cushion_white_ends_1.png` and `cushion_white_sides.png` are unmodified copies of the same-named `blocks/` files (mattress and pillow, tinted by the cover); `textures/block/plank_plywood_grey.png` is `blocks/plank_plywood.png` reduced to luminance (110..255) so the frame's material tints it.

Stand-in art pass part 2 (2026-11-13), from `malcolmriley/unused-textures` (CC BY 4.0, Malcolm Riley), luminance-only copies (stretched to 40..255, alpha kept) that `client/ModularClient` tints per material: `item/modular/grey/bed_mattress.png` (`items/part_fabric_white.png`) and `item/modular/grey/part_electronic_insulated_wire.png` (`items/part_electronic_insulated_wire.png`, suit module wiring). The suit module casing reuses `part_metal_box_small.png`.

Curio item layers `textures/item/modular/curio/<type>_<layer>.png`: drawn in pxl (original art), except these, derived from malcolmriley/unused-textures (CC BY 4.0, Malcolm Riley), reduced to luminance and cut into layers: `ring_0` from `items/artifact_plain_copper_ring.png`, `ring_1` and `ring_2` from `items/artifact_diamond_ring.png`, `pendant_0`, `pendant_1` and `pendant_2` from `items/artifact_amulet.png`. The part icon `textures/item/modular/curio/ring_band.png` is the `ring_0` band.

Drawn in pxl for the same pass (original art, no licence row needed): `item/part/shears_blade.png`, `item/part/spellbook_{cover,clasp,inlay}.png`, `item/modular/grey/bed.png`, `item/modular/grey/bed_frame.png`, `item/dough_flat.png`, `item/flatbread_dough_flat.png`, `item/dough_roll.png`, `item/pastry_dough_lattice.png`, `item/skewer.png`, `item/skewer_satay.png`, `item/light_meter.png`, `item/reach_probe.png`, `block/gas_cell_bladder.png`, `block/gas_cell_membrane.png`.

Stand-in art pass part 3 (2026-11-13), from `malcolmriley/unused-textures` (CC BY 4.0, Malcolm Riley). Luminance-only copies (stretched to 40..255, alpha kept) that `client/ModularClient` tints per material: `item/modular/grey/part_electronic_dualcoil_0.png` (`items/part_electronic_dualcoil_0.png`, the machine winding) and `part_electronic_chip_2.png` (`items/part_electronic_chip_2.png`, the suit module). Reactor rods: `item/fuel_rod.png` is an unmodified copy of `items/part_metal_alloy_rod.png`, `item/breeder_rod.png` of `items/part_metal_steel_rod.png`, and `item/enriched_fuel_rod.png` is `part_metal_alloy_rod.png` recoloured to a green hue. The grey copper-ingot placeholder `vanilla_copper_ingot.png` is deleted.

Jet and freewheel art pass (2026-11-16), from `malcolmriley/unused-textures` (CC BY 4.0, Malcolm Riley). `textures/block/jet_intake.png` and `jet_intake.png.mcmeta` (jet intake end, animated fan) are unmodified copies of `blocks/industrial_metal_duct_fan.png` and its mcmeta; `textures/block/jet_exhaust.png` (jet nozzle end) is an unmodified copy of `blocks/industrial_metal_duct_intake.png`; `textures/block/freewheel_housing.png` (freewheel housing) is an unmodified copy of `blocks/device_gearbox_clutch_off.png`. Luminance-only copies (stretched to 40..255, alpha kept) that `client/ModularClient` tints per material: `item/modular/grey/part_jet_compressor.png` (`items/part_metal_alloy_bearing.png`, stacked compressor stages) and `part_jet_nozzle.png` (`items/part_metal_alloy_flange.png`, the flared nozzle).

Powder-route item sprites (2026-11-25), from `malcolmriley/unused-textures` (CC BY 4.0, Malcolm Riley), recoloured (hue and lightness remapped, a few fleck pixels added): `item/iridium_powder.png` and `item/molybdenum_calcine.png` (`items/material_dust_pale.png`), `item/iridium_sponge.png` and `item/gold_amalgam.png` (`items/material_dust_pale_glittery.png`, amalgam with gold flecks), `item/iridium_residue.png` (`items/material_crystal_black_shards.png`), `item/iridium_green_compact.png` and `item/rhenium_green_compact.png` (`items/material_crystal_flat.png`, flecked), `item/rhenium_oxide.png` (`items/material_crystal_sulfur_embedded.png`), `item/rhenium_powder.png` (`items/material_dust_metal_zinc.png`), `item/rhenium_sponge.png` (`items/material_dust_ore_galena.png`).

Farm, glaze and note item sprites (2026-11-25), from `malcolmriley/unused-textures` (CC BY 4.0, Malcolm Riley), recoloured with a few pixels added: `item/straw.png` (`items/material_fiber_straw.png`), `item/chaff.png` (`items/material_fiber_chaff.png`), `item/taint_glaze.png` (`items/artifact_smallpot.png`, violet glaze drip added), `item/sky_notebook.png` (`items/book_grimoire_celestial.png`, recoloured blue and brass, emblem replaced by three dots). Instrument item sprites (same date), from the same source: `item/spectrometer.png` is an unmodified copy of `items/gem_prism_copperbound.png`, `item/hammer_cam.png` of `items/part_cog_iron.png`, `item/coherer_clapper.png` of `items/part_electronic_magnet_5.png`, and `item/waterjet_head.png` is `items/tool_drill_head_steel.png` with a blue-white jet feather drawn at the tip. Ceramic and filler sprites (same date), from the same source: `item/alumina_green_compact.png` (`items/part_plate_small_clay.png`) and `item/alumina_tile.png` (`items/part_plate_small_ceramic.png`), recoloured off-white; `item/form/glue.png` (`items/material_blob_glue.png`), `item/form/solder_wire.png` (`items/part_electronic_wire_solder.png`) and `item/form/welding_rod.png` (`items/part_metal_steel_rod.png`), reduced to luminance (40..255, alpha kept) so `client/FormTint` tints them per material. `textures/block/form/cloth.png` (2026-11-25) is `blocks/cloth_dry.png` from the same source, reduced to luminance (70..255; greyscale form sprite tinted at runtime).

## CC: Tweaked

MPL-2.0. Design only, no code or assets copied (`control/computer/ComputerStore`, `ComputerFile`, `ComputerMedia`, 2026-11-17).
The design is the one `docs/specs/computer_storage_spec.md` recorded; CC: Tweaked's source was not read when it was built here.

- **Taken:** a computer's files live in an external store keyed by an id, the block and its item carry only the id, the id is allocated
  lazily on first use, one media abstraction (contents, capacity, a default per item), and the store is cleaned of computers that are gone.
- **Rejected:** an integer counter and an `ids.json`, directory-backed mounts, byte capacity and config capacity (capacity is a count of
  files, with a per-item override), alias-on-duplicate ids (a duplicate forks to a new id with a copy), Lua filesystem mounting, and the id in tooltips.

Second use, design only, no code or assets copied (`control/feedtape/Vm`, `Runtime`, 2026-12-10): CC: Tweaked's computer runtime and its
Cobalt Lua VM (Cobalt: MIT) were read on the 1.21.1 branch for how a scripted computer runs inside a server tick.

- **Taken:** an interpreter that keeps call frames as data so it can pause at any instruction, one pause check in the dispatch loop, timers
  counted in game ticks, a bounded event queue, a firm cap on recursion, and the reason for a stop shown on the host.
- **Rejected:** worker threads and wall-clock time slices (work per tick is counted in IR operations, set by the circuit), killing code that
  runs too long without yielding (a Feedtape program over budget pauses and resumes next tick), rebooting on chunk unload (the full run state
  saves), silently dropping the newest event (the oldest is dropped and counted), and tables shared by reference with no memory accounting.

## Chisels & Bits (design only, 2026-11-19)

**Chisels & Bits (ChiselsAndBits/Chisels-and-Bits, MIT, branch `version/1.21.1`, commit 34122620).** *Taken (design only, no code or assets):* the
target voxel of a placement is the hit point nudged half a voxel along the face normal, then the voxel it falls in; air becomes bit storage and
the first placement happens in the same click; the target is previewed as a wireframe without touching the world; one bit item carries its block
as a component and stacks by component equality; a voxel mined gives its bit back. *Rejected:* eligibility by reflecting on which methods a block
class overrides (Feedback's is by shape and tags), the bit bag and virtual bit inventory, a configurable cell size, async storage encoding, the
greedy mesh and shape caches (64 voxels do not need them), the multi-mode area chisel (Feedback's gauge has its own modes), and every asset.
Voxel Case (2026-11-20), *taken (design only):* a whole block carried as one data component, placement that checks the target before it writes. *Rejected:* a stack of 64, ineligibility of block entities (a cell hosts machines), naming by the dominant block, and every asset. Site comments: `vehicle/micro/MicroPlacer.java`, `client/render/MotePreview.java`, `vehicle/micro/VoxelCaseItem.java`.

## Create Simulated, Offroad wheel mount (design only, second read 2026-11-19)

**Create Simulated, `offroad` module (Creators-of-Aeronautics/Simulated-Project, MIT code, all rights reserved for assets).** *Taken (design only, no code or assets):* a
tire carried as data with a radius and a friction floor, so size is a field of the wheel, not a class; ground rays that ignore their own sub-level and reject hits above the
axle and surfaces too steep to stand on; the wheel's visible spin integrated on the client from ground speed over circumference, slipping toward the drive speed as friction falls
(not yet built here). *Rejected:* its round-wheel method (three vertical rays offset by the radius, no collider: Feedback keeps its ring of rim rays), the suspension built into
the mount, preset tire radii as a menu, the redstone brake and steering, drive as a flat force per RPM with no torque limit or inertia, linear lateral grip, friction read from the road
only, the strength dial, and every asset. Site: `vehicle/micro/TireHubBlock.java`, `vehicle/micro/MicroWheels.java`.

## Cinematic Interactions (design only, 2026-11-20)

`neoldev/CinematicInteractions` (original Southware), MIT, 1.21.1 NeoForge branch `main`. No code or assets copied. *Taken (design):* the easing vocabulary (out-back overshoot, windowed beats off one timeline, a hump pulse), motion derived from the time since an event instead of per-widget animation state, slow-in fast-out timing. *Rejected:* the camera rig and hand animation, per-station hard-coded timing, no reduce-motion path, every asset. Site: `client/gui/Feel.java`, `client/gui/GuiStyle.java` (`outBack`, `window`, `hump`, the button press).

## Immersive UI (rejected, 2026-11-20)

`Octo-Studios/immersive-ui`, All Rights Reserved: licence incompatible with GPL-3.0. Source not read, nothing taken, assets never. Considered for the same GUI-feel work as above.

## Thaumaturge (aspects 2026-11-21; material compat 2026-11-22)

`Leclowndu93150/Thaumaturge`, custom source-available licence (publishing barred, MIT on dormancy); the author-chosen reading of §2.1 permits studying the source for format facts. Only the aspect data-map format and aspect ids are used, in our own datagen output (`data/AspectData`). No code, assets, text or values copied.

Aspect rules (2026-11-29, `compat/thaumaturge/api/ThaumaturgeAspectRules`, `ThaumaturgeModularAspects`, `mixin/thaumaturge/AspectResolveMixin`), read at commit `999486b`. Taken: the recipe derivation rule (share kept, rounding, recipe kind order), the equipment aspect rule, the public contributor event and index interface, and the index builder's resolve method as an injection point. Rejected: code, assets, text and aspect values.

Scan keys by build (2026-11-29, `compat/thaumaturge/ScanComposition`, `mixin/thaumaturge/ScanGenericMixin`, `InventoryScanMixin`, `LensReadoutMixin`, `AspectOverlayMixin`), read at commit `999486b`. Taken, as injection points: the names of the generic scan subject, the three readout classes and methods, and the scan key call. Rejected: code, assets and text.

Per-aspect essentia (2026-11-25, `scripts/gen_essentia_materials.py`, `process/ComponentItem`), read at commit `999486b`. Taken, as interop facts: the aspect ids and which two aspects make each compound, the essentia crystal item and its aspect component's id and field name, that thaumium is iron with praecantatio and terra, and the crucible recipe format and thaumium's research gate id (`data/feedback/recipe/crucible/`). Rejected: code, assets, text, aspect colours and recipe amounts.

Infusion enchantments on modular tools (2026-12-27, `mixin/thaumaturge/InfusionToolMixin`), read at commit `999486b` and checked against the 1.1.0 jar. Taken, as an injection point: `InfusionEnchantmentHelper.canApply` and its tool tag test. Rejected: code, assets and text.

Smelters on the thermal model (2026-12-15, `mixin/thaumaturge/EssentiaSmelterHeatMixin`, `InfernalFurnaceHeatMixin`), read at commit `999486b` and checked against the 1.1.0 jar. Taken, as injection points and facts: the class, field and method names (`BlockEntitySmelter` `igniteFuel`, `cookTimeFor`, `serverTick`, `fuelRemaining`, `itemSlots`; `BlockEntityInfernalFurnace` `getCookingRecipe`), that the smelter burns a stack's burn time and dissolves in `points * 2` ticks, and that the infernal furnace looks up a smelting recipe. Rejected: its bellows count and fixed cook time, its fuel test, its recipe lookup, every figure (ours are invented placeholders in `ForeignHeatTuning`).

Aether freezer, incubator and icestone on the thermal model (2026-12-15, `mixin/aether/*`), read from the source at branch `1.21.1-develop` (LGPL-3.0 code; no asset used) and checked against the 1.5.10 jar. Taken, as injection points and facts: the class and method names (`FreezerBlockEntity`, `AbstractAetherFurnaceBlockEntity.serverTick`, `IncubatorBlockEntity` `serverTick`/`dataAccess`/`saveAdditional`/`loadAdditional`, `IcestoneBlockEntity`, `FreezingBlock.freezeFromRecipe`) and that the freezer and incubator keep lit time and progress in their container data. Rejected: their fixed timers as the only gate and every figure (ours are invented placeholders in `ForeignHeatTuning`).

## Sword Blocking Mechanics (blade-block pose, 2026-11-25)

`Fuzss/sword-blocking-mechanics` (`1.21.1`, `1751444`), MPL-2.0; no Exhibit B incompatibility notice is attached to any source file, so it is read as adaptable into GPL-3.0 code. Taken: the first-person blocking pose values (from snapshot 15w33b), the vanilla attack transform layered on top so a blow can be struck while blocking, holding equip progress at zero while blocking so use start does not dip the item, and the third-person arm offsets (36 degrees up, 30 degrees inward), in `client/combat/SpearClient` and `CombatPose`. Rejected: the "can block" item tag gate (ours is the item's use animation and the `blocking` trait), the PuzzlesLib event layer and mixin stack, the 1.7 third-person item chain, the config toggles, assets.

## Potion Craft: Alchemist Simulator (the brewing stand, 2026-12-26)

By niceplay games; a commercial game, all rights reserved. The brewing stand is a homage to it. No code, art, sound or text was copied or read out of its files: the design was learned by playing it. Taken, as ideas: a map the brew's flask travels, a path per plant, a mortar that lengthens the path, and a bench of hand-worked tools under the map (spoon, ladle, bellows), in `client/minigame/StandScreen`, `BrewBench` and `MortarBowl`. Rejected: its art, its map and recipes, its shop, and the bellows as the source of heat (ours is the fire under the block). Every picture on the screen is drawn in Feedback's own code.

## One Kick (kick, 2026-11-29)

`LostPatrol/OneKick` (`1.21.1`, `0edd38e`), MIT (Copyright (c) 2026 吹泡泡). No code or assets copied. Taken: drawing the player's own leg in first person from the hand render event, and a three-tick strike with a longer eased return, in `client/combat/FirstPersonKick` and `player_animations/kick.json`. Rejected: the leg-only third-person pose, the player model replacement, hiding the right hand, the enchantments and block destruction.

Collisions, in `combat/kick/Launches`: taken, watching a kicked body each tick and hurting it where it really collides, creatures included. Rejected: taking over the body's movement and AI, flight without drag, breaking and passing through blocks, damage from speed without mass.

Recoil, in `combat/kick/Kicking.recoil`: taken, throwing the kicker back off what they struck. Rejected: a reaction along the full look (kicking downward to fly), an impulse from the kick's speed without the masses.

Dust, in `combat/kick/KickFx`: taken, a ring of dust at contact and a trail behind a launched body. Rejected: its particle types and sprites (vanilla particles instead), the shock cone, the debris entities.

Tumble, in `client/combat/KickTumble`: taken, a launched body spinning in flight. Rejected: spinning every kicked body, turning the entity itself.

Charged kick, in `combat/kick/ChargedKick`: taken, holding to wind a kick up and releasing it. Rejected: charging on the plain kick's key, paying in food, a dash to a far target, power growing past a full draw; its charge pose and art.
