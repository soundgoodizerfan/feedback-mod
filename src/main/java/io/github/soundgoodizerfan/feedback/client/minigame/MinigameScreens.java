// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.minigame;

import java.util.HashMap;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringMinigames;
import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringTableMenu;
import io.github.soundgoodizerfan.feedback.net.MinigameOpenPayload;
import io.github.soundgoodizerfan.feedback.client.bench.EngineeringTableScreen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Engineering Table's hand-work games on the client: game id to the screen that plays it. A game screen is a plain
 * {@code Screen} opened over the table's screen ({@code parent}), plays its rounds, sends ONE
 * {@link io.github.soundgoodizerfan.feedback.net.MinigameSamplesPayload} through {@link #report} and returns to the parent with
 * {@code setScreen(parent)} once its {@code Opening} is shut. Add a game: {@link #register} it below and give the server side an
 * {@link EngineeringMinigames} id.
 */
public final class MinigameScreens {

    /** Builds a game's screen from the table screen, its menu and what the server asked for. */
    interface Opener {
        public Screen open(Screen parent, EngineeringTableMenu menu, MinigameOpenPayload session);
    }

    private static final Map<ResourceLocation, Opener> GAMES = new HashMap<>();

    static {
        register(EngineeringMinigames.TORQUE, TorqueScreen::new);
        register(EngineeringMinigames.UPSET, UpsetScreen::new);
        register(EngineeringMinigames.FITTING, FittingScreen::new);
        register(EngineeringMinigames.NOTES, NotesScreen::new);
        register(EngineeringMinigames.DESIGN_FIX, DesignFixScreen::new);
    }

    private MinigameScreens() {
    }

    static void register(ResourceLocation id, Opener opener) {
        GAMES.put(id, opener);
    }

    public static void open(EngineeringTableScreen parent, MinigameOpenPayload session) {
        ResourceLocation id = ResourceLocation.tryParse(session.game());
        Opener opener = id == null ? null : GAMES.get(id);
        LocalPlayer player = Minecraft.getInstance().player;
        if (opener != null && player != null && session.rounds() > 0)
            Minecraft.getInstance().setScreen(opener.open(parent, parent.getMenu(), session));
    }

    /** Opens the research game over the Research Table's screen. */
    public static void openResearch(Screen parent, io.github.soundgoodizerfan.feedback.net.ResearchOpenPayload session) {
        // the table's mode picks the game: treatises play cards, rites purify a grid (their plan is the rite's figures), apps a terminal
        Minecraft.getInstance().setScreen(switch (session.kind()) {
            case 0 -> new TreatiseHandScreen(parent, session);
            case 1 -> new RitePurifyScreen(parent, session);
            default -> new AppHackScreen(parent, session);
        });
    }

    /** The container id of a practice game: no table, so nothing is sent for it. */
    static final int PRACTICE = -1;

    /** A built-in treatise to play for fun: the concepts of "why a blade cuts", with no eureka and no school. */
    private static final String PRACTICE_PLAN = "{\"title\":\"Why a blade cuts\",\"concepts\":{\"muscle\":{\"label\":\"Your arm\",\"traits\":[\"force\",\"motion\"]},"
            + "\"wedge\":{\"label\":\"A wedge\",\"traits\":[\"thin\",\"pressure\"]},\"edge\":{\"label\":\"An edge\",\"traits\":[\"thin\",\"hard\"]},"
            + "\"steel\":{\"label\":\"Steel\",\"traits\":[\"hard\",\"metal\"]},\"grind\":{\"label\":\"Grinding\",\"traits\":[\"grit\",\"thin\"]},"
            + "\"whetstone\":{\"label\":\"Whetstone\",\"traits\":[\"grit\",\"hard\"]},\"bruise\":{\"label\":\"A bruise\",\"traits\":[\"force\",\"soft\"]},"
            + "\"swing\":{\"label\":\"A swing\",\"traits\":[\"motion\",\"speed\"]},\"impact\":{\"label\":\"An impact\",\"traits\":[\"speed\",\"pressure\"]},"
            + "\"spot\":{\"label\":\"A small spot\",\"traits\":[\"pressure\",\"thin\"]},\"sliver\":{\"label\":\"A thin sliver\",\"traits\":[\"thin\",\"metal\"]},"
            + "\"stick\":{\"label\":\"A stick\",\"traits\":[\"soft\",\"motion\"]}},\"start\":\"muscle\",\"goal\":\"edge\","
            + "\"replay\":[\"You press the blade into the target.\",\"The force runs down into a line as thin as you can grind it.\",\"A harder metal keeps that line thin for longer.\"],"
            + "\"question\":\"Why does the blade cut where the stick only bruises?\",\"options\":[\"It is heavier\",\"The same force over a much thinner line\",\"It is a better metal\"],\"answer\":1}";

    /**
     * Plays a research game for fun over {@code parent} (the Computer's screen): {@code kind} 0 is the treatise cards on a built-in subject, 1 the
     * rite on a random figure of three element pairs. Same screens, same rules; the container id is {@link #PRACTICE}, which the screens read as
     * "send nothing", so there is no research, no ink or specimen spent and no reward. Seeded fresh each time.
     */
    public static void openPractice(Screen parent, int kind) {
        int seed = (int) (System.nanoTime() ^ 0x5DEECE66DL);
        java.util.Random dice = new java.util.Random(seed);
        String plan = kind == 0 ? PRACTICE_PLAN : new io.github.soundgoodizerfan.feedback.modular.research.RitePurify.Params(dice.nextInt(2), 1, 0.4f, 0.3f, false, 4,
                io.github.soundgoodizerfan.feedback.modular.research.RitePurify.Params.pack(dice.nextInt(7), dice.nextInt(7), dice.nextInt(7))).encode();
        io.github.soundgoodizerfan.feedback.Feedback.LOGGER.debug("Practice game: kind {} seed {} (nothing is sent to the server)", kind, seed);
        openResearch(parent, new io.github.soundgoodizerfan.feedback.net.ResearchOpenPayload(PRACTICE, plan, 0, seed, kind, 1, ""));
    }

    /** Sends the one result of a game: its raw inputs, which the server grades ({@code EngineeringGames}). */
    static void report(int container, float[] samples) {
        java.util.List<Float> list = new java.util.ArrayList<>(samples.length);
        for (float v : samples)
            list.add(v);
        PacketDistributor.sendToServer(new io.github.soundgoodizerfan.feedback.net.MinigameSamplesPayload(container, list));
    }

    /** Sends the notes game's score, the one result the server takes on trust (it is never a gate). */
    static void report(int container, float score) {
        report(container, new float[] { Math.max(0f, Math.min(1f, score)) });
    }
}
