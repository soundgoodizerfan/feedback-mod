// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.gametest;

import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.Heat;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody;
import io.github.soundgoodizerfan.feedback.core.unit.ThermalMass;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A warmer room pulls a vessel nearer its flame and never past it. */
@GameTestHolder(Feedback.MOD_ID)
@PrefixGameTestTemplate(false)
public class AmbientGameTests {

    private static final class Body implements ThermalBody {
        private Tu temperature = ThermalTuning.AMBIENT_TU;

        @Override
        public Tu getTemperature() {
            return temperature;
        }

        @Override
        public void setTemperature(Tu tu) {
            temperature = tu;
        }

        @Override
        public ThermalMass getThermalMass() {
            return new ThermalMass(200f);
        }
    }

    @GameTest(template = "empty")
    public static void netherRoomIsWarmerAndOverworldIsTheDefault(GameTestHelper helper) {
        helper.assertTrue(AmbientTable.of(Level.OVERWORLD.location()).equals(ThermalTuning.AMBIENT_TU),
                "overworld reads the default");
        helper.assertTrue(AmbientTable.of(Level.NETHER.location()).value() > ThermalTuning.AMBIENT_TU.value(),
                "the nether is listed warmer than the default");
        helper.assertTrue(AmbientTable.of(ResourceLocation.parse("nowhere:void")).equals(ThermalTuning.AMBIENT_TU),
                "an unlisted dimension reads the default");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void warmerRoomNarrowsTheGapButNeverPassesTheFlame(GameTestHelper helper) {
        Tu fire = new Tu(1200f);
        Tu cool = AmbientTable.of(Level.OVERWORLD.location());
        Tu warm = AmbientTable.of(Level.NETHER.location());
        Body home = new Body();
        Body nether = new Body();
        for (int i = 0; i < 20000; i++) {
            Heat.tick(home, fire, cool, true);
            Heat.tick(nether, fire, warm, true);
            helper.assertTrue(nether.getTemperature().value() <= fire.value(), "never past the flame");
        }
        helper.assertTrue(nether.getTemperature().value() > home.getTemperature().value(),
                "the warmer room sits nearer the flame");
        helper.assertTrue(Math.abs(nether.getTemperature().value() - Heat.equilibrium(nether, fire, warm).value()) < 0.5f,
                "simulation settles on equilibrium");
        helper.assertTrue(Heat.equilibrium(nether, fire, warm).value() < fire.value(),
                "equilibrium is under the flame");
        helper.succeed();
    }

    /** The space worlds' figures (90 and -150) were rejected at load once, and read as a 20 Tu room. */
    @GameTest(template = "empty")
    public static void spaceDimensionsLoadPastTheOldRange(GameTestHelper helper) {
        helper.assertTrue(AmbientTable.of(Feedback.id("acid_cloud")).value() == 90f, "acid cloud reads 90");
        helper.assertTrue(AmbientTable.of(Feedback.id("frozen_moon")).value() == -150f, "frozen moon reads -150");
        helper.assertTrue(ThermalTuning.warmLine(AmbientTable.of(Feedback.id("acid_cloud"))).value() > 90f,
                "in a 90 Tu room, warm is over the room");
        helper.assertTrue(ThermalTuning.warmLine(ThermalTuning.AMBIENT_TU).equals(ThermalTuning.WARM_TU),
                "in the default room, warm is the usual line");
        helper.assertTrue(ThermalTuning.warmLine(AmbientTable.of(Feedback.id("frozen_moon"))).equals(ThermalTuning.WARM_TU),
                "a cold room keeps the usual line");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aPumpsRoomIsTheAmbientInsideIt(GameTestHelper helper) {
        var level = helper.getLevel();
        var inside = helper.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1));
        var outside = helper.absolutePos(new net.minecraft.core.BlockPos(3, 1, 3));
        var pump = helper.absolutePos(new net.minecraft.core.BlockPos(2, 1, 2));
        var room = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();
        room.add(inside.asLong());
        float before = AmbientTable.at(level, inside).value();
        io.github.soundgoodizerfan.feedback.core.thermal.RoomAmbient.report(level, pump, room, -10f);
        helper.assertTrue(AmbientTable.at(level, inside).value() == -10f, "inside the room reads the room");
        helper.assertTrue(AmbientTable.at(level, outside).value() == before, "outside it reads the air");
        io.github.soundgoodizerfan.feedback.core.thermal.RoomAmbient.forget(level, pump);
        helper.assertTrue(AmbientTable.at(level, inside).value() == before, "a forgotten room is gone");
        helper.succeed();
    }
}
