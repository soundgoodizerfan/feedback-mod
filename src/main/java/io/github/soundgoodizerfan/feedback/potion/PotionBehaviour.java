// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.potion;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

import io.github.soundgoodizerfan.feedback.combat.cast.Stamina;
import io.github.soundgoodizerfan.feedback.registry.FEffects;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * What one effect does when a flask or spray lands, registered per effect id in {@link #BY_ID}: {@link PotionEffects} asks the effect's behaviour, never
 * a chain of {@code is(id, ...)}. An effect with no behaviour here is a plain status ({@link PotionEffects#apply}). A new special is one entry here.
 * The defaults are a plain status that mobs get too.
 */
public interface PotionBehaviour {

    /** The act on the place the flask lands (crops grow, ground is held, laced food shows itself); nothing by default. */
    default void place(ServerLevel level, Entity owner, Vec3 at, float reach, int amplifier, int ticks) {
    }

    /** Whether the effect acts only on the place it lands, leaving no status on a body. */
    default boolean placeOnly() {
        return false;
    }

    /** Whether the effect is a single act on a body (a refill, a launch, a stumble, a cure) rather than a status that runs for a length. */
    default boolean oneShot() {
        return false;
    }

    /** Whether mobs are skipped: the effect needs something only a player has (a gun, a palate, steady hands). */
    default boolean playersOnly() {
        return false;
    }

    /**
     * The thrown share on one body. True when it was handled; false falls through to the plain status ({@link PotionEffects#apply}), which a
     * {@link #playersOnly} effect gives to players alone.
     */
    default boolean touch(LivingEntity body, ResourceLocation id, int amplifier, int ticks, float near) {
        return false;
    }

    /** The behaviour of every special effect, by effect id. */
    Map<ResourceLocation, PotionBehaviour> BY_ID = build();

    /** The behaviour of {@code id}: its entry, or the plain status. */
    static PotionBehaviour of(ResourceLocation id) {
        return BY_ID.getOrDefault(id, PLAIN);
    }

    PotionBehaviour PLAIN = new PotionBehaviour() {
    };

    private static Map<ResourceLocation, PotionBehaviour> build() {
        Map<ResourceLocation, PotionBehaviour> map = new HashMap<>();
        put(map, FEffects.GREEN_THUMB, new PotionBehaviour() {
            @Override
            public void place(ServerLevel level, Entity owner, Vec3 at, float reach, int amplifier, int ticks) {
                GreenThumb.pour(level, BlockPos.containing(at), amplifier);
            }

            @Override
            public boolean placeOnly() {
                return true;
            }
        });
        put(map, FEffects.STATIC_GROUND, new PotionBehaviour() {
            @Override
            public void place(ServerLevel level, Entity owner, Vec3 at, float reach, int amplifier, int ticks) {
                StaticGround.ground(level, at, reach, ticks);
            }

            @Override
            public boolean placeOnly() {
                return true;
            }
        });
        put(map, FEffects.QUENCH, new PotionBehaviour() {
            @Override
            public void place(ServerLevel level, Entity owner, Vec3 at, float reach, int amplifier, int ticks) {
                Quench.douse(level, at, amplifier);
            }

            @Override
            public boolean oneShot() {
                return true;
            }

            @Override
            public boolean touch(LivingEntity body, ResourceLocation id, int amplifier, int ticks, float near) {
                body.clearFire();
                return true;
            }
        });
        put(map, FEffects.FINE_PALATE, new Reveal(false));
        put(map, FEffects.ASSAY, new Reveal(true));
        put(map, FEffects.STEADY_HAND, new PotionBehaviour() {
            @Override
            public boolean playersOnly() {
                return true;
            }
        });
        put(map, FEffects.ANTIVENOM, new PotionBehaviour() {
            @Override
            public boolean touch(LivingEntity body, ResourceLocation id, int amplifier, int ticks, float near) {
                body.removeEffect(MobEffects.POISON);
                PotionEffects.apply(id, body, amplifier, ticks);
                return true;
            }
        });
        put(map, FEffects.SECOND_WIND, new PotionBehaviour() {
            @Override
            public boolean oneShot() {
                return true;
            }

            @Override
            public boolean touch(LivingEntity body, ResourceLocation id, int amplifier, int ticks, float near) {
                // Only a player has stamina: an instant refill, no wind to repay.
                if (body instanceof ServerPlayer sp)
                    Stamina.gain(sp, Stamina.max(sp) * PotionTuning.SECOND_WIND_REFILL * (amplifier + 1) * near);
                return true;
            }
        });
        put(map, FEffects.SLIPSTREAM, new PotionBehaviour() {
            @Override
            public boolean oneShot() {
                return true;
            }

            @Override
            public boolean touch(LivingEntity body, ResourceLocation id, int amplifier, int ticks, float near) {
                if (body instanceof Player)
                    return false;
                body.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, PotionTuning.SLIPSTREAM_STUMBLE * (amplifier + 1), 0));
                return true;
            }
        });
        put(map, FEffects.SPRINGHEEL, new PotionBehaviour() {
            @Override
            public boolean oneShot() {
                return true;
            }

            @Override
            public boolean touch(LivingEntity body, ResourceLocation id, int amplifier, int ticks, float near) {
                Springheel.launch(body, amplifier);
                return true;
            }
        });
        return Map.copyOf(map);
    }

    private static void put(Map<ResourceLocation, PotionBehaviour> map, DeferredHolder<MobEffect, MobEffect> effect, PotionBehaviour behaviour) {
        map.put(effect.getId(), behaviour);
    }

    /** Fine palate and assay: laced food within reach shows itself to the thrower; only a player has a palate. */
    final class Reveal implements PotionBehaviour {
        private final boolean assay;

        Reveal(boolean assay) {
            this.assay = assay;
        }

        @Override
        public void place(ServerLevel level, Entity owner, Vec3 at, float reach, int amplifier, int ticks) {
            PotionEffects.reveal(level, owner, at, reach, assay);
        }

        @Override
        public boolean playersOnly() {
            return true;
        }
    }
}
