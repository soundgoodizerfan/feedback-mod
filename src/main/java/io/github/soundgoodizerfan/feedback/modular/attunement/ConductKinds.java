// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.combat.StrikeSource;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.hazard.Exposure;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityStruckByLightningEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The runtime kinds of Conduct and Baffle: current passes, or stops. {@code channel} on a head: in a thunderstorm under open sky its blow
 * lands a bolt on what it hits, and on the ground a slam strikes ({@link #call}), and a charged tool's charge jumps on to a second enemy;
 * {@code baffle}: the tool's charge does not reach the target, nor a plate's arc the holder. {@code channel_wielder} on a grip lets any shock
 * of the tool through to the hand and draws storms onto the holder, as {@code rod} on a lining does; {@code baffle_wielder} lets no shock or
 * lightning reach them, and {@code shed} cuts lightning until enough of it turns the strike aside. {@code baffle_attacker} on a plate cuts
 * electric harm; its {@code discharge_attacker} is in {@link PiezoKinds#onWornHit}.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class ConductKinds {

    /** Share of lightning a level of shed removes, and of any electric blow a level of baffled plate. [OPEN] until played */
    private static final float SHED_PER_LEVEL = 0.25f;
    /** Summed shed level at which a strike is turned aside altogether, fire and all. [OPEN] until played */
    private static final int SHED_TURNS_ASIDE = 3;
    /** The least share of an electric blow that baffled plates let through. [OPEN] until played */
    private static final float BAFFLE_LEAST = 0.2f;
    /** Charge a jump to a second enemy costs, and the damage it does per level. [OPEN] until played */
    private static final float JUMP_COST = 0.5f, JUMP_DAMAGE_PER_LEVEL = 1f;
    private static final net.minecraft.tags.TagKey<net.minecraft.world.damagesource.DamageType> FULGUR = net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.DAMAGE_TYPE, Feedback.id("element/fulgur"));

    /** Share of a hit a charged_round arcs, per level, to the nearest wet or metal-clad thing, and the reach of the arc. [OPEN] until played */
    private static final float ARC_SHARE_PER_LEVEL = 0.3f;
    private static final double ARC_RANGE = 4;
    /** Armour hardness that counts as metal for the arc (a default bullet is 0.3). [OPEN] until played */
    private static final float ARC_ARMOUR = 1.0f;
    /** Share of a hit a grounded_round sheds per level. [OPEN] until played */
    private static final float GROUND_PER_LEVEL = 0.2f;

    private ConductKinds() {
    }

    /** Tag on a bolt a wielder called down: the UUID of a wielder whose insulated grip spares them it. */
    private static final String SPARED = "feedback_spared";

    public static void register() {
        // Conduct+ on a barrel: a hit arcs a share to the nearest other wet or metal-clad thing, and a storm bolt follows.
        AttunementKinds.onStrike("charged_round", (event, a) -> {
            LivingEntity victim = event.getEntity();
            if (!(victim.level() instanceof ServerLevel level) || !(event.getSource().getEntity() instanceof LivingEntity shooter))
                return;
            jump(level, victim, event.getAmount() * Math.min(1f, a.level() * ARC_SHARE_PER_LEVEL), e -> e != shooter
                    && (e.isInWaterOrRain() || io.github.soundgoodizerfan.feedback.weapon.GunShots.armourHardness(e) >= ARC_ARMOUR));
            if (shooter instanceof Player p && level.isThundering() && level.canSeeSky(victim.blockPosition()))
                strike(p, ItemStack.EMPTY, victim.position());
        });
        // Conduct- on a barrel: the hit sheds charge into the ground; the target takes less.
        AttunementKinds.onStrike("grounded_round", (event, a) ->
                event.setAmount(event.getAmount() * Math.max(0f, 1f - a.level() * GROUND_PER_LEVEL)));
        AttunementKinds.onStrike("channel", (event, a) -> {
            if (!(event.getSource().getEntity() instanceof Player wielder) || !(wielder.level() instanceof ServerLevel level))
                return;
            ItemStack weapon = StrikeSource.weapon(wielder, event.getSource());
            call(wielder, weapon, event.getEntity().position());
            if (ChargeKinds.stored(weapon) >= JUMP_COST && jump(level, event.getEntity(), JUMP_DAMAGE_PER_LEVEL * a.level(),
                    e -> e instanceof net.minecraft.world.entity.monster.Enemy))
                ChargeKinds.add(weapon, wielder, -JUMP_COST);
        });
    }

    /** Arcs {@code damage} from {@code victim} to the nearest other creature in reach that {@code takes} it; whether there was one. */
    private static boolean jump(ServerLevel level, LivingEntity victim, float damage, java.util.function.Predicate<LivingEntity> takes) {
        LivingEntity next = level.getEntitiesOfClass(LivingEntity.class, victim.getBoundingBox().inflate(ARC_RANGE), e -> e != victim && e.isAlive() && takes.test(e))
                .stream().min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(victim))).orElse(null);
        if (next == null)
            return false;
        next.invulnerableTime = 0;
        next.hurt(level.damageSources().lightningBolt(), damage);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, next.getX(), next.getY(0.5), next.getZ(), 8, 0.2, 0.3, 0.2, 0.1);
        return true;
    }

    /**
     * A drawing head's blow in a thunderstorm under open sky always lands a bolt at {@code at}: the victim of a hit, the
     * point struck by a slam. An insulated grip spares the wielder the bolt they called, not anyone else near it.
     */
    public static void call(Player wielder, ItemStack weapon, Vec3 at) {
        if (!(wielder.level() instanceof ServerLevel level) || !level.isThundering() || !level.canSeeSky(BlockPos.containing(at)))
            return;
        boolean draws = false;
        for (MaterialPerks.Attunement a : MaterialPerks.attunements(weapon, wielder))
            draws |= a.kind().equals("channel");
        if (draws)
            strike(wielder, weapon, at);
    }

    /** Land a bolt at {@code at} whatever the weather; an insulated grip spares the wielder the bolt they called. */
    public static void strike(Player wielder, ItemStack weapon, Vec3 at) {
        if (!(wielder.level() instanceof ServerLevel level))
            return;
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt == null)
            return;
        bolt.moveTo(at);
        if (wielder instanceof ServerPlayer sp)
            bolt.setCause(sp);
        if (insulated(weapon, wielder))
            bolt.getPersistentData().putUUID(SPARED, wielder.getUUID());
        level.addFreshEntity(bolt);
    }

    /** Whether the grip keeps the tool's current from the hand: baffled, or made of what insulates by the shock hazard's own rule and not turned conductor. */
    static boolean insulated(ItemStack stack, LivingEntity holder) {
        if (TideKinds.level(stack, "channel_wielder", holder) > 0)
            return false;
        if (TideKinds.level(stack, "baffle_wielder", holder) > 0)
            return true;
        GearBuild design = ModularStacks.build(stack);
        if (design == null)
            return false;
        GearBuild.Fill grip = design.fill("handle") != null ? design.fill("handle") : design.fill("grip");
        Material m = grip == null ? null : MaterialTable.get().materials().get(GearBake.main(grip, GearData.known()));
        return m != null && Exposure.conduction(m) == Exposure.Conduction.INSULATES;
    }

    /** Chance per second, per level of conducting grip or worn rod, that a storm under open sky strikes whoever has it. [OPEN] until played */
    private static final float ROD_CHANCE = 0.03f;
    /** Charge a bolt that strikes them puts into each Charge tool they carry. [OPEN] until played */
    private static final float ROD_CHARGE = 8f;
    /** Blocks around a machine whose housing is a rod within which a storm's bolt is drawn onto it. [OPEN] until played */
    private static final int ROD_REACH = 16;

    private static int held(LivingEntity entity, String kind) {
        return TideKinds.level(entity.getMainHandItem(), kind, entity) + TideKinds.level(entity.getOffhandItem(), kind, entity);
    }

    /** How hard a storm is drawn to {@code entity}: a conducting grip in either hand, and rods in the clothes. */
    private static int drawn(LivingEntity entity) {
        return held(entity, "channel_wielder") + TideKinds.worn(entity, "rod");
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!(player.level() instanceof ServerLevel level) || player.tickCount % 20 != 0 || !level.isThundering()
                || !level.canSeeSky(player.blockPosition()))
            return;
        int drawn = drawn(player);
        if (drawn == 0 || player.getRandom().nextFloat() >= ROD_CHANCE * drawn)
            return;
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt == null)
            return;
        bolt.moveTo(player.position());
        level.addFreshEntity(bolt);
    }

    public static void onDamage(LivingIncomingDamageEvent event) {
        boolean lightning = event.getSource().is(DamageTypes.LIGHTNING_BOLT);
        if (!lightning && !event.getSource().is(io.github.soundgoodizerfan.feedback.core.hazard.Hazards.SHOCK) && !event.getSource().is(FULGUR))
            return;
        LivingEntity body = event.getEntity();
        if (held(body, "baffle_wielder") > 0) {
            event.setCanceled(true);
            return;
        }
        float passes = Math.max(BAFFLE_LEAST, 1f - TideKinds.worn(body, "baffle_attacker") * SHED_PER_LEVEL);
        if (lightning)
            passes *= Math.max(0f, 1f - TideKinds.worn(body, "shed") * SHED_PER_LEVEL);
        event.setAmount(event.getAmount() * passes);
    }

    @SubscribeEvent
    public static void onStruck(EntityStruckByLightningEvent event) {
        CompoundTag tag = event.getLightning().getPersistentData();
        if (tag.hasUUID(SPARED) && tag.getUUID(SPARED).equals(event.getEntity().getUUID())) {
            event.setCanceled(true);
            return;
        }
        if (event.getEntity() instanceof LivingEntity living && (TideKinds.worn(living, "shed") >= SHED_TURNS_ASIDE || held(living, "baffle_wielder") > 0)) {
            event.setCanceled(true);
            return;
        }
        // What draws the bolt takes its charge: every Charge tool they carry fills.
        if (event.getEntity() instanceof Player p && drawn(p) > 0) {
            for (ItemStack carried : p.getInventory().items)
                ChargeKinds.add(carried, p, ROD_CHARGE);
            ChargeKinds.add(p.getOffhandItem(), p, ROD_CHARGE);
        }
    }

    /** Blocks around a machine whose shedding housing takes a lightning strike to ground. [OPEN] until played */
    private static final int GROUND_REACH = 6;

    /**
     * A bolt that comes down within a few blocks of a machine whose housing sheds is grounded by it: the bolt does no harm and sets no fire
     * (it becomes visual only). The housing is the lightning rod.
     */
    @SubscribeEvent
    public static void onBolt(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof net.minecraft.world.entity.LightningBolt bolt) || !(event.getLevel() instanceof net.minecraft.server.level.ServerLevel level))
            return;
        var at = bolt.blockPosition();
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                var chunk = level.getChunkSource().getChunkNow((at.getX() >> 4) + dx, (at.getZ() >> 4) + dz);
                if (chunk != null)
                    for (var be : chunk.getBlockEntities().values())
                        if (be.getBlockPos().distSqr(at) <= GROUND_REACH * GROUND_REACH && MachineAura.levelsOf(be).getOrDefault("shed", 0) > 0) {
                            bolt.setVisualOnly(true);
                            return;
                        }
            }
        // A rod housing draws a storm's bolt from further off onto itself.
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                var chunk = level.getChunkSource().getChunkNow((at.getX() >> 4) + dx, (at.getZ() >> 4) + dz);
                if (chunk != null)
                    for (var be : chunk.getBlockEntities().values())
                        if (be.getBlockPos().distSqr(at) <= ROD_REACH * ROD_REACH && MachineAura.levelsOf(be).getOrDefault("rod", 0) > 0
                                && level.canSeeSky(be.getBlockPos().above())) {
                            bolt.moveTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(be.getBlockPos().above()));
                            return;
                        }
            }
    }
}
