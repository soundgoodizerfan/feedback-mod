// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import org.jetbrains.annotations.Nullable;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.kick.Boot;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.combat.gear.WornLoad;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.suit.CoilDrive;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** What the casts of a field coil share: the coil itself, and how much of a body a field takes hold of. */
final class Coils {

    /** Bodies that are metal through and through, as a bullet meets them. */
    private static final TagKey<EntityType<?>> BODY_METAL = TagKey.create(Registries.ENTITY_TYPE, Feedback.id("body_metal"));

    private Coils() {
    }

    /** {@code p}'s coil under power to cast {@code cast} with; says why not, as it does for one staggered or riding. */
    @Nullable
    static CoilDrive drive(ServerPlayer p, String cast, boolean boots) {
        if (Lines.busy(p)) {
            p.displayClientMessage(Component.translatable("message.feedback.cast_refused.winch_busy", Component.translatable("skill.feedback.move." + cast)), true);
            return null;
        }
        CoilDrive c = CoilDrive.of(p, boots);
        if (c == null)
            p.displayClientMessage(Component.translatable("message.feedback.cast_refused.coil_power", Component.translatable("skill.feedback.move." + cast)), true);
        return c;
    }

    /** What the piece {@code stack} is made of, or null. */
    @Nullable
    private static Material of(ItemStack stack) {
        Material m = Boot.wearingMaterial(stack);
        return m != null ? m : Material.find(MaterialTable.get().materials(), stack).map(Material.Located::material).orElse(null);
    }

    /** 0 to 1: how much of a field's grip there is on the magnetic metal {@code e} wears or is made of; 0 for none worth speaking of. */
    static float magnetic(LivingEntity e) {
        return share(e, false);
    }

    /** 0 to 1: how readily a changing field heats the metal {@code e} wears or is made of. Iron warms most, any metal some. */
    static float heats(LivingEntity e) {
        return share(e, true);
    }

    private static float share(LivingEntity e, boolean heat) {
        if (e.getType().is(BODY_METAL))
            return 1f;
        float mu = 0f;
        for (ItemStack piece : e.getArmorSlots()) {
            Material m = piece.isEmpty() ? null : of(piece);
            if (m == null)
                continue;
            float takes = m.separation().magnetism();
            if (heat && m.kind().filter(k -> k == Material.Kind.METAL).isPresent())
                takes = Math.max(takes, CoilTuning.PLAIN_METAL);
            mu += WornLoad.of(piece) * takes;
        }
        return mu < CoilTuning.METAL_LEAST ? 0f : Mth.clamp(mu / CoilTuning.METAL_FULL, 0f, 1f);
    }

    static float mass(LivingEntity e) {
        return BodyMass.of(e) + BodyMass.worn(e);
    }

    /** Whether a magnet takes hold of a thing in flight that would be picked up as {@code stack}: its head's metal, or the metal of a plain item. */
    static boolean takes(ItemStack stack) {
        if (stack.isEmpty())
            return false;
        Material m = of(stack);
        return m != null && m.separation().magnetic();
    }
}
