// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.geckolib;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

/**
 * Draws a GeckoLib armour piece on a wearer who has a converted copy of it on ({@code modular/item/HostLook}). Client only, and only touched when
 * GeckoLib is loaded. GeckoLib finds its armour by the worn item, which a converted piece no longer is, so it is asked for the original's renderer.
 *
 * <p>Taken from GeckoLib (MIT): its public armour renderer and the order its own armour hook calls it in. Rejected: the hook itself (internal, and
 * keyed to the worn item). The models and textures drawn are the host mod's own, read from the installed mod: none are copied.
 */
public final class GeoWorn {

    private GeoWorn() {
    }

    /** How the wearer moves this frame, as vanilla's armour layer hands it out. */
    public record Motion(float limbSwing, float limbSwingAmount, float partialTick, float headYaw, float headPitch) {
        public static final Motion STILL = new Motion(0f, 0f, 0f, 0f, 0f);
    }

    private static <T extends LivingEntity> HumanoidModel<?> renderer(T wearer, ItemStack look, EquipmentSlot slot, HumanoidModel<T> pose) {
        return GeoRenderProvider.of(look).getGeoArmorRenderer(wearer, look, slot, pose);
    }

    /** Whether GeckoLib draws {@code look} worn. */
    public static boolean draws(LivingEntity wearer, ItemStack look, EquipmentSlot slot, HumanoidModel<LivingEntity> pose) {
        return renderer(wearer, look, slot, pose) instanceof GeoArmorRenderer<?>;
    }

    /** Draws {@code look} in the pose of {@code pose}. It goes through GeckoLib's own buffers, so a buffer begun before this call is spent. */
    public static void draw(LivingEntity wearer, ItemStack look, EquipmentSlot slot, HumanoidModel<LivingEntity> pose, PoseStack stack, int light, Motion motion) {
        if (!(renderer(wearer, look, slot, pose) instanceof GeoArmorRenderer<?> geo))
            return;
        geo.prepForRender(wearer, look, slot, pose, Minecraft.getInstance().renderBuffers().bufferSource(), motion.partialTick(), motion.limbSwing(),
                motion.limbSwingAmount(), motion.headYaw(), motion.headPitch());
        copyPose(pose, geo);
        geo.renderToBuffer(stack, null, light, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void copyPose(HumanoidModel from, HumanoidModel to) {
        from.copyPropertiesTo(to);
    }
}
