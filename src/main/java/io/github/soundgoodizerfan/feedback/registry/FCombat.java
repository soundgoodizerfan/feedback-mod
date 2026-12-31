// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.registry;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

/** Combat's registrations. The attachments here are the first data attachments in the mod. */
public final class FCombat {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Feedback.MOD_ID);

    /** Synced to tracking clients, no serializer: transient by construction. */
    /** Placed prototypes, per chunk; saved and sent to everyone watching it. */
    public static final Supplier<AttachmentType<io.github.soundgoodizerfan.feedback.modular.treatise.PrototypeMarks>> PROTOTYPES =
            ATTACHMENTS.register("prototypes", () -> AttachmentType.builder(() -> new io.github.soundgoodizerfan.feedback.modular.treatise.PrototypeMarks())
                    .serialize(io.github.soundgoodizerfan.feedback.modular.treatise.PrototypeMarks.CODEC, m -> !m.isEmpty())
                    .sync(net.minecraft.network.codec.ByteBufCodecs.fromCodecWithRegistries(io.github.soundgoodizerfan.feedback.modular.treatise.PrototypeMarks.CODEC))
                    .build());

    public static final Supplier<AttachmentType<CombatState>> STATE = ATTACHMENTS.register("combat_state",
            () -> AttachmentType.builder(() -> CombatState.IDLE).sync(CombatState.STREAM_CODEC).build());

    /** Every line holding this entity; synced for the rope render, transient. */
    public static final Supplier<AttachmentType<io.github.soundgoodizerfan.feedback.combat.tether.Tethers>> TETHERS =
            ATTACHMENTS.register("tethers", () -> AttachmentType.builder(() -> io.github.soundgoodizerfan.feedback.combat.tether.Tethers.NONE)
                    .sync(io.github.soundgoodizerfan.feedback.combat.tether.Tethers.STREAM_CODEC).build());

    /** Combo states shown above a head, a bitmask of {@code FightState.bit()}; synced to every tracker, written only when it changes, transient. */
    public static final Supplier<AttachmentType<Integer>> FIGHT_STATES = ATTACHMENTS.register("fight_states",
            () -> AttachmentType.builder(() -> 0).sync(net.minecraft.network.codec.ByteBufCodecs.VAR_INT).build());

    /** Whether a held staff guard is up; synced to every watcher for the spin, transient. */
    public static final Supplier<AttachmentType<Boolean>> STAFF_GUARD = ATTACHMENTS.register("staff_guard",
            () -> AttachmentType.builder(() -> false).sync(net.minecraft.network.codec.ByteBufCodecs.BOOL).build());

    /** Which hand's shield is being surfed on: 0 none, 1 main, 2 off; synced to every watcher, transient. */
    public static final Supplier<AttachmentType<Integer>> SURF = ATTACHMENTS.register("surf",
            () -> AttachmentType.builder(() -> 0).sync(net.minecraft.network.codec.ByteBufCodecs.VAR_INT).build());

    /** Whether the nose of the surfed shield is up (Snowplow), and whether the cloak is held out (Toro): synced to every watcher, transient. */
    public static final Supplier<AttachmentType<Boolean>> PLOW = ATTACHMENTS.register("plow",
            () -> AttachmentType.builder(() -> false).sync(net.minecraft.network.codec.ByteBufCodecs.BOOL).build());
    public static final Supplier<AttachmentType<Boolean>> TORO = ATTACHMENTS.register("toro",
            () -> AttachmentType.builder(() -> false).sync(net.minecraft.network.codec.ByteBufCodecs.BOOL).build());

    // --- skill pools (own block) ---
    /** Points per tree, bought nodes, recent awards: persisted, kept on death, synced to the owner only. */
    public static final Supplier<AttachmentType<io.github.soundgoodizerfan.feedback.combat.skill.SkillPools>> SKILLS =
            ATTACHMENTS.register("skill_pools", () -> AttachmentType.builder(() -> io.github.soundgoodizerfan.feedback.combat.skill.SkillPools.EMPTY)
                    .serialize(io.github.soundgoodizerfan.feedback.combat.skill.SkillPools.CODEC).copyOnDeath()
                    .sync((holder, to) -> holder == to, io.github.soundgoodizerfan.feedback.combat.skill.SkillPools.STREAM_CODEC).build());

    /** Cast slots and stamina: persisted, kept on death, synced to the owner only. */
    public static final Supplier<AttachmentType<io.github.soundgoodizerfan.feedback.combat.cast.CastState>> CAST =
            ATTACHMENTS.register("cast", () -> AttachmentType.builder(() -> io.github.soundgoodizerfan.feedback.combat.cast.CastState.EMPTY)
                    .serialize(io.github.soundgoodizerfan.feedback.combat.cast.CastState.CODEC).copyOnDeath()
                    .sync((holder, to) -> holder == to, io.github.soundgoodizerfan.feedback.combat.cast.CastState.STREAM_CODEC).build());

    /** Radiation taken (Ru x s): persisted, lost on death, synced to its owner for a dosimeter; a body without one shows it only as symptoms. */
    public static final Supplier<AttachmentType<Float>> RADIATION_DOSE = ATTACHMENTS.register("radiation_dose",
            () -> AttachmentType.builder(() -> 0f).serialize(com.mojang.serialization.Codec.FLOAT)
                    .sync((holder, to) -> holder == to, net.minecraft.network.codec.ByteBufCodecs.FLOAT).build());

    /** The planets this person has resolved through a telescope ({@code SkyBodies} ids): persisted, kept on death, synced to the owner for the sky notebook's tooltip. */
    public static final Supplier<AttachmentType<java.util.List<String>>> SIGHTED = ATTACHMENTS.register("sighted_planets",
            () -> AttachmentType.<java.util.List<String>>builder(() -> java.util.List.of())
                    .serialize(com.mojang.serialization.Codec.STRING.listOf()).copyOnDeath()
                    .sync((holder, to) -> holder == to, net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8.apply(net.minecraft.network.codec.ByteBufCodecs.list())).build());

    private FCombat() {
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }
}
