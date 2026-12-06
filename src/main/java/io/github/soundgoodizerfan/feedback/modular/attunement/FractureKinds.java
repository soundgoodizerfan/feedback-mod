// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.Interop;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/**
 * {@code shatter} (Fracture Soul, Occultism's one enchantment): a kill made with the part may break the victim's soul off whole as
 * Occultism's shattered soul shard, which its resurrection ritual takes. A pivot mast's head does the same for what it strikes dead.
 * {@code liberate} (the + side, Anima) frees the soul instead: what the part kills heals the wielder a little.
 *
 * <p>Taken from Occultism (klikli-dev, MIT; read in its loot handler): the shard item, the entity data it carries (the victim saved at
 * full health, calm), the deny tag, that players and familiars are spared, and the chance per level (its shipped config figure).
 * Rejected: any code, and reading its server config.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class FractureKinds {

    private static final float CHANCE_PER_LEVEL = 0.17f;
    /** Entity data: the level of a machine head mid-strike, so a death inside that strike knows it. */
    private static final String MACHINE = "feedback:shatter";

    private static final ResourceLocation SHARD = ResourceLocation.fromNamespaceAndPath(Interop.OCCULTISM, "soul_shattered");
    private static final TagKey<EntityType<?>> DENY = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(Interop.OCCULTISM, "soul_shattered_deny_list"));

    private FractureKinds() {
    }

    /** Call before a machine head hurts {@code target}, and {@link #machineStruck} after. */
    public static void machineStriking(LivingEntity target, ItemStack head) {
        int level = head.isEmpty() ? 0 : TideKinds.level(head, "shatter");
        if (level > 0)
            target.getPersistentData().putInt(MACHINE, level);
        int free = head.isEmpty() ? 0 : TideKinds.level(head, "liberate");
        if (free > 0)
            target.getPersistentData().putInt(MACHINE_FREE, free);
    }

    /** Marks {@code target} so that a kill by the next blow leaves a soul shard (shatter) or heals players near it (free); {@link #machineStruck} clears it. */
    public static void markStrike(LivingEntity target, boolean shatter, int level) {
        target.getPersistentData().putInt(shatter ? MACHINE : MACHINE_FREE, level);
    }

    public static void machineStruck(LivingEntity target) {
        target.getPersistentData().remove(MACHINE);
        target.getPersistentData().remove(MACHINE_FREE);
    }

    /** Health a freed soul gives, per level, and the reach within which a machine's kill heals the players near it. [OPEN] until played */
    private static final float FREED_HEAL_PER_LEVEL = 1.5f;
    private static final double FREED_REACH = 6;
    /** Entity data: the level of a freeing machine head mid-strike. */
    private static final String MACHINE_FREE = "feedback:liberate";

    /** {@code liberate}, the + side: what the part kills gives its soul up to the wielder, who is healed a little. A machine head heals the players near the kill. */
    @SubscribeEvent
    public static void onKill(net.neoforged.neoforge.event.entity.living.LivingDeathEvent event) {
        LivingEntity killed = event.getEntity();
        if (killed.level().isClientSide)
            return;
        int machine = killed.getPersistentData().getInt(MACHINE_FREE);
        if (machine > 0) {
            for (Player p : killed.level().getEntitiesOfClass(Player.class, killed.getBoundingBox().inflate(FREED_REACH)))
                p.heal(FREED_HEAL_PER_LEVEL * machine);
            return;
        }
        if (event.getSource().getEntity() instanceof LivingEntity killer && !killer.getWeaponItem().isEmpty()) {
            int level = TideKinds.level(killer.getWeaponItem(), "liberate");
            if (level > 0)
                killer.heal(FREED_HEAL_PER_LEVEL * level);
        }
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity killed = event.getEntity();
        if (!ModList.get().isLoaded(Interop.OCCULTISM) || killed.level().isClientSide)
            return;
        int level = killed.getPersistentData().getInt(MACHINE);
        if (level == 0 && event.getSource().getEntity() instanceof LivingEntity killer && !killer.getWeaponItem().isEmpty())
            level = TideKinds.level(killer.getWeaponItem(), "shatter");
        if (level <= 0 || killed instanceof Player || killed.getType().is(DENY) || familiar(killed.getClass())
                || killed.getRandom().nextFloat() >= level * CHANCE_PER_LEVEL)
            return;
        String id = killed.getEncodeId();
        Item shard = BuiltInRegistries.ITEM.get(SHARD);
        if (id == null || shard == net.minecraft.world.item.Items.AIR)
            return;
        float health = killed.getHealth();
        killed.setHealth(killed.getMaxHealth());
        killed.resetFallDistance();
        killed.removeAllEffects();
        CompoundTag data = new CompoundTag();
        data.putString("id", id);
        data = killed.saveWithoutId(data);
        data.getCompound("NeoForgeData").remove(MACHINE);
        killed.setHealth(health);
        ItemStack out = new ItemStack(shard);
        out.set(DataComponents.ENTITY_DATA, CustomData.of(data));
        event.getDrops().add(new ItemEntity(killed.level(), killed.getX(), killed.getY(), killed.getZ(), out));
        Feedback.LOGGER.debug("Fracture: {} gave a shattered soul at level {}", id, level);
    }

    /** Whether the class is one of Occultism's familiars, told by its interface's name so no Occultism type is named. */
    private static boolean familiar(Class<?> type) {
        for (Class<?> c = type; c != null; c = c.getSuperclass())
            for (Class<?> face : c.getInterfaces())
                if (face.getSimpleName().equals("IFamiliar"))
                    return true;
        return false;
    }
}
