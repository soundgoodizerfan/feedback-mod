// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.machine.Headed;
import io.github.soundgoodizerfan.feedback.machine.Wearing;
import io.github.soundgoodizerfan.feedback.machine.Weldable;
import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.vehicle.engine.EngineBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The one throttled tick for placed machines with attuned parts: every {@link #PERIOD} ticks, the machines in the chunks near a player are read through
 * the design they keep ({@link MachineKinds#levels}, cached per block entity) and the kinds that act on the world around a machine run. A machine
 * far from every player is not read; nothing here costs the machine anything for running (wear is only from misuse), save a word the player twisted with Fury.
 * Each read also settles the machine's twisted words ({@link Twist.Works}): how long it has turned, what runs beside it, the coin.
 * <ul>
 * <li>{@code lure}/{@code scare} (bait, mount): animals nearby walk toward or away from the machine.</li>
 * <li>{@code grow}/{@code reap} (bloom, working face): crops beside the machine take a bone-meal step or are harvested, every {@link #WORK_EVERY} periods.</li>
 * <li>{@code ring}/{@code hush} (ring, working face): the machine rings a vibration sculk and wandering hostiles notice; a hushed one silences game events near it ({@link #hushed}).</li>
 * <li>{@code mend}: a motor, generator, battery, engine or seated head closes its wear, one experience point per mend from an experience reservoir or run.</li>
 * </ul>
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class MachineAura {

    /** Ticks between reads; periods between crop work and rings. Placeholder. */
    private static final int PERIOD = 40, WORK_EVERY = 5, RING_EVERY = 3;
    /** Chunks around a player that are read. */
    private static final int CHUNKS = 2;
    /** Blocks from a player within which a vehicle body's machines are read. */
    private static final double BODY_REACH = 48;
    /** Blocks an animal is drawn or driven from per level, and the most; blocks a hush reaches; blocks a ring is heard per level. */
    private static final double LURE_PER_LEVEL = 3, LURE_MAX = 12, HUSH_REACH = 8, RING_PER_LEVEL = 6;
    /** Blocks around a machine whose creatures an aura reaches; damage a level of bane does each read. Placeholder. */
    private static final double CREATURE_REACH = 3.0;
    private static final float BANE_DAMAGE_PER_LEVEL = 1.5f;
    /** Ticks a sticky bed holds a hostile creature slowed; knockback per level of a slick or pulling bed. Placeholder. */
    private static final int BED_HOLD_TICKS = 100;
    private static final float BED_SHOVE_PER_LEVEL = 0.4f;
    /** Experience points a machine's field kind (lure, scare, grow, reap, ring, bane) draws each time it acts; points a level of wall heat draws each read. Placeholders. */
    private static final int FIELD_XP = 1, HEAT_XP_PER_LEVEL = 2;
    /** Crop radius cap. */
    private static final int CROP_MAX = 2;

    private static final Map<BlockEntity, State> LEVELS = new WeakHashMap<>();
    /** Ticks after a read an echoing word acts on the creatures again; condition a level of Fury wears off a machine a read, and Temper gives back. Placeholder. */
    private static final int ECHO_TICKS = 20;
    private static final float TWIST_WEAR = 0.001f;
    private static final double FELLOW_REACH = PackKinds.MACHINE_RADIUS;

    /** What a placed machine's words are doing: its plain levels, its twisted words, and both together as the last read settled them. */
    private static final class State {
        private final Map<String, Integer> plain;
        private final List<MaterialPerks.Attunement> twisted;
        private Map<String, Integer> now;
        /** Game time its works began to turn, -1 while they stand. */
        private long since = -1;

        private State(Map<String, Integer> plain, List<MaterialPerks.Attunement> twisted) {
            this.plain = plain;
            this.twisted = twisted;
            this.now = plain;
        }
    }

    /** What a set of twisted words comes to at one read: all of them, those that act on a stopped machine, and those that act again. */
    private record Read(Map<String, Integer> all, Map<String, Integer> still, Map<String, Integer> echo) {
        private static final Read NONE = new Read(Map.of(), Map.of(), Map.of());
    }
    /**
     * Where hushing machines stood at the last read: per level, the positions of the hushing machines filed under every chunk their reach touches,
     * rebuilt each read. A game event looks up its own chunk (nothing in most) and only then measures.
     */
    private static final Map<net.minecraft.world.level.Level, Map<Long, List<BlockPos>>> HUSH = new java.util.IdentityHashMap<>();

    private MachineAura() {
    }

    /** The kinds a placed machine's parts carry as they act now, summed (cached; empty for a block entity that is not ours). A twisted word is in it only while its twist is met. */
    public static Map<String, Integer> levelsOf(BlockEntity be) {
        return state(be).now;
    }

    private static State state(BlockEntity be) {
        return LEVELS.computeIfAbsent(be, b -> {
            if (!BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(b.getType()).getNamespace().equals(Feedback.MOD_ID))
                return new State(Map.of(), List.of());
            var design = design(b);
            return design == null ? new State(Map.of(), List.of()) : new State(MachineKinds.levels(design), MaterialPerks.twisted(design));
        });
    }

    /** The design a placed block was made to, or null. */
    public static io.github.soundgoodizerfan.feedback.modular.schema.GearBuild design(BlockEntity b) {
        // A placed bed keeps its stack, not a design component.
        return b instanceof io.github.soundgoodizerfan.feedback.modular.part.ModularBedBlockEntity bed
                ? io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.build(bed.bed()) : b.collectComponents().get(FModular.BUILD.get());
    }

    /** Drops a block entity's cached kinds (a bed whose stack was just set). */
    public static void forget(BlockEntity be) {
        LEVELS.remove(be);
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % PERIOD != 0)
            return;
        for (ServerLevel level : event.getServer().getAllLevels()) {
            long now = level.getGameTime();
            long period = now / PERIOD;
            Map<Long, List<BlockPos>> hush = new HashMap<>();
            Map<BlockPos, BlockEntity> seen = new HashMap<>();
            for (ServerPlayer p : level.players()) {
                ChunkPos c = p.chunkPosition();
                for (int dx = -CHUNKS; dx <= CHUNKS; dx++)
                    for (int dz = -CHUNKS; dz <= CHUNKS; dz++) {
                        LevelChunk chunk = level.getChunkSource().getChunkNow(c.x + dx, c.z + dz);
                        if (chunk != null)
                            chunk.getBlockEntities().forEach(seen::putIfAbsent);
                    }
            }
            // A vehicle's blocks sit in a plot far from the world around it: read the bodies that are near a player too.
            var bodies = dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer.getContainer(level);
            if (bodies != null && !level.players().isEmpty())
                for (var body : bodies.getAllSubLevels()) {
                    if (body.isRemoved())
                        continue;
                    var at = body.logicalPose().position();
                    boolean near = false;
                    for (ServerPlayer p : level.players())
                        near |= p.distanceToSqr(at.x(), at.y(), at.z()) <= BODY_REACH * BODY_REACH;
                    if (near)
                        for (var holder : body.getPlot().getLoadedChunks())
                            holder.getChunk().getBlockEntities().forEach(seen::putIfAbsent);
                }
            // What counts beside a machine with Pack or Lone: gathered once, not once per machine. A shaft or pulley asks no work, so it is no machine here.
            List<BlockEntity> working = new ArrayList<>();
            for (BlockEntity be : seen.values())
                if (be instanceof Wearing w && !(be instanceof io.github.soundgoodizerfan.feedback.core.rotation.RotationNode n && n.getLoadSu().value() <= 0f) && w.isRunning())
                    working.add(be);
            for (BlockEntity be : seen.values()) {
                State state = state(be);
                if (!state.plain.isEmpty() || !state.twisted.isEmpty() || be instanceof Headed)
                    act(level, be, state, period, hush, seen.values(), working);
            }
            if (hush.isEmpty())
                HUSH.remove(level);
            else
                HUSH.put(level, hush);
        }
    }

    /**
     * Whether a machine is working now, where it can say: a machine that reports {@link Wearing#isRunning} stops its aura effects when it stops
     * (mend alone goes on); one that cannot say is always counted as working.
     */
    private static boolean running(BlockEntity be) {
        return !(be instanceof Wearing w) || w.isRunning();
    }

    /** Whether the machine's works turn now; null for one that has none. */
    private static Boolean turning(BlockEntity be) {
        return be instanceof Wearing w ? (Boolean) w.isRunning()
                : be instanceof io.github.soundgoodizerfan.feedback.core.rotation.RotationNode n ? (Boolean) (n.getRpm().value() != 0f) : null;
    }

    /** The machine as its twists see it, {@code condition} being what Fury would wear. */
    private static Twist.Works works(ServerLevel level, BlockEntity be, State state, float condition, long period, List<BlockEntity> working) {
        Boolean turning = turning(be);
        long now = level.getGameTime();
        if (turning == null || !turning)
            state.since = -1;
        else if (state.since < 0)
            state.since = now;
        int fellows = 0;
        for (BlockEntity other : working)
            if (other != be && other.getBlockPos().distSqr(be.getBlockPos()) <= FELLOW_REACH * FELLOW_REACH)
                fellows++;
        return new Twist.Works(turning, state.since < 0 ? 0 : now - state.since, fellows, condition, period, level.random);
    }

    /** Settles {@code words} for this read; {@code wear} takes the condition Fury wears (negative: what Temper gives back) of those that act. */
    private static Read read(List<MaterialPerks.Attunement> words, Twist.Works works, boolean running, java.util.function.Consumer<Float> wear) {
        Map<String, Integer> now = new HashMap<>(), still = new HashMap<>(), echo = new HashMap<>();
        float worn = 0f;
        for (MaterialPerks.Attunement word : words) {
            MaterialPerks.Attunement a = Twist.resolve(word, works);
            if (a == null)
                continue;
            boolean stands = a.twists().contains(Twist.STANCE);
            now.merge(a.kind(), a.level(), Integer::sum);
            if (stands)
                still.merge(a.kind(), a.level(), Integer::sum);
            if (a.twists().contains(Twist.ECHO))
                echo.merge(a.kind(), a.level(), Integer::sum);
            if (running || stands)
                worn += (a.twists().contains(Twist.FURY) ? a.level() : 0) - (a.twists().contains(Twist.TEMPER) ? a.level() : 0);
        }
        if (worn != 0f)
            wear.accept(worn * TWIST_WEAR);
        return new Read(now, still, echo);
    }

    private static Map<String, Integer> sum(Map<String, Integer> a, Map<String, Integer> b) {
        if (b.isEmpty())
            return a;
        Map<String, Integer> out = new HashMap<>(a);
        b.forEach((kind, n) -> out.merge(kind, n, Integer::sum));
        return out;
    }

    /** The machine's own condition, or -1 when it has none to wear. */
    private static float condition(BlockEntity be) {
        return be instanceof Weldable w ? w.getCondition() : be instanceof io.github.soundgoodizerfan.feedback.machine.Figured f ? f.figureStore().get("Condition", 1f)
                : be instanceof io.github.soundgoodizerfan.feedback.machine.Mendable m ? m.mendableCondition()
                : be instanceof io.github.soundgoodizerfan.feedback.machine.shaft.ShaftBlockEntity s ? s.getCondition() : be instanceof EngineBlockEntity e ? e.condition() : -1f;
    }

    /** Moves the machine's condition by {@code by}, between the floor Fury stops at and as built; nothing on one that has none. */
    private static void turn(BlockEntity be, float by) {
        float at = condition(be), most = be instanceof Weldable w ? w.maxCondition() : 1f;
        if (at < 0f || by > 0f && at >= most || by < 0f && at <= Twist.MACHINE_FLOOR)
            return;
        float to = Mth.clamp(at + by, Math.min(at, Twist.MACHINE_FLOOR), Math.max(at, most));
        if (be instanceof Weldable w)
            w.weld(to, w.maxCondition());
        else if (be instanceof io.github.soundgoodizerfan.feedback.machine.Figured f)
            f.figureStore().put("Condition", to);
        else if (be instanceof io.github.soundgoodizerfan.feedback.machine.Mendable m)
            m.mend(to - at);
        else if (be instanceof io.github.soundgoodizerfan.feedback.machine.shaft.ShaftBlockEntity s)
            s.mend(to - at);
        else if (be instanceof EngineBlockEntity e)
            e.mend(to - at);
        be.setChanged();
    }

    /** The figures the machine runs on, scaled by what its twisted words are worth now. */
    private static void figures(BlockEntity be, Map<String, Integer> twisted) {
        var store = be instanceof io.github.soundgoodizerfan.feedback.modular.bake.FigureHolder h ? h.figures()
                : be instanceof io.github.soundgoodizerfan.feedback.machine.Figured f ? f.figureStore() : null;
        if (store != null && store.live(MachineKinds.factors(twisted)) && be instanceof io.github.soundgoodizerfan.feedback.core.rotation.RotationNode n)
            n.loadChanged();
    }

    /** An echoing word acts on the creatures once more, if the machine still stands. */
    private static void echo(ServerLevel level, BlockEntity be, BlockPos at, Map<String, Integer> words) {
        if (!words.isEmpty())
            RecallKinds.later(ECHO_TICKS, () -> {
                if (!be.isRemoved()) {
                    creatures(level, at, words);
                    HungerKinds.aura(level, at, words);
                }
            });
    }

    private static void act(ServerLevel level, BlockEntity be, State state, long period, Map<Long, List<BlockPos>> hush,
            java.util.Collection<BlockEntity> all, List<BlockEntity> working) {
        BlockPos pos = be.getBlockPos();
        // Where the machine stands in the world: the same block unless it rides a vehicle, whose blocks sit in a plot far from where it is.
        BlockPos at = BlockPos.containing(dev.ryanhcode.sable.companion.SableCompanion.INSTANCE.projectOutOfSubLevel(level, Vec3.atCenterOf(pos)));
        boolean running = running(be);
        Read read = Read.NONE;
        if (!state.twisted.isEmpty()) {
            read = read(state.twisted, works(level, be, state, condition(be), period, working), running, by -> turn(be, -by));
            state.now = sum(state.plain, read.all());
            figures(be, read.all());
        }
        ItemStack seated = be instanceof Headed h ? h.getHead().get() : ItemStack.EMPTY;
        List<MaterialPerks.Attunement> edge = MaterialPerks.twisted(seated);
        Read headRead = Read.NONE;
        if (!edge.isEmpty()) {
            float sound = seated.getOrDefault(FDataComponents.TOOL_CONDITION.get(), 1f);
            headRead = read(edge, works(level, be, state, sound, period, working), running, by -> {
                float to = Mth.clamp(sound - by, Math.min(sound, Twist.MACHINE_FLOOR), Math.max(sound, seated.getOrDefault(FDataComponents.MAX_CONDITION.get(), 1f)));
                if (to != sound) {
                    seated.set(FDataComponents.TOOL_CONDITION.get(), to);
                    be.setChanged();
                    if (io.github.soundgoodizerfan.feedback.core.FTuning.conditionBand(to) != io.github.soundgoodizerfan.feedback.core.FTuning.conditionBand(sound))
                        level.sendBlockUpdated(pos, be.getBlockState(), be.getBlockState(), 2);
                }
            });
            ((Headed) be).getHead().twisted(headRead.all());
        }
        Map<String, Integer> levels = state.now;
        int mend = levels.getOrDefault("mend", 0);
        if (mend > 0)
            mend(level, be, mend);
        if (be instanceof Headed headed && !headed.getHead().isEmpty())
            mendHead(level, pos, headed.getHead().get());
        int wall = levels.getOrDefault("wall_heat", 0);
        if (wall > 0 && be instanceof io.github.soundgoodizerfan.feedback.machine.crucible.CrucibleBlockEntity c)
            c.wallHeat(wall, c.holdsAnything() && MachineKinds.draw(level, pos, "wall_heat", HEAT_XP_PER_LEVEL * wall), level.getGameTime());
        int cold = levels.getOrDefault("wall_cold", 0);
        if (cold > 0 && be instanceof io.github.soundgoodizerfan.feedback.machine.crucible.CrucibleBlockEntity c)
            c.wallCold(cold, c.holdsAnything() && MachineKinds.draw(level, pos, "wall_cold", HEAT_XP_PER_LEVEL * cold), level.getGameTime());
        ReservoirKinds.absorb(level, be);
        GrudgeKinds.aura(level, be, levels.getOrDefault("grudge", 0));
        // A stopped machine does nothing to what is around it but what a word with Stance does.
        if (!running)
            levels = read.still();
        echo(level, be, at, running ? read.echo() : Map.of());
        int lure = levels.getOrDefault("lure", 0), scare = levels.getOrDefault("scare", 0);
        if (lure + scare > 0 && MachineKinds.draw(level, pos, lure >= scare ? "lure" : "scare", FIELD_XP))
            draw(level, at, lure, scare);
        int grow = levels.getOrDefault("grow", 0), reap = levels.getOrDefault("reap", 0), blight = levels.getOrDefault("blight", 0);
        if (grow + reap + blight > 0 && period % WORK_EVERY == 0 && MachineKinds.draw(level, pos, grow > 0 ? "grow" : reap > 0 ? "reap" : "blight", FIELD_XP))
            crops(level, at, grow, reap, blight);
        int ring = levels.getOrDefault("ring", 0);
        if (ring > 0 && period % RING_EVERY == 0 && MachineKinds.draw(level, pos, "ring", FIELD_XP)) {
            level.gameEvent(null, GameEvent.EXPLODE, Vec3.atCenterOf(at));
            for (Mob mob : level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(at).inflate(RING_PER_LEVEL * ring),
                    m -> m instanceof Enemy && m.getTarget() == null))
                mob.getNavigation().moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 1.0);
        }
        if (levels.getOrDefault("hush", 0) > 0)
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++)
                    hush.computeIfAbsent(ChunkPos.asLong((at.getX() >> 4) + dx, (at.getZ() >> 4) + dz), k -> new ArrayList<>()).add(at);
        creatures(level, at, levels);
        if (be instanceof Headed headed && !headed.getHead().isEmpty()) {
            // A seated head's own kinds are read every time: it can be swapped without the machine being rebuilt.
            Map<String, Integer> head = running ? headed.getHead().levels() : headRead.still();
            echo(level, be, at, running ? headRead.echo() : Map.of());
            creatures(level, at, head);
            HungerKinds.aura(level, at, head);
            if (head.containsKey("pack") || head.containsKey("lone")) {
                int n = 0;
                for (BlockEntity other : all)
                    if (other != be && other.getBlockPos().distSqr(pos) <= PackKinds.MACHINE_RADIUS * PackKinds.MACHINE_RADIUS
                            && (!levelsOf(other).isEmpty() || other instanceof Headed h && !h.getHead().isEmpty()
                                    && !MachineKinds.levels(h.getHead().get()).isEmpty()))
                        n++;
                PackKinds.fellows(be, n);
            }
        }
    }

    /** Ticks a machine's quell or kindle stays on a creature: past the next read. */
    private static final int AURA_HOLD = 60;

    /**
     * Where a machine part meets a creature standing near it: {@code grow} hurts the undead and {@code bane} the arthropods within a few blocks, {@code blight} makes
     * undead nearby lose interest, {@code mark} marks hostiles nearby (they glow and the next blow on one does extra), {@code forget} makes them lose
     * their target, {@code quell} silences them, {@code kindle} opens them to magic and {@code anchor} keeps them from teleporting and holds them now and then.
     */
    private static void creatures(ServerLevel level, BlockPos pos, Map<String, Integer> levels) {
        int bane = levels.getOrDefault("bane", 0), grow = levels.getOrDefault("grow", 0), blight = levels.getOrDefault("blight", 0), mark = levels.getOrDefault("mark", 0);
        int stick = levels.getOrDefault("bed_stick", 0), slick = levels.getOrDefault("bed_slick", 0), keen = levels.getOrDefault("bed_keen", 0),
                pull = levels.getOrDefault("bed_pull", 0);
        int forget = levels.getOrDefault("forget", 0), quell = levels.getOrDefault("quell", 0), kindle = levels.getOrDefault("kindle", 0), anchor = levels.getOrDefault("anchor", 0);
        if (bane + grow + blight + mark + stick + slick + keen + pull + forget + quell + kindle + anchor == 0)
            return;
        var box = new net.minecraft.world.phys.AABB(pos).inflate(CREATURE_REACH);
        // A living part harms the undead near and Bane the arthropods: one read's worth is paid the first time one is near, and a run that cannot pay leaves them be.
        Boolean fed = null;
        for (net.minecraft.world.entity.LivingEntity e : level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, box, x -> x instanceof Enemy)) {
            int harm = (BloomKinds.undead(e) ? grow : 0) + (e.getType().is(net.minecraft.tags.EntityTypeTags.ARTHROPOD) ? bane : 0);
            if (harm > 0) {
                if (fed == null)
                    fed = MachineKinds.draw(level, pos, bane > 0 ? "bane" : "grow", FIELD_XP);
                if (fed)
                    e.hurt(level.damageSources().generic(), BANE_DAMAGE_PER_LEVEL * harm);
            }
            if (blight > 0 && BloomKinds.undead(e) && e instanceof Mob m)
                m.setTarget(null);
            if (mark > 0)
                MarkKinds.mark(e, mark);
            if (forget > 0 && e instanceof Mob m)
                m.setTarget(null);
            if (quell > 0)
                QuellKinds.silence(e, AURA_HOLD);
            if (kindle > 0)
                QuellKinds.kindle(e, kindle, AURA_HOLD);
            if (anchor > 0)
                RecallKinds.plant(e, anchor, false);
            // A placed bed's frame and mattress: sticky sheets hold a hostile creature at its side, slick ones throw it off, a keen frame cuts it, a pulling one reels it in.
            if (stick > 0)
                e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, BED_HOLD_TICKS, 1));
            if (slick > 0)
                e.knockback(BED_SHOVE_PER_LEVEL * slick, pos.getX() + 0.5 - e.getX(), pos.getZ() + 0.5 - e.getZ());
            if (pull > 0)
                e.knockback(BED_SHOVE_PER_LEVEL * pull, e.getX() - pos.getX() - 0.5, e.getZ() - pos.getZ() - 0.5);
            if (keen > 0)
                e.hurt(level.damageSources().generic(), BANE_DAMAGE_PER_LEVEL * keen);
        }
    }

    private static void draw(ServerLevel level, BlockPos pos, int lure, int scare) {
        boolean scares = scare > lure;
        double r = Math.min(LURE_MAX, LURE_PER_LEVEL * Math.max(lure, scare));
        Vec3 at = Vec3.atCenterOf(pos);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(pos).inflate(r),
                m -> m instanceof Animal || (scares && m instanceof Enemy && m.getMaxHealth() <= 20f))) {
            if (mob instanceof TamableAnimal pet && pet.isTame())
                continue;
            if (!scares) {
                if (mob.distanceToSqr(at) > 4)
                    mob.getNavigation().moveTo(at.x, at.y, at.z, 1.0);
            } else if (mob instanceof PathfinderMob pm) {
                Vec3 away = DefaultRandomPos.getPosAway(pm, 8, 4, at);
                if (away != null)
                    mob.getNavigation().moveTo(away.x, away.y, away.z, 1.3);
            }
        }
    }

    private static void crops(ServerLevel level, BlockPos pos, int grow, int reap, int blight) {
        int r = Math.min(CROP_MAX, grow + reap + blight);
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-r, -1, -r), pos.offset(r, 1, r)))
            BloomKinds.work(level, p.immutable(), grow, reap, blight);
    }

    private static void mend(ServerLevel level, BlockEntity be, int mend) {
        float by = mend * MachineKinds.mendPerLevel();
        if (be instanceof Weldable w) {
            if (w.getCondition() < w.maxCondition() && MachineKinds.payMend(level, be.getBlockPos()))
                w.weld(Math.min(w.maxCondition(), w.getCondition() + by), w.maxCondition());
        } else if (be instanceof io.github.soundgoodizerfan.feedback.machine.Figured f) {
            var store = f.figureStore();
            if (store.get("Condition", 1f) < 1f && MachineKinds.payMend(level, be.getBlockPos()))
                store.put("Condition", Math.min(1f, store.get("Condition", 1f) + by));
        } else if (be instanceof io.github.soundgoodizerfan.feedback.machine.Mendable m) {
            if (m.mendableCondition() < 1f && MachineKinds.payMend(level, be.getBlockPos()))
                m.mend(by);
        } else if (be instanceof io.github.soundgoodizerfan.feedback.machine.shaft.ShaftBlockEntity s && s.getCondition() < 1f && MachineKinds.payMend(level, be.getBlockPos()))
            s.mend(by);
        else if (be instanceof EngineBlockEntity e && e.condition() < 1f && MachineKinds.payMend(level, be.getBlockPos()))
            e.mend(by);
    }

    /** A seated head with mend closes its own wear, as a held tool does. */
    private static void mendHead(ServerLevel level, BlockPos pos, ItemStack head) {
        int n = 0;
        for (MaterialPerks.Attunement a : MaterialPerks.attunements(head))
            if (a.kind().equals("mend"))
                n += a.level();
        float c = head.getOrDefault(FDataComponents.TOOL_CONDITION.get(), 1f);
        if (n > 0 && c < 1f && MachineKinds.payMend(level, pos))
            head.set(FDataComponents.TOOL_CONDITION.get(), Mth.clamp(c + n * MachineKinds.mendPerLevel(), 0f, 1f));
    }

    /** Whether a hushing machine stood within reach of {@code at} at its last read. */
    public static boolean hushed(net.minecraft.world.level.Level level, Vec3 at) {
        if (HUSH.isEmpty())
            return false;
        Map<Long, List<BlockPos>> near = HUSH.get(level);
        if (near == null)
            return false;
        List<BlockPos> here = near.get(ChunkPos.asLong(Mth.floor(at.x) >> 4, Mth.floor(at.z) >> 4));
        if (here == null)
            return false;
        for (BlockPos p : here)
            if (Vec3.atCenterOf(p).distanceToSqr(at) <= HUSH_REACH * HUSH_REACH)
                return true;
        return false;
    }
}
