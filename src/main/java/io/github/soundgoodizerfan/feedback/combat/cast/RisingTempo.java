// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Rising Tempo, always on once owned (not a cast): with empty hands, each blow landed within a second and a half of the last is fifteen percent harder than the one before, to eight deep; a pause breaks it. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class RisingTempo {

    private RisingTempo() {
    }

    /** Per fighter: the game tick the chain breaks and the blows landed so far. */
    private static final Map<UUID, long[]> CHAINS = new HashMap<>();
    private static final int WINDOW = 30, MAX = 8;
    private static final float PER_BLOW = 0.15f;

    /** Run by {@code DamageResolver}, in its phase. */
    public static void onBlow(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer p) || event.getSource().getDirectEntity() != p)
            return;
        if (!io.github.soundgoodizerfan.feedback.combat.skill.Skills.unlocked(p, SkillKey.RISING_TEMPO)
                || io.github.soundgoodizerfan.feedback.combat.hit.WeaponProfile.meleeOf(p).tempo() < io.github.soundgoodizerfan.feedback.combat.hit.ProfileTuning.TEMPO_MIN)
            return;
        // Innate: the first quick blow, bare-handed or with a quick weapon, starts the chain, so there is nothing to cast.
        long[] chain = CHAINS.computeIfAbsent(p.getUUID(), k -> new long[]{0, 0});
        event.setAmount(event.getAmount() * (1f + PER_BLOW * chain[1]));
        chain[1] = Math.min(MAX, chain[1] + 1);
        chain[0] = p.level().getGameTime() + WINDOW;
        Vec3 c = event.getEntity().getBoundingBox().getCenter();
        CastFx.shards(p.serverLevel(), c, CastFx.GOLD, 0.5f + chain[1] * 0.1f, 5);
        CastFx.sound(p.serverLevel(), c, FSounds.CAST_PUNCH.get(), 0.7f, 0.9f + chain[1] * 0.07f);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !CHAINS.containsKey(p.getUUID()))
            return;
        if (p.level().getGameTime() >= CHAINS.get(p.getUUID())[0]) { // a miss, or a pause: the tempo drops
            CHAINS.remove(p.getUUID());
            CastFx.pulse(p.serverLevel(), p.position().add(0, 0.1, 0), Vec3.ZERO, CastFx.STEEL, 0.8f, 6);
        }
    }
}
