// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.magic;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.core.electric.ElectricMember;
import io.github.soundgoodizerfan.feedback.core.electric.ElectricRules;
import io.github.soundgoodizerfan.feedback.core.hazard.FumeCloud;
import io.github.soundgoodizerfan.feedback.core.hazard.Radiation;
import io.github.soundgoodizerfan.feedback.core.unit.VoltageBand;
import io.github.soundgoodizerfan.feedback.instrument.Instruments;
import io.github.soundgoodizerfan.feedback.item.DosimeterItem;
import io.github.soundgoodizerfan.feedback.item.ItemTuning;
import io.github.soundgoodizerfan.feedback.process.Deforming;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FCombat;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** What the utility spells and foci do, whichever magic mod casts them. Each acts where the caster looks. */
public final class UtilityWorks {

    private UtilityWorks() {
    }

    private record Looked(Vec3 at, BlockPos pos, @Nullable LivingEntity struck, Direction face, boolean hit) {
    }

    private static Looked look(Work w) {
        HitResult hit = Aim.any(w.caster(), MagicTuning.AIM_RANGE);
        if (hit instanceof EntityHitResult e && e.getEntity() instanceof LivingEntity l)
            return new Looked(l.getBoundingBox().getCenter(), l.blockPosition(), l, Direction.UP, true);
        BlockHitResult b = (BlockHitResult) hit;
        return new Looked(b.getLocation(), b.getBlockPos(), null, b.getDirection(), b.getType() != HitResult.Type.MISS);
    }

    private static void sound(Work w, Vec3 at, net.minecraft.sounds.SoundEvent event, float pitch) {
        w.level().playSound(null, at.x, at.y, at.z, event, SoundSource.PLAYERS, 1f, pitch);
    }

    private static void tell(Work w, Component message) {
        if (w.caster() instanceof ServerPlayer player)
            player.sendSystemMessage(message);
    }

    private static boolean may(Work w, BlockPos pos) {
        return !(w.caster() instanceof net.minecraft.world.entity.player.Player p) || w.level().mayInteract(p, pos);
    }

    /** One beat of channelled heat on what the caster looks at. */
    public static void kilnHand(Work w) {
        Looked l = look(w);
        if (l.hit())
            MagicHeat.at(w, l.at(), l.pos(), l.struck(), MagicTuning.KILN_FLAME, MagicTuning.KILN_WORK * w.power());
    }

    public static void quench(Work w) {
        Looked l = look(w);
        if (l.hit())
            MagicHeat.quench(w, l.at(), l.pos(), l.struck(), MagicTuning.QUENCH_WORK * w.power());
    }

    /** One beat of channelled charge into the electric block looked at: a packet, in a band that rises with the cast's power. */
    public static void sparkCharge(Work w) {
        Looked l = look(w);
        if (!l.hit() || !(io.github.soundgoodizerfan.feedback.core.electric.ElectricPorts.at(w.level(), l.pos()) instanceof ElectricMember member) || member.role() == ElectricMember.Role.SOURCE)
            return;
        VoltageBand band = VoltageBand.values()[Math.max(0, Math.min(VoltageBand.EHV.ordinal(), (int) w.power() - 1))];
        member.onResolved(band, ElectricRules.packetEu(band), 1f, 1f, false);
        w.level().sendParticles(ParticleTypes.ELECTRIC_SPARK, l.at().x, l.at().y, l.at().z, 10, 0.3, 0.3, 0.3, 0.1);
        sound(w, l.at(), SoundEvents.LIGHTNING_BOLT_IMPACT, 2f);
    }

    /** Draws loose magnetic things, by their material's magnetism, toward the caster. */
    public static void lodestonePull(Work w) {
        var materials = MaterialTable.get().materials();
        Vec3 to = w.caster().getBoundingBox().getCenter();
        for (ItemEntity drop : w.level().getEntitiesOfClass(ItemEntity.class, w.caster().getBoundingBox().inflate(MagicTuning.PULL_RADIUS * w.power()))) {
            float magnetism = Material.find(materials, drop.getItem()).map(f -> f.material().separation().magnetism()).orElse(0f);
            if (magnetism <= 0.05f)
                continue;
            drop.setDeltaMovement(to.subtract(drop.position()).normalize().scale(0.3 + 0.5 * magnetism));
            drop.hurtMarked = true;
        }
        w.level().sendParticles(ParticleTypes.ELECTRIC_SPARK, to.x, to.y, to.z, 20, 1.5, 0.5, 1.5, 0);
        sound(w, to, SoundEvents.LODESTONE_COMPASS_LOCK, 0.8f);
    }

    /** Washes fire, radiation dose and contamination off a body and what it carries. */
    public static void lustration(Work w, LivingEntity on) {
        on.clearFire();
        Dose.purge(on, MagicTuning.LUSTRATION_DOSE * w.power());
        if (on instanceof ServerPlayer player)
            for (int i = 0; i < player.getInventory().getContainerSize(); i++)
                player.getInventory().getItem(i).remove(FDataComponents.CONTAMINATED.get());
        else
            for (ItemStack stack : on.getAllSlots())
                stack.remove(FDataComponents.CONTAMINATED.get());
        w.level().sendParticles(ParticleTypes.SPLASH, on.getX(), on.getY(1.0), on.getZ(), 60, 0.4, 0.5, 0.4, 0);
        sound(w, on.position(), SoundEvents.GENERIC_SPLASH, 1.6f);
    }

    /** Brings the loose items about the aimed spot into the caster's inventory. */
    public static void foldParcel(Work w) {
        Looked l = look(w);
        if (!l.hit() || !(w.caster() instanceof ServerPlayer player))
            return;
        for (ItemEntity drop : w.level().getEntitiesOfClass(ItemEntity.class, new AABB(l.at(), l.at()).inflate(2 * w.power()), e -> !e.hasPickUpDelay())) {
            w.level().sendParticles(ParticleTypes.REVERSE_PORTAL, drop.getX(), drop.getY(), drop.getZ(), 8, 0.1, 0.1, 0.1, 0.02);
            drop.playerTouch(player);
        }
        sound(w, l.at(), SoundEvents.ENDERMAN_TELEPORT, 1.5f);
    }

    /** Reads a creature in words: how hurt, what is on it, what dose it carries. A carried dosimeter gives the dose as a number. */
    public static void bloodAssay(Work w) {
        LivingEntity read = look(w).struck();
        if (read == null)
            read = w.caster();
        float share = read.getHealth() / read.getMaxHealth();
        MutableComponent line = Component.translatable("spell.feedback.assay.of", read.getDisplayName(), Component.translatable(
                "spell.feedback.assay." + (share > 0.9f ? "whole" : share > 0.6f ? "hurt" : share > 0.25f ? "badly" : "dying")));
        for (MobEffectInstance effect : read.getActiveEffects())
            line.append(", ").append(effect.getEffect().value().getDisplayName());
        if (read instanceof ServerPlayer player) {
            float dose = player.getData(FCombat.RADIATION_DOSE);
            line.append(", ").append(Component.translatable("spell.feedback.assay.dose." + (dose < 50 ? "none" : dose < 300 ? "some" : dose < 900 ? "much" : "grave")));
            if (w.caster() instanceof ServerPlayer caster
                    && caster.getInventory().hasAnyMatching(s -> s.getItem() instanceof DosimeterItem))
                line.append(" (" + Instruments.format(dose, ItemTuning.DOSIMETER_RESOLUTION) + " Ru s)");
        }
        tell(w, line);
        sound(w, read.position(), SoundEvents.HONEY_DRINK, 0.6f);
    }

    /** Short-lived rungs up the wall looked at. */
    public static void phantomRungs(Work w) {
        Looked l = look(w);
        if (!l.hit() || l.struck() != null || l.face().getAxis() == Direction.Axis.Y)
            return;
        BlockState rung = MagicBlocks.PHANTOM_RUNG.get().defaultBlockState().setValue(LadderBlock.FACING, l.face());
        BlockPos start = l.pos().relative(l.face());
        while (w.level().getBlockState(start.below()).isAir() && l.pos().getY() - start.getY() < 3 && rung.canSurvive(w.level(), start.below()))
            start = start.below();
        int placed = 0;
        for (int i = 0; i < MagicTuning.RUNG_COUNT * w.power(); i++) {
            BlockPos pos = start.above(i);
            if (!w.level().getBlockState(pos).canBeReplaced() || !rung.canSurvive(w.level(), pos) || !may(w, pos))
                break;
            w.level().setBlockAndUpdate(pos, rung);
            w.level().scheduleTick(pos, MagicBlocks.PHANTOM_RUNG.get(), MagicTuning.RUNG_TICKS + i * 2);
            placed++;
        }
        if (placed > 0)
            sound(w, l.at(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f);
    }

    /** One blow on the loose pieces at the aimed spot, or on the single piece the block there holds, through the deformation table. */
    public static void phantomSmith(Work w) {
        Looked l = look(w);
        if (!l.hit())
            return;
        var strength = new io.github.soundgoodizerfan.feedback.core.unit.St(MagicTuning.SMITH_STRENGTH.value() * w.power());
        boolean struck = false;
        for (ItemEntity drop : w.level().getEntitiesOfClass(ItemEntity.class, new AABB(l.at(), l.at()).inflate(0.8))) {
            var blow = Deforming.strike(drop.getItem().copyWithCount(1), strength, w.level());
            if (!blow.landed())
                continue;
            ItemStack rest = drop.getItem().copy();
            rest.shrink(1);
            if (rest.isEmpty())
                drop.setItem(blow.result());
            else {
                drop.setItem(rest);
                w.level().addFreshEntity(new ItemEntity(w.level(), drop.getX(), drop.getY(), drop.getZ(), blow.result()));
            }
            if (!blow.byproduct().isEmpty())
                net.minecraft.world.level.block.Block.popResource(w.level(), l.pos().above(), blow.byproduct());
            struck = true;
        }
        if (!struck && may(w, l.pos())
                && w.level().getCapability(Capabilities.ItemHandler.BLOCK, l.pos(), null) instanceof net.neoforged.neoforge.items.IItemHandlerModifiable items)
            for (int slot = 0; slot < items.getSlots() && !struck; slot++) {
                ItemStack held = items.getStackInSlot(slot);
                if (held.getCount() != 1)
                    continue;
                var blow = Deforming.strike(held, strength, w.level());
                if (blow.landed() && items.isItemValid(slot, blow.result())) {
                    items.setStackInSlot(slot, blow.result());
                    if (!blow.byproduct().isEmpty())
                        net.minecraft.world.level.block.Block.popResource(w.level(), l.pos().above(), blow.byproduct());
                    struck = true;
                }
            }
        if (struck) {
            w.level().sendParticles(ParticleTypes.CRIT, l.at().x, l.at().y + 0.2, l.at().z, 12, 0.2, 0.2, 0.2, 0.2);
            sound(w, l.at(), SoundEvents.ANVIL_LAND, 1.4f);
        }
    }

    /** Marks, through the walls, the blocks nearby of the same material as what the caster holds in the off hand. */
    public static void dowse(Work w) {
        var materials = MaterialTable.get().materials();
        var held = Material.find(materials, w.caster().getOffhandItem());
        if (held.isEmpty()) {
            tell(w, Component.translatable("spell.feedback.dowse.nothing"));
            return;
        }
        ResourceLocation wanted = held.get().id();
        mark(w, MagicTuning.ORE_RADIUS, state -> !state.isAir() && Material.find(materials, state.getBlock().asItem())
                .map(f -> f.id().equals(wanted)).orElse(false));
    }

    /** Marks the radioactive blocks and loose stacks nearby through the walls. */
    public static void geigerSight(Work w) {
        SpellLook.SIGHT.at(w.level(), w.caster(), w.caster().getBoundingBox().getCenter(), 0);
        var materials = MaterialTable.get().materials();
        mark(w, MagicTuning.SIGHT_RADIUS, state -> !state.isAir() && Radiation.blockActivity(state.getBlock(), materials) > 0);
        for (ItemEntity drop : w.level().getEntitiesOfClass(ItemEntity.class, w.caster().getBoundingBox().inflate(MagicTuning.SIGHT_RADIUS)))
            if (Radiation.activity(drop.getItem(), materials) > 0) {
                drop.setGlowingTag(true);
                io.github.soundgoodizerfan.feedback.core.Later.in(MagicTuning.SIGHT_TICKS, () -> drop.setGlowingTag(false));
            }
    }

    private static void mark(Work w, int radius, java.util.function.Predicate<BlockState> test) {
        int reach = (int) Math.round(radius * Math.sqrt(w.power()));
        BlockPos centre = w.caster().blockPosition();
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-reach, -reach, -reach), centre.offset(reach, reach, reach)))
            if (w.level().isLoaded(pos) && test.test(w.level().getBlockState(pos)))
                found.add(pos.immutable());
        found.sort(java.util.Comparator.comparingDouble(p -> p.distSqr(centre)));
        for (BlockPos pos : found.subList(0, Math.min(MagicTuning.SIGHT_MAX, found.size())))
            Sights.show(w.level(), pos, MagicTuning.SIGHT_TICKS);
        tell(w, Component.translatable(found.isEmpty() ? "spell.feedback.dowse.none" : "spell.feedback.dowse.found"));
        sound(w, w.caster().position(), SoundEvents.AMETHYST_CLUSTER_HIT, 1.6f);
    }

    /** Advances growth on the plants about the aimed spot. */
    public static void quickening(Work w) {
        Looked l = look(w);
        if (!l.hit())
            return;
        int reach = (int) Math.round(MagicTuning.GROW_RADIUS * Math.sqrt(w.power()));
        List<BlockPos> plants = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(l.pos().offset(-reach, -1, -reach), l.pos().offset(reach, 1, reach))) {
            BlockState state = w.level().getBlockState(pos);
            if (state.getBlock() instanceof BonemealableBlock grower && grower.isValidBonemealTarget(w.level(), pos, state) && may(w, pos))
                plants.add(pos.immutable());
        }
        for (int i = 0; i < MagicTuning.GROW_TRIES * w.power() && !plants.isEmpty(); i++) {
            BlockPos pos = plants.remove(w.level().random.nextInt(plants.size()));
            BlockState state = w.level().getBlockState(pos);
            if (state.getBlock() instanceof BonemealableBlock grower) {
                grower.performBonemeal(w.level(), w.level().random, pos, state);
                w.level().levelEvent(1505, pos, 8);
            }
        }
    }

    /** Says what the aimed block, or the loose stack there, is made of, in words. */
    public static void anatomy(Work w) {
        Looked l = look(w);
        if (!l.hit() || l.struck() != null)
            return;
        var drops = w.level().getEntitiesOfClass(ItemEntity.class, new AABB(l.at(), l.at()).inflate(0.6));
        ItemStack subject = drops.isEmpty() ? new ItemStack(w.level().getBlockState(l.pos()).getBlock()) : drops.get(0).getItem();
        var found = Material.find(MaterialTable.get().materials(), subject);
        if (found.isEmpty()) {
            tell(w, Component.translatable("spell.feedback.anatomy.unknown", subject.getHoverName()));
            return;
        }
        MutableComponent line = Component.translatable("spell.feedback.anatomy.of", subject.getHoverName(), materialName(found.get().id()));
        var parts = found.get().material().get(MaterialFacets.COMPOSITION).entrySet().stream()
                .sorted((a, b) -> Float.compare(b.getValue(), a.getValue())).toList();
        for (int i = 0; i < parts.size(); i++)
            line.append(i == 0 ? ": " : ", ").append(materialName(parts.get(i).getKey()));
        tell(w, line);
        sound(w, l.at(), SoundEvents.SCULK_CLICKING, 1.2f);
    }

    private static Component materialName(ResourceLocation id) {
        return Component.translatable("material." + id.getNamespace() + "." + id.getPath());
    }

    /** Gathers the loose items about the caster's aim into one heap there. */
    public static void gravedigger(Work w) {
        Looked l = look(w);
        if (!l.hit())
            return;
        Vec3 heap = l.at().add(0, 0.4, 0);
        for (ItemEntity drop : w.level().getEntitiesOfClass(ItemEntity.class, new AABB(heap, heap).inflate(MagicTuning.GATHER_RADIUS * w.power()))) {
            w.level().sendParticles(ParticleTypes.SOUL, drop.getX(), drop.getY(), drop.getZ(), 2, 0.1, 0.1, 0.1, 0.02);
            drop.teleportTo(heap.x, heap.y, heap.z);
            drop.setDeltaMovement(Vec3.ZERO);
        }
        sound(w, heap, SoundEvents.SKELETON_AMBIENT, 0.6f);
    }

    /** A gust into what is looked at: fires there burn harder for the draught, and gas clouds are blown apart. */
    public static void bellows(Work w) {
        Looked l = look(w);
        for (int i = 0; i < 4; i++)
            if (FumeCloud.take(w.level(), l.at(), 6f) == 0)
                break;
        Vec3 way = w.caster().getLookAngle();
        w.level().sendParticles(ParticleTypes.GUST, l.at().x, l.at().y, l.at().z, 1, 0, 0, 0, 0);
        sound(w, l.at(), SoundEvents.BREEZE_SHOOT, 0.8f);
        for (LivingEntity body : w.level().getEntitiesOfClass(LivingEntity.class, new AABB(l.at(), l.at()).inflate(1.5), e -> e != w.caster())) {
            body.push(way.x * 0.6 * w.power(), 0.2, way.z * 0.6 * w.power());
            body.hurtMarked = true;
        }
        if (l.hit() && l.struck() == null) {
            var air = new io.github.soundgoodizerfan.feedback.core.unit.Mb(MagicTuning.BELLOWS_AIR * w.power());
            if (w.level().getBlockEntity(l.pos()) instanceof io.github.soundgoodizerfan.feedback.machine.bellows.Blown blown)
                blown.addAir(air);
            else
                io.github.soundgoodizerfan.feedback.machine.bellows.BellowsBlockEntity.blowAround(w.level(), l.pos(), air);
        }
    }

    /** Sneak-cast marks a tank or pool; a plain cast moves a bucket of its fluid into the one looked at. */
    public static void siphon(Work w, ItemStack focus) {
        if (!(w.caster() instanceof ServerPlayer player))
            return;
        BlockHitResult hit = Aim.block(player, MagicTuning.AIM_RANGE, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() == HitResult.Type.MISS)
            return;
        BlockPos pos = hit.getBlockPos();
        if (player.isShiftKeyDown()) {
            focus.set(FDataComponents.SPELL_MARK.get(), GlobalPos.of(w.level().dimension(), pos));
            tell(w, Component.translatable("spell.feedback.mark.set"));
            return;
        }
        GlobalPos from = focus.get(FDataComponents.SPELL_MARK.get());
        if (from == null || from.dimension() != w.level().dimension() || !w.level().isLoaded(from.pos()) || !may(w, from.pos()) || !may(w, pos)) {
            tell(w, Component.translatable("spell.feedback.mark.missing"));
            return;
        }
        IFluidHandler source = w.level().getCapability(Capabilities.FluidHandler.BLOCK, from.pos(), null);
        IFluidHandler sink = w.level().getCapability(Capabilities.FluidHandler.BLOCK, pos, null);
        if (sink == null)
            return;
        int amount = Math.round(MagicTuning.SIPHON_MB * w.power());
        if (source != null)
            FluidUtil.tryFluidTransfer(sink, source, amount, true);
        else {
            var fluid = w.level().getFluidState(from.pos());
            var stack = new net.neoforged.neoforge.fluids.FluidStack(fluid.getType(), 1000);
            // Only a bare fluid block: a waterlogged stair or chest is not the water in it.
            if (w.level().getBlockState(from.pos()).getBlock() instanceof net.minecraft.world.level.block.LiquidBlock
                    && fluid.isSource() && sink.fill(stack, IFluidHandler.FluidAction.SIMULATE) == 1000) {
                sink.fill(stack, IFluidHandler.FluidAction.EXECUTE);
                w.level().setBlockAndUpdate(from.pos(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            }
        }
        sound(w, hit.getLocation(), SoundEvents.BUCKET_EMPTY, 0.8f);
    }

    /** Sneak-cast marks a container; a plain cast sends the loose items about the aimed spot into it. */
    public static void relay(Work w, ItemStack focus) {
        if (!(w.caster() instanceof ServerPlayer player))
            return;
        Looked l = look(w);
        if (!l.hit())
            return;
        if (player.isShiftKeyDown()) {
            if (w.level().getCapability(Capabilities.ItemHandler.BLOCK, l.pos(), null) != null) {
                focus.set(FDataComponents.SPELL_MARK.get(), GlobalPos.of(w.level().dimension(), l.pos()));
                tell(w, Component.translatable("spell.feedback.mark.set"));
            }
            return;
        }
        GlobalPos to = focus.get(FDataComponents.SPELL_MARK.get());
        IItemHandler into = to == null || to.dimension() != w.level().dimension() || !w.level().isLoaded(to.pos()) || !may(w, to.pos()) ? null
                : w.level().getCapability(Capabilities.ItemHandler.BLOCK, to.pos(), null);
        if (into == null) {
            tell(w, Component.translatable("spell.feedback.mark.missing"));
            return;
        }
        for (ItemEntity drop : w.level().getEntitiesOfClass(ItemEntity.class, new AABB(l.at(), l.at()).inflate(2.5 * w.power()))) {
            ItemStack rest = ItemHandlerHelper.insertItemStacked(into, drop.getItem().copy(), false);
            if (rest.getCount() == drop.getItem().getCount())
                continue;
            w.level().sendParticles(ParticleTypes.REVERSE_PORTAL, drop.getX(), drop.getY(), drop.getZ(), 8, 0.1, 0.1, 0.1, 0.02);
            if (rest.isEmpty())
                drop.discard();
            else
                drop.setItem(rest);
        }
        sound(w, l.at(), SoundEvents.ENDERMAN_TELEPORT, 1.7f);
    }
}
