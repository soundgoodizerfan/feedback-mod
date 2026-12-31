// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.feel.CombatCues;
import io.github.soundgoodizerfan.feedback.combat.feel.FeelTuning;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.item.ModularCurio;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.suit.WristBlobs;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.weapon.GunAmmo;
import io.github.soundgoodizerfan.feedback.weapon.GunItem;
import io.github.soundgoodizerfan.feedback.weapon.GunShots;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;

import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.later;

/**
 * Mark and Fire, any gun, laid like VATS but in real time: hold the key, the sights snap to the creature nearest the crosshair,
 * left and right pick another, up and down pick its head, chest, legs or feet. Attack queues one loaded round at that pick
 * ({@link #MARKS_MOST} at most), a thing can take several; the chance shown is the chance the round finds the part. With Dead to
 * rights, use queues a sure one for a combo step: it cannot miss and lands {@link #CRIT} times as hard. Letting go, filling the
 * queue or running out of stamina fires: one shot at every mark, two ticks apart whatever the gun's cycle, turned to by the camera.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class MarkAndFire {

    private MarkAndFire() {
    }

    /** One queued shot: the creature and its part (0 head, 1 chest, 2 legs, 3 feet). */
    private record Mark(int id, int part, boolean sure) {
    }

    /** One volley being laid: the shots queued so far, the most that can be, when it began, and what the sights are on. */
    private static final class Marking {
        final List<Mark> marks = new ArrayList<>();
        final int max;
        final long start;
        int sel = -1, part = 1;

        Marking(int max, long start) {
            this.max = max;
            this.start = start;
        }
    }

    private static final Map<UUID, Marking> MARKS = new HashMap<>();
    private static final net.minecraft.resources.ResourceLocation SLOW = Feedback.id("mark_slow");
    /** The longest a volley may be laid, ticks; how far and how wide the sights pick. */
    private static final int LIMIT = 120;
    private static final double RANGE = 40, CONE = 0.9;
    /** STAND-INS: the most shots one volley holds, and how much harder a sure one lands. */
    private static final int MARKS_MOST = 6;
    private static final float CRIT = 1.5f;
    /** STAND-INS: how much of the body each part is (head to feet) for the hit chance, and the damage a hit there carries. */
    private static final float[] PART_SIZE = {0.45f, 0.9f, 0.75f, 0.55f}, PART_DAMAGE = {1.5f, 1f, 0.75f, 0.6f};
    /** Where up the body a shot aimed at each part goes (share of height). */
    private static final float[] PART_AT = {0.9f, 0.65f, 0.375f, 0.125f};
    /** A hit part's effect lasts this long, ticks; the longest a landed round's part waits to be read by the damage event. */
    private static final int EFFECT_TICKS = 60, PENDING_TICKS = 40;

    /** A shot in flight at a part: who fired it, the part and when it lapses. Keyed by the creature. */
    private record Pending(UUID shooter, int part, boolean sure, long until) {
    }

    private static final Map<UUID, ArrayDeque<Pending>> PENDING = new HashMap<>();

    /** STAND-IN: 0.2 a tick, so a full six seconds costs 24 on top of the 10 to start; to be felt in play. */
    static final Casts.Hold HOLD = new Casts.Hold(0.2f, MarkAndFire::active, MarkAndFire::execute);

    static boolean active(ServerPlayer p) {
        return MARKS.containsKey(p.getUUID());
    }

    /** This cast's technique id. */
    private static final String ID = "mark_and_fire";

    /** Whether {@code p} has the skill itself, rather than only the grant of an exo bracer's Targeting blob. */
    private static boolean skilled(ServerPlayer p) {
        // a curio with module slots is the exo bracer: its grant is the blob's, and the blob is asked on its own
        return Skills.ownedWithout(p, ID, s -> {
            var f = ModularStacks.figures(s);
            return f != null && s.getItem() instanceof ModularCurio && f.get(ModularFigures.Fig.SUIT_SLOTS) > 0f;
        });
    }

    /** Whether {@code p} may lay marks at all: a Targeting blob running, or the skill. */
    private static boolean able(ServerPlayer p) {
        return WristBlobs.targeting(p) || skilled(p);
    }

    static boolean act(ServerPlayer p) {
        ItemStack gun = p.getMainHandItem();
        int rounds = gun.getItem() instanceof GunItem ? GunAmmo.count(gun) : 0;
        if (rounds < 1)
            return false;
        if (!able(p))
            return Casts.refuse(p, "targeting");
        MARKS.put(p.getUUID(), new Marking(Math.min(rounds, MARKS_MOST), p.level().getGameTime()));
        var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        speed.removeModifier(SLOW);
        speed.addTransientModifier(new AttributeModifier(SLOW, -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        CombatCues.everyone(p, FSounds.FEEL_LIGHT.get(), FeelTuning.LIGHT_VOLUME, 0.5f);
        CastFx.sound(p.serverLevel(), p.getEyePosition(), FSounds.CAST_LOCK.get(), 0.8f, 1.4f);
        return true;
    }

    /** What the sights can pick: creatures near the look, in sight, left to right. */
    private static List<LivingEntity> candidates(ServerPlayer p) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : Casts.near(p, eye.add(look.scale(RANGE / 2)), RANGE / 2 + 1)) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            if (to.lengthSqr() < RANGE * RANGE && to.normalize().dot(look) > CONE && p.hasLineOfSight(e))
                out.add(e);
        }
        out.sort(java.util.Comparator.comparingDouble(e -> e.getBoundingBox().getCenter().subtract(eye).dot(right)
                / Math.max(0.1, e.getBoundingBox().getCenter().subtract(eye).dot(look))));
        return out;
    }

    /** The chance a round finds {@code part} of {@code t}: the whole body is exact, a part is smaller and further is harder. */
    static float chance(ServerPlayer p, LivingEntity t, int part) {
        double fall = 1 - 0.4 * Math.min(1, p.distanceTo(t) / RANGE);
        return (float) Mth.clamp(PART_SIZE[part] * fall, 0.05, 0.95);
    }

    /** A pick from the client: 0 and 1 move the sights left and right, 2 and 3 up and down the body, 4 queues a shot, 5 a sure one. */
    static void input(ServerPlayer p, int action) {
        Marking m = MARKS.get(p.getUUID());
        if (m == null)
            return;
        List<LivingEntity> c = candidates(p);
        int at = -1;
        for (int i = 0; i < c.size(); i++)
            if (c.get(i).getId() == m.sel)
                at = i;
        switch (action) {
            case 0, 1 -> {
                if (!c.isEmpty())
                    m.sel = c.get(Math.floorMod(at + (action == 1 ? 1 : -1), c.size())).getId();
            }
            case 2, 3 -> {
                m.part = Mth.clamp(m.part + (action == 2 ? -1 : 1), 0, 3);
            }
            case 4, 5 -> {
                if (at < 0 || m.marks.size() >= m.max)
                    return;
                LivingEntity t = c.get(at);
                boolean sure = action == 5;
                if (sure && !(Skills.unlocked(p, SkillKey.DEAD_TO_RIGHTS) && Combo.count(p) >= 1))
                    return;
                // without the skill, every mark is bought from the bracer's charge
                if (!skilled(p) && !WristBlobs.payMark(p)) {
                    Casts.refuse(p, "targeting");
                    return;
                }
                // the combo step goes only with a mark that is laid
                if (sure)
                    Combo.spend(p, 1);
                m.marks.add(new Mark(t.getId(), m.part, sure));
                CastFx.gather(p.serverLevel(), t.getBoundingBox().getCenter(), CastFx.CRIMSON, 1f, 6);
                CastFx.sound(p.serverLevel(), p.getEyePosition(), FSounds.CAST_LOCK.get(), 0.8f, 0.8f + 0.1f * m.marks.size());
                if (m.marks.size() >= m.max)
                    execute(p);
            }
            default -> {
            }
        }
    }

    // --- a wearer's program (suit/SuitPrograms) ---------------------------------------------------------
    // The same volley and the same picks as the keys. A step, a part or a mark with none being laid starts the cast first, with its
    // stamina and its wait; without the skill or a running Targeting blob every one of these does nothing and reads 0.

    private static Marking volley(ServerPlayer p) {
        if (!able(p) || !active(p) && !Casts.begin(p, ID))
            return null;
        return MARKS.get(p.getUUID());
    }

    /** Steps the sights to the next creature to the right ({@code step} 1) or left (-1). */
    public static void programPick(ServerPlayer p, int step) {
        if (volley(p) != null)
            input(p, step > 0 ? 1 : 0);
    }

    /** Aims the next mark at part 0 head, 1 chest, 2 legs or 3 feet. */
    public static void programPart(ServerPlayer p, int part) {
        Marking m = volley(p);
        if (m != null)
            m.part = Mth.clamp(part, 0, 3);
    }

    /** Lays a mark on the pick. */
    public static void programLay(ServerPlayer p) {
        if (volley(p) != null)
            input(p, 4);
    }

    /** Fires the marks laid; starts nothing. */
    public static void programFire(ServerPlayer p) {
        if (active(p) && able(p))
            execute(p);
    }

    private static LivingEntity pick(ServerPlayer p) {
        Marking m = MARKS.get(p.getUUID());
        return m != null && p.serverLevel().getEntity(m.sel) instanceof LivingEntity t && able(p) ? t : null;
    }

    public static boolean picked(ServerPlayer p) {
        return pick(p) != null;
    }

    /** Blocks to the picked creature, 0 with none. */
    public static float pickDistance(ServerPlayer p) {
        LivingEntity t = pick(p);
        return t == null ? 0f : p.distanceTo(t);
    }

    /** The chance a round finds the chosen part of the pick, 0 to 1. */
    public static float pickChance(ServerPlayer p) {
        LivingEntity t = pick(p);
        return t == null ? 0f : chance(p, t, MARKS.get(p.getUUID()).part);
    }

    /** Marks laid in the volley under way. */
    public static int marked(ServerPlayer p) {
        Marking m = MARKS.get(p.getUUID());
        return m == null || !able(p) ? 0 : m.marks.size();
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !active(p))
            return;
        Marking m = MARKS.get(p.getUUID());
        long now = p.level().getGameTime();
        ItemStack gun = p.getMainHandItem();
        if (!p.isAlive() || !(gun.getItem() instanceof GunItem) || GunAmmo.count(gun) < 1) {
            end(p);
            return;
        }
        if (now - m.start > LIMIT) {
            if (m.marks.isEmpty())
                end(p);
            else
                execute(p);
            return;
        }
        if (p.tickCount % 10 == 0)
            Combo.breathe(p); // laying a volley takes longer than a combo's window
        // The sights stay on a creature: keep the pick while it is still in reach, else take the nearest the look.
        List<LivingEntity> c = candidates(p);
        if (c.stream().noneMatch(e -> e.getId() == m.sel))
            m.sel = c.stream().min(java.util.Comparator.comparingDouble(e -> e.getBoundingBox().getCenter().subtract(p.getEyePosition()).normalize()
                    .distanceToSqr(p.getLookAngle()))).map(LivingEntity::getId).orElse(-1);
        if (p.tickCount % 2 == 0)
            send(p, m, c, now);
    }

    private static void send(ServerPlayer p, Marking m, List<LivingEntity> c, long now) {
        List<Float> chances = new ArrayList<>();
        if (p.serverLevel().getEntity(m.sel) instanceof LivingEntity t) {
            for (int i = 0; i < 4; i++)
                chances.add(chance(p, t, i));
        }
        List<Integer> queue = new ArrayList<>();
        m.marks.forEach(k -> queue.add(k.id() << 4 | (k.sure() ? 8 : 0) | k.part()));
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new CastPayloads.MarkState(true, m.sel, m.part,
                c.stream().map(LivingEntity::getId).toList(), chances, queue, m.max, (int) Math.max(0, LIMIT - (now - m.start))));
    }

    private static void end(ServerPlayer p) {
        MARKS.remove(p.getUUID());
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new CastPayloads.MarkState(false, -1, -1, List.of(), List.of(), List.of(), 0, 0));
        p.getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(SLOW);
    }

    /** The hammer lets go: turn to each mark in order and put a shot in it, two ticks apart. */
    private static void execute(ServerPlayer p) {
        Marking m = MARKS.get(p.getUUID());
        end(p);
        if (m == null)
            return;
        for (int i = 0; i < m.marks.size(); i++) {
            Mark mark = m.marks.get(i);
            later(p, i * 2, () -> {
                ItemStack held = p.getMainHandItem();
                if (!p.isAlive() || !(held.getItem() instanceof GunItem) || GunAmmo.count(held) < 1
                        || !(p.serverLevel().getEntity(mark.id()) instanceof LivingEntity e) || !e.isAlive())
                    return;
                boolean hit = mark.sure() || p.getRandom().nextFloat() < chance(p, e, mark.part());
                Vec3 aim = e.getBoundingBox().getCenter();
                aim = new Vec3(aim.x, e.getY() + e.getBbHeight() * PART_AT[mark.part()], aim.z);
                if (!hit) {
                    // A miss goes wide of the body, to the side the shooter sees it on.
                    Vec3 side = aim.subtract(p.getEyePosition()).cross(new Vec3(0, 1, 0)).normalize();
                    aim = aim.add(side.scale(e.getBbWidth() / 2 + 0.8));
                } else {
                    PENDING.computeIfAbsent(e.getUUID(), k -> new ArrayDeque<>())
                            .add(new Pending(p.getUUID(), mark.part(), mark.sure(), p.level().getGameTime() + PENDING_TICKS));
                }
                Vec3 d = aim.subtract(p.getEyePosition());
                float yaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG);
                float pitch = (float) (-Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
                // Ask the client to ease the view round to it, so the volley sweeps the player round the room, one mark at a time.
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new CastPayloads.Turn(yaw, pitch));
                CastFx.bolt(p.serverLevel(), p.getEyePosition().add(0, -0.3, 0), aim, CastFx.CRIMSON, 0.015f, 4);
                GunShots.triggerTurned(p.serverLevel(), p, held, yaw, pitch, System.currentTimeMillis(), false, InteractionHand.MAIN_HAND);
            });
        }
    }

    /** A round that found its part: that part's damage (more for a sure one) and what the part does. Run by {@code DamageResolver}. */
    public static void onDamage(LivingIncomingDamageEvent event) {
        LivingEntity t = event.getEntity();
        ArrayDeque<Pending> queue = PENDING.get(t.getUUID());
        if (queue == null || !(event.getSource().getEntity() instanceof ServerPlayer p))
            return;
        queue.removeIf(q -> t.level().getGameTime() > q.until());
        Pending pend = queue.peek();
        if (pend != null && p.getUUID().equals(pend.shooter()))
            queue.poll();
        else
            pend = null;
        if (queue.isEmpty())
            PENDING.remove(t.getUUID());
        if (pend == null)
            return;
        int part = pend.part();
        event.setAmount(event.getAmount() * PART_DAMAGE[part] * (pend.sure() ? CRIT : 1f));
        switch (part) {
            case 0 -> t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, EFFECT_TICKS, 0));
            case 2 -> t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, EFFECT_TICKS, 1));
            case 3 -> CombatTicker.stagger(t, EFFECT_TICKS / 2, ParryTuning.STAGGER_SLOW);
            default -> {
            }
        }
    }
}
