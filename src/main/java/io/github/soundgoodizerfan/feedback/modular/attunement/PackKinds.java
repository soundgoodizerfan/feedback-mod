// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

/** The Pack and Lone twists for whoever holds or wears a part: who stands near them. Counted when a word is read, so nothing runs per tick. */
public final class PackKinds {

    /** Blocks around the holder an ally counts from. [OPEN] until played. */
    private static final double RADIUS = 6.0;
    /** Tag of mob types that stand with anyone (an iron golem). A pack adds entries; the code never names an id. */
    private static final TagKey<EntityType<?>> ALLIES = TagKey.create(Registries.ENTITY_TYPE, Feedback.id("pack_allies"));

    private PackKinds() {
    }

    /**
     * Allies of {@code self} within reach. An ally is on the same
     * scoreboard team, tamed by the same owner (vanilla's {@code isAlliedTo} covers both), or of a type in the
     * {@code pack_allies} tag. FTB Teams (soft, optional) should later feed this through a compat hook so its party
     * members count; never a hard dependency and never an id check.
     */
    private static int allies(LivingEntity self) {
        return self.level().getEntitiesOfClass(LivingEntity.class, self.getBoundingBox().inflate(RADIUS),
                o -> o != self && o.isAlive()
                        && (self.isAlliedTo(o) || o.isAlliedTo(self) || o.getType().is(ALLIES))).size();
    }

    /** Allies that fill a Pack twist, the creatures near a Lone one stands (the one being fought), and the ticks a count is kept. [OPEN] until played. */
    private static final float TWIST_PACK = 3f;
    private static final int LONE_MOST = 1, COUNT_TICKS = 10;

    private record Count(int tick, int allies, int others) {
    }

    /** The last count around each holder of a twisted word; both sides of a single-player game share it, by their own entities. */
    private static final java.util.Map<LivingEntity, Count> COUNTS = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** What Pack or Lone multiplies a word by for {@code holder} now. */
    static float twist(LivingEntity holder, boolean lone) {
        Count c = COUNTS.get(holder);
        if (c == null || holder.tickCount - c.tick() >= COUNT_TICKS || holder.tickCount < c.tick()) {
            int others = holder.level().getEntitiesOfClass(LivingEntity.class, holder.getBoundingBox().inflate(RADIUS),
                    o -> o != holder && o.isAlive() && !o.isSpectator() && !(o instanceof net.minecraft.world.entity.decoration.ArmorStand)).size();
            c = new Count(holder.tickCount, allies(holder), others);
            COUNTS.put(holder, c);
        }
        return lone ? c.others() <= LONE_MOST ? Twist.FULL : 0f : Twist.FULL * Math.min(1f, c.allies() / TWIST_PACK);
    }
}
