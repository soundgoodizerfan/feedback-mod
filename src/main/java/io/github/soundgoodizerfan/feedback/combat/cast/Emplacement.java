// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.weapon.GunItem;
import io.github.soundgoodizerfan.feedback.weapon.GunShots;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Emplacement: the gun is set down and stays, and while its owner holds attack or use it fires from there where they look, by its own firing and what
 * it holds. The gun itself rides on the owner's saved data ({@link Stowed}); what stands in the world is a display of it.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class Emplacement {

    private static final String TAG = "feedback_emplacement";

    private static final class Nest {
        final Display.ItemDisplay shown;
        final ItemStack gun;
        final long until;
        boolean held;

        Nest(Display.ItemDisplay shown, ItemStack gun) {
            this.shown = shown;
            this.gun = gun;
            this.until = shown.level().getGameTime() + ShowTuning.EMPLACE_TICKS;
        }
    }

    private static final Map<UUID, Nest> SETS = new HashMap<>();

    private Emplacement() {
    }

    static boolean standing(ServerPlayer p) {
        return SETS.containsKey(p.getUUID());
    }

    static void pull(ServerPlayer p, boolean held) {
        Nest s = SETS.get(p.getUUID());
        if (s != null)
            s.held = held;
    }

    static boolean act(ServerPlayer p) {
        if (standing(p)) {
            end(p);
            return true;
        }
        if (!(p.getMainHandItem().getItem() instanceof GunItem) || !Features.has(p, "bipod_gun"))
            return Casts.refuse(p, "emplacement");
        ServerLevel lv = p.serverLevel();
        HitResult look = p.pick(4, 1f, false);
        Vec3 flat = Vec3.directionFromRotation(0, p.getYRot());
        Vec3 at = look.getType() == HitResult.Type.MISS ? p.position().add(flat).add(0, 1, 0) : look.getLocation().add(0, 0.35, 0);
        Display.ItemDisplay shown = EntityType.ITEM_DISPLAY.create(lv);
        if (shown == null)
            return false;
        ItemStack gun = p.getMainHandItem().copy();
        CompoundTag tag = shown.saveWithoutId(new CompoundTag());
        tag.put("item", gun.save(p.registryAccess()));
        tag.putString("item_display", "fixed");
        shown.load(tag);
        shown.moveTo(at.x, at.y, at.z, p.getYRot(), 0);
        shown.addTag(TAG);
        SETS.put(p.getUUID(), new Nest(shown, gun));
        lv.addFreshEntity(shown);
        Stowed.put(p, Stowed.GUN, gun);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        PacketDistributor.sendToPlayer(p, new EmplacementPayloads.Standing(true));
        CastFx.sound(lv, at, FSounds.CAST_SLAM.get(), 0.5f, 1.6f);
        Feedback.LOGGER.info("[emplacement] {} sets a gun at {}", p.getScoreboardName(), at);
        return true;
    }

    private static void end(ServerPlayer p) {
        Nest s = SETS.remove(p.getUUID());
        if (s == null)
            return;
        s.shown.discard();
        Stowed.take(p, Stowed.GUN);
        PacketDistributor.sendToPlayer(p, new EmplacementPayloads.Standing(false));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (SETS.isEmpty() || !(event.getEntity() instanceof ServerPlayer p))
            return;
        Nest s = SETS.get(p.getUUID());
        if (s == null)
            return;
        // a death, a logout or a change of dimension has already handed the gun back
        if (!p.isAlive() || s.shown.isRemoved() || s.shown.level() != p.level() || p.level().getGameTime() >= s.until
                || p.distanceTo(s.shown) > ShowTuning.EMPLACE_REACH || Stowed.peek(p, Stowed.GUN).isEmpty()) {
            end(p);
            return;
        }
        Vec3 eye = p.getEyePosition(), far = eye.add(p.getLookAngle().scale(64));
        var seen = p.level().clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 to = (seen.getType() == HitResult.Type.MISS ? far : seen.getLocation()).subtract(s.shown.position());
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90f, pitch = (float) -(Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG);
        s.shown.setYRot(yaw);
        s.shown.setXRot(pitch);
        if (!s.held)
            return;
        GunShots.muzzle(s.shown.position().add(to.normalize().scale(0.6)));
        boolean fired;
        try {
            fired = GunShots.triggerTurned(p.serverLevel(), p, s.gun, yaw, pitch, System.currentTimeMillis(), true, InteractionHand.MAIN_HAND);
        } finally {
            GunShots.muzzle(null);
        }
        if (fired)
            Stowed.update(p, Stowed.GUN, s.gun);
    }

    /** {@link Stowed} gives the gun back; what showed it goes too. */
    @SubscribeEvent
    public static void onLogout(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        Nest s = SETS.remove(event.getEntity().getUUID());
        if (s != null)
            s.shown.discard();
    }

    /** A display saved with its chunk over a crash is nobody's: the gun is with its owner. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity().getTags().contains(TAG))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        SETS.values().forEach(s -> s.shown.discard());
        SETS.clear();
    }
}
