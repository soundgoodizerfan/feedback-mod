// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.combat;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;

/**
 * What the bow, crossbow and shield classes hand to a trait (spec 5.4, ranged and defensive gear),
 * and the events those traits listen to. Four numbers are read from any ranged trait's params
 * whatever its class, so a handling archetype is data: {@code draw_mult} (draw or load time),
 * {@code velocity_mult}, {@code spread_mult} (the shot's inaccuracy) and {@code quiet}.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class RangedDispatch {

    private RangedDispatch() {
    }

    /** True for the length of a hushed bow's release, on the server thread only. */
    private static boolean hush;

    /** Degrees between the arrows of a split shot (vanilla Multishot's). */
    private static final float SPLIT_DEGREES = 10f;
    /** How far to the side the arrow being loosed goes, on the server thread only; 0 outside {@link #split}. */
    private static float splitAngle;

    public static float splitAngle() {
        return splitAngle;
    }

    /**
     * Looses {@code ammo} through {@code shoot}, and with a splitting string ({@code split_shot}) two more of it for every two levels, fanned out
     * to either side. The extra ones are never picked up, and each costs the weapon a use, as vanilla's do.
     */
    public static void split(ItemStack weapon, LivingEntity shooter, java.util.List<ItemStack> ammo, java.util.function.Consumer<java.util.List<ItemStack>> shoot) {
        // Rounded up: with its material's help a single level acts as two, and it is one pair of arrows still, as Multishot's is.
        int sides = (io.github.soundgoodizerfan.feedback.modular.attunement.TideKinds.level(weapon, "split_shot", shooter) + 1) / 2;
        if (ModularTraits.has(weapon, "volley"))
            sides = Math.max(1, sides);
        int pairs = sides;
        java.util.List<ItemStack> extra = sides == 0 ? java.util.List.of() : ammo.stream().filter(a -> !a.isEmpty()).map(a -> {
            ItemStack copy = a.copy();
            copy.set(net.minecraft.core.component.DataComponents.INTANGIBLE_PROJECTILE, net.minecraft.util.Unit.INSTANCE);
            return copy;
        }).toList();
        shoot.accept(ammo);
        try {
            for (int i = 1; i <= pairs; i++)
                for (int side = -1; side <= 1 && !extra.isEmpty() && !weapon.isEmpty(); side += 2) {
                    splitAngle = side * i * SPLIT_DEGREES;
                    shoot.accept(extra);
                }
        } finally {
            splitAngle = 0f;
        }
    }

    /** The product of {@code name} over the traits the weapon has (its archetype and its addons); {@code fallback} when none names it. */
    private static float param(ItemStack weapon, String name, float fallback) {
        return param(ModularTraits.actives(weapon), name, fallback);
    }

    private static float param(java.util.List<ModularTraits.Active> actives, String name, float fallback) {
        float product = 1f;
        boolean any = false;
        for (ModularTraits.Active a : actives)
            if (a.params().values().containsKey(name)) {
                product *= a.params().get(name, 1f);
                any = true;
            }
        return any ? product : fallback;
    }

    /**
     * What a ranged build does at full draw once its traits have their say: draw time in ticks, the launch speed as a multiple of the
     * draw's own, the damage multiple, the inaccuracy multiple, mobs pierced and the share of walking speed lost while drawn. The same
     * reads as {@link #drawScale}, {@link #launch}, {@link #spread} and the traits' {@code onArrow}, over any list of traits, so a
     * drawing and a stack agree.
     */
    public record Shot(float drawTicks, float speed, float damage, float spread, int pierce, float slow) {
    }

    public static Shot shot(java.util.List<ModularTraits.Active> actives, ModularFigures f) {
        float damage = 1f, slow = 0f;
        int pierce = 0;
        for (ModularTraits.Active a : actives) {
            damage *= a.trait().shotDamage(a.params(), true);
            pierce = Math.max(pierce, a.trait().shotPierce(a.params(), true));
            if (slow <= 0f && a.trait() instanceof io.github.soundgoodizerfan.feedback.modular.trait.Handling)
                slow = io.github.soundgoodizerfan.feedback.modular.trait.Handling.slow(a.params());
        }
        float baked = f.get(ModularFigures.Fig.DRAW) <= 0 ? io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.DRAW_REFERENCE_TICKS
                : f.get(ModularFigures.Fig.DRAW);
        float velocity = f.get(ModularFigures.Fig.VELOCITY) <= 0 ? 1f : f.get(ModularFigures.Fig.VELOCITY);
        return new Shot(baked * param(actives, "draw_mult", 1f), velocity * param(actives, "velocity_mult", 1f), damage,
                param(actives, "spread_mult", 1f), pierce, slow);
    }

    /** The multiple of the baked draw (or load) time this weapon's archetype takes. */
    public static float drawScale(ItemStack weapon) {
        return param(weapon, "draw_mult", 1f);
    }

    /** {@code velocity}, as this weapon's archetype changes it. */
    public static float launch(ItemStack weapon, float velocity) {
        return velocity * param(weapon, "velocity_mult", 1f);
    }

    /** {@code inaccuracy}, as this weapon's archetype changes it. */
    public static float spread(ItemStack weapon, float inaccuracy) {
        return inaccuracy * param(weapon, "spread_mult", 1f);
    }

    /** Runs {@code release} with the arrow-shoot sound off if this weapon's archetype is quiet. */
    public static void release(ItemStack weapon, Runnable release) {
        hush = param(weapon, "quiet", 0f) > 0;
        try {
            release.run();
        } finally {
            hush = false;
        }
    }

    /**
     * Lets {@code arrow} pass through at least {@code level} mobs. {@code setPierceLevel} is private
     * and there is no access transformer here, so the arrow is written out and read back with the
     * field changed, which is what loading a saved arrow does anyway.
     */
    public static void pierce(AbstractArrow arrow, float level) {
        if (level <= arrow.getPierceLevel())
            return;
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        arrow.addAdditionalSaveData(tag);
        tag.putByte("PierceLevel", (byte) level);
        arrow.readAdditionalSaveData(tag);
    }

    /** The projectile a weapon made, with its archetype's say in it; the projectile itself. */
    public static AbstractArrow arrow(AbstractArrow arrow, ItemStack weapon) {
        ModularTraits.actives(weapon).forEach(a -> a.trait().onArrow(arrow, weapon, a.params()));
        return arrow;
    }

    /** A crossbow was loaded: a trait may load more. */
    public static void loaded(ServerPlayer player, ItemStack weapon) {
        ModularTraits.actives(weapon).forEach(a -> a.trait().onLoaded(player, weapon, a.params()));
    }

    /** What a shield's face can take of one blow now, before any archetype's multiple: the baked figure, softened by its heat. */
    public static float capacity(LivingEntity holder, ItemStack shield) {
        ModularFigures f = ModularStacks.figures(shield);
        return f == null ? Float.MAX_VALUE : f.get(ModularFigures.Fig.CAPACITY) * ShieldHeat.hold(holder.level(), shield);
    }

    public static void onArrowHit(LivingIncomingDamageEvent event) {
        if (event.getSource().getDirectEntity() instanceof AbstractArrow arrow && !arrow.level().isClientSide) {
            ItemStack weapon = arrow.getWeaponItem();
            if (weapon != null)
                ModularTraits.actives(weapon).forEach(a -> a.trait().onArrowHit(event, arrow, weapon, a.params()));
        }
    }

    /** After the shield's own capacity (normal priority, {@code ModularEvents}) so an archetype's figure stands. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onShield(LivingShieldBlockEvent event) {
        LivingEntity blocker = event.getEntity();
        if (blocker.level().isClientSide)
            return;
        ItemStack shield = blocker.getUseItem();
        ModularTraits.actives(shield).forEach(a -> a.trait().onShieldBlock(event, blocker, shield, a.params()));
    }

    @SubscribeEvent
    public static void onSound(PlayLevelSoundEvent event) {
        if (hush && !event.getLevel().isClientSide && event.getSound().value() == SoundEvents.ARROW_SHOOT)
            event.setCanceled(true);
    }
}
