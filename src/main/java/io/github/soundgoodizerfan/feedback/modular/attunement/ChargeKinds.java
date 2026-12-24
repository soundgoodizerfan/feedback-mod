// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;


import io.github.soundgoodizerfan.feedback.modular.combat.StrikeSource;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.core.hazard.Shock;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * The runtime kinds of Charge and Drain. {@code build} on a head or blade: each landed blow charges the part
 * ({@link FDataComponents#CHARGE_STORED} on the stack). Sneak-use arms a release, and the next landed blow spends the whole charge as extra
 * damage, so a release made early is weaker. The charge is held to {@link #SAFE_PER_LEVEL} a level; past it every further blow arcs through
 * the wielder ({@link Shock}) unless the grip insulates ({@link ConductKinds#insulated}). {@code bleed} (the mirror) sheds it a little each blow.
 * {@code gather_wielder} on a grip gathers the charge in the holder instead ({@link #gather}): they hit harder the more they hold, and too much
 * shocks them; {@code earth_wielder} is a ground strap, and neither charge ever arcs its holder. A lining widens or narrows what both hold
 * ({@code capacitor}, {@code shunt}); a plate fills the held bar with the damage it takes ({@link GrudgeKinds}) or saps whoever strikes it
 * ({@code sap_attacker}).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class ChargeKinds {

    /** Charge one landed blow builds, per level of build. [OPEN] until played */
    private static final float BUILD_PER_BLOW = 1f;
    /** Charge a level holds safely; the most is twice that. [OPEN] until played */
    private static final float SAFE_PER_LEVEL = 8f;
    /** Extra damage per point of charge, released from a tool or held in a body. [OPEN] until played */
    private static final float DAMAGE_PER_CHARGE = 0.5f;
    /** Band of the arc of an overcharged blow, and its Eu in packets of that band. [OPEN] until played */
    private static final io.github.soundgoodizerfan.feedback.core.unit.VoltageBand ARC_BAND = io.github.soundgoodizerfan.feedback.core.unit.VoltageBand.UHV;
    private static final float ARC_PACKETS = 1f;
    /** Charge a level of bleed drains per blow. [OPEN] until played */
    private static final float BLEED_PER_LEVEL = 2f;

    /** The narrowest a shunted bar gets, in levels. [OPEN] until played */
    private static final float MIN_BAR = 0.25f;

    /** Charge one bolt costs when the tool also draws (Conduct): a release then calls lightning, rain or not. [OPEN] until played */
    private static final float BOLT_COST = 8f;

    /** Charge a body holds safely, what a level of lining adds to it, and the least it comes to. [OPEN] until played */
    private static final float BODY_SAFE = 10f, BODY_PER_LINING = 2f, BODY_LEAST = 2f;
    /** Band of the shock when a body holds too much. [OPEN] until played */
    private static final io.github.soundgoodizerfan.feedback.core.unit.VoltageBand BODY_BAND = io.github.soundgoodizerfan.feedback.core.unit.VoltageBand.MV;
    /** Charge a level of sap takes from a striker, and the ticks it leaves them weak. [OPEN] until played */
    private static final float SAP_PER_LEVEL = 2f;
    private static final int SAP_TICKS_PER_LEVEL = 40;

    /** Charge gathered in someone, and the tick it last grew. */
    private record Body(float charge, long tick) {
    }

    private static final Body NO_CHARGE = new Body(0f, -1L);
    /** Leaks away ten seconds after the last blow. */
    private static final Transient<Body> BODY = Transient.create(200L);

    /** Set on a player who has armed a release; cleared by the blow that spends it. */
    private static final String ARMED = "feedback_charge_armed";

    private ChargeKinds() {
    }

    static float stored(ItemStack stack) {
        return stack.getOrDefault(FDataComponents.CHARGE_STORED.get(), 0f);
    }

    /** How full a Charge tool is, 0..1 (the safe amount is half); negative when it has no build. For the HUD bar. */
    public static float fill(ItemStack stack, LivingEntity wearer) {
        float level = capacity(stack, wearer);
        return TideKinds.written(stack, "build") == 0 ? -1f : Math.min(1f, stored(stack) / (2 * SAFE_PER_LEVEL * level));
    }

    /** Levels the bar holds: the tool's build, and what the wearer's linings add (capacitor) or take (shunt). */
    static float capacity(ItemStack weapon, LivingEntity wearer) {
        float n = TideKinds.written(weapon, "build");
        return n == 0 ? 0 : Math.max(MIN_BAR, n + lining(wearer));
    }

    private static int lining(LivingEntity wearer) {
        return TideKinds.worn(wearer, "capacitor") - TideKinds.worn(wearer, "shunt");
    }

    /** Whether a strap in the hand or a shunt in the clothes takes charge to ground, so it never arcs the holder. */
    private static boolean earthed(LivingEntity wearer, ItemStack weapon) {
        return TideKinds.level(weapon, "earth_wielder", wearer) > 0 || TideKinds.worn(wearer, "shunt") > 0;
    }

    /**
     * A blow from someone charged lands harder by what they hold. One struck with a Charge grip then puts more in them, once a tick however many
     * it hits; past what they can hold it arcs out through them and is gone. An earthed grip empties them.
     */
    private static void gather(LivingIncomingDamageEvent event, Player wielder, ItemStack weapon) {
        if (TideKinds.level(weapon, "earth_wielder", wielder) > 0) {
            BODY.remove(wielder.getUUID());
            return;
        }
        Body body = BODY.getOrDefault(wielder.getUUID(), NO_CHARGE);
        event.setAmount(event.getAmount() + body.charge() * DAMAGE_PER_CHARGE);
        int level = TideKinds.level(weapon, "gather_wielder", wielder);
        long now = wielder.level().getGameTime();
        if (level == 0 || body.tick() == now)
            return;
        float held = body.charge() + level, safe = Math.max(BODY_LEAST, BODY_SAFE + BODY_PER_LINING * lining(wielder));
        if (held > safe && !earthed(wielder, weapon)) {
            BODY.remove(wielder.getUUID());
            Shock.apply(wielder, BODY_BAND);
            return;
        }
        held = Math.min(held, safe);
        BODY.put(wielder.getUUID(), new Body(held, now));
        // The one sign of it: the fuller the holder, the more they spark.
        ((net.minecraft.server.level.ServerLevel) wielder.level()).sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
                wielder.getX(), wielder.getY(0.5), wielder.getZ(), Math.round(held), 0.3, 0.5, 0.3, 0.05);
    }

    /**
     * Spends up to {@code amount} of charge: what has gathered in {@code carrier}, then the weapon's meter, then any other they carry;
     * the charge actually taken. Piezo's motors run on it.
     */
    public static float draw(LivingEntity carrier, ItemStack first, float amount) {
        float need = amount;
        Body body = BODY.get(carrier.getUUID());
        if (body != null) {
            float take = Math.min(body.charge(), need);
            BODY.put(carrier.getUUID(), new Body(body.charge() - take, body.tick()));
            need -= take;
        }
        java.util.List<ItemStack> stacks = new java.util.ArrayList<>();
        stacks.add(first);
        if (carrier instanceof Player p) {
            stacks.addAll(p.getInventory().items);
            stacks.add(p.getOffhandItem());
        }
        for (ItemStack s : stacks) {
            float held = s.isEmpty() ? 0f : stored(s);
            if (held <= 0f)
                continue;
            float take = Math.min(held, need);
            s.set(FDataComponents.CHARGE_STORED.get(), held - take);
            need -= take;
            if (need <= 0f)
                break;
        }
        return amount - need;
    }

    /** The charge {@code carrier} holds, in their body and in every meter they carry. */
    public static float carried(LivingEntity carrier) {
        float sum = BODY.getOrDefault(carrier.getUUID(), NO_CHARGE).charge() + stored(carrier.getMainHandItem());
        if (carrier instanceof Player p) {
            for (ItemStack s : p.getInventory().items)
                if (!s.isEmpty() && s != p.getMainHandItem())
                    sum += stored(s);
            sum += stored(p.getOffhandItem());
        }
        return sum;
    }

    /** Puts up to {@code amount} onto the first meter {@code carrier} carries that has room; the charge that went on. */
    public static float give(LivingEntity carrier, float amount) {
        java.util.List<ItemStack> stacks = new java.util.ArrayList<>();
        stacks.add(carrier.getMainHandItem());
        if (carrier instanceof Player p) {
            stacks.addAll(p.getInventory().items);
            stacks.add(p.getOffhandItem());
        }
        for (ItemStack s : stacks) {
            float cap = s.isEmpty() ? 0f : 2 * SAFE_PER_LEVEL * capacity(s, carrier);
            float room = cap - stored(s);
            if (room > 0f) {
                float put = Math.min(room, amount);
                s.set(FDataComponents.CHARGE_STORED.get(), stored(s) + put);
                return put;
            }
        }
        return 0f;
    }

    /** Add (or, negative, take) charge on a Charge tool's meter, held to its capacity; does nothing for a tool with no build. For Grudge. */
    public static void add(ItemStack weapon, LivingEntity wearer, float amount) {
        float capacity = capacity(weapon, wearer);
        if (capacity > 0)
            weapon.set(FDataComponents.CHARGE_STORED.get(), Math.max(0f, Math.min(2 * SAFE_PER_LEVEL * capacity, stored(weapon) + amount)));
    }

    public static void register() {
        AttunementKinds.onStrike("build", (event, a) -> {
            if (!(event.getSource().getEntity() instanceof Player wielder) || wielder.level().isClientSide)
                return;
            ItemStack weapon = StrikeSource.weapon(wielder, event.getSource());
            float capacity = capacity(weapon, wielder);
            float held = stored(weapon), limit = 2 * SAFE_PER_LEVEL * capacity;
            if (held > SAFE_PER_LEVEL * capacity && TideKinds.level(weapon, "bleed", wielder) == 0
                    && !ConductKinds.insulated(weapon, wielder) && !earthed(wielder, weapon))
                Shock.apply(wielder, ARC_BAND, ARC_PACKETS * io.github.soundgoodizerfan.feedback.core.electric.ElectricRules.packetEu(ARC_BAND));
            weapon.set(FDataComponents.CHARGE_STORED.get(), Math.min(limit, held + BUILD_PER_BLOW * a.level()));
        });
        AttunementKinds.onStrike("bleed", (event, a) -> {
            if (!(event.getSource().getEntity() instanceof Player wielder) || wielder.level().isClientSide)
                return;
            ItemStack weapon = StrikeSource.weapon(wielder, event.getSource());
            float held = stored(weapon);
            if (held > 0)
                weapon.set(FDataComponents.CHARGE_STORED.get(), Math.max(0f, held - BLEED_PER_LEVEL * a.level()));
        });
        AttunementKinds.onStruck("sap_attacker", (attacker, a) -> {
            draw(attacker, attacker.getMainHandItem(), SAP_PER_LEVEL * a.level());
            attacker.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, SAP_TICKS_PER_LEVEL * a.level()));
        });
    }

    /** Sneak-use on a charged tool arms the release. */
    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        if (player.level().isClientSide || !player.isShiftKeyDown() || TideKinds.written(stack, "build") == 0 || stored(stack) <= 0)
            return;
        if (TideKinds.level(stack, "baffle", player) > 0) {
            player.displayClientMessage(Component.translatable("feedback.charge.baffled"), true);
            return;
        }
        player.getPersistentData().putBoolean(ARMED, true);
        player.displayClientMessage(Component.translatable("feedback.charge.armed"), true);
    }

    /** What the wielder holds in their body lands with the blow, and an armed release spends the whole charge of the tool in it. */
    public static void onHit(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof Player wielder) || wielder.level().isClientSide)
            return;
        ItemStack weapon = StrikeSource.weapon(wielder, event.getSource());
        gather(event, wielder, weapon);
        if (!wielder.getPersistentData().getBoolean(ARMED))
            return;
        float held = stored(weapon);
        wielder.getPersistentData().remove(ARMED);
        if (held <= 0 || TideKinds.written(weapon, "build") == 0 || TideKinds.level(weapon, "baffle", wielder) > 0)
            return;
        if (held >= BOLT_COST && TideKinds.level(weapon, "channel", wielder) > 0) {
            ConductKinds.strike(wielder, weapon, event.getEntity().position());
            weapon.set(FDataComponents.CHARGE_STORED.get(), held - BOLT_COST);
            return;
        }
        event.setAmount(event.getAmount() + held * DAMAGE_PER_CHARGE);
        weapon.set(FDataComponents.CHARGE_STORED.get(), 0f);
    }
}
