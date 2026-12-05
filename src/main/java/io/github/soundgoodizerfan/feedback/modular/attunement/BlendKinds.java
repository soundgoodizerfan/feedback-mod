// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementKinds.onStrike;

import io.github.soundgoodizerfan.feedback.Feedback;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Blend (Brine: mixing) and Sift (Oleum: separating) act on potion effects. Held, {@code blend} passes one of the wielder's effects on to
 * what the blow strikes (a share of its remaining time moves across) and {@code sift} strips effects off the target. Worn,
 * {@code worn_blend} lets the potion effects of whoever strikes the wearer rub off onto the wearer (the bad side), and {@code worn_sift}
 * wears harmful effects off the wearer faster, as milk does. Nothing wears.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class BlendKinds {

    /** Share of an effect's remaining time a level of blend moves across, and the most; and the share a worn blend rubs on. [OPEN] until played */
    private static final float PASS_PER_LEVEL = 0.25f, PASS_MOST = 0.75f, RUB_PER_LEVEL = 0.2f;
    /** Ticks a level of worn sift takes off every harmful effect, each second. [OPEN] until played */
    private static final int WEAR_OFF_PER_LEVEL = 20;

    private BlendKinds() {
    }

    private static MobEffectInstance longest(LivingEntity from) {
        return from.getActiveEffects().stream().filter(e -> !e.isInfiniteDuration()).max(Comparator.comparingInt(MobEffectInstance::getDuration)).orElse(null);
    }

    public static void register() {
        onStrike("blend", (event, a) -> {
            if (!(event.getSource().getEntity() instanceof LivingEntity wielder))
                return;
            MobEffectInstance mine = longest(wielder);
            if (mine == null)
                return;
            int moved = Math.max(1, Math.round(mine.getDuration() * Math.min(PASS_MOST, a.level() * PASS_PER_LEVEL)));
            event.getEntity().addEffect(new MobEffectInstance(mine.getEffect(), moved, mine.getAmplifier(), mine.isAmbient(), mine.isVisible(), mine.showIcon()));
            wielder.removeEffect(mine.getEffect());
            if (mine.getDuration() - moved > 0)
                wielder.addEffect(new MobEffectInstance(mine.getEffect(), mine.getDuration() - moved, mine.getAmplifier(), mine.isAmbient(), mine.isVisible(), mine.showIcon()));
        });
        onStrike("sift", (event, a) -> {
            LivingEntity target = event.getEntity();
            for (int i = 0; i < a.level(); i++) {
                MobEffectInstance one = longest(target);
                if (one == null)
                    break;
                target.removeEffect(one.getEffect());
            }
        });
    }

    private static int worn(LivingEntity wearer, String kind) {
        int n = 0;
        for (ItemStack piece : GearKinds.worn(wearer))
            n += TideKinds.level(piece, kind);
        return n;
    }

    /** A blow taken from a creature under potion effects: a blend plate takes a share of each onto the wearer. */
    @SubscribeEvent
    public static void onRub(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || event.getEntity().level().isClientSide
                || attacker.getActiveEffects().isEmpty())
            return;
        LivingEntity wearer = event.getEntity();
        int level = worn(wearer, "worn_blend");
        if (level <= 0)
            return;
        float share = Math.min(PASS_MOST, level * RUB_PER_LEVEL);
        for (MobEffectInstance e : new ArrayList<>(attacker.getActiveEffects()))
            if (!e.isInfiniteDuration())
                wearer.addEffect(new MobEffectInstance(e.getEffect(), Math.max(1, Math.round(e.getDuration() * share)), e.getAmplifier(),
                        e.isAmbient(), e.isVisible(), e.showIcon()));
    }

    /** A sift plate wears harmful effects off its wearer faster. */
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        var player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % 20 != 0 || player.getActiveEffects().isEmpty())
            return;
        int level = worn(player, "worn_sift");
        if (level <= 0)
            return;
        List<MobEffectInstance> harmful = new ArrayList<>();
        for (MobEffectInstance e : player.getActiveEffects())
            if (e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL && !e.isInfiniteDuration())
                harmful.add(e);
        for (MobEffectInstance e : harmful) {
            int left = e.getDuration() - level * WEAR_OFF_PER_LEVEL;
            player.removeEffect(e.getEffect());
            if (left > 0)
                player.addEffect(new MobEffectInstance(e.getEffect(), left, e.getAmplifier(), e.isAmbient(), e.isVisible(), e.showIcon()));
        }
    }
}
