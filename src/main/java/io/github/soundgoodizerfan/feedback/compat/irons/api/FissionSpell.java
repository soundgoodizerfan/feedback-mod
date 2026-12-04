// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.irons.api;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.compat.magic.MagicTuning;
import io.github.soundgoodizerfan.feedback.compat.magic.NuclearCore;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.capabilities.magic.RecastInstance;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/** Fission Bomb: a thrown orb that counts down, and a second cast, with no cast time, that sets it off early. */
final class FissionSpell extends FSpell {

    /** Each caster's orb under a recast, by caster: held weakly, since an orb holds its caster. */
    private final Map<UUID, WeakReference<NuclearCore>> orbs = new HashMap<>();

    FissionSpell(Spec spec) {
        super(spec, (work, level) -> {
        });
    }

    @Override
    public int getRecastCount(int spellLevel, LivingEntity entity) {
        return 2;
    }

    @Override
    public int getEffectiveCastTime(int spellLevel, LivingEntity entity) {
        return entity != null && MagicData.getPlayerMagicData(entity).getPlayerRecasts().hasRecastForSpell(this) ? 0
                : super.getEffectiveCastTime(spellLevel, entity);
    }

    @Override
    public void onCast(Level world, int spellLevel, LivingEntity entity, CastSource castSource, MagicData data) {
        if (world instanceof ServerLevel level) {
            // A scroll, and a spell gun's round, throw the orb and leave it to its fuse.
            boolean again = castSource != CastSource.SCROLL && entity instanceof ServerPlayer;
            if (again && data.getPlayerRecasts().hasRecastForSpell(this)) {
                WeakReference<NuclearCore> held = orbs.remove(entity.getUUID());
                NuclearCore orb = held == null ? null : held.get();
                if (orb != null)
                    orb.detonate();
            } else {
                NuclearCore thrown = NuclearCore.throwOrb(work(level, spellLevel, entity));
                if (again) {
                    orbs.put(entity.getUUID(), new WeakReference<>(thrown));
                    data.getPlayerRecasts().addRecast(new RecastInstance(getSpellId(), spellLevel, getRecastCount(spellLevel, entity),
                            MagicTuning.FUSE_TICKS, castSource, null), data);
                }
            }
        }
        super.onCast(world, spellLevel, entity, castSource, data);
    }
}
