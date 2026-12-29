// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.engineering;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;

/**
 * The Engineering Table's hand-work games as pure functions of what the server told the client at the start ({@link Session}) and what the client sent
 * back (the samples): the server grades them, never the client's own tally. The same functions give the screen its per-round feedback, so both sides agree
 * by construction. A game's samples are its raw inputs, one entry per input and nothing derived:
 * <ul>
 * <li>{@link EngineeringMinigames#TORQUE}: per pull, the torque the hold was let go at and 1 if the thread stripped, else 0.</li>
 * <li>{@link EngineeringMinigames#UPSET}: per strike, the force at the blow and 1 if the head split, else 0.</li>
 * <li>{@link EngineeringMinigames#FITTING}: the stroke buttons pressed, in order; the server replays them against the sequence.</li>
 * <li>{@link EngineeringMinigames#NOTES}: the score of the notes (a reading of the player's own, which the server cannot replay); it is never a gate, only the
 * quality a learning volume is written with.</li>
 * <li>{@link EngineeringMinigames#DESIGN_FIX}: where each falling pair came to rest and when a test run was used, in order ({@code DesignFix}); the server plays them again on the
 * same sheet. The prototype's figures are the session's data, read by the server from the specimen.</li>
 * </ul>
 * What a cheating client can still do is send the best inputs a game allows (a perfect release), not a score beyond it; the play is also refused
 * when it came faster than an honest one could ({@link EngineeringMinigames#minTicks}).
 */
public final class EngineeringGames {

    /** What the server decided at the start of a play: the figures both sides derive the round targets from. */
    public record Session(String game, int rounds, int quality, String data, long seed, float hardness, float toughness) {
    }

    /** The most samples a play may send. */
    public static final int MAX_SAMPLES = 64;

    private EngineeringGames() {
    }

    /** Whether the server has no way to replay this game's input, so its sample is a score on trust (the notes game only). */
    public static boolean trusted(String game) {
        return EngineeringMinigames.NOTES.toString().equals(game);
    }

    /** The score of a play, 0..1, or -1 for samples that cannot belong to this session (wrong count, not finite, out of range). */
    public static float grade(Session s, float[] samples) {
        if (samples == null || samples.length > MAX_SAMPLES)
            return -1f;
        for (float v : samples)
            if (!Float.isFinite(v))
                return -1f;
        String id = s.game();
        if (EngineeringMinigames.NOTES.toString().equals(id))
            return samples.length == 1 ? Math.max(0f, Math.min(1f, samples[0])) : -1f;
        if (EngineeringMinigames.TORQUE.toString().equals(id))
            return torque(s, samples);
        if (EngineeringMinigames.UPSET.toString().equals(id))
            return upset(s, samples);
        if (EngineeringMinigames.FITTING.toString().equals(id))
            return fitting(s, samples);
        if (EngineeringMinigames.DESIGN_FIX.toString().equals(id))
            return io.github.soundgoodizerfan.feedback.modular.treatise.DesignFix.grade(s.seed(), s.data(), samples);
        return -1f;
    }

    /** The pawl strength a ratchet-fitted torque session carries in its data ({@code ratchet=0.6}), else 0. */
    public static float pawl(String data) {
        try {
            return data.startsWith("ratchet=") ? Float.parseFloat(data.substring(8)) : 0f;
        } catch (NumberFormatException e) {
            return 0f;
        }
    }

    private static float torque(Session s, float[] samples) {
        int rounds = s.rounds();
        if (rounds <= 0 || samples.length != rounds * 2)
            return -1f;
        float pawl = pawl(s.data());
        float[] scores = new float[rounds];
        for (int i = 0; i < rounds; i++) {
            float centre = pawl > 0f ? Torque.centre((int) s.seed(), i, ModularTuning.RATCHET_STEADY) : Torque.centre((int) s.seed(), i);
            float half = Torque.half(s.quality());
            float end = Torque.stripEnd(centre, half);
            boolean stripped = samples[i * 2 + 1] > 0.5f;
            float t = stripped ? end : Math.max(0f, Math.min(end, samples[i * 2]));
            scores[i] = Torque.score(t, centre, half, stripped);
        }
        return Upset.mean(scores, rounds);
    }

    private static float upset(Session s, float[] samples) {
        int rounds = s.rounds();
        if (rounds <= 0 || samples.length != rounds * 2)
            return -1f;
        float hard = Upset.hardShare(s.hardness());
        float[] scores = new float[rounds];
        for (int i = 0; i < rounds; i++) {
            float centre = Upset.centre((int) s.seed(), i, hard);
            float half = Upset.half(s.quality(), hard);
            float end = Upset.splitEnd(centre, half);
            boolean split = samples[i * 2 + 1] > 0.5f;
            float f = split ? end : Math.max(0f, Math.min(end, samples[i * 2]));
            scores[i] = Upset.score(f, centre, half, split);
        }
        return Upset.mean(scores, rounds);
    }

    /** The sequence of the session: its length from the parts and the stock's hardness, its strokes from the seed. */
    public static int[] fittingSequence(Session s) {
        int pieces = FittingOrder.decode(s.data()).length;
        return FittingSequence.strokes(s.seed(), FittingSequence.length(pieces, s.hardness()));
    }

    private static float fitting(Session s, float[] samples) {
        int[] seq = fittingSequence(s);
        int slack = FittingSequence.slack(s.toughness());
        int reached = 0, slips = 0;
        for (float press : samples) {
            int k = Math.round(press);
            if (k < 0 || k >= FittingSequence.STROKES)
                return -1f;
            if (reached >= seq.length)
                return -1f;
            if (seq[reached] == k) {
                reached++;
                if (reached >= seq.length)
                    break;
            } else if (slips++ >= slack)
                break;
        }
        return FittingSequence.score(reached, seq.length);
    }
}
