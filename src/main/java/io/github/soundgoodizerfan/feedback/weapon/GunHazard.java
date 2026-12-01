// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon;

import io.github.soundgoodizerfan.feedback.registry.FWeapons;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * What a round that asks too much does ({@code docs/specs/feedback_guns_spec.md} section 3.2, first cut:
 * damage and a spent gun, never a removed one).
 *
 * <p>It is read entirely off the spec sheet. The ratio is the round's peak pressure over the
 * chamber's rating (and over its own case's: whichever it exceeds more), so a player who looked
 * at the tooltip was never surprised, and it is about the design, not uptime -- a sound gun is
 * never touched by it however often it is fired. Past the rating the gun takes damage in
 * proportion; past a further onset the shooter does, up to a cap that hurts and does not kill an
 * unhurt player. Spent is a state the tooltip names and the trigger honours, not an item that
 * disappears. Nothing here is a chance: the only randomness is the noise floor on the size.
 */
public final class GunHazard {

    private GunHazard() {
    }

    /** What one shot cost: the ratio it was over, damage to the gun, hp to the shooter. */
    public record Outcome(float ratio, float gunDamage, float shooterHp) {
        public boolean any() {
            return gunDamage > 0 || shooterHp > 0;
        }
    }

    /**
     * @param noise a factor near 1 (the floor); callers pass 1 to read the band exactly.
     * @param caseRating the round's own case rating, or {@link Float#MAX_VALUE} if unknown.
     */
    public static Outcome assess(float peak, float chamberRating, float caseRating, float noise) {
        float gunRatio = peak / chamberRating;
        float hazard = Math.max(gunRatio, peak / caseRating);
        float gunDamage = gunRatio > 1 ? (gunRatio - 1) * GunTuning.GUN_OVERPRESSURE_DAMAGE_PER_RATIO * noise : 0;
        float hp = hazard > GunTuning.GUN_HAZARD_SHOOTER_ONSET
                ? Math.min(GunTuning.GUN_HAZARD_SHOOTER_MAX_HP,
                        (hazard - GunTuning.GUN_HAZARD_SHOOTER_ONSET) * GunTuning.GUN_HAZARD_SHOOTER_HP_PER_RATIO * noise)
                : 0;
        return new Outcome(hazard, gunDamage, hp);
    }

    /** hp a cooked-off round does to the one holding the gun: per nominal charge, capped, with the noise floor. */
    public static float cookOffHp(int charge, float noise) {
        return Math.min(GunTuning.GUN_COOKOFF_HP_MAX, GunTuning.GUN_COOKOFF_HP * charge / GunTuning.GUN_CHARGE_NOMINAL * noise);
    }

    public static float damage(ItemStack gun) {
        return gun.getOrDefault(FWeapons.GUN_DAMAGE.get(), 0f);
    }

    /** Whether a round is lodged in the bore. */
    public static boolean lodged(ItemStack gun) {
        return gun.getOrDefault(FWeapons.GUN_LODGED.get(), false);
    }

    /** Whether a round that makes {@code peak} in a chamber rated {@code rating} is too weak to leave the muzzle. */
    public static boolean squib(float peak, float rating) {
        return peak < rating * GunTuning.GUN_SQUIB_SHARE;
    }

    /** The round sticks in the bore: a dull thud, a wisp of smoke, and the gun says so; the next shot is the hazard. */
    public static void lodge(ServerLevel level, net.minecraft.world.entity.LivingEntity shooter, ItemStack gun) {
        gun.set(FWeapons.GUN_LODGED.get(), true);
        level.playSound(null, shooter.getX(), shooter.getEyeY(), shooter.getZ(), SoundEvents.WOOD_HIT, SoundSource.PLAYERS, 0.8f, 0.6f);
        level.sendParticles(ParticleTypes.SMOKE, shooter.getX(), shooter.getEyeY(), shooter.getZ(), 4, 0.1, 0.1, 0.1, 0.01);
        if (shooter instanceof Player player)
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("gun.feedback.lodged"), true);
    }

    // Overpressure damage is the barrel's: it leaves a gun on the barrel taken off and comes back with it (a modular type's wearing
    // role is a gun's barrel). Only a barrel that never took any clears it.

    /** Puts {@code gun}'s damage on the parts given back for {@code role}, if that role is its barrel. */
    public static void leaveWith(ItemStack gun, String role, io.github.soundgoodizerfan.feedback.modular.type.ModularType type,
                                 Iterable<ItemStack> parts) {
        if (type.family() != io.github.soundgoodizerfan.feedback.modular.type.ModularType.Family.GUN || !role.equals(type.wearRole())
                || damage(gun) <= 0f)
            return;
        for (ItemStack part : parts)
            part.set(FWeapons.GUN_DAMAGE.get(), damage(gun));
    }

    /** Gives {@code gun} the damage of the barrel now going into it: that barrel's, or none. */
    public static void takeFrom(ItemStack gun, ItemStack barrel) {
        float damage = damage(barrel);
        if (damage > 0f)
            gun.set(FWeapons.GUN_DAMAGE.get(), damage);
        else
            gun.remove(FWeapons.GUN_DAMAGE.get());
    }

    public static boolean isSpent(ItemStack gun) {
        return damage(gun) >= 1f;
    }

    /** Book {@code outcome}: the gun's damage, and the blast the shooter and the room feel. */
    public static void apply(ServerLevel level, net.minecraft.world.entity.LivingEntity shooter, ItemStack gun, Outcome outcome) {
        if (!outcome.any())
            return;
        if (outcome.gunDamage() > 0)
            gun.set(FWeapons.GUN_DAMAGE.get(), damage(gun) + outcome.gunDamage());
        if (outcome.gunDamage() > 0)
            io.github.soundgoodizerfan.feedback.core.EventTrigger.fire(shooter instanceof net.minecraft.world.entity.player.Player pl ? pl : null, "combat/overrun");
        float loudness = Mth.clamp(outcome.ratio() / 4f, 0.3f, 1.5f);
        level.playSound(null, shooter.getX(), shooter.getEyeY(), shooter.getZ(),
                io.github.soundgoodizerfan.feedback.registry.FSounds.GUN_BURST.get(), SoundSource.PLAYERS, loudness, 0.9f + level.random.nextFloat() * 0.2f);
        level.sendParticles(ParticleTypes.EXPLOSION, shooter.getX(), shooter.getEyeY(), shooter.getZ(),
                1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.SMOKE, shooter.getX(), shooter.getEyeY(), shooter.getZ(),
                8, 0.2, 0.2, 0.2, 0.02);
        if (outcome.shooterHp() > 0)
            shooter.hurt(level.damageSources().explosion(null, null), outcome.shooterHp());
    }
}
