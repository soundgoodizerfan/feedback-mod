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

    /** Damage a level of a keen plate deals whoever strikes it by hand, and the health a level of a keen grip costs its holder a blow or a block. [OPEN] until played. */
    private static final float PLATE_CUT_PER_LEVEL = 0.5f, GRIP_CUT_PER_LEVEL = 0.5f;
    /** Share of a blow, and of a shot's strain on the hand, a level of a padded grip soaks up, and the most of each. [OPEN] until played. */
    private static final float GRIP_PAD_BLOW = 0.05f, GRIP_PAD_BLOW_CAP = 0.25f, GRIP_PAD_KICK = 0.1f, GRIP_PAD_KICK_CAP = 0.5f;

    /** Share of its blow a machine head gains per level of {@code extra_damage} on it: a head that cuts deeper lands more work per stroke. Placeholder. */
    private static final float HEAD_BLOW_PER_LEVEL = 0.25f;
    /** Share of its blow a machine head loses per level of {@code pad}, and the least a padded head still lands. Placeholder. */
    private static final float HEAD_PAD_PER_LEVEL = 0.2f, HEAD_PAD_FLOOR = 0.3f;

    private EdgeKinds() {
    }

    /** The blow multiplier a machine head's {@code extra_damage} and {@code pad} levels give, 1 for none. */
    public static float headBlow(java.util.Map<String, Integer> levels) {
        int n = levels.getOrDefault("extra_damage", 0), soft = levels.getOrDefault("pad", 0);
        // A padded head spreads its force: a gentler stroke, never less than a share of the head's blow.
        return Math.max(HEAD_PAD_FLOOR, (1f + n * HEAD_BLOW_PER_LEVEL) * (1f - soft * HEAD_PAD_PER_LEVEL));
    }

    public static void register() {
        onStrike("extra_damage", (event, a) -> {
            float extra = a.level() * ModularTuning.PERK_DAMAGE_PER_LEVEL, total = event.getAmount() + extra;
            event.setAmount(total);
            // Hedged, armour takes nothing off the edge's own share of the blow.
            if (a.sure())
                event.addReductionModifier(net.neoforged.neoforge.common.damagesource.DamageContainer.Reduction.ARMOR, (blow, taken) -> taken * (1f - extra / total));
        });
        onStrike("cut_wielder", (event, a) -> {
            if (event.getSource().getEntity() instanceof LivingEntity wielder)
                cutHand(wielder, a.level());
        });
        onStrike("pad_wielder", (event, a) ->
                event.setAmount(event.getAmount() * (1f - Math.min(GRIP_PAD_BLOW_CAP, a.level() * GRIP_PAD_BLOW))));
        // Edge- spreads the force over more of the target: less damage, and a stagger that lets you take it alive.
        onStrike("pad", (event, a) -> {
            event.setAmount(event.getAmount() * (1f - Math.min(PAD_CUT_CAP, a.level() * PAD_CUT_PER_LEVEL)));
            int ticks = a.level() * PAD_STAGGER_TICKS_PER_LEVEL;
            event.getEntity().addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 1));
            event.getEntity().addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks));
        });
    }

    /** A keen grip bites the hand that works it, never the last of its health. */
    private static void cutHand(LivingEntity holder, int level) {
        if (holder.getHealth() > 1f && !(holder instanceof net.minecraft.world.entity.player.Player p && p.getAbilities().invulnerable))
            holder.setHealth(Math.max(1f, holder.getHealth() - level * GRIP_CUT_PER_LEVEL));
    }

    /** Breaking a block with a keen grip in hand; last, so a break something else forbids costs nothing. */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void onBreak(net.neoforged.neoforge.event.level.BlockEvent.BreakEvent event) {
        int level = event.getLevel().isClientSide() ? 0 : TideKinds.level(event.getPlayer().getMainHandItem(), "cut_wielder", event.getPlayer());
        if (level > 0)
            cutHand(event.getPlayer(), level);
    }

    /** The share of a shot's strain that reaches the hand through a gun's padded grips. */
    public static float gripKick(ItemStack gun, LivingEntity shooter) {
        return 1f - Math.min(GRIP_PAD_KICK_CAP, TideKinds.level(gun, "pad_wielder", shooter) * GRIP_PAD_KICK);
    }

    /** Hardness against hardness: harder plate turns more of an arrow aside. A hand or blade that strikes the keen plate is cut by it. */
    public static void onDeflect(LivingIncomingDamageEvent event) {
        if (!event.getSource().is(DamageTypeTags.IS_PROJECTILE)) {
            // The cut has no attacker of its own (a cactus prick), so two keen suits do not cut each other without end.
            if (!event.getEntity().level().isClientSide && event.getSource().isDirect() && !io.github.soundgoodizerfan.feedback.combat.DamageResolver.bullet() && event.getSource().getEntity() instanceof LivingEntity striker) {
                int keen = TideKinds.worn(event.getEntity(), "deflect");
                if (keen > 0)
                    striker.hurt(striker.damageSources().cactus(), keen * PLATE_CUT_PER_LEVEL);
            }
            return;
        }
        float share = 0f;
        for (ItemStack worn : GearKinds.worn(event.getEntity()))
            for (MaterialPerks.Attunement a : MaterialPerks.attunements(worn, event.getEntity()))
                if (a.kind().equals("deflect"))
                    share += a.level() * a.material().hardness().value() * DEFLECT_PER_HARDNESS;
        if (share > 0f)
            event.setAmount(event.getAmount() * (1f - Math.min(DEFLECT_CAP, share)));
    }

    /**
     * Soft against hard, the flip: a catching plate lets the projectile bury in it. The wearer takes less of it, the plate wears for it, and
     * the arrow is pulled out and handed to the wearer (a creature that cannot take it drops it).
     */
    public static void onCatch(LivingIncomingDamageEvent event) {
        if (!event.getSource().is(DamageTypeTags.IS_PROJECTILE) || event.getEntity().level().isClientSide)
            return;
        LivingEntity wearer = event.getEntity();
        int total = 0;
        java.util.Map<ItemStack, Integer> catching = new java.util.LinkedHashMap<>();
        for (ItemStack worn : GearKinds.worn(wearer)) {
            int n = TideKinds.level(worn, "catch", wearer);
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
