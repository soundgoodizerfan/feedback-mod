// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.combat.cast.JewelEffects.Ctx;
import io.github.soundgoodizerfan.feedback.combat.cast.JewelEffects.Effect;
import io.github.soundgoodizerfan.feedback.combat.cast.JewelTuning.Tier;
import io.github.soundgoodizerfan.feedback.modular.attunement.QuellKinds;
import io.github.soundgoodizerfan.feedback.modular.attunement.ReservoirKinds;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Moros and Thelema sides of the jewel casts: Echo and Lag (a blow again, a blow put off), Mark and Decoy, Pack and Lone, Wager and Hedge,
 * Felling and Prune, Anchor and Recall, Spill and Reservoir (experience), Forget and Lore, Chromatic and the arcane and decay guards.
 */
final class JewelFate {

    private JewelFate() {
    }

    static final Map<String, Effect> TABLE = new HashMap<>();

    private static void put(String key, Tier tier, JewelEffects.Act aimed, JewelEffects.Act burst) {
        TABLE.put(key, new Effect(tier, aimed, burst));
    }

    static {
        put("forget_mirror", Tier.LOW, JewelFate::markAimed, JewelFate::markAll);
        put("felling", Tier.HIGH, c -> fell(c, false), c -> fell(c, true));
        put("felling_mirror", Tier.LOW, JewelFate::pruneAimed, JewelFate::pruneAll);
        put("recall", Tier.HIGH, JewelFate::anchorAimed, JewelFate::anchorAll);
        put("recall_mirror", Tier.HIGH, JewelFate::recallAimed, JewelFate::snapBack);
        put("reservoir", Tier.LOW, JewelFate::spillAimed, JewelFate::spillOwn);
        put("reservoir_mirror", Tier.LOW, JewelFate::passXp, JewelFate::gatherOrbs);
        put("forget", Tier.MEDIUM, c -> JewelSoul.forget(c, e -> true, true), c -> JewelSoul.forget(c, e -> true, false));
        put("chromatic_mirror", Tier.LOW, JewelFate::dyeAimed, JewelFate::dyeAll);
        put("quell", Tier.MEDIUM, c -> quellAimed(c, false), c -> quellAll(c, false));
        put("quell_mirror", Tier.LOW, c -> quellAimed(c, true), c -> quellAll(c, true));
    }

    // ---- Mark -------------------------------------------------------------------------------------------------------

    private static boolean markAimed(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target == null || !JewelEffects.harmable(c, target))
            return false;
        target.addEffect(new MobEffectInstance(MobEffects.GLOWING, c.ticks(), 0));
        JewelStates.put(target, JewelStates.MARK, c.level(), c.ticks(), 1);
        return true;
    }

    private static boolean markAll(Ctx c) {
        List<LivingEntity> near = JewelEffects.around(c).stream().filter(e -> e instanceof Enemy).toList();
        near.forEach(e -> e.addEffect(new MobEffectInstance(MobEffects.GLOWING, c.ticks(), 0)));
        return !near.isEmpty();
    }

    // ---- Felling, Prune ----------------------------------------------------------------------------------------------------

    private static boolean wood(BlockState s) {
        return s.is(BlockTags.LOGS);
    }

    private static boolean breakAt(Ctx c, BlockPos pos) {
        var level = c.p().serverLevel();
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getDestroySpeed(level, pos) < 0 || !JewelEffects.mayChange(c, pos))
            return false;
        if (net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.level.BlockEvent.BreakEvent(level, pos, state, c.p())).isCanceled())
            return false;
        return level.destroyBlock(pos, true, c.p());
    }

    /** The logs joined to {@code from}, nearest first, up to {@code most}. */
    private static List<BlockPos> trunk(Ctx c, BlockPos from, int most) {
        var level = c.p().level();
        List<BlockPos> out = new java.util.ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>(List.of(from));
        while (!queue.isEmpty() && out.size() < most) {
            BlockPos at = queue.poll();
            if (!seen.add(at) || !wood(level.getBlockState(at)))
                continue;
            out.add(at);
            for (BlockPos n : BlockPos.betweenClosed(at.offset(-1, 0, -1), at.offset(1, 1, 1)))
                queue.add(n.immutable());
        }
        return out;
    }

    private static boolean fell(Ctx c, boolean all) {
        int most = 24 + 12 * c.level();
        List<BlockPos> logs = new java.util.ArrayList<>();
        if (all) {
            BlockPos at = c.p().blockPosition();
            int r = 3 + c.level();
            Set<BlockPos> taken = new HashSet<>();
            for (BlockPos pos : BlockPos.betweenClosed(at.offset(-r, 0, -r), at.offset(r, 6, r)))
                if (wood(c.p().level().getBlockState(pos)) && !taken.contains(pos) && logs.size() < most)
                    for (BlockPos t : trunk(c, pos.immutable(), most - logs.size()))
                        if (taken.add(t))
                            logs.add(t);
        } else {
            BlockHitResult hit = JewelEffects.aimedBlock(c, false);
            if (hit != null && wood(c.p().level().getBlockState(hit.getBlockPos())))
                logs = trunk(c, hit.getBlockPos(), most);
        }
        int n = 0;
        for (BlockPos pos : logs)
            if (breakAt(c, pos))
                n++;
        JewelEffects.puff(c, ParticleTypes.POOF, c.p().position().add(0, 1, 0), 12);
        return n > 0;
    }

    private static boolean pruneAimed(Ctx c) {
        BlockHitResult hit = JewelEffects.aimedBlock(c, false);
        if (hit == null)
            return false;
        BlockState s = c.p().level().getBlockState(hit.getBlockPos());
        return (wood(s) || s.is(BlockTags.LEAVES)) && breakAt(c, hit.getBlockPos());
    }

    /** Leaves within reach, and the logs that touch air. */
    private static boolean pruneAll(Ctx c) {
        BlockPos at = c.p().blockPosition();
        int r = 2 + c.level(), n = 0;
        var level = c.p().level();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-r, -1, -r), at.offset(r, r + 2, r))) {
            if (n >= 40)
                break;
            BlockState s = level.getBlockState(pos);
            if ((s.is(BlockTags.LEAVES) || wood(s) && level.getBlockState(pos.below()).isAir()) && breakAt(c, pos.immutable()))
                n++;
        }
        JewelEffects.puff(c, ParticleTypes.POOF, c.p().position().add(0, 1, 0), 12);
        return n > 0;
    }

    // ---- Anchor, Recall ----------------------------------------------------------------------------------------------------

    private static void plant(Ctx c, LivingEntity e) {
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, c.ticks(), 9));
        e.addEffect(new MobEffectInstance(MobEffects.JUMP, c.ticks(), 128));
        JewelStates.put(e, JewelStates.STAND, c.level(), c.ticks(), -1);
    }

    private static boolean anchorAimed(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target == null || !JewelEffects.harmable(c, target))
            return false;
        plant(c, target);
        JewelEffects.puff(c, ParticleTypes.PORTAL, target.position(), 14);
        return true;
    }

    private static boolean anchorAll(Ctx c) {
        JewelEffects.around(c).forEach(e -> plant(c, e));
        plant(c, c.p());
        JewelEffects.puff(c, ParticleTypes.PORTAL, c.p().position(), 24);
        return true;
    }

    /** Pulls the caster's thrown trident, or the aimed loose item, back to the caster. */
    private static boolean recallAimed(Ctx c) {
        AABB reach = c.p().getBoundingBox().inflate(JewelTuning.AIM_RANGE);
        for (ThrownTrident t : c.p().level().getEntitiesOfClass(ThrownTrident.class, reach, t -> t.getOwner() == c.p())) {
            Vec3 d = c.p().getEyePosition().subtract(t.position());
            t.setDeltaMovement(d.normalize().scale(Math.min(2.5, d.length() / 4 + 0.8)));
            t.hurtMarked = true;
            return true;
        }
        for (var item : c.p().level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, reach)) {
            if (item.position().subtract(c.p().getEyePosition()).normalize().dot(c.p().getLookAngle()) > JewelTuning.AIM_DOT - 0.05) {
                item.setDeltaMovement(c.p().position().subtract(item.position()).normalize().scale(1.1).add(0, 0.2, 0));
                item.hurtMarked = true;
                return true;
            }
        }
        return false;
    }

    /** Back to where the caster stood about five seconds ago, if the spot is clear. */
    private static boolean snapBack(Ctx c) {
        Vec3 there = JewelStates.trailEnd(c.p());
        if (there == null || !c.p().level().noCollision(c.p(), c.p().getBoundingBox().move(there.subtract(c.p().position()))))
            return false;
        JewelEffects.puff(c, ParticleTypes.PORTAL, c.p().position().add(0, 1, 0), 20);
        c.p().teleportTo(there.x, there.y, there.z);
        c.p().fallDistance = 0;
        JewelEffects.puff(c, ParticleTypes.PORTAL, there.add(0, 1, 0), 20);
        return true;
    }

    // ---- Spill, Reservoir ----------------------------------------------------------------------------------------------------

    private static void orbs(Ctx c, Vec3 at, int points) {
        ExperienceOrb.award(c.p().serverLevel(), at, points);
    }

    /** Bursts the experience store of the aimed creature's held item into orbs, a fifth more. */
    private static boolean spillAimed(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target == null)
            return false;
        int took = ReservoirKinds.take(target.getMainHandItem(), Integer.MAX_VALUE);
        if (took <= 0)
            return false;
        orbs(c, target.position().add(0, 1, 0), (int) Math.ceil(took * 1.2));
        return true;
    }

    /** Scatters the stores the caster carries as richer orbs. */
    private static boolean spillOwn(Ctx c) {
        int took = 0;
        for (var s : c.p().getInventory().items)
            if (s != c.stone())
                took += ReservoirKinds.take(s, Integer.MAX_VALUE);
        took += ReservoirKinds.take(c.p().getOffhandItem(), Integer.MAX_VALUE);
        if (took <= 0)
            return false;
        orbs(c, c.p().position().add(0, 1, 0), (int) Math.ceil(took * 1.2));
        return true;
    }

    private static boolean passXp(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        int give = (int) Math.min(io.github.soundgoodizerfan.feedback.modular.research.Researching.points(c.p()), 10 * c.level());
        if (!(target instanceof Player other) || give <= 0 || other == c.p())
            return false;
        c.p().giveExperiencePoints(-give);
        other.giveExperiencePoints(give);
        JewelEffects.puff(c, ParticleTypes.HAPPY_VILLAGER, other.getBoundingBox().getCenter(), 8);
        return true;
    }

    /** Gathers the orbs near into the stone's own store; what does not fit stays as an orb. */
    private static boolean gatherOrbs(Ctx c) {
        int total = 0;
        List<ExperienceOrb> orbs = c.p().level().getEntitiesOfClass(ExperienceOrb.class, c.p().getBoundingBox().inflate(c.radius() * 2), o -> !ReservoirKinds.leaked(o));
        for (ExperienceOrb o : orbs)
            total += o.getValue();
        if (total <= 0)
            return false;
        int stored = ReservoirKinds.add(c.stone(), total);
        if (stored <= 0)
            return false;
        orbs.forEach(Entity::discard);
        if (total > stored)
            orbs(c, c.p().position(), total - stored);
        return true;
    }

    // ---- Quell, Kindle -------------------------------------------------------------------------------------------------------

    private static void quell(Ctx c, LivingEntity e, boolean kindle) {
        if (kindle)
            QuellKinds.kindle(e, c.level(), c.ticks());
        else
            QuellKinds.silence(e, c.ticks());
        JewelEffects.puff(c, kindle ? ParticleTypes.ENCHANT : ParticleTypes.SMOKE, e.getBoundingBox().getCenter(), 14);
    }

    private static boolean quellAimed(Ctx c, boolean kindle) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target == null || !JewelEffects.harmable(c, target))
            return false;
        quell(c, target, kindle);
        return true;
    }

    private static boolean quellAll(Ctx c, boolean kindle) {
        List<LivingEntity> near = JewelEffects.around(c);
        near.forEach(e -> quell(c, e, kindle));
        return !near.isEmpty();
    }

    // ---- Chromatic -----------------------------------------------------------------------------------------------------------

    private static DyeColor next(DyeColor from) {
        return DyeColor.byId((from.getId() + 1) % 16);
    }

    /** The block of the same kind in the next colour, or null: the colour is the dye name that starts the block's id. */
    private static BlockState turned(BlockState state) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        for (DyeColor d : DyeColor.values()) {
            String path = id.getPath();
            if (path.startsWith(d.getName() + "_")) {
                Block other = BuiltInRegistries.BLOCK.get(id.withPath(next(d).getName() + path.substring(d.getName().length())));
                return other == state.getBlock() ? null : other.withPropertiesOf(state);
            }
        }
        return null;
    }

    private static boolean dyeAimed(Ctx c) {
        LivingEntity target = JewelEffects.aimedAt(c);
        if (target instanceof Sheep sheep) {
            sheep.setColor(next(sheep.getColor()));
            JewelEffects.puff(c, ParticleTypes.HAPPY_VILLAGER, sheep.getBoundingBox().getCenter(), 8);
            return true;
        }
        BlockHitResult hit = JewelEffects.aimedBlock(c, false);
        if (hit == null || !JewelEffects.mayChange(c, hit.getBlockPos()))
            return false;
        BlockState turned = turned(c.p().level().getBlockState(hit.getBlockPos()));
        if (turned == null)
            return false;
        c.p().level().setBlockAndUpdate(hit.getBlockPos(), turned);
        JewelEffects.puff(c, ParticleTypes.HAPPY_VILLAGER, Vec3.atCenterOf(hit.getBlockPos()), 8);
        return true;
    }

    private static boolean dyeAll(Ctx c) {
        List<Sheep> sheep = c.p().level().getEntitiesOfClass(Sheep.class, c.p().getBoundingBox().inflate(c.radius() * 2));
        sheep.forEach(s -> s.setColor(DyeColor.byId(c.p().getRandom().nextInt(16))));
        JewelEffects.puff(c, ParticleTypes.HAPPY_VILLAGER, c.p().position().add(0, 1, 0), 24);
        return true;
    }
}
