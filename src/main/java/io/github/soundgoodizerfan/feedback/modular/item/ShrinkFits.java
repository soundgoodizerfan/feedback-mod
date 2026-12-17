// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.item;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.bench.ForgeRhythm;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialIngredient;
import io.github.soundgoodizerfan.feedback.process.ShrinkFit;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Shrink fits: a heated hoop slipped over a part cools tight round it. The grip is the interference it was fitted with (the ring's
 * expansion times how far past the room it was) and the ring's yield strength; heating the assembly gives some of it back
 * when the ring grows more than the part under it, and it returns on cooling. What a fit does follows the part it goes on:
 * a gun barrel takes more chamber pressure, a pressure shell holds higher lines, a hafted tool's head stays put and wears less.
 */
public final class ShrinkFits {

    /** The form a ring is: any material that has it. */
    public static final String RING_FORM = "hoop";

    private ShrinkFits() {
    }

    public enum Use {
        BARREL, SHELL, COLLAR
    }

    /** The socket the ring goes round on {@code type}. */
    @Nullable
    private static String inner(GearType type, Use use) {
        return switch (use) {
            case BARREL -> "barrel";
            case COLLAR -> "haft";
            case SHELL -> java.util.stream.Stream.of("vessel_shell", "boiler_shell", "tank_shell").filter(type.sockets()::containsKey).findFirst().orElse(null);
        };
    }

    /** What a hoop on {@code type} would do, or null if it takes none. Told by behaviour and socket names, never by item. */
    @Nullable
    public static Use use(GearType type) {
        if (type.behaviour().equals("ranged"))
            return type.sockets().containsKey("barrel") ? Use.BARREL : null;
        if (java.util.stream.Stream.of("vessel_shell", "boiler_shell", "tank_shell").anyMatch(type.sockets()::containsKey))
            return Use.SHELL;
        return type.sockets().containsKey("haft") && type.sockets().containsKey("head") ? Use.COLLAR : null;
    }

    @Nullable
    public static Use use(@Nullable GearBuild design) {
        GearType type = design == null ? null : GearData.known().types().get(design.type());
        return type == null ? null : use(type);
    }

    @Nullable
    private static Material material(net.minecraft.resources.ResourceLocation id) {
        return ClientMaterials.known().get(id);
    }

    private static float expansion(@Nullable Material m) {
        return m == null ? 0f : m.thermal().expansion().orElse(0f);
    }

    /** The material of the part a ring goes round, or null. */
    @Nullable
    private static Material inner(GearBuild design, Use use) {
        GearType type = GearData.known().types().get(design.type());
        String socket = type == null ? null : inner(type, use);
        var part = socket == null ? null : design.fill(socket);
        return part == null ? null : material(part.material());
    }

    /** The interference a ring of {@code ring} at {@code ringTu} goes on with. */
    public static float strainAt(Material ring, float ringTu) {
        return expansion(ring) * Math.max(0f, ringTu - ThermalTuning.AMBIENT_TU.value());
    }

    /** The share (0 to 1) of the fit still tight with the whole assembly at {@code tu}. */
    public static float hold(ShrinkFit fit, @Nullable Material ring, @Nullable Material under, float tu) {
        if (fit.strain() <= 0f)
            return 0f;
        float lost = (expansion(ring) - expansion(under)) * (tu - ThermalTuning.AMBIENT_TU.value());
        return Math.max(0f, Math.min(1f, (fit.strain() - lost) / fit.strain()));
    }

    /** What the fit is worth tight, 0 to 1: the interference against a full one, by how much hoop stress the ring's metal carries. */
    public static float tightness(ShrinkFit fit, @Nullable Material ring) {
        if (ring == null)
            return 0f;
        float yield = ring.mechanical().yieldStrength().map(y -> y.value()).orElse(0f);
        return Math.min(1f, fit.strain() / ModularTuning.SHRINK_FULL_STRAIN) * yield / (yield + ModularTuning.SHRINK_HALF_YIELD);
    }

    /** What a fit on {@code design} gives with the assembly at {@code tu}, 0 to 1. */
    public static float grip(@Nullable ShrinkFit fit, @Nullable GearBuild design, float tu) {
        Use use = use(design);
        if (fit == null || use == null)
            return 0f;
        Material ring = material(fit.ring());
        return tightness(fit, ring) * hold(fit, ring, inner(design, use), tu);
    }

    /** The share of the fit that has come loose at {@code tu}, 0 with no fit or a tight one. */
    public static float looseness(@Nullable ShrinkFit fit, @Nullable GearBuild design, float tu) {
        Use use = use(design);
        if (fit == null || use == null)
            return 0f;
        return 1f - hold(fit, material(fit.ring()), inner(design, use), tu);
    }

    public static float grip(ItemStack stack, Level level) {
        ShrinkFit fit = stack.get(FDataComponents.SHRINK_FIT.get());
        return fit == null ? 0f : grip(fit, ModularStacks.build(stack), ItemHeat.get(stack, level).value());
    }

    public static float looseness(ItemStack stack, Level level) {
        ShrinkFit fit = stack.get(FDataComponents.SHRINK_FIT.get());
        return fit == null ? 0f : looseness(fit, ModularStacks.build(stack), ItemHeat.get(stack, level).value());
    }

    /** What a hoop weighs, kg: for a gun it is carried. */
    public static float mass(ItemStack stack) {
        ShrinkFit fit = stack.get(FDataComponents.SHRINK_FIT.get());
        Material m = fit == null ? null : material(fit.ring());
        return m == null ? 0f : m.density().muPerMb() * ModularTuning.SHRINK_RING_LITRES;
    }

    /** The wear points a hit costs a hooped tool: a tight collar turns some away, a loose one adds to them. */
    public static int toolWear(ItemStack stack, int amount, @Nullable Level level) {
        ShrinkFit fit = stack.get(FDataComponents.SHRINK_FIT.get());
        if (fit == null || level == null || use(ModularStacks.build(stack)) != Use.COLLAR)
            return amount;
        float share = 1f - ModularTuning.COLLAR_WEAR_SAVED * grip(stack, level)
                + ModularTuning.COLLAR_LOOSE_WEAR * looseness(stack, level);
        float exact = amount * share;
        int whole = (int) exact;
        return whole + (level.random.nextFloat() < exact - whole ? 1 : 0);
    }

    /** What came of trying a ring on a piece. */
    public enum Result {
        /** The piece takes no hoop. */
        NOT_HERE,
        /** The ring has not grown enough to go over. */
        TOO_COOL,
        FITTED
    }

    /**
     * Shrink the hot {@code ring} onto {@code piece}, which is changed in place. A hoop already on it is replaced. A collar
     * hotter than the haft burns at chars it, a flaw on the handle.
     */
    public static Result fit(ItemStack piece, ItemStack ring, Level level) {
        Use use = use(ModularStacks.build(piece));
        var located = MaterialIngredient.locate(ring);
        if (use == null || located.isEmpty() || !located.get().form().equals(RING_FORM))
            return Result.NOT_HERE;
        float tu = ItemHeat.get(ring, level).value();
        float strain = strainAt(located.get().material(), tu);
        if (strain < ModularTuning.SHRINK_MIN_STRAIN)
            return Result.TOO_COOL;
        if (use == Use.COLLAR)
            char_(piece, tu);
        piece.set(FDataComponents.SHRINK_FIT.get(), new ShrinkFit(located.get().id(), strain));
        Feedback.LOGGER.debug("Shrink fit: {} at {} Tu, strain {}, on {}", located.get().id(), tu, strain, piece);
        return Result.FITTED;
    }

    private static void char_(ItemStack piece, float ringTu) {
        GearBuild design = ModularStacks.build(piece);
        var haft = design == null ? null : design.fill(inner(GearData.known().types().get(design.type()), Use.COLLAR));
        Material m = haft == null ? null : material(haft.material());
        if (m == null || m.get(MaterialFacets.COMBUSTION).isEmpty())
            return;
        float burns = m.thermal().oxidationTemperature().map(Tu::value).orElse(Float.MAX_VALUE);
        if (ringTu <= burns)
            return;
        int flaw = Math.min(ForgeRhythm.MAX_FLAW, haft.flaw() + (int) Math.ceil((ringTu - burns) / ModularTuning.COLLAR_CHAR_TU_PER_FLAW));
        Map<net.minecraft.resources.ResourceLocation, Material> materials = ClientMaterials.known();
        ModularStacks.assemble(piece, design.with("haft", List.of(haft.withFlaw(flaw))), materials);
        Feedback.LOGGER.debug("Shrink fit: haft {} charred to flaw {} by a ring at {} Tu", haft.material(), flaw, ringTu);
    }
}
