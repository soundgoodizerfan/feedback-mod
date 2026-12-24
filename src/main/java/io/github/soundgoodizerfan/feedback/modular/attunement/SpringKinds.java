// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import io.github.soundgoodizerfan.feedback.modular.item.ModularBow;
import io.github.soundgoodizerfan.feedback.modular.item.ModularCrossbow;
import io.github.soundgoodizerfan.feedback.Feedback;
import net.minecraft.world.entity.projectile.AbstractArrow;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

/**
 * The runtime kinds of the Spring effect. {@code store} (limbs, prod): the
 * same draw leaves the bow faster. {@code release} (string, mirror): the draw or load takes less time. On a face a spring tosses what it
 * strikes up ({@code launch}) and snap, dead weight, drops what is in the air hard ({@code slam}); a plate does it to whoever strikes the
 * wearer ({@code *_attacker}). In a grip {@code hop_wielder} lifts the holder off a landed blow; {@code deaden_wielder}, in a grip or a
 * lining, makes them land harder; a lining's {@code coil} is a charged jump.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class SpringKinds {

    /** Extra launch speed per level of store (arrow damage follows speed). Flat: the arrow's mass is not read. [OPEN] until played. */
    private static final float STORE_PER_LEVEL = 0.1f;
    /** Share of the draw time cut per level of release. [OPEN] until played. */
    private static final float RELEASE_PER_LEVEL = 0.12f;

    /** Ticks of sneak that count: under {@link #COIL_MIN} the jump is a plain jump, over {@link #COIL_MAX} no more is stored. [OPEN] until played. */
    private static final int COIL_MIN = 10;
    private static final int COIL_MAX = 40;
    /** Extra upward speed at a full hold, per level of coil, and its cap (vanilla jump is about 0.42). [OPEN] until played. */
    private static final double COIL_LIFT_PER_LEVEL = 0.6;
    private static final double COIL_LIFT_CAP = 1.4;
    /** Wear per level on each coiled part per release. [OPEN] until played. */
    private static final int COIL_WEAR_PER_LEVEL = 2;
    private static final String COIL_START = "feedback_coil_start";

    private SpringKinds() {
    }

    /** Upward speed a level of launch or hop gives, and the most. [OPEN] until played. */
    private static final double LAUNCH_PER_LEVEL = 0.2, LAUNCH_CAP = 0.9, HOP_PER_LEVEL = 0.15, HOP_CAP = 0.6;
    /** Downward speed a level of slam gives a body in the air, the most, and the blocks of fall it adds to the landing. [OPEN] until played. */
    private static final double SLAM_PER_LEVEL = 0.4, SLAM_CAP = 1.6;
    private static final float SLAM_FALL_PER_LEVEL = 1.5f;

    public static void register() {
        AttunementKinds.onStrike("launch", (event, a) -> launch(event.getEntity(), a.level()));
        AttunementKinds.onStruck("launch_attacker", (attacker, a) -> launch(attacker, a.level()));
        AttunementKinds.onStrike("slam", (event, a) -> slam(event.getEntity(), a.level()));
        AttunementKinds.onStruck("slam_attacker", (attacker, a) -> slam(attacker, a.level()));
        // Its fall smash is burst's, once the smash has settled how the wielder moves.
        AttunementKinds.onStrike("hop_wielder", (event, a) -> {
            if (event.getSource().isDirect() && !io.github.soundgoodizerfan.feedback.combat.DamageResolver.bullet() && event.getSource().getEntity() instanceof LivingEntity wielder)
                up(wielder, Math.min(HOP_CAP, a.level() * HOP_PER_LEVEL));
        });
    }

    /** Upward speed a falling smash gives with one level of hop and what each more adds (vanilla Wind Burst's), after a fall of {@link #BURST_FALL} blocks; a longer fall gives more, a shorter less. */
    private static final double BURST = 1.2, BURST_PER_LEVEL = 0.5, BURST_LEAST = 0.7, BURST_MOST = 1.5;
    private static final float BURST_FALL = 7f;
    /** Damage a level of slam adds to a falling smash per block fallen (vanilla Density's). */
    private static final float SLAM_SMASH_PER_BLOCK = 0.5f;

    /** A falling smash landed: a sprung grip throws its holder back up, higher the further they fell. */
    public static void burst(LivingEntity wielder, ItemStack weapon, float fall) {
        int level = TideKinds.level(weapon, "hop_wielder", wielder);
        if (level > 0)
            up(wielder, (BURST + BURST_PER_LEVEL * (level - 1)) * Math.min(BURST_MOST, BURST_LEAST + (1 - BURST_LEAST) * fall / BURST_FALL));
    }

    /** What a dead-weight head adds to a falling smash after a fall of {@code fall} blocks. */
    public static float smash(LivingEntity wielder, ItemStack weapon, float fall) {
        return TideKinds.level(weapon, "slam", wielder) * SLAM_SMASH_PER_BLOCK * fall;
    }

    private static void launch(LivingEntity body, int level) {
        up(body, Math.min(LAUNCH_CAP, level * LAUNCH_PER_LEVEL) * Math.min(1f, REFERENCE_MASS / Math.max(1f, BodyMass.of(body))));
    }

    /** Off the ground first: the blow's own knockback flattens the rise of a body that stands on it. */
    private static void up(LivingEntity body, double speed) {
        body.setDeltaMovement(body.getDeltaMovement().x, Math.max(body.getDeltaMovement().y, speed), body.getDeltaMovement().z);
        body.setOnGround(false);
        body.hurtMarked = true;
    }

    private static void slam(LivingEntity body, int level) {
        if (body.onGround() || body.isInWater())
            return;
        body.setDeltaMovement(body.getDeltaMovement().x, Math.min(body.getDeltaMovement().y, -Math.min(SLAM_CAP, level * SLAM_PER_LEVEL)), body.getDeltaMovement().z);
        body.fallDistance += level * SLAM_FALL_PER_LEVEL;
        body.hurtMarked = true;
    }

    private static int coil(net.minecraft.world.entity.player.Player player, boolean wear) {
        return worn(player, "coil", wear);
    }

    /** Mass (Mu) up to which a body is launched at full speed. */
    private static final float REFERENCE_MASS = 80f;
    /** Extra fall damage per level of deaden: nothing gives, so the landing is a hard stop. [OPEN] until played. */
    private static final float DEADEN_PER_LEVEL = 0.25f;
    /** Share of a fall's damage a level of coil in the legs and boots takes off (vanilla Feather Falling's), and the most. */
    private static final float SOFT_PER_LEVEL = 0.12f, SOFT_MOST = 0.75f;

    private static int worn(net.minecraft.world.entity.player.Player player, String kind, boolean wear) {
        int total = 0;
        for (net.minecraft.world.entity.EquipmentSlot slot : new net.minecraft.world.entity.EquipmentSlot[] {
                net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET }) {
            ItemStack stack = player.getItemBySlot(slot);
            int level = stack.isEmpty() ? 0 : TideKinds.level(stack, kind, player);
            total += level;
            if (wear && level > 0)
                stack.setDamageValue(Math.min(stack.getMaxDamage() - 1, stack.getDamageValue() + level * COIL_WEAR_PER_LEVEL));
        }
        total += TideKinds.level(io.github.soundgoodizerfan.feedback.modular.part.ModularBackpack.wornStack(player), kind, player);
        return total;
    }

    /** Marks when a coiled wearer started a grounded sneak (-1: sneaking without a coil, not looked up again). */
    @SubscribeEvent
    public static void onSneak(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
        net.minecraft.world.entity.player.Player player = event.getEntity();
        if (player.level().isClientSide)
            return;
        net.minecraft.nbt.CompoundTag data = player.getPersistentData();
        if (!player.isShiftKeyDown()) {
            if (data.contains(COIL_START))
                data.remove(COIL_START);
        } else if (player.onGround() && !data.contains(COIL_START))
            data.putLong(COIL_START, coil(player, false) > 0 ? player.level().getGameTime() : -1L);
    }

    @SubscribeEvent
    public static void onJump(net.neoforged.neoforge.event.entity.living.LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntity() instanceof net.minecraft.world.entity.player.Player player) || player.level().isClientSide)
            return;
        if (!player.getPersistentData().contains(COIL_START))
            return;
        long start = player.getPersistentData().getLong(COIL_START);
        player.getPersistentData().remove(COIL_START);
        long held = Math.min(COIL_MAX, player.level().getGameTime() - start);
        if (start < 0 || held < COIL_MIN)
            return;
        int level = coil(player, true);
        double lift = Math.min(COIL_LIFT_CAP, COIL_LIFT_PER_LEVEL * level * held / COIL_MAX);
        player.setDeltaMovement(player.getDeltaMovement().add(0, lift, 0));
        player.hurtMarked = true;
    }

    private static int level(ItemStack stack, String kind) {
        int level = 0;
        for (MaterialPerks.Attunement a : MaterialPerks.attunements(stack))
            if (a.kind().equals(kind))
                level += a.level();
        return level;
    }

    @SubscribeEvent
    public static void onShot(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || event.loadedFromDisk() || !(event.getEntity() instanceof AbstractArrow arrow) || arrow.tickCount > 0)
            return;
        ItemStack weapon = arrow.getWeaponItem();
        if (weapon == null || !(weapon.getItem() instanceof ModularBow || weapon.getItem() instanceof ModularCrossbow))
            return;
        int level = level(weapon, "store");
        if (level > 0)
            arrow.setDeltaMovement(arrow.getDeltaMovement().scale(1f + STORE_PER_LEVEL * level));
        // Edge on the string: the arrow cuts through what it strikes and flies on, one body more a level.
        LivingEntity shooter = arrow.getOwner() instanceof LivingEntity l ? l : null;
        int through = shooter == null ? 0 : TideKinds.level(weapon, "pierce_shot", shooter);
        if (through > 0)
            io.github.soundgoodizerfan.feedback.modular.combat.RangedDispatch.pierce(arrow, Math.min(Byte.MAX_VALUE, arrow.getPierceLevel() + through));
        if (shooter instanceof net.minecraft.world.entity.player.Player player && TideKinds.level(weapon, "recall_shot", player) > 0)
            RecallKinds.returnArrow(arrow, player);
    }

    /** Takes an extra tick off the remaining draw now and then, so a drawn bow reaches full charge sooner by that share. */
    @SubscribeEvent
    public static void onDraw(LivingEntityUseItemEvent.Tick event) {
        ItemStack stack = event.getItem();
        if (!(stack.getItem() instanceof ModularBow || stack.getItem() instanceof ModularCrossbow))
            return;
        int level = level(stack, "release");
        if (level <= 0)
            return;
        float share = Math.min(0.6f, RELEASE_PER_LEVEL * level);
        int used = stack.getUseDuration(event.getEntity()) - event.getDuration();
        if ((int) ((used + 1) * share) > (int) (used * share))
            event.setDuration(event.getDuration() - 1);
    }

    /** Upward speed per level of coil, per block fallen (rooted), and the most. [OPEN] until played */
    private static final double COIL_UP_PER_LEVEL = 0.12, COIL_UP_MAX = 1.4;

    /**
     * Something lands on a machine whose housing has {@code coil}: the fall costs it nothing and the housing gives it back as a bounce, higher
     * the further it fell and the more levels the coil has (a spring floor, the machine's own coil spring).
     */
    @SubscribeEvent
    public static void onLand(net.neoforged.neoforge.event.entity.living.LivingFallEvent event) {
        var e = event.getEntity();
        if (e.level().isClientSide || event.getDistance() < 1f)
            return;
        int dead = TideKinds.level(e.getMainHandItem(), "deaden_wielder", e) + TideKinds.level(e.getOffhandItem(), "deaden_wielder", e) + TideKinds.worn(e, "deaden_wielder");
        if (dead > 0)
            event.setDamageMultiplier(event.getDamageMultiplier() * (1f + DEADEN_PER_LEVEL * dead));
        // Snap's flip: a sprung lining gives under the landing.
        int soft = e instanceof net.minecraft.world.entity.player.Player player ? coil(player, false) : 0;
        if (soft > 0)
            event.setDamageMultiplier(event.getDamageMultiplier() * (1f - Math.min(SOFT_MOST, SOFT_PER_LEVEL * soft)));
        var be = e.level().getBlockEntity(e.blockPosition().below());
        var levels = be == null ? java.util.Map.<String, Integer>of() : MachineAura.levelsOf(be);
        int coil = levels.getOrDefault("coil", 0), deaden = levels.getOrDefault("deaden", 0);
        if (deaden > 0 && coil == 0) {
            event.setDamageMultiplier(event.getDamageMultiplier() * (1f + DEADEN_PER_LEVEL * deaden));
            return;
        }
        if (coil == 0)
            return;
        event.setDamageMultiplier(0f);
        double up = Math.min(COIL_UP_MAX, COIL_UP_PER_LEVEL * coil * Math.sqrt(event.getDistance()));
        e.setDeltaMovement(e.getDeltaMovement().x, up, e.getDeltaMovement().z);
        e.hurtMarked = true;
    }
}
