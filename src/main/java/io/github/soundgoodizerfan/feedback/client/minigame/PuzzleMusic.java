// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.minigame;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.ClientSettings;
import io.github.soundgoodizerfan.feedback.mixin.ChannelAccessor;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import org.lwjgl.openal.AL10;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent;

/**
 * The tune of the fix-the-design puzzle, on the jukebox slider: a band that builds up as bodges are fixed and falls apart as the pile climbs. Every
 * player's part is a loop of the same eight bars, in a good and a bad take, and all of them run from the start with only their volumes changing, so any
 * take of any part fits any other. A player gets worse on the next beat and better on the next bar.
 *
 * <p>The game's music stops while it plays and stays quiet for a few seconds after. The screen calls {@link #start} from its {@code init} (again on a
 * resize, which changes nothing), {@link #tick} every tick, and {@link #end} when the play is over and from {@code removed}.
 *
 * <p>The files are exactly {@link #SAMPLES} long and loop inside the sound card's buffer, so there is no gap at the join: never mark one
 * {@code stream} and never give it a delay.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
final class PuzzleMusic {

    /** The players, with the stage each comes in at and how high the pile gets ({@link #danger}) before each loses it; the thunk never does. */
    private enum Part {
        BASS(0, 2), CHORDS(0, 2), THUNK(0, 9), DRUMS(1, 3), MELODY(2, 1), CRASHES(3, 3);

        final int stage, breaks;

        Part(int stage, int breaks) {
            this.stage = stage;
            this.breaks = breaks;
        }
    }

    /** Eight bars at 154 beats a minute, at 44100 samples a second. */
    private static final int SAMPLES = 549818, BEATS = 32, BAR = 4;
    private static final double BEAT_NANOS = SAMPLES / 44100.0 / BEATS * 1e9;
    /** Ticks a part takes to come in or go out, and the whole tune to fade at the end. */
    private static final int SWAP = 2, FADE = 12;
    /** The sheet's rows left free above the pile when the first player loses it; each row less is one step worse. */
    private static final int FREE_ROWS = 5;

    private static final List<Stem> STEMS = new ArrayList<>();
    /** The sources playing, touched only by the sound thread, and when they were last started together. */
    private static final List<Integer> SOURCES = new ArrayList<>();
    private static volatile long startedAt;
    /** Whether a play is on, which keeps the beat for the screen too, and whether it is heard. */
    private static boolean playing, audible;
    private static int stage, danger;
    private static long beat;

    private PuzzleMusic() {
    }

    static void start() {
        if (playing)
            return;
        playing = true;
        audible = ClientSettings.puzzleMusic();
        stage = danger = 0;
        beat = 0;
        startedAt = System.nanoTime();
        STEMS.forEach(s -> s.over = true);
        STEMS.clear();
        if (!audible)
            return;
        for (Part part : Part.values()) {
            STEMS.add(new Stem(part, false));
            if (part != Part.THUNK)
                STEMS.add(new Stem(part, true));
        }
        var sounds = Minecraft.getInstance().getSoundManager();
        sounds.play(STEMS.get(0));
        STEMS.subList(1, STEMS.size()).forEach(sounds::play);
    }

    /** The stage a play has got to: 0 before anything has cleared, then 1, and 2 and 3 as a third and two thirds of the bodges go. */
    static int stage(boolean cleared, int left, int bodges) {
        int done = bodges - left;
        return done * 3 >= bodges * 2 ? 3 : done * 3 >= bodges ? 2 : cleared ? 1 : 0;
    }

    /** How bad things look with the top of the pile in row {@code top}: 0 for fine to 3 for nearly buried. */
    static int danger(int top) {
        return Math.max(0, Math.min(3, FREE_ROWS + 1 - top));
    }

    /** Says how the play stands; the band follows on the beat. */
    static void tick(int stageNow, int dangerNow) {
        if (!playing)
            return;
        // the beat nearest to now, for a tick is an eighth of one
        long at = (long) ((System.nanoTime() - startedAt + 25_000_000L) / BEAT_NANOS);
        if (at == beat)
            return;
        beat = at;
        if (dangerNow > danger)
            danger = dangerNow;
        if (at % BAR == 0) {
            danger = dangerNow;
            stage = stageNow;
        }
    }

    /** How badly the band is playing, as heard now: 0 to 3. */
    static int danger() {
        return playing ? danger : 0;
    }

    /** 1 on a beat, easing to 0 before the next; at the worst it keeps the drums' half time. */
    static float pulse() {
        double beats = (System.nanoTime() - startedAt) / BEAT_NANOS / (danger >= 3 ? 2 : 1);
        float left = 1f - (float) (beats - Math.floor(beats));
        return left * left;
    }

    static void end() {
        if (!playing)
            return;
        playing = false;
        STEMS.forEach(s -> s.over = true);
        if (!audible)
            return;
        // puts the game's own next track off by five seconds
        Minecraft.getInstance().getMusicManager().stopPlaying();
    }

    /** One take of one part. */
    private static final class Stem extends AbstractTickableSoundInstance {

        private final Part part;
        private final boolean bad;
        private boolean over;

        Stem(Part part, boolean bad) {
            super(sound(part, bad), SoundSource.RECORDS, SoundInstance.createUnseededRandom());
            this.part = part;
            this.bad = bad;
            looping = true;
            delay = 0;
            relative = true;
            attenuation = Attenuation.NONE;
            volume = heard() ? 1f : 0f;
        }

        private static SoundEvent sound(Part part, boolean bad) {
            return FSounds.fixit(part.name().toLowerCase(java.util.Locale.ROOT) + (bad ? "_bad" : ""));
        }

        /** Whether this take is the one to hear. A player who loses it is heard even before their part would have come in. */
        private boolean heard() {
            return bad ? danger >= part.breaks : danger < part.breaks && stage >= part.stage;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            if (over) {
                volume -= 1f / FADE;
                if (volume <= 0f)
                    stop();
            } else
                volume = Math.max(0f, Math.min(1f, volume + (heard() ? 1f : -1f) / SWAP));
        }
    }

    /**
     * Each part starts a moment after the last, which can put them a few hundredths of a second apart. So whenever one more has started, all of them
     * are started again in one call, which the sound card does on the same sample. Sound thread.
     */
    @SubscribeEvent
    static void onStarted(PlaySoundSourceEvent event) {
        if (!(event.getSound() instanceof Stem stem))
            return;
        if (stem.part == Part.BASS && !stem.bad)
            SOURCES.clear(); // the first of a new play
        SOURCES.add(((ChannelAccessor) event.getChannel()).feedback$source());
        int[] all = SOURCES.stream().mapToInt(Integer::intValue).toArray();
        AL10.alSourceStopv(all);
        AL10.alSourcePlayv(all);
        startedAt = System.nanoTime();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onSelectMusic(SelectMusicEvent event) {
        if (playing && audible)
            event.setMusic(null);
    }
}
