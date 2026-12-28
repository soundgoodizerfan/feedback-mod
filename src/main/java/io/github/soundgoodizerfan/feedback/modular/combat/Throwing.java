// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.combat;

import io.github.soundgoodizerfan.feedback.modular.attunement.RecallKinds;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTrait.Params;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.bake.SpringPart;
import io.github.soundgoodizerfan.feedback.modular.bake.SpringSet;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTrait;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;

/**
 * Turns a held, released modular weapon into a {@link ThrownWeapon}: the one place a throw's
 * figures are worked out, so the hatchet's trait and a trident's release say the same thing.
 *
 * <p>Nothing here is a per-weapon table. How fast it leaves is one arm's throw over the baked mass
 * (a heavy weapon is slower), how hard it hits is the baked damage scaled by how long the wind-up was
 * held and by how well the build is balanced for flight, and how quickly it comes back is lighter-is-quicker. What a variant chooses, in its own
 * {@code params}, is only what it is: {@code tumble} (end over end, rather than point first),
 * {@code return} (a loyalty-style return rate), and {@code rope}, {@code pull} and
 * {@code water_mult} (a line and a reel).
 */
public final class Throwing {

    private Throwing() {
    }

    /** Blocks per tick a weapon of {@code mass} Mu leaves the hand at full effort: one arm's throw over its mass, clamped. */
    public static float launchSpeed(float mass) {
        return Mth.clamp(ModularTuning.THROW_SPEED_K / (float) Math.sqrt(Math.max(0.1f, mass)), ModularTuning.THROW_SPEED_MIN, ModularTuning.THROW_SPEED_MAX);
    }

    /** Speed (blocks per tick) left after {@code blocks} of flight through air, which takes {@link ModularTuning#THROW_AIR_DRAG} of it every tick. */
    public static float speedAfter(float launch, float blocks) {
        float v = launch, flown = 0f;
        for (int tick = 0; tick < 400 && flown < blocks && v > 0.01f; tick++) {
            flown += v;
            v *= 1f - ModularTuning.THROW_AIR_DRAG;
        }
        return v;
    }

    /** What a throw arrives with, as a share of the reference blow: energy goes as speed squared, over the speed of a reference weapon thrown at full effort. */
    public static float speedShare(float speed) {
        float ref = ModularTuning.THROW_SPEED_K;
        return Mth.clamp(speed * speed / (ref * ref), ModularTuning.THROW_SHARE_MIN, ModularTuning.THROW_SHARE_MAX);
    }

    /** The share of its blow a build of {@code balance} keeps in flight: whole up to {@link ModularTuning#THROW_BALANCE}, less the more of it is in the head. */
    public static float steadiness(float balance) {
        return Mth.clampedLerp(1f, ModularTuning.THROW_HEAD_HEAVY_SHARE, (balance - ModularTuning.THROW_BALANCE) / (1f - ModularTuning.THROW_BALANCE));
    }

    /**
     * Throws {@code weapon} from {@code player} if the wind-up was long enough.
     *
     * @param held ticks use was held
     * @return whether it was thrown
     */
    public static boolean release(ItemStack weapon, Level level, Player player, int held, Params params,
                                  int defaultWear) {
        // A spring on the weapon lets it go quickly, and adds to the throw below.
        SpringPart spring = SpringPart.of(weapon).orElse(null);
        if (spring != null) {
            java.util.Map<String, Float> merged = new java.util.HashMap<>(params.values());
            merged.put("min_charge_ticks", ModularTuning.SPRING_MIN_CHARGE_TICKS);
            merged.put("full_charge_ticks", ModularTuning.SPRING_FULL_CHARGE_TICKS);
            params = new Params(merged);
        }
        if (level.isClientSide || held < params.get("min_charge_ticks", 10))
            return false;
        ModularFigures figures = ModularStacks.figures(weapon);
        if (figures == null || ModularStacks.broken(weapon))
            return false;
        if (io.github.soundgoodizerfan.feedback.modular.attunement.TideKinds.dash(weapon, player, figures.get(Fig.DAMAGE)))
            return true;
        float effort = effort(held, params);
        float mass = Math.max(0.1f, figures.get(Fig.MASS));
        float speed = launchSpeed(mass) * effort;

        // A spring-launched head: the spring adds to the throw, a set takes some of that back, and a heavy head at that speed overloads it.
        if (spring != null) {
            float springMult = spring.throwMult();
            float set = SpringSet.set(weapon);
            speed *= 1f + (springMult - 1f) * (1f - set);
            float toughness = figures.get(Fig.EDGE_TOUGHNESS);
            float rating = spring.param("throw_rating", 6f) * Mth.clamp(toughness / 20f, 0.25f, 2f);
            if (rating > 0f)
                SpringSet.overload(weapon, mass * springMult * springMult / rating, player);
        }

        // A lanyard on the weapon is a line to the hand: it costs throw speed, reels what it hits and pulls the weapon weakly back.
        ModularTraits.Active lanyard = ModularTraits.addons(weapon).stream().filter(a -> a.id().equals("lanyard")).findFirst().orElse(null);
        if (lanyard != null)
            speed *= lanyard.params().get("speed_mult", 0.9f);
        float returns = Math.max(params.get("return", 0f), lanyard == null ? 0f : lanyard.params().get("return", 0.1f));
        if (level instanceof ServerLevel server)
            returns = Math.max(returns, EnchantmentHelper.getTridentReturnToOwnerAcceleration(server, weapon, player));
        returns = Math.max(returns, RecallKinds.returns(weapon, player));
        returns *= Mth.clamp(1f / (float) Math.sqrt(mass), ModularTuning.RETURN_MASS_MIN, ModularTuning.RETURN_MASS_MAX);

        // A face made to be thrown, or a spring behind the head, makes up for a poor balance.
        float steady = spring != null || ModularTraits.find(weapon, io.github.soundgoodizerfan.feedback.modular.trait.Throw.class).isPresent()
                ? 1f : steadiness(figures.get(Fig.BALANCE));
        io.github.soundgoodizerfan.feedback.Feedback.LOGGER.debug("[throw] {} held {} effort {} mass {} speed {} balance {} steady {}",
                player.getScoreboardName(), held, effort, mass, speed, figures.get(Fig.BALANCE), steady);
        ThrownWeapon.Flight flight = new ThrownWeapon.Flight(figures.get(Fig.DAMAGE) * effort * steady,
                returns,
                Math.max(params.get("rope", 0f), lanyard == null ? 0f : lanyard.params().get("rope", 10f)),
                Math.max(params.get("pull", 0f), lanyard == null ? 0f : lanyard.params().get("pull", 0.3f)),
                params.get("water_mult", 1f), params.get("tumble", 0f) > 0f,
                io.github.soundgoodizerfan.feedback.modular.combat.BladeCharge.barb(weapon));

        weapon.hurtAndBreak(ModularStacks.cap(weapon, (int) params.get("wear", defaultWear)), player,
                LivingEntity.getSlotForHand(player.getUsedItemHand()));
        ItemStack thrown = weapon.copy();
        thrown.setCount(1);
        ThrownWeapon entity = new ThrownWeapon(level, player, thrown, flight);
        entity.shootFromRotation(player, player.getXRot(), player.getYRot(), 0f, speed, 1.0f);
        if (player.hasInfiniteMaterials())
            entity.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
        level.addFreshEntity(entity);
        level.playSound(null, entity, SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
        player.awardStat(Stats.ITEM_USED.get(weapon.getItem()));
        if (!player.hasInfiniteMaterials())
            weapon.shrink(1);
        // a stack with more to throw stays in hand; in creative the one thrown is never used up, and the swap still comes
        if (player instanceof net.minecraft.server.level.ServerPlayer p && player.getUsedItemHand() == net.minecraft.world.InteractionHand.MAIN_HAND
                && (weapon.isEmpty() || player.hasInfiniteMaterials()))
            io.github.soundgoodizerfan.feedback.combat.hit.MeleeStances.thrown(p);
        return true;
    }

    /** How hard the throw was: the floor at the first tick it is allowed, 1 at a full wind-up. */
    static float effort(int held, Params params) {
        float full = Math.max(1f, params.get("full_charge_ticks", ModularTuning.THROW_FULL_CHARGE_TICKS));
        return Mth.lerp(Mth.clamp(held / full, 0f, 1f), ModularTuning.THROW_EFFORT_FLOOR, 1f);
    }
}
