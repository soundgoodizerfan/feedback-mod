// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.occultism;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.HostMaterials;
import io.github.soundgoodizerfan.feedback.compat.Interop;
import io.github.soundgoodizerfan.feedback.modular.type.ModularFaces;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Two things Occultism (klikli-dev, MIT; read in its loot handler) does only for its own item ids, done here for a modular build with a
 * part of an Occultism material: a digging tool takes a covered otherworld block whole ({@code #occultism:otherworld_collects}), and a
 * bench knife that kills a player takes their head. Taken: the tag and the two outcomes. Rejected: a mixin into its handler (its tests
 * name its own items, so ours never reach them), its staff curio, any code.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class OccultismEvents {

    private static final TagKey<Block> COLLECTS = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(Interop.OCCULTISM, "otherworld_collects"));

    private OccultismEvents() {
    }

    private static boolean host(ItemStack stack) {
        ModularDesign design = ModularStacks.design(stack);
        return design != null && !ModularStacks.broken(stack) && design.parts().stream().anyMatch(p -> HostMaterials.of(p, Interop.OCCULTISM));
    }

    @SubscribeEvent
    public static void collect(BlockEvent.BreakEvent event) {
        Player player = event.getPlayer();
        if (!ModList.get().isLoaded(Interop.OCCULTISM) || player.isCreative() || !(event.getLevel() instanceof Level level)
                || !event.getState().is(COLLECTS))
            return;
        // The tier component is on exactly the builds that dig and have such a part (OccultismGear).
        var tier = BuiltInRegistries.DATA_COMPONENT_TYPE.get(ResourceLocation.fromNamespaceAndPath(Interop.OCCULTISM, "otherworld_tool_tier"));
        ItemStack held = player.getMainHandItem();
        if (tier == null || !held.has(tier) || !host(held))
            return;
        Block.popResource(level, event.getPos(), new ItemStack(event.getState().getBlock()));
        level.setBlock(event.getPos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        event.setCanceled(true);
        Feedback.LOGGER.debug("Occultism: collected {} whole", event.getState().getBlock().getDescriptionId());
    }

    @SubscribeEvent
    public static void head(LivingDeathEvent event) {
        if (!ModList.get().isLoaded(Interop.OCCULTISM) || !(event.getEntity() instanceof Player victim) || victim.level().isClientSide
                || !(event.getSource().getEntity() instanceof LivingEntity killer))
            return;
        ItemStack weapon = killer.getWeaponItem();
        if (!ModularFaces.benchKnife(weapon) || !host(weapon))
            return;
        ItemStack head = new ItemStack(Items.PLAYER_HEAD);
        head.set(DataComponents.PROFILE, new ResolvableProfile(victim.getGameProfile()));
        Block.popResource(victim.level(), victim.blockPosition(), head);
    }
}
