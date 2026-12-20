// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.village;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.AABB;

/**
 * A village's standing toward a player, read and never stored: the mean of positive gossip (major and minor) across the villagers in range of
 * a point. Vanilla already spreads gossip between villagers who meet at the bell, so the figure moves on its own. Bounded: at most
 * {@link VillageTuning#STANDING_SAMPLE_MAX} villagers, read only when a board opens.
 */
public final class VillageStanding {

    private VillageStanding() {
    }

    /**
     * Another mod's personal regard for a player, per villager, when it keeps one (Minecraft Comes Alive's hearts). Read only: Feedback's dealings
     * are professional and never write it. It makes that one villager treat the player as though their standing were higher
     * ({@link VillageTuning#heartsStanding}), and never counts toward the village's mean.
     */
    public interface Hearts {
        /** The villager's hearts for the player: 0 when it keeps none. */
        int read(Villager villager, UUID player);
    }

    private static final java.util.List<Hearts> HEARTS = new java.util.concurrent.CopyOnWriteArrayList<>();

    public static void addHearts(Hearts source) {
        HEARTS.add(source);
    }

    /** The villager's standing toward the player: vanilla's reputation, which {@code VillagerReputationMixin} lifts by the villager's own hearts. */
    public static int of(Villager v, net.minecraft.world.entity.player.Player p) {
        return v.getPlayerReputation(p);
    }

    /** The standing the villager's hearts for the player add (0 with no hearts source). */
    public static int hearts(Villager v, UUID player) {
        return VillageTuning.heartsStanding(rawHearts(v, player));
    }

    /** Whether a hearts source is loaded, so a villager's personal regard exists to show. */
    public static boolean hasHearts() {
        return !HEARTS.isEmpty();
    }

    /** The villager's raw hearts for the player, summed over sources (0 with none). */
    public static int rawHearts(Villager v, UUID player) {
        int sum = 0;
        for (Hearts h : HEARTS)
            sum += h.read(v, player);
        return sum;
    }

    /** Adds gossip of {@code type}: a professional word, spread between villagers. Hearts are never written. */
    public static void talk(Villager v, UUID player, GossipType type, int amount) {
        v.getGossips().add(player, type, amount);
    }

    /** @param mean mean positive reputation across those sampled; @param tier 0 for none up to the number of {@link VillageTuning#STANDING_TIERS}; @param sampled villagers read */
    public record Reading(int mean, int tier, int sampled) {
    }

    /** The villagers within the village's reach of {@code centre}, nearest first, at most {@code max}. */
    public static List<Villager> villagers(ServerLevel level, BlockPos centre, int max) {
        List<Villager> found = level.getEntitiesOfClass(Villager.class, new AABB(centre).inflate(VillageTuning.VILLAGE_RADIUS),
                v -> v.isAlive() && !v.isBaby());
        found.sort(Comparator.comparingDouble(v -> v.distanceToSqr(centre.getCenter())));
        return found.size() > max ? found.subList(0, max) : found;
    }

    public static Reading read(ServerLevel level, BlockPos centre, UUID player) {
        List<Villager> vs = villagers(level, centre, VillageTuning.STANDING_SAMPLE_MAX);
        long sum = 0;
        for (Villager v : vs)
            sum += v.getGossips().getReputation(player, t -> t == GossipType.MAJOR_POSITIVE || t == GossipType.MINOR_POSITIVE);
        int mean = vs.isEmpty() ? 0 : (int) (sum / vs.size());
        return new Reading(mean, tier(mean), vs.size());
    }

    public static int tier(int standing) {
        int tier = 0;
        for (int t : VillageTuning.STANDING_TIERS)
            if (standing >= t)
                tier++;
        return tier;
    }

    /** Gives every villager in range {@code points} of major-positive gossip toward {@code player}. */
    public static void praise(ServerLevel level, BlockPos centre, UUID player, int points) {
        for (Villager v : villagers(level, centre, VillageTuning.STANDING_SAMPLE_MAX))
            v.getGossips().add(player, GossipType.MAJOR_POSITIVE, points);
    }
}
