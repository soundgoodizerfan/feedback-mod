// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.treatise;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.Awards;
import io.github.soundgoodizerfan.feedback.instrument.Instrument;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringAssembly;
import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringInput;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularFit;
import io.github.soundgoodizerfan.feedback.registry.FCombat;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.PistonEvent;

/**
 * Research by prototype: a gated thing built without its volume ({@link ProofTable}) works badly and wears out, and once it has done its job
 * it is marked proven, which the Engineering Table writes up as the volume. A machine asks {@link #output}, calls {@link #work} while it
 * really works, and {@link #prove} each time it has done the thing or {@link #running} while it keeps doing it: the first proves it, and the rest
 * earn its test notes ({@link Prototype#notes()}), as being caught in a blast does. Items carry the mark as a component, placed blocks in their chunk ({@link PrototypeMarks}).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Prototypes {

    /** Ticks of real work a new prototype has in it (10 minutes). */
    public static final int LIFE = 12000;
    /** The share of its figures a prototype delivers. */
    public static final float OUTPUT = 0.5f;

    private Prototypes() {
    }

    // --- the gate ---------------------------------------------------------------------------------

    /** Whether a maker holding {@code mask} may try {@code need}: the volume under it and every volume of another school it names are held. */
    private static boolean open(int mask, School.Need need) {
        School school = need.school();
        return (need.volume() == 1 || (mask & 1 << school.bit(need.volume() - 1)) != 0) && School.met(mask, school.alsoNeeds(need.volume()));
    }

    /** Whether {@code id} (an item or modular type) may be made under {@code gate} by a maker holding {@code mask}: held, or buildable as a prototype. */
    public static boolean allows(Level level, int mask, ResourceLocation id, String gate) {
        School.Need lacking = null;
        for (School.Need n : School.needs(gate))
            if ((mask & 1 << n.school().bit(n.volume())) == 0) {
                if (lacking != null)
                    return false; // one volume is proven at a time
                lacking = n;
            }
        if (lacking == null)
            return true;
        if (!open(mask, lacking))
            return false;
        for (ProofTable.Proof proof : ProofTable.get().entries(level))
            if (School.need(proof.volume()) == 1 << lacking.school().bit(lacking.volume()) && proof.parts().contains(id))
                return true;
        return false;
    }

    /** A prototype the Engineering Table offers, and the volume it lacks. */
    public record Offer(EngineeringAssembly.Plan plan, School.Need lacking) {
    }

    /**
     * What the table offers a maker whose slots were refused for a volume: the same craft as a prototype, when its result is in that volume's
     * proof set, or null. Only the table's own menu asks, so no machine or villager ever makes one.
     */
    public static Offer offer(Level level, EngineeringInput input, ItemStack blueprint) {
        int mask = input.known() | Treatises.mask(input.binder());
        for (ProofTable.Proof proof : ProofTable.get().entries(level)) {
            List<School.Need> needs = School.needs(proof.volume());
            if (needs.isEmpty())
                continue;
            School.Need need = needs.get(0);
            int bit = 1 << need.school().bit(need.volume());
            if ((mask & bit) != 0 || !open(mask, need))
                continue;
            EngineeringAssembly.Plan made = building(proof.volume(), () -> EngineeringAssembly.plan(level, knowing(input, bit), blueprint, -1f, true));
            if (!made.ok() || !proof.parts().contains(id(made.result())))
                continue;
            GearBuild build = ModularStacks.build(made.result());
            PrototypeDesign design = build == null ? null : proof.designs().get(build.type());
            if (design != null && !design.matches(build, GearData.on(level)))
                return new Offer(new EngineeringAssembly.Plan(EngineeringAssembly.DESIGN, ItemStack.EMPTY, EngineeringAssembly.Plan.NONE.take()), need);
            List<ItemStack> spent = build != null ? List.of()
                    : input.grid().stream().filter(s -> !s.isEmpty()).map(s -> s.copyWithCount(1)).toList();
            ItemStack out = stamp(made.result().copy(), proof.volume(), spent);
            return new Offer(new EngineeringAssembly.Plan(EngineeringAssembly.OK, out, (in, player) -> building(proof.volume(), () -> {
                made.take().accept(knowing(in, bit), player);
                return null;
            })), need);
        }
        return null;
    }

    /** The volume of the prototype being planned or taken on this thread, else null. */
    private static final ThreadLocal<String> BUILDING = new ThreadLocal<>();

    private static <T> T building(String volume, java.util.function.Supplier<T> work) {
        BUILDING.set(volume);
        try {
            return work.get();
        } finally {
            BUILDING.remove();
        }
    }

    /**
     * Whether a recipe may take {@code stack} as an ingredient: never a prototype, but in another prototype of the same volume (an electric
     * controller's memory board), since that comes out a prototype too.
     */
    public static boolean ingredient(ItemStack stack) {
        Prototype p = of(stack);
        return p == null || !stack.is(FModular.SPENT_PROTOTYPE.get()) && p.volume().equals(BUILDING.get());
    }

    /** Whether {@code stack} is no modular prototype, or one still built to its design. */
    public static boolean toDesign(ItemStack stack) {
        Prototype p = of(stack);
        GearBuild build = p == null ? null : ModularStacks.build(stack);
        if (build == null)
            return true;
        for (ProofTable.Proof proof : ProofTable.get().entries())
            if (proof.volume().equals(p.volume()) && proof.designs().containsKey(build.type()))
                return proof.designs().get(build.type()).matches(build, GearData.known());
        return true;
    }

    /** The one design of {@code type} a maker holding {@code mask} may build or draw it to, or null when they hold its volume (any design). */
    public static PrototypeDesign design(Level level, int mask, ResourceLocation type) {
        for (ProofTable.Proof proof : ProofTable.get().entries(level)) {
            PrototypeDesign design = proof.designs().get(type);
            if (design != null && (mask & School.need(proof.volume())) == 0)
                return design;
        }
        return null;
    }

    private static EngineeringInput knowing(EngineeringInput in, int bit) {
        return new EngineeringInput(in.grid(), in.tools(), in.fasteners(), in.binder(), in.known() | bit, in.notes());
    }

    private static ResourceLocation id(ItemStack stack) {
        GearBuild build = ModularStacks.build(stack);
        return build != null ? build.type() : BuiltInRegistries.ITEM.getKey(stack.getItem());
    }

    /** Marks a fresh build; a modular one starts at the worst fit. */
    static ItemStack stamp(ItemStack out, String volume, List<ItemStack> spent) {
        out.set(FModular.PROTOTYPE.get(), new Prototype(volume, LIFE, spent));
        GearBuild build = ModularStacks.build(out);
        if (build != null) {
            ModularFit.Fit fit = new ModularFit.Fit(ModularTuning.FIT_MIN, ModularTuning.HEAD_MIN, false);
            out.set(FModular.FIT.get(), fit);
            ModularFit.start(out, fit);
            GearType type = GearData.known().types().get(build.type());
            if (type != null)
                ModularFit.machineStart(out, type, new ModularFit.Start(0, 0f));
            ModularStacks.rebake(out);
        }
        return out;
    }

    // --- reading ------------------------------------------------------------------------------------

    public static Prototype of(ItemStack stack) {
        return stack.get(FModular.PROTOTYPE.get());
    }

    public static boolean is(ItemStack stack) {
        return stack.has(FModular.PROTOTYPE.get());
    }

    /** Whether the Engineering Table's Treatise tab treats {@code stack} as something to write up once proven: a prototype or a first die. */
    public static boolean isProvable(ItemStack stack) {
        return is(stack) || stack.has(FModular.DIE_PROOF.get());
    }

    /** The volume {@code stack} has proven and can be written up as: a proven prototype's or a first die's, else null. */
    public static String provenVolume(ItemStack stack) {
        Prototype p = of(stack);
        if (p != null)
            return p.proven() ? p.volume() : null;
        return stack.get(FModular.DIE_PROOF.get());
    }

    private static PrototypeMarks.Placed placed(Level level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        if (!chunk.hasData(FCombat.PROTOTYPES))
            return null;
        PrototypeMarks.Placed p = chunk.getData(FCombat.PROTOTYPES).at.get(pos.asLong());
        return p != null && level.getBlockState(pos).is(p.block) ? p : null;
    }

    /** The mark of the block at {@code pos}, or null. Either side. */
    public static Prototype at(Level level, BlockPos pos) {
        PrototypeMarks.Placed p = placed(level, pos);
        return p == null ? null : p.mark();
    }

    public static boolean is(Level level, BlockPos pos) {
        return placed(level, pos) != null;
    }

    /** What to multiply the block's output by. */
    public static float output(Level level, BlockPos pos) {
        return is(level, pos) ? OUTPUT : 1f;
    }

    /** What to multiply the item's output by. */
    public static float output(ItemStack stack) {
        return is(stack) ? OUTPUT : 1f;
    }

    // --- placed marks -------------------------------------------------------------------------------

    /** Carries {@code from}'s mark, or its lack of one, to the block now at {@code pos}. Server side. */
    public static void place(Level level, BlockPos pos, ItemStack from) {
        place(level, pos, of(from));
    }

    /** As {@link #place(Level, BlockPos, ItemStack)} for a mark already read off. */
    public static void place(Level level, BlockPos pos, Prototype mark) {
        set(level, pos, level.getBlockState(pos).getBlock(), mark);
    }

    /** Sets the mark and shows it on the block standing there. */
    private static void set(Level level, BlockPos pos, Block block, Prototype mark) {
        note(level, pos, block, mark);
        BlockState state = level.getBlockState(pos);
        if (state.hasProperty(PrototypeLook.PROTOTYPE) && state.getValue(PrototypeLook.PROTOTYPE) != (mark != null))
            level.setBlock(pos, state.setValue(PrototypeLook.PROTOTYPE, mark != null), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    /** Sets the mark alone: for blocks about to move, whose state goes with them. */
    private static void note(Level level, BlockPos pos, Block block, Prototype mark) {
        LevelChunk chunk = level.getChunkAt(pos);
        if (mark != null)
            chunk.getData(FCombat.PROTOTYPES).at.put(pos.asLong(), new PrototypeMarks.Placed(block, mark));
        else if (!chunk.hasData(FCombat.PROTOTYPES) || chunk.getData(FCombat.PROTOTYPES).at.remove(pos.asLong()) == null)
            return;
        chunk.setUnsaved(true);
        chunk.syncData(FCombat.PROTOTYPES);
    }

    public static void clear(Level level, BlockPos pos) {
        set(level, pos, null, null);
    }

    /** Takes the marks of blocks just moved (a body assembled or put back) to where {@code to} says each went in {@code into}. */
    public static void moved(ServerLevel from, ServerLevel into, Iterable<BlockPos> blocks, java.util.function.UnaryOperator<BlockPos> to) {
        // lift every mark before setting any down: a turned body can move into its own places
        List<BlockPos> at = new ArrayList<>();
        List<PrototypeMarks.Placed> marks = new ArrayList<>();
        for (BlockPos pos : blocks) {
            LevelChunk chunk = from.getChunkAt(pos);
            PrototypeMarks.Placed p = chunk.hasData(FCombat.PROTOTYPES) ? chunk.getData(FCombat.PROTOTYPES).at.get(pos.asLong()) : null;
            // the block has already left, so the mark is matched against where it arrived
            if (p == null || !into.getBlockState(to.apply(pos)).is(p.block))
                continue;
            at.add(pos.immutable());
            marks.add(p);
        }
        at.forEach(pos -> clear(from, pos));
        for (int i = 0; i < at.size(); i++)
            set(into, to.apply(at.get(i)), marks.get(i).block, marks.get(i).mark());
    }

    // --- working and proving ------------------------------------------------------------------------

    /**
     * Spends {@code ticks} of the placed prototype's life; call only for ticks it really worked. When spent the block breaks and says why.
     *
     * @return whether it broke (the block is gone).
     */
    public static boolean work(ServerLevel level, BlockPos pos, int ticks) {
        PrototypeMarks.Placed p = placed(level, pos);
        if (p == null)
            return false;
        int before = wear(p.life);
        p.life -= ticks;
        level.getChunkAt(pos).setUnsaved(true);
        if (p.life > 0) {
            if (wear(p.life) != before)
                level.getChunkAt(pos).syncData(FCombat.PROTOTYPES);
            return false;
        }
        clear(level, pos);
        level.destroyBlock(pos, false);
        gaveOut(level, pos, p.volume);
        return true;
    }

    /** As {@link #work(ServerLevel, BlockPos, int)} for an item at work near {@code near}: when spent, one of the stack is gone. */
    public static boolean work(ServerLevel level, BlockPos near, ItemStack stack, int ticks) {
        Prototype p = of(stack);
        if (p == null)
            return false;
        if (p.life() > ticks) {
            stack.set(FModular.PROTOTYPE.get(), p.withLife(p.life() - ticks));
            return false;
        }
        stack.set(FModular.PROTOTYPE.get(), new Prototype(p.volume(), LIFE, p.spent())); // the rest of a stack is unused
        stack.shrink(1);
        gaveOut(level, near, p.volume());
        return true;
    }

    private static void gaveOut(ServerLevel level, BlockPos pos, String volume) {
        for (ServerPlayer player : Awards.playersNear(level, pos))
            player.displayClientMessage(Component.translatable("message.feedback.prototype.gave_out", title(volume)), false);
    }

    private static Component title(String volume) {
        List<School.Need> needs = School.needs(volume);
        return needs.isEmpty() ? Component.literal(volume) : Component.translatable(needs.get(0).school().itemKey(needs.get(0).volume()));
    }

    /** How worn one with {@code life} left is: 0 hardly to 3 about to give out. */
    public static int wear(int life) {
        return Math.max(0, Math.min(3, (LIFE - life) * 4 / LIFE));
    }

    /** The placed prototype at {@code pos} has done its job once: it is proven, or counts one more towards its test notes. */
    public static void prove(ServerLevel level, BlockPos pos) {
        PrototypeMarks.Placed p = placed(level, pos);
        if (p != null)
            update(level, pos, p, p.proven ? again(level, pos, p.mark(), 0) : prove(level, pos, p.mark()));
    }

    /** The placed prototype at {@code pos} has been doing a job that has no end for {@code ticks} more: every {@link ModularTuning#PROTOTYPE_JOB_TICKS} count as one. */
    public static void running(ServerLevel level, BlockPos pos, int ticks) {
        PrototypeMarks.Placed p = placed(level, pos);
        if (p != null)
            update(level, pos, p, p.proven ? again(level, pos, p.mark(), ticks) : prove(level, pos, p.mark()));
    }

    private static void update(ServerLevel level, BlockPos pos, PrototypeMarks.Placed p, Prototype now) {
        boolean shown = p.proven != now.proven() || p.jobs != now.jobs();
        if (!shown && p.ran == now.ran())
            return;
        p.take(now);
        LevelChunk chunk = level.getChunkAt(pos);
        chunk.setUnsaved(true);
        if (shown)
            chunk.syncData(FCombat.PROTOTYPES);
    }

    /** A proven mark after one job more, or after {@code ticks} of a running one; players near are told of a new test note. */
    private static Prototype again(ServerLevel level, BlockPos pos, Prototype mark, int ticks) {
        if (mark.jobs() >= Prototype.MAX_JOBS)
            return mark;
        Prototype now = ticks > 0 ? mark.withRun(ticks) : mark.withJob();
        if (now.notes() > mark.notes())
            for (ServerPlayer player : Awards.playersNear(level, pos))
                player.displayClientMessage(Component.translatable("message.feedback.prototype.note", now.notes(), Prototype.MAX_NOTES), false);
        return now;
    }

    /**
     * Proves and works the placed prototype at {@code pos} on the server's next task, for a caller walking a list its breaking would change.
     */
    public static void later(ServerLevel level, BlockPos pos, int ticks) {
        var server = level.getServer();
        server.tell(new TickTask(server.getTickCount(), () -> {
            running(level, pos, ticks);
            work(level, pos, ticks);
        }));
    }

    /** The item has done its job once at {@code pos}: it is proven, or counts one more towards its test notes. */
    public static void prove(ServerLevel level, BlockPos pos, ItemStack stack) {
        Prototype p = of(stack);
        if (p != null)
            stack.set(FModular.PROTOTYPE.get(), p.proven() ? again(level, pos, p, 0) : prove(level, pos, p));
    }

    /**
     * The proven form of {@code mark}, telling the players near {@code pos} the first time. For a caller whose block or item is already gone;
     * others use the two above.
     */
    public static Prototype prove(ServerLevel level, BlockPos pos, Prototype mark) {
        if (mark.proven())
            return mark;
        announce(level, pos, "message.feedback.prototype.proven", mark.volume());
        return mark.asProven();
    }

    /** Tells the players near {@code pos} that something there is ready to be written up as {@code volume}. */
    public static void announce(ServerLevel level, BlockPos pos, String key, String volume) {
        for (ServerPlayer player : Awards.playersNear(level, pos))
            player.displayClientMessage(Component.translatable(key, title(volume)), false);
    }

    /** Leaves the wreck of a proven explosive prototype at {@code at}. Call after its blast, which would otherwise destroy it. */
    public static void wreck(ServerLevel level, Vec3 at, Prototype mark) {
        ItemStack stack = new ItemStack(FModular.SPENT_PROTOTYPE.get());
        stack.set(FModular.PROTOTYPE.get(), mark);
        level.addFreshEntity(new ItemEntity(level, at.x, at.y, at.z, stack));
    }

    /** Whether the blast now running broke a block, while {@link #breaks} is listening. */
    private static boolean broke;

    /** Runs {@code blast} and says whether its explosions broke anything. Server thread. */
    public static boolean breaks(Runnable blast) {
        broke = false;
        blast.run();
        return broke;
    }

    // --- events ---------------------------------------------------------------------------------------

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof Player player) || !(event.getLevel() instanceof ServerLevel level))
            return;
        Block block = event.getPlacedBlock().getBlock();
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = player.getItemInHand(hand);
            if (!(held.getItem() instanceof BlockItem item) || item.getBlock() != block)
                continue;
            if (event instanceof BlockEvent.EntityMultiPlaceEvent many)
                for (BlockSnapshot s : many.getReplacedBlockSnapshots())
                    place(level, s.getPos(), held);
            else
                place(level, event.getPos(), held);
            return;
        }
    }

    @SubscribeEvent
    public static void onDrops(BlockDropsEvent event) {
        ServerLevel level = event.getLevel();
        LevelChunk chunk = level.getChunkAt(event.getPos());
        if (!chunk.hasData(FCombat.PROTOTYPES))
            return;
        // the block may be gone already, so it is matched against the event's state, not the level's
        PrototypeMarks.Placed p = chunk.getData(FCombat.PROTOTYPES).at.get(event.getPos().asLong());
        if (p == null || !event.getState().is(p.block))
            return;
        for (ItemEntity drop : event.getDrops())
            if (drop.getItem().is(p.block.asItem())) {
                ItemStack marked = drop.getItem().copy();
                marked.set(FModular.PROTOTYPE.get(), p.mark());
                drop.setItem(marked);
                break;
            }
        clear(level, event.getPos());
    }

    /**
     * What a blast does to prototypes. A proven one it catches counts it as a job done, for a share of its life. A blast's own drops skip
     * {@link BlockDropsEvent} and would come out clean, so a placed one it breaks is broken the ordinary way first.
     */
    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        var blast = event.getExplosion();
        // a wind charge's burst only pushes
        if (!(event.getLevel() instanceof ServerLevel level) || blast.getBlockInteraction() == net.minecraft.world.level.Explosion.BlockInteraction.TRIGGER_BLOCK)
            return;
        List<BlockPos> marked = new ArrayList<>();
        if (blast.interactsWithBlocks())
            for (BlockPos pos : event.getAffectedBlocks()) {
                BlockState state = level.getBlockState(pos);
                if (state.isAir())
                    continue;
                broke = true;
                if (is(level, pos) && state.canDropFromExplosion(level, pos, blast))
                    marked.add(pos);
            }
        event.getAffectedBlocks().removeAll(marked);
        for (BlockPos pos : caught(level, event.getAffectedBlocks(), marked))
            blasted(level, pos);
        for (BlockPos pos : marked)
            if (is(level, pos)) // it may have given out
                level.destroyBlock(pos, true);
        event.getAffectedEntities().removeIf(e -> blasted(level, blast, e));
    }

    /** The placed proven prototypes a blast reaches: in it, or with a face against a place it is in (one too hard to break). */
    private static List<BlockPos> caught(ServerLevel level, List<BlockPos> reached, List<BlockPos> broken) {
        List<BlockPos> out = new ArrayList<>(broken);
        if (reached.isEmpty())
            return out;
        int x0 = Integer.MAX_VALUE, z0 = x0, x1 = Integer.MIN_VALUE, z1 = x1;
        for (BlockPos pos : reached) {
            x0 = Math.min(x0, pos.getX() - 1);
            x1 = Math.max(x1, pos.getX() + 1);
            z0 = Math.min(z0, pos.getZ() - 1);
            z1 = Math.max(z1, pos.getZ() + 1);
        }
        java.util.Set<BlockPos> in = null; // most blasts are nowhere near a prototype
        for (int cx = x0 >> 4; cx <= x1 >> 4; cx++)
            for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null || !chunk.hasData(FCombat.PROTOTYPES))
                    continue;
                if (in == null)
                    in = new java.util.HashSet<>(reached);
                for (long key : chunk.getData(FCombat.PROTOTYPES).at.keySet()) {
                    BlockPos pos = BlockPos.of(key);
                    boolean near = in.contains(pos);
                    for (Direction side : Direction.values())
                        near |= in.contains(pos.relative(side));
                    if (near && !broken.contains(pos))
                        out.add(pos);
                }
            }
        return out;
    }

    private static int blastWear() {
        return Math.round(LIFE * ModularTuning.PROTOTYPE_BLAST_WEAR);
    }

    /** The placed prototype at {@code pos} was in a blast. */
    private static void blasted(ServerLevel level, BlockPos pos) {
        PrototypeMarks.Placed p = placed(level, pos);
        if (p == null || !p.proven)
            return;
        prove(level, pos);
        work(level, pos, blastWear());
    }

    /** Whether {@code e} is a proven prototype on the ground that came through the blast, thrown but whole. A robot counts it and takes the harm as well. */
    private static boolean blasted(ServerLevel level, net.minecraft.world.level.Explosion blast, net.minecraft.world.entity.Entity e) {
        ItemStack stack = e instanceof ItemEntity item ? item.getItem()
                : e instanceof io.github.soundgoodizerfan.feedback.robot.RobotEntity robot ? robot.design() : ItemStack.EMPTY;
        Prototype mark = of(stack);
        if (mark == null || !mark.proven())
            return false;
        double far = Math.sqrt(e.distanceToSqr(blast.center())) / (blast.radius() * 2f);
        float seen = far > 1.0 ? 0f : net.minecraft.world.level.Explosion.getSeenPercent(blast.center(), e);
        if (seen <= 0f)
            return false;
        if (!(e instanceof ItemEntity item)) {
            prove(level, e.blockPosition(), stack);
            Prototype now = of(stack);
            stack.set(FModular.PROTOTYPE.get(), now.withLife(Math.max(1, now.life() - blastWear())));
            return false;
        }
        // a new stack, so the item on the ground tells its watchers
        ItemStack after = stack.copy();
        prove(level, e.blockPosition(), after);
        if (!after.is(FModular.SPENT_PROTOTYPE.get()))
            work(level, e.blockPosition(), after, blastWear());
        if (after.isEmpty())
            item.discard();
        else
            item.setItem(after);
        Vec3 away = e.position().add(0, 0.25, 0).subtract(blast.center()).normalize().scale((1.0 - far) * seen);
        e.setDeltaMovement(e.getDeltaMovement().add(away));
        e.hasImpulse = true;
        return true;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPiston(PistonEvent.Pre event) {
        if (!(event.getLevel() instanceof ServerLevel level))
            return;
        var moving = event.getStructureHelper();
        if (moving == null || !moving.resolve())
            return;
        Direction way = event.getPistonMoveType().isExtend ? event.getDirection() : event.getDirection().getOpposite();
        // lift every mark before setting any down: a pushed row moves into its own places
        List<BlockPos> from = new ArrayList<>();
        List<PrototypeMarks.Placed> marks = new ArrayList<>();
        for (BlockPos pos : moving.getToPush()) {
            PrototypeMarks.Placed p = placed(level, pos);
            if (p != null) {
                from.add(pos);
                marks.add(p);
            }
        }
        from.forEach(pos -> note(level, pos, null, null));
        for (int i = 0; i < from.size(); i++)
            note(level, from.get(i).relative(way), marks.get(i).block, marks.get(i).mark());
    }

    /** No instrument reads a prototype: its figures are not known to anyone. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMeasure(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getItemStack().getItem() instanceof Instrument) || !is(event.getLevel(), event.getPos()))
            return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (!event.getLevel().isClientSide)
            event.getEntity().displayClientMessage(Component.translatable("message.feedback.prototype.unknown"), true);
    }

    // --- in words -------------------------------------------------------------------------------------

    /** The lines a proven prototype's tooltips add: its test notes, and how worn it is unless it is a wreck, which wears no more. */
    public static List<Component> lines(Prototype mark, boolean wreck) {
        List<Component> out = new ArrayList<>();
        if (mark.proven())
            out.add(mark.notes() >= Prototype.MAX_NOTES ? Component.translatable("feedback.prototype.notes.all", Prototype.MAX_NOTES)
                    : Component.translatable(mark.toNext() == 1 ? "feedback.prototype.notes.one" : "feedback.prototype.notes", mark.notes(), Prototype.MAX_NOTES, mark.toNext()));
        if (!wreck)
            out.add(Component.translatable("feedback.prototype.wear." + wear(mark.life())));
        return out;
    }
}
