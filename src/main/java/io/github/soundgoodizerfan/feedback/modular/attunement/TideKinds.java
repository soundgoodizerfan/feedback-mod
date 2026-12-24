// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The runtime kinds of the Tide effect: the three that read fluid drag.
 * {@code seal} (a helmet part: breath lasts), {@code douse_attacker} on boots (the wearer wades with less drag) and
 * {@code affinity} (a tool head in the main hand: digging under water is not slowed) are each a transient attribute
 * modifier, put on or taken off while the attuned part is where it counts. {@code balk} and {@code dry_blow} are the water-refusing flips.
 * On a plate, {@code douse_attacker} and {@code dry_attacker} do to whoever strikes the wearer what the edge does to a target, and on boots
 * they are the stride and the drag of wading. On a grip, {@code wet_wielder} puts out fire on the holder, who freezes faster and thaws
 * slower; {@code dry_wielder} thaws them faster and lets no water put their fire out.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class TideKinds {

    /** Extra breath (the Respiration attribute) per level of seal. [OPEN] until played */
    private static final double SEAL_PER_LEVEL = 1;
    /** Water movement efficiency per level of stride. [OPEN] until played */
    private static final double STRIDE_PER_LEVEL = 0.2;
    /** Submerged mining speed per level of affinity. [OPEN] until played */
    private static final double AFFINITY_PER_LEVEL = 0.3;
    /** Submerged mining speed any level of a wet helmet plate gives: what vanilla Aqua Affinity adds, which is all that water takes. */
    private static final double HELMET_AFFINITY = 0.8;
    /** Speed (blocks a tick) a wet grip's dash gives at one level and what each more adds, vanilla Riptide's, the least of it that lifts a body off the ground, and the ticks it spins. */
    private static final double DASH = 1.5, DASH_PER_LEVEL = 0.75, DASH_LIFT = 0.4;
    private static final int DASH_TICKS = 20;
    /** Extra damage a level of a water-shedding head does what lives in water (vanilla Impaling's). */
    private static final float DRY_OUT_PER_LEVEL = 2.5f;

    private static final ResourceLocation SEAL = id("tide_seal");
    private static final ResourceLocation STRIDE = id("tide_stride");
    private static final ResourceLocation AFFINITY = id("tide_affinity");
    private static final ResourceLocation WADE = id("tide_wade_drag");
    /** Share of walking speed a level of wade_drag takes while the wearer is in water, and the least submerged mining a level of balk leaves. [OPEN] until played */
    private static final double WADE_DRAG_PER_LEVEL = 0.12, BALK_PER_LEVEL = 0.1, BALK_LEAST = -0.15;
    /** Ticks of burning a level of dry_blow adds to a target already alight: the blow keeps water from it. [OPEN] until played */
    private static final int KEEP_FIRE_TICKS_PER_LEVEL = 60;

    /** Extra damage per level of douse against a target that water hurts. [OPEN] until played */
    private static final float DOUSE_DAMAGE_PER_LEVEL = 3f;
    /** Share of a hit a dry_round loses per level out of water. [OPEN] until played */
    private static final float DRY_LOSS_PER_LEVEL = 0.25f;

    /** Frozen ticks a level of a wet grip adds in powder snow each update, and holds back from the thaw outside it (the most, under what vanilla thaws in that time); a dry grip takes the first off. [OPEN] until played */
    private static final int WET_FREEZE_PER_LEVEL = 5, WET_THAW_PER_LEVEL = 2, WET_THAW_MOST = 8;
    /** Ticks between updates of a wet or dry grip. */
    private static final int GRIP_PERIOD = 5;
    /** Fire ticks a holder of a dry grip burned with a tick ago, by player. */
    private static final Map<java.util.UUID, Integer> BURNING = new HashMap<>();

    /** Blocks of lava a level of walker cools under the feet, beyond the first two. [OPEN] until played */
    private static final int WALKER_RADIUS_BASE = 2;
    /** Ticks cooled lava holds as obsidian before it runs again. [OPEN] until played */
    private static final long WALKER_TICKS = 100;

    /** Obsidian a walker made, by level: when it runs again. shortcut: lost on restart, the rock stays; upgrade with a saved attachment. */
    private static final Map<ResourceKey<Level>, Map<BlockPos, Long>> CRUST = new HashMap<>();

    private TideKinds() {
    }

    public static void register() {
        // Tide+ on a head: a blow puts the target out, and hurts what water hurts (blazes, endermen, snow golems).
        // Tide- on a barrel: the round only bites in water; out of it a share of the hit is lost.
        AttunementKinds.onStrike("dry_round", (event, a) -> {
            if (!event.getEntity().isInWater())
                event.setAmount(event.getAmount() * Math.max(0f, 1f - a.level() * DRY_LOSS_PER_LEVEL));
        });
        // Oleum on a head: the blow beads water off what it strikes, so a fire on it burns on.
        // It draws the water out of what lives in it, as a dousing head hurts what water hurts.
        AttunementKinds.onStrike("dry_blow", (event, a) -> {
            keepFire(event.getEntity(), a.level());
            if (event.getEntity().getType().is(net.minecraft.tags.EntityTypeTags.SENSITIVE_TO_IMPALING))
                event.setAmount(event.getAmount() + a.level() * DRY_OUT_PER_LEVEL);
        });
        AttunementKinds.onStruck("dry_attacker", (attacker, a) -> keepFire(attacker, a.level()));
        AttunementKinds.onStruck("douse_attacker", (attacker, a) -> {
            if (attacker.isSensitiveToWater())
                attacker.hurt(attacker.damageSources().drown(), a.level() * DOUSE_DAMAGE_PER_LEVEL);
            attacker.clearFire();
        });
        AttunementKinds.onStrike("douse", (event, a) -> {
            LivingEntity target = event.getEntity();
            if (target.isSensitiveToWater())
                event.setAmount(event.getAmount() + a.level() * DOUSE_DAMAGE_PER_LEVEL);
            target.clearFire();
        });
    }

    private static void keepFire(LivingEntity target, int level) {
        if (target.isOnFire() && !target.isInWaterOrRain())
            target.setRemainingFireTicks(target.getRemainingFireTicks() + level * KEEP_FIRE_TICKS_PER_LEVEL);
    }

    /**
     * A wet grip in water or rain: the water takes hold of the weapon, so letting go of a throw carries the holder along their look instead, spinning
     * into whatever is in the way for {@code damage}. False when the grip is dry or there is no water, and the weapon is thrown as ever.
     */
    public static boolean dash(ItemStack weapon, Player player, float damage) {
        int level = level(weapon, "wet_wielder", player);
        if (level <= 0 || !player.isInWaterOrRain() || player.isPassenger())
            return false;
        weapon.hurtAndBreak(io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.cap(weapon, 1), player,
                net.minecraft.world.entity.LivingEntity.getSlotForHand(player.getUsedItemHand()));
        var go = player.getDeltaMovement().add(player.getLookAngle().scale(DASH + DASH_PER_LEVEL * (level - 1)));
        player.setDeltaMovement(go.x, player.onGround() ? Math.max(go.y, DASH_LIFT) : go.y, go.z);
        player.hurtMarked = true;
        player.startAutoSpinAttack(DASH_TICKS, damage, weapon);
        player.level().playSound(null, player, (level >= 3 ? SoundEvents.TRIDENT_RIPTIDE_3 : level == 2 ? SoundEvents.TRIDENT_RIPTIDE_2 : SoundEvents.TRIDENT_RIPTIDE_1).value(),
                SoundSource.PLAYERS, 1f, 1f);
        Feedback.LOGGER.debug("[dash] {} level {} speed {}", player.getScoreboardName(), level, go.length());
        return true;
    }

    private static int held(Player player, String kind) {
        return level(player.getMainHandItem(), kind, player) + level(player.getOffhandItem(), kind, player);
    }

    /** A wet grip puts out fire on its holder and keeps the cold in them; a dry one keeps water from their fire and lets the cold go. */
    @SubscribeEvent
    public static void onGrip(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide)
            return;
        // Water has just put out a holder's fire: under a dry grip it burns on from where it was.
        int fire = player.getRemainingFireTicks();
        Integer before = fire > 0 ? BURNING.put(player.getUUID(), fire) : BURNING.remove(player.getUUID());
        if (fire <= 0 && before != null && before > 1 && player.isInWaterOrRain() && held(player, "dry_wielder") > 0) {
            player.setRemainingFireTicks(before - 1);
            BURNING.put(player.getUUID(), before - 1);
        }
        if (player.tickCount % GRIP_PERIOD != 0 || !player.isOnFire() && player.getTicksFrozen() <= 0)
            return;
        int wet = held(player, "wet_wielder"), dry = held(player, "dry_wielder");
        if (wet > 0 && player.isOnFire())
            player.clearFire();
        if (player.getTicksFrozen() <= 0 || wet == dry)
            return;
        int cold = (wet - dry) * WET_FREEZE_PER_LEVEL;
        if (cold > 0 && !player.isInPowderSnow)
            cold = Math.min(WET_THAW_MOST, (wet - dry) * WET_THAW_PER_LEVEL);
        player.setTicksFrozen(Math.max(0, Math.min(Math.max(player.getTicksFrozen(), player.getTicksRequiredToFreeze()), player.getTicksFrozen() + cold)));
    }

    @SubscribeEvent
    public static void onLogout(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        BURNING.remove(event.getEntity().getUUID());
    }

    /** A doused tool used on the block beside a fire puts it out. */
    @SubscribeEvent
    public static void onDouseBlock(PlayerInteractEvent.RightClickBlock event) {
        BlockPos at = event.getPos().relative(event.getFace());
        if (level(event.getItemStack(), "douse", event.getEntity()) <= 0 || !event.getLevel().getBlockState(at).is(BlockTags.FIRE))
            return;
        if (!event.getLevel().isClientSide) {
            event.getLevel().removeBlock(at, false);
            event.getLevel().playSound(null, at, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7f, 1f);
        }
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(Feedback.MOD_ID, path);
    }

    /** The summed level of {@code kind} across everything {@code wearer} wears. */
    public static int worn(net.minecraft.world.entity.LivingEntity wearer, String kind) {
        int n = 0;
        for (ItemStack piece : GearKinds.worn(wearer))
            n += level(piece, kind, wearer);
        return n;
    }

    /** The level of {@code kind} in either hand and in the clothes. */
    public static int carried(net.minecraft.world.entity.LivingEntity who, String kind) {
        return level(who.getMainHandItem(), kind, who) + level(who.getOffhandItem(), kind, who) + worn(who, kind);
    }

    /** As {@link #level(ItemStack, String)}, counting twisted words at the level they act at for {@code holder} now. */
    public static int level(ItemStack stack, String kind, net.minecraft.world.entity.LivingEntity holder) {
        int n = 0;
        for (MaterialPerks.Attunement a : MaterialPerks.attunements(stack, holder))
            if (a.kind().equals(kind))
                n += a.level();
        return n;
    }

    /** The written level of {@code kind} on {@code stack}, whatever its twists: what the word makes the part, not when it acts. */
    static int written(ItemStack stack, String kind) {
        int n = 0;
        for (MaterialPerks.Attunement a : MaterialPerks.all(stack))
            if (a.kind().equals(kind))
                n += a.level();
        return n;
    }

    /** The summed level of {@code kind} across the parts of {@code stack}, twisted words left out. */
    public static int level(ItemStack stack, String kind) {
        int n = 0;
        for (MaterialPerks.Attunement a : MaterialPerks.attunements(stack))
            if (a.kind().equals(kind))
                n += a.level();
        return n;
    }

    /** Put a transient modifier of {@code amount} on {@code attribute}, or take it off when {@code amount} is zero. */
    static void sync(Player player, Holder<Attribute> attribute, ResourceLocation id, double amount) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null)
            return;
        sync(player, attribute, id, amount, AttributeModifier.Operation.ADD_VALUE);
    }

    static void sync(Player player, Holder<Attribute> attribute, ResourceLocation id, double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null)
            return;
        if (amount != 0)
            instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
        else if (instance.hasModifier(id))
            instance.removeModifier(id);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % 10 != 0)
            return;
        int seal = level(player.getItemBySlot(EquipmentSlot.HEAD), "seal", player);
        for (ItemStack jewel : GearKinds.jewels(player))
            seal += level(jewel, "seal", player);
        sync(player, Attributes.OXYGEN_BONUS, SEAL, seal * SEAL_PER_LEVEL);
        sync(player, Attributes.WATER_MOVEMENT_EFFICIENCY, STRIDE, level(player.getItemBySlot(EquipmentSlot.FEET), "douse_attacker", player) * STRIDE_PER_LEVEL);
        // Oleum's balk and dry_blow are the flip: a part that refuses water works worse under it. A head's douse is at home in it as affinity is.
        ItemStack held = player.getMainHandItem();
        double mining = (level(held, "affinity", player) + level(held, "douse", player)) * AFFINITY_PER_LEVEL
                - (level(held, "balk", player) + level(held, "dry_blow", player)) * BALK_PER_LEVEL;
        if (level(player.getItemBySlot(EquipmentSlot.HEAD), "douse_attacker", player) > 0)
            mining += HELMET_AFFINITY;
        sync(player, Attributes.SUBMERGED_MINING_SPEED, AFFINITY, Math.max(BALK_LEAST, mining));
        sync(player, Attributes.MOVEMENT_SPEED, WADE, player.isInWater()
                ? -level(player.getItemBySlot(EquipmentSlot.FEET), "dry_attacker", player) * WADE_DRAG_PER_LEVEL : 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        if (player.isOnFire()) {
            int douse = 0;
            for (ItemStack worn : GearKinds.worn(player))
                douse += level(worn, "douse", player);
            if (douse > 0)
                player.clearFire();
        }
    }

    /** Cold boots keep the heat of a floor (magma, a campfire) from their wearer. */
    @SubscribeEvent
    public static void onHotFloor(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        if (event.getSource().is(net.minecraft.tags.DamageTypeTags.BURN_FROM_STEPPING)
                && level(event.getEntity().getItemBySlot(EquipmentSlot.FEET), "chill_attacker", event.getEntity()) > 0)
            event.setCanceled(true);
    }

    /** Cold on boots (chill_attacker on the plate or body of a boot): lava source under the wearer's feet cools to obsidian and water freezes to frosted ice, both of which run again soon after. */
    @SubscribeEvent
    public static void onWalk(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        if (!(player.level() instanceof ServerLevel level) || player.tickCount % 2 != 0 || boots.isEmpty() || player.isShiftKeyDown())
            return;
        int walker = level(boots, "chill_attacker", player);
        if (walker <= 0)
            return;
        int r = WALKER_RADIUS_BASE + walker;
        Map<BlockPos, Long> crust = CRUST.computeIfAbsent(level.dimension(), k -> new HashMap<>());
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > r * r)
                    continue;
                at.set(player.getBlockX() + dx, player.getBlockY() - 1, player.getBlockZ() + dz);
                BlockState state = level.getBlockState(at);
                if (crust.containsKey(at)) {
                    if (state.is(Blocks.OBSIDIAN))
                        crust.put(at.immutable(), level.getGameTime() + WALKER_TICKS);
                } else if (state.getBlock() instanceof LiquidBlock && state.getFluidState().is(FluidTags.LAVA)
                        && state.getFluidState().isSource() && level.getBlockState(at.above()).isAir()) {
                    level.setBlockAndUpdate(at, Blocks.OBSIDIAN.defaultBlockState());
                    crust.put(at.immutable(), level.getGameTime() + WALKER_TICKS);
                } else if (player.onGround() && state.getBlock() instanceof LiquidBlock && state.getFluidState().is(FluidTags.WATER)
                        && state.getFluidState().isSource() && level.getBlockState(at.above()).isAir()
                        && level.isUnobstructed(Blocks.FROSTED_ICE.defaultBlockState(), at, net.minecraft.world.phys.shapes.CollisionContext.empty())) {
                    // Vanilla's own ice: it thaws by itself.
                    level.setBlockAndUpdate(at, Blocks.FROSTED_ICE.defaultBlockState());
                    level.scheduleTick(at.immutable(), Blocks.FROSTED_ICE, net.minecraft.util.Mth.nextInt(level.random, 60, 120));
                }
            }
    }

    @SubscribeEvent
    public static void onCrust(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % 10 != 0)
            return;
        Map<BlockPos, Long> crust = CRUST.get(level.dimension());
        if (crust == null)
            return;
        for (Iterator<Map.Entry<BlockPos, Long>> it = crust.entrySet().iterator(); it.hasNext();) {
            Map.Entry<BlockPos, Long> e = it.next();
            if (level.getGameTime() < e.getValue())
                continue;
            if (level.getBlockState(e.getKey()).is(Blocks.OBSIDIAN))
                level.setBlockAndUpdate(e.getKey(), Blocks.LAVA.defaultBlockState());
            it.remove();
        }
    }
}
