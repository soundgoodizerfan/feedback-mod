// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.soundgoodizerfan.feedback.registry.FCombat;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;

/**
 * A player's skill points (one pool, spent in any style), how far each style is climbed, and a small record of
 * recent awards for diminishing returns. The attachment {@link FCombat#SKILLS}: persisted, kept on
 * death, synced to the owner only. Immutable; every change builds a new one.
 */
public record SkillPools(int points, Map<String, Integer> levels, List<Recent> recent) {

    /** One recent award: what it was for (the act and its target), how many it has paid lately, and when last. */
    public record Recent(String key, int count, long tick) {
        static final Codec<Recent> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("key").forGetter(Recent::key),
                Codec.INT.fieldOf("count").forGetter(Recent::count),
                Codec.LONG.fieldOf("tick").forGetter(Recent::tick)).apply(i, Recent::new));
    }

    public static final SkillPools EMPTY = new SkillPools(0, Map.of(), List.of());

    public static final Codec<SkillPools> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("points").forGetter(SkillPools::points),
            Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("levels").forGetter(SkillPools::levels),
            Recent.CODEC.listOf().fieldOf("recent").forGetter(SkillPools::recent)).apply(i, SkillPools::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SkillPools> STREAM_CODEC =
            ByteBufCodecs.fromCodecWithRegistries(CODEC);

    public static SkillPools of(Player player) {
        return player.getData(FCombat.SKILLS);
    }

    public static void set(Player player, SkillPools pools) {
        player.setData(FCombat.SKILLS, pools);
    }

    /** How far {@code style} has been climbed, 0 for not begun. */
    public int level(Style style) {
        return levels.getOrDefault(style.style(), 0);
    }

    public SkillPools withPoints(int amount) {
        return new SkillPools(Math.max(0, amount), levels, recent);
    }

    public SkillPools withLevels(Map<String, Integer> next) {
        return new SkillPools(points, Map.copyOf(next), recent);
    }

    /** With {@code style} at {@code level}; 0 forgets it. */
    public SkillPools withLevel(String style, int level) {
        Map<String, Integer> next = new HashMap<>(levels);
        if (level > 0)
            next.put(style, level);
        else
            next.remove(style);
        return withLevels(next);
    }

    /**
     * Pays an award for {@code act} on {@code target} (a uuid or source name), diminished by how often that pair has paid
     * lately, and records it. The payout may be zero; the count still rises.
     */
    public SkillPools awarded(String act, String target, int base, long now) {
        String key = act + ":" + target;
        int count = 0;
        List<Recent> list = new ArrayList<>();
        for (Recent r : recent)
            if (r.key().equals(key))
                count = Math.max(0, r.count() - (int) ((now - r.tick()) / SkillTuning.FORGET_TICKS));
            else
                list.add(r);
        int pay = Math.round(base * (float) Math.pow(SkillTuning.DECAY, count));
        list.add(0, new Recent(key, Math.min(count + 1, SkillTuning.MAX_COUNT), now));
        while (list.size() > SkillTuning.MAX_RECENT)
            list.remove(list.size() - 1);
        return new SkillPools(points + pay, levels, List.copyOf(list));
    }
}
