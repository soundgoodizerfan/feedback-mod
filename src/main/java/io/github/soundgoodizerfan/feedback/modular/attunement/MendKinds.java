// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import io.github.soundgoodizerfan.feedback.modular.combat.StrikeSource;
import io.github.soundgoodizerfan.feedback.registry.FWeapons;
import io.github.soundgoodizerfan.feedback.weapon.GunCondition;
import io.github.soundgoodizerfan.feedback.Feedback;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The runtime kinds of the Mend effect. Registers its handlers with
 * {@link AttunementKinds} for the three shared moments, and subscribes to any other event itself, reading a part's
 * attunements through {@link MaterialPerks#attunements}.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class MendKinds {

    /** Ticks between one mend and the next while the stack is held or worn. [OPEN] until played */
    private static final int INTERVAL_TICKS = 40;
    /** Durability points restored per Mend level per mend. [OPEN] until played */
    private static final int REPAIR_PER_LEVEL = 2;
    /** Experience points a mend takes from its holder, when it has anything to repair. [OPEN] until played */
    private static final int XP_COST = 1;

    /** Experience points a level of tithe pays out per kill, and the durability it takes in exchange. [OPEN] until played */
    private static final int TITHE_XP_PER_LEVEL = 3, TITHE_WEAR_PER_LEVEL = 1;

    /** Experience a level of tithe pays for a block mined or a hit taken; one block in this many pays. [OPEN] until played */
    private static final int TITHE_USE_XP = 1, TITHE_BLOCKS = 4;

    /** Bore wear (0 as built, condition floors at 0.6) Mend closes per level per mend, and Tithe adds per level per kill. [OPEN] until played */
    private static final float GUN_REPAIR_PER_LEVEL = 0.0005f, TITHE_GUN_WEAR_PER_LEVEL = 0.002f;

    private MendKinds() {
    }

    /** Held or worn attuned stacks drink the holder's experience to close their wear; no experience, no repair. */
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % INTERVAL_TICKS != 0)
            return;
        java.util.List<ItemStack> carried = new java.util.ArrayList<>();
        for (EquipmentSlot slot : EquipmentSlot.values())
            if (slot.getType() != EquipmentSlot.Type.ANIMAL_ARMOR)
                carried.add(player.getItemBySlot(slot));
        carried.add(io.github.soundgoodizerfan.feedback.modular.part.ModularBackpack.wornStack(player));
        carried.addAll(GearKinds.jewels(player));
        boolean reserved = carried.stream().anyMatch(s -> ReservoirKinds.stored(s) > 0);
        for (ItemStack stack : carried) {
            float boreWear = GunCondition.wear(stack);
            if ((!stack.isDamaged() && boreWear <= 0f) || (io.github.soundgoodizerfan.feedback.modular.research.Researching.points(player) <= 0 && !reserved))
                continue;
            int level = 0;
            for (MaterialPerks.Attunement a : MaterialPerks.attunements(stack))
                if (a.kind().equals("mend"))
                    level += a.level();
            if (level == 0)
                continue;
            // The tool's own reservoir pays first (roster 15), then a reservoir on any other worn piece (a suit's: roadmap X7, the second bus
            // of CB7); the holder only when all are dry.
            if (ReservoirKinds.take(stack, XP_COST) < XP_COST && carried.stream().noneMatch(o -> o != stack && ReservoirKinds.take(o, XP_COST) >= XP_COST))
                player.giveExperiencePoints(-XP_COST);
            stack.setDamageValue(Math.max(0, stack.getDamageValue() - level * REPAIR_PER_LEVEL));
            // A gun has no durability: its bore wear is what Mend closes.
            if (boreWear > 0f)
                stack.set(FWeapons.GUN_WEAR.get(), Math.max(0f, boreWear - level * GUN_REPAIR_PER_LEVEL));
        }
    }

    public static void register() {
    }

    /** Tithe: the item pays out experience for its use, and is worn a little for it. With no wear left to give it pays nothing, so it never breaks the item. */
    private static void tithe(Player owner, ItemStack stack, int xpPerLevel, net.minecraft.world.phys.Vec3 at) {
        int level = TideKinds.level(stack, "tithe", owner);
        // Two points stay: the use itself may still take one.
        if (level == 0 || stack.isDamageableItem() && stack.getDamageValue() + level * TITHE_WEAR_PER_LEVEL > stack.getMaxDamage() - 2)
            return;
        // A reservoir on the same item takes the points before orbs drop.
        int pay = level * xpPerLevel;
        pay -= ReservoirKinds.add(stack, pay);
        if (pay > 0)
            ExperienceOrb.award((ServerLevel) owner.level(), at, pay);
        if (stack.isDamageableItem())
            stack.setDamageValue(stack.getDamageValue() + level * TITHE_WEAR_PER_LEVEL);
        else if (stack.has(FWeapons.GUN_WEAR.get()) || stack.getItem() instanceof io.github.soundgoodizerfan.feedback.weapon.GunItem
                || stack.getItem() instanceof io.github.soundgoodizerfan.feedback.modular.item.ModularLauncher)
            stack.set(FWeapons.GUN_WEAR.get(), GunCondition.wear(stack) + level * TITHE_GUN_WEAR_PER_LEVEL);
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof Player killer && !killer.level().isClientSide)
            tithe(killer, StrikeSource.weapon(killer, event.getSource()), TITHE_XP_PER_LEVEL, event.getEntity().position());
    }

    /** A block the tool is right for, one time in a few. Last, so a break something else forbids pays nothing. */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void onBreak(net.neoforged.neoforge.event.level.BlockEvent.BreakEvent event) {
        Player miner = event.getPlayer();
        if (miner.level().isClientSide || miner.isCreative() || miner.getRandom().nextInt(TITHE_BLOCKS) != 0
                || event.getState().getDestroySpeed(event.getLevel(), event.getPos()) <= 0f || !miner.getMainHandItem().isCorrectToolForDrops(event.getState()))
            return;
        tithe(miner, miner.getMainHandItem(), TITHE_USE_XP, event.getPos().getCenter());
    }

    /** Every worn piece pays for a hit its wearer takes. */
    @SubscribeEvent
    public static void onHurt(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof Player wearer && !wearer.level().isClientSide && event.getNewDamage() > 0f && event.getSource().getEntity() != null
                && event.getSource().getEntity() != wearer)
            for (ItemStack worn : GearKinds.worn(wearer))
                tithe(wearer, worn, TITHE_USE_XP, wearer.position());
    }
}
