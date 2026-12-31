// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import java.util.List;

import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.compat.botania.BotaniaMana;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Two perks that carry the abilities of Botania's Terra Blade and Starcaller as properties any part of the right material can have. Both
 * are paid for in mana drawn from the wielder's mana items through Botania's mana handler ({@link BotaniaMana#spend}); without Botania, or
 * without the mana, they do nothing. Neither wears the weapon: the mana is the cost, and no use is a misuse.
 *
 * <p>Taken from Botania (Botania License; sword classes read at {@code 1.21.1-porting}, commit {@code 1c06e13}): the Terra Blade fires a
 * mana burst of 100 mana on a full-strength swing, ranging about 15 blocks and hurting the first creature it meets for 4 plus the
 * terrasteel tier's damage; the Starcaller drops a falling star every 12 ticks of swinging, a star hurting for 5 (10 one time in four). Here
 * the beam's damage is a share of the wielder's own attack damage and a star's is the same share, so the figure comes from the weapon's
 * parts. Rejected: the burst and star entities, the in-world particles, the night-time bonus star, any code.
 */
public final class BotaniaPerks {

    /** Mana a beam costs, blocks it reaches, the share of the wielder's attack damage it deals, and the ticks between beams. Invented from Botania's burst. */
    private static final int BEAM_MANA = 100, BEAM_COOLDOWN_TICKS = 10;
    private static final double BEAM_BLOCKS = 15.0;
    private static final float BEAM_SHARE = 0.7f;
    /** Mana a star costs, where it can be called (blocks from the struck block), its damage share of attack damage, a lucky star's multiple and chance, and ticks between stars (Botania's interval). */
    private static final int STAR_MANA = 20, STAR_COOLDOWN_TICKS = 12;
    private static final double STAR_BLOCKS = 6.0;
    private static final float STAR_SHARE = 0.5f, STAR_LUCKY_MULTIPLE = 2f, STAR_LUCKY_CHANCE = 0.25f;

    private BotaniaPerks() {
    }

    private static float attack(LivingEntity wielder) {
        return (float) wielder.getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    /** Beam: a full-strength swing sends the blow down the line of sight at the first other creature in reach. */
    public static final class Beam implements ModularTrait {
        private static final WielderState<Long> COOL = new WielderState<>();

        @Override
        public void onAttack(LivingIncomingDamageEvent event, LivingEntity attacker, ItemStack weapon, Params params) {
            fire(attacker, weapon, event.getEntity());
        }

        @Override
        public void onGroundHit(PlayerInteractEvent.LeftClickBlock event, Player player, ItemStack weapon, Params params) {
            fire(player, weapon, null);
        }

        private static void fire(LivingEntity wielder, ItemStack weapon, LivingEntity skip) {
            if (!(wielder instanceof Player player) || !(player.level() instanceof ServerLevel level) || player.getAttackStrengthScale(0f) < 1f
                    || PerkEffects.cooling(COOL, player))
                return;
            Vec3 from = player.getEyePosition(), dir = player.getLookAngle(), to = from.add(dir.scale(BEAM_BLOCKS));
            LivingEntity hit = null;
            double best = Double.MAX_VALUE;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1.0), e -> e != player && e != skip && e.isAlive())) {
                var clip = e.getBoundingBox().inflate(0.3).clip(from, to);
                if (clip.isPresent() && from.distanceToSqr(clip.get()) < best) {
                    best = from.distanceToSqr(clip.get());
                    hit = e;
                }
            }
            if (hit == null || !BotaniaMana.spend(player, weapon, BEAM_MANA))
                return;
            PerkEffects.start(COOL, player, BEAM_COOLDOWN_TICKS);
            hit.hurt(player.damageSources().playerAttack(player), attack(player) * BEAM_SHARE);
            Vec3 at = hit.position().add(0, hit.getBbHeight() * 0.5, 0);
            for (int i = 0; i <= 10; i++) {
                Vec3 p = from.lerp(at, i / 10.0);
                level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
    }

    /** Stars: a blow, or a swing at a block beside a creature, calls a star down on the creature. */
    public static final class Stars implements ModularTrait {
        private static final WielderState<Long> COOL = new WielderState<>();

        @Override
        public void onAttack(LivingIncomingDamageEvent event, LivingEntity attacker, ItemStack weapon, Params params) {
            strike(attacker, weapon, event.getEntity());
        }

        @Override
        public void onGroundHit(PlayerInteractEvent.LeftClickBlock event, Player player, ItemStack weapon, Params params) {
            if (!(player.level() instanceof ServerLevel level))
                return;
            BlockPos at = event.getPos();
            List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, new AABB(at).inflate(STAR_BLOCKS),
                    e -> e.isAlive() && !(e instanceof Villager) && !Allies.of(player, e));
            near.stream().min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5)))
                    .ifPresent(target -> strike(player, weapon, target));
        }

        private static void strike(LivingEntity wielder, ItemStack weapon, LivingEntity target) {
            if (!(wielder instanceof Player player) || !(player.level() instanceof ServerLevel level) || target instanceof Villager
                    || PerkEffects.cooling(COOL, player) || !BotaniaMana.spend(player, weapon, STAR_MANA))
                return;
            PerkEffects.start(COOL, player, STAR_COOLDOWN_TICKS);
            float damage = attack(player) * STAR_SHARE * (level.random.nextFloat() < STAR_LUCKY_CHANCE ? STAR_LUCKY_MULTIPLE : 1f);
            // The star falls from above the target: a column of sparks, then the blow, credited to the wielder with no direct entity so no perk fires again on it.
            for (int i = 0; i < 8; i++)
                level.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + 1 + i, target.getZ(), 1, 0.1, 0.0, 0.1, 0.0);
            io.github.soundgoodizerfan.feedback.combat.hit.KillCounter.by(player, weapon, () -> target.hurt(level.damageSources().indirectMagic(null, player), damage));
        }
    }
}
