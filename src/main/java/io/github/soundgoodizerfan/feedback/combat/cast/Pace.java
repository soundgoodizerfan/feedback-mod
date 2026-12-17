// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillTree.Figure;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Observation's pace limb: Light Foot (a share of the movement-speed penalty the worn armour carries is handed back), Running Start
 * (a straight sprint builds speed), and Fleet (a short burst whose gain is set by how small that penalty is). All three
 * are one transient speed modifier, rewritten only when its rounded value changes. The armour penalty is summed from the
 * worn stacks' own movement-speed attribute modifiers on an equipment change and cached, never read per tick.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class Pace {

    private Pace() {
    }

    private static final ResourceLocation ID = Feedback.id("pace");

    /** [OPEN] stand-ins: Running Start's top gain, ramp ticks and the turn (degrees a tick) that breaks it. */
    private static final float RUN_MAX = 0.25f;
    private static final int RUN_RAMP = 60;
    private static final float TURN_DEG = 12f;
    /** [OPEN] Fleet: top gain bare, the least gain in full plate (share of the top), the burst's ticks, and the armour speed penalty (fraction of base speed) at which only the least is left. */
    private static final float FLEET_MAX = 0.6f, FLEET_LEAST = 0.2f, FLEET_CAP_SLOW = 0.3f;
    /** A player's base walking speed: an additive speed modifier is read as this share of it. */
    private static final float BASE_SPEED = 0.1f;
    private static final int FLEET_TICKS = 50;
    /** [OPEN] stand-ins: a spurred start's ticks of speed and the ticks before the next. */
    private static final int SPUR_BOOST = 60, SPUR_COOLDOWN = 200;

    private static final class State {
        float yaw, light, applied, slow;
        boolean slowKnown;
        boolean runner;
        int run;
        long fleetUntil, spurAfter;
        float fleetGain;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    /** Fleet: a burst of speed for two and a half seconds; bare it is +60%, and every Mu of armour worn takes from the gain. */
    static boolean act(ServerPlayer p) {
        if (p.isPassenger() || p.isInWater())
            return false;
        State s = STATES.computeIfAbsent(p.getUUID(), k -> new State());
        s.fleetGain = FLEET_MAX * Mth.clamp(1f - slow(p, s) / FLEET_CAP_SLOW, FLEET_LEAST, 1f);
        s.fleetUntil = p.level().getGameTime() + FLEET_TICKS;
        ServerLevel lv = p.serverLevel();
        CastFx.pulse(lv, p.position().add(0, 0.1, 0), Vec3.ZERO, CastFx.STEEL, 1.2f, 8);
        CastFx.trail(lv, p, new Vec3(0, 0.15, 0), CastFx.STEEL, 0.12f, FLEET_TICKS);
        CastFx.debris(lv, p.position(), 10, 0.4);
        CastFx.sound(lv, p.position(), FSounds.CAST_WHOOSH.get(), 0.9f, 1.3f);
        CastFx.sound(lv, p.position(), FSounds.ROLL_WHOOSH.get(), 0.8f, 1.3f);
        return true;
    }

    /** The worn armour's speed penalty as a fraction of base speed, from the cache (summed on first need). */
    private static float slow(ServerPlayer p, State s) {
        if (!s.slowKnown)
            recompute(p, s);
        return s.slow;
    }

    /** Sums the negative movement-speed modifiers on the worn armour stacks: the only place they are read. */
    private static void recompute(ServerPlayer p, State s) {
        float[] sum = {0f};
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() != EquipmentSlot.Type.HUMANOID_ARMOR)
                continue;
            p.getItemBySlot(slot).forEachModifier(slot, (attr, mod) -> {
                if (attr.is(Attributes.MOVEMENT_SPEED) && mod.amount() < 0)
                    sum[0] -= mod.operation() == AttributeModifier.Operation.ADD_VALUE ? (float) mod.amount() / BASE_SPEED : (float) mod.amount();
            });
        }
        s.slow = sum[0];
        s.slowKnown = true;
    }

    @SubscribeEvent
    public static void onEquip(LivingEquipmentChangeEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && event.getSlot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR)
            recompute(p, STATES.computeIfAbsent(p.getUUID(), k -> new State()));
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p))
            return;
        State s = STATES.computeIfAbsent(p.getUUID(), k -> new State());
        long now = p.level().getGameTime();
        if ((now + p.getId()) % 20 == 0) { // the skill lookups walk every tree: twice a second is plenty
            s.light = Skills.modifier(p, Figure.LIGHT_FOOT);
            s.runner = Skills.unlocked(p, SkillKey.RUNNING_START);
        }
        float lightGain = s.light > 0f ? s.light * slow(p, s) : 0f;
        // Spurred heels give a practised runner a kick off the mark.
        if (s.runner && p.isSprinting() && s.run == 0 && !p.isPassenger() && now >= s.spurAfter
                && ModularTraits.worn(p).stream().anyMatch(w -> w.id().equals("rowel"))) {
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, SPUR_BOOST));
            s.spurAfter = now + SPUR_COOLDOWN;
        }
        if (s.runner && p.isSprinting() && !p.isPassenger()) {
            s.run = Math.abs(Mth.wrapDegrees(p.getYRot() - s.yaw)) > TURN_DEG ? 0 : Math.min(RUN_RAMP, s.run + 1);
        } else
            s.run = 0;
        s.yaw = p.getYRot();
        boolean fleet = now < s.fleetUntil;
        float want = Math.round((lightGain + RUN_MAX * s.run / RUN_RAMP + (fleet ? s.fleetGain : 0f)) * 100f) / 100f;
        var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (want != s.applied || speed.hasModifier(ID) != (want != 0f)) {
            speed.removeModifier(ID);
            if (want != 0f)
                speed.addTransientModifier(new AttributeModifier(ID, want, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            s.applied = want;
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        STATES.remove(event.getEntity().getUUID());
    }
}
