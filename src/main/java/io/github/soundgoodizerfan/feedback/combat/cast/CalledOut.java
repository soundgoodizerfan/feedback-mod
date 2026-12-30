// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.skill.Weakness;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Called Out (cast): everything hostile near a marked body, every golem and every creature on the fighter's side turns on it for a while. The mirror of {@link Challenge}. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class CalledOut {

    private record Call(UUID owner, LivingEntity on, long until) {
    }

    /** Who is answering a call. A creature has one, the last. */
    private static final Map<Mob, Call> CALLS = new HashMap<>();

    private CalledOut() {
    }

    private static Call of(LivingEntity m) {
        Call c = CALLS.isEmpty() ? null : CALLS.get(m);
        return c != null && c.on().isAlive() && c.on().level() == m.level() && m.level().getGameTime() < c.until() ? c : null;
    }

    static boolean act(ServerPlayer p) {
        LivingEntity t = Weakness.look(p);
        if (t == null || !Weakness.marked(p, t.getUUID()) || Allies.of(p, t) || t instanceof Player foe && !p.canHarmPlayer(foe))
            return false;
        int ticks = Casts.span(p, FinisherTuning.CALL_TICKS);
        List<Mob> called = new ArrayList<>();
        for (Mob m : p.level().getEntitiesOfClass(Mob.class, t.getBoundingBox().inflate(Casts.reach(p, FinisherTuning.CALL_REACH)), m -> m != t && m.isAlive()))
            if ((m instanceof Enemy || m instanceof AbstractGolem || Allies.of(p, m)) && m.canAttack(t))
                called.add(m);
        if (called.isEmpty())
            return Casts.refuse(p, "called_out");
        for (Mob m : called) {
            CALLS.put(m, new Call(p.getUUID(), t, p.level().getGameTime() + ticks));
            turn(m, t, ticks);
        }
        ServerLevel lv = p.serverLevel();
        Vec3 c = t.getBoundingBox().getCenter();
        CastFx.pulse(lv, c, Vec3.ZERO, CastFx.CRIMSON, 3f, 12);
        CastFx.shards(lv, c.add(0, t.getBbHeight() * 0.6, 0), CastFx.CRIMSON, 2f, 8);
        CastFx.sound(lv, c, FSounds.CAST_BELL.get(), 1f, 1.3f);
        return true;
    }

    private static void turn(Mob m, LivingEntity t, int ticks) {
        m.setTarget(t);
        var brain = m.getBrain(); // piglins and the like choose by memory, not by the target
        if (brain.checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED))
            brain.setMemoryWithExpiry(MemoryModuleType.ATTACK_TARGET, t, ticks);
        if (brain.checkMemory(MemoryModuleType.ANGRY_AT, MemoryStatus.REGISTERED))
            brain.setMemoryWithExpiry(MemoryModuleType.ANGRY_AT, t.getUUID(), ticks);
        if (m instanceof Warden w) {
            w.increaseAngerAt(t, 150, false);
            w.setAttackTarget(t);
        }
    }

    /** Calls end by their own clock, whatever became of the fighter who made them. */
    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        if (CALLS.isEmpty() || event.getServer().getTickCount() % 5 != 0)
            return;
        List<Map.Entry<Mob, Call>> over = new ArrayList<>();
        for (var it = CALLS.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            if (!e.getKey().isRemoved() && of(e.getKey()) != null)
                continue;
            over.add(Map.entry(e.getKey(), e.getValue()));
            it.remove();
        }
        over.forEach(e -> end(e.getKey(), e.getValue().on())); // letting go asks the target event, which reads the map
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        CALLS.clear();
    }

    private static void end(Mob m, LivingEntity t) {
        if (!m.isAlive())
            return;
        if (m.getTarget() == t)
            m.setTarget(null);
        if (m.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET) && m.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) == t)
            m.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
    }

    /** Whoever answers a call looks at nobody else until it is over. */
    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        Call c = of(event.getEntity());
        if (c != null && event.getNewAboutToBeSetTarget() != c.on())
            event.setNewAboutToBeSetTarget(c.on());
    }

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof Mob m) || event.getNewDamage() <= 0f)
            return;
        Call c = of(m);
        if (c != null && c.on() == event.getEntity() && m.level().getPlayerByUUID(c.owner()) instanceof ServerPlayer p)
            MarkBank.credit(p, event.getEntity(), event.getNewDamage() * FinisherTuning.CALL_SHARE);
    }
}
