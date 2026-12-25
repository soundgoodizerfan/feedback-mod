// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.item.Tongs;
import io.github.soundgoodizerfan.feedback.machine.cable.CableItem;
import io.github.soundgoodizerfan.feedback.machine.cable.CableRecipe;
import io.github.soundgoodizerfan.feedback.machine.xp.XpWireItem;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialIngredient;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * Crafting-tab displays for the code-matched recipes that name no item (tongs, combat gear, fence, XP wire, torch),
 * built from the loaded materials the way {@link ElectronicsCrafting} builds its examples. The recipes whose inputs
 * are a stateful item (magazine loading, engine and transmission blueprints, food salting, merging and jarring) are registered as unhandled so JEI draws no empty card; each has an info page or its own category.
 */
final class CodeRecipeExamples {

    private CodeRecipeExamples() {
    }

    static void register(mezz.jei.api.registration.IVanillaCategoryExtensionRegistration registration) {
        var crafting = registration.getCraftingCategory();
        var ext = new ElectronicsCrafting.Extension();
        crafting.addExtension(io.github.soundgoodizerfan.feedback.item.TongsRecipe.class, new ElectronicsCrafting.ExtensionOf<>(ext));
        crafting.addExtension(io.github.soundgoodizerfan.feedback.item.HammerCamRecipe.class, new ElectronicsCrafting.ExtensionOf<>(ext));
        crafting.addExtension(io.github.soundgoodizerfan.feedback.machine.cable.FenceRecipe.class, new ElectronicsCrafting.ExtensionOf<>(ext));
        crafting.addExtension(io.github.soundgoodizerfan.feedback.machine.breaker.BreakerRecipe.class, new ElectronicsCrafting.ExtensionOf<>(ext));
        crafting.addExtension(io.github.soundgoodizerfan.feedback.machine.xp.XpWireRecipe.class, new ElectronicsCrafting.ExtensionOf<>(ext));
        crafting.addExtension(io.github.soundgoodizerfan.feedback.control.bimetallic.BimetallicStripRecipe.class, new ElectronicsCrafting.ExtensionOf<>(ext));
        crafting.addExtension(io.github.soundgoodizerfan.feedback.item.LiquidThermometerRecipe.class, new ElectronicsCrafting.ExtensionOf<>(ext));
        crafting.addExtension(io.github.soundgoodizerfan.feedback.machine.levitation.LevitationPlateRecipe.class, new ElectronicsCrafting.ExtensionOf<>(ext));
        crafting.addExtension(io.github.soundgoodizerfan.feedback.machine.pyro.PyroPlateRecipe.class, new ElectronicsCrafting.ExtensionOf<>(ext));
        crafting.addExtension(io.github.soundgoodizerfan.feedback.machine.levitation.LevitationSleeveRecipe.class, new ElectronicsCrafting.ExtensionOf<>(ext));
        crafting.addExtension(io.github.soundgoodizerfan.feedback.machine.bearing.CouplingSleeveRecipe.class, new ElectronicsCrafting.ExtensionOf<>(ext));
        crafting.addExtension(io.github.soundgoodizerfan.feedback.machine.crucible.CrucibleLidRecipe.class, new ElectronicsCrafting.ExtensionOf<>(ext));
        crafting.addExtension(io.github.soundgoodizerfan.feedback.machine.fishwheel.FishWheelRecipe.class, new ElectronicsCrafting.ExtensionOf<>(ext));
        crafting.addExtension(io.github.soundgoodizerfan.feedback.process.TorchRecipe.class, new ElectronicsCrafting.ExtensionOf<>(ext));
        crafting.addExtension(io.github.soundgoodizerfan.feedback.weapon.MagazineLoadRecipe.class, new ElectronicsCrafting.ExtensionOf<>(ext));
        crafting.addExtension(io.github.soundgoodizerfan.feedback.process.FoodSaltingRecipe.class, new ElectronicsCrafting.ExtensionOf<>(ext));
        crafting.addExtension(io.github.soundgoodizerfan.feedback.process.FoodMergeRecipe.class, new ElectronicsCrafting.ExtensionOf<>(ext));
        crafting.addExtension(io.github.soundgoodizerfan.feedback.process.JarFillRecipe.class, new ElectronicsCrafting.ExtensionOf<>(ext));
        crafting.addExtension(io.github.soundgoodizerfan.feedback.modular.engineering.ModularCraftingRecipe.class, new ElectronicsCrafting.ExtensionOf<>(ext));
        crafting.addExtension(io.github.soundgoodizerfan.feedback.compat.apotheosis.PotionCharmCraftingRecipe.class, new ElectronicsCrafting.ExtensionOf<>(ext));
        crafting.addExtension(io.github.soundgoodizerfan.feedback.compat.apotheosis.RiteOfferingRecipe.class, new ElectronicsCrafting.ExtensionOf<>(ext));
        crafting.addExtension(io.github.soundgoodizerfan.feedback.modular.engineering.ModularSwapRecipe.class, new ElectronicsCrafting.ExtensionOf<>(ext));
    }

    private static RecipeHolder<CraftingRecipe> holder(String path, List<List<ItemStack>> inputs, int w, int h, List<ItemStack> outputs) {
        return new RecipeHolder<>(Feedback.id("jei/" + path), new ElectronicsCrafting.Example(inputs, w, h, outputs));
    }

    /** Stacks of {@code form} for every material that has one, with the ids alongside. */
    private static List<Map.Entry<ResourceLocation, ItemStack>> stocks(Map<ResourceLocation, Material> materials, String form) {
        List<Map.Entry<ResourceLocation, ItemStack>> out = new ArrayList<>();
        materials.forEach((id, m) -> m.stack(id, form).ifPresent(s -> out.add(Map.entry(id, s))));
        return out;
    }

    static List<RecipeHolder<CraftingRecipe>> examples(Map<ResourceLocation, Material> materials) {
        List<RecipeHolder<CraftingRecipe>> out = new ArrayList<>();
        ItemStack hammer = new ItemStack(FModular.HAFTED_TOOL.get());

        // Tongs: two rods, a grip and the hammer; the rods cycle, the grip is the first one loaded.
        var rods = stocks(materials, "rod");
        var grips = stocks(materials, "grip");
        if (!rods.isEmpty() && !grips.isEmpty()) {
            List<ItemStack> rodStacks = rods.stream().map(Map.Entry::getValue).toList();
            List<ItemStack> tongs = rods.stream().map(e -> {
                ItemStack t = new ItemStack(FItems.TONGS.get());
                t.set(FDataComponents.TONGS.get(), new Tongs(e.getKey(), grips.get(0).getKey()));
                return t;
            }).toList();
            out.add(holder("tongs", List.of(List.of(hammer), rodStacks, rodStacks, List.of(grips.get(0).getValue())), 3, 2, tongs));
        }

        // Fence: a cable over two rods in a column.
        List<ItemStack> cables = new ArrayList<>(), fences = new ArrayList<>();
        for (ItemStack wire : CableRecipe.WIRE.getItems().toList())
            Material.find(MaterialIngredient.materialsNow(), wire).ifPresent(found -> {
                ItemStack cable = CableItem.of(found.id(), 1);
                cables.add(cable);
                ItemStack fence = new ItemStack(FItems.FENCE.get(), 2);
                fence.set(io.github.soundgoodizerfan.feedback.registry.FModular.FILL.get(), cable.get(io.github.soundgoodizerfan.feedback.registry.FModular.FILL.get()));
                fences.add(fence);
            });
        if (!cables.isEmpty() && !rods.isEmpty()) {
            List<ItemStack> rodStacks = rods.stream().map(Map.Entry::getValue).toList();
            out.add(holder("fence", List.of(cables, rodStacks, rodStacks), 1, 3, fences));
        }

        // Cable gauges other than the standard one (the real recipe's card draws that): one card each, the conductor cycling.
        for (CableRecipe.Layout layout : CableRecipe.LAYOUTS) {
            if (layout.gauge() == io.github.soundgoodizerfan.feedback.machine.cable.CableGauge.STANDARD)
                continue;
            List<ItemStack> conductorStacks = new ArrayList<>(), made = new ArrayList<>();
            for (ItemStack item : layout.conductor().getItems().toList())
                Material.find(MaterialIngredient.materialsNow(), item).ifPresent(found -> {
                    conductorStacks.add(item);
                    made.add(CableItem.of(found.id(), layout.gauge().yield(), null, layout.gauge()));
                });
            if (conductorStacks.isEmpty())
                continue;
            List<List<ItemStack>> in = new ArrayList<>();
            for (int i = 0; i < layout.width() * layout.height(); i++)
                in.add(conductorStacks);
            out.add(holder("cable_" + layout.gauge().getSerializedName(), in, layout.width(), layout.height(), made));
        }

        // Insulated cable: a copper row over a row of one insulating material; the insulator and the coat it makes cycle in step.
        ResourceLocation copperId = Feedback.id("copper");
        List<ItemStack> copperWire = new ArrayList<>(), coatStacks = new ArrayList<>(), coated = new ArrayList<>();
        if (materials.containsKey(copperId) && materials.get(copperId).stack(copperId, "wire").isPresent())
            copperWire.add(materials.get(copperId).stack(copperId, "wire").get());
        materials.forEach((id, m) -> m.electrical().insulation().ifPresent(band -> {
            for (String form : List.of("sheet", "pane", "foil", "plate", "ingot"))
                if (m.stack(id, form).isPresent()) {
                    coatStacks.add(m.stack(id, form).get());
                    coated.add(CableItem.of(copperId, 3, band, io.github.soundgoodizerfan.feedback.machine.cable.CableGauge.STANDARD));
                    return;
                }
        }));
        if (!copperWire.isEmpty() && !coatStacks.isEmpty())
            out.add(holder("cable_insulated", List.of(copperWire, copperWire, copperWire, coatStacks, coatStacks, coatStacks), 3, 2, coated));

        // Breaker from cable: the cable's gauge cycles, and the breaker takes it.
        var ironPlate = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(Feedback.id("wrought_iron_plate"));
        var copper = Feedback.id("copper");
        if (materials.containsKey(copper)) {
            List<ItemStack> gaugedCables = new ArrayList<>(), breakers = new ArrayList<>();
            for (io.github.soundgoodizerfan.feedback.machine.cable.CableGauge gauge : io.github.soundgoodizerfan.feedback.machine.cable.CableGauge.values()) {
                // A finespace wire voxel is not a cable item or a breaker gauge.
                if (gauge == io.github.soundgoodizerfan.feedback.machine.cable.CableGauge.FINE)
                    continue;
                gaugedCables.add(CableItem.of(copper, 1, null, gauge));
                ItemStack breaker = new ItemStack(FItems.BREAKER.get());
                if (gauge != io.github.soundgoodizerfan.feedback.machine.cable.CableGauge.STANDARD)
                    breaker.set(FDataComponents.CABLE_GAUGE.get(), gauge);
                breakers.add(breaker);
            }
            List<ItemStack> ceramic = List.of(new ItemStack(FItems.CERAMIC.get()));
            out.add(holder("breaker_gauged", List.of(ceramic, List.of(new ItemStack(net.minecraft.world.item.Items.LEVER)), ceramic,
                    gaugedCables, List.of(new ItemStack(ironPlate)), gaugedCables, ceramic, ceramic, ceramic), 3, 3, breakers));
        }

        // XP wire: three of one XP conductor, in a row. Any form counts; the first form a material has stands for it.
        List<ItemStack> conductors = new ArrayList<>(), wires = new ArrayList<>();
        materials.forEach((id, m) -> {
            if (m.xpStore().filter(c -> c.conductance() > 0f).isEmpty())
                return;
            for (String form : List.of("ingot", "plate", "gem", "dust", "rod"))
                if (m.stack(id, form).isPresent()) {
                    conductors.add(m.stack(id, form).get());
                    wires.add(XpWireItem.of(id));
                    wires.get(wires.size() - 1).setCount(3);
                    return;
                }
        });
        if (!conductors.isEmpty())
            out.add(holder("xp_wire", List.of(conductors, conductors, conductors), 3, 1, wires));

        // Levitation plate: two plates of one diamagnetic material side by side.
        List<ItemStack> diaPlates = new ArrayList<>(), levitators = new ArrayList<>();
        materials.forEach((id, m) -> {
            if (m.separation().diamagnetism() > 0f && m.stack(id, "plate").isPresent()) {
                diaPlates.add(m.stack(id, "plate").get());
                levitators.add(io.github.soundgoodizerfan.feedback.machine.levitation.LevitationPlateItem.of(id));
            }
        });
        if (!diaPlates.isEmpty())
            out.add(holder("levitation_plate", List.of(diaPlates, diaPlates), 2, 1, levitators));

        // Bimetallic strip: two foils over two foils. One example per metal over copper, the lists cycling together.
        var foils = stocks(materials, "foil");
        List<ItemStack> coppers = new ArrayList<>(), others = new ArrayList<>(), strips = new ArrayList<>();
        for (var e : foils) {
            var pair = new io.github.soundgoodizerfan.feedback.control.bimetallic.Bimetal(copperId, e.getKey());
            var base = materials.containsKey(copperId) ? materials.get(copperId).stack(copperId, "foil") : java.util.Optional.<ItemStack>empty();
            if (base.isPresent() && pair.tripTu(materials).isPresent()) {
                coppers.add(base.get());
                others.add(e.getValue());
                strips.add(pair.stack());
            }
        }
        if (!strips.isEmpty())
            out.add(holder("bimetallic_strip", List.of(coppers, coppers, others, others), 2, 2, strips));

        // Liquid thermometer: a glass vessel, a bucket of the liquid, a plate. One example per buildable pair of liquid and glass.
        List<ItemStack> vessels = new ArrayList<>(), buckets = new ArrayList<>(), scalePlates = new ArrayList<>(), thermometers = new ArrayList<>();
        var plate = materials.containsKey(copperId) ? materials.get(copperId).stack(copperId, "plate") : java.util.Optional.<ItemStack>empty();
        if (plate.isPresent())
            for (var liquid : io.github.soundgoodizerfan.feedback.item.LiquidThermometerPairs.buckets(materials).entrySet())
                for (var glass : io.github.soundgoodizerfan.feedback.item.LiquidThermometerPairs.vessels(materials).entrySet()) {
                    var column = new io.github.soundgoodizerfan.feedback.item.LiquidThermometer(liquid.getKey(), glass.getKey());
                    if (!column.buildable(materials))
                        continue;
                    vessels.add(glass.getValue());
                    buckets.add(liquid.getValue());
                    scalePlates.add(plate.get());
                    thermometers.add(column.stack());
                }
        if (!thermometers.isEmpty())
            out.add(holder("liquid_thermometer", List.of(vessels, buckets, scalePlates), 1, 3, thermometers));

        // Potion charm (Apotheosis): blaze powder over three bottles of one effect, a speed bottle as the example.
        var charm = net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse("apotheosis:potion_charm"));
        if (charm.isPresent()) {
            ItemStack bottle = new ItemStack(FItems.POTION.get());
            bottle.set(FDataComponents.POTION_STATE.get(), new io.github.soundgoodizerfan.feedback.potion.PotionState(java.util.Optional.of(ResourceLocation.parse("minecraft:speed")),
                    0, 3600, 1f, "water", List.of(0f, 0f, 0f), 0L, 20f, -1));
            ItemStack made = new ItemStack(charm.get());
            made.set(net.minecraft.core.component.DataComponents.POTION_CONTENTS, new net.minecraft.world.item.alchemy.PotionContents(net.minecraft.world.item.alchemy.Potions.SWIFTNESS));
            List<ItemStack> blaze = List.of(new ItemStack(net.minecraft.world.item.Items.BLAZE_POWDER));
            out.add(holder("potion_charm", List.of(blaze, blaze, blaze, List.of(bottle), List.of(bottle), List.of(bottle), blaze, blaze, blaze), 3, 3, List.of(made)));
        }

        // Rite offering (Apothic Enchanting): a rite, a warden tendril or infused breath, an amethyst shard.
        var tendril = net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse("apothic_enchanting:warden_tendril"));
        var breath = net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse("apothic_enchanting:infused_breath"));
        if (tendril.isPresent() && breath.isPresent())
            out.add(holder("rite_offering", List.of(List.of(io.github.soundgoodizerfan.feedback.modular.attunement.Rites.of(Feedback.id("edge"), 0.5f)),
                    List.of(new ItemStack(tendril.get()), new ItemStack(breath.get())), List.of(new ItemStack(net.minecraft.world.item.Items.AMETHYST_SHARD))), 3, 1,
                    List.of(io.github.soundgoodizerfan.feedback.modular.attunement.Rites.of(Feedback.id("edge"), 0.5f + io.github.soundgoodizerfan.feedback.compat.apotheosis.RiteOfferingRecipe.GAIN))));

        // Levitation sleeve: a plate and a rod of one diamagnetic material.
        List<ItemStack> sleevePlates = new ArrayList<>(), sleeveRods = new ArrayList<>(), sleeves = new ArrayList<>();
        materials.forEach((id, m) -> {
            if (m.separation().diamagnetism() > 0f && m.stack(id, "plate").isPresent() && m.stack(id, "rod").isPresent()) {
                sleevePlates.add(m.stack(id, "plate").get());
                sleeveRods.add(m.stack(id, "rod").get());
                sleeves.add(io.github.soundgoodizerfan.feedback.machine.levitation.LevitationSleeveItem.of(id));
            }
        });
        if (!sleevePlates.isEmpty())
            out.add(holder("levitation_sleeve", List.of(sleevePlates, sleeveRods), 2, 1, sleeves));

        // Fish wheel: a creel over a water wheel; the wheel's parts and figures carry over.
        out.add(holder("fish_wheel", List.of(List.of(new ItemStack(io.github.soundgoodizerfan.feedback.registry.FAutomation.CREEL_ITEM.get())),
                List.of(new ItemStack(FModular.WATER_WHEEL.get()))), 1, 2,
                List.of(new ItemStack(io.github.soundgoodizerfan.feedback.registry.FAutomation.FISH_WHEEL_ITEM.get()))));

        // Coupling sleeve: a plate and a rod of one metal with a yield strength.
        List<ItemStack> couplingPlates = new ArrayList<>(), couplingRods = new ArrayList<>(), couplings = new ArrayList<>();
        materials.forEach((id, m) -> {
            if (m.mechanical().yieldStrength().isPresent() && m.stack(id, "plate").isPresent() && m.stack(id, "rod").isPresent()) {
                couplingPlates.add(m.stack(id, "plate").get());
                couplingRods.add(m.stack(id, "rod").get());
                couplings.add(io.github.soundgoodizerfan.feedback.machine.bearing.CouplingSleeveItem.of(id));
            }
        });
        if (!couplingPlates.isEmpty())
            out.add(holder("coupling_sleeve", List.of(couplingPlates, couplingRods), 1, 2, couplings));

        // Crucible lid: a rod over a plate of one material with a service temperature.
        List<ItemStack> lidPlates = new ArrayList<>(), lidRods = new ArrayList<>(), lids = new ArrayList<>();
        materials.forEach((id, m) -> {
            if (m.thermal().serviceTemperature().isPresent() && m.stack(id, "plate").isPresent() && m.stack(id, "rod").isPresent()) {
                lidPlates.add(m.stack(id, "plate").get());
                lidRods.add(m.stack(id, "rod").get());
                lids.add(io.github.soundgoodizerfan.feedback.machine.crucible.CrucibleLidItem.of(id));
            }
        });
        if (!lidPlates.isEmpty())
            out.add(holder("crucible_lid", List.of(lidRods, lidPlates), 1, 2, lids));

        // Pyroelectric plate: one crystal plate of a pyroelectric material and two wires.
        List<ItemStack> pyroCrystals = new ArrayList<>(), pyroPlates = new ArrayList<>();
        materials.forEach((id, m) -> {
            if (m.electrical().pyroCoupling().filter(c -> c > 0f).isPresent() && m.stack(id, "crystal_plate").isPresent()) {
                pyroCrystals.add(m.stack(id, "crystal_plate").get());
                pyroPlates.add(io.github.soundgoodizerfan.feedback.machine.pyro.PyroPlateItem.of(id));
            }
        });
        List<ItemStack> anyWire = new ArrayList<>();
        materials.forEach((id, m) -> {
            if (m.kind().filter(k -> k == io.github.soundgoodizerfan.feedback.process.Material.Kind.METAL).isPresent() && m.stack(id, "wire").isPresent())
                anyWire.add(m.stack(id, "wire").get());
        });
        if (!pyroCrystals.isEmpty() && !anyWire.isEmpty())
            out.add(holder("pyro_plate", List.of(pyroCrystals, anyWire, anyWire), 3, 1, pyroPlates));

        // Torch: anything that burns (a material with a flame and a burn time, no chamber) over a stick.
        List<ItemStack> fuels = new ArrayList<>();
        materials.forEach((id, m) -> {
            if (m.get(MaterialFacets.COMBUSTION).filter(c -> c.chamber().isEmpty() && c.flameTemperature().isPresent() && c.burnTicks().isPresent()).isEmpty())
                return;
            for (ResourceLocation item : m.forms().values()) {
                ItemStack s = new ItemStack(BuiltInRegistries.ITEM.get(item));
                if (!s.isEmpty() && s.getCraftingRemainingItem().isEmpty()) {
                    fuels.add(s);
                    return;
                }
            }
        });
        if (!fuels.isEmpty())
            out.add(holder("torch", List.of(fuels, List.of(new ItemStack(Items.STICK))), 1, 2, List.of(new ItemStack(Items.TORCH, 4))));

        // Bootstrap tools: vanilla's layouts, a leather binding, a modular tool out.
        for (var layout : io.github.soundgoodizerfan.feedback.modular.item.BootstrapToolRecipe.tools()) {
            ItemStack made = io.github.soundgoodizerfan.feedback.modular.item.BootstrapToolRecipe.tool(layout);
            if (made.isEmpty() || made.is(layout.getResultItem(null).getItem())) {
                Feedback.LOGGER.warn("JEI bootstrap card skipped for {}: conversion gave {}", layout.getResultItem(null).getItem(), made);
                continue;
            }
            List<List<ItemStack>> in = layout.getIngredients().stream()
                    .map(i -> i.isEmpty() ? (List<ItemStack>) null : List.of(i.getItems())).toList();
            out.add(holder("bootstrap_" + BuiltInRegistries.ITEM.getKey(layout.getResultItem(null).getItem()).getPath(),
                    in, layout.getWidth(), layout.getHeight(), List.of(made)));
        }
        ItemStack firstHammer = io.github.soundgoodizerfan.feedback.modular.item.BootstrapToolRecipe.hammer();
        if (firstHammer.isEmpty())
            Feedback.LOGGER.warn("JEI bootstrap hammer card skipped: BootstrapToolRecipe.hammer() is empty (gear data or materials not loaded yet?)");
        else {
            var layout = io.github.soundgoodizerfan.feedback.modular.item.BootstrapToolRecipe.hammerLayout();
            out.add(holder("bootstrap_hammer", layout.getIngredients().stream()
                    .map(i -> i.isEmpty() ? (List<ItemStack>) null : List.of(i.getItems())).toList(), layout.getWidth(), layout.getHeight(), List.of(firstHammer)));
        }
        modular(materials, out);

        // A charged blaze rod ground in a mortar gives powder that burns; a spent one gives dust with nothing left to burn.
        ItemStack mortar = new ItemStack(FItems.MORTAR.get());
        out.add(holder("blaze_grind_charged", List.of(List.of(mortar), List.of(new ItemStack(Items.BLAZE_ROD))), 2, 1,
                List.of(new ItemStack(Items.BLAZE_POWDER, 2))));
        out.add(holder("blaze_grind_spent", List.of(List.of(mortar), List.of(new ItemStack(FItems.SPENT_BLAZE_ROD.get()))), 2, 1,
                List.of(new ItemStack(FItems.INERT_BLAZE_DUST.get(), 2))));
        return out;
    }

    /**
     * The plain crafting table's modular assembly ({@code ModularCraftingRecipe}): one card per simple type, one slot per item of the
     * type's first form with positions free, each slot cycling the parts (or stock) of every material the role takes; the output is
     * the type's default build. A type whose items would not fit the grid is left to its Tools card.
     */
    private static void modular(Map<ResourceLocation, Material> materials, List<RecipeHolder<CraftingRecipe>> out) {
        var types = io.github.soundgoodizerfan.feedback.modular.schema.GearData.known();
        types.types().forEach((id, type) -> {
            if (type.carried().has("blueprint") && type.carried().get("blueprint").getAsBoolean() || type.sockets().isEmpty())
                return;
            // shortcut: one of each required socket (a ranged socket at its smallest), as the old first form had.
            Map<String, Integer> counts = new java.util.LinkedHashMap<>();
            type.sockets().forEach((name, s) -> {
                if (!s.optional() && !s.wants().held())
                    counts.put(name, Math.max(1, s.min()));
            });
            List<List<ItemStack>> in = new ArrayList<>();
            for (Map.Entry<String, Integer> r : counts.entrySet()) {
                List<ItemStack> choices = io.github.soundgoodizerfan.feedback.client.card.cards.PartBenchToolCard.stacks(type, r.getKey(), 1, materials);
                if (choices.isEmpty())
                    return;
                for (int i = 0; i < r.getValue(); i++)
                    in.add(choices);
            }
            if (in.isEmpty() || in.size() > 9)
                return;
            io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns.starter(id, types, materials)
                    .flatMap(d -> io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns.build(d, types, materials))
                    .ifPresent(made -> {
                        out.add(holder("modular_" + id.getPath(), in, Math.min(3, in.size()), (in.size() + 2) / 3, List.of(made)));
                        swap(id, type, made, materials, types, out);
                    });
        });
    }

    /** The crafting table's part swap ({@code ModularSwapRecipe}): the type's starter build and stock of another material for its wearing part, giving the reworked item. */
    private static void swap(ResourceLocation id, io.github.soundgoodizerfan.feedback.modular.schema.GearType type, ItemStack made, Map<ResourceLocation, Material> materials,
                             io.github.soundgoodizerfan.feedback.modular.schema.GearData types, List<RecipeHolder<CraftingRecipe>> out) {
        var design = io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.build(made);
        var role = type.wearing();
        var old = design == null ? null : design.fill(type.wearing());
        if (old == null || type.carried().has("blueprint") || !type.school().isEmpty())
            return;
        for (ItemStack choice : io.github.soundgoodizerfan.feedback.client.card.cards.PartBenchToolCard.stacks(type, role, old.count(), materials)) {
            var m = choice.get(io.github.soundgoodizerfan.feedback.registry.FModular.FILL.get());
            if (m != null ? m.material().equals(old.material()) : materials.get(old.material()) == null)
                continue;
            List<ItemStack> stock = new ArrayList<>();
            if (m != null || choice.getCount() >= old.count())
                stock.add(choice);
            else
                for (int i = 0; i < old.count(); i++)
                    stock.add(choice.copyWithCount(1));
            List<ItemStack> used = stock.stream().map(x -> x.copyWithCount(1)).toList();
            var result = io.github.soundgoodizerfan.feedback.modular.item.ModularRework.rework(made, used, materials, types,
                    io.github.soundgoodizerfan.feedback.modular.item.ModularRework.Mode.SWAP);
            if (result.isEmpty() || used.size() > 8)
                return;
            List<List<ItemStack>> in = new ArrayList<>();
            in.add(List.of(made));
            used.forEach(u -> in.add(List.of(u)));
            out.add(holder("modular_swap_" + id.getPath(), in, Math.min(3, in.size()), (in.size() + 2) / 3, List.of(result.get())));
            break;
        }
        mend(id, type, made, old, role, materials, types, out);
    }

    /** The same table's repair: a worn item and stock of what its wearing part is made of, giving the item with its life put back. */
    private static void mend(ResourceLocation id, io.github.soundgoodizerfan.feedback.modular.schema.GearType type, ItemStack made,
                             io.github.soundgoodizerfan.feedback.modular.schema.GearBuild.Fill old, String role,
                             Map<ResourceLocation, Material> materials, io.github.soundgoodizerfan.feedback.modular.schema.GearData types,
                             List<RecipeHolder<CraftingRecipe>> out) {
        if (!made.isDamageableItem())
            return;
        ItemStack worn = made.copy();
        worn.setDamageValue(worn.getMaxDamage() / 2);
        for (ItemStack choice : io.github.soundgoodizerfan.feedback.client.card.cards.PartBenchToolCard.stacks(type, role, old.count(), materials)) {
            var m = choice.get(io.github.soundgoodizerfan.feedback.registry.FModular.FILL.get());
            if (m != null ? !m.material().equals(old.material()) : materials.get(old.material()) == null)
                continue;
            ItemStack one = choice.copyWithCount(1);
            var result = io.github.soundgoodizerfan.feedback.modular.item.ModularRework.rework(worn, List.of(one), materials, types,
                    io.github.soundgoodizerfan.feedback.modular.item.ModularRework.Mode.MEND);
            if (result.isEmpty())
                continue;
            out.add(holder("modular_mend_" + id.getPath(), List.of(List.of(worn), List.of(one)), 2, 1, List.of(result.get())));
            return;
        }
    }
}
