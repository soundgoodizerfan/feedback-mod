// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.machine.capacitor.LeydenJarBlockEntity;
import io.github.soundgoodizerfan.feedback.core.hazard.Shock;
import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.combat.StrikeSource;
import java.util.Map;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * The runtime kinds of Piezo and Motor: every squeeze makes charge, or charge makes the push. {@code pulse} on a head: striking a Leyden jar
 * pushes a small charge in, by hand and at a tiny rate, and no further than {@link #JAR_CAP_SHARE} of what the jar holds; a landed blow puts a
 * little in a carried Charge tool. {@code pulse_wielder} on a grip puts in more and lands weaker, {@code squeeze_wielder} on a lining makes
 * charge of falls and hits taken. Motor spends charge ({@link ChargeKinds#draw}): {@code drive} for a harder blow, {@code drive_wielder} for a
 * faster swing, {@code run_wielder} for a faster run. The answers of plates to a blow by hand are in {@link #onWornHit}: {@code arc} (Piezo:
 * onto the striker through {@link Shock}, its band rising with the hit; an insulating plate arcs nothing), {@code drive_attacker} (Motor:
 * spends charge to shove them off) and {@code discharge_attacker} (Conduct: the wearer's charge into them); {@code soak} is Ward's Give.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class PiezoKinds {

    /** Share of a jar's capacity one strike puts in, per level. [OPEN] until played */
    private static final float PULSE_SHARE_PER_LEVEL = 0.002f;
    /** The most a hand can fill a jar to, as a share of its capacity. [OPEN] until played */
    private static final float JAR_CAP_SHARE = 0.2f;
    /** Points of damage taken (times level) at which an arc steps up a band: MV, HV, UHV; under the first it is LV. One packet of Eu rides it. [OPEN] until played */
    private static final float[] ARC_BAND_STEP_DAMAGE = {5f, 20f, 80f};
    /** Damage over which a soak plate cuts the blow, the share of the excess cut per level, and its ceiling. [OPEN] until played */
    private static final float SOAK_ABOVE = 6f, SOAK_CUT_PER_LEVEL = 0.25f, SOAK_CUT_MAX = 0.75f;

    private PiezoKinds() {
    }

    /**
     * A working face under strain at a machine ({@code pos}): a stroke of a hammer or press, or a knock of an engine. {@code pulse} charges
     * a Leyden jar or battery beside it a little per stroke, never past the share a hand reaches. {@code levels} are the kinds of the part
     * under strain.
     */
    public static void strain(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, Map<String, Integer> levels) {
        int pulse = levels.getOrDefault("pulse", 0);
        if (pulse == 0 || level.isClientSide)
            return;
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
            var next = level.getBlockEntity(pos.relative(d));
            if (next instanceof LeydenJarBlockEntity jar)
                jar.inject(PULSE_SHARE_PER_LEVEL * pulse * jar.capacity(), JAR_CAP_SHARE);
            else if (next instanceof io.github.soundgoodizerfan.feedback.machine.battery.BatteryBlockEntity battery)
                battery.inject(PULSE_SHARE_PER_LEVEL * pulse * battery.effectiveCapacity(), JAR_CAP_SHARE);
        }
    }

    /** Charge a level of motor spends per blow, and the damage that blow gains per level. [OPEN] until played */
    private static final float DRIVE_BLOW_COST = 1f, DRIVE_DAMAGE_PER_LEVEL = 1.5f;
    /** Charge a level of piezo puts in a carried tool per blow, from the head and from the grip, and per point of a fall or hit taken. [OPEN] until played */
    private static final float PULSE_BLOW = 0.5f, PULSE_SWING = 1f, SQUEEZE_PER_DAMAGE = 0.5f;
    /** Share a level of piezo grip takes off a blow; what a level of motor adds to swing and run speed; the most of any of them. [OPEN] until played */
    private static final float SWING_PER_LEVEL = 0.1f, SWING_MOST = 0.5f;
    /** Charge a level of motor grip spends per landed blow, and a level of motor lining per half second of running. [OPEN] until played */
    private static final float SWING_COST = 0.5f, RUN_COST = 0.5f;
    /** Charge a level of plate spends on a striker, by Motor and by Conduct, the push it buys a level and the most. [OPEN] until played */
    private static final float SHOVE_COST = 1f, DISCHARGE_COST = 4f, DISCHARGE_DAMAGE_PER_CHARGE = 0.5f, SHOVE_PER_LEVEL = 0.5f, SHOVE_MOST = 2f;
    private static final net.minecraft.resources.ResourceLocation SWING = Feedback.id("motor_swing"), RUN = Feedback.id("motor_run");

    /** Charge a level of motor spends to give a meal's or a bed's strength. [OPEN] until played */
    private static final float DRIVE_EFFECT_COST = 4f;
    /** Share of a jar's or a battery's capacity a level of motor takes per call, and the extra stroke it makes per level. [OPEN] until played */
    private static final float MOTOR_DRAW_SHARE = 0.002f, MOTOR_BOOST_PER_LEVEL = 0.25f;

    /**
     * Motor food and rest: spends charge from the Charge tool {@code first} (when it holds any) or any the carrier holds, and while it lasts gives
     * strength for {@code ticks} a level.
     */
    static void drive(LivingEntity who, ItemStack first, int level, int ticks) {
        if (ChargeKinds.draw(who, first, DRIVE_EFFECT_COST * level) > 0f)
            who.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, ticks * level));
    }

    /**
     * A motor part at a machine: draws a little charge from a Leyden jar or battery beside it and, while it has any to draw, makes a harder stroke.
     * The factor on the stroke: 1 with no motor or no charge to draw.
     */
    public static float boost(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, Map<String, Integer> levels) {
        int motor = levels.getOrDefault("drive", 0);
        if (motor == 0 || level.isClientSide)
            return 1f;
        boolean drew = false;
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
            var next = level.getBlockEntity(pos.relative(d));
            if (next instanceof LeydenJarBlockEntity jar)
                drew |= jar.take(MOTOR_DRAW_SHARE * motor * jar.capacity()) > 0f;
            else if (next instanceof io.github.soundgoodizerfan.feedback.machine.battery.BatteryBlockEntity battery)
                drew |= battery.spend(MOTOR_DRAW_SHARE * motor * battery.effectiveCapacity());
        }
        return drew ? 1f + MOTOR_BOOST_PER_LEVEL * motor : 1f;
    }

    public static void register() {
        // Motor on a head or blade: the blow lands harder per level for as long as the carried charge lasts.
        AttunementKinds.onStrike("drive", (event, a) -> {
            if (!(event.getSource().getEntity() instanceof Player wielder) || wielder.level().isClientSide)
                return;
            float cost = DRIVE_BLOW_COST * a.level();
            if (ChargeKinds.draw(wielder, StrikeSource.weapon(wielder, event.getSource()), cost) >= cost)
                event.setAmount(event.getAmount() + DRIVE_DAMAGE_PER_LEVEL * a.level());
        });
        AttunementKinds.onStrike("pulse", (event, a) -> {
            if (event.getSource().getEntity() instanceof Player wielder && !wielder.level().isClientSide)
                ChargeKinds.give(wielder, PULSE_BLOW * a.level());
        });
        AttunementKinds.onStrike("pulse_wielder", (event, a) -> {
            if (!(event.getSource().getEntity() instanceof Player wielder) || wielder.level().isClientSide)
                return;
            ChargeKinds.give(wielder, PULSE_SWING * a.level());
            event.setAmount(event.getAmount() * (1f - Math.min(SWING_MOST, SWING_PER_LEVEL * a.level())));
        });
        AttunementKinds.onStrike("drive_wielder", (event, a) -> {
            if (event.getSource().getEntity() instanceof Player wielder && !wielder.level().isClientSide)
                ChargeKinds.draw(wielder, StrikeSource.weapon(wielder, event.getSource()), SWING_COST * a.level());
        });
    }

    @SubscribeEvent
    public static void onClick(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START || event.getLevel().isClientSide())
            return;
        ItemStack stack = event.getItemStack();
        int level = TideKinds.level(stack, "pulse", event.getEntity());
        if (level > 0 && event.getLevel().getBlockEntity(event.getPos()) instanceof LeydenJarBlockEntity jar)
            jar.inject(PULSE_SHARE_PER_LEVEL * level * jar.capacity(), JAR_CAP_SHARE);
    }

    /** A motor grip swings faster while there is charge to spend, and a motor lining spends it to run faster. */
    @SubscribeEvent
    public static void onTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % 10 != 0)
            return;
        var times = net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
        int swing = TideKinds.level(player.getMainHandItem(), "drive_wielder", player), run = player.isSprinting() ? TideKinds.worn(player, "run_wielder") : 0;
        TideKinds.sync(player, net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED, SWING,
                swing > 0 && ChargeKinds.carried(player) > 0f ? Math.min(SWING_MOST, SWING_PER_LEVEL * swing) : 0, times);
        TideKinds.sync(player, net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, RUN,
                run > 0 && ChargeKinds.draw(player, player.getMainHandItem(), RUN_COST * run) > 0f ? Math.min(SWING_MOST, SWING_PER_LEVEL * run) : 0, times);
    }

    /** A piezo lining is squeezed by every fall and hit its wearer takes. */
    @SubscribeEvent
    public static void onSqueezed(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide || event.getNewDamage() <= 0f
                || event.getSource().getEntity() == null && !event.getSource().is(DamageTypeTags.IS_FALL))
            return;
        int level = TideKinds.worn(player, "squeeze_wielder");
        if (level > 0)
            ChargeKinds.give(player, SQUEEZE_PER_DAMAGE * level * event.getNewDamage());
    }

    public static void onWornHit(LivingIncomingDamageEvent event) {
        LivingEntity wearer = event.getEntity();
        if (wearer.level().isClientSide || event.getAmount() <= 0f || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY))
            return;
        // A plate answers whoever touches it: a blow by hand, not an arrow or a bullet. A baffled head carries no current back up to its holder.
        LivingEntity striker = event.getSource().getEntity() instanceof LivingEntity by && by != wearer && event.getSource().getDirectEntity() == by
                && !io.github.soundgoodizerfan.feedback.combat.DamageResolver.bullet() ? by : null;
        boolean live = striker != null && TideKinds.level(striker.getMainHandItem(), "baffle", striker) == 0;
        for (ItemStack worn : GearKinds.worn(wearer)) {
            if (worn.isEmpty())
                continue;
            for (MaterialPerks.Attunement a : MaterialPerks.attunements(worn, wearer)) {
                if (a.kind().equals("arc")) {
                    if (live && a.material().electrical().conductivity().isPresent()) {
                        float hit = event.getAmount() * a.level();
                        io.github.soundgoodizerfan.feedback.core.unit.VoltageBand arc = io.github.soundgoodizerfan.feedback.core.unit.VoltageBand.LV;
                        for (int i = 0; i < ARC_BAND_STEP_DAMAGE.length; i++)
                            if (hit >= ARC_BAND_STEP_DAMAGE[i])
                                arc = io.github.soundgoodizerfan.feedback.core.unit.VoltageBand.values()[i + 1];
                        Shock.apply(striker, arc);
                    }
                } else if (a.kind().equals("discharge_attacker") && live) {
                    float charge = ChargeKinds.draw(wearer, wearer.getMainHandItem(), DISCHARGE_COST * a.level());
                    if (charge > 0f)
                        striker.hurt(io.github.soundgoodizerfan.feedback.core.hazard.Hazards.source(wearer.level(), io.github.soundgoodizerfan.feedback.core.hazard.Hazards.SHOCK),
                                charge * DISCHARGE_DAMAGE_PER_CHARGE);
                } else if (a.kind().equals("drive_attacker") && striker != null) {
                    float cost = SHOVE_COST * a.level();
                    if (ChargeKinds.draw(wearer, wearer.getMainHandItem(), cost) >= cost)
                        striker.knockback(Math.min(SHOVE_MOST, SHOVE_PER_LEVEL * a.level()), wearer.getX() - striker.getX(), wearer.getZ() - striker.getZ());
                } else if (a.kind().equals("soak") && event.getAmount() > SOAK_ABOVE) {
                    float cut = (event.getAmount() - SOAK_ABOVE) * Math.min(SOAK_CUT_MAX, SOAK_CUT_PER_LEVEL * a.level());
                    event.setAmount(event.getAmount() - cut);
                    // Worn only by the spike it took, a point per started 2 absorbed, never to destruction.
                    worn.hurtAndBreak(ModularStacks.cap(worn, (int) Math.ceil(cut / 2f)), wearer, EquipmentSlot.CHEST);
                }
            }
        }
    }
}
