// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import io.github.soundgoodizerfan.feedback.modular.combat.StrikeSource;
import io.github.soundgoodizerfan.feedback.Feedback;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * The runtime kinds of the Yield effect. {@code fortune} (Looting and Fortune): a
 * head gets more out of whatever it breaks or kills. {@code intact} (Silk Touch, the mirror): the block comes out whole.
 * Both subscribe to the drop events themselves and read a part's attunements through {@link MaterialPerks#attunements}.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class YieldKinds {

    /** Chance per fortune level that each drop is doubled, capped at 1. Per-level, not a table. [OPEN] until played. */
    private static final float CHANCE_PER_LEVEL = 0.25f;

    /** Extra experience share per level of scavenge (worn) or spill (worn or held) on an orb picked up, its cap, and the most forget can take off. [OPEN] until played. */
    private static final float SCAVENGE_PER_LEVEL = 0.2f, SPILL_PER_LEVEL = 0.15f;
    private static final float SCAVENGE_CAP = 1.0f, FORGET_CAP = 0.8f;

    private YieldKinds() {
    }

    /** Worn parts add a share of each orb picked up (random rounding, so small orbs still pay on average). */
    @SubscribeEvent
    public static void onXp(net.neoforged.neoforge.event.entity.player.PlayerXpEvent.PickupXp event) {
        Player player = event.getEntity();
        if (player.level().isClientSide)
            return;
        // Scavenge and spill add to an orb, forget takes from it; a net loss gives the player the smaller amount and spends the orb.
        int scavenge = 0, forget = 0, spill = level(player.getMainHandItem(), "spill");
        for (ItemStack worn : GearKinds.worn(player))
            if (!worn.isEmpty()) {
                scavenge += level(worn, "scavenge");
                forget += level(worn, "forget");
                spill += level(worn, "spill");
            }
        if (scavenge + forget + spill == 0)
            return;
        float share = Math.max(-FORGET_CAP, Math.min(SCAVENGE_CAP, SCAVENGE_PER_LEVEL * (scavenge - forget) + SPILL_PER_LEVEL * spill));
        int value = event.getOrb().getValue();
        float extra = value * share;
        if (extra < 0f) {
            event.setCanceled(true);
            event.getOrb().discard();
            player.giveExperiencePoints(Math.max(0, value + Math.round(extra)));
            return;
        }
        int bonus = (int) extra + (player.getRandom().nextFloat() < extra % 1f ? 1 : 0);
        if (bonus > 0)
            player.giveExperiencePoints(bonus);
    }

    public static void register() {
    }

    private static int level(ItemStack stack, String kind) {
        int sum = 0;
        for (MaterialPerks.Attunement a : MaterialPerks.attunements(stack))
            if (a.kind().equals(kind))
                sum += a.level();
        return sum;
    }

    /** One extra copy of each drop, each with chance {@code level * CHANCE_PER_LEVEL}. */
    private static List<ItemEntity> extras(Level world, List<ItemEntity> drops, int level) {
        List<ItemEntity> out = new ArrayList<>();
        for (ItemEntity drop : drops)
            if (world.random.nextFloat() < level * CHANCE_PER_LEVEL)
                out.add(new ItemEntity(world, drop.getX(), drop.getY(), drop.getZ(), drop.getItem().copy()));
        return out;
    }

    /**
     * A machine head breaks the block at {@code c}: the loot is rolled as a hand tool's is, so a head with fortune doubles what an ore or
     * crop gives and one with intact leaves the block whole. A head with neither breaks it plainly.
     */
    public static void destroy(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos c, ItemStack head) {
        int fortune = level(head, "fortune"), intact = level(head, "intact");
        net.minecraft.world.level.block.state.BlockState state = level.getBlockState(c);
        if (fortune + intact == 0 || state.isAir()) {
            level.destroyBlock(c, true);
            return;
        }
        List<ItemStack> drops = new ArrayList<>(net.minecraft.world.level.block.Block.getDrops(state, level, c, null));
        net.minecraft.world.item.Item own = state.getBlock().asItem();
        boolean selfDrop = drops.stream().anyMatch(d -> d.is(own));
        if (intact > 0 && !selfDrop && own != net.minecraft.world.item.Items.AIR) {
            drops.clear();
            drops.add(new ItemStack(own));
        } else if (fortune > 0 && !selfDrop)
            for (ItemStack d : new ArrayList<>(drops))
                if (level.random.nextFloat() < fortune * CHANCE_PER_LEVEL)
                    drops.add(d.copy());
        level.destroyBlock(c, false);
        drops.forEach(d -> net.minecraft.world.level.block.Block.popResource(level, c, d));
    }

    @SubscribeEvent
    public static void onBlockDrops(BlockDropsEvent event) {
        ItemStack tool = event.getTool();
        List<ItemEntity> drops = event.getDrops();
        if (!(event.getBreaker() instanceof Player) || drops.isEmpty())
            return;
        net.minecraft.world.item.Item own = event.getState().getBlock().asItem();
        boolean selfDrop = drops.stream().anyMatch(d -> d.getItem().is(own));
        int intact = level(tool, "intact");
        // Whole block only where the loot table gives something else; block entities hold state a bare item would lose.
        if (intact > 0 && !selfDrop && event.getBlockEntity() == null && own != net.minecraft.world.item.Items.AIR) {
            ItemEntity first = drops.get(0);
            ItemEntity whole = new ItemEntity(event.getLevel(), first.getX(), first.getY(), first.getZ(), new ItemStack(own));
            drops.clear();
            drops.add(whole);
            return;
        }
        // Doubling is for blocks that give something other than themselves (ores, crops); no block ids are named.
        int fortune = level(tool, "fortune");
        if (fortune > 0 && !selfDrop)
            drops.addAll(extras(event.getLevel(), drops, fortune));
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        Entity killer = event.getSource().getEntity();
        if (!(killer instanceof LivingEntity attacker) || event.getEntity() instanceof Player)
            return;
        int fortune = level(StrikeSource.weapon(attacker, event.getSource()), "fortune");
        if (fortune > 0)
            event.getDrops().addAll(extras(event.getEntity().level(), new ArrayList<>(event.getDrops()), fortune));
    }
}
