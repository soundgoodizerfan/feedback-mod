// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.Rearms;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Not Today: a killing blow leaves half a heart, and enough health must be back within a few seconds or the fighter falls after all, to what struck
 * them. Food and Walk It Off heal nothing meanwhile. The time left is saved with the player, so leaving the game is no way out. The void and {@code /kill} are not refused.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class NotToday {

    /** Player data: ticks left to win the health back in. */
    private static final String LEFT = "feedback_not_today";
    /** What struck each fighter who is standing on borrowed time. */
    private static final Transient<DamageSource> STRUCK = Transient.create();
    /** The fall itself must not be refused. */
    private static boolean falling;

    private NotToday() {
    }

    /** First of all listeners: a death that does not happen must not reach the rest. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || falling)
            return;
        if (standing(p)) {
            end(p);
            return;
        }
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !Skills.unlocked(p, SkillKey.NOT_TODAY) || !Rearms.ready(p, SkillKey.NOT_TODAY))
            return;
        event.setCanceled(true);
        p.setHealth(1f);
        p.invulnerableTime = 20;
        Rearms.spendFor(p, SkillKey.NOT_TODAY, RallyTuning.STAND_REARM);
        STRUCK.put(p.getUUID(), event.getSource());
        kept(p).putInt(LEFT, RallyTuning.STAND_TICKS);
        LooseHealth.put(p, p.getMaxHealth(), RallyTuning.STAND_TICKS);
        show(p, RallyTuning.STAND_TICKS);
        Vec3 at = p.position().add(0, 1, 0);
        CastFx.pulse(p.serverLevel(), at, Vec3.ZERO, CastFx.CRIMSON, 2f, 12);
        CastFx.shards(p.serverLevel(), at, CastFx.CRIMSON, 1.2f, 8);
        CastFx.sound(p.serverLevel(), at, FSounds.CAST_BELL.get(), 1f, 0.7f);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !p.isAlive() || !standing(p))
            return;
        int left = kept(p).getInt(LEFT) - 1;
        if (p.getHealth() >= 1f + RallyTuning.STAND_NEED) {
            end(p);
            CastFx.sound(p.serverLevel(), p.position().add(0, 1, 0), FSounds.CAST_MEND.get(), 1f, 1.2f);
            return;
        }
        if (left > 0) {
            kept(p).putInt(LEFT, left);
            if (left % 20 == 0) {
                show(p, left);
                CastFx.heartbeat(p, 1f + (RallyTuning.STAND_TICKS - left) / (float) RallyTuning.STAND_TICKS * 0.5f);
            }
            return;
        }
        DamageSource by = STRUCK.get(p.getUUID());
        end(p);
        falling = true;
        try {
            p.setHealth(0f);
            p.die(by == null ? p.damageSources().genericKill() : by);
        } finally {
            falling = false;
        }
    }

    /** The part of the player's data that comes along through a portal out of the End as well. */
    private static CompoundTag kept(Player p) {
        CompoundTag all = p.getPersistentData();
        if (!all.contains(Player.PERSISTED_NBT_TAG))
            all.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return all.getCompound(Player.PERSISTED_NBT_TAG);
    }

    /** Whether {@code p} is on borrowed time: a full belly and a safe distance win nothing back then, only what someone does. */
    public static boolean standing(Player p) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).contains(LEFT);
    }

    private static void end(ServerPlayer p) {
        kept(p).remove(LEFT);
        STRUCK.remove(p.getUUID());
        show(p, 0);
    }

    private static void show(ServerPlayer p, int ticks) {
        PacketDistributor.sendToPlayer(p, new CastPayloads.Stand(ticks, 1f + RallyTuning.STAND_NEED));
    }
}
