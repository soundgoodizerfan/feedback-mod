// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.gametest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import io.github.soundgoodizerfan.feedback.client.bench.PanelAudit;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Not a test of its own: the way {@code scripts/check_blueprint_panel.py} gets {@link PanelAudit} run with every datapack table loaded.
 * Its namespace is enabled only by the {@code panelAudit} Gradle run, so no other test run includes it; the script reads the report.
 */
@GameTestHolder("feedback_audit")
@PrefixGameTestTemplate(false)
public class PanelAuditGameTest {

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void blueprintPanel(GameTestHelper helper) throws IOException {
        List<String> lines = PanelAudit.run(ModularTypes.get().types(), MaterialTable.get().materials(), helper.getLevel());
        Files.write(Path.of(System.getProperty("feedback.panelAudit", "panel_audit.txt")), lines);
        helper.succeed();
    }

    /** What every part takes and whether a need limits it; {@code scripts/check_part_limits.py} reads the report. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void partLimits(GameTestHelper helper) throws IOException {
        List<String> lines = io.github.soundgoodizerfan.feedback.modular.blueprint.PartLimitAudit.run(ModularTypes.get().types(), MaterialTable.get().materials());
        Files.write(Path.of(System.getProperty("feedback.partLimits", "part_limits.txt")), lines);
        helper.succeed();
    }

    /** Old bake against new, part by part ({@code ModelEquivalence}); the report says how many disagree and how. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void modelEquivalence(GameTestHelper helper) throws IOException {
        List<String> lines = io.github.soundgoodizerfan.feedback.modular.schema.ModelEquivalence.run(ModularTypes.get().types(),
                MaterialTable.get().materials(), io.github.soundgoodizerfan.feedback.modular.schema.GearData.get());
        Files.write(Path.of(System.getProperty("feedback.modelEquivalence", "model_equivalence.txt")), lines);
        helper.succeed();
    }
}
