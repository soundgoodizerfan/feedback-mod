// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.aether;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularHeads;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * The Aether slows any tool that is not its own when it digs Aether blocks (its server config {@code tools_debuff}): it asks the item's
 * description id and the {@code aether:treated_as_aether_item} tag, so a Feedback tool is always "not Aether", whatever its head is made of.
 * Here a modular tool counts as Aether's own when the head that digs the block is made of a material that is Aether's: a material
 * that names an {@code aether:} item among its forms (zanite, gravitite, ambrosium, the relics). Nothing about the tool's own id.
 *
 * <p>The Aether's listener runs at normal priority and always leaves the speed at exactly 1 when it debuffs, so this stashes the speed
 * before it (highest priority) and puts it back after it (lowest) when the stash was not 1 and the result is 1 and the head is Aether's.
 * Aether's types appear nowhere here, so the class loads without it.
 *
 * <p>Taken from the Aether: that behaviour only (read from its source, no code copied). Rejected: tagging every Feedback tool as
 * {@code aether:treated_as_aether_item}, which would unslow iron heads too.
 *
 * <p>shortcut: another mod that slows a tool to exactly 1 on an Aether block is undone too, when the head is Aether's; fine until one does.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class AetherToolSpeed {

    private static final String AETHER = "aether";
    private static final ThreadLocal<Float> BEFORE = new ThreadLocal<>();

    private AetherToolSpeed() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void stash(PlayerEvent.BreakSpeed event) {
        BEFORE.set(event.getNewSpeed());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void restore(PlayerEvent.BreakSpeed event) {
        Float before = BEFORE.get();
        BEFORE.remove();
        if (before == null || event.isCanceled() || event.getNewSpeed() != 1f || before == 1f || !ModList.get().isLoaded(AETHER))
            return;
        if (aetherHead(event.getEntity().getMainHandItem(), event.getState()))
            event.setNewSpeed(before);
    }

    /** Whether the head of {@code stack} that digs {@code state} (else its wearing part) is made of an Aether material. */
    static boolean aetherHead(ItemStack stack, BlockState state) {
        ModularDesign design = ModularStacks.design(stack);
        ModularType type = design == null ? null : ModularTypes.known(design.type());
        if (type == null)
            return false;
        ModularDesign.Part head = design.part(type.wearRole());
        for (String role : type.strikers()) {
            ModularDesign.Part p = design.part(role);
            if (p != null && ModularHeads.of(ModularHeads.kindOf(p, type.roles().get(role))).map(h -> h.digs(state)).orElse(false)) {
                head = p;
                break;
            }
        }
        if (head == null)
            return false;
        Material material = MaterialTable.get().materials().get(head.material());
        return material != null && material.forms().values().stream().anyMatch(id -> AETHER.equals(id.getNamespace()));
    }
}
