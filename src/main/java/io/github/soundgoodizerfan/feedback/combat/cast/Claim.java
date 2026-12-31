// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.Features;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.UUID;

/** A piece of a fighter's gear left lying by a cast: nothing burns it, and for a minute no other player picks it up. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Claim {

    private static final String KEY = "feedback_claim", OWNER = "owner", UNTIL = "until";

    /** The curio slot a cloak is worn in. */
    static final String CLOAK_SLOT = "body";

    private Claim() {
    }

    static void drop(Level level, Vec3 at, ItemStack stack, UUID owner) {
        if (stack.isEmpty())
            return;
        ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, stack);
        item.setInvulnerable(true);
        item.setUnlimitedLifetime();
        if (level.getHeight(Heightmap.Types.MOTION_BLOCKING, item.getBlockX(), item.getBlockZ()) <= level.getMinBuildHeight())
            item.setNoGravity(true); // nothing under it to lie on: it hangs there
        item.setDefaultPickUpDelay();
        if (owner != null) {
            CompoundTag tag = new CompoundTag();
            tag.putUUID(OWNER, owner);
            tag.putLong(UNTIL, level.getGameTime() + BareTuning.CLAIM_TICKS);
            item.getPersistentData().put(KEY, tag);
        }
        level.addFreshEntity(item);
    }

    /** {@code stack} has gone over the edge of the world: back to its owner if they live, else it hangs just inside. */
    static void rescue(Level level, Vec3 at, ItemStack stack, UUID owner) {
        Player by = owner == null ? null : level.getPlayerByUUID(owner);
        if (by != null && by.isAlive())
            give(by, stack);
        else
            drop(level, new Vec3(at.x, level.getMinBuildHeight() + 2, at.z), stack, owner);
    }

    /** {@code stack} into {@code p}'s hands: a cloak on their shoulders if nothing hangs there, the rest in the inventory, else at their feet. */
    static void give(Player p, ItemStack stack) {
        if (!wear(p, stack) && !p.getInventory().add(stack))
            p.drop(stack, false);
    }

    private static boolean wear(Player p, ItemStack stack) {
        if (!Features.cloak(stack))
            return false;
        var inventory = CuriosApi.getCuriosInventory(p).orElse(null);
        var slot = inventory == null ? null : inventory.getCurios().get(CLOAK_SLOT);
        if (slot == null || slot.getSlots() == 0 || !slot.getStacks().getStackInSlot(0).isEmpty())
            return false;
        slot.getStacks().setStackInSlot(0, stack.copy());
        p.level().playSound(null, p, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.8f, 1f);
        return true;
    }

    @SubscribeEvent
    public static void onPickup(ItemEntityPickupEvent.Pre event) {
        ItemEntity item = event.getItemEntity();
        if (!item.getPersistentData().contains(KEY))
            return;
        CompoundTag tag = item.getPersistentData().getCompound(KEY);
        boolean own = tag.getUUID(OWNER).equals(event.getPlayer().getUUID());
        if (!own && item.level().getGameTime() < tag.getLong(UNTIL))
            event.setCanPickup(TriState.FALSE);
        else if (own && !item.hasPickUpDelay() && wear(event.getPlayer(), item.getItem())) {
            event.setCanPickup(TriState.FALSE);
            item.discard();
        }
    }
}
