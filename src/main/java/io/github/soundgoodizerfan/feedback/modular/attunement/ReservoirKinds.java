// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.xp.XpStore;
import io.github.soundgoodizerfan.feedback.machine.creative.CreativeXpBlockEntity;
import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import java.util.function.Supplier;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * The runtime kind of the Reservoir effect: {@code reserve}, a part that holds experience as an {@link XpStore},
 * summed over the parts of a tool. Its ceiling is {@link #POINTS_PER_LEVEL} points per attunement level; how many points
 * a level of charge is comes from the part material's {@code Material.xpStore} top level, so a part of a high-level material holds more points per level
 * (progression roadmap L2). It stores and never makes. Charged by sneak-use in the air against the holder's level
 * (the lower level gives to the higher, {@link #TRANSFER} points a use) or sneak-use on a creative XP source (up to the
 * source's level); drawn on by Mend before the holder is, and filled by Tithe before orbs drop ({@link MendKinds}). Not
 * built: heat past the attuning point dumping what is stored, an exact reading of the figure (the tooltip says only how
 * full it is), and the minimum draw level (an attunement on a machine draws only while the reservoir stands at level 1
 * or more; no machine attunement draws yet).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class ReservoirKinds {

    /** Ceiling in points per attunement level (today's capacity). [OPEN] until played */
    private static final int POINTS_PER_LEVEL = 60;
    /** Top level for a part whose material has no {@code Material.xpStore}: invented. */
    private static final float DEFAULT_TOP_LEVEL = 20f;
    /** Points one sneak-use in the air moves between the holder and the part. [OPEN] until played */
    private static final int TRANSFER = 20;

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Feedback.MOD_ID);
    /** The experience points a placed machine's reserve holds; kept on the block entity. */
    private static final Supplier<AttachmentType<Integer>> MACHINE_POINTS = ATTACHMENTS.register("machine_xp",
            () -> AttachmentType.builder(() -> 0).serialize(com.mojang.serialization.Codec.INT).build());

    public static void registerAttachments(IEventBus bus) {
        ATTACHMENTS.register(bus);
    }

    /** Experience points a placed machine holds in its reserve housing. */
    public static int machineStored(BlockEntity be) {
        return MachineAura.levelsOf(be).getOrDefault("reserve", 0) > 0 ? be.getData(MACHINE_POINTS.get()) : 0;
    }

    /** Puts up to {@code points} into the machine's reserve (a ceiling of {@link #POINTS_PER_LEVEL} per level); the points that went. */
    public static int machineAdd(BlockEntity be, int points) {
        int room = MachineAura.levelsOf(be).getOrDefault("reserve", 0) * POINTS_PER_LEVEL - be.getData(MACHINE_POINTS.get());
        int taken = Math.max(0, Math.min(points, room));
        if (taken > 0) {
            be.setData(MACHINE_POINTS.get(), be.getData(MACHINE_POINTS.get()) + taken);
            be.setChanged();
        }
        return taken;
    }

    /** Takes up to {@code points} out of the machine's reserve; the points that came. */
    public static int machineTake(BlockEntity be, int points) {
        int taken = Math.min(points, machineStored(be));
        if (taken > 0) {
            be.setData(MACHINE_POINTS.get(), be.getData(MACHINE_POINTS.get()) - taken);
            be.setChanged();
        }
        return taken;
    }

    /** A reserve housing draws the experience orbs that drift to it, each aura read, up to what it holds. */
    static void absorb(ServerLevel level, BlockEntity be) {
        int spill = MachineAura.levelsOf(be).getOrDefault("spill", 0);
        if (spill > 0)
            // A spilling housing holds none and makes the orbs near it worth more, once each.
            for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, new AABB(be.getBlockPos()).inflate(ORB_REACH))) {
                if (orb.getPersistentData().getBoolean(SPILLED))
                    continue;
                orb.getPersistentData().putBoolean(SPILLED, true);
                int extra = Math.round(orb.getValue() * SPILL_SHARE_PER_LEVEL * spill);
                if (extra > 0)
                    ExperienceOrb.award(level, orb.position(), extra);
            }
        if (MachineAura.levelsOf(be).getOrDefault("reserve", 0) == 0)
            return;
        for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, new AABB(be.getBlockPos()).inflate(ORB_REACH))) {
            int value = orb.getValue(), took = machineAdd(be, value);
            if (took == 0)
                continue;
            orb.discard();
            if (took < value)
                ExperienceOrb.award(level, orb.position(), value - took);
        }
    }

    /** Share of an orb's value a level of spill on a machine adds as a second orb, once per orb. [OPEN] until played */
    private static final float SPILL_SHARE_PER_LEVEL = 0.15f;
    /** Entity data marking an orb a spilling housing has already added to. */
    private static final String SPILLED = "feedback_spilled";

    /** Blocks around a reserve housing whose orbs it draws in. [OPEN] until played */
    private static final double ORB_REACH = 2.5;

    private ReservoirKinds() {
    }

    /** Share of its ceiling a level of xp_bank adds to a reserve. [OPEN] until played */
    private static final float BANK_PER_LEVEL = 0.2f;

    public static void register() {
    }

    /**
     * The tool's container: ceiling from the summed attunement levels, top level the level-weighted mean of the
     * reserve parts' {@code Material.xpStore}. Null when the tool has no Reservoir. Held points are clamped to the ceiling.
     */
    public static XpStore store(ItemStack stack) {
        int levels = 0, bank = 0;
        float top = 0;
        for (MaterialPerks.Attunement a : MaterialPerks.attunements(stack))
            if (a.kind().equals("spill"))
                levels -= a.level(); // Spill, the flip: a spilling part holds none and takes the place of a reserving one.
            else if (a.kind().equals("reserve") || a.kind().equals("xp_bank")) {
                // A vial's Reservoir row is xp_bank: it is a reserve level and raises the ceiling too.
                levels += a.level();
                top += a.level() * a.material().xpStore().map(Material.XpCapacity::topLevel).orElse(DEFAULT_TOP_LEVEL);
                if (a.kind().equals("xp_bank"))
                    bank += a.level();
            }
        if (levels <= 0)
            return null;
        XpStore held = stack.get(FDataComponents.XP_STORE.get());
        // A charged vial holds more: a capacitor's plates around the same store.
        return XpStore.empty(Math.round(levels * POINTS_PER_LEVEL * (1f + BANK_PER_LEVEL * bank)), top / levels).with(held == null ? 0 : held.points());
    }

    /** How full a Reservoir tool is, 0..1; negative when it holds none at all. For the HUD bar. */
    public static float fill(ItemStack stack) {
        XpStore s = store(stack);
        return s == null || s.maxPoints() == 0 ? -1f : s.points() / (float) s.maxPoints();
    }

    public static int stored(ItemStack stack) {
        XpStore s = store(stack);
        return s == null ? 0 : s.points();
    }

    /** Puts up to {@code points} in, no higher than {@code maxLevel}; the points that went. */
    static int add(ItemStack stack, int points, float maxLevel) {
        XpStore s = store(stack);
        if (s == null)
            return 0;
        int room = Math.min(s.maxPoints(), (int) Math.ceil(maxLevel * s.perLevel())) - s.points();
        int taken = Math.max(0, Math.min(points, room));
        if (taken > 0)
            stack.set(FDataComponents.XP_STORE.get(), s.with(s.points() + taken));
        return taken;
    }

    public static int add(ItemStack stack, int points) {
        return add(stack, points, Float.MAX_VALUE);
    }

    /** Takes up to {@code points} out; the points that came. */
    public static int take(ItemStack stack, int points) {
        XpStore s = store(stack);
        int taken = s == null ? 0 : Math.min(points, s.points());
        if (taken > 0)
            stack.set(FDataComponents.XP_STORE.get(), s.with(s.points() - taken));
        return taken;
    }

    private static float level(Player player) {
        return player.experienceLevel + player.experienceProgress;
    }

    @SubscribeEvent
    public static void onUseOnSource(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        if (player.level().isClientSide || !player.isShiftKeyDown() || store(stack) == null
                || !(player.level().getBlockEntity(event.getPos()) instanceof CreativeXpBlockEntity source) || !source.on())
            return;
        int moved = add(stack, source.points(), source.level());
        player.displayClientMessage(Component.translatable(moved > 0 ? "feedback.reservoir.filled" : "feedback.reservoir.full"), true);
        event.setCanceled(true);
    }

    /**
     * Sneak-use on any other XP node on a run: the lower level gives to the higher one, as in the air, at {@link #TRANSFER} points a use.
     * A tool below the run's level draws from it; a tool above it gives back.
     */
    @SubscribeEvent
    public static void onUseOnRun(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        XpStore s = store(stack);
        if (player.level().isClientSide || !player.isShiftKeyDown() || s == null
                || !(player.level().getBlockEntity(event.getPos()) instanceof io.github.soundgoodizerfan.feedback.core.xp.XpNode node)
                || node instanceof CreativeXpBlockEntity || node.network() == null)
            return;
        var run = node.network();
        int moved;
        if (run.level() > s.level()) {
            moved = add(stack, run.draw(Math.min(TRANSFER, s.maxPoints() - s.points())));
        } else {
            int out = take(stack, TRANSFER);
            moved = run.inject(out);
            add(stack, out - moved);
        }
        player.displayClientMessage(Component.translatable(moved > 0 ? "feedback.reservoir.filled" : "feedback.reservoir.full"), true);
        event.setCanceled(true);
    }

    /** Sneak-use in the air: the lower level gives to the higher one, so the two settle toward each other. */
    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        XpStore s = store(stack);
        if (player.level().isClientSide || !player.isShiftKeyDown() || s == null)
            return;
        if (level(player) >= s.level()) {
            int moved = add(stack, (int) Math.min(TRANSFER, io.github.soundgoodizerfan.feedback.modular.research.Researching.points(player)));
            if (moved > 0) {
                player.giveExperiencePoints(-moved);
                player.displayClientMessage(Component.translatable("feedback.reservoir.filled"), true);
            } else
                player.displayClientMessage(Component.translatable("feedback.reservoir.full"), true);
        } else {
            int moved = take(stack, TRANSFER);
            player.giveExperiencePoints(moved);
            player.displayClientMessage(Component.translatable("feedback.reservoir.drawn"), true);
        }
    }
}
