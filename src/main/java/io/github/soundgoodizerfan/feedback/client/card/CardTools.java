// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card;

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

    private static List<ItemStack> kept(Object key, java.util.function.Supplier<List<ItemStack>> make) {
        if (listsFor != ClientMaterials.get()) {
            LISTS.clear();
            listsFor = ClientMaterials.get();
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
        List<ItemStack> tools = kept("templates", () -> buildTemplateTools(materials));
        if (tools.isEmpty())
            LISTS.clear(); // the types have not arrived yet: nothing made without them is worth keeping
        return tools;
    }

    private static List<ItemStack> buildTemplateTools(Map<ResourceLocation, Material> materials) {
        var types = io.github.soundgoodizerfan.feedback.modular.type.ModularTypes.known();
        ResourceLocation iron = ResourceLocation.fromNamespaceAndPath("feedback", "wrought_iron");
        List<ItemStack> tools = new ArrayList<>();
        types.forEach((id, type) -> {
            if (!type.face())
                return;
            io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns.specimen(id, iron, types, materials)
                    .map(d -> io.github.soundgoodizerfan.feedback.modular.type.ModularFaces.toPlan(d, type))
                    .flatMap(d -> io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns.build(d, types, materials))
                    .ifPresent(tools::add);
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
                if (material.fastener().filter(v -> v == q[0]).isEmpty())
                    return;
                for (String form : new java.util.TreeSet<>(Fasteners.FORMS))
                    if (forms.isEmpty() || forms.contains(form))
                    material.item(id, form).ifPresent(item -> out.add(new ItemStack(item)));
            });
        }
        return out;
    }
}
