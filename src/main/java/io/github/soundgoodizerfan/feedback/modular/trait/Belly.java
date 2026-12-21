// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The leaf blade: its belly is a sweet spot at one distance. A blow whose nearest point on the target sits within
 * {@code width} blocks of {@code at} (a share of the wielder's reach) lands {@code mult} as hard, and rings.
 */
public final class Belly implements ModularTrait {

    @Override
    public void onAttack(LivingIncomingDamageEvent event, LivingEntity attacker, ItemStack weapon, Params params) {
        Vec3 eye = attacker.getEyePosition();
        AABB box = event.getEntity().getBoundingBox();
        Vec3 near = new Vec3(Mth.clamp(eye.x, box.minX, box.maxX), Mth.clamp(eye.y, box.minY, box.maxY), Mth.clamp(eye.z, box.minZ, box.maxZ));
        var range = net.minecraft.world.entity.ai.attributes.Attributes.ENTITY_INTERACTION_RANGE;
        // Mobs wielding the blade have no reach attribute: use the player default.
        double reach = attacker.getAttributes().hasAttribute(range) ? attacker.getAttributeValue(range) : range.value().getDefaultValue();
        if (Math.abs(near.distanceTo(eye) - reach * params.get("at", 0.7f)) > params.get("width", 0.35f))
            return;
        event.setAmount(event.getAmount() * params.get("mult", 1.35f));
        if (attacker.level() instanceof ServerLevel level) {
            level.playSound(null, near.x, near.y, near.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.6f);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, near.x, near.y, near.z, 8, 0.1, 0.1, 0.1, 0.1);
        }
    }
}
