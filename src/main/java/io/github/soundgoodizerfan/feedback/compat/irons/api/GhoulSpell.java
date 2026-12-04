// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.irons.api;

import io.github.soundgoodizerfan.feedback.compat.magic.MagicTuning;
import io.github.soundgoodizerfan.feedback.compat.magic.NuclearWorks;
import io.github.soundgoodizerfan.feedback.compat.magic.Work;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.ICastDataSerializable;
import io.redspace.ironsspellbooks.capabilities.magic.RecastInstance;
import io.redspace.ironsspellbooks.capabilities.magic.RecastResult;
import io.redspace.ironsspellbooks.capabilities.magic.SummonManager;
import io.redspace.ironsspellbooks.capabilities.magic.SummonedEntitiesCastData;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Irradiated Ghoul: ghouls as Iron's own summons, more of them with level, gone with their time or at a second cast. */
final class GhoulSpell extends FSpell {

    GhoulSpell(Spec spec) {
        super(spec, (work, level) -> {
        });
    }

    @Override
    public int getRecastCount(int spellLevel, LivingEntity entity) {
        return 2;
    }

    @Override
    public ICastDataSerializable getEmptyCastData() {
        return new SummonedEntitiesCastData();
    }

    @Override
    public void onRecastFinished(ServerPlayer player, RecastInstance instance, RecastResult result, ICastDataSerializable castData) {
        if (SummonManager.recastFinishedHelper(player, instance, result, castData))
            super.onRecastFinished(player, instance, result, castData);
    }

    @Override
    public void onCast(Level world, int spellLevel, LivingEntity entity, CastSource castSource, MagicData data) {
        if (world instanceof ServerLevel level && (castSource == CastSource.SCROLL || !data.getPlayerRecasts().hasRecastForSpell(this))) {
            Work w = work(level, spellLevel, entity);
            int ticks = Math.round(MagicTuning.GHOUL_TICKS * w.power());
            SummonedEntitiesCastData raised = new SummonedEntitiesCastData();
            Vec3 at = NuclearWorks.end(w, 8);
            for (int i = 0; i < Math.min(3, 1 + (spellLevel - 1) / 2); i++) {
                IronsGhoul ghoul = IronsGhoul.raise(level, entity, at.add(level.random.nextGaussian(), 0.1, level.random.nextGaussian()), w.damage());
                if (ghoul != null)
                    SummonManager.initSummon(entity, ghoul, ticks, raised);
            }
            level.playSound(null, at.x, at.y, at.z, SoundEvents.HUSK_CONVERTED_TO_ZOMBIE, SoundSource.PLAYERS, 1f, 0.8f);
            if (castSource != CastSource.SCROLL && entity instanceof ServerPlayer)
                data.getPlayerRecasts().addRecast(new RecastInstance(getSpellId(), spellLevel, getRecastCount(spellLevel, entity), ticks,
                        castSource, raised), data);
        }
        super.onCast(world, spellLevel, entity, castSource, data);
    }
}
