// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementKinds.onStrike;
import static io.github.soundgoodizerfan.feedback.modular.attunement.TideKinds.worn;

import io.github.soundgoodizerfan.feedback.Feedback;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Blend (Brine: mixing) and Sift (Oleum: separating) act on potion effects. Held, {@code blend} passes one of the wielder's effects on to
 * what the blow strikes (a share of its remaining time moves across) and {@code sift} strips effects off the target. On a plate,
 * {@code blend_attacker} passes one of the wearer's effects to whoever strikes them and {@code sift_attacker} strips the striker's. On a
 * lining, {@code worn_blend} lets the potion effects of whoever strikes the wearer rub off onto the wearer (the bad side), and {@code worn_sift}
 * wears harmful effects off the wearer faster, as milk does. On a grip,
 * {@code blend_wielder} seeps every effect out of the holder and {@code sift_wielder} only the harmful ones. Nothing wears.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class BlendKinds {

    /** Share of an effect's remaining time a level of blend moves across, and the most; and the share a worn blend rubs on. [OPEN] until played */
    private static final float PASS_PER_LEVEL = 0.25f, PASS_MOST = 0.75f, RUB_PER_LEVEL = 0.2f;
    /** Ticks a level of a sift lining, or of a sift or blend grip, takes off an effect each second. [OPEN] until played */
    private static final int WEAR_OFF_PER_LEVEL = 20;

    private BlendKinds() {
    }

    private static MobEffectInstance longest(LivingEntity from) {
        return from.getActiveEffects().stream().filter(e -> !e.isInfiniteDuration()).max(Comparator.comparingInt(MobEffectInstance::getDuration)).orElse(null);
    }

    public static void register() {
        onStrike("blend", (event, a) -> {
            if (event.getSource().getEntity() instanceof LivingEntity wielder)
                pass(wielder, event.getEntity(), a.level());
        });
        onStrike("sift", (event, a) -> strip(event.getEntity(), a.level()));
        AttunementKinds.onStruck("sift_attacker", (attacker, a) -> strip(attacker, a.level()));
    }

    /** Moves a share of {@code from}'s longest effect across to {@code to}. */
    private static void pass(LivingEntity from, LivingEntity to, int level) {
        MobEffectInstance mine = longest(from);
        if (mine == null)
            return;
        int moved = Math.max(1, Math.round(mine.getDuration() * Math.min(PASS_MOST, level * PASS_PER_LEVEL)));
        to.addEffect(lasting(mine, moved));
        shorten(from, mine, moved);
    }

    private static void strip(LivingEntity target, int level) {
        for (int i = 0; i < level; i++) {
            MobEffectInstance one = longest(target);
            if (one == null)
                break;
            target.removeEffect(one.getEffect());
        }
    }

    private static MobEffectInstance lasting(MobEffectInstance e, int ticks) {
        return new MobEffectInstance(e.getEffect(), ticks, e.getAmplifier(), e.isAmbient(), e.isVisible(), e.showIcon());
    }

    private static void shorten(LivingEntity who, MobEffectInstance e, int by) {
        // Swapped in place: taking an effect off and adding it again would start it anew, and refill Absorption's hearts.
        if (e.getDuration() > by)
            who.forceAddEffect(lasting(e, e.getDuration() - by), null);
        else
            who.removeEffect(e.getEffect());
    }

    /** A blow taken: a blend plate passes one of the wearer's effects to the striker, a blend lining takes a share of each of the striker's onto the wearer. */
    public static void onRub(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || event.getEntity().level().isClientSide)
            return;
        LivingEntity wearer = event.getEntity();
        int out = wearer.getActiveEffects().isEmpty() || event.getSource().getDirectEntity() != attacker || io.github.soundgoodizerfan.feedback.combat.DamageResolver.bullet() ? 0 : worn(wearer, "blend_attacker");
        if (out > 0)
            pass(wearer, attacker, out);
        int level = attacker.getActiveEffects().isEmpty() ? 0 : worn(wearer, "worn_blend");
        if (level <= 0)
            return;
        float share = Math.min(PASS_MOST, level * RUB_PER_LEVEL);
        for (MobEffectInstance e : new ArrayList<>(attacker.getActiveEffects()))
            if (!e.isInfiniteDuration())
                wearer.addEffect(lasting(e, Math.max(1, Math.round(e.getDuration() * share))));
    }

    /** A sift lining or grip wears harmful effects off faster, a blend grip every effect. */
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        var player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % 20 != 0 || player.getActiveEffects().isEmpty())
            return;
        int all = held(player, "blend_wielder"), harmful = all + worn(player, "worn_sift") + held(player, "sift_wielder");
        if (harmful <= 0)
            return;
        for (MobEffectInstance e : List.copyOf(player.getActiveEffects())) {
            int level = e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL ? harmful : all;
            // An ambient effect is refreshed by whatever stands near or is worn: there is nothing to seep out.
            if (level > 0 && !e.isInfiniteDuration() && !e.isAmbient())
                shorten(player, e, level * WEAR_OFF_PER_LEVEL);
        }
    }

    private static int held(LivingEntity who, String kind) {
        return TideKinds.level(who.getMainHandItem(), kind, who) + TideKinds.level(who.getOffhandItem(), kind, who);
    }
}
