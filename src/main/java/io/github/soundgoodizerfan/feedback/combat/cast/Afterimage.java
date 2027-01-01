// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.registry.FSounds;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.phys.Vec3;

/**
 * Afterimage: a roll through a blow leaves a standing copy of the roller where they were, and what was after them goes for it. The copy is an
 * armour stand to the client; here it is one that nothing can hurt, open or save, so the copied gear on it can never be taken.
 */
final class Afterimage extends ArmorStand {

    /** STAND-INS: ticks it stands, and how far off a creature falls for it. */
    private static final int TICKS = 50;
    private static final double REACH = 16;

    /** Ticks this one stands, and whether it gives off a living body's heat ({@link WarmBody}). */
    private final int stands;
    private final boolean warm;

    private Afterimage(ServerPlayer p, int stands, boolean warm) {
        super(p.level(), p.getX(), p.getY(), p.getZ());
        this.stands = stands;
        this.warm = warm;
        setYRot(p.getYRot());
        yBodyRot = yHeadRot = p.getYRot();
        setShowArms(true);
        setNoBasePlate(true);
        for (EquipmentSlot slot : EquipmentSlot.values())
            if (slot.getType() != EquipmentSlot.Type.ANIMAL_ARMOR)
                setItemSlot(slot, p.getItemBySlot(slot).copy());
        if (getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            ItemStack head = new ItemStack(Items.PLAYER_HEAD);
            head.set(DataComponents.PROFILE, new ResolvableProfile(p.getGameProfile()));
            setItemSlot(EquipmentSlot.HEAD, head);
        }
    }

    static void leave(ServerPlayer p) {
        leave(p, TICKS, false);
    }

    static Afterimage leave(ServerPlayer p, int stands, boolean warm) {
        ServerLevel lv = p.serverLevel();
        Afterimage copy = new Afterimage(p, stands, warm);
        lv.addFreshEntity(copy);
        lure(p, copy, stands, REACH);
        CastFx.pulse(lv, p.position().add(0, 1, 0), Vec3.ZERO, CastFx.SHADOW, 1.2f, 8);
        CastFx.sound(lv, p.position(), FSounds.CAST_VEIL.get(), 0.8f, 1.4f);
        return copy;
    }

    boolean warm() {
        return warm;
    }

    /** The copy goes now. */
    void fade() {
        CastFx.shards((ServerLevel) level(), position().add(0, 1, 0), CastFx.SHADOW, 1.2f, 6);
        release(this, REACH);
        discard();
    }

    /** Every creature after {@code p} within {@code reach} goes for {@code decoy} instead, for {@code ticks}. */
    static void lure(ServerPlayer p, LivingEntity decoy, int ticks, double reach) {
        for (LivingEntity e : Casts.near(p, p.position(), reach))
            if (e instanceof Mob m && m.getTarget() == p) {
                Evade.lose(m, p, ticks);
                m.setTarget(decoy);
                if (m.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET, net.minecraft.world.entity.ai.memory.MemoryStatus.REGISTERED))
                    m.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, decoy);
            }
    }

    /** {@code decoy} is about to go: whatever was after it looks for somebody else. */
    static void release(LivingEntity decoy, double reach) {
        for (Mob m : decoy.level().getEntitiesOfClass(Mob.class, decoy.getBoundingBox().inflate(reach * 2))) {
            if (m.getTarget() == decoy)
                m.setTarget(null);
            if (m.getBrain().getMemoryInternal(MemoryModuleType.ATTACK_TARGET) instanceof java.util.Optional<LivingEntity> o && o.orElse(null) == decoy)
                m.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount >= stands)
            fade();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public void kill() {
        discard();
    }

    @Override
    public InteractionResult interactAt(Player player, Vec3 at, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
