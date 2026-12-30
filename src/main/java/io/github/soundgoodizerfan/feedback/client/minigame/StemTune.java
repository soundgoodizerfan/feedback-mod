// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.minigame;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.ClientSettings;
import io.github.soundgoodizerfan.feedback.mixin.ChannelAccessor;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import org.lwjgl.openal.AL;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.SOFTDeviceClock;
import org.lwjgl.openal.SOFTSourceStartDelay;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent;

/**
 * A minigame's tune, on the jukebox slider, that follows how the play stands. Every {@link Take} is a loop of the same bars, and all of them run from the
 * start with only their volumes changing, so any take fits any other. Which are heard depends on two numbers the game gives: the stage, how far the play
 * has got, and the danger, how badly it goes. More danger is heard on the next beat, everything else on the next bar.
 *
 * <p>The game's music stops while a tune plays and stays quiet for a few seconds after. A screen calls {@link #start} from its {@code init} (again on a
 * resize, which changes nothing), {@link #tick} every tick, and {@link #end} when the play is over and from {@code removed}.
 *
 * <p>The loops are all exactly {@code samples} long, or a whole fraction of it, and loop inside the sound card's buffer, so there is no gap at the join: never mark one
 * {@code stream} and never give it a delay. An intro is one bar, played once, and the loops come in as it ends.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
final class StemTune {

    /** When a take is heard. */
    @FunctionalInterface
    interface Heard {
        boolean at(int stage, int danger);
    }

    /** One loop: the sound {@code music.<tune>.<sound>} and when it is heard. */
    record Take(String sound, Heard heard) {
    }

    private static final int SAMPLE_RATE = 44100;
    /** Nanoseconds between asking for the start and the intro sounding, so that every part is ready by then. */
    private static final long LEAD = 50_000_000L;
    /** Half a tick in nanoseconds, so that a tick acts for the beat nearest to it. */
    private static final long HALF_TICK = 25_000_000L;
    /** Ticks a take needs to come in or go out, and the whole tune to fade at the end. */
    private static final int SWAP = 2, FADE = 12;

    /** The tune that has taken the place of the game's music, or null. */
    private static StemTune current;

    private final String name;
    private final int bar;
    private final double beatNanos;
    private final boolean intro;
    private final List<Take> takes;

    private final List<Stem> stems = new ArrayList<>();
    /** The sources playing, touched only by the sound thread, and when the loops' first beat falls, which is ahead of now during the intro. */
    private final List<Integer> sources = new ArrayList<>();
    private volatile long startedAt;
    /** Whether a play is on, which keeps the beat for the screen too, and whether it is heard. */
    private boolean playing, audible;
    private int stage, danger;
    private long beat;

    /**
     * @param name    the tune's name in {@link FSounds#music}
     * @param samples the length of the longest loops, at 44100 samples a second
     * @param beats   the beats in a loop
     * @param bar     the beats in a bar
     * @param intro   whether the tune has a sound {@code intro}, one bar long
     */
    StemTune(String name, int samples, int beats, int bar, boolean intro, List<Take> takes) {
        this.name = name;
        this.bar = bar;
        this.beatNanos = samples / (double) SAMPLE_RATE / beats * 1e9;
        this.intro = intro;
        this.takes = List.copyOf(takes);
    }

    /** A player with a good and a bad take, who comes in at {@code stage} and loses it at {@code breaks} danger, heard then even before their stage. */
    static List<Take> player(String sound, int stage, int breaks) {
        return List.of(new Take(sound, (s, d) -> d < breaks && s >= stage), new Take(sound + "_bad", (s, d) -> d >= breaks));
    }

    void start() {
        if (playing)
            return;
        playing = true;
        audible = ClientSettings.puzzleMusic();
        stage = danger = 0;
        beat = 0;
        startedAt = System.nanoTime();
        stems.forEach(s -> s.over = true);
        stems.clear();
        if (!audible)
            return;
        current = this;
        if (intro)
            stems.add(new Stem(new Take("intro", (s, d) -> true), true, false));
        for (Take take : takes)
            stems.add(new Stem(take, stems.isEmpty(), true));
        var sounds = Minecraft.getInstance().getSoundManager();
        stems.forEach(sounds::play);
    }

    /** Says how the play stands; the band follows on the beat. */
    void tick(int stageNow, int dangerNow) {
        if (!playing)
            return;
        long at = (long) Math.floor((System.nanoTime() - startedAt + HALF_TICK) / beatNanos);
        if (at == beat)
            return;
        beat = at;
        if (dangerNow > danger)
            danger = dangerNow;
        if (at % bar == 0) {
            danger = dangerNow;
            stage = stageNow;
        }
    }

    /** The danger as heard now, 0 when no play is on. */
    int danger() {
        return playing ? danger : 0;
    }

    /** 1 on a beat, easing to 0 before the next; from {@code halfTimeAt} danger on it keeps half time. */
    float pulse(int halfTimeAt) {
        double beats = (System.nanoTime() - startedAt) / beatNanos / (danger >= halfTimeAt ? 2 : 1);
        float left = 1f - (float) (beats - Math.floor(beats));
        return left * left;
    }

    void end() {
        if (!playing)
            return;
        playing = false;
        stems.forEach(s -> s.over = true);
        if (!audible)
            return;
        if (current == this)
            current = null;
        // puts the game's own next track off by five seconds
        Minecraft.getInstance().getMusicManager().stopPlaying();
    }

    /** One take, playing. */
    private final class Stem extends AbstractTickableSoundInstance {

        private final Take take;
        private final boolean first;
        private boolean over;

        Stem(Take take, boolean first, boolean loops) {
            super(FSounds.music(name, take.sound), SoundSource.RECORDS, SoundInstance.createUnseededRandom());
            this.take = take;
            this.first = first;
            looping = loops;
            delay = 0;
            relative = true;
            attenuation = Attenuation.NONE;
            volume = heard() ? 1f : 0f;
        }

        private boolean heard() {
            return take.heard.at(stage, danger);
        }

        private StemTune tune() {
            return StemTune.this;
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
     * Each take starts a moment after the last, which can put them a few hundredths of a second apart. So whenever one more has started, all of them
     * are started again in one call, which the sound card does on the same sample. After an intro the loops are booked for the moment its bar is over, by the
     * sound card's own clock; a driver that cannot book plays no intro. Sound thread.
     */
    private void started(Stem stem, int source) {
        if (stem.first)
            sources.clear(); // the first of a new play
        sources.add(source);
        int[] all = sources.stream().mapToInt(Integer::intValue).toArray();
        AL10.alSourceStopv(all);
        int[] loops = intro ? Arrays.copyOfRange(all, 1, all.length) : all;
        long device = ALC10.alcGetContextsDevice(ALC10.alcGetCurrentContext());
        if (intro && AL.getCapabilities().AL_SOFT_source_start_delay && ALC10.alcIsExtensionPresent(device, "ALC_SOFT_device_clock")) {
            long at = SOFTDeviceClock.alcGetInteger64vSOFT(device, SOFTDeviceClock.ALC_DEVICE_CLOCK_SOFT) + LEAD, barNanos = Math.round(bar * beatNanos);
            SOFTSourceStartDelay.alSourcePlayAtTimeSOFT(all[0], at);
            SOFTSourceStartDelay.alSourcePlayAtTimevSOFT(loops, at + barNanos);
            startedAt = System.nanoTime() + LEAD + barNanos;
        } else {
            AL10.alSourcePlayv(loops);
            startedAt = System.nanoTime();
        }
    }

    @SubscribeEvent
    static void onStarted(PlaySoundSourceEvent event) {
        if (event.getSound() instanceof Stem stem)
            stem.tune().started(stem, ((ChannelAccessor) event.getChannel()).feedback$source());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onSelectMusic(SelectMusicEvent event) {
        if (current != null)
            event.setMusic(null);
    }
}
