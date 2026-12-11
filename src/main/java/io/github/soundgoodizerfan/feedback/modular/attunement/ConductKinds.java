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
 * The runtime kinds of the Conduct effect: Channeling. {@code channel} on a
 * conductive tool head, held under open sky in a thunderstorm, calls a strike on the holder at a chance scaled by the
 * head's electrical conductivity; a grip or handle that insulates ({@link Exposure#conduction}, the hazard rule every
 * shock uses) makes the bolt harmless to the holder. {@code shed} on worn plate cuts lightning's damage, and enough of
 * it turns the strike aside altogether. The same head also lands a bolt on whatever its blow hits, and on the ground a
 * slam strikes, every time in a storm ({@link #call}).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class ConductKinds {

    /** Chance per second, per level and per unit of conductivity (copper 1), of a strike on the holder. [OPEN] until played */
    private static final float DRAW_CHANCE = 0.02f;
    /** Share of lightning damage each level of shed removes. [OPEN] until played */
    private static final float SHED_PER_LEVEL = 0.25f;
    /** Summed shed level at which a strike is turned aside altogether, fire and all. [OPEN] until played */
    private static final int SHED_TURNS_ASIDE = 3;
    /** Conductivity taken for a conducting material whose file gives no figure. [OPEN] until played */
    private static final float DRAW_UNMEASURED = 0.3f;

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
            float share = event.getAmount() * Math.min(1f, a.level() * ARC_SHARE_PER_LEVEL);
            LivingEntity next = null;
            double best = Double.MAX_VALUE;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, victim.getBoundingBox().inflate(ARC_RANGE),
                    e -> e != victim && e != shooter && e.isAlive()
                            && (e.isInWaterOrRain() || io.github.soundgoodizerfan.feedback.weapon.GunShots.armourHardness(e) >= ARC_ARMOUR))) {
                double d = e.distanceToSqr(victim);
                if (d < best) {
                    best = d;
                    next = e;
                }
            }
            if (next != null) {
                next.invulnerableTime = 0;
                next.hurt(level.damageSources().lightningBolt(), share);
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, next.getX(), next.getY(0.5), next.getZ(), 8, 0.2, 0.3, 0.2, 0.1);
            }
            if (shooter instanceof Player p && level.isThundering() && level.canSeeSky(victim.blockPosition()))
                strike(p, ItemStack.EMPTY, victim.position());
        });
        // Conduct- on a barrel: the hit sheds charge into the ground; the target takes less.
        AttunementKinds.onStrike("grounded_round", (event, a) ->
                event.setAmount(event.getAmount() * Math.max(0f, 1f - a.level() * GROUND_PER_LEVEL)));
        AttunementKinds.onStrike("channel", (event, a) -> {
            if (event.getSource().getEntity() instanceof Player wielder)
                call(wielder, StrikeSource.weapon(wielder, event.getSource()), event.getEntity().position());
        });
    }

    /**
     * A drawing head's blow in a thunderstorm under open sky always lands a bolt at {@code at}: the victim of a hit, the
     * point struck by a slam. An insulated grip spares the wielder the bolt they called, not anyone else near it.
     */
    public static void call(Player wielder, ItemStack weapon, Vec3 at) {
        if (!(wielder.level() instanceof ServerLevel level) || !level.isThundering() || !level.canSeeSky(BlockPos.containing(at)))
            return;
        boolean draws = false;
        for (MaterialPerks.Attunement a : MaterialPerks.attunements(weapon))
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
        if (insulated(weapon))
            bolt.getPersistentData().putUUID(SPARED, wielder.getUUID());
        level.addFreshEntity(bolt);
    }

    /** Whatever the holder's handle is made of insulates, by the same rule as the shock hazard. */
    static boolean insulated(ItemStack stack) {
        GearBuild design = ModularStacks.build(stack);
        if (design == null)
            return false;
        GearBuild.Fill grip = design.fill("handle") != null ? design.fill("handle") : design.fill("grip");
        Material m = grip == null ? null : MaterialTable.get().materials().get(GearBake.main(grip, GearData.known()));
        return m != null && Exposure.conduction(m) == Exposure.Conduction.INSULATES;
    }

    /** Chance per second, per level of worn rod, that a storm under open sky strikes the wearer. [OPEN] until played */
    private static final float ROD_CHANCE = 0.03f;
    /** Charge a bolt that strikes a rod wearer puts into each Charge tool they carry. [OPEN] until played */
    private static final float ROD_CHARGE = 8f;
    /** Blocks around a machine whose housing is a rod within which a storm's bolt is drawn onto it. [OPEN] until played */
    private static final int ROD_REACH = 16;

    private static int worn(LivingEntity entity, String kind) {
        int n = 0;
        for (ItemStack worn : GearKinds.worn(entity))
            n += TideKinds.level(worn, kind);
        return n;
    }

    /** Whether a held tool is baffled: lightning never strikes its holder. */
    private static boolean baffled(LivingEntity entity) {
        return TideKinds.level(entity.getMainHandItem(), "lightproof") > 0 || TideKinds.level(entity.getOffhandItem(), "lightproof") > 0;
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!(player.level() instanceof ServerLevel level) || player.tickCount % 20 != 0 || !level.isThundering()
                || !level.canSeeSky(player.blockPosition()))
            return;
        int rod = worn(player, "rod");
        if (rod > 0 && player.getRandom().nextFloat() < ROD_CHANCE * rod) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
                bolt.moveTo(player.position());
                level.addFreshEntity(bolt);
            }
        }
        ItemStack held = player.getMainHandItem();
        float chance = 0f;
        for (MaterialPerks.Attunement a : MaterialPerks.attunements(held))
            if (a.kind().equals("channel") && Exposure.conduction(a.material()) == Exposure.Conduction.CONDUCTS)
                chance += DRAW_CHANCE * a.level() * Math.min(1f, a.material().electrical().conductivity().orElse(DRAW_UNMEASURED));
        if (chance <= 0f || player.getRandom().nextFloat() >= chance)
            return;
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt == null)
            return;
        bolt.moveTo(player.position());
        bolt.setVisualOnly(insulated(held));
        level.addFreshEntity(bolt);
    }

    private static int shed(LivingEntity entity) {
        int n = 0;
        for (ItemStack worn : GearKinds.worn(entity))
            n += TideKinds.level(worn, "shed");
        return n;
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (!event.getSource().is(DamageTypes.LIGHTNING_BOLT))
            return;
        int shed = shed(event.getEntity());
        if (shed > 0)
            event.setAmount(event.getAmount() * Math.max(0f, 1f - shed * SHED_PER_LEVEL));
    }

    @SubscribeEvent
    public static void onStruck(EntityStruckByLightningEvent event) {
        CompoundTag tag = event.getLightning().getPersistentData();
        if (tag.hasUUID(SPARED) && tag.getUUID(SPARED).equals(event.getEntity().getUUID())) {
            event.setCanceled(true);
            return;
        }
        if (event.getEntity() instanceof LivingEntity living && (shed(living) >= SHED_TURNS_ASIDE || baffled(living))) {
            event.setCanceled(true);
            return;
        }
        // A rod draws the charge in: every Charge tool the wearer carries takes it.
        if (event.getEntity() instanceof Player p && worn(p, "rod") > 0) {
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
