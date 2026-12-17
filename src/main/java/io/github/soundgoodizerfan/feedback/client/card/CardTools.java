// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.modular.engineering.Fasteners;
import io.github.soundgoodizerfan.feedback.modular.engineering.ToolAbilities;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ItemAbility;

/** Stack lists several cards cycle through: the tools that do an ability and the fasteners a recipe accepts. Read when a card is shown, since materials arrive after the recipe browser starts. */
public final class CardTools {

    private CardTools() {
    }

    /**
     * The tool and fastener lists, kept for the material table they were made from (a join or a reload sends a new one). Each walks
     * every item or material, and a guide page asks every engineering card for its slots to find the cards that hold an item.
     */
    private static final Map<Object, List<ItemStack>> LISTS = new java.util.HashMap<>();
    private static Map<ResourceLocation, Material> listsFor;
    private static io.github.soundgoodizerfan.feedback.modular.schema.GearData listsData;
    private static int listsGeneration = -1;

    private static List<ItemStack> kept(Object key, java.util.function.Supplier<List<ItemStack>> make) {
        // the types and the materials arrive separately on a join: an empty list is kept too, until either changes, or every card rebuilds it
        var data = io.github.soundgoodizerfan.feedback.modular.schema.GearData.known();
        if (listsFor != ClientMaterials.get() || listsData != data
                || listsGeneration != io.github.soundgoodizerfan.feedback.modular.schema.GearData.generation()) {
            LISTS.clear();
            listsFor = ClientMaterials.get();
            listsData = data;
            listsGeneration = io.github.soundgoodizerfan.feedback.modular.schema.GearData.generation();
        }
        List<ItemStack> list = LISTS.get(key);
        if (list == null) {
            list = List.copyOf(make.get());
            LISTS.put(key, list);
        }
        return list;
    }

    private record FastenerKey(int floor, List<String> forms) {
    }

    /** The hafted tools of every face type, built of iron: a bare item does nothing, so cards and JEI list these. Empty while the client has no types. */
    public static List<ItemStack> templateTools(Map<ResourceLocation, Material> materials) {
        if (materials != ClientMaterials.get())
            return buildTemplateTools(materials);
        return kept("templates", () -> buildTemplateTools(materials));
    }

    private static List<ItemStack> buildTemplateTools(Map<ResourceLocation, Material> materials) {
        var data = io.github.soundgoodizerfan.feedback.modular.schema.GearData.known();
        ResourceLocation iron = ResourceLocation.fromNamespaceAndPath("feedback", "wrought_iron");
        List<ItemStack> tools = new ArrayList<>();
        // one specimen of every type that takes a head, each head part in the first head socket
        data.types().forEach((id, type) -> {
            if (type.heads().isEmpty())
                return;
            String socket = type.heads().get(0);
            data.parts().forEach((partId, part) -> {
                if (!part.answers().contains(type.sockets().get(socket).wants().word()) || part.materials().isEmpty())
                    return;
                io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns.specimen(id, iron, data, materials)
                        .map(d -> d.with(socket, List.of(new io.github.soundgoodizerfan.feedback.modular.schema.GearBuild.Fill(partId,
                                part.variants().isEmpty() ? "" : part.variants().getFirst().name(),
                                java.util.Map.of(part.materials().keySet().iterator().next(), iron), "ingot", 1, java.util.Map.of(), 1f, 0))))
                        .flatMap(d -> io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns.build(d, data, materials))
                        .ifPresent(tools::add);
            });
        });
        return tools;
    }

    /** Every item that does {@code ability}: the modular hand tools by what they are, anything answering it, and the ability's item tag. */
    public static List<ItemStack> toolStacks(ItemAbility ability) {
        List<ItemStack> templates = templateTools(ClientMaterials.get());
        if (templates.isEmpty())
            return buildToolStacks(ability, templates);
        return kept(ability, () -> buildToolStacks(ability, templates));
    }

    private static List<ItemStack> buildToolStacks(ItemAbility ability, List<ItemStack> templates) {
        List<ItemStack> out = new ArrayList<>(), candidates = new ArrayList<>();
        // A hafted hand tool does what its face does, so a bare stack of the item does nothing: ask built ones too.
        candidates.addAll(templates);
        BuiltInRegistries.ITEM.forEach(item -> candidates.add(new ItemStack(item)));
        for (ItemStack s : candidates) {
            boolean has;
            try {
                has = ToolAbilities.of(s) == ability || s.is(ToolAbilities.tag(ability)) || s.canPerformAction(ability);
            } catch (RuntimeException e) {
                has = false;
            }
            if (has)
                out.add(s);
        }
        return out;
    }

    /** Every hand tool and machine that does {@code operation}: hand tools by what they do (built ones too), then the machines that answer for it. */
    public static List<ItemStack> operationStacks(io.github.soundgoodizerfan.feedback.process.Operation operation) {
        return kept("op:" + operation, () -> {
            List<ItemStack> out = new ArrayList<>(), candidates = new ArrayList<>(templateTools(ClientMaterials.get()));
            BuiltInRegistries.ITEM.forEach(item -> candidates.add(new ItemStack(item)));
            for (ItemStack s : candidates) {
                try {
                    var op = s.getItem() instanceof io.github.soundgoodizerfan.feedback.item.HandTool tool ? tool.getOperation(s) : null;
                    // Swaging is the hammer's blow worked in a swage block, so a swage lists the hammers, then the blocks.
                    boolean striking = op == io.github.soundgoodizerfan.feedback.process.Operation.BLOW;
                    if (striking && (operation == io.github.soundgoodizerfan.feedback.process.Operation.BLOW
                            || operation == io.github.soundgoodizerfan.feedback.process.Operation.SWAGE))
                        striking = io.github.soundgoodizerfan.feedback.modular.item.ModularHandTool.strikes(s);
                    if (op == operation && striking || striking && operation == io.github.soundgoodizerfan.feedback.process.Operation.SWAGE
                            || op == operation && op != io.github.soundgoodizerfan.feedback.process.Operation.BLOW)
                        out.add(s);
                } catch (RuntimeException e) {
                    // a tool that cannot say what it does without a design is not listed
                }
            }
            if (operation == io.github.soundgoodizerfan.feedback.process.Operation.SWAGE)
                BuiltInRegistries.ITEM.forEach(item -> {
                    var located = Material.find(ClientMaterials.get(), item);
                    if (located.isPresent() && io.github.soundgoodizerfan.feedback.registry.FormItems.dieOf(located.get().form()).filter(o -> o == operation).isPresent())
                        out.add(new ItemStack(item));
                });
            switch (operation) {
                case BLOW -> {
                    out.add(new ItemStack(io.github.soundgoodizerfan.feedback.registry.FItems.TILT_HAMMER.get()));
                    out.add(new ItemStack(io.github.soundgoodizerfan.feedback.registry.FItems.MECHANICAL_HAMMER.get()));
                    out.add(new ItemStack(io.github.soundgoodizerfan.feedback.registry.FItems.MECHANICAL_PRESS.get()));
                }
                case DRAW -> out.add(new ItemStack(io.github.soundgoodizerfan.feedback.registry.FItems.WIRE_DRAWER.get()));
                case ROLL -> out.add(new ItemStack(io.github.soundgoodizerfan.feedback.registry.FItems.ROLLING_MILL.get()));
                case TURN -> out.add(new ItemStack(io.github.soundgoodizerfan.feedback.registry.FItems.LATHE.get()));
                case DRILL -> out.add(new ItemStack(io.github.soundgoodizerfan.feedback.registry.FItems.DRILL_PRESS.get()));
                case GRIND -> out.add(new ItemStack(io.github.soundgoodizerfan.feedback.registry.FItems.GRINDING_WHEEL.get()));
                case SAW -> out.add(new ItemStack(io.github.soundgoodizerfan.feedback.registry.FItems.POWER_CUTTER.get()));
                case THRESH -> out.add(new ItemStack(io.github.soundgoodizerfan.feedback.registry.FItems.THRESHER.get()));
                default -> {
                }
            }
            return out;
        });
    }

    /** Every fastener form of every material whose fastener quality reaches {@code floor}, best last. */
    public static List<ItemStack> fastenerStacks(int floor, List<String> forms) {
        return kept(new FastenerKey(floor, List.copyOf(forms)), () -> buildFastenerStacks(floor, forms));
    }

    private static List<ItemStack> buildFastenerStacks(int floor, List<String> forms) {
        List<ItemStack> out = new ArrayList<>();
        int[] q = {0};
        for (int quality = floor; quality <= 5; quality++) {
            q[0] = quality;
            ClientMaterials.get().forEach((id, material) -> {
                if (material.get(MaterialFacets.FASTENER).filter(v -> v == q[0]).isEmpty())
                    return;
                for (String form : new java.util.TreeSet<>(Fasteners.FORMS))
                    if (forms.isEmpty() || forms.contains(form))
                    material.item(id, form).ifPresent(item -> out.add(new ItemStack(item)));
            });
        }
        return out;
    }
}
