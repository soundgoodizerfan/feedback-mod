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
 * How far a player is toward the next level, the levels left to spend in any style, how far each style is climbed, and a record of
 * recent awards for diminishing returns. The attachment {@link FCombat#SKILLS}: persisted, kept on
 * death, synced to the owner only. Immutable; every change builds a new one.
 */
public record SkillPools(int progress, int free, Map<String, Integer> levels, List<Recent> recent) {

    /** One recent award: what it was for (the act and its target), how many it has paid lately, and when last. */
    public record Recent(String key, int count, long tick) {
        static final Codec<Recent> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("key").forGetter(Recent::key),
                Codec.INT.fieldOf("count").forGetter(Recent::count),
                Codec.LONG.fieldOf("tick").forGetter(Recent::tick)).apply(i, Recent::new));
    }

    public static final SkillPools EMPTY = new SkillPools(0, 0, Map.of(), List.of());

    public static final Codec<SkillPools> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("progress").forGetter(SkillPools::progress),
            Codec.INT.fieldOf("free").forGetter(SkillPools::free),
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

    /** Every level ever earned: those left to spend and those spent. */
    public int earned() {
        int sum = free;
        for (int n : levels.values())
            sum += n;
        return sum;
    }

    /** Whether an award has moved this on from {@code before}. */
    public boolean paidSince(SkillPools before) {
        return free > before.free || progress > before.progress;
    }

    /** How far the next level to spend is on its way, 0 to 1; 1 once there is none left to earn. */
    public float toNext() {
        int earned = earned();
        return earned >= SkillTuning.MAX_EARNED ? 1f : Math.min(1f, progress / (float) SkillTuning.toEarn(earned + 1));
    }

    public SkillPools withFree(int amount) {
        return new SkillPools(progress, Math.max(0, amount), levels, recent);
    }

    public SkillPools withLevels(Map<String, Integer> next) {
        return new SkillPools(progress, free, Map.copyOf(next), recent);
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
        int have = earned(), toward = progress + pay, more = 0;
        while (have + more < SkillTuning.MAX_EARNED && toward >= SkillTuning.toEarn(have + more + 1))
            toward -= SkillTuning.toEarn(have + ++more);
        return new SkillPools(have + more < SkillTuning.MAX_EARNED ? toward : 0, free + more, levels, List.copyOf(list));
    }
}
