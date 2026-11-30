// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.entity;

import io.github.soundgoodizerfan.feedback.registry.FEntities;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A shield stood in the ground as cover: it stops what flies or walks into it, wears by what strikes it, and is taken
 * back by a use. It holds the whole item and drops it when it breaks off or the ground goes.
 */
public class PlantedShield extends Entity {

    private static final EntityDataAccessor<ItemStack> SHIELD = SynchedEntityData.defineId(PlantedShield.class, EntityDataSerializers.ITEM_STACK);
    /** [OPEN] stand-in: points of damage a point of wear soaks. */
    private static final float DAMAGE_PER_WEAR = 2f;

    public PlantedShield(EntityType<? extends PlantedShield> type, Level level) {
        super(type, level);
    }

    public static void stand(Level level, Vec3 at, float yaw, ItemStack shield) {
        PlantedShield planted = new PlantedShield(FEntities.PLANTED_SHIELD.get(), level);
        planted.moveTo(at.x, at.y, at.z, yaw, 0f);
        planted.entityData.set(SHIELD, shield);
        level.addFreshEntity(planted);
        planted.playSound(SoundEvents.SHIELD_BLOCK, 1f, 0.6f);
    }

    public ItemStack shield() {
        return entityData.get(SHIELD);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SHIELD, ItemStack.EMPTY);
    }

    @Override
    public boolean canBeCollidedWith() {
        return isAlive();
    }

    @Override
    public boolean isPickable() {
        return isAlive();
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && level().noCollision(this, getBoundingBox().move(0, -0.1, 0).setMaxY(getY())))
            fall();
    }

    /** The ground has gone: the shield drops as an item. */
    private void fall() {
        spawnAtLocation(shield());
        discard();
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!level().isClientSide && isAlive()) {
            ItemStack out = shield();
            if (!player.getInventory().add(out.copy()))
                spawnAtLocation(out);
            discard();
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level() instanceof ServerLevel level && isAlive()) {
            ItemStack shield = shield().copy();
            shield.hurtAndBreak(Math.max(1, Math.round(amount / DAMAGE_PER_WEAR)), level, null, item -> { });
            playSound(SoundEvents.SHIELD_BLOCK, 0.8f, 1f);
            if (shield.isEmpty())
                discard();
            else
                entityData.set(SHIELD, shield);
        }
        // Not "hurt": an arrow glances off it rather than vanishing into it.
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(SHIELD, ItemStack.parseOptional(registryAccess(), tag.getCompound("Shield")));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (!shield().isEmpty())
            tag.put("Shield", shield().save(registryAccess()));
    }
}
