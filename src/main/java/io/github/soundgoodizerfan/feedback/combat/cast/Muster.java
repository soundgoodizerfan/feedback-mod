// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.skill.Horns;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Weakness;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.net.PingPayload;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Muster: sounded, it shows the allies in earshot where you are for a while, and every foe you hit in that time is marked for them. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Muster {

    private record Call(long until, Set<UUID> allies, Set<UUID> marked) {
    }

    private static final Transient<Call> CALLS = Transient.create();

    private Muster() {
    }

    static boolean act(ServerPlayer p) {
        ItemStack horn = Horns.of(p);
        if (horn.isEmpty())
            return Casts.refuse(p, "muster");
        Set<UUID> allies = new HashSet<>();
        for (ServerPlayer a : p.serverLevel().players())
            if (a != p && !a.isSpectator() && a.distanceTo(p) <= TeamTuning.MUSTER_REACH && Allies.of(p, a))
                allies.add(a.getUUID());
        CALLS.put(p.getUUID(), new Call(p.level().getGameTime() + Casts.span(p, TeamTuning.MUSTER_TICKS), allies, new HashSet<>()));
        // a horn sounds its own tune; anything else tolls
        var tune = horn.get(DataComponents.INSTRUMENT);
        Holder<SoundEvent> sound = tune == null ? null : tune.value().soundEvent();
        p.serverLevel().playSound(null, p.getX(), p.getY(), p.getZ(), sound == null ? SoundEvents.BELL_BLOCK : sound.value(), SoundSource.PLAYERS,
                TeamTuning.MUSTER_VOLUME, 1f);
        p.level().gameEvent(p, GameEvent.INSTRUMENT_PLAY, p.position());
        p.swing(InteractionHand.MAIN_HAND, true);
        CastFx.pulse(p.serverLevel(), p.position().add(0, 1, 0), net.minecraft.world.phys.Vec3.ZERO, CastFx.GOLD, 8f, 12);
        CastFx.column(p.serverLevel(), p.position(), CastFx.GOLD, 6f, 20);
        Feedback.LOGGER.info("[muster] {} calls {} allies", p.getScoreboardName(), allies.size());
        return true;
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (CALLS.size() == 0 || !(event.getEntity() instanceof ServerPlayer p))
            return;
        Call c = CALLS.get(p.getUUID());
        if (c == null)
            return;
        long now = p.level().getGameTime();
        if (now >= c.until()) {
            CALLS.remove(p.getUUID());
            return;
        }
        if (now % TeamTuning.MUSTER_EVERY != 0)
            return;
        // the ping's outline shows through walls, and only to the one it is sent to
        BlockPos at = p.blockPosition();
        PingPayload seen = new PingPayload(List.of(at, at.above()), List.of(), TeamTuning.MUSTER_EVERY + 2);
        for (UUID id : c.allies())
            if (p.serverLevel().getPlayerByUUID(id) instanceof ServerPlayer a && Allies.of(p, a))
                PacketDistributor.sendToPlayer(a, seen);
    }

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        if (CALLS.size() == 0 || event.getNewDamage() <= 0f || !(event.getSource().getEntity() instanceof ServerPlayer p))
            return;
        LivingEntity t = event.getEntity();
        Call c = CALLS.get(p.getUUID());
        if (c == null || t == p || !t.isAlive() || p.level().getGameTime() >= c.until() || Allies.of(p, t) || !c.marked().add(t.getUUID()))
            return;
        StateMoves.land(p, SkillKey.MUSTER, t);
        for (UUID id : c.allies())
            if (p.serverLevel().getPlayerByUUID(id) instanceof ServerPlayer a && a != t && a.level() == t.level())
                Weakness.coinMark(a, t);
    }
}
