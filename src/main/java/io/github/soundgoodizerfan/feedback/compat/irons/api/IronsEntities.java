// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.irons.api;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Zombie;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Entity types that exist only with Iron's. */
final class IronsEntities {

    private IronsEntities() {
    }

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Feedback.MOD_ID);

    static final DeferredHolder<EntityType<?>, EntityType<IronsGhoul>> GHOUL = ENTITIES.register("irons_ghoul",
            () -> EntityType.Builder.<IronsGhoul>of(IronsGhoul::new, MobCategory.MISC).sized(0.6f, 1.95f).clientTrackingRange(8)
                    .build("irons_ghoul"));

    static void register(IEventBus modBus) {
        io.github.soundgoodizerfan.feedback.compat.Interop.register(io.github.soundgoodizerfan.feedback.compat.Interop.IRONS_SPELLBOOKS, ENTITIES, modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(GHOUL.get(), Zombie.createAttributes().build()));
        if (FMLEnvironment.dist == Dist.CLIENT)
            IronsEntitiesClient.register(modBus);
    }
}
