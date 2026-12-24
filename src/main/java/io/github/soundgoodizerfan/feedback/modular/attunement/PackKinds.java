// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementKinds.onStrike;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The runtime kinds of the Pack effect. {@code pack}: a weapon part hits
 * harder for each ally near; {@code pack_guard}: a worn part takes less from a hit for each ally near. {@code lone}
 * and {@code lone_guard} are the mirror: the same, but only with no ally near. Counted at the moment of the blow, so
 * nothing runs per tick.
 */
public final class PackKinds {

    /** Blocks around the holder an ally counts from. [OPEN] until played. */
    private static final double RADIUS = 6.0;
    /** Allies counted at most. [OPEN] until played. */
    private static final int ALLY_CAP = 5;
    /** Pack: extra damage share per ally per level, and the most that can be. [OPEN] until played. */
    private static final float PACK_DAMAGE_PER_ALLY = 0.05f, PACK_DAMAGE_CAP = 0.75f;
    /** Lone: extra damage share per level with no ally near, and the most that can be. [OPEN] until played. */
    private static final float LONE_DAMAGE_PER_LEVEL = 0.2f, LONE_DAMAGE_CAP = 0.6f;
    /** Pack guard: share of a hit turned away per ally per level, and the most that can be. [OPEN] until played. */
    private static final float GUARD_PER_ALLY = 0.04f, GUARD_CAP = 0.5f;
    /** Lone guard: share of a hit turned away per level with no ally near, and the most that can be. [OPEN] until played. */
    private static final float LONE_GUARD_PER_LEVEL = 0.1f, LONE_GUARD_CAP = 0.5f;

    /** Tag of mob types that stand with anyone (an iron golem). A pack adds entries; the code never names an id. */
    private static final TagKey<EntityType<?>> ALLIES = TagKey.create(Registries.ENTITY_TYPE, Feedback.id("pack_allies"));

    private PackKinds() {
    }

    public static void register() {
        onStrike("pack", (event, a) -> {
            int n = allies(source(event), event.getEntity());
            if (n > 0)
                event.setAmount(event.getAmount() * (1f + Math.min(PACK_DAMAGE_CAP, n * PACK_DAMAGE_PER_ALLY * a.level())));
        });
        onStrike("lone", (event, a) -> {
            if (allies(source(event), event.getEntity()) == 0)
                event.setAmount(event.getAmount() * (1f + Math.min(LONE_DAMAGE_CAP, LONE_DAMAGE_PER_LEVEL * a.level())));
        });
    }

    /** Other attuned machines near a placed machine, as of its last aura read. */
    private static final java.util.Map<net.minecraft.world.level.block.entity.BlockEntity, Integer> FELLOWS = new java.util.WeakHashMap<>();

    /** Blocks around a machine another attuned machine counts from. [OPEN] until played. */
    public static final double MACHINE_RADIUS = 6.0;

    /** Records how many other attuned machines stand near {@code machine} (run by the aura read). */
    static void fellows(net.minecraft.world.level.block.entity.BlockEntity machine, int n) {
        if (n > 0)
            FELLOWS.put(machine, Math.min(ALLY_CAP, n));
        else
            FELLOWS.remove(machine);
    }

    /**
     * What a seated head's stroke carries with its pack and lone: other attuned machines within a few blocks are its pack ({@code pack}: each adds a
     * share, as it does to a blow; {@code lone}: a head with none beside it hits harder). The count is the last aura read's.
     */
    public static float strokeShare(ItemStack head, net.minecraft.world.level.block.entity.BlockEntity machine) {
        return share(FELLOWS.getOrDefault(machine, 0), TideKinds.level(head, "pack"), TideKinds.level(head, "lone"));
    }

    /** The multiplier {@code n} allies give a part with {@code pack} and {@code lone} levels (a stroke, a night's rest): each ally adds a share, none at all lets lone add its own. */
    public static float share(int n, int pack, int lone) {
        if (pack + lone == 0)
            return 1f;
        float share = 1f;
        if (n > 0)
            share += Math.min(PACK_DAMAGE_CAP, n * PACK_DAMAGE_PER_ALLY * pack);
        else
            share += Math.min(LONE_DAMAGE_CAP, LONE_DAMAGE_PER_LEVEL * lone);
        return share;
    }

    private static LivingEntity source(LivingIncomingDamageEvent event) {
        return (LivingEntity) event.getSource().getEntity();
    }

    /**
     * Allies of {@code self} within reach, not counting {@code except} (the one being fought). An ally is on the same
     * scoreboard team, tamed by the same owner (vanilla's {@code isAlliedTo} covers both), or of a type in the
     * {@code pack_allies} tag. FTB Teams (soft, optional) should later feed this through a compat hook so its party
     * members count; never a hard dependency and never an id check.
     */
    static int allies(LivingEntity self, Entity except) {
        int n = self.level().getEntitiesOfClass(LivingEntity.class, self.getBoundingBox().inflate(RADIUS),
                o -> o != self && o != except && o.isAlive()
                        && (self.isAlliedTo(o) || o.isAlliedTo(self) || o.getType().is(ALLIES))).size();
        return Math.min(ALLY_CAP, n);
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
            c = new Count(holder.tickCount, allies(holder, null), others);
            COUNTS.put(holder, c);
        }
        return lone ? c.others() <= LONE_MOST ? Twist.FULL : 0f : Twist.FULL * Math.min(1f, c.allies() / TWIST_PACK);
    }

    /** Worn pack and lone parts act on the hit the wearer takes. */
    public static void onGuard(LivingIncomingDamageEvent event) {
        LivingEntity wearer = event.getEntity();
        if (wearer.level().isClientSide)
            return;
        int pack = 0, lone = 0;
        for (ItemStack worn : GearKinds.worn(wearer))
            for (MaterialPerks.Attunement a : MaterialPerks.attunements(worn)) {
                if (a.kind().equals("pack_guard"))
                    pack += a.level();
                else if (a.kind().equals("lone_guard"))
                    lone += a.level();
            }
        if (pack == 0 && lone == 0)
            return;
        int n = allies(wearer, event.getSource().getEntity());
        float cut = n > 0 ? Math.min(GUARD_CAP, n * GUARD_PER_ALLY * pack)
                : Math.min(LONE_GUARD_CAP, LONE_GUARD_PER_LEVEL * lone);
        if (cut > 0f)
            event.setAmount(event.getAmount() * (1f - cut));
    }
}
