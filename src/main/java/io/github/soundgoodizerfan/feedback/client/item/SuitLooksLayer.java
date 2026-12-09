// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.item;

import java.util.HashSet;
import java.util.Set;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;
import io.github.soundgoodizerfan.feedback.suit.SuitMounts;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * The gun a worn mount module holds, drawn with its own item model on the mount's hardware (the hardware itself is a worn look,
 * {@link GearModels}): lying along the back rails, on the right forearm's hardpoint, on the right shoulder's swivel, or in the right hip's
 * holster. The chest mount draws no gun (its aperture is the reactor ring's lens). Each mount is placed as a held item is (vanilla's
 * {@code ItemInHandLayer}: the part's transform, then a quarter turn back and a half turn about up), so a gun points forward off a hanging
 * arm. Nothing is drawn for a player whose chest and legs hold no mount: two stack reads a frame.
 */
public final class SuitLooksLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    private final ItemInHandRenderer items;
    /** Mounts already written to the log, so each is said once. */
    private static final Set<String> logged = new HashSet<>();

    SuitLooksLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, ItemInHandRenderer items) {
        super(parent);
        this.items = items;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible())
            return;
        mounts(player.getItemBySlot(EquipmentSlot.CHEST), pose, buffer, light, player);
        mounts(player.getItemBySlot(EquipmentSlot.LEGS), pose, buffer, light, player);
    }

    private void mounts(ItemStack piece, PoseStack pose, MultiBufferSource buffer, int light, AbstractClientPlayer player) {
        ModularDesign d = piece.isEmpty() ? null : ModularStacks.design(piece);
        if (d == null || !d.type().getPath().startsWith("exo_"))
            return;
        ModularType t = ModularTypes.known(d.type());
        if (t == null)
            return;
        int drawn = 0;
        for (ModularDesign.Part slot : d.parts()) {
            var role = t.roles().get(slot.role());
            if (role == null || !role.name().startsWith("upgrade") || slot.sub().isEmpty())
                continue;
            ModularDesign md = ModularStacks.design(slot.sub());
            ModularType mt = md == null ? null : ModularTypes.known(md.type());
            if (mt == null)
                continue;
            int kind = 0;
            ItemStack gun = ItemStack.EMPTY;
            for (ModularDesign.Part mp : md.parts()) {
                var mr = mt.roles().get(mp.role());
                if (mr == null)
                    continue;
                if (mr.name().equals("module_mount"))
                    kind = SuitMounts.kindOf(mp.variant());
                else if (mr.name().equals("mounted_gun"))
                    gun = mp.sub();
            }
            if (kind == 0 || kind == 4 || gun.isEmpty())
                continue;
            draw(kind, drawn++, gun, pose, buffer, light, player);
        }
    }

    /** One mounted gun at its kind's spot ({@code SuitMounts} kinds: 1 back, 2 arm, 3 shoulder, 5 hip); a second on the back one step out. */
    private void draw(int kind, int index, ItemStack gun, PoseStack pose, MultiBufferSource buffer, int light, AbstractClientPlayer player) {
        PlayerModel<AbstractClientPlayer> m = getParentModel();
        pose.pushPose();
        // part space in blocks: the wearer's right is -x, y runs down, z toward the back
        switch (kind) {
            case 1 -> {
                m.body.translateAndRotate(pose);
                pose.translate(0f, 0.15f, 0.32f + 0.12f * index);
            }
            case 2 -> {
                m.rightArm.translateAndRotate(pose);
                pose.translate(-0.42f, 0.3f, 0f);
            }
            case 3 -> {
                m.rightArm.translateAndRotate(pose);
                pose.translate(-0.06f, -0.42f, 0f);
            }
            default -> {
                m.rightLeg.translateAndRotate(pose);
                pose.translate(-0.4f, 0.2f, 0f);
            }
        }
        // a holstered gun hangs muzzle down; every other mount points it forward
        pose.mulPose(Axis.XP.rotationDegrees(kind == 5 ? 0f : -90f));
        pose.mulPose(Axis.YP.rotationDegrees(180f));
        pose.scale(0.7f, 0.7f, 0.7f);
        items.renderItem(player, gun, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, false, pose, buffer, light);
        pose.popPose();
        // debug (mounted gun look): each mount kind drawn for a wearer, once
        String line = player.getName().getString() + " kind " + kind + " " + gun.getItem();
        if (logged.size() < 100 && logged.add(line))
            Feedback.LOGGER.info("Mounted gun drawn: {}", line);
    }

    @EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Layers {
        @SubscribeEvent
        static void addLayers(EntityRenderersEvent.AddLayers event) {
            for (var skin : event.getSkins())
                if (event.getSkin(skin) instanceof PlayerRenderer r)
                    r.addLayer(new SuitLooksLayer(r, event.getContext().getItemInHandRenderer()));
        }
    }
}
