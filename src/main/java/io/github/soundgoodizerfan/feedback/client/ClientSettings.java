// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client;

import io.github.soundgoodizerfan.feedback.client.hud.AimHud;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Client-only settings (feedback-client.toml). Registered from {@code Feedback} on the client dist only. */
public final class ClientSettings {

    private ClientSettings() {}

    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    private static final ModConfigSpec.BooleanValue REDUCE_MOTION = B
            .comment("Drops screen shake, shutters and idle life; keeps sounds and the stage lamp.")
            .define("reduceMotion", false);

    private static final ModConfigSpec.BooleanValue ITEM_INFO_HUD = B
            .comment("Held-item info HUD shown (also toggled in game by its key).")
            .define("itemInfoHud", true);

    private static final ModConfigSpec.BooleanValue GUN_ARMS = B
            .comment("Draw your arms on a gun held in first person.")
            .define("gunArms", true);

    private static final ModConfigSpec.BooleanValue GAIN_WISP = B
            .comment("A killing blow that earns skill points sends one small wisp in the tree's colour from the fallen creature to you. Applies at once, no restart.")
            .define("gainWisp", true);

    private static final ModConfigSpec.BooleanValue BLOOD = B
            .comment("Bullet hits on living things throw blood (flesh), dust (bone) or sparks (metal). Off keeps only the sparks and sounds.")
            .define("bloodEffects", true);

    private static final ModConfigSpec.BooleanValue SHADER_FLAME = B
            .comment("Draw the fluid caster's flame with a noise shader. Off draws the plain flame, which is also used if the shader cannot load (for example under some shader packs).")
            .define("shaderFlame", true);

    /** How big the crosshair HUD ({@link AimHud}) draws: its dial, needle, mode strip and link chip. */
    public enum AimSize {
        SMALL(1f), MEDIUM(1.5f), LARGE(2f);

        final float scale;

        AimSize(float scale) {
            this.scale = scale;
        }
    }

    private static final ModConfigSpec.EnumValue<AimSize> AIM_SIZE = B
            .comment("Size of the readings, needles, mode strips and link chips drawn by the crosshair.")
            .defineEnum("aimHudSize", AimSize.SMALL);

    private static final ModConfigSpec.BooleanValue FIRST_LAUNCH = B
            .comment("True until the first-launch screen (preferred settings of the other installed mods) has been answered. Either answer sets it false.")
            .define("firstLaunch", true);

    private static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> PREFERRED_PACKS = B
            .comment("Built-in datapacks the first-launch screen turned on (written by its Apply). Each is always active in every world once listed; the game reads this at startup.")
            .defineListAllowEmpty("preferredPacks", java.util.List.of(), () -> "", o -> o instanceof String);

    public static final ModConfigSpec SPEC = B.build();

    /** True while the first-launch screen has not been answered. False before the config has loaded. */
    public static boolean firstLaunch() {
        return SPEC.isLoaded() && FIRST_LAUNCH.get();
    }

    /** Either answer of the first-launch screen: it is never asked again. Written to the file. */
    public static void firstLaunchAnswered() {
        if (!SPEC.isLoaded()) return;
        FIRST_LAUNCH.set(false);
        FIRST_LAUNCH.save();
    }

    /** Ids of the built-in datapacks the first-launch screen turned on. */
    public static java.util.List<? extends String> preferredPacks() {
        return SPEC.isLoaded() ? PREFERRED_PACKS.get() : java.util.List.of();
    }

    /** Adds a built-in datapack to the always-active list and writes the file. */
    public static void addPreferredPack(String pack) {
        if (!SPEC.isLoaded()) return;
        java.util.List<String> now = new java.util.ArrayList<>(PREFERRED_PACKS.get());
        if (!now.contains(pack)) now.add(pack);
        PREFERRED_PACKS.set(now);
        PREFERRED_PACKS.save();
    }

    public static float aimScale() {
        return SPEC.isLoaded() ? AIM_SIZE.get().scale : 1f;
    }

    /** True when the player asked for less motion. False before the config has loaded. */
    public static boolean reduceMotion() {
        return SPEC.isLoaded() && REDUCE_MOTION.get();
    }

    public static boolean shaderFlame() {
        return !SPEC.isLoaded() || SHADER_FLAME.get();
    }

    public static boolean blood() {
        return !SPEC.isLoaded() || BLOOD.get();
    }

    public static boolean gainWisp() {
        return !SPEC.isLoaded() || GAIN_WISP.get();
    }

    public static boolean gunArms() {
        return !SPEC.isLoaded() || GUN_ARMS.get();
    }

    public static boolean itemInfoHud() {
        return !SPEC.isLoaded() || ITEM_INFO_HUD.get();
    }

    /** Sets and writes the file, so the choice survives a restart. */
    public static void setItemInfoHud(boolean v) {
        if (!SPEC.isLoaded()) return;
        ITEM_INFO_HUD.set(v);
        ITEM_INFO_HUD.save();
    }
}
