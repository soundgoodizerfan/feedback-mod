// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.combat;

import com.mojang.blaze3d.vertex.PoseStack;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.kick.KickTuning;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/**
 * The local player's kicking leg in first person: the skin's leg, with the leggings and boots worn on it, swung up from
 * below the view and back. Held items draw as ever. Armour trims are not drawn.
 *
 * <p>Drawing a leg of one's own from {@link RenderHandEvent}, and the three-tick strike with a longer return, follow
 * One Kick (LostPatrol, MIT, {@code FirstPersonKickRenderer} and {@code KickAnimation}); no code is copied. Rejected:
 * hiding the right hand, replacing the player model.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class FirstPersonKick {

    /** The kicker's {@code tickCount} when the kick began; the player is compared so a respawn starts clean. */
    private static AbstractClientPlayer kicker;
    private static int startTick;
    private static boolean winding;
    private static HumanoidModel<AbstractClientPlayer> outer, inner;

    private FirstPersonKick() {
    }

    static void start(AbstractClientPlayer player) {
        kicker = player;
        startTick = player.tickCount;
        winding = false;
    }

    /** A charged kick's winding: the leg is drawn back low at the edge of the view until the kick, or {@link #stop}. */
    static void windUp(AbstractClientPlayer player) {
        start(player);
        winding = true;
    }

    static void stop() {
        kicker = null;
        winding = false;
    }

    /** 0..1 how far out the leg is, {@code age} ticks into the kick. */
    private static float reach(float age) {
        if (age < CombatPoseTuning.KICK_STRIKE_TICKS) {
            float left = 1f - age / CombatPoseTuning.KICK_STRIKE_TICKS;
            return 1f - left * left;
        }
        float back = (age - CombatPoseTuning.KICK_HOLD_TICKS) / (CombatPoseTuning.KICK_END_TICKS - CombatPoseTuning.KICK_HOLD_TICKS);
        back = Mth.clamp(back, 0f, 1f);
        return 1f - back * back * (3f - 2f * back);
    }

    /** First, so a held item that cancels the event to draw itself does not take the leg with it. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHand(RenderHandEvent event) {
        var mc = Minecraft.getInstance();
        AbstractClientPlayer player = mc.player;
        // The main hand's event only: once a frame.
        if (player == null || player != kicker || event.getHand() != InteractionHand.MAIN_HAND || player.isInvisible())
            return;
        float age = player.tickCount - startTick + event.getPartialTick();
        if (age < 0f || !winding && age >= CombatPoseTuning.KICK_END_TICKS)
            return;
        if (!(mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer))
            return;
        boolean right = player.getMainArm() == HumanoidArm.RIGHT;
        float side = right ? 1f : -1f;
        // Where the leg goes from rest: out in a kick, or back and low while one is wound up.
        float k = winding ? Mth.clamp(age / KickTuning.CHARGE_TICKS, 0f, 1f) : reach(age);
        float x = winding ? CombatPoseTuning.KICK_HIP_X_DRAWN : CombatPoseTuning.KICK_HIP_X_OUT;
        float y = winding ? CombatPoseTuning.KICK_HIP_Y_DRAWN : CombatPoseTuning.KICK_HIP_Y_OUT;
        float z = winding ? CombatPoseTuning.KICK_HIP_Z_DRAWN : CombatPoseTuning.KICK_HIP_Z_OUT;
        float elevation = Mth.lerp(k, CombatPoseTuning.KICK_ELEVATION_REST,
                winding ? CombatPoseTuning.KICK_ELEVATION_DRAWN : CombatPoseTuning.KICK_ELEVATION_OUT);

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(side * Mth.lerp(k, CombatPoseTuning.KICK_HIP_X_REST, x),
                Mth.lerp(k, CombatPoseTuning.KICK_HIP_Y_REST, y),
                Mth.lerp(k, CombatPoseTuning.KICK_HIP_Z_REST, z));
        // Model space is upside down from view space.
        float scale = CombatPoseTuning.KICK_LEG_SCALE;
        pose.scale(-scale, -scale, scale);
        float xRot = -(Mth.HALF_PI + elevation);

        PlayerModel<AbstractClientPlayer> model = renderer.getModel();
        var skin = event.getMultiBufferSource().getBuffer(RenderType.entityTranslucent(player.getSkin().texture()));
        draw(right ? model.rightLeg : model.leftLeg, xRot, pose, skin, event.getPackedLight());
        if (player.isModelPartShown(right ? PlayerModelPart.RIGHT_PANTS_LEG : PlayerModelPart.LEFT_PANTS_LEG))
            draw(right ? model.rightPants : model.leftPants, xRot, pose, skin, event.getPackedLight());

        bake();
        armour(player, EquipmentSlot.LEGS, inner, right, xRot, pose, event.getMultiBufferSource(), event.getPackedLight());
        armour(player, EquipmentSlot.FEET, outer, right, xRot, pose, event.getMultiBufferSource(), event.getPackedLight());
        pose.popPose();
    }

    /** Draws one of the player model's parts at the origin, and leaves it as it was. */
    private static void draw(ModelPart part, float xRot, PoseStack pose, com.mojang.blaze3d.vertex.VertexConsumer buffer, int light) {
        PartPose was = part.storePose();
        boolean visible = part.visible;
        place(part, xRot);
        part.visible = true;
        part.render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
        part.loadPose(was);
        part.visible = visible;
    }

    private static void place(ModelPart part, float xRot) {
        part.setPos(0f, 0f, 0f);
        part.setRotation(xRot, 0f, 0f);
    }

    /** Armour models of our own, so posing them never disturbs the renderer's. */
    private static void bake() {
        if (outer != null)
            return;
        var models = Minecraft.getInstance().getEntityModels();
        outer = new HumanoidModel<>(models.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));
        inner = new HumanoidModel<>(models.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR));
    }

    /** What {@code HumanoidArmorLayer} draws for {@code slot}, one leg of it. */
    private static void armour(AbstractClientPlayer player, EquipmentSlot slot, HumanoidModel<AbstractClientPlayer> base,
            boolean right, float xRot, PoseStack pose, MultiBufferSource buffers, int light) {
        ItemStack stack = player.getItemBySlot(slot);
        if (!(stack.getItem() instanceof ArmorItem item) || item.getEquipmentSlot() != slot)
            return;
        Model model = ClientHooks.getArmorModel(player, stack, slot, base);
        if (!(model instanceof HumanoidModel<?> worn))
            return;
        worn.setAllVisible(false);
        ModelPart leg = right ? worn.rightLeg : worn.leftLeg;
        leg.visible = true;
        // The scale stays: a modular plate sets it to its own shape.
        place(leg, xRot);
        IClientItemExtensions extensions = IClientItemExtensions.of(stack);
        int dye = extensions.getDefaultDyeColor(stack);
        var layers = item.getMaterial().value().layers();
        for (int i = 0; i < layers.size(); i++) {
            ArmorMaterial.Layer layer = layers.get(i);
            int colour = extensions.getArmorLayerTintColor(stack, player, layer, i, dye);
            if (colour == 0)
                continue;
            var texture = ClientHooks.getArmorTexture(player, stack, layer, slot == EquipmentSlot.LEGS, slot);
            worn.renderToBuffer(pose, buffers.getBuffer(RenderType.armorCutoutNoCull(texture)), light, OverlayTexture.NO_OVERLAY, colour);
        }
        if (stack.hasFoil())
            worn.renderToBuffer(pose, buffers.getBuffer(RenderType.armorEntityGlint()), light, OverlayTexture.NO_OVERLAY);
    }
}
