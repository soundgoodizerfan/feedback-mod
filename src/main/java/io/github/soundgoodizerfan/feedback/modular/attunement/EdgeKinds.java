// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.modular.bench.Edge;
import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementKinds.onStrike;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The runtime kinds of the Edge effect. Registers its handlers with
 * {@link AttunementKinds} for the three shared moments, and subscribes to any other event itself, reading a part's
 * attunements through {@link MaterialPerks#attunements}.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class EdgeKinds {

    /** Share of a projectile's damage one level of a part turns aside, per St of the part's hardness. [OPEN] until played. */
    private static final float DEFLECT_PER_HARDNESS = 0.01f;
    /** Most of a projectile the whole worn set can turn aside. [OPEN] until played. */
    private static final float DEFLECT_CAP = 0.7f;

    /** Catch, the flip of deflect: share of a projectile one level of a part takes the sting from, the most the set can, and the wear it costs the part per point caught. [OPEN] until played. */
    private static final float CATCH_PER_LEVEL = 0.15f, CATCH_CAP = 0.6f, CATCH_WEAR_PER_POINT = 0.5f;

    /** Share of a blow one level of pad turns into stagger instead of damage, and the most that can be. [OPEN] until played. */
    private static final float PAD_CUT_PER_LEVEL = 0.25f, PAD_CUT_CAP = 0.75f;
    /** Ticks of slowness and weakness a padded blow leaves, per level. [OPEN] until played. */
    private static final int PAD_STAGGER_TICKS_PER_LEVEL = 40;

    /** Share of its blow a machine head gains per level of {@code extra_damage} on it: a head that cuts deeper lands more work per stroke. Placeholder. */
    private static final float HEAD_BLOW_PER_LEVEL = 0.25f;
    /** Share of its blow a machine head loses per level of {@code pad}, and the least a padded head still lands. Placeholder. */
    private static final float HEAD_PAD_PER_LEVEL = 0.2f, HEAD_PAD_FLOOR = 0.3f;

    private EdgeKinds() {
    }

    /** The blow multiplier a machine head's {@code extra_damage} levels give, 1 for none. */
    public static float headBlow(ItemStack head) {
        int n = 0, soft = 0;
        for (MaterialPerks.Attunement a : MaterialPerks.attunements(head))
            if (a.kind().equals("extra_damage"))
                n += a.level();
            else if (a.kind().equals("pad"))
                soft += a.level();
        // A padded head spreads its force: a gentler stroke, never less than a share of the head's blow.
        return Math.max(HEAD_PAD_FLOOR, (1f + n * HEAD_BLOW_PER_LEVEL) * (1f - soft * HEAD_PAD_PER_LEVEL));
    }

    public static void register() {
        onStrike("extra_damage", (event, a) ->
                event.setAmount(event.getAmount() + a.level() * ModularTuning.PERK_DAMAGE_PER_LEVEL));
        // Edge- spreads the force over more of the target: less damage, and a stagger that lets you take it alive.
        onStrike("pad", (event, a) -> {
            event.setAmount(event.getAmount() * (1f - Math.min(PAD_CUT_CAP, a.level() * PAD_CUT_PER_LEVEL)));
            int ticks = a.level() * PAD_STAGGER_TICKS_PER_LEVEL;
            event.getEntity().addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 1));
            event.getEntity().addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks));
        });
    }

    /** Hardness against hardness: harder plate turns more of an arrow aside. */
    @SubscribeEvent
    public static void onDeflect(LivingIncomingDamageEvent event) {
        if (!event.getSource().is(DamageTypeTags.IS_PROJECTILE))
            return;
        float share = 0f;
        for (ItemStack worn : GearKinds.worn(event.getEntity()))
            for (MaterialPerks.Attunement a : MaterialPerks.attunements(worn))
                if (a.kind().equals("deflect"))
                    share += a.level() * a.material().hardness().value() * DEFLECT_PER_HARDNESS;
        if (share > 0f)
            event.setAmount(event.getAmount() * (1f - Math.min(DEFLECT_CAP, share)));
    }

    /**
     * Soft against hard, the flip: a catching plate lets the projectile bury in it. The wearer takes less of it, the plate wears for it, and
     * the arrow is pulled out and handed to the wearer (a creature that cannot take it drops it).
     */
    @SubscribeEvent
    public static void onCatch(LivingIncomingDamageEvent event) {
        if (!event.getSource().is(DamageTypeTags.IS_PROJECTILE) || event.getEntity().level().isClientSide)
            return;
        LivingEntity wearer = event.getEntity();
        int total = 0;
        java.util.Map<ItemStack, Integer> catching = new java.util.LinkedHashMap<>();
        for (ItemStack worn : GearKinds.worn(wearer)) {
            int n = TideKinds.level(worn, "catch");
            if (n > 0) {
                catching.put(worn, n);
                total += n;
            }
        }
        if (total == 0)
            return;
        float share = Math.min(CATCH_CAP, total * CATCH_PER_LEVEL);
        float caught = event.getAmount() * share;
        event.setAmount(event.getAmount() - caught);
        for (var e : catching.entrySet()) {
            ItemStack piece = e.getKey();
            int wear = Math.max(1, Math.round(caught * CATCH_WEAR_PER_POINT * e.getValue() / total));
            piece.setDamageValue(Math.max(piece.getDamageValue(), Math.min(piece.getMaxDamage() - 1, piece.getDamageValue() + wear)));
        }
        if (event.getSource().getDirectEntity() instanceof net.minecraft.world.entity.projectile.AbstractArrow arrow
                && arrow.pickup == net.minecraft.world.entity.projectile.AbstractArrow.Pickup.ALLOWED) {
            ItemStack back = arrow.getPickupItemStackOrigin().copy();
            if (!back.isEmpty() && !(wearer instanceof net.minecraft.world.entity.player.Player p && p.getInventory().add(back)))
                wearer.spawnAtLocation(back);
            arrow.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED;
        }
    }
}
