// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityStruckByLightningEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Lightning Rod: a conducting point held up in a thunderstorm calls the next strike down on the fighter, who takes it as a parry: unhurt, the
 * blow banked. Everything else near is struck as lightning strikes.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class LightningRod {

    private static final Map<UUID, Integer> UP = new HashMap<>();
    /** The bolts called, by id, each with who called it: that one it leaves alone. */
    private static final Map<UUID, UUID> CALLED = new HashMap<>();

    static final Casts.Hold HOLD = new Casts.Hold(ShowTuning.ROD_DRAIN, LightningRod::tick, p -> UP.remove(p.getUUID()));

    private LightningRod() {
    }

    private static boolean storm(ServerPlayer p) {
        ServerLevel lv = p.serverLevel();
        return lv.isThundering() && lv.canSeeSky(BlockPos.containing(p.getEyePosition()).above());
    }

    static boolean act(ServerPlayer p) {
        if (!storm(p))
            return Casts.refuse(p, "lightning_rod");
        UP.put(p.getUUID(), 0);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_SURGE.get(), 0.6f, 0.5f);
        return true;
    }

    private static boolean tick(ServerPlayer p) {
        Integer age = UP.get(p.getUUID());
        if (age == null || !storm(p) || !Features.has(p, "lightning_point")) {
            UP.remove(p.getUUID());
            return false;
        }
        if (age % 5 == 0)
            CastFx.gather(p.serverLevel(), p.getEyePosition().add(0, 0.8, 0), CastFx.ICE, 0.8f, 5);
        if (age < ShowTuning.ROD_TICKS) {
            UP.put(p.getUUID(), age + 1);
            return true;
        }
        UP.remove(p.getUUID());
        strike(p);
        return false;
    }

    private static void strike(ServerPlayer p) {
        ServerLevel lv = p.serverLevel();
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(lv);
        if (bolt == null)
            return;
        bolt.moveTo(p.position());
        bolt.setCause(p);
        CALLED.put(bolt.getUUID(), p.getUUID());
        lv.addFreshEntity(bolt);
        Casts.parried(p, lv.damageSources().lightningBolt(), ShowTuning.ROD_BANK);
        CastFx.parry(p, false);
        Casts.later(p, 20, () -> {
            CALLED.remove(bolt.getUUID());
            p.clearFire(); // the fire it leaves underfoot is part of the strike
        });
        Feedback.LOGGER.info("[lightning_rod] {} takes a strike", p.getScoreboardName());
    }

    @SubscribeEvent
    public static void onStruck(EntityStruckByLightningEvent event) {
        if (!CALLED.isEmpty() && event.getEntity().getUUID().equals(CALLED.get(event.getLightning().getUUID())))
            event.setCanceled(true);
    }
}
