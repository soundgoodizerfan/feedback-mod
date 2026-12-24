// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;

/** The Adapt and Aloof twists: how well a holder's or wearer's word knows the creature it meets. */
public final class AdaptKinds {

    /** Ticks a creature stays known after a blow. [OPEN] until played */
    private static final long MEMORY_TICKS = 600;

    private AdaptKinds() {
    }

    /** Twist: blows on the same creature after the first at which Adapt is full and Aloof is spent. [OPEN] until played */
    private static final float TWIST_BLOWS = 4f;
    private static final String KNOWN = "feedback_known_by", KNOWN_PLATE = "feedback_known_by_plate";

    /**
     * What Adapt or Aloof multiplies a word by as {@code self} meets {@code other}: Adapt grows with each blow on the same creature, Aloof is
     * full on the first and fades. Kept on {@code other}, blows struck and blows taken apart; every word on one blow reads the same count.
     */
    static float twist(LivingEntity self, LivingEntity other, boolean plate, boolean aloof) {
        CompoundTag data = other.getPersistentData(), known = data.getCompound(plate ? KNOWN_PLATE : KNOWN);
        long now = other.level().getGameTime();
        boolean same = known.hasUUID("Who") && known.getUUID("Who").equals(self.getUUID()) && now - known.getLong("When") <= MEMORY_TICKS;
        int before = !same ? 0 : known.getLong("When") == now ? known.getInt("Blows") - 1 : known.getInt("Blows");
        known.putUUID("Who", self.getUUID());
        known.putLong("When", now);
        known.putInt("Blows", before + 1);
        data.put(plate ? KNOWN_PLATE : KNOWN, known);
        float met = Twist.FULL * Math.min(1f, before / TWIST_BLOWS);
        return aloof ? Twist.FULL - met : met;
    }
}
