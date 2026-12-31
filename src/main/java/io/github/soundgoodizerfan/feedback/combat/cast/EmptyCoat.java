// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.registry.FEntities;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Empty Coat: the fighter's own cloak, left standing where they were, which whatever was after them goes for. Blows wear it and never break it.
 * It holds the real item, saved with the world, and drops it when its time is up or its owner is gone; its owner may take it back sooner by a use.
 */
public final class EmptyCoat extends ArmorStand {

    private static final EntityDataAccessor<ItemStack> CLOAK = SynchedEntityData.defineId(EmptyCoat.class, EntityDataSerializers.ITEM_STACK);

    private UUID owner;
    private int left = BareTuning.COAT_TICKS, struck;

    public EmptyCoat(EntityType<? extends EmptyCoat> type, Level level) {
        super(type, level);
    }

    static boolean act(ServerPlayer p) {
        ItemStack cloak = Features.takeCloak(p);
        if (cloak.isEmpty())
            return false;
        ServerLevel lv = p.serverLevel();
        EmptyCoat coat = new EmptyCoat(FEntities.EMPTY_COAT.get(), lv);
        coat.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0f);
        coat.yBodyRot = coat.yHeadRot = coat.yBodyRotO = coat.yHeadRotO = p.yBodyRot;
        coat.entityData.set(CLOAK, cloak);
        coat.owner = p.getUUID();
        coat.left = Casts.span(p, BareTuning.COAT_TICKS);
        lv.addFreshEntity(coat);
        Afterimage.lure(p, coat, coat.left, BareTuning.COAT_REACH);
        CastFx.pulse(lv, p.position().add(0, 1, 0), Vec3.ZERO, CastFx.SHADOW, 1.2f, 8);
        CastFx.sound(lv, p.position(), FSounds.CAST_VEIL.get(), 0.9f, 1f);
        return true;
    }

    /** Whether {@code e} is the cloak {@code p} left standing, which their own casts leave alone. */
    static boolean of(Player p, LivingEntity e) {
        return e instanceof EmptyCoat coat && p.getUUID().equals(coat.owner);
    }

    public ItemStack cloak() {
        return entityData.get(CLOAK);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CLOAK, ItemStack.EMPTY);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel lv) || isRemoved())
            return;
        Player by = owner == null ? null : lv.getPlayerByUUID(owner);
        if (--left <= 0 || by == null || !by.isAlive())
            fall();
    }

    /** The cloak drops where it stood. */
    private void fall() {
        if (isRemoved())
            return;
        ItemStack cloak = cloak();
        CastFx.shards((ServerLevel) level(), position().add(0, 1, 0), CastFx.SHADOW, 1f, 6);
        Afterimage.release(this, BareTuning.COAT_REACH);
        discard();
        Claim.drop(level(), position().add(0, 0.5, 0), cloak, owner);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved() || source.getEntity() == null || source.getEntity().getUUID().equals(owner) || tickCount - struck < BareTuning.COAT_EVERY)
            return false;
        struck = tickCount;
        ItemStack cloak = cloak().copy();
        cloak.setDamageValue(cloak.getDamageValue() + ModularStacks.cap(cloak, Math.max(1, Math.round(amount / BareTuning.COAT_DAMAGE_PER_WEAR))));
        entityData.set(CLOAK, cloak);
        playSound(SoundEvents.WOOL_HIT, 1f, 0.8f);
        return false;
    }

    /** Over the edge of the world the cloak goes back to its owner. */
    @Override
    protected void onBelowWorld() {
        if (!level().isClientSide && !isRemoved())
            Claim.rescue(level(), position(), cloak(), owner);
        discard();
    }

    @Override
    public void kill() {
        if (!level().isClientSide)
            fall();
    }

    @Override
    public InteractionResult interactAt(Player player, Vec3 at, InteractionHand hand) {
        if (!player.getUUID().equals(owner) && !level().isClientSide)
            return InteractionResult.PASS;
        if (!level().isClientSide && !isRemoved()) {
            ItemStack cloak = cloak();
            Afterimage.release(this, BareTuning.COAT_REACH);
            discard();
            Claim.give(player, cloak);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (!cloak().isEmpty())
            tag.put("cloak", cloak().save(registryAccess()));
        if (owner != null)
            tag.putUUID("owner", owner);
        tag.putInt("left", left);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(CLOAK, ItemStack.parseOptional(registryAccess(), tag.getCompound("cloak")));
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        left = tag.getInt("left");
    }
}
