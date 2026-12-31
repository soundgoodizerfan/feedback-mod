// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import io.github.soundgoodizerfan.feedback.client.card.cards.PartBenchToolCard;
import io.github.soundgoodizerfan.feedback.client.card.cards.ResearchCard;
import io.github.soundgoodizerfan.feedback.client.card.cards.BrewingIngredientCard;
import io.github.soundgoodizerfan.feedback.client.card.cards.PotionShapeCard;
import io.github.soundgoodizerfan.feedback.client.card.cards.CircuitChainCard;
import io.github.soundgoodizerfan.feedback.client.card.cards.SeparationCard;
import io.github.soundgoodizerfan.feedback.client.card.cards.OreProcessingCard;
import io.github.soundgoodizerfan.feedback.client.card.cards.MinedCard;
import io.github.soundgoodizerfan.feedback.client.card.cards.PressCard;
import io.github.soundgoodizerfan.feedback.process.ProcessTuning;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.core.unit.TuRate;
import io.github.soundgoodizerfan.feedback.process.ClientDeformations;
import io.github.soundgoodizerfan.feedback.process.ClientRemovals;
import io.github.soundgoodizerfan.feedback.process.ClientTable;
import io.github.soundgoodizerfan.feedback.process.Deformation;
import io.github.soundgoodizerfan.feedback.process.Removal;
import io.github.soundgoodizerfan.feedback.process.ThermalProcess;
import io.github.soundgoodizerfan.feedback.process.ThermalProcessTable;
import io.github.soundgoodizerfan.feedback.process.VanillaFallback;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Puts the deformation table and the thermal process table in the recipe browser without
 * pretending either is a recipe book.
 *
 * <h2>No vanilla recipe type, deliberately</h2>
 * JEI's {@code IRecipeCategory<T>} is generic over any type at all, so a category can be built
 * straight from {@link Deformation} -- which means the mod never has to register a vanilla
 * {@code RecipeType}, never appears in the recipe book, and never acquires an API that would let
 * something ask the hammer what it can make. The hammer genuinely does not know; a compatibility
 * layer that implied otherwise would be the mod lying about its own central claim.
 *
 * <h2>Every card is added during registration</h2>
 * The server posts {@code OnDatapackSyncEvent}, which sends our tables, before it sends the vanilla
 * recipes (on login and on {@code /reload} alike), and JEI (re)starts on those recipes. So
 * {@code registerRecipes} sees every table. Nothing is added from the runtime: EMI reads JEI's
 * recipes as soon as the runtime exists, so a card added later is missing there.
 *
 * <h2>One tab for both, not two</h2>
 * A first pass gave the pooled vanilla/modded cooking recipes their own category and their own
 * tab. Wrong call: they are the same question {@link ThermalProcessCategory} already answers --
 * what a fire does to a material -- and a second tab just for "we didn't author this one" is a
 * distinction the player has no reason to care about. {@link ThermalProcessTable} entries and
 * pooled ones are both wrapped as a {@link ThermalProcess} and published under one
 * {@link ThermalProcessCategory#TYPE}. See {@link #pooled} for how a pooled recipe is turned into
 * one without inventing figures nobody wrote down: it only ever carries the two universal floors
 * every vessel already enforces, {@link ProcessTuning#METAL_MIN_TU} and {@link ProcessTuning#FOOD_MAX_TU}.
 *
 * <h2>Vanilla's own categories are hidden here too</h2>
 * The Furnace, Smoker and Blast Furnace never touch a vanilla block class any more (§4f), so
 * JEI's built-in smelting/blasting/smoking categories describe blocks that no longer exist in a
 * normal playthrough.
 */
@JeiPlugin
public class FeedbackJeiPlugin implements IModPlugin {

    @Nullable
    private static IJeiRuntime runtime;

    /** The live JEI runtime, or null before JEI has started (for the dev tool, {@code client/devtool}). */
    @Nullable
    static IJeiRuntime runtime() {
        return runtime;
    }

    /** The item stack JEI's ingredient list or bookmark overlay has under the mouse, or empty: lets the stand screen preview what hovering it would add. */
    public static net.minecraft.world.item.ItemStack hoveredStack() {
        if (runtime == null)
            return net.minecraft.world.item.ItemStack.EMPTY;
        net.minecraft.world.item.ItemStack stack = runtime.getIngredientListOverlay().getIngredientUnderMouse(mezz.jei.api.constants.VanillaTypes.ITEM_STACK);
        if (stack == null)
            stack = runtime.getBookmarkOverlay().getIngredientUnderMouse(mezz.jei.api.constants.VanillaTypes.ITEM_STACK);
        return stack == null ? net.minecraft.world.item.ItemStack.EMPTY : stack;
    }

    @Override
    public ResourceLocation getPluginUid() {
        return Feedback.id("jei");
    }

    @Override
    public void registerVanillaCategoryExtensions(mezz.jei.api.registration.IVanillaCategoryExtensionRegistration registration) {
        registration.getCraftingCategory().addExtension(
                io.github.soundgoodizerfan.feedback.machine.cable.CableRecipe.class, new CableCraftingExtension());
        registration.getCraftingCategory().addExtension(
                io.github.soundgoodizerfan.feedback.machine.arc.ElectrodeTipRecipe.class, new ElectrodeTipCraftingExtension());
        registration.getCraftingCategory().addExtension(
                io.github.soundgoodizerfan.feedback.machine.skillet.SkilletRecipe.class, new SkilletCraftingExtension());
        registration.getCraftingCategory().addExtension(
                io.github.soundgoodizerfan.feedback.machine.stockpot.StockpotRecipe.class, new StockpotCraftingExtension());
        registration.getCraftingCategory().addExtension(
                io.github.soundgoodizerfan.feedback.modular.item.BootstrapToolRecipe.class, new BootstrapGloveExtension());
        registration.getCraftingCategory().addExtension(
                io.github.soundgoodizerfan.feedback.item.GrappleUpgradeRecipe.class, new GrappleUpgradeCraftingExtension());
        registration.getCraftingCategory().addExtension(
                io.github.soundgoodizerfan.feedback.modular.part.DyeRecipe.class, new DyeCraftingExtension());
        registration.getCraftingCategory().addExtension(
                io.github.soundgoodizerfan.feedback.machine.bearing.SliderSpringRecipe.class, new SliderSpringCraftingExtension());
        registration.getCraftingCategory().addExtension(
                io.github.soundgoodizerfan.feedback.item.HotToolRecipe.class, new HotToolCraftingExtension());
        ElectronicsCrafting.register(registration);
        registration.getCraftingCategory().addExtension(io.github.soundgoodizerfan.feedback.machine.ender.EnderPairRecipe.class, new EnderPairCraftingExtension());
        registration.getCraftingCategory().addExtension(io.github.soundgoodizerfan.feedback.machine.ender.DataPairRecipe.class, new EndernetCraftingExtensions.Pair());
        registration.getCraftingCategory().addExtension(io.github.soundgoodizerfan.feedback.machine.ender.EndernetUpgradeRecipe.class, new EndernetCraftingExtensions.Upgrade());
        CodeRecipeExamples.register(registration);
    }

    /**
     * A cut, a board and a circuit are data components, so without this every cut of probe and
     * crystal plate, and every board, would collapse into one JEI entry.
     */
    @Override
    public void registerGuiHandlers(mezz.jei.api.registration.IGuiHandlerRegistration registration) {
        // a Computer window made game-fullscreen covers the whole game window: JEI's lists keep off all of it, which leaves them no room, so they hide
        registration.addGuiContainerHandler(io.github.soundgoodizerfan.feedback.client.desktop.ComputerScreen.class,
                new mezz.jei.api.gui.handlers.IGuiContainerHandler<io.github.soundgoodizerfan.feedback.client.desktop.ComputerScreen>() {
                    @Override
                    public java.util.List<net.minecraft.client.renderer.Rect2i> getGuiExtraAreas(io.github.soundgoodizerfan.feedback.client.desktop.ComputerScreen screen) {
                        if (!screen.windowFullscreen())
                            return java.util.List.of();
                        return java.util.List.of(new net.minecraft.client.renderer.Rect2i(0, 0, screen.width, screen.height));
                    }
                });
    }

    @Override
    public void registerItemSubtypes(mezz.jei.api.registration.ISubtypeRegistration registration) {
        mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter<ItemStack> cut = new mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter<>() {
            @Override
            public Object getSubtypeData(ItemStack stack, mezz.jei.api.ingredients.subtypes.UidContext context) {
                return io.github.soundgoodizerfan.feedback.process.Cut.of(stack);
            }

            @Override
            public String getLegacyStringSubtypeInfo(ItemStack stack, mezz.jei.api.ingredients.subtypes.UidContext context) {
                return io.github.soundgoodizerfan.feedback.process.Cut.of(stack).getSerializedName();
            }
        };
        registration.registerSubtypeInterpreter(FItems.MASS_PROBE.get(), cut);
        // A found build is told from a plain bracer by its skin.
        for (var bracer : io.github.soundgoodizerfan.feedback.modular.item.FamousBuilds.items())
            registration.registerSubtypeInterpreter(bracer, component(io.github.soundgoodizerfan.feedback.registry.FDataComponents.SKIN.get()));
        io.github.soundgoodizerfan.feedback.registry.FormItems.all().stream()
                .filter(g -> g.form().equals("crystal_plate") && g.block() == null)
                .forEach(g -> registration.registerSubtypeInterpreter(g.item().get(), cut));
        registration.registerSubtypeInterpreter(FModular.HAFTED_TOOL.get(), component(FModular.BUILD.get()));
        registration.registerSubtypeInterpreter(FItems.TRACE_BOARD.get(), component(io.github.soundgoodizerfan.feedback.registry.FDataComponents.BOARD.get()));
        registration.registerSubtypeInterpreter(FItems.CIRCUIT.get(), component(io.github.soundgoodizerfan.feedback.registry.FDataComponents.CIRCUIT.get()));
        registration.registerSubtypeInterpreter(FModular.VACUUM_TUBE.get(), component(io.github.soundgoodizerfan.feedback.registry.FDataComponents.TUBE.get()));
        registration.registerSubtypeInterpreter(FModular.RESONATOR.get(), component(io.github.soundgoodizerfan.feedback.registry.FDataComponents.ELEMENT.get()));
        registration.registerSubtypeInterpreter(FModular.LATTICE.get(), component(io.github.soundgoodizerfan.feedback.registry.FDataComponents.ELEMENT.get()));
        // A prototype is its own entry, whatever it is made of and however worn; the finished thing stays one entry.
        for (var proof : io.github.soundgoodizerfan.feedback.modular.treatise.ProofTable.get().clientEntries())
            for (var part : proof.parts())
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(part).ifPresent(item ->
                        registration.registerSubtypeInterpreter(item, new mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter<>() {
                            @Override
                            public Object getSubtypeData(ItemStack stack, mezz.jei.api.ingredients.subtypes.UidContext context) {
                                return io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.is(stack) ? "prototype" : null;
                            }

                            @Override
                            public String getLegacyStringSubtypeInfo(ItemStack stack, mezz.jei.api.ingredients.subtypes.UidContext context) {
                                return io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.is(stack) ? "prototype" : "";
                            }
                        }));
        // A slice is told apart by its food alone, never how many pieces it was cut in or how evenly.
        registration.registerSubtypeInterpreter(FItems.FOOD_SLICE.get(), new mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter<>() {
            @Override
            public Object getSubtypeData(ItemStack stack, mezz.jei.api.ingredients.subtypes.UidContext context) {
                return io.github.soundgoodizerfan.feedback.process.FoodCut.food(stack);
            }

            @Override
            public String getLegacyStringSubtypeInfo(ItemStack stack, mezz.jei.api.ingredients.subtypes.UidContext context) {
                return String.valueOf(getSubtypeData(stack, context));
            }
        });
        // A bottle is told apart by its effect alone, never its stamp or potency.
        registration.registerSubtypeInterpreter(FItems.POTION.get(), new mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter<>() {
            @Override
            public Object getSubtypeData(ItemStack stack, mezz.jei.api.ingredients.subtypes.UidContext context) {
                var state = stack.get(io.github.soundgoodizerfan.feedback.registry.FDataComponents.POTION_STATE.get());
                return state == null ? "" : state.effect().map(Object::toString).orElse("dud");
            }

            @Override
            public String getLegacyStringSubtypeInfo(ItemStack stack, mezz.jei.api.ingredients.subtypes.UidContext context) {
                return String.valueOf(getSubtypeData(stack, context));
            }
        });
    }

    private static List<io.github.soundgoodizerfan.feedback.client.card.cards.EngineeringCard> prototypeCards(
            List<io.github.soundgoodizerfan.feedback.client.card.cards.EngineeringCard> recipes) {
        return io.github.soundgoodizerfan.feedback.client.card.cards.EngineeringCard.prototypes(
                io.github.soundgoodizerfan.feedback.modular.treatise.ProofTable.get().clientEntries(),
                io.github.soundgoodizerfan.feedback.modular.schema.GearData.known().types(), recipes);
    }

    /** One marked prototype of each thing a proof set names, for the ingredient list: each is told from the finished thing by its mark. */
    private static List<ItemStack> prototypeStacks() {
        var data = io.github.soundgoodizerfan.feedback.modular.schema.GearData.known();
        var materials = io.github.soundgoodizerfan.feedback.process.ClientMaterials.get();
        List<ItemStack> out = new ArrayList<>();
        for (var proof : io.github.soundgoodizerfan.feedback.modular.treatise.ProofTable.get().clientEntries())
            for (var part : proof.parts()) {
                if (proof.designs().containsKey(part))
                    io.github.soundgoodizerfan.feedback.modular.treatise.PrototypeSamples.of(proof, part, data, materials, 1).forEach(s -> out.add(s.output()));
                else
                    net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(part).ifPresent(item -> out.add(
                            io.github.soundgoodizerfan.feedback.modular.treatise.PrototypeSamples.mark(new ItemStack(item), proof.volume())));
            }
        return out;
    }

    private static mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter<ItemStack> component(
            net.minecraft.core.component.DataComponentType<?> type) {
        return new mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter<>() {
            @Override
            public Object getSubtypeData(ItemStack stack, mezz.jei.api.ingredients.subtypes.UidContext context) {
                return stack.get(type);
            }

            @Override
            public String getLegacyStringSubtypeInfo(ItemStack stack, mezz.jei.api.ingredients.subtypes.UidContext context) {
                return String.valueOf(stack.get(type));
            }
        };
    }

    /**
     * JEI lists categories in registration order, so this order is the sort rule: vanilla crafting first, then
     * these groups, then other mods. Ore and metal, shaping and building, electronics, combat, food and potions,
     * world, knowledge, and last the stats pages. A new category goes in the group it belongs to. The test pack
     * ships the same order as config/jei/recipe-category-sort-order.ini, which is what JEI actually reads.
     * Creative tabs have their own order, documented on {@code FCreativeTabs}.
     */
    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var g = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                // Ore and metal.
                new MinedCategory(g),
                new OreProcessingCategory(g),
                new SeparationOreCategory(g),
                new SeparationCategory(g),
                new ThermalProcessCategory(g),
                new MixtureCategory(g),
                // Shaping and building.
                new DeformationCategory(g),
                new RemovalCategory(),
                new PartBenchPartCategory(g),
                new PartBenchToolCategory(g),
                new EngineeringCategory(g),
                // Electronics.
                new SolderingCategory(g),
                new CircuitChainCategory(g),
                // Combat.
                new PressCategory(g),
                new GunOptionCategory(g),
                new GunBlueprintPoolCategory(g),
                // Food and potions.
                new BrewingIngredientCategory(g),
                new PotionShapeCategory(g),
                // World.
                new OreVeinCategory(g),
                new BasinCategory(g),
                new VillagerTradeCategory(g),
                // Knowledge.
                new ResearchCategory(g),
                // Stats, last.
                new MaterialStatsCategory(g, io.github.soundgoodizerfan.feedback.client.card.cards.MaterialStatsCard.Domain.MECHANICAL),
                new MaterialStatsCategory(g, io.github.soundgoodizerfan.feedback.client.card.cards.MaterialStatsCard.Domain.THERMAL),
                new MaterialStatsCategory(g, io.github.soundgoodizerfan.feedback.client.card.cards.MaterialStatsCard.Domain.CHEMICAL),
                new MaterialStatsCategory(g, io.github.soundgoodizerfan.feedback.client.card.cards.MaterialStatsCard.Domain.ELECTRICAL),
                new WeaponCategory(g),
                new FuelCategory(g),
                new MagicStatsCategory(g));
    }

    /**
     * Info pages for what happens in the world with no table behind it. Verbs only, never values
     * or solutions (philosophy 10, "documentation is a free sense"): what to do with the thing, not
     * what figure to aim for.
     */
    /** Every card made from a synced table. */
    private static void registerTables(IRecipeRegistration registration) {
        var materials = io.github.soundgoodizerfan.feedback.process.ClientMaterials.get();
        registration.addRecipes(DeformationCategory.TYPE, ClientDeformations.get());
        registration.addRecipes(DeformationCategory.TYPE, io.github.soundgoodizerfan.feedback.item.RecordStamperItem.cards(materials));
        registration.addRecipes(RemovalCategory.TYPE, io.github.soundgoodizerfan.feedback.client.card.CardSources.withCuts(ClientRemovals.get()));
        registration.addRecipes(ThermalProcessCategory.TYPE, io.github.soundgoodizerfan.feedback.client.card.CardSources.thermalCards());
        registration.addRecipes(SolderingCategory.TYPE, io.github.soundgoodizerfan.feedback.client.card.cards.SolderingCard.cards(materials));
        registration.addRecipes(CircuitChainCategory.TYPE, CircuitChainCard.cards(materials));
        for (var domain : io.github.soundgoodizerfan.feedback.client.card.cards.MaterialStatsCard.Domain.values())
            registration.addRecipes(MaterialStatsCategory.type(domain), io.github.soundgoodizerfan.feedback.client.card.cards.MaterialStatsCard.cards(materials, domain));
        registration.addRecipes(WeaponCategory.TYPE, io.github.soundgoodizerfan.feedback.client.card.cards.WeaponCard.cards(materials));
        registration.addRecipes(MagicStatsCategory.TYPE, io.github.soundgoodizerfan.feedback.client.card.cards.MagicStatsCard.cards(materials));
        registration.addRecipes(BrewingIngredientCategory.TYPE, BrewingIngredientCard.cards(materials));
        registration.addRecipes(SeparationCategory.TYPE, SeparationCard.plain(materials));
        registration.addRecipes(SeparationOreCategory.TYPE, SeparationCard.ores(materials));
        registration.addRecipes(MinedCategory.TYPE, MinedCard.cards(materials));
        registration.addRecipes(OreProcessingCategory.TYPE, OreProcessingCard.cards(materials));
        registration.addRecipes(FuelCategory.TYPE, FuelCategory.cards(materials));
        registration.addRecipes(PotionShapeCategory.TYPE, PotionShapeCard.cards(materials));
        registration.addRecipes(PressCategory.TYPE, io.github.soundgoodizerfan.feedback.client.card.CardSources.pressCards(materials));
        var examples = new ArrayList<>(ElectronicsCrafting.examples(materials));
        examples.addAll(CodeRecipeExamples.examples(materials));
        registration.addRecipes(RecipeTypes.CRAFTING, examples);
        registerModular(registration);
        registration.addRecipes(MixtureCategory.TYPE, io.github.soundgoodizerfan.feedback.process.MixtureTable.get().clientEntries());
        registration.addRecipes(VillagerTradeCategory.TYPE, io.github.soundgoodizerfan.feedback.client.card.CardKinds.villagerTrades());
        registration.addRecipes(GunOptionCategory.TYPE, io.github.soundgoodizerfan.feedback.weapon.GunOptions.get().clientEntries());
        registration.addRecipes(GunBlueprintPoolCategory.TYPE, io.github.soundgoodizerfan.feedback.client.card.cards.GunBlueprintPoolCard.cards(io.github.soundgoodizerfan.feedback.weapon.GunBlueprintPool.get().clientEntries()));
        registration.addRecipes(ResearchCategory.TYPE, ResearchCard.cards(io.github.soundgoodizerfan.feedback.modular.research.ResearchPlans.get().projected(),
                io.github.soundgoodizerfan.feedback.modular.attunement.Attunements.get().effects()));
        registration.addRecipes(OreVeinCategory.TYPE, io.github.soundgoodizerfan.feedback.worldgen.OreVeinTable.get().clientEntries());
        registration.addRecipes(BasinCategory.TYPE, io.github.soundgoodizerfan.feedback.geology.BasinTable.get().clientEntries());
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registerTables(registration);
        var level = Minecraft.getInstance().level;
        if (level != null) {
            List<io.github.soundgoodizerfan.feedback.client.card.cards.EngineeringCard> cards = new ArrayList<>();
            for (var holder : level.getRecipeManager().getAllRecipesFor(io.github.soundgoodizerfan.feedback.registry.FEngineering.TYPE.get()))
                cards.add(EngineeringCategory.of(holder.id(), holder.value()));
            registration.addRecipes(EngineeringCategory.TYPE, cards);
            // after every finished recipe, so a finished thing's own page comes first
            registration.addRecipes(EngineeringCategory.TYPE, prototypeCards(cards));
        }
        info(registration, io.github.soundgoodizerfan.feedback.registry.FModular.ENGINEERING_TABLE_ITEM.get(), "engineering_table");
        for (var proof : io.github.soundgoodizerfan.feedback.modular.treatise.ProofTable.get().clientEntries())
            for (var need : io.github.soundgoodizerfan.feedback.modular.treatise.School.needs(proof.volume()))
                for (var part : proof.parts())
                    net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(part).ifPresent(item -> {
                        var about = net.minecraft.network.chat.Component.translatable("feedback.jei.info.prototype",
                                net.minecraft.network.chat.Component.translatable(need.school().itemKey(need.volume())));
                        var design = proof.designs().get(part);
                        if (design == null)
                            registration.addIngredientInfo(item, about);
                        else
                            registration.addIngredientInfo(item, about, design.describe(io.github.soundgoodizerfan.feedback.modular.schema.GearData.known()));
                    });
        info(registration, io.github.soundgoodizerfan.feedback.registry.FModular.SPENT_PROTOTYPE.get(), "spent_prototype");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FModular.RESEARCH_TABLE_ITEM.get(), "research_table");
        for (var form : io.github.soundgoodizerfan.feedback.registry.FormItems.all()) {
            var made = io.github.soundgoodizerfan.feedback.registry.FormItems.materials().get(form.material());
            if (made != null && made.get(MaterialFacets.FOOD).isPresent())
                registration.addIngredientInfo(form.item().get(), Component.translatable("feedback.jei.info.food_form"));
            if (io.github.soundgoodizerfan.feedback.modular.engineering.Fasteners.isFastenerForm(form.form()))
                registration.addIngredientInfo(form.item().get(), Component.translatable("feedback.jei.info.fastener"));
            if (form.form().equals("draw_plate"))
                registration.addIngredientInfo(form.item().get(), Component.translatable("feedback.jei.info.draw_plate"));
            if (form.form().equals(io.github.soundgoodizerfan.feedback.modular.item.ShrinkFits.RING_FORM))
                registration.addIngredientInfo(form.item().get(), Component.translatable("feedback.jei.info.hoop"));
        }
        info(registration, FItems.WELD_TOOL.get(), "weld_tool");
        info(registration, FItems.SPRING_MOUNT.get(), "spring_mount");
        info(registration, FItems.DRIVE_JOINT.get(), "drive_joint");
        info(registration, FItems.PHYSICS_WAND.get(), "physics_wand");
        chemistryInfo(registration);
        registration.addIngredientInfo(FItems.HOPPER.get(), Component.translatable("feedback.jei.info.hopper"));
        registration.addIngredientInfo(FItems.FERTILISER.get(), Component.translatable("feedback.jei.info.fertiliser"));
        registration.addIngredientInfo(FModular.PISTON.get(), Component.translatable("feedback.jei.info.piston_block"));
        registration.addIngredientInfo(FModular.NOTE_BLOCK.get(), Component.translatable("feedback.jei.info.note_block"));
        registration.addIngredientInfo(FItems.DROPPER.get(), Component.translatable("feedback.jei.info.dropper"));
        registration.addIngredientInfo(FItems.DISPENSER.get(), Component.translatable("feedback.jei.info.dispenser"));
        registration.addIngredientInfo(FItems.DISPENSER_ACTUATOR.get(), Component.translatable("feedback.jei.info.dispenser_actuator"));
        registration.addIngredientInfo(FItems.MICRO_WEDGE.get(), Component.translatable("feedback.jei.info.micro_wedge"));
        registration.addIngredientInfo(FItems.LARGE_RING_GEAR.get(), Component.translatable("feedback.jei.info.large_ring_gear"));
        registration.addIngredientInfo(FItems.JOINT_LINK.get(), Component.translatable("feedback.jei.info.joint_link"));
        registration.addIngredientInfo(FItems.FREEWHEEL.get(), Component.translatable("feedback.jei.info.freewheel"));
        registration.addIngredientInfo(FItems.DIFFERENTIAL.get(), Component.translatable("feedback.jei.info.differential"));
        registration.addIngredientInfo(FItems.TIRE_RUBBER.get(), Component.translatable("feedback.jei.info.tire_rubber"));
        registration.addIngredientInfo(FItems.BALL_JOINT.get(), Component.translatable("feedback.jei.info.ball_joint"));
        registration.addIngredientInfo(FItems.LOCKED_JOINT.get(), Component.translatable("feedback.jei.info.locked_joint"));
        registration.addIngredientInfo(FItems.SLIDER_JOINT.get(), Component.translatable("feedback.jei.info.slider_joint"));
        registration.addIngredientInfo(FItems.PISTON_JOINT.get(), Component.translatable("feedback.jei.info.piston_joint"));
        registration.addIngredientInfo(FItems.PUDDLING_FURNACE.get(), Component.translatable("feedback.jei.info.puddling_furnace"));
        registration.addIngredientInfo(FItems.IRON_BLOOM.get(), Component.translatable("feedback.jei.info.iron_bloom"));
        registration.addIngredientInfo(FItems.BLOOMERY_SLAG.get(), Component.translatable("feedback.jei.info.bloomery_slag"));
        registration.addIngredientInfo(FItems.CHARGING_GANTRY.get(), Component.translatable("feedback.jei.info.charging_gantry"));
        registration.addIngredientInfo(FItems.CHARGER.get(), Component.translatable("feedback.jei.info.charger"));
        registration.addIngredientInfo(FItems.ENERGY_FITTING.get(), Component.translatable("feedback.jei.info.energy_fitting"));
        registration.addIngredientInfo(FItems.VIS_TAP.get(), Component.translatable("feedback.jei.info.vis_tap"));
        registration.addIngredientInfo(FItems.ROBOT_DOCK.get(), Component.translatable("feedback.jei.info.robot_dock"));
        registration.addIngredientInfo(FItems.ROBOT_BEACON.get(), Component.translatable("feedback.jei.info.robot_beacon"));
        registration.addIngredientInfo(FItems.ROBOT_ARM.get(), Component.translatable("feedback.jei.info.robot_arm"));
        registration.addIngredientInfo(FItems.LOUDSPEAKER.get(), Component.translatable("feedback.jei.info.loudspeaker"));
        registration.addIngredientInfo(FItems.ROBOT_MAST.get(), Component.translatable("feedback.jei.info.robot_mast"));
        registration.addIngredientInfo(FItems.ROBOT_BOARD.get(), Component.translatable("feedback.jei.info.robot_board"));
        registration.addIngredientInfo(FItems.ROBOT_REEL.get(), Component.translatable("feedback.jei.info.robot_reel"));
        registration.addIngredientInfo(FItems.ROBOT_TETHER.get(), Component.translatable("feedback.jei.info.robot_tether"));
        for (var piece : List.of(FModular.HELMET, FModular.CHESTPLATE, FModular.LEGGINGS, FModular.BOOTS))
            registration.addIngredientInfo(piece.get(), Component.translatable("feedback.jei.info.armor"));
        for (var smeared : List.of(FModular.HAFTED_TOOL, FModular.GLOVE, FModular.EXO_GLOVES, FModular.BOOTS, FModular.EXO_BOOTS, FModular.SHIELD))
            registration.addIngredientInfo(smeared.get(), Component.translatable("feedback.jei.info.contact"));
        var materials = io.github.soundgoodizerfan.feedback.process.MaterialIngredient.materialsNow();
        var smears = net.minecraft.core.registries.BuiltInRegistries.ITEM.stream().filter(i -> i != net.minecraft.world.item.Items.AIR)
                .filter(i -> io.github.soundgoodizerfan.feedback.process.Material.find(materials, i)
                        .filter(at -> io.github.soundgoodizerfan.feedback.potion.Smear.sticky(at.material()) || io.github.soundgoodizerfan.feedback.potion.Smear.springy(at.material())).isPresent())
                .map(net.minecraft.world.item.ItemStack::new).toList();
        if (!smears.isEmpty())
            registration.addIngredientInfo(smears, mezz.jei.api.constants.VanillaTypes.ITEM_STACK, Component.translatable("feedback.jei.info.contact"));
        registration.addIngredientInfo(FModular.SHIELD.get(), Component.translatable("feedback.jei.info.shield"));
        for (var piece : List.of(FModular.EXO_HELM, FModular.EXO_CHEST, FModular.EXO_LEGS, FModular.EXO_BOOTS))
            registration.addIngredientInfo(piece.get(), Component.translatable("feedback.jei.info.exo"));
        registration.addIngredientInfo(io.github.soundgoodizerfan.feedback.registry.FModular.TREATISE_BINDER.get(), Component.translatable("feedback.jei.info.treatise_binder"));
        registration.addIngredientInfo(io.github.soundgoodizerfan.feedback.registry.FModular.TREATISE_SHELF_ITEM.get(), Component.translatable("feedback.jei.info.treatise_shelf"));
        registration.addIngredientInfo(io.github.soundgoodizerfan.feedback.registry.FModular.BLANK_TREATISE.get(), Component.translatable("feedback.jei.info.blank_treatise"));
        registration.addIngredientInfo(io.github.soundgoodizerfan.feedback.registry.FModular.BLANK_RITE.get(), Component.translatable("feedback.jei.info.blank_rite"));
        registration.addIngredientInfo(io.github.soundgoodizerfan.feedback.registry.FModular.RITE.get(), Component.translatable("feedback.jei.info.rite"));
        registration.addIngredientInfo(io.github.soundgoodizerfan.feedback.registry.FModular.BLUEPRINT_BOOK.get(), Component.translatable("feedback.jei.info.blueprint_book"));
        registration.addIngredientInfo(io.github.soundgoodizerfan.feedback.registry.FModular.SUIT_MODULE.get(), Component.translatable("feedback.jei.info.suit_module"));
        io.github.soundgoodizerfan.feedback.registry.FModular.PARTS.stream().filter(d -> d.getId().getPath().equals("module_blade")).findFirst()
                .ifPresent(d -> registration.addIngredientInfo(d.get(), Component.translatable("feedback.jei.info.module_blade")));
        registration.addIngredientInfo(io.github.soundgoodizerfan.feedback.registry.FModular.ROBOT.get(), Component.translatable("feedback.jei.info.robot"));
        registration.addIngredientInfo(io.github.soundgoodizerfan.feedback.registry.FModular.LAUNCHER.get(), Component.translatable("feedback.jei.info.launcher"));
        registration.addIngredientInfo(io.github.soundgoodizerfan.feedback.registry.FModular.ELECTRIC_GUN.get(), Component.translatable("feedback.jei.info.electric_gun"));
        registration.addIngredientInfo(io.github.soundgoodizerfan.feedback.registry.FModular.CASTER.get(), Component.translatable("feedback.jei.info.caster"));
        registration.addIngredientInfo(new FluidStack(io.github.soundgoodizerfan.feedback.registry.FFluids.source("potion").get(), 1000),
                mezz.jei.api.neoforge.NeoForgeTypes.FLUID_STACK,
                Component.translatable("feedback.jei.info.potion_fluid"));
        registration.addIngredientInfo(FItems.GRAPPLE.get(), Component.translatable("feedback.jei.info.grapple"));
        registration.addIngredientInfo(FItems.GRAPPLE_WINCH.get(), Component.translatable("feedback.jei.info.grapple_winch"));
        registration.addIngredientInfo(FItems.ARC_HEARTH.get(), Component.translatable("feedback.jei.info.arc_hearth"));
        registration.addIngredientInfo(FItems.SMELTERY_CONTROLLER.get(), Component.translatable("feedback.jei.info.smeltery_controller"));
        registration.addIngredientInfo(FItems.SMELTERY_FAUCET.get(), Component.translatable("feedback.jei.info.smeltery_faucet"));
        registration.addIngredientInfo(FItems.SMELTERY_BRICKS.get(), Component.translatable("feedback.jei.info.smeltery_bricks"));
        registration.addIngredientInfo(FItems.SLAG.get(), Component.translatable("feedback.jei.info.slag_block"));
        registration.addIngredientInfo(net.minecraft.world.item.Items.HEAVY_CORE, Component.translatable("feedback.jei.info.heavy_core"));
        registration.addIngredientInfo(FItems.INDUCTION_COIL.get(), Component.translatable("feedback.jei.info.induction_coil"));
        registration.addIngredientInfo(FItems.INDUCTION_STOVE.get(), Component.translatable("feedback.jei.info.induction_stove"));
        registration.addIngredientInfo(FItems.PREHEAT_COIL.get(), Component.translatable("feedback.jei.info.preheat_coil"));
        registration.addIngredientInfo(FItems.ARC_HEAD.get(), Component.translatable("feedback.jei.info.arc_head"));
        registration.addIngredientInfo(FItems.STAR_BURNER.get(), Component.translatable("feedback.jei.info.star_burner"));
        registration.addIngredientInfo(FItems.FUSION_CHAMBER.get(), Component.translatable("feedback.jei.info.fusion_chamber"));
        registration.addIngredientInfo(FItems.FIELD_COIL.get(), Component.translatable("feedback.jei.info.field_coil"));
        registration.addIngredientInfo(FItems.FISSION_DEVICE.get(), Component.translatable("feedback.jei.info.fission_device"));
        registration.addIngredientInfo(FItems.REACTOR_CORE.get(), Component.translatable("feedback.jei.info.reactor_core"));
        registration.addIngredientInfo(FItems.FUEL_CHANNEL.get(), Component.translatable("feedback.jei.info.fuel_channel"));
        registration.addIngredientInfo(FItems.CONTROL_ASSEMBLY.get(), Component.translatable("feedback.jei.info.control_assembly"));
        registration.addIngredientInfo(FItems.SCRAM_TRIP.get(), Component.translatable("feedback.jei.info.scram_trip"));
        registration.addIngredientInfo(FItems.GRAPHITE_MODERATOR.get(), Component.translatable("feedback.jei.info.graphite_moderator"));
        registration.addIngredientInfo(FModular.RESPIRATOR.get(), Component.translatable("feedback.jei.info.respirator"));
        for (var curio : FModular.CURIOS)
            info(registration, curio.get(), curio.getId().getPath());
        var world = net.minecraft.client.Minecraft.getInstance().level;
        if (world != null)
            io.github.soundgoodizerfan.feedback.modular.item.FamousBuilds.stacks(world.registryAccess()).forEach((name, stack) ->
                    registration.addItemStackInfo(stack, Component.translatable("feedback.jei.info.famous." + name)));
        info(registration, FModular.TELESCOPE.get(), "telescope");
        registration.addIngredientInfo(FItems.IMPACT_PENDULUM.get(), Component.translatable("feedback.jei.info.impact_pendulum"));
        registration.addIngredientInfo(FItems.STRIKE_POST.get(), Component.translatable("feedback.jei.info.strike_post"));
        registration.addIngredientInfo(FItems.SHEATHED_BILLET.get(), Component.translatable("feedback.jei.info.sheathed_billet"));
        registration.addIngredientInfo(FItems.SHEAVE.get(), Component.translatable("feedback.jei.info.sheave"));
        registration.addIngredientInfo(FItems.PITON.get(), Component.translatable("feedback.jei.info.piton"));
        registration.addIngredientInfo(FItems.WINCH.get(), Component.translatable("feedback.jei.info.winch"));
        registration.addIngredientInfo(FItems.SHOCK_CAPSULE.get(), Component.translatable("feedback.jei.info.shock_capsule"));
        registration.addIngredientInfo(FItems.DIAMOND_SEED.get(), Component.translatable("feedback.jei.info.diamond_seed"));
        registration.addIngredientInfo(FItems.FUEL_ROD.get(), Component.translatable("feedback.jei.info.fuel_rod"));
        registration.addIngredientInfo(FItems.THORIUM_FUEL_ROD.get(), Component.translatable("feedback.jei.info.thorium_fuel_rod"));
        registration.addIngredientInfo(FItems.SPENT_FUEL_ROD.get(), Component.translatable("feedback.jei.info.spent_fuel_rod"));
        registration.addIngredientInfo(FItems.SPENT_BLAZE_ROD.get(), Component.translatable("feedback.jei.info.spent_blaze_rod"));
        registration.addIngredientInfo(FItems.INERT_BLAZE_DUST.get(), Component.translatable("feedback.jei.info.inert_blaze_dust"));
        registration.addIngredientInfo(FItems.AIR_VALVE.get(), Component.translatable("feedback.jei.info.air_valve"));
        registration.addIngredientInfo(FItems.RADIATOR_PANEL.get(), Component.translatable("feedback.jei.info.radiator_panel"));
        registration.addIngredientInfo(FItems.CORE_SLAG.get(), Component.translatable("feedback.jei.info.core_slag"));
        if (net.neoforged.fml.ModList.get().isLoaded("occultism"))
            registration.addIngredientInfo(FItems.DEMON_CORE.get(), Component.translatable("feedback.jei.info.demon_core"));
        registration.addIngredientInfo(FItems.POWER_CUTTER.get(), Component.translatable("feedback.jei.info.power_cutter"));
        registration.addIngredientInfo(FItems.AUTO_ENGINEER.get(), Component.translatable("feedback.jei.info.auto_engineer"));
        registration.addIngredientInfo(FItems.SAW_HEAD.get(), Component.translatable("feedback.jei.info.saw_head"));
        registration.addIngredientInfo(FItems.LEATHER_STRIP.get(), Component.translatable("feedback.jei.info.leather_strip"));
        registration.addIngredientInfo(FItems.HIDE_STRIP.get(), Component.translatable("feedback.jei.info.hide_strip"));
        registration.addIngredientInfo(net.minecraft.world.item.Items.ROTTEN_FLESH, Component.translatable("feedback.jei.info.rotten_flesh"));
        registration.addIngredientInfo(FItems.PLASMA_HEAD.get(), Component.translatable("feedback.jei.info.plasma_head"));
        registration.addIngredientInfo(FItems.WATERJET_HEAD.get(), Component.translatable("feedback.jei.info.waterjet_head"));
        registration.addIngredientInfo(FItems.DATA_STICK.get(), Component.translatable("feedback.jei.info.data_stick"));
        registration.addIngredientInfo(FItems.ARC_ELECTRODE.get(), Component.translatable("feedback.jei.info.arc_electrode"));
        registration.addIngredientInfo(FItems.ELECTROLYTIC_CELL.get(), Component.translatable("feedback.jei.info.electrolytic_cell"));
        registration.addIngredientInfo(FModular.HAFTED_TOOL.get(), Component.translatable("feedback.jei.info.hafted_tool"));
        registration.addIngredientInfo(FItems.SKILLET.get(), Component.translatable("feedback.jei.info.skillet"));
        registration.addIngredientInfo(FItems.REFRIGERATION_UNIT.get(), Component.translatable("feedback.jei.info.refrigeration_unit"));
        registration.addIngredientInfo(FItems.CRYOCOOLER.get(), Component.translatable("feedback.jei.info.cryocooler"));
        registration.addIngredientInfo(net.minecraft.world.item.Items.EMERALD, Component.translatable("feedback.jei.info.commissions"));
        registration.addIngredientInfo(FModular.SPATULA.get(), Component.translatable("feedback.jei.info.spatula"));
        registration.addIngredientInfo(FModular.SPOON.get(), Component.translatable("feedback.jei.info.spoon"));
        registration.addIngredientInfo(FModular.SHEARS.get(), Component.translatable("feedback.jei.info.shears"));
        registration.addIngredientInfo(FItems.TONGS.get(), Component.translatable("feedback.jei.info.tongs"));
        registration.addIngredientInfo(FItems.WRENCH.get(), Component.translatable("feedback.jei.info.wrench"));
        registration.addIngredientInfo(io.github.soundgoodizerfan.feedback.registry.FModular.BACKPACK.get(), Component.translatable("feedback.jei.info.backpack"));
        registration.addIngredientInfo(io.github.soundgoodizerfan.feedback.registry.FModular.BED.get(), Component.translatable("feedback.jei.info.bed"));
        registration.addIngredientInfo(io.github.soundgoodizerfan.feedback.registry.FModular.GLOVE.get(), Component.translatable("feedback.jei.info.gloves"));
        registration.addIngredientInfo(io.github.soundgoodizerfan.feedback.registry.FModular.EXO_GLOVES.get(), Component.translatable("feedback.jei.info.exo_gloves"));
        // Basic electronics: machines with no recipe, and the items an operation turns out.
        info(registration, FItems.COHERER.get(), "coherer");
        info(registration, FItems.DATA_CONNECTOR.get(), "data_connector");
        info(registration, FItems.ROLLING_MILL.get(), "rolling_mill");
        info(registration, FItems.WIRE_DRAWER.get(), "wire_drawer");
        info(registration, FItems.LATHE.get(), "lathe");
        info(registration, FItems.VICE.get(), "vice");
        info(registration, FItems.DRILL_PRESS.get(), "drill_press");
        info(registration, FItems.GEAR_CUTTER.get(), "gear_cutter");
        info(registration, FItems.GRINDING_WHEEL.get(), "grinding_wheel");
        info(registration, FItems.MORTAR.get(), "mortar");
        info(registration, FModular.BATTERY.get(), "battery");
        info(registration, FItems.HYDROMETER.get(), "hydrometer");
        info(registration, FItems.COOK_PROBE.get(), "cook_probe");
        info(registration, FItems.DISH_CODEX.get(), "dish_codex");
        info(registration, FItems.LIDDED_POT.get(), "lidded_pot");
        info(registration, FItems.RECTIFIER.get(), "rectifier");
        info(registration, FItems.CONVERTER.get(), "converter");
        info(registration, FItems.TUNED_EYE.get(), "tuned_eye");
        info(registration, FItems.SYNTHETIC_PEARL.get(), "synthetic_pearl");
        info(registration, FItems.POROUS_AGGREGATE.get(), "porous_aggregate");
        info(registration, FItems.CONVERTER_TAP.get(), "converter_tap");
        info(registration, FItems.HEATSINK.get(), "heatsink");
        info(registration, FModular.THERMAL_STORE.get(), "thermal_store");
        info(registration, FModular.CRUCIBLE.get(), "crucible");
        info(registration, FModular.HEATING_COIL.get(), "heating_coil");
        info(registration, FItems.WHISKER.get(), "whisker");
        info(registration, FItems.RELAY.get(), "relay");
        info(registration, FItems.COMPONENT_TESTER.get(), "component_tester");
        info(registration, FItems.OSCILLOSCOPE.get(), "oscilloscope");
        info(registration, FItems.PHOSPHOR_DISPLAY.get(), "phosphor_display");
        info(registration, FItems.REFLOW_OVEN.get(), "reflow_oven");
        info(registration, FItems.SOLDERING_IRON.get(), "soldering_iron");
        info(registration, FItems.WICK.get(), "wick");
        info(registration, FItems.ARC_WELDER.get(), "arc_welder");
        info(registration, FItems.MASS_PROBE.get(), "mass_probe");
        info(registration, FItems.TRACE_BOARD.get(), "trace_board");
        info(registration, FItems.CIRCUIT.get(), "circuit");
        info(registration, FModular.VACUUM_TUBE.get(), "vacuum_tube");
        info(registration, FModular.RESONATOR.get(), "resonator");
        info(registration, FModular.LATTICE.get(), "lattice");
        info(registration, FItems.GALENA.get(), "galena");
        info(registration, FItems.PYRITE.get(), "pyrite");
        // Food: the crafting-grid recipes that read a food's state have no fixed output for JEI to show.
        info(registration, FItems.JAR.get(), "jar");
        info(registration, FItems.JARRED_FOOD.get(), "jarred_food");
        info(registration, FItems.SAUCE_BOTTLE.get(), "sauce_bottle");
        info(registration, FItems.TALLOW.get(), "tallow");
        info(registration, FItems.SOYBEAN.get(), "soybean");
        registration.addIngredientInfo(new FluidStack(io.github.soundgoodizerfan.feedback.registry.FFluids.source("soybean_oil").get(), 1000),
                mezz.jei.api.neoforge.NeoForgeTypes.FLUID_STACK, Component.translatable("feedback.jei.info.soybean_oil"));
        registration.addIngredientInfo(io.github.soundgoodizerfan.feedback.registry.FCreativeTabs.foodSlices(), mezz.jei.api.constants.VanillaTypes.ITEM_STACK,
                Component.translatable("feedback.jei.info.food_slice"));
        info(registration, FItems.SALT.get(), "salt");
        info(registration, net.minecraft.world.item.Items.GUNPOWDER, "gunpowder");
        info(registration, FItems.DOUGH.get(), "dough");
        // Potions: one generic bottle and salts entry each. Per-effect entries would list every node, spoiling the ones not yet made.
        info(registration, FItems.BREWING_STAND.get(), "brewing_stand");
        info(registration, FItems.VACUUM_DRYER.get(), "vacuum_dryer");
        info(registration, FItems.THRESHER.get(), "thresher");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FWeapons.MIXER_ITEM.get(), "mixer");
        // Stations, blueprints and the magazine (loaded by a code recipe with no fixed grid).
        info(registration, FModular.PREP_TABLE_ITEM.get(), "prep_table");
        for (var dish : List.of(FModular.DISH, FModular.SKEWER, FModular.WRAP, FModular.SANDWICH, FModular.PIE, FModular.BREAD))
            info(registration, dish.get(), "dish");
        info(registration, FModular.DISH_CARD.get(), "dish_card");
        info(registration, FModular.SMITHING_TABLE_ITEM.get(), "smithing_table");
        info(registration, FModular.ANVIL_ITEM.get(), "anvil");
        info(registration, FItems.CASTING_TABLE.get(), "casting_table");
        info(registration, FItems.SMELTERY_DRAIN.get(), "smeltery_drain");
        info(registration, FItems.COKE_OVEN_CONTROLLER.get(), "coke_oven_controller");
        info(registration, FItems.COKE_OVEN_HATCH.get(), "coke_oven_hatch");
        info(registration, FItems.COKE_OVEN_TAP.get(), "coke_oven_tap");
        info(registration, FItems.HARD_CHARCOAL.get(), "hard_charcoal");
        info(registration, FItems.BONE_CHAR.get(), "bone_char");
        info(registration, FItems.COKE.get(), "coke");
        info(registration, FItems.CLAY_BLANK.get(), "clay_blank");
        info(registration, FModular.WOODWORKING_TABLE_ITEM.get(), "woodworking_table");
        info(registration, FModular.STONECUTTER_ITEM.get(), "stonecutter");
        info(registration, FModular.CREATIVE_TOOL_TABLE_ITEM.get(), "creative_tool_table");
        info(registration, FModular.BLUEPRINT_TABLE_ITEM.get(), "blueprint_table");
        info(registration, FModular.ENCHANTING_TABLE_ITEM.get(), "enchanting_table");
        info(registration, FModular.RAVEN_ENCHANTING_TABLE_ITEM.get(), "raven_enchanting_table");
        // Apothic Enchanting's scrapping and extraction tomes work at the Anvil's Repair tab (AnvilTomes).
        for (String tome : new String[] {"scrap_tome", "improved_scrap_tome", "extraction_tome"})
            net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("apothic_enchanting", tome))
                    .ifPresent(i -> registration.addIngredientInfo(i, Component.translatable("feedback.jei.info.tome_" + (tome.equals("extraction_tome") ? "extraction" : "scrapping"))));
        info(registration, FModular.BLUEPRINT.get(), "modular_blueprint");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FVehicles.ENGINE_ITEM.get(), "engine");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FVehicles.PROPELLER_ITEM.get(), "propeller");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FVehicles.GAS_CELL_CLOTH_ITEM.get(), "gas_cell");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FVehicles.GAS_CELL_RUBBER_ITEM.get(), "gas_cell");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FVehicles.GAS_CELL_PLATE_ITEM.get(), "gas_cell");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FVehicles.GAS_CELL_BLADDER_ITEM.get(), "gas_cell");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FVehicles.GAS_CELL_MEMBRANE_ITEM.get(), "gas_cell");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.CULTURE_DISH.get().asItem(), "culture_dish");
        info(registration, FItems.SCULK_GROWER.get(), "sculk_grower");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FVehicles.VENT_VALVE_ITEM.get(), "vent_valve");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FVehicles.BALLAST_TANK_ITEM.get(), "ballast_tank");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FVehicles.TRANSMISSION_ITEM.get(), "transmission");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FWeapons.RELOADING_PRESS_ITEM.get(), "reloading_press");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FWeapons.MAGAZINE_ITEM.get(), "magazine");
        // Machines and instruments with no catalyst category; each page says what the thing is and how to use it.
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.FIREBOX.get().asItem(), "firebox");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.STOCKPOT.get().asItem(), "stockpot");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.DRYING_RACK.get().asItem(), "drying_rack");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FItems.CHURN.get(), "churn");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.HEARTH.get().asItem(), "hearth");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.BOILER.get().asItem(), "boiler");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.CABLE.get().asItem(), "cable");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.CAMPFIRE.get().asItem(), "campfire");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.CASTING_BASIN.get().asItem(), "casting_basin");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.CATALYST_TAP.get().asItem(), "catalyst_tap");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.CLUTCH.get().asItem(), "clutch");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.CONDENSER.get().asItem(), "condenser");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.CRANK_LINKAGE.get().asItem(), "crank_linkage");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.CREEPER_PEN.get().asItem(), "creeper_pen");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.DERRICK_BASE.get().asItem(), "derrick_base");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.DERRICK_CASING.get().asItem(), "derrick_casing");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.EXTRACTION_FEED.get().asItem(), "extraction_feed");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.EXTRACTION_STAGE.get().asItem(), "extraction_stage");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.TURBINE_STAGE.get().asItem(), "turbine_stage");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.FURNACE_HEARTH.get().asItem(), "furnace_hearth");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.FURNACE_BOSH.get().asItem(), "furnace_bosh");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.FURNACE_SHAFT.get().asItem(), "furnace_shaft");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.TUYERE.get().asItem(), "tuyere");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.COOLING_TOWER.get().asItem(), "cooling_tower");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.TURBINE_HOUSE.get().asItem(), "turbine_house");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.PENSTOCK.get().asItem(), "penstock");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.DAM_INTAKE.get().asItem(), "dam_intake");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.FURNACE.get().asItem(), "furnace");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.FUSE.get().asItem(), "fuse");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.GEARBOX.get().asItem(), "gearbox");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.MAGMA_HEAD.get().asItem(), "magma_head");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.ROTARY_BEARING.get().asItem(), "rotary_bearing");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.ROTATION_ADAPTER.get().asItem(), "rotation_adapter");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.SHAFT.get().asItem(), "shaft");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.SMALL_COG.get().asItem(), "small_cog");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.SMALL_PULLEY.get().asItem(), "small_pulley");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.TRAY.get().asItem(), "tray");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.VALVE.get().asItem(), "valve");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.WELLHEAD.get().asItem(), "wellhead");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.ICE_BOX.get().asItem(), "ice_box");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.CONTROLLER.get().asItem(), "controller");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.PROGRAMMER.get().asItem(), "programmer");
        info(registration, FItems.THERMOMETER.get(), "thermometer");
        info(registration, FItems.LIQUID_THERMOMETER.get(), "liquid_thermometer");
        info(registration, FItems.PYROMETER.get(), "pyrometer");
        info(registration, FItems.PRESSURE_GAUGE.get(), "pressure_gauge");
        info(registration, FItems.LIGHT_METER.get(), "light_meter");
        info(registration, FItems.REACH_PROBE.get(), "reach_probe");
        info(registration, FModular.GEIGER_COUNTER.get(), "geiger_counter");
        info(registration, FModular.DOSIMETER.get(), "dosimeter");
        info(registration, FItems.MULTIMETER.get(), "multimeter");
        info(registration, FItems.MANOMETER.get(), "manometer");
        info(registration, FItems.BOURDON_STANDARD.get(), "bourdon_standard");
        info(registration, FItems.PHOTOCELL.get(), "photocell");
        info(registration, FItems.PHOTOMULTIPLIER.get(), "photomultiplier");
        info(registration, FItems.CALIPERS.get(), "calipers");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FModular.SCRATCH_FILES.get(), "scratch_files");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FModular.SPECTROMETER.get(), "spectrometer");
        info(registration, FItems.LEAF_DETECTOR.get(), "leaf_detector");
        info(registration, FItems.SCINTILLATION_COUNTER.get(), "scintillation_counter");
        info(registration, FItems.ANALYTICAL_BALANCE.get(), "analytical_balance");
        info(registration, FItems.INDENTER.get(), "indenter");
        info(registration, FItems.FLYBALL_TACHOMETER.get(), "flyball_tachometer");
        info(registration, FItems.STROBE_TACHOMETER.get(), "strobe_tachometer");
        info(registration, FItems.TORQUE_ARM.get(), "torque_arm");
        info(registration, FItems.STARTER.get(), "starter");
        info(registration, FItems.RADIATOR.get(), "radiator");
        info(registration, FItems.ELECTROSCOPE.get(), "electroscope");
        info(registration, FItems.GALVANOMETER.get(), "galvanometer");
        info(registration, FModular.BALANCE_SCALE.get(), "balance_scale");
        info(registration, FModular.HAMMER_CAM.get(), "hammer_cam");
        info(registration, FItems.COHERER_CLAPPER.get(), "coherer_clapper");
        info(registration, FModular.CAMERA.get(), "camera");
        info(registration, FModular.DRAW_GAUGE.get(), "draw_gauge");
        info(registration, FModular.SURVEY_METER.get(), "survey_meter");
        info(registration, FItems.INTERFEROMETER.get(), "interferometer");
        info(registration, FItems.CLEANING_ROD.get(), "cleaning_rod");
        info(registration, FItems.VIS_COIL.get(), "vis_coil");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FModular.COIL_FITTING.get(), "coil_fitting");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FModular.MOTOR_FITTING.get(), "motor_fitting");
        // Thaumaturge's wand parts made of Feedback's materials, when that mod is loaded: one note each.
        if (net.neoforged.fml.ModList.get().isLoaded("thaumaturge"))
            for (String id : thaumaturgeWandParts()) {
                var part = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(io.github.soundgoodizerfan.feedback.Feedback.id(id));
                if (part != net.minecraft.world.item.Items.AIR)
                    registration.addIngredientInfo(part, Component.translatable("feedback.jei.info.wand_part"));
            }
        info(registration, FItems.XP_METER.get(), "xp_meter");
        info(registration, FItems.ELECTRIC_CONTROLLER.get(), "electric_controller");
        info(registration, FItems.ELECTRIC_PROGRAMMER.get(), "electric_programmer");
        info(registration, FItems.COMPUTER.get(), "computer");
        info(registration, FItems.MOTE.get(), "mote");
        io.github.soundgoodizerfan.feedback.registry.FVehicles.TIRE_HUB_ITEMS.forEach(hub -> info(registration, hub.get(), "tire_hub"));
        info(registration, io.github.soundgoodizerfan.feedback.registry.FVehicles.MICRO_CORE.get(), "micro_core");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FVehicles.VOXEL_CASE.get(), "voxel_case");
        info(registration, FItems.MEMORY_BOARD.get(), "memory_board");
        info(registration, FItems.USB_PORT.get(), "usb_port");
        info(registration, FItems.COLOUR_SCREEN.get(), "colour_screen");
        info(registration, FItems.FLOPPY_DISK.get(), "floppy_disk");
        info(registration, FItems.USB_DRIVE.get(), "usb_drive");
        info(registration, FItems.KILL_COUNTER.get(), "kill_counter");
        info(registration, FItems.MUSIC_DISC_FIXIT.get(), "music_disc_fixit");
        info(registration, FItems.MUSIC_DISC_HACK.get(), "music_disc_hack");
        info(registration, FItems.BLANK_MUSIC_DISC.get(), "blank_music_disc");
        info(registration, FItems.RECORD_STAMPER.get(), "record_stamper");
        info(registration, FItems.FUNCTION_CARD.get(), "function_card");
        info(registration, FItems.LIBRARY_RACK.get(), "library_rack");
        info(registration, FModular.GAS_CENTRIFUGE.get(), "gas_centrifuge");
        info(registration, FItems.ENRICHED_FUEL_ROD.get(), "enriched_fuel_rod");
        info(registration, FItems.PLUTONIUM_FUEL_ROD.get(), "plutonium_fuel_rod");
        info(registration, FItems.BREEDER_ROD.get(), "breeder_rod");
        info(registration, FItems.SPENT_FUEL_POOL.get(), "spent_fuel_pool");
        info(registration, FItems.COOLANT_PORT.get(), "coolant_port");
        info(registration, FItems.COOLANT_CHANNEL.get(), "coolant_channel");
        info(registration, FItems.NEUTRON_REFLECTOR.get(), "neutron_reflector");
        info(registration, FItems.STAR_SEAT.get(), "star_seat");
        info(registration, FItems.FLUX_METER.get(), "flux_meter");
        info(registration, FItems.ORB_ABSORBER.get(), "orb_absorber");
        info(registration, FItems.ORE_TAP.get(), "ore_tap");
        info(registration, FItems.TRADE_TAP.get(), "trade_tap");
        info(registration, FItems.SMELTER_TAP.get(), "smelter_tap");
        info(registration, FItems.DISENCHANT_STONE.get(), "disenchant_stone");
        info(registration, FItems.CRYSTAL_HOLDER.get(), "crystal_holder");
        info(registration, FItems.CRYSTAL_BANK.get(), "crystal_bank");
        info(registration, FModular.BURNER.get(), "burner");
        info(registration, FModular.THRUSTER.get(), "thruster");
        info(registration, FModular.JET.get(), "jet");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.BREAKER.get().asItem(), "breaker");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.BELLOWS.get().asItem(), "bellows");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.HAND_BELLOWS.get().asItem(), "hand_bellows");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.BIMETALLIC_STRIP.get().asItem(), "bimetallic_strip");
        info(registration, FModular.COMPRESSOR.get(), "compressor");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.DAMPER.get().asItem(), "damper");
        info(registration, FItems.SOLAR_MIRROR.get(), "solar_mirror");
        info(registration, FModular.DYNAMOTOR.get(), "dynamotor");
        info(registration, FModular.CONVEYOR_BELT.get(), "conveyor_belt");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FLogistics.HEAD_ITEM.get(), "belt_head");
        info(registration, FModular.PALLET_RACK.get(), "pallet_rack");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FStore.RAIL_ITEM.get(), "warehouse_rail");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FStore.HEAD_ITEM.get(), "shuttle_head");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FStore.DOCK_ITEM.get(), "warehouse_dock");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FStore.DESK_ITEM.get(), "catalogue_desk");
        io.github.soundgoodizerfan.feedback.registry.FStore.FITTINGS.forEach((fitting, item) -> info(registration, item.get(), "rack_fitting_" + fitting.id()));
        info(registration, io.github.soundgoodizerfan.feedback.registry.FItems.REDSTONE_EMITTER.get(), "redstone_emitter");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FItems.REDSTONE_RECEIVER.get(), "redstone_receiver");
        io.github.soundgoodizerfan.feedback.registry.FAutomation.SENSOR_ITEMS.forEach((kind, item) -> info(registration, item.get(), kind.id()));
        io.github.soundgoodizerfan.feedback.registry.FormItems.all().stream().filter(g -> g.form().equals("machine_casing"))
                .forEach(g -> info(registration, g.item().get(), "machine_casing"));
        info(registration, io.github.soundgoodizerfan.feedback.registry.FAutomation.PIVOT_MAST_ITEM.get(), "pivot_mast");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FAutomation.STOKER_ITEM.get(), "stoker");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FAutomation.COUNTER_ITEM.get(), "counter");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FAutomation.BOARD_ITEM.get(), "ledger_board");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FAutomation.CROSS_ITEM.get(), "market_cross");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FAutomation.DEPOT_ITEM.get(), "depot");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FAutomation.DEPOT_LINK_CARD.get(), "depot_link_card");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FAutomation.KILN_ZONE_ITEM.get(), "kiln_zone");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FAutomation.CREEL_ITEM.get(), "creel");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FAutomation.FISH_WHEEL_ITEM.get(), "fish_wheel");
        for (var e : java.util.Map.of("dark_cell", io.github.soundgoodizerfan.feedback.registry.FAutomation.DARK_CELL_ITEM,
                "fall_plate", io.github.soundgoodizerfan.feedback.registry.FAutomation.FALL_PLATE_ITEM,
                "fire_plate", io.github.soundgoodizerfan.feedback.registry.FAutomation.FIRE_PLATE_ITEM,
                "crush_head", io.github.soundgoodizerfan.feedback.registry.FAutomation.CRUSH_HEAD_ITEM,
                "fume_port", io.github.soundgoodizerfan.feedback.registry.FAutomation.FUME_PORT_ITEM,
                "shock_plate", io.github.soundgoodizerfan.feedback.registry.FAutomation.SHOCK_PLATE_ITEM,
                "radiation_source", io.github.soundgoodizerfan.feedback.registry.FAutomation.RADIATION_SOURCE_ITEM).entrySet())
            info(registration, e.getValue().get(), e.getKey());
        io.github.soundgoodizerfan.feedback.registry.FAutomation.ARMS.forEach((len, item) -> info(registration, item.get(), "pivot_arm"));
        io.github.soundgoodizerfan.feedback.registry.FAutomation.TIPS.forEach((tip, item) -> info(registration, item.get(), "pivot_tip_" + tip.id()));
        info(registration, io.github.soundgoodizerfan.feedback.registry.FItems.ANALOG_ADAPTER.get(), "analog_adapter");
        io.github.soundgoodizerfan.feedback.registry.FLogistics.MODULE_ITEMS.forEach((m, item) -> info(registration, item.get(), "belt_module_" + m.id()));
        info(registration, FModular.ELECTROMAGNET.get(), "electromagnet");
        info(registration, FModular.LAMP.get(), "lamp");
        info(registration, FItems.LEVITATION_PLATE.get(), "levitation_plate");
        info(registration, FItems.PYRO_PLATE.get(), "pyro_plate");
        info(registration, FItems.HYDRIDE_BED.get(), "hydride_bed");
        info(registration, FItems.SCRUBBING_BED.get(), "scrubbing_bed");
        info(registration, FItems.RUB_GENERATOR.get(), "rub_generator");
        info(registration, FItems.ESSENTIA_VENT.get(), "essentia_vent");
        info(registration, FItems.ESSENTIA_ADAPTER.get(), "essentia_adapter");
        info(registration, FItems.THERMAL_VALVE.get(), "thermal_valve");
        info(registration, FItems.TAINT_GLAZE.get(), "taint_glaze");
        net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(io.github.soundgoodizerfan.feedback.Feedback.id("uranium_glass_block"))
                .ifPresent(item -> info(registration, item, "uranium_glass_block"));
        // The spell guns, Iron's nuclear gear and the Goety foci: those another mod's types make exist only with it, so they are looked up by id.
        for (String id : java.util.List.of("source_tuner", "field_manipulator", "soul_channeler", "spellbook", "staff", "radiation_lined_cloth", "nuclear_rune", "nuclear_upgrade_orb", "alpha_dart_focus", "beta_spray_focus", "gamma_lance_focus", "neutron_bolt_focus", "criticality_flash_focus", "fallout_cloud_focus", "chain_reaction_focus", "meltdown_focus", "fission_bomb_focus", "decay_ward_focus", "half_life_focus", "irradiated_husk_focus", "irradiated_ghoul_focus", "contamination_focus", "transfusion_focus", "cherenkov_step_focus", "dosimeter_focus", "gravedigger_focus", "hellforge_focus", "fang_hammer_focus", "quench_focus", "avaricious_eye_focus", "bellows_focus", "dynamo_focus", "compost_focus", "siphon_focus", "relay_focus"))
            net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(io.github.soundgoodizerfan.feedback.Feedback.id(id))
                    .ifPresent(item -> info(registration, item, id));
        info(registration, FItems.LEVITATION_SLEEVE.get(), "levitation_sleeve");
        info(registration, FItems.COUPLING_SLEEVE.get(), "coupling_sleeve");
        info(registration, FItems.CRUCIBLE_LID.get(), "crucible_lid");
        info(registration, FModular.GAS_TANK.get(), "gas_tank");
        info(registration, FItems.TUBE.get(), "tube");
        info(registration, FItems.LINED_TUBE.get(), "lined_tube");
        info(registration, FItems.WIDE_TUBE.get(), "wide_tube");
        info(registration, FItems.EVACUATED_TUBE.get(), "evacuated_tube");
        info(registration, FItems.TUBE_JUNCTION.get(), "tube_junction");
        info(registration, FItems.PROGRAMMED_JUNCTION.get(), "programmed_junction");
        info(registration, FItems.TUBE_STATION.get(), "tube_station");
        info(registration, FItems.SORTING_STATION.get(), "sorting_station");
        info(registration, FItems.SORT_GAUGE.get(), "sort_gauge");
        info(registration, FItems.VACUUM_PUMP.get(), "vacuum_pump");
        info(registration, FModular.LINEAR_MOTOR.get(), "linear_motor");
        info(registration, FItems.CARRIER.get(), "carrier");
        info(registration, FItems.MAGNETIC_CARRIER.get(), "magnetic_carrier");
        info(registration, FItems.POD.get(), "pod");
        info(registration, FItems.CREATIVE_AIR.get(), "creative_air");
        info(registration, FItems.ENDER_PORT.get(), "ender_port");
        info(registration, FItems.DATA_PORT.get(), "data_port");
        info(registration, FItems.ENDERNET_UPGRADE.get(), "endernet_upgrade");
        info(registration, FItems.ENDER_ANCHOR.get(), "ender_anchor");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.GAS_TURBINE.get().asItem(), "gas_turbine");
        info(registration, FModular.HEAT_EXCHANGER.get(), "heat_exchanger");
        for (net.neoforged.neoforge.registries.DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularMachineHead> head : FModular.MACHINE_HEADS)
            info(registration, head.get(), head.getId().getPath());
        info(registration, FModular.HAND_CRANK.get(), "hand_crank");
        info(registration, FModular.LEYDEN_JAR.get(), "leyden_jar");
        info(registration, FModular.ANTENNA.get(), "antenna");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.OVERSPEED_TRIP.get().asItem(), "overspeed_trip");
        info(registration, FModular.PRESSURE_VESSEL.get(), "pressure_vessel");
        info(registration, FModular.PUMP.get(), "pump");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.STEAM_ENGINE.get().asItem(), "steam_engine");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.STEAM_TURBINE.get().asItem(), "steam_turbine");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.TIMER.get().asItem(), "timer");
        info(registration, FModular.WATER_WHEEL.get(), "water_wheel");
        info(registration, FModular.SAWBLADE.get(), "sawblade");
        for (var part : FModular.PARTS) {
            String id = part.getId().getPath();
            if (id.equals("pry_head") || id.equals("sprung_plate") || id.equals("blast_chamber") || id.equals("line_launcher"))
                info(registration, part.get(), id);
        }
        info(registration, FModular.GALVANIC_CELL.get(), "galvanic_cell");
        info(registration, FModular.THERMOELECTRIC_GENERATOR.get(), "thermoelectric_generator");
        info(registration, FModular.THERMOCOUPLE_PROBE.get(), "thermocouple_probe");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.SCULK_RELAY.get().asItem(), "sculk_relay");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FItems.DATA_SENSOR.get(), "data_sensor");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FItems.AURA_SENSOR.get(), "aura_sensor");
        info(registration, FItems.SOURCE_GAUGE.get(), "source_gauge");
        info(registration, FItems.SPELL_RECEIVER.get(), "spell_receiver");
        info(registration, FItems.ORDER_READER.get(), "order_reader");
        info(registration, FItems.SOURCE_HEARTH.get(), "source_hearth");
        for (String sourcelink : new String[] {"thermal_sourcelink", "radiant_sourcelink", "resonant_sourcelink"})
            net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(io.github.soundgoodizerfan.feedback.Feedback.id(sourcelink))
                    .ifPresent(link -> info(registration, link, sourcelink));
        info(registration, FItems.BINDING_BRAZIER.get(), "binding_brazier");
        info(registration, FItems.WARD_GAUGE.get(), "ward_gauge");
        if (net.neoforged.fml.ModList.get().isLoaded("ars_nouveau"))
            net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.ResourceLocation.parse("ars_nouveau:wixie_charm"))
                    .ifPresent(charm -> registration.addIngredientInfo(charm, Component.translatable("feedback.jei.info.wixie_charm")));
        // what the heat model changes about Twilight Forest's own blocks and items; absent ids are skipped
        for (String id : new String[]{"fire_jet", "encased_fire_jet", "cinder_furnace", "ice_bomb"})
            net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("twilightforest", id))
                    .ifPresent(item -> registration.addIngredientInfo(item, Component.translatable("feedback.jei.info.twilight_" + (id.endsWith("fire_jet") ? "fire_jet" : id))));
        net.minecraft.core.registries.BuiltInRegistries.ITEM.getTagOrEmpty(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("twilightforest", "drying_racks")))
                .forEach(rack -> registration.addIngredientInfo(rack.value(), Component.translatable("feedback.jei.info.twilight_drying_rack")));
        info(registration, io.github.soundgoodizerfan.feedback.compat.goety.GoetyRegistry.SOUL_GAUGE_ITEM.get(), "soul_gauge");
        info(registration, io.github.soundgoodizerfan.feedback.compat.goety.GoetyRegistry.SOUL_COIL_ITEM.get(), "soul_coil");
        info(registration, io.github.soundgoodizerfan.feedback.compat.malum.MalumRegistry.SOUL_TRIGGER_ITEM.get(), "soul_trigger");
        info(registration, io.github.soundgoodizerfan.feedback.compat.malum.MalumRegistry.SPIRIT_GAUGE.get(), "spirit_gauge");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FItems.MATRIX_TALLY.get(), "matrix_tally");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FItems.MANA_GAUGE.get(), "mana_gauge");
        net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("botania", "gaia_spirit"))
                .ifPresent(spirit -> registration.addIngredientInfo(spirit, Component.translatable("feedback.jei.info.gaia_spirit_seed")));
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.AMPERELLIA.get().asItem(), "amperellia");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.AMPERELLIA_COLLECTOR.get().asItem(), "amperellia_collector");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.OPTICAL_TERMINAL.get().asItem(), "optical_terminal");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.LASER.get().asItem(), "laser");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FItems.MEMBRANE_SENSOR.get(), "membrane_sensor");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.REBOILER.get().asItem(), "reboiler");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.FLARE.get().asItem(), "flare");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.BLOCK_CAMERA.get().asItem(), "block_camera");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FBlocks.CAMERA_POLE.get().asItem(), "camera_pole");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FVehicles.FLIGHT_SENSOR_ITEM.get(), "flight_sensor");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FVehicles.GUN_MOUNT_ITEM.get(), "gun_mount");
        info(registration, io.github.soundgoodizerfan.feedback.registry.FVehicles.BEARING_SENSOR_ITEM.get(), "bearing_sensor");
        registration.addIngredientInfo(FItems.POTION.get(), Component.translatable("feedback.jei.info.potion"));
        registration.addIngredientInfo(FItems.POTION_SALTS.get(), Component.translatable("feedback.jei.info.potion_salts"));
    }

    /** The ids of Thaumaturge wand part items Feedback registers; only called when Thaumaturge is loaded (the class it reads is compile-only). */
    private static java.util.List<String> thaumaturgeWandParts() {
        return io.github.soundgoodizerfan.feedback.compat.thaumaturge.api.ThaumaturgeWands.itemIds();
    }

    private static void info(IRecipeRegistration registration, Item item, String key) {
        if (!io.github.soundgoodizerfan.feedback.compat.Interop.hidden(item))
            registration.addIngredientInfo(item, Component.translatable("feedback.jei.info." + key));
    }

    /**
     * Every machine that answers for a category is listed, which is true and is not an identity
     * check: it says "this machine deforms" or "this machine removes", never "this machine makes
     * copper plate". Deformation used to list only the Mechanical Hammer, which was wrong the
     * moment the Wire Drawer, Rolling Mill and Mechanical Press started publishing into the same
     * category too -- see {@link DeformationCategory}'s own doc for the fuller correction.
     */
    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        // Apothic Enchanting's infusion category: our two tables are where it is done now (theirs are hidden and swapped out).
        if (io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicInfusion.available()) {
            try {
                @SuppressWarnings({"unchecked", "rawtypes"})
                mezz.jei.api.recipe.RecipeType<?> infusion = mezz.jei.api.recipe.RecipeType.create("apothic_enchanting", "enchanting",
                        (Class) Class.forName("dev.shadowsoffire.apothic_enchanting.table.infusion.InfusionRecipe"));
                registration.addRecipeCatalysts(infusion, FModular.ENCHANTING_TABLE_ITEM.get(), FModular.RAVEN_ENCHANTING_TABLE_ITEM.get());
            } catch (ReflectiveOperationException missing) {
                Feedback.LOGGER.warn("infusion JEI category not found", missing);
            }
        }
        registration.addRecipeCatalysts(GunOptionCategory.TYPE, io.github.soundgoodizerfan.feedback.registry.FModular.ENGINEERING_TABLE_ITEM.get());
        registration.addRecipeCatalysts(ResearchCategory.TYPE, FModular.RESEARCH_TABLE_ITEM.get());
        registration.addRecipeCatalysts(DeformationCategory.TYPE,
                FItems.TILT_HAMMER.get(), FItems.MECHANICAL_HAMMER.get(), FItems.WIRE_DRAWER.get(),
                FItems.ROLLING_MILL.get(), FItems.MECHANICAL_PRESS.get(), FModular.HAFTED_TOOL.get(),
                FModular.SMITHING_TABLE_ITEM.get(), FModular.ANVIL_ITEM.get());
        registration.addRecipeCatalysts(RemovalCategory.TYPE,
                FItems.DRILL_PRESS.get(), FItems.LATHE.get(), FItems.GRINDING_WHEEL.get());
        registration.addRecipeCatalysts(BrewingIngredientCategory.TYPE, FItems.BREWING_STAND.get());
        registration.addRecipeCatalysts(SeparationCategory.TYPE, FModular.ELECTROMAGNET.get(), io.github.soundgoodizerfan.feedback.registry.FWeapons.MIXER_ITEM.get());
        registration.addRecipeCatalysts(SeparationOreCategory.TYPE, FModular.ELECTROMAGNET.get(), io.github.soundgoodizerfan.feedback.registry.FWeapons.MIXER_ITEM.get());
        registration.addRecipeCatalysts(OreProcessingCategory.TYPE, FItems.MECHANICAL_HAMMER.get(), FItems.ROLLING_MILL.get(),
                io.github.soundgoodizerfan.feedback.registry.FWeapons.MIXER_ITEM.get(), FModular.ELECTROMAGNET.get(), FItems.REACTOR.get(), FItems.ELECTROLYSER.get());
        registration.addRecipeCatalysts(FuelCategory.TYPE, FItems.FIREBOX.get(), FModular.BURNER.get());
        registration.addRecipeCatalysts(PotionShapeCategory.TYPE, FItems.BREWING_STAND.get());
        registration.addRecipeCatalysts(PressCategory.TYPE,
                io.github.soundgoodizerfan.feedback.registry.FWeapons.RELOADING_PRESS_ITEM.get());
        // Thermal Process has no category-wide catalysts: each card carries its own (ThermalContainers).
        // A mix is kept only by a crucible.
        registration.addRecipeCatalysts(MixtureCategory.TYPE, io.github.soundgoodizerfan.feedback.registry.FWeapons.MIXER_ITEM.get(), io.github.soundgoodizerfan.feedback.registry.FWeapons.RELOADING_PRESS_ITEM.get(),
                FModular.CRUCIBLE.get(), FItems.ARC_HEARTH.get());
        registration.addRecipeCatalysts(CircuitChainCategory.TYPE, FItems.CIRCUIT.get());
        registration.addRecipeCatalysts(SolderingCategory.TYPE, FItems.SOLDERING_IRON.get(), FItems.REFLOW_OVEN.get());
        registration.addRecipeCatalysts(EngineeringCategory.TYPE, io.github.soundgoodizerfan.feedback.registry.FModular.ENGINEERING_TABLE_ITEM.get());
        registration.addRecipeCatalysts(PartBenchToolCategory.TYPE, net.minecraft.world.item.Items.CRAFTING_TABLE, io.github.soundgoodizerfan.feedback.registry.FModular.ENGINEERING_TABLE_ITEM.get());
        registration.addRecipeCatalysts(PartBenchPartCategory.TYPE, io.github.soundgoodizerfan.feedback.registry.FModular.SMITHING_TABLE_ITEM.get(), io.github.soundgoodizerfan.feedback.registry.FModular.ANVIL_ITEM.get(), io.github.soundgoodizerfan.feedback.registry.FModular.WOODWORKING_TABLE_ITEM.get(), io.github.soundgoodizerfan.feedback.registry.FModular.STONECUTTER_ITEM.get(), io.github.soundgoodizerfan.feedback.registry.FModular.PREP_TABLE_ITEM.get(), io.github.soundgoodizerfan.feedback.registry.FModular.CREATIVE_TOOL_TABLE_ITEM.get());
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
        // Our vessels are the only things left that can run these; vanilla's own built-in
        // categories now describe blocks that are permanently inert (§4f).
        IRecipeManager recipes = jeiRuntime.getRecipeManager();
        recipes.hideRecipeCategory(RecipeTypes.SMELTING);
        recipes.hideRecipeCategory(RecipeTypes.BLASTING);
        recipes.hideRecipeCategory(RecipeTypes.SMOKING);
        // Vanilla brewing is replaced by the brewing stand's map.
        recipes.hideRecipeCategory(RecipeTypes.BREWING);
        // Vanilla items the mod removed (campfire, tools, ...) list nowhere; the tag is the list, so a pack can extend it.
        var hidden = new ArrayList<net.minecraft.world.item.ItemStack>();
        net.minecraft.core.registries.BuiltInRegistries.ITEM.getTagOrEmpty(net.minecraft.tags.TagKey.create(
                net.minecraft.core.registries.Registries.ITEM, Feedback.id("hidden_from_jei")))
                .forEach(item -> hidden.add(new net.minecraft.world.item.ItemStack(item.value())));
        // Vanilla ores are replaced by the mod's own deposits; the shared c:ores tag, minecraft namespace only, so other mods' ores stay.
        net.minecraft.core.registries.BuiltInRegistries.ITEM.getTagOrEmpty(net.minecraft.tags.TagKey.create(
                net.minecraft.core.registries.Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "ores")))
                .forEach(item -> {
                    if (item.value().builtInRegistryHolder().key().location().getNamespace().equals("minecraft"))
                        hidden.add(new net.minecraft.world.item.ItemStack(item.value()));
                });
        // Vanilla enchanted books, every enchantment and level JEI adds: rites replace them.
        jeiRuntime.getIngredientManager().getAllIngredients(mezz.jei.api.constants.VanillaTypes.ITEM_STACK).stream()
                .filter(s -> s.is(net.minecraft.world.item.Items.ENCHANTED_BOOK)).forEach(hidden::add);
        // Vanilla potions in every form and tipped arrows: our bottles replace them.
        jeiRuntime.getIngredientManager().getAllIngredients(mezz.jei.api.constants.VanillaTypes.ITEM_STACK).stream()
                .filter(s -> s.is(net.minecraft.world.item.Items.POTION) || s.is(net.minecraft.world.item.Items.SPLASH_POTION)
                        || s.is(net.minecraft.world.item.Items.LINGERING_POTION) || s.is(net.minecraft.world.item.Items.TIPPED_ARROW))
                .forEach(hidden::add);
        net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("ars_nouveau", "volcanic_sourcelink"))
                .ifPresent(volcanic -> hidden.add(new net.minecraft.world.item.ItemStack(volcanic)));
        jeiRuntime.getIngredientManager().removeIngredientsAtRuntime(
                mezz.jei.api.constants.VanillaTypes.ITEM_STACK, hidden);
        var materials = io.github.soundgoodizerfan.feedback.process.ClientMaterials.get();
        showPartIngredients(materials);
        showTemplateTools(materials);
        List<ItemStack> prototypes = prototypeStacks();
        Feedback.LOGGER.info("JEI prototypes: {} listed", prototypes.size());
        if (!prototypes.isEmpty())
            jeiRuntime.getIngredientManager().addIngredientsAtRuntime(mezz.jei.api.constants.VanillaTypes.ITEM_STACK, prototypes);
    }

    /**
     * The bootstrap recipes' modular results (six tools, the first hammer, the glove) are in no creative tab, so they are registered
     * as extra ingredients: each is its own entry (told apart by its build), and a lookup lands on its crafting card.
     */
    @Override
    public void registerExtraIngredients(mezz.jei.api.registration.IExtraIngredientRegistration registration) {
        List<ItemStack> outs = bootstrapOutputs();
        List<ItemStack> fresh = outs.stream().filter(s -> !s.isEmpty()
                && !net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals("minecraft")).toList();
        Feedback.LOGGER.info("JEI bootstrap outputs: {} built, {} registered as extra ingredients ({})", outs.size(), fresh.size(), fresh);
        registration.addExtraItemStacks(fresh);
    }

    private static List<ItemStack> bootstrapOutputs() {
        List<ItemStack> outs = new ArrayList<>();
        for (var layout : io.github.soundgoodizerfan.feedback.modular.item.BootstrapToolRecipe.tools())
            outs.add(io.github.soundgoodizerfan.feedback.modular.item.BootstrapToolRecipe.tool(layout));
        outs.add(io.github.soundgoodizerfan.feedback.modular.item.BootstrapToolRecipe.hammer());
        outs.add(io.github.soundgoodizerfan.feedback.modular.item.BootstrapToolRecipe.glove());
        return outs;
    }

    /** A pick is never named "pickaxe" (a Pick Axe has a pick head and an axe head), but players search the vanilla word, so it finds every listed pick. */
    @Override
    public void registerIngredientAliases(mezz.jei.api.registration.IIngredientAliasRegistration registration) {
        List<ItemStack> tools = bootstrapOutputs();
        tools.addAll(templateTools(io.github.soundgoodizerfan.feedback.process.ClientMaterials.get()));
        registration.addAliases(mezz.jei.api.constants.VanillaTypes.ITEM_STACK,
                tools.stream().filter(s -> io.github.soundgoodizerfan.feedback.modular.engineering.ToolAbilities.face(s, "pickaxe_head") != null).toList(),
                net.minecraft.client.resources.language.I18n.get("feedback.jei.alias.pickaxe"));
        List<ItemStack> prototypes = prototypeStacks();
        if (!prototypes.isEmpty())
            registration.addAliases(mezz.jei.api.constants.VanillaTypes.ITEM_STACK, prototypes,
                    net.minecraft.client.resources.language.I18n.get("feedback.prototype"));
    }

    /**
     * One wrought iron tool per single-headed face (pickaxe, axe, shovel...), at the face's default haft (its own rod count), added to the
     * ingredient list so the browser shows what a plain hafted tool is; a lookup lands on the Tools card. Parts a face cannot take in wrought
     * iron fall back to the type's default material.
     */
    private static void showTemplateTools(Map<ResourceLocation, io.github.soundgoodizerfan.feedback.process.Material> materials) {
        if (runtime == null)
            return;
        List<ItemStack> tools = templateTools(materials);
        if (tools.isEmpty())
            return;
        runtime.getIngredientManager().addIngredientsAtRuntime(mezz.jei.api.constants.VanillaTypes.ITEM_STACK, tools);
    }

    /** The tools {@link #showTemplateTools} lists, or none while the client has no types. */
    static List<ItemStack> templateTools(Map<ResourceLocation, io.github.soundgoodizerfan.feedback.process.Material> materials) {
        return io.github.soundgoodizerfan.feedback.client.card.CardTools.templateTools(materials);
    }

    /**
     * The shaped parts (receiver, barrel, heads...) are in no creative tab -- they mean nothing without
     * a material -- so JEI never lists them. One stack per part, made of iron (else copper, else any material with an ingot),
     * is added once; a lookup on it lands on the part cards, which already outputs every part.
     */
    private static void showPartIngredients(Map<ResourceLocation, io.github.soundgoodizerfan.feedback.process.Material> materials) {
        if (runtime == null)
            return;
        var withIngot = materials.entrySet().stream().filter(e -> e.getValue().item(e.getKey(), "ingot").isPresent()).toList();
        // A plain, familiar metal reads as "a part"; map order alone picked leaded solder.
        var stock = java.util.stream.Stream.of("iron", "copper")
                .map(n -> withIngot.stream().filter(e -> e.getKey().getPath().equals(n)).findFirst())
                .flatMap(java.util.Optional::stream).findFirst()
                .or(() -> withIngot.stream().findFirst());
        if (stock.isEmpty())
            return;
        List<ItemStack> parts = FModular.PARTS.stream().map(p -> {
            ItemStack s = new ItemStack(p.get());
            s.set(FModular.FILL.get(),
                    io.github.soundgoodizerfan.feedback.modular.schema.GearBuild.Fill.stock(stock.get().getKey(), "ingot", 1));
            return s;
        }).toList();
        runtime.getIngredientManager().addIngredientsAtRuntime(mezz.jei.api.constants.VanillaTypes.ITEM_STACK, parts);
        runtime.getIngredientManager().addIngredientsAtRuntime(mezz.jei.api.constants.VanillaTypes.ITEM_STACK, slotParts(stock.get().getKey()));
    }

    /** A composed part once per material of each named material after its first, so every one is findable in the ingredient list. */
    private static List<ItemStack> slotParts(net.minecraft.resources.ResourceLocation main) {
        List<ItemStack> out = new java.util.ArrayList<>();
        io.github.soundgoodizerfan.feedback.modular.schema.GearData.known().parts().forEach((id, part) -> {
            if (part.materials().size() < 2 || !net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(id))
                return;
            net.minecraft.world.item.Item item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id);
            List<String> names = List.copyOf(part.materials().keySet());
            for (int i = 1; i < names.size(); i++) {
                // a slot only some variants have is listed on the first of them
                String shape = part.variants().isEmpty() ? "" : part.variants().get(0).name();
                float cells = part.variants().stream().filter(v -> v.name().equals(shape)).map(v -> v.cells()).filter(c -> c > 0f).findFirst().orElse(part.cells());
                for (io.github.soundgoodizerfan.feedback.process.Material.Located l : io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns
                        .slotMaterials(part.materials().get(names.get(i)), io.github.soundgoodizerfan.feedback.process.ClientMaterials.get())) {
                    ItemStack s = new ItemStack(item);
                    java.util.Map<String, net.minecraft.resources.ResourceLocation> mats = new java.util.LinkedHashMap<>();
                    mats.put(names.get(0), main);
                    mats.put(names.get(i), l.id());
                    s.set(io.github.soundgoodizerfan.feedback.registry.FModular.FILL.get(), new io.github.soundgoodizerfan.feedback.modular.schema.GearBuild.Fill(
                            id, shape, mats, "ingot", (int) Math.ceil(cells), java.util.Map.of(), 1f, 0));
                    out.add(s);
                }
            }
        });
        return out;
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
    }

            /** One tool card per pattern of each modular type and one part card per shape a part bench can make. */
    private static void registerModular(IRecipeRegistration registration) {
        var types = io.github.soundgoodizerfan.feedback.modular.schema.GearData.known();
        List<PartBenchToolCard> tools = new ArrayList<>();
        types.all().forEach((id, type) -> tools.add(new PartBenchToolCard(id)));
        registration.addRecipes(PartBenchToolCategory.TYPE, tools);
        registration.addRecipes(EngineeringCategory.TYPE, EngineeringCategory.generated(types.types()));
        registration.addRecipes(PartBenchPartCategory.TYPE, io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping.options(types.all()));
    }

            
    /**
     * The chemistry rules on the reactor's page: one page per rule family with a worked example, and the solubility grid (cations down, anions
     * across, each cell dissolves or drops out) written out from the ion files.
     */
    private static void chemistryInfo(IRecipeRegistration registration) {
        var table = io.github.soundgoodizerfan.feedback.process.IonTable.get();
        if (table.cations().isEmpty())
            return;
        var grid = Component.translatable("feedback.jei.info.chemistry.grid");
        for (var cation : table.cations()) {
            if (io.github.soundgoodizerfan.feedback.process.IonGrid.isHydrogen(cation))
                continue;
            var drops = new ArrayList<Component>();
            var stays = new ArrayList<Component>();
            for (var anion : table.anions())
                (io.github.soundgoodizerfan.feedback.process.IonGrid.dissolves(cation, anion) ? stays : drops)
                        .add(Component.translatable("ion.feedback." + anion.name()));
            grid.append(Component.literal("\n")).append(Component.translatable("ion.feedback." + cation.name())).append(Component.literal(": "))
                    .append(Component.translatable("feedback.jei.info.chemistry.dissolves")).append(join(stays))
                    .append(Component.literal("; ")).append(Component.translatable("feedback.jei.info.chemistry.drops")).append(join(drops));
        }
        registration.addIngredientInfo(FItems.REACTOR.get(), Component.translatable("feedback.jei.info.chemistry.ions"),
                Component.translatable("feedback.jei.info.chemistry.items"), Component.translatable("feedback.jei.info.chemistry.redox"), grid);
    }

    private static Component join(List<Component> parts) {
        var out = Component.empty();
        for (int i = 0; i < parts.size(); i++)
            out.append(i == 0 ? Component.empty() : Component.literal(", ")).append(parts.get(i));
        return parts.isEmpty() ? Component.literal("-") : out;
    }
}
