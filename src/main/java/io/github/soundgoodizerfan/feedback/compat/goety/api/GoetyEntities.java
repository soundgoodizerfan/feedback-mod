// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.goety.api;

import com.Polarice3.Goety.common.entities.ally.undead.zombie.ZombieServant;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.magic.NuclearCore;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Entity types that exist only with Goety. */
final class GoetyEntities {

    private GoetyEntities() {
    }

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Feedback.MOD_ID);

    static final DeferredHolder<EntityType<?>, EntityType<GhoulServant>> GHOUL = ENTITIES.register("ghoul_servant",
            () -> EntityType.Builder.<GhoulServant>of(GhoulServant::new, MobCategory.MISC).sized(0.6f, 1.95f).clientTrackingRange(8)
                    .build("ghoul_servant"));
    static final DeferredHolder<EntityType<?>, EntityType<SuperMutant>> SUPER_MUTANT = ENTITIES.register("super_mutant",
            () -> EntityType.Builder.<SuperMutant>of(SuperMutant::new, MobCategory.MISC).sized(2.4f, 3.2f).clientTrackingRange(10)
                    .build("super_mutant"));

    static void register(IEventBus modBus) {
        io.github.soundgoodizerfan.feedback.compat.Interop.register(io.github.soundgoodizerfan.feedback.compat.goety.GoetyLink.MOD, ENTITIES, modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(GHOUL.get(), ZombieServant.setCustomAttributes().build());
            event.put(SUPER_MUTANT.get(), SuperMutant.attributes().build());
        });
        NuclearCore.rise = (level, owner, at) -> GhoulServant.raise(level, owner, at, (float) Attributes.ATTACK_DAMAGE.value().getDefaultValue());
        if (FMLEnvironment.dist == Dist.CLIENT)
            GoetyEntitiesClient.register(modBus);
    }
}
