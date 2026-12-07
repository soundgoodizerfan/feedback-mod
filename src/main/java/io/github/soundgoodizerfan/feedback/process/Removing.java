// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.Optional;

import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.core.unit.St;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Cutting on one workpiece -- {@link Deforming}'s own shape, for the removal family.
 *
 * <h2>Progress is the accumulated-Wu component, not {@code ItemHeat}</h2>
 * Deliberately the same {@link FDataComponents#WORK}/{@link FDataComponents#WORK_REQUIRED} pair
 * {@link Deforming} already writes -- removal only changes when work is actually applied, exactly
 * like a hammer's blow, and nothing about it is a function of elapsed time the way a workpiece's
 * temperature is. Reusing {@code ItemHeat}'s stamp-and-tick pattern here would be a correctness
 * bug, not a style choice: a drilled hole does not get deeper while the part sits in a chest.
 * {@link FDataComponents#WORK_OPERATION} is tagged with the caller's own {@link Operation}
 * ({@code TURN}/{@code DRILL}/{@code GRIND}) so switching a workpiece between two different
 * operations -- including two removal operations, not only removal-versus-deformation -- forfeits
 * whatever progress was pending, the same rule {@link Deforming} already enforces between
 * {@code BLOW}/{@code DRAW}/{@code ROLL}.
 */
public final class Removing {

    private static final int MAX_CASCADE = 8;

    /** What became of a cut. Only {@link #WORKED} changed the workpiece. */
    public enum Outcome {
        WORKED,
        /** Nothing in {@link RemovalTable} answers for this item. */
        NO_PROCESS,
        /** The tool's hardness does not exceed this material's -- a hard gate (§7), not a slow route. */
        WRONG_TOOL;

        public boolean landed() {
            return this == WORKED;
        }
    }

    /**
     * @param result    the workpiece after the cut, or the untouched input when nothing landed
     * @param delivered Wu this call put into the material, fraction included -- what a caller
     *                  scales grit loss or interface heat by
     * @param carried   the fraction of a Wu not yet credited to the workpiece; hand it back in
     *                  on the next call
     * @param swarf     what the cut-away metal is as scrap, per the entry that was cut
     */
    public record Cut(ItemStack result, Outcome outcome, float delivered, float carried, ItemStack swarf) {
        public boolean landed() {
            return outcome.landed();
        }

        static Cut failed(ItemStack workpiece, Outcome outcome, float carried) {
            return new Cut(workpiece, outcome, 0f, carried, ItemStack.EMPTY);
        }
    }

    private Removing() {
    }

    /**
     * Apply {@code passes} passes of {@code driveForce} through a tool of {@code toolHardness} to
     * {@code workpiece}, for the given {@code operation}. The input stack is never mutated.
     *
     * <h3>Why a fraction is carried, and where</h3>
     * One pass of a light cut on steel is about half a Wu. The workpiece's own {@code WORK} is a
     * whole number -- it is what calipers read -- so the fraction rides on the machine between
     * calls ({@code carriedWu}) and is lost if the workpiece is taken out, which costs under one
     * Wu and is the honest price of interrupting a cut.
     *
     * @param level only for carrying the workpiece's heat across a finished stage, as
     *              {@link Deforming} does
     */
    public static Cut apply(ItemStack workpiece, St driveForce, St toolHardness, Operation operation,
                            float passes, float carriedWu, Level level) {
        return apply(workpiece, driveForce, toolHardness, operation, passes, carriedWu, level, "");
    }

    /** {@link #apply(ItemStack, St, St, Operation, float, float, Level)} through a die family seated in the machine ({@code ""} for none). */
    public static Cut apply(ItemStack workpiece, St driveForce, St toolHardness, Operation operation,
                            float passes, float carriedWu, Level level, String die) {
        if (workpiece.isEmpty())
            return Cut.failed(workpiece, Outcome.NO_PROCESS, 0f);

        Optional<Removal> maybe = RemovalTable.get().find(workpiece, operation, die);
        if (maybe.isEmpty()) // not a form step: perhaps a cut into a part's shape (spec 12)
            return Machining.get().cut(workpiece, driveForce, toolHardness, operation, passes)
                    .orElseGet(() -> Cut.failed(workpiece, Outcome.NO_PROCESS, carriedWu));

        Removal removal = maybe.get();
        if (!removal.canBeCutBy(toolHardness))
            return Cut.failed(workpiece, Outcome.WRONG_TOOL, carriedWu);

        float fu = removal.cutFrom(driveForce) * passes;
        float total = carriedWu + fu;
        int delivered = (int) total;
        float carried = total - delivered;
        if (delivered == 0)
            return new Cut(workpiece, Outcome.WORKED, fu, carried, removal.swarf());

        ItemStack result = workpiece.copy();

        Operation priorOperation = result.getOrDefault(FDataComponents.WORK_OPERATION.get(), operation);
        int carriedWork = priorOperation == operation
                ? result.getOrDefault(FDataComponents.WORK.get(), 0) : 0;
        int worked = carriedWork + delivered;

        Removal stage = removal;
        for (int guard = 0; guard < MAX_CASCADE && worked >= stage.work(); guard++) {
            int stageWork = stage.work(), stageWorked = worked;
            worked -= stage.work();
            // Cutting does not cool the part -- see Deforming's cascade for the same rule.
            Tu heat = ItemHeat.get(result, level);
            result = Machining.get().stamp(stage.finish(result));
            ItemHeat.set(result, heat, level);
            if (WorkLedger.keeps(operation))
                WorkLedger.stamp(result, stageWorked, stageWork);

            Optional<Removal> next = RemovalTable.get().find(result, operation, die);
            if (next.isEmpty()) {
                worked = 0;
                break;
            }
            stage = next.get();
        }

        if (worked > 0) {
            result.set(FDataComponents.WORK.get(), worked);
            result.set(FDataComponents.WORK_REQUIRED.get(), stage.work());
            result.set(FDataComponents.WORK_OPERATION.get(), operation);
        } else {
            result.remove(FDataComponents.WORK.get());
            result.remove(FDataComponents.WORK_REQUIRED.get());
            result.remove(FDataComponents.WORK_OPERATION.get());
        }

        return new Cut(result, Outcome.WORKED, fu, carried, removal.swarf());
    }
}
