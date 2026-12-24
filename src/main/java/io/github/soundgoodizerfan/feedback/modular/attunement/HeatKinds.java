// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.process.Material;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementKinds.onFlame;
import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementKinds.onStrike;
import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementKinds.onStruck;

/**
 * The runtime kinds of the Heat effect. Registers its handlers with
 * {@link AttunementKinds} for the three shared moments, and subscribes to any other event itself, reading a part's
 * attunements through {@link MaterialPerks#attunements}.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class HeatKinds {

    /** Fire damage a level of insulate turns away at best, before the lining's conductivity weighs in. [OPEN] until played */
    private static final float INSULATE_PER_LEVEL = 0.2f;
    /** The most fire damage the whole outfit can turn away. [OPEN] until played */
    private static final float INSULATE_MAX = 0.8f;
    /** Conductivity at which a lining insulates half as well (copper is far above it, wool far below). [OPEN] until played */
    private static final float INSULATE_HALF_CONDUCTIVITY = 0.01f;
    /** Conductivity assumed for a lining material that states none. [OPEN] until played */
    private static final float INSULATE_FALLBACK_CONDUCTIVITY = 0.01f;

    /** Frozen ticks a level of Heat- edge adds per blow, on top of what the target already carries. [OPEN] until played */
    private static final int FREEZE_TICKS_PER_LEVEL = 40;
    /** Frozen ticks past the point where freezing starts to hurt, the most blows can stack. [OPEN] until played */
    private static final int FREEZE_OVERSTACK = 40;

    /** Frozen ticks a Cold grip keeps its holder at: a base plus a step per level; past the freezing line it hurts, as a hot grip burns. [OPEN] until played */
    private static final int CHILL_BASE = 50, CHILL_PER_LEVEL = 50, CHILL_OVER = 10;
    /** Ticks between chills. */
    private static final int CHILL_PERIOD = 5;

    /** Gun barrel cooling: share added per level of {@code vent_cold}, and the most the barrel may cool at (a trade, not a freeze). [OPEN] until played */
    private static final float VENT_COLD_PER_LEVEL = 0.3f, VENT_COLD_MAX = 3f;
    /** Gun barrel heat: share of extra heat per shot per level of {@code vent_hot}, and its ceiling. [OPEN] until played */
    private static final float VENT_HOT_PER_LEVEL = 0.25f, VENT_HOT_MAX = 2.5f;

    /** Share of fire damage a level of {@code burn_wielder} on worn gear adds (the flip of insulate), and the most the outfit can add. [OPEN] */
    private static final float SCORCH_PER_LEVEL = 0.2f, SCORCH_MAX = 1f;

    private HeatKinds() {
    }

    private static float gunMult(ItemStack gun, String kind, float perLevel, float max) {
        int n = TideKinds.level(gun, kind);
        return n == 0 ? 1f : Math.min(max, 1f + perLevel * n);
    }

    /** Multiplier on a gun's cooling rate: 1 without a {@code vent_cold} part. */
    public static float gunCooling(ItemStack gun) {
        return gunMult(gun, "vent_cold", VENT_COLD_PER_LEVEL, VENT_COLD_MAX);
    }

    /** Multiplier on the heat a shot puts in the barrel: 1 without a {@code vent_hot} part. */
    public static float gunShotHeat(ItemStack gun) {
        return gunMult(gun, "vent_hot", VENT_HOT_PER_LEVEL, VENT_HOT_MAX);
    }

    /**
     * The temperature a stack's Heat+ edge (an {@code ignite_target} part: blade, head, tip or barrel) holds it at, or null
     * for none: the hottest part's flame temperature, else the fixed enchant heat. A permanent figure, never spent.
     */
    public static Tu edgeTu(ItemStack stack) {
        Tu hottest = null;
        for (MaterialPerks.Attunement a : MaterialPerks.attunements(stack)) {
            if (!a.kind().equals("ignite_target"))
                continue;
            Tu t = a.material().get(MaterialFacets.COMBUSTION).flatMap(Material.Combustion::flameTemperature)
                    .orElse(new Tu(ModularTuning.ENCHANT_BURN_FALLBACK_TU));
            if (hottest == null || t.value() > hottest.value())
                hottest = t;
        }
        return hottest;
    }

    public static void register() {
        // Heat- on an edge: each blow stacks freezing as powder snow does, so the target slows and then takes damage.
        onStrike("freeze", (event, a) -> {
            float harm = chill(event.getEntity(), a);
            if (harm > 0f)
                event.setAmount(event.getAmount() + harm);
        });
        onStrike("ignite_target", (event, a) -> {
            float harm = ignite(event.getEntity(), a);
            if (harm > 0f)
                event.setAmount(event.getAmount() + harm);
        });
        onStruck("ignite_attacker", (attacker, a) -> {
            float harm = ignite(attacker, a);
            if (harm > 0f)
                attacker.hurt(attacker.damageSources().generic(), harm);
        });
        // Cold on a plate: whoever strikes the wearer is chilled, as an edge chills what it strikes.
        onStruck("chill_attacker", (attacker, a) -> {
            float harm = chill(attacker, a);
            if (harm > 0f)
                attacker.hurt(attacker.damageSources().generic(), harm);
        });
        // A part that burns the wielder (fire aspect on a handle) burns at its flame temperature, else a fixed heat.
        onFlame("burn_wielder", a -> a.material().get(MaterialFacets.COMBUSTION).flatMap(Material.Combustion::flameTemperature)
                .orElse(new Tu(ModularTuning.ENCHANT_BURN_FALLBACK_TU)));
    }

    /** Harm a level of a hedged Cold does a body that cannot freeze. [OPEN] until played */
    private static final float SURE_CHILL = 1f;

    /** Sets {@code body} alight. One that no fire burns takes a hedged word's heat at once instead: the damage it returns, else 0. */
    private static float ignite(LivingEntity body, MaterialPerks.Attunement a) {
        float seconds = a.level() * ModularTuning.PERK_IGNITE_SECONDS_PER_LEVEL;
        if (a.sure() && (body.fireImmune() || body.hasEffect(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE)))
            return seconds;
        body.igniteForSeconds(seconds);
        return 0f;
    }

    /** Stacks freezing on {@code body} as powder snow does. One that cannot freeze takes a hedged word's cold at once instead: the damage it returns, else 0. */
    private static float chill(LivingEntity body, MaterialPerks.Attunement a) {
        if (!body.canFreeze())
            return a.sure() ? SURE_CHILL * a.level() : 0f;
        body.setTicksFrozen(Math.min(body.getTicksFrozen() + a.level() * FREEZE_TICKS_PER_LEVEL, body.getTicksRequiredToFreeze() + FREEZE_OVERSTACK));
        return 0f;
    }

    /**
     * A Cold grip chills the hand on it: the holder is kept part frozen, slowed, and from level 2 hurt by it. Leather worn anywhere turns it,
     * as it does powder snow. A Cold lining does the same to the wearer; the coldest piece worn decides, so a full set is no colder than one.
     */
    @SubscribeEvent
    public static void onHold(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
        var p = event.getEntity();
        if (p.level().isClientSide || p.tickCount % CHILL_PERIOD != 0 || p.isCreative() || p.isSpectator())
            return;
        int level = TideKinds.level(p.getMainHandItem(), "chill_wielder", p) + TideKinds.level(p.getOffhandItem(), "chill_wielder", p);
        for (ItemStack piece : GearKinds.worn(p))
            level = Math.max(level, TideKinds.level(piece, "chill_wielder", p));
        if (level > 0 && (p.canFreeze() || sureChill(p)))
            p.setTicksFrozen(Math.max(p.getTicksFrozen(), Math.min(p.getTicksRequiredToFreeze() + CHILL_OVER, CHILL_BASE + level * CHILL_PER_LEVEL)));
    }

    /** Whether a hedged Cold is among what {@code p} holds or wears: leather does not turn it. */
    private static boolean sureChill(net.minecraft.world.entity.player.Player p) {
        var stacks = new java.util.ArrayList<>(GearKinds.worn(p));
        p.getHandSlots().forEach(stacks::add);
        return stacks.stream().flatMap(s -> MaterialPerks.attunements(s, p).stream()).anyMatch(a -> a.sure() && a.kind().equals("chill_wielder"));
    }

    /**
     * Fire on a wearer or holder of Cold (insulate, or chill_wielder on a grip or lining) parts: each turns away a share, weighted by how poor a conductor its material is; worn
     * Heat (burn_wielder) gear adds a share instead.
     */
    public static void onFire(LivingIncomingDamageEvent event) {
        if (!event.getSource().is(DamageTypeTags.IS_FIRE))
            return;
        float kept = 1f, scorch = 0f;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = event.getEntity().getItemBySlot(slot);
            if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
                kept *= insulateKept(stack, event.getEntity());
                scorch += TideKinds.level(stack, "burn_wielder", event.getEntity());
            } else if (slot.getType() == EquipmentSlot.Type.HAND)
                kept *= insulateKept(stack, event.getEntity());
        }
        if (event.getEntity() instanceof net.minecraft.world.entity.player.Player p) {
            ItemStack pack = io.github.soundgoodizerfan.feedback.modular.part.ModularBackpack.wornStack(p);
            kept *= insulateKept(pack, p);
            scorch += TideKinds.level(pack, "burn_wielder", p);
        }
        float factor = Math.max(kept, 1f - INSULATE_MAX) * (1f + Math.min(SCORCH_MAX, scorch * SCORCH_PER_LEVEL));
        event.setAmount(event.getAmount() * factor);
    }

    private static float insulateKept(ItemStack worn, LivingEntity wearer) {
        float kept = 1f;
        for (MaterialPerks.Attunement a : MaterialPerks.attunements(worn, wearer)) {
            if (!a.kind().equals("insulate") && !a.kind().equals("chill_wielder"))
                continue;
            float k = a.material().thermal().conductivity().map(c -> c.workPerTickPerTu())
                    .orElse(INSULATE_FALLBACK_CONDUCTIVITY);
            kept *= 1f - INSULATE_PER_LEVEL * a.level() * INSULATE_HALF_CONDUCTIVITY / (INSULATE_HALF_CONDUCTIVITY + k);
        }
        return kept;
    }

    /** A kill made with a Heat+ edge in hand (a blade or a gun barrel) is the advancement. */
    @SubscribeEvent
    public static void onKill(net.neoforged.neoforge.event.entity.living.LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof net.minecraft.server.level.ServerPlayer p
                && (edgeTu(p.getMainHandItem()) != null || edgeTu(p.getOffhandItem()) != null))
            io.github.soundgoodizerfan.feedback.core.EventTrigger.fire(p, "progress/combat/hot_edge");
    }
}
