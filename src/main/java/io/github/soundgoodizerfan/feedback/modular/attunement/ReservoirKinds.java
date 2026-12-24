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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import io.github.soundgoodizerfan.feedback.modular.combat.StrikeSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * The runtime kinds of Spill and Reservoir. {@code leak}, {@code leak_attacker} and {@code leak_wielder} let experience go ({@link #leak},
 * {@link #spillFrom}); {@code bank} and {@code bank_attacker} take it from who is struck or strikes ({@link #bank}) into the part's own store. {@code reserve}, a part that holds experience as an {@link XpStore},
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
            for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, new AABB(be.getBlockPos()).inflate(ORB_REACH), o -> !leaked(o))) {
                if (orb.getPersistentData().getBoolean(SPILLED))
                    continue;
                orb.getPersistentData().putBoolean(SPILLED, true);
                int extra = Math.round(orb.getValue() * SPILL_SHARE_PER_LEVEL * spill);
                if (extra <= 0)
                    continue;
                ExperienceOrb more = new ExperienceOrb(level, orb.getX(), orb.getY(), orb.getZ(), extra);
                more.getPersistentData().putBoolean(SPILLED, true);
                level.addFreshEntity(more);
            }
        if (MachineAura.levelsOf(be).getOrDefault("reserve", 0) == 0)
            return;
        for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, new AABB(be.getBlockPos()).inflate(ORB_REACH), o -> !leaked(o))) {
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

    /** Experience a level of leak spills from a struck player and the mana with it, and the ticks a leaked orb lies there. [OPEN] until played */
    private static final int LEAK_XP = 2, LEAK_MANA = 10, LEAK_TICKS = 200;
    /** Share a level of leak adds to what a struck creature or a broken ore drops, and the most; ticks between a holder's own leaks. [OPEN] until played */
    private static final float LEAK_SHARE = 0.2f, LEAK_CAP = 1f;
    private static final int LEAK_EVERY = 100;
    /** Experience a level of bank takes a blow, and the share of a kill's or an ore's it takes in, to the most. [OPEN] until played */
    private static final int BANK_XP = 1;
    private static final float BANK_SHARE = 0.25f;
    private static final String LEAKING = "feedback_leaking", BANKED = "feedback_banked", REWARD = "feedback_bank_reward", LEAKED_FROM = "feedback_leaked_from";

    public static void register() {
        AttunementKinds.onStrike("leak", (event, a) -> leak(event.getEntity(), a.level()));
        AttunementKinds.onStruck("leak_attacker", (attacker, a) -> leak(attacker, a.level()));
        AttunementKinds.onStrike("bank", (event, a) -> {
            if (event.getSource().getEntity() instanceof LivingEntity wielder)
                bank(event.getEntity(), wielder, java.util.List.of(StrikeSource.weapon(wielder, event.getSource())), a.level());
        });
        AttunementKinds.onAnswer("bank_attacker", (attacker, wearer, a) -> bank(attacker, wearer, GearKinds.worn(wearer), a.level()));
    }

    /** A leaking player drops some experience and mana; any other creature drops more when it dies. */
    private static void leak(LivingEntity body, int level) {
        if (body instanceof Player p) {
            spillFrom(p, LEAK_XP * level);
            // The pool is all or nothing, so a nearly empty one is asked for less.
            for (int mana = LEAK_MANA * level; mana > 0 && !io.github.soundgoodizerfan.feedback.compat.JewelMana.spend(p, mana, true);)
                mana /= 2;
        } else if (body.getPersistentData().getInt(LEAKING) < level) {
            body.getPersistentData().putInt(LEAKING, level);
        }
    }

    /** Drops {@code points} of the player's own as an orb they cannot take back, which is gone in a while. */
    private static void spillFrom(Player p, int points) {
        int n = (int) Math.min(points, io.github.soundgoodizerfan.feedback.modular.research.Researching.points(p));
        if (n <= 0)
            return;
        p.giveExperiencePoints(-n);
        ExperienceOrb orb = new ExperienceOrb(p.level(), p.getX(), p.getY() + 0.5, p.getZ(), n);
        orb.getPersistentData().putUUID(LEAKED_FROM, p.getUUID());
        p.level().addFreshEntity(orb);
        RecallKinds.later(LEAK_TICKS, orb::discard);
    }

    /** Whether {@code orb} leaked out of a player: no store takes it in. */
    public static boolean leaked(ExperienceOrb orb) {
        return orb.getPersistentData().hasUUID(LEAKED_FROM);
    }

    /** A leaked orb saved with its chunk has outlived its moment. */
    @SubscribeEvent
    public static void onLoad(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity() instanceof ExperienceOrb orb && leaked(orb))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onPickup(net.neoforged.neoforge.event.entity.player.PlayerXpEvent.PickupXp event) {
        var data = event.getOrb().getPersistentData();
        if (data.hasUUID(LEAKED_FROM) && data.getUUID(LEAKED_FROM).equals(event.getEntity().getUUID()))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLeak(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
        Player p = event.getEntity();
        if (p.level().isClientSide || p.tickCount % LEAK_EVERY != 0 || p.isCreative() || p.isSpectator())
            return;
        int level = TideKinds.carried(p, "leak_wielder");
        if (level > 0)
            spillFrom(p, level);
    }

    /** Takes experience out of {@code body} into the first of {@code stores} with room: a player's own, or what a creature would have dropped. */
    private static void bank(LivingEntity body, LivingEntity by, java.util.List<ItemStack> stores, int level) {
        boolean player = body instanceof Player;
        int banked = body.getPersistentData().getInt(BANKED);
        int left = (int) Math.min(BANK_XP * level, player ? io.github.soundgoodizerfan.feedback.modular.research.Researching.points((Player) body)
                : reward(body, by) - banked);
        int took = 0;
        for (ItemStack store : stores)
            if (left > took)
                took += add(store, left - took);
        if (took <= 0)
            return;
        if (player)
            ((Player) body).giveExperiencePoints(-took);
        else
            body.getPersistentData().putInt(BANKED, banked + took);
    }

    /** What {@code body} is worth, rolled once and kept, so a blow never banks more than its death pays out. Nothing for one that would drop none. */
    private static int reward(LivingEntity body, LivingEntity by) {
        if (!body.shouldDropExperience() || !body.level().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBLOOT))
            return 0;
        var data = body.getPersistentData();
        if (!data.contains(REWARD))
            data.putInt(REWARD, body.getExperienceReward((ServerLevel) body.level(), by));
        return data.getInt(REWARD);
    }

    /** What is left of {@code dropped} once the tool in {@code killer}'s hand has banked its share. */
    private static int afterBank(Player killer, int dropped) {
        ItemStack held = killer.getMainHandItem();
        int level = TideKinds.level(held, "bank", killer);
        return level == 0 ? dropped : dropped - add(held, Math.round(dropped * Math.min(1f, BANK_SHARE * level)));
    }

    private static int swell(int dropped, int leak) {
        return Math.round(dropped * (1f + Math.min(LEAK_CAP, LEAK_SHARE * leak)));
    }

    /** Before the readers that take a share of the drop, so they see what is truly left. */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGH)
    public static void onKill(net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent event) {
        var data = event.getEntity().getPersistentData();
        // The reward a blow banked from stands in for the fresh roll.
        int paid = data.contains(REWARD) ? data.getInt(REWARD) - event.getOriginalExperience() - data.getInt(BANKED) : 0;
        int dropped = swell(Math.max(0, event.getDroppedExperience() + paid), data.getInt(LEAKING));
        event.setDroppedExperience(event.getAttackingPlayer() == null ? dropped : afterBank(event.getAttackingPlayer(), dropped));
    }

    @SubscribeEvent
    public static void onOre(net.neoforged.neoforge.event.level.BlockDropsEvent event) {
        if (event.getDroppedExperience() > 0 && event.getBreaker() instanceof Player p)
            event.setDroppedExperience(afterBank(p, swell(event.getDroppedExperience(), TideKinds.level(p.getMainHandItem(), "leak", p))));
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
            else if (a.kind().equals("reserve") || a.kind().equals("bank") || a.kind().equals("bank_attacker") || a.kind().equals("xp_bank")) {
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
