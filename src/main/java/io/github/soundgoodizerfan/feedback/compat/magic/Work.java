// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.magic;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * One cast of a shared spell behaviour, as the mod casting it hands it over.
 *
 * @param damage   what its main blow does, health, already scaled by that mod's own power.
 * @param power    1 for a middling cast: scales doses, work and reach.
 * @param source   that mod's damage source for the cast.
 * @param griefing whether that mod lets this cast change terrain.
 */
public record Work(ServerLevel level, LivingEntity caster, float damage, float power, DamageSource source, boolean griefing) {
}
