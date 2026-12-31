// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.item;

import java.util.Map;

import org.jetbrains.annotations.Nullable;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.item.Skins;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * How each bracer skin looks, by {@code feedback:skin} id: on the body and in the hand ({@link CurioRenderers}) and as an icon. A new
 * skin is a row here, its arm texture and an item model override.
 */
final class SkinLooks {

    /**
     * @param arm         a 64x64 player skin sheet, drawn on the left arm.
     * @param mirrored    the sheet paints the right arm (UVs 40,16 and 40,32), mirrored onto the left; else the left arm (32,48 and 48,48).
     * @param coversArm   the drawn arm hides the wearer's own; else it is a partial layer over it.
     * @param icon        the {@code feedback:skin} item property, which the bracers' model overrides read.
     */
    record Look(ResourceLocation arm, boolean mirrored, boolean coversArm, int icon) {
    }

    private static final Map<ResourceLocation, Look> LOOKS = Map.of(
            Feedback.id("feedbacker"), look("feedbacker", true, true, 1),
            Feedback.id("knuckleblaster"), look("knuckleblaster", false, true, 2),
            Feedback.id("whiplash"), look("whiplash", false, true, 3),
            Feedback.id("pip_boy"), look("pip_boy", false, false, 4));

    private SkinLooks() {
    }

    private static Look look(String name, boolean mirrored, boolean coversArm, int icon) {
        return new Look(Feedback.id("textures/entity/" + name + "_skin.png"), mirrored, coversArm, icon);
    }

    /** The look of the skin {@code stack} wears, or null for a plain one. */
    @Nullable
    static Look of(ItemStack stack) {
        ResourceLocation skin = Skins.of(stack);
        return skin == null ? null : LOOKS.get(skin);
    }
}
