// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.combat.tether.Tether;
import io.github.soundgoodizerfan.feedback.combat.tether.Tethers;
import io.github.soundgoodizerfan.feedback.suit.WinchDrive;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The lines that winch casts have out: one a fighter, since a winch has one drum, so a new one lets the last go. Each is a {@link Tether} on the
 * body it holds, which draws the rope and which a knife, Break Free or On Your Feet can take off, and that ends the line.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class Lines {

    /** One line, worked every tick from the end of the tick until {@link #tick} says it is over. */
    abstract static class Line {
        final ServerPlayer by;
        final LivingEntity body;
        final UUID id = UUID.randomUUID();
        int ticks;

        Line(ServerPlayer by, LivingEntity body) {
            this.by = by;
            this.body = body;
        }

        /** Works one tick. @return whether the line stays out. */
        abstract boolean tick();

        /** How the line takes its body: the {@link Tether#reelRate} it is drawn with. */
        float kind() {
            return body == by ? Tether.CARRY : 0f;
        }

        /** The line is gone, for whatever reason. */
        void end() {
        }

        private boolean stands() {
            return by.isAlive() && !by.isRemoved() && body.isAlive() && !body.isRemoved() && by.level() == body.level() && Tethers.of(body, id) != null;
        }
    }

    private static final Map<UUID, Line> OUT = new HashMap<>();

    private Lines() {
    }

    /** Whether {@code p} has a winch under power to cast {@code cast} with; says why not, as it does for one staggered or riding. */
    static WinchDrive drive(ServerPlayer p, String cast) {
        if (busy(p)) {
            p.displayClientMessage(Component.translatable("message.feedback.cast_refused.winch_busy", Component.translatable("skill.feedback.move." + cast)), true);
            return null;
        }
        WinchDrive w = WinchDrive.of(p);
        if (w == null)
            p.displayClientMessage(Component.translatable("message.feedback.cast_refused.winch_power", Component.translatable("skill.feedback.move." + cast)), true);
        return w;
    }

    /** Blocks a tick the winch snaps {@code e} along. */
    static double rate(WinchDrive w, LivingEntity e) {
        return Math.min(LineTuning.TOP, Math.min(w.speed() * LineTuning.SNAP, w.force() / Math.max(1f, mass(e))));
    }

    static float mass(LivingEntity e) {
        return BodyMass.of(e) + BodyMass.worn(e);
    }

    /** Puts {@code line} out on its body, fixed to {@code anchor}. */
    static void out(Line line, Tether.Anchor anchor, double length) {
        cut(line.by);
        Tethers.add(line.body, new Tether(line.id, anchor, (float) Math.max(LineTuning.SHORTEST, length), line.kind(), 1f, new Tether.Release(0, LineTuning.LONGEST)));
        OUT.put(line.by.getUUID(), line);
    }

    /** The line {@code p} has out, or null. */
    static Line of(ServerPlayer p) {
        return OUT.get(p.getUUID());
    }

    /** Lets go of {@code p}'s line, if one is out. */
    static void cut(ServerPlayer p) {
        Line l = OUT.remove(p.getUUID());
        if (l != null)
            close(l);
    }

    private static void close(Line l) {
        Tethers.remove(l.body, l.id);
        l.end();
    }

    /** Whether the fighter can no longer work a line that needs their hands. */
    static boolean busy(ServerPlayer p) {
        return p.isSpectator() || p.isPassenger() || CombatState.of(p).phase() == CombatPhase.STAGGER;
    }

    /** Draws {@code e} toward {@code to} at up to {@code speed}; its own footing resists as it does a knock. */
    static void draw(LivingEntity e, Vec3 to, double speed) {
        Vec3 way = to.subtract(e.position());
        double gap = way.length();
        if (gap < 1e-3)
            return;
        speed *= 1 - 0.8 * e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        Vec3 v = way.scale(Math.min(speed, gap) / gap);
        Casts.fling(e, v.x, v.y + LineTuning.LIFT, v.z);
        e.resetFallDistance();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (OUT.isEmpty())
            return;
        // A copy: a line that ends may put another out.
        for (Line l : new ArrayList<>(OUT.values())) {
            if (OUT.get(l.by.getUUID()) != l)
                continue;
            boolean stays = l.stands() && l.tick();
            l.ticks++;
            if (!stays && OUT.remove(l.by.getUUID(), l))
                close(l);
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        OUT.clear();
    }

    /** Every line out now. */
    static List<Line> all() {
        return OUT.isEmpty() ? List.of() : new ArrayList<>(OUT.values());
    }
}
