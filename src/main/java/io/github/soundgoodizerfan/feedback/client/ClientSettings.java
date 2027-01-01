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
            .comment("A killing blow that pays toward a level sends one small wisp in the style's colour from the fallen creature to you. Applies at once, no restart.")
            .define("gainWisp", true);

    private static final ModConfigSpec.BooleanValue BLOOD = B
            .comment("Bullet hits on living things throw blood (flesh), dust (bone) or sparks (metal). Off keeps only the sparks and sounds.")
            .define("bloodEffects", true);

    private static final ModConfigSpec.BooleanValue SHADER_FLAME = B
            .comment("Draw the fluid caster's flame with a noise shader. Off draws the plain flame, which is also used if the shader cannot load (for example under some shader packs).")
            .define("shaderFlame", true);

    private static final ModConfigSpec.BooleanValue CHANGELOG_BUTTON = B
            .comment("Show a Changelog button on the title screen.")
            .define("changelogButton", false);

    private static final ModConfigSpec.BooleanValue PUZZLE_MUSIC = B
            .comment("Minigames that have a tune of their own play it, in place of the game's music. The jukebox slider sets how loud.")
            .define("puzzleMusic", true);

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

    /** How the cast HUD (stamina bar and cast slots) is laid out. */
    public enum CastLayout { CARD, BAR, STRIP, HERO }

    private static final ModConfigSpec.EnumValue<CastLayout> CAST_LAYOUT = B
            .comment("Cast HUD layout: CARD (list with names and costs, top right), BAR (small panes above the hotbar), STRIP (bare symbols, top right), HERO (big panes, bottom right).")
            .defineEnum("castLayout", CastLayout.HERO);

    private static final ModConfigSpec.DoubleValue CAST_IDLE_OPACITY = B
            .comment("Opacity of the cast HUD when out of combat: 1 never fades, 0 hides it.")
            .defineInRange("castIdleOpacity", 1.0, 0.0, 1.0);

    private static final ModConfigSpec.IntValue CAST_FADE_DELAY = B
            .comment("Seconds after the last blow, cast or stamina spent before the cast HUD fades.")
            .defineInRange("castFadeDelay", 5, 0, 60);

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

    public static CastLayout castLayout() {
        return SPEC.isLoaded() ? CAST_LAYOUT.get() : CastLayout.HERO;
    }

    /** Changes the cast HUD's layout and writes the file. */
    public static void castLayout(CastLayout layout) {
        if (!SPEC.isLoaded()) return;
        CAST_LAYOUT.set(layout);
        CAST_LAYOUT.save();
    }

    public static float castIdleOpacity() {
        return SPEC.isLoaded() ? CAST_IDLE_OPACITY.get().floatValue() : 1f;
    }

    public static int castFadeDelay() {
        return SPEC.isLoaded() ? CAST_FADE_DELAY.get() : 5;
    }

    public static float aimScale() {
        return SPEC.isLoaded() ? AIM_SIZE.get().scale : 1f;
    }

    /** True when the player asked for less motion. False before the config has loaded. */
    public static boolean reduceMotion() {
        return SPEC.isLoaded() && REDUCE_MOTION.get();
    }

    /** True when the player asked for the title screen's Changelog button. False before the config has loaded. */
    public static boolean changelogButton() {
        return SPEC.isLoaded() && CHANGELOG_BUTTON.get();
    }

    public static boolean puzzleMusic() {
        return !SPEC.isLoaded() || PUZZLE_MUSIC.get();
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
