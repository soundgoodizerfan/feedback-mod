// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.goety.api;

import com.Polarice3.Goety.common.entities.ally.Summoned;
import com.Polarice3.Goety.common.entities.ally.undead.zombie.ZombieServant;

import io.github.soundgoodizerfan.feedback.compat.magic.Dose;
import io.github.soundgoodizerfan.feedback.compat.magic.MagicTuning;
import io.github.soundgoodizerfan.feedback.compat.magic.Raised;
import io.github.soundgoodizerfan.feedback.compat.magic.SpellLook;
import io.github.soundgoodizerfan.feedback.core.hazard.Radiation;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Goety's ghoul: a servant like any other of its zombies, commanded and kept as they are. Radiation from anywhere feeds it, and what it
 * has taken in over its life turns it into a super mutant.
 *
 * <p>Taken from Goety (Polarice3; MIT, {@code com/Polarice3/**} only): the {@code ZombieServant} it extends. Rejected: its summon spells
 * and art; the Vivideru additions were not read.
 */
class GhoulServant extends ZombieServant implements Raised {

    private static final String SOAKED = "feedback_soaked";

    private float soaked;

    GhoulServant(EntityType<? extends Summoned> type, Level level) {
        super(type, level);
    }

    /** Whether {@code owner} may raise one more. */
    static boolean room(ServerLevel level, LivingEntity owner) {
        int held = 0;
        for (ServerLevel each : level.getServer().getAllLevels())
            held += each.getEntities(GoetyEntities.GHOUL.get(), ghoul -> ghoul.isAlive() && ghoul.raisedBy(owner)).size();
        return held < MagicTuning.GHOUL_CAP;
    }

    /** Raises one, if the owner has room for it. */
    static void raise(ServerLevel level, LivingEntity owner, Vec3 at, float damage) {
        if (!room(level, owner))
            return;
        GhoulServant ghoul = GoetyEntities.GHOUL.get().create(level);
        if (ghoul == null)
            return;
        ghoul.moveTo(at.x, at.y, at.z, owner.getYRot(), 0);
        if (!level.noCollision(ghoul))
            ghoul.moveTo(owner.getX(), owner.getY(), owner.getZ(), owner.getYRot(), 0);
        ghoul.setTrueOwner(owner);
        ghoul.finalizeSpawn(level, level.getCurrentDifficultyAt(ghoul.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
        ghoul.setPersistenceRequired();
        var attack = ghoul.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null)
            attack.setBaseValue(Math.max(attack.getBaseValue(), damage));
        level.addFreshEntity(ghoul);
        SpellLook.RISE.at(level, ghoul, ghoul.position(), 1);
        SpellLook.cue(level, ghoul.position(), "ghoul_rise", 1f, 1f);
    }

    @Override
    public boolean raisedBy(LivingEntity caster) {
        return caster.getUUID().equals(getOwnerId());
    }

    @Override
    public void soak(float dose) {
        soaked += dose;
        heal(dose / MagicTuning.DOSE_PER_HEAL);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || tickCount % 20 != 0 || !isAlive())
            return;
        // What stands about it in the world: ore, spills, a leaking reactor. One second of it.
        float rate = Radiation.rateAt(level, blockPosition(), MaterialTable.get().materials());
        if (rate > 0f)
            soak(rate);
        LivingEntity target = getTarget();
        if (target != null && distanceToSqr(target) < 9)
            Dose.give(target, MagicTuning.GHOUL_AURA_DOSE);
        LivingEntity owner = getTrueOwner();
        if (soaked >= MagicTuning.MUTATION_DOSE && owner != null && SuperMutant.room(level, owner)
                // It is far wider than a ghoul: with no space it waits, so it never grows into a wall.
                && level.noCollision(GoetyEntities.SUPER_MUTANT.get().getSpawnAABB(getX(), getY(), getZ()))) {
            SuperMutant.grow(level, owner, this);
            discard();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat(SOAKED, soaked);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        soaked = tag.getFloat(SOAKED);
    }

    @Override
    public int getSummonLimit(LivingEntity owner) {
        return MagicTuning.GHOUL_CAP;
    }

    @Override
    protected boolean isSunSensitive() {
        return false;
    }

    @Override
    protected boolean convertsInWater() {
        return false;
    }

    @Override
    public boolean isBaby() {
        return false;
    }

    @Override
    public boolean canWearArmor() {
        return false;
    }

    @Override
    public boolean canHaveWeapon() {
        return false;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }
}
