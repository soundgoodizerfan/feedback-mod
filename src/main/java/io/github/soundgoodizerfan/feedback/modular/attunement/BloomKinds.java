// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SpreadingSnowyDirtBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The runtime kinds of Bloom, Blight and Reap. Bloom makes a part alive and Blight makes it undead: life heals the living and harms the undead,
 * undeath the other way round ({@link #touch}), and the part decides whose flesh it is. {@code grow} and {@code blight} (heads, and barrels as
 * {@code *_round}) are what a blow does, and what a swing at the ground does to the plants there; {@code quicken_attacker} and
 * {@code blight_attacker} (plates) act on a striker, and on boots on what is underfoot; {@code quicken_wielder} heals whoever holds or wears
 * it out of their food; {@code blight_wielder} drains them, and the undead take them for kin. {@code reap} (a proper name) harvests ripe crops and
 * replants them. No upkeep and no wear; a swing's cost is its cooldown.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class BloomKinds {

    /** Blocks out from the struck block, per level, in x and z (capped by {@link #MAX_RADIUS}). [OPEN] until played */
    private static final int RADIUS_PER_LEVEL = 1;
    private static final int MAX_RADIUS = 3;
    /** Ticks before the next swing works the ground again. [OPEN] until played */
    private static final int COOLDOWN = 40;

    /** Boots: blocks walked per step of work, less one per level (floor {@link #MIN_STEP}), and the work's radius. [OPEN] until played */
    private static final float STEP_BLOCKS = 6f, MIN_STEP = 2f;
    private static final int WORN_RADIUS = 1;
    private static final String WALKED = "feedback_bloom_walked";

    /** Bone-meal steps per level a field round gives one landing, capped. [OPEN] until played */
    private static final int FIELD_STEPS_PER_LEVEL = 1, FIELD_MAX_STEPS = 3;

    /** Harm or healing a level of plate does to a striker. [OPEN] until played */
    private static final float PLATE_PER_LEVEL = 1f;
    /** Ticks between one heal and the next, health a level gives, and the exhaustion a point of health costs (natural healing costs 6). [OPEN] until played */
    private static final int HEAL_TICKS = 40, DRAIN_TICKS = 80;
    private static final float FLESH_PER_LEVEL = 0.5f, EXHAUSTION_PER_HEALTH = 3f;

    private BloomKinds() {
    }

    static boolean undead(Entity e) {
        return e.getType().is(EntityTypeTags.UNDEAD);
    }

    /** A blow of a living part ({@code life}) or an undead one: deeper into the opposite kind, and healing taken off it, or beyond it, for its own. */
    private static void touch(LivingIncomingDamageEvent event, int level, boolean life) {
        float by = level * ModularTuning.PERK_DAMAGE_PER_LEVEL;
        if (undead(event.getEntity()) == life) {
            event.setAmount(event.getAmount() + by);
            return;
        }
        float left = event.getAmount() - by;
        event.setAmount(Math.max(0f, left));
        if (left < 0f)
            event.getEntity().heal(-left);
    }

    private static void answer(LivingEntity striker, int level, boolean life) {
        if (undead(striker) == life)
            striker.hurt(striker.damageSources().magic(), PLATE_PER_LEVEL * level);
        else
            striker.heal(PLATE_PER_LEVEL * level);
    }

    public static void register() {
        for (String kind : new String[] { "grow", "field_round" })
            AttunementKinds.onStrike(kind, (event, a) -> touch(event, a.level(), true));
        for (String kind : new String[] { "blight", "blight_round" })
            AttunementKinds.onStrike(kind, (event, a) -> touch(event, a.level(), false));
        AttunementKinds.onStruck("quicken_attacker", (attacker, a) -> answer(attacker, a.level(), true));
        AttunementKinds.onStruck("blight_attacker", (attacker, a) -> answer(attacker, a.level(), false));
    }

    /**
     * What a living, undead or reaping part does to the plant at {@code pos}: one bone-meal step; a harvest and a replanting of a ripe crop; or
     * withering, which sets a crop back a stage a level and kills it at the last, kills other small plants and turns grass to dirt. Whether it did anything.
     */
    static boolean work(ServerLevel level, BlockPos pos, int grow, int reap, int blight) {
        BlockState state = level.getBlockState(pos);
        if (grow > 0 && state.getBlock() instanceof BonemealableBlock b
                && b.isValidBonemealTarget(level, pos, state) && b.isBonemealSuccess(level, level.random, pos, state)) {
            b.performBonemeal(level, level.random, pos, state);
            return true;
        }
        if (reap > 0 && state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
            Block.dropResources(state, level, pos);
            level.setBlock(pos, crop.getStateForAge(0), Block.UPDATE_ALL);
            return true;
        }
        if (blight == 0)
            return false;
        if (state.getBlock() instanceof CropBlock crop && crop.getAge(state) > 0)
            return level.setBlock(pos, crop.getStateForAge(Math.max(0, crop.getAge(state) - blight)), Block.UPDATE_ALL);
        if (state.getBlock() instanceof BushBlock)
            return level.destroyBlock(pos, false);
        return state.getBlock() instanceof SpreadingSnowyDirtBlock && level.setBlock(pos, Blocks.DIRT.defaultBlockState(), Block.UPDATE_ALL);
    }

    /** A bullet landed on {@code hit}: it works the crop there, or just above, as crops have no collision. */
    public static void landed(ServerLevel level, LivingEntity shooter, ItemStack gun, BlockPos hit, boolean allowed) {
        if (!allowed)
            return;
        int field = TideKinds.level(gun, "field_round"), reap = TideKinds.level(gun, "reap_round"), blight = TideKinds.level(gun, "blight_round");
        if (field + reap + blight == 0)
            return;
        for (BlockPos pos : new BlockPos[] { hit, hit.above() })
            if (level.getBlockState(pos).getBlock() instanceof CropBlock) {
                work(level, pos, 0, reap, blight);
                for (int i = Math.min(FIELD_MAX_STEPS, FIELD_STEPS_PER_LEVEL * field); i > 0; i--)
                    work(level, pos, field, 0, 0);
                return;
            }
    }

    /** The level of {@code kind} in either hand and in the clothes. */
    private static int on(LivingEntity who, String kind) {
        return TideKinds.level(who.getMainHandItem(), kind, who) + TideKinds.level(who.getOffhandItem(), kind, who) + TideKinds.worn(who, kind);
    }

    /** A living grip or lining heals out of the holder's food; an undead one drains them. */
    @SubscribeEvent
    public static void onFlesh(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % HEAL_TICKS != 0)
            return;
        float heal = player.isHurt() && player.getFoodData().getFoodLevel() > 0 ? FLESH_PER_LEVEL * on(player, "quicken_wielder") : 0f;
        if (heal > 0f) {
            float before = player.getHealth();
            player.heal(heal);
            player.causeFoodExhaustion((player.getHealth() - before) * EXHAUSTION_PER_HEALTH); // only what healed: Famine may have stopped it
        }
        if (player.tickCount % DRAIN_TICKS != 0)
            return;
        int blight = on(player, "blight_wielder");
        if (blight > 0)
            player.hurt(player.damageSources().wither(), FLESH_PER_LEVEL * blight);
    }

    /** The undead do not turn on one of their own, unless it struck them first. Bosses know better. */
    @SubscribeEvent
    public static void onRetarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof Player next && undead(event.getEntity()) && event.getEntity().getLastHurtByMob() != next
                && !event.getEntity().getType().is(Tags.EntityTypes.BOSSES) && on(next, "blight_wielder") > 0)
            event.setNewAboutToBeSetTarget(null);
    }

    /** Boots work the ground they tread, every few blocks walked: checked every 10 ticks, and the walking is the cooldown. */
    @SubscribeEvent
    public static void onWalk(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!(player.level() instanceof ServerLevel level) || player.tickCount % 10 != 0 || !player.onGround())
            return;
        int grow = BaitKinds.wornAt(player, EquipmentSlot.FEET, "quicken_attacker"), reap = BaitKinds.wornAt(player, EquipmentSlot.FEET, "worn_reap"),
                blight = BaitKinds.wornAt(player, EquipmentSlot.FEET, "blight_attacker");
        if (grow + reap + blight == 0)
            return;
        var data = player.getPersistentData();
        float walked = data.getFloat(WALKED);
        if (walked > player.walkDist)
            walked = player.walkDist; // walkDist restarts on respawn
        if (player.walkDist - walked < Math.max(MIN_STEP, STEP_BLOCKS - (grow + reap + blight)))
            return;
        data.putFloat(WALKED, player.walkDist);
        BlockPos at = player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-WORN_RADIUS, -1, -WORN_RADIUS), at.offset(WORN_RADIUS, 0, WORN_RADIUS)))
            if (level.mayInteract(player, pos))
                work(level, pos.immutable(), grow, reap, blight);
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        ItemStack tool = event.getItemStack();
        if (!(event.getLevel() instanceof ServerLevel level) || player.getCooldowns().isOnCooldown(tool.getItem()))
            return;
        int grow = TideKinds.level(tool, "grow"), reap = TideKinds.level(tool, "reap"), blight = TideKinds.level(tool, "blight");
        if (grow + reap + blight == 0)
            return;
        int r = Math.min(MAX_RADIUS, RADIUS_PER_LEVEL * (grow + reap + blight));
        BlockPos at = event.getPos();
        boolean did = false;
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-r, 0, -r), at.offset(r, 1, r)))
            if (level.mayInteract(player, pos))
                did |= work(level, pos.immutable(), grow, reap, blight);
        if (did)
            player.getCooldowns().addCooldown(tool.getItem(), COOLDOWN);
    }
}
