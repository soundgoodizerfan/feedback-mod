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

    /** The hafted tools of every face type, built of iron: a bare item does nothing, so cards and JEI list these. Empty while the client has no types. */
    public static List<ItemStack> templateTools(Map<ResourceLocation, Material> materials) {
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
        List<ItemStack> out = new ArrayList<>(), candidates = new ArrayList<>();
        // A hafted hand tool does what its face does, so a bare stack of the item does nothing: ask built ones too.
        candidates.addAll(templateTools(ClientMaterials.get()));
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
