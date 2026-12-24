// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * What an attunement does on a part of a placed machine. A machine reads the attunements through the design it was built
 * from ({@link MaterialPerks#attunements(GearBuild)}), the same kinds a tool's parts carry; what differs is the quantity
 * the kind acts on. Three consumers:
 * <ul>
 * <li>{@link #shape}: at bake, a kind scales named figures of the machine's baked tag (heat shed, flow, drag, charge held),
 * the way a tool's bake reads its parts. Only roles a row names reach it, so a figure a machine lacks is never promised.</li>
 * <li>{@link #wearShare} and {@link #blastShare}: what a machine's misuse wear and its burst keep of what they would have been.</li>
 * <li>{@link #vessel}: the shell of a pressure holder wears above its danger line, and mend, tithe and soak act on that wear.</li>
 * </ul>
 * Wear is still only from misuse. The active kinds (mend, lure, scare, grow, reap, ring, bane, wall heat) cost experience, paid by {@link #draw}.
 */
public final class MachineKinds {

    /** Per level, the share of each named figure a kind adds (negative: takes away). Placeholder figures. */
    private static final Map<String, Map<String, Float>> SHAPES = new HashMap<>();

    static {
        // A cutting face that cuts deeper moves more per turn and takes more to turn; a padded one the reverse.
        shape("extra_damage", "MbPerRpm", 0.25f, "Load", 0.25f);
        shape("pad", "MbPerRpm", -0.15f, "Load", -0.2f);
        // A face driven past its comfort (fury) and one that follows the whole grain (fell) both cut deeper per turn and load more.
        shape("fury", "MbPerRpm", 0.25f, "Load", 0.3f);
        shape("temper", "MbPerRpm", -0.25f, "Load", -0.3f);
        shape("fell", "MbPerRpm", 0.2f, "Load", 0.2f);
        shape("prune", "MbPerRpm", -0.2f, "Load", -0.2f);
        // A face coupled to fire makes more heat; coupled to cold, less (a chilled winding or rotor).
        shape("ignite_target", "Heat", 0.25f, "CoreLoss", 0.25f, "WindingDrop", 0.25f);
        shape("freeze", "Heat", -0.25f, "CoreLoss", -0.2f, "WindingDrop", -0.2f);
        // A lagging or housing that insulates sheds less of its heat; a sealed jar leaks less of its charge.
        shape("insulate", "Leak", -0.25f, "Seep", -0.25f);
        // A casing coupled to fire runs hot and sheds more of its heat; one coupled to cold sheds less (what lagging did).
        shape("ignite_attacker", "Leak", 0.25f, "Seep", 0.25f);
        shape("chill_attacker", "Leak", -0.25f, "Seep", -0.25f);
        shape("seal", "Leak", -0.2f, "Seep", -0.2f);
        // Throwing back what it strikes is thrust and push; drawing it in is suction.
        shape("shove", "Force", 0.2f, "Power", 0.2f);
        shape("pull", "Lift", 0.2f);
        shape("momentum", "Inertia", 0.25f);
        shape("brace", "RimRpm", 0.1f, "TearRpm", 0.1f);
        shape("clamp", "RimRpm", 0.1f, "TearRpm", 0.1f, "FrameSu", 0.1f);
        shape("slip", "FrameSu", -0.08f);
        shape("slick", "Drag", -0.2f);
        // Stick is slick's flip on the same figure: a sticking disc or rotor drags more where a slick one drags less; belts take Friction.
        shape("stick", "Friction", 0.2f, "Drag", 0.2f);
        // Charge: a face that builds it holds more, a dielectric that stores it holds more, a conductor carries more.
        shape("build", "StoresEu", 0.2f, "Capacity", 0.2f, "AnodeEu", 0.2f);
        shape("capacitor", "StoresEu", 0.15f, "Capacity", 0.15f);
        shape("bleed", "StoresEu", -0.2f, "Capacity", -0.2f, "AnodeEu", -0.2f);
        shape("shunt", "StoresEu", -0.15f, "Capacity", -0.15f);
        shape("channel", "WindingDrop", -0.15f, "BurstAmps", 0.2f);
        shape("choke", "WindingDrop", 0.15f, "BurstAmps", -0.2f);
        shape("douse", "Heat", -0.2f);
        shape("affinity", "Load", -0.15f);
        shape("balk", "Load", 0.15f);
        // Glass that takes water in leaks its charge faster (seal's flip).
        shape("weep", "Leak", 0.2f, "Seep", 0.2f);
        shape("dry_blow", "Heat", 0.2f);
        shape("glow", "Amps", -0.15f);
        shape("dim", "Burnout", 0.15f);
        shape("draw", "Range", 0.2f);
        shape("fling", "Range", 0.2f);
        shape("store", "Mass", 0.25f);
        shape("release", "Leak", 0.25f, "Seep", 0.25f);
    }

    /** Share of misuse wear one level of slip turns into slipping instead; share of a burst one level of damp soaks up, and the most that can be. */
    private static final float SLIP_WEAR_PER_LEVEL = 0.5f, DAMP_PER_LEVEL = 0.2f, DAMP_CAP = 0.7f;
    /** Condition a worn shell loses per tick at its critical line (less nearer the danger line), and the least it wears to. */
    private static final float SHELL_WEAR_PER_TICK = 0.0006f, SHELL_FLOOR = 0.4f;
    /** A worn shell gives way at this share of its lines at the floor, 1 as built. */
    private static final float LINE_AT_FLOOR = 0.6f;
    /** Ticks between mends; experience points one mend costs; condition one level of mend closes per mend. */
    private static final int MEND_INTERVAL = 40, MEND_XP = 1;
    private static final float MEND_PER_LEVEL = 0.02f;
    /** What a machine's last draw found (read by Jade): it paid, the run was empty or absent, the run stood below the kind's level. */
    public static final int DREW = 0, EMPTY = 1, TOO_LOW = 2;
    /** Ticks a draw status is still current. */
    private static final long STATUS_TICKS = 100;
    private static final Map<net.minecraft.world.level.block.entity.BlockEntity, long[]> LAST_DRAW = new java.util.WeakHashMap<>();
    /** Experience points a level of tithe pays per whole condition a shell wears away. */
    private static final float TITHE_XP_PER_CONDITION = 400f;

    private MachineKinds() {
    }

    private static void shape(String kind, Object... keyAndPer) {
        Map<String, Float> m = new HashMap<>();
        for (int i = 0; i < keyAndPer.length; i += 2)
            m.put((String) keyAndPer[i], (Float) keyAndPer[i + 1]);
        SHAPES.put(kind, m);
    }

    /** The factor each figure takes from {@code levels}, for words that come and go on a machine already built. */
    static Map<String, Float> factors(Map<String, Integer> levels) {
        Map<String, Float> out = new HashMap<>();
        levels.forEach((kind, n) -> SHAPES.getOrDefault(kind, Map.of())
                .forEach((key, per) -> out.merge(key, Math.max(0.2f, 1f + per * n), (a, b) -> a * b)));
        return out;
    }

    /** The levels of every kind on the machine's parts, summed. Twisted words are left out: they come and go ({@link MachineAura#levelsOf}). */
    public static Map<String, Integer> levels(GearBuild design) {
        Map<String, Integer> out = new HashMap<>();
        if (design != null)
            for (MaterialPerks.Attunement a : MaterialPerks.attunements(design))
                out.merge(a.kind(), a.level(), Integer::sum);
        return out;
    }

    /** The levels of every kind on a seated head (a modular tool or a cutting head), summed. */
    public static Map<String, Integer> levels(ItemStack head) {
        Map<String, Integer> out = new HashMap<>();
        for (MaterialPerks.Attunement a : MaterialPerks.attunements(head))
            out.merge(a.kind(), a.level(), Integer::sum);
        return out;
    }

    public static int level(GearBuild design, String kind) {
        return levels(design).getOrDefault(kind, 0);
    }

    /** The components a machine item keeps its baked figures in. */
    private static final List<Supplier<DataComponentType<CompoundTag>>> FIGURES = List.of(
            FDataComponents.BLOCK_FIGURES::get, FDataComponents.DYNAMOTOR::get, FDataComponents.BATTERY::get,
            FDataComponents.PRESSURE_VESSEL::get, FDataComponents.BELT::get);

    /** Scales the figures of a freshly baked machine stack by what its attuned parts do. Run after the bake, once per bake. */
    public static void shape(ItemStack stack, GearBuild design) {
        Map<String, Integer> levels = levels(design);
        if (levels.isEmpty())
            return;
        for (Supplier<DataComponentType<CompoundTag>> supplier : FIGURES) {
            DataComponentType<CompoundTag> type = supplier.get();
            CompoundTag tag = stack.get(type);
            if (tag == null)
                continue;
            CompoundTag shaped = tag.copy();
            levels.forEach((kind, n) -> {
                Map<String, Float> by = SHAPES.get(kind);
                if (by != null)
                    by.forEach((key, per) -> {
                        if (shaped.contains(key, Tag.TAG_FLOAT))
                            shaped.putFloat(key, shaped.getFloat(key) * Math.max(0.2f, 1f + per * n));
                    });
            });
            stack.set(type, shaped);
        }
    }

    /**
     * The share of a machine's misuse wear that gets through: soak turns some away (1 / (levels + 1)), slip turns some into slipping.
     * {@code design} is what the machine was built from (null: none).
     */
    public static float wearShare(GearBuild design) {
        return WardKinds.wearShare(design) / (1f + SLIP_WEAR_PER_LEVEL * level(design, "slip"));
    }

    /** The same for a seated head: a modular tool's design, or a cutting head's own stamp. */
    public static float wearShare(ItemStack head) {
        int soak = 0, slip = 0;
        for (MaterialPerks.Attunement a : MaterialPerks.attunements(head)) {
            if (a.kind().equals("soak"))
                soak += a.level();
            else if (a.kind().equals("slip"))
                slip += a.level();
        }
        return 1f / (soak + 1) / (1f + SLIP_WEAR_PER_LEVEL * slip);
    }

    /** The share of misuse wear a placed machine lets through, from the soak and slip of its parts. */
    public static float wearShare(net.minecraft.world.level.block.entity.BlockEntity be) {
        Map<String, Integer> l = MachineAura.levelsOf(be);
        return 1f / (1 + l.getOrDefault("soak", 0)) / (1f + SLIP_WEAR_PER_LEVEL * l.getOrDefault("slip", 0));
    }

    /** The share of a vessel's burst that gets through its damping shell. */
    public static float blastShare(GearBuild design) {
        // blow_out, damp's flip, lets the burst through stronger: the shell flings what it holds.
        return 1f - Math.min(DAMP_CAP, level(design, "damp") * DAMP_PER_LEVEL) + level(design, "blow_out") * DAMP_PER_LEVEL;
    }

    /** The share of its lines a shell of this condition gives way at: 1 as built, less as it wears. */
    public static float lines(float condition) {
        return LINE_AT_FLOOR + (1f - LINE_AT_FLOOR) * Math.max(0f, Math.min(1f, (condition - SHELL_FLOOR) / (1f - SHELL_FLOOR)));
    }

    /** Takes the experience one mend costs from the nearest player within reach; false when none has any. */
    public static boolean payMend(ServerLevel server, BlockPos pos) {
        return draw(server, pos, "mend", MEND_XP);
    }

    /**
     * Pays {@code points} of experience for a placed machine's active kind (roadmap X5, L2: a machine draws from a reservoir the player filled,
     * never from whoever stands near). Its own reserve housing pays first, then the XP run of any node touching it, which must stand at the
     * kind's {@code draw_level} ({@link Attunements#drawLevel}). Short of either the machine is quiet, not harmed.
     */
    public static boolean draw(ServerLevel server, BlockPos pos, String kind, int points) {
        var be = server.getBlockEntity(pos);
        int status = EMPTY;
        boolean paid = false;
        if (be != null && ReservoirKinds.machineStored(be) >= points)
            paid = ReservoirKinds.machineTake(be, points) >= points;
        float min = Attunements.drawLevel(kind);
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
            if (paid)
                break;
            if (!(server.getBlockEntity(pos.relative(d)) instanceof io.github.soundgoodizerfan.feedback.core.xp.XpNode node) || node.network() == null)
                continue;
            var run = node.network();
            if (run.level() < min)
                status = TOO_LOW;
            else if (run.canPay(points, min))
                paid = run.draw(points) >= points;
        }
        if (be != null)
            LAST_DRAW.put(be, new long[] { paid ? DREW : status, server.getGameTime() });
        if (paid && server.random.nextInt(3) == 0) {
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 4, 0.3, 0.2, 0.3, 0.4);
            server.playSound(null, pos, net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, net.minecraft.sounds.SoundSource.BLOCKS, 0.12f, 0.6f);
        }
        return paid;
    }

    /** What the machine's last draw found: {@link #DREW}, {@link #EMPTY} or {@link #TOO_LOW}; -1 when it has not tried lately. */
    public static int lastDraw(net.minecraft.world.level.block.entity.BlockEntity be, long now) {
        long[] last = LAST_DRAW.get(be);
        return last == null || now - last[1] > STATUS_TICKS ? -1 : (int) last[0];
    }

    /** Condition one level of mend closes per mend. */
    public static float mendPerLevel() {
        return MEND_PER_LEVEL;
    }

    /**
     * One tick of a pressure shell's wear and its upkeep; returns the new condition (1 as built). Above its danger line the shell wears
     * (never from sitting under it), more the nearer the critical line, slowed by soak and slip; a worn shell gives way at a lower
     * pressure ({@link #lines}). Mend closes the wear at the cost of experience from whoever stands near; tithe pays experience out of the wear
     * the shell takes. {@code danger} and {@code critical} are the lines as they stand now.
     */
    public static float vessel(Level level, BlockPos pos, GearBuild design, float condition, float pressure, float danger, float critical) {
        float before = condition;
        if (pressure > danger) {
            float span = critical - danger;
            float excess = span <= 0f ? 1f : Math.min(1f, (pressure - danger) / span);
            condition = Math.max(SHELL_FLOOR, condition - SHELL_WEAR_PER_TICK * excess * wearShare(design));
        }
        if (!(level instanceof ServerLevel server) || (before >= 1f && condition >= 1f))
            return condition;
        Map<String, Integer> levels = levels(design);
        int tithe = levels.getOrDefault("tithe", 0);
        if (tithe > 0 && before > condition) {
            float xp = (before - condition) * TITHE_XP_PER_CONDITION * tithe;
            int whole = (int) xp;
            if (server.random.nextFloat() < xp - whole)
                whole++;
            var be = server.getBlockEntity(pos);
            if (be != null)
                whole -= ReservoirKinds.machineAdd(be, whole);
            if (whole > 0)
                ExperienceOrb.award(server, Vec3.atCenterOf(pos), whole);
        }
        int mend = levels.getOrDefault("mend", 0);
        if (mend > 0 && condition < 1f && level.getGameTime() % MEND_INTERVAL == 0) {
            if (payMend(server, pos))
                condition = Math.min(1f, condition + mend * MEND_PER_LEVEL);
        }
        return condition;
    }
}
