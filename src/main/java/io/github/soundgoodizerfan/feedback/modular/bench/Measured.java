// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.bench;

import java.util.HashMap;
import java.util.Map;

import com.mojang.serialization.Codec;

import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign.Part;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.registry.FVehicles;
import io.github.soundgoodizerfan.feedback.modular.item.ModularHandTool;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.instrument.Instrument;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.item.ScratchFilesItem;
import io.github.soundgoodizerfan.feedback.weapon.GunFigures;
import io.github.soundgoodizerfan.feedback.weapon.GunSpec;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularFit;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * What an instrument read off a made item and put on it: the figure as it was then (spec 5). The figures themselves are baked and
 * re-derived on wear, so a stamp is a <em>past reading</em> and is kept as it was; the tooltip prints stamped figures and no others.
 * An instrument stamps the item in the other hand: the balance scale its mass and balance (a gun's projectile mass too), the calipers
 * its axes and fit (a gun's bore, barrel and wall), the draw gauge its draw and launch figures (a gun's muzzle figures, cycle and
 * spread), the pressure gauge a gun's charge pressure and chamber rating (a pressure vessel's danger line), and the scratch files or
 * indenter its hardness. The calipers also take a block's figures, a vessel's room, a dynamotor's rated current and an engine's or
 * gearbox's sheet; the balance a hand tool's swing.
 */
public final class Measured {

    private Measured() {
    }

    public static final Codec<Map<String, Float>> CODEC = Codec.unboundedMap(Codec.STRING, Codec.FLOAT);
    public static final StreamCodec<RegistryFriendlyByteBuf, Map<String, Float>> STREAM_CODEC =
            ByteBufCodecs.<io.netty.buffer.ByteBuf, String, Float, Map<String, Float>>map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.FLOAT)
                    .mapStream(buf -> buf);

    /** Which instrument reads. */
    public enum Kind { BALANCE, CALIPERS, DRAW, GAUGE, HARDNESS }

    /** The key of a file set's print: the hardest file the edge is not scratched by, not a hardness. */
    public static final String RUNG = "file_rung";

    /** The key prefix of a block figure, and the key that says an engine or gearbox has been gone over with calipers. */
    public static final String BLOCK = "block.", SURVEY = "survey";

    public static Map<String, Float> of(ItemStack stack) {
        return stack.getOrDefault(FModular.MEASURED.get(), Map.of());
    }

    public static boolean has(ItemStack stack, String key) {
        return of(stack).containsKey(key);
    }

    /** The figures {@code kind} reads off {@code item}, by key; empty when it has none of them. */
    public static Map<String, Float> read(Kind kind, ItemStack item) {
        Map<String, Float> out = new HashMap<>();
        ModularFigures f = ModularStacks.figures(item);
        ModularDesign design = ModularStacks.design(item);
        if (design == null)
            return out;
        if (kind == Kind.CALIPERS && (item.has(FVehicles.ENGINE_DESIGN.get()) || item.has(FVehicles.TRANSMISSION_DESIGN.get())))
            out.put(SURVEY, 1f);
        if (kind == Kind.CALIPERS) {
            CompoundTag block = item.get(FDataComponents.BLOCK_FIGURES.get());
            if (block != null)
                for (String key : block.getAllKeys())
                    if (!key.startsWith("_") && !key.equals("Condition") && !key.equals("Band"))
                        out.put(BLOCK + key, block.getFloat(key));
            CompoundTag vessel = item.get(FDataComponents.PRESSURE_VESSEL.get());
            if (vessel != null)
                out.put("room_mb", vessel.getFloat("Volume"));
            CompoundTag dynamotor = item.get(FDataComponents.DYNAMOTOR.get());
            if (dynamotor != null)
                out.put("amps", dynamotor.getFloat("RatedAmps"));
        }
        if (kind == Kind.GAUGE) {
            CompoundTag vessel = item.get(FDataComponents.PRESSURE_VESSEL.get());
            if (vessel != null)
                out.put("danger_pu", vessel.getFloat("Danger"));
        }
        if (f == null)
            return out;
        GunSpec gun = GunSpec.of(item).orElse(null);
        GunFigures shot = gun == null ? null : GunFigures.of(f);
        switch (kind) {
            case BALANCE -> {
                out.put("mass", f.mass().value());
                if (ModularHandTool.blow(item) > 0f)
                    out.put("strength", ModularHandTool.blow(item));
                if (f.get(Fig.BALANCE) > 0f)
                    out.put("balance", f.get(Fig.BALANCE));
                if (shot != null && shot.projectileMass().value() > 0f)
                    out.put("projectile_g", shot.projectileMass().value() * 1000f);
            }
            case DRAW -> {
                for (Fig fig : new Fig[]{Fig.DRAW, Fig.VELOCITY, Fig.SPRING_ENERGY})
                    if (f.get(fig) > 0f)
                        out.put(fig.name().toLowerCase(java.util.Locale.ROOT), f.get(fig));
                if (shot != null) {
                    out.put("muzzle_ms", shot.muzzleSpeed() * FTuning.TICKS_PER_SECOND);
                    out.put("muzzle_energy", shot.muzzleEnergy());
                    out.put("cycle", (float) shot.cycleMs());
                    out.put("spread", shot.spreadDeg());
                }
            }
            case GAUGE -> {
                if (shot != null && shot.chamberRating().value() > 0f) {
                    out.put("peak_pressure", shot.peakPressure().value());
                    out.put("chamber_rating", shot.chamberRating().value());
                }
            }
            case HARDNESS -> {
                if (f.get(Fig.HARDNESS) > 0f)
                    out.put("hardness", f.get(Fig.HARDNESS));
            }
            case CALIPERS -> {
                ModularType type = ModularTypes.known(design.type());
                for (Part p : design.parts()) {
                    if (type == null || !type.roles().containsKey(p.role()))
                        continue;
                    // Keyed by the role id (the roles map key, unique per type); Role.name() is a display name two roles can share.
                    p.measures().axes().forEach((name, v) -> out.put("axis." + p.role() + "." + name, v));
                }
                ModularFit.Fit fit = ModularFit.of(item);
                if (fit != null)
                    out.put("fit", fit.fit());
                if (gun != null) {
                    out.put("bore_mm", gun.barrel().boreMm());
                    out.put("barrel_m", gun.barrel().lengthM());
                    out.put("wall_mm", gun.barrel().wallMm());
                }
            }
        }
        return out;
    }

    /** {@link #read} as {@code instrument} shows it: a hardness comes out in its steps, a file set's as a rung. */
    private static Map<String, Float> read(Kind kind, ItemStack item, Item instrument) {
        Map<String, Float> out = read(kind, item);
        // No print is finer than the instrument that took it.
        if (instrument instanceof Instrument device) {
            if (kind == Kind.BALANCE)
                out.computeIfPresent("mass", (k, v) -> device.shown(Quantity.MASS, v));
            if (kind == Kind.GAUGE)
                out.replaceAll((k, v) -> device.shown(Quantity.PRESSURE, v));
        }
        if (kind == Kind.HARDNESS && out.containsKey("hardness") && instrument instanceof ScratchFilesItem files) {
            float shown = files.shown(Quantity.HARDNESS, out.remove("hardness"));
            out.put(files.rungs() ? RUNG : "hardness", shown);
        }
        return out;
    }

    /** The instrument in {@code hand} reads the item in the other hand and stamps it; the reading goes to the player's HUD. */
    public static InteractionResultHolder<ItemStack> apply(Kind kind, Level level, Player player, InteractionHand hand) {
        ItemStack tool = player.getItemInHand(hand);
        ItemStack item = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        Map<String, Float> read = read(kind, item, tool.getItem());
        // The client must claim the click too, or it goes on to use whatever is in the other hand.
        if (level.isClientSide)
            return read.isEmpty() ? InteractionResultHolder.pass(tool) : InteractionResultHolder.success(tool);
        if (read.isEmpty()) {
            if (player instanceof net.minecraft.server.level.ServerPlayer sp)
                io.github.soundgoodizerfan.feedback.net.HudReadoutPayload.send(sp, Component.translatable("message.feedback.measure.nothing"), 50);
            return InteractionResultHolder.pass(tool);
        }
        Map<String, Float> stamped = new HashMap<>(of(item));
        stamped.putAll(read);
        item.set(FModular.MEASURED.get(), stamped);
        Feedback.LOGGER.debug("measure: {} printed {} on {}", kind, read, item);
        level.playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(),
                net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 1.6f);
        if (player instanceof net.minecraft.server.level.ServerPlayer sp)
            io.github.soundgoodizerfan.feedback.net.HudReadoutPayload.send(sp, Component.translatable("message.feedback.measure.stamped", read.size()), 50);
        return InteractionResultHolder.success(tool);
    }

    /** Stamps the figures {@code kind} reads off {@code item} onto it, as the instrument in a hand does (a laser's mark does it with no hand). Whether anything new was stamped. */
    public static boolean stamp(Kind kind, ItemStack item) {
        Map<String, Float> read = read(kind, item);
        if (read.isEmpty() || of(item).entrySet().containsAll(read.entrySet()))
            return false;
        Map<String, Float> stamped = new HashMap<>(of(item));
        stamped.putAll(read);
        item.set(FModular.MEASURED.get(), stamped);
        return true;
    }
}
