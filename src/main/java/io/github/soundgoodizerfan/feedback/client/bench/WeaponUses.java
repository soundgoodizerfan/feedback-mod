// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.client.bench.BenchUses.Use;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryStats;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.hazard.Grip;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.bake.LauncherSpec;
import io.github.soundgoodizerfan.feedback.modular.combat.RangedDispatch;
import io.github.soundgoodizerfan.feedback.modular.combat.ShieldHeat;
import io.github.soundgoodizerfan.feedback.modular.combat.Throwing;
import io.github.soundgoodizerfan.feedback.modular.engineering.ToolAbilities;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.prep.PrepWork;
import io.github.soundgoodizerfan.feedback.modular.trait.Mail;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits;
import io.github.soundgoodizerfan.feedback.modular.trait.Rigid;
import io.github.soundgoodizerfan.feedback.weapon.BulletShape;
import io.github.soundgoodizerfan.feedback.weapon.GunCondition;
import io.github.soundgoodizerfan.feedback.modular.item.ModularShield;
import io.github.soundgoodizerfan.feedback.modular.item.ModularSpoon;
import io.github.soundgoodizerfan.feedback.modular.type.ModularMeasures;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.weapon.Blast;
import io.github.soundgoodizerfan.feedback.weapon.GunFigures;
import io.github.soundgoodizerfan.feedback.weapon.GunSpec;
import io.github.soundgoodizerfan.feedback.weapon.GunTuning;
import io.github.soundgoodizerfan.feedback.weapon.HandlingPhysics;
import io.github.soundgoodizerfan.feedback.weapon.FireMode;
import io.github.soundgoodizerfan.feedback.modular.trait.GunThermalFit;
import io.github.soundgoodizerfan.feedback.modular.trait.GunSear;
import io.github.soundgoodizerfan.feedback.modular.trait.GunReticle;
import io.github.soundgoodizerfan.feedback.modular.trait.GunObturator;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearHead;

/**
 * The numbers the Blueprint Table reads for weapons, tools and hand types beside their figures: what a hafted build can harvest and
 * throw, a gun's rounds and heat, a charge's fragments and fuse, a shield's slow and heat, a spoon's stir. {@link BenchUses} calls
 * {@link #of} for every type; a number a build has no use for (a gun fed from a magazine holds no rounds of its own) is left out, and
 * which of them a type lists is its {@code measures}, never decided here.
 */
final class WeaponUses {

    private WeaponUses() {
    }

    static List<Use> of(GearBuild d, GearType t) {
        Map<ResourceLocation, Material> mats = ClientMaterials.get();
        return switch (t.behaviour()) {
            case "swung" -> hafted(d, t, mats);
            case "ranged" -> switch (io.github.soundgoodizerfan.feedback.weapon.GunKind.of(t)) {
                case LAUNCHER -> spring(d, t, mats);
                case POWDER -> gun(d, t, mats);
                case null, default -> List.of();
            };
            case "charge" -> charge(d, t, mats);
            case "shield" -> shield(d, t, mats);
            case "bow", "crossbow" -> bow(d, t, mats);
            case "armour" -> armour(d, t);
            case "hand" -> spoon(d, t, mats);
            default -> List.of();
        };
    }

    // --- helpers: the table's own line shapes, kept here so BenchUses stays another agent's ---------------------

    private static Use num(String id, float value, String text) {
        return new Use(id, Component.translatable(ModularMeasures.langKey(id), text), value);
    }

    private static Use fixed(String id, float value, String format) {
        return num(id, value, String.format(Locale.ROOT, format, value));
    }

    private static Use pct(String id, float share) {
        return num(id, share, Long.toString(Math.round(share * 100)));
    }

    // --- hafted: harvest class, hammer blow, throw speed -------------------------------------------------------

    private static List<Use> hafted(GearBuild d, GearType plan, Map<ResourceLocation, Material> mats) {
        Optional<ModularFigures> baked = BenchUses.bake(d, GearData.known(), mats, false);
        if (baked.isEmpty())
            return List.of();
        ModularFigures f = baked.get();
        List<Use> out = new ArrayList<>();
        // What a blow of the head carries: a share of an ordinary hand-forging blow, capped at all of it (ModularHandTool.of).
        if (f.get(Fig.STRIKE_ST) > 0f)
            out.add(pct("hammer.blow", Math.min(1f, f.get(Fig.STRIKE_ST) / FTuning.HAND_SWING_BLOW_ST.value())));
        // What a thrown build leaves the hand at: one arm's throw over its mass (Throwing.launchSpeed).
        if (f.get(Fig.MASS) > 0f)
            out.add(fixed("throw.speed", Throwing.launchSpeed(f.get(Fig.MASS)), "%.2f"));
        // The ways its heads strike (the stance wheel's second ring), named from the baked fits.
        GearData data = GearData.known();
        List<io.github.soundgoodizerfan.feedback.combat.hit.StrikeStyle> offers = new ArrayList<>(GearHead.typeStyles(d, data));
        GearHead.of(d, data).forEach(h -> offers.addAll(h.styles()));
        List<Component> names = new ArrayList<>();
        for (var s : offers)
            if (f.stats().containsKey(io.github.soundgoodizerfan.feedback.combat.hit.StrikeStyle.key(s.id()))
                    && names.stream().noneMatch(n -> n.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                            && t.getKey().equals(io.github.soundgoodizerfan.feedback.combat.hit.StrikeStyle.langKey(s.id()))))
                names.add(Component.translatable(io.github.soundgoodizerfan.feedback.combat.hit.StrikeStyle.langKey(s.id())));
        if (!names.isEmpty())
            out.add(new Use("styles", Component.translatable(ModularMeasures.langKey("styles"),
                    net.minecraft.network.chat.ComponentUtils.formatList(names, Component.literal(", "))), names.size()));
        Harvest harvest = harvest(d, f);
        if (harvest.rank() >= 0)
            out.add(new Use("dig.class", Component.translatable(ModularMeasures.langKey("dig.class"),
                    Component.translatable(ModularMeasures.langKey("dig.class") + "." + harvest.rank())), harvest.rank()));
        // The hardest block the edge cuts without chipping: the rule ModularStacks.misuse runs, read for the edge that digs.
        out.add(fixed("chip.limit", ModularStacks.cleanHardness(harvest.toughness(), f.get(Fig.HARDNESS), d.edge()), "%.3g"));
        // What a blow makes of a parry: window, recovery, cone and the Work the weapon takes clean, from the one profile the runtime reads.
        if (ParryStats.melee(d, plan)) {
            ParryTuning.Profile parry = ParryTuning.profile(f.get(Fig.MASS), f.get(Fig.REACH), f.get(Fig.BALANCE));
            out.add(num("parry.window", parry.window(), Integer.toString(parry.window())));
            out.add(num("parry.recover", parry.recovery(), Integer.toString(parry.recovery())));
            out.add(num("parry.cone", parry.coneHalfDeg(), Integer.toString(Math.round(parry.coneHalfDeg()))));
            out.add(num("parry.rating", parry.rating(), Integer.toString(Math.round(parry.rating()))));
        }
        out.addAll(handWork(d, plan, mats, f));
        return out;
    }

    /** What a hafted build's file, bit or knife does at the bench, in words (a grain, a tip, a slide has no number worth a bar). */
    private static List<Use> handWork(GearBuild d, GearType plan, Map<ResourceLocation, Material> mats, ModularFigures f) {
        List<Use> out = new ArrayList<>();
        ToolAbilities.Face file = ToolAbilities.face(d, plan, "file_head");
        if (file != null) {
            float grains = file.param("grains", 1f), marks = file.param("marks", 0f);
            int cut = grains >= 1.5f ? 0 : grains >= 0.75f ? 1 : 2;
            out.add(word("file.cut", cut, new String[] {"coarse", "medium", "fine"}[cut]));
            out.add(word("file.finish", marks < 0f ? 1 : 0, marks < 0f ? "polishes" : "marks"));
        }
        // a drill bites as hard as the arm bears on it, scaled by its flute
        ToolAbilities.Face drill = ToolAbilities.face(d, plan, "drill_tip");
        if (drill != null)
            out.add(fixed("drill.feed", io.github.soundgoodizerfan.feedback.core.FTuning.HAND_DRILL_ST.value() * drill.param("bite", 1f), "%.1f St"));
        ToolAbilities.Face bit = ToolAbilities.face(d, plan, "driver_bit");
        if (bit != null) {
            String best = "none";
            float top = 0f;
            for (String form : List.of("screw", "machine_bolt", "rivet"))
                if (bit.param(form, 0f) > top) {
                    top = bit.param(form, 0f);
                    best = form;
                }
            out.add(word("driver.fit", List.of("none", "screw", "machine_bolt", "rivet").indexOf(best), best));
            boolean ratchet = ToolAbilities.ratchet(d, plan, mats) > 0f;
            out.add(word("driver.ratchet", ratchet ? 1 : 0, ratchet ? "yes" : "no"));
        }
        for (GearHead head : GearHead.of(d, GearData.known())) {
            if (head.spent() || !head.kind().equals("blade") || f.get(Fig.BENCH_KNIFE) <= 0f)
                continue;
            PrepWork.Edge edge = PrepWork.Edge.of(d, plan);
            String cut = edge.slide() >= 1.3f ? "slicing" : edge.grain() >= 1.1f ? "boning" : "plain";
            out.add(word("knife.cut", edge.slide(), cut));
            break;
        }
        return out;
    }

    /** A text row: the line is the id's template over the word {@code <id>.<word>}; {@code rank} sorts it. */
    private static Use word(String id, float rank, String word) {
        return new Use(id, Component.translatable(ModularMeasures.langKey(id), Component.translatable(ModularMeasures.langKey(id) + "." + word)), rank);
    }

    /**
     * What the build's faces can drop, 0 (soft blocks only) to 3 (diamond class), or -1 for a build that digs nothing: the same reading
     * as {@code ModularStacks.tool} (the head that digs stone sets it, an edge too brittle for its hardness is held back to stone).
     */
    private static Harvest harvest(GearBuild d, ModularFigures f) {
        GearData data = GearData.known();
        List<GearHead> heads = GearHead.of(d, data);
        float toughness = f.get(Fig.EDGE_TOUGHNESS);
        if (heads.isEmpty() || heads.stream().allMatch(h -> h.mines().isEmpty()))
            return new Harvest(-1, toughness);
        // A head shaped to dig nothing (a war pick) is a weapon, and no tool.
        GearBuild.Fill wearing = heads.size() == 1 ? d.fill(heads.get(0).socket()) : null;
        if (wearing != null && GearBake.View.of(wearing, data).variant().map(v -> v.params().getOrDefault("digs", 1f) <= 0f).orElse(false))
            return new Harvest(-1, toughness);
        float hardness = f.get(Fig.HARDNESS);
        for (int i = heads.size() - 1; i >= 0; i--)
            if (heads.get(i).mines().stream().anyMatch(m -> m.tag().getPath().equals("mineable/pickaxe"))) {
                hardness = face(f, i, Fig.HARDNESS);
                toughness = face(f, i, Fig.EDGE_TOUGHNESS);
            }
        return new Harvest(ModularTuning.harvestClass(hardness, toughness), toughness);
    }

    /** What the digging edge takes: the class (-1 for none) and the toughness of the face that does it, which the chip rule reads. */
    private record Harvest(int rank, float toughness) {
    }

    /** A figure of face {@code index}: the second and third faces have figures of their own. */
    private static float face(ModularFigures f, int index, Fig fig) {
        if (index == 0)
            return f.get(fig);
        boolean third = index == 2;
        return f.get(switch (fig) {
            case HARDNESS -> third ? Fig.HARDNESS_THIRD : Fig.HARDNESS_OFF;
            default -> third ? Fig.EDGE_TOUGHNESS_THIRD : Fig.EDGE_TOUGHNESS_OFF;
        });
    }

    // --- gun: rounds, heat, aim ---------------------------------------------------------------------------------

    private static List<Use> gun(GearBuild d, GearType t, Map<ResourceLocation, Material> mats) {
        Optional<GunSpec> spec = GunSpec.of(d, t, mats);
        if (spec.isEmpty())
            return List.of();
        List<Use> out = new ArrayList<>();
        spec.get().internalCapacity().ifPresent(n -> out.add(num("gun.rounds", n, Integer.toString(n))));
        Optional<GunFigures> g = spec.get().bake(mats);
        if (g.isPresent()) {
            GunFigures gf = g.get();
            // Heat a shot leaves in the barrel over its thermal mass, and what it sheds a second: sustained fire is the one against the other.
            out.add(fixed("gun.heat", gf.muzzleEnergy() * GunTuning.GUN_HEAT_PER_WORK * gf.heatFactor() / gf.thermalMass().workPerTu(), "%.3g"));
            out.add(fixed("gun.cool", gf.coolingRate().tuPerTick() * FTuning.TICKS_PER_SECOND, "%.3g"));
            // Shots of a plain round nose to the bore's floor: the barrel's hardness against the work the shot does (GunCondition).
            float shots = GunCondition.shotsToFloor(gf.muzzleEnergy(), BulletShape.ROUND_NOSE.wear(), mats.get(spec.get().material()));
            if (shots < Float.MAX_VALUE)
                out.add(num("gun.wear", shots, Long.toString(Math.round(shots))));
        }
        int ms = spec.get().sight().raiseMs();
        out.add(num("gun.aim", ms, Integer.toString(ms)));
        FireMode first = spec.get().layout().action().modes().get(0);
        out.add(new Use("gun.fire", Component.translatable(ModularMeasures.langKey("gun.fire"),
                Component.translatable(ModularMeasures.langKey("gun.fire") + "." + first.name().toLowerCase(Locale.ROOT))), first.ordinal()));
        aimed(d, spec.get(), mats, out);
        return out;
    }

    /** What the add-ons that act only while aiming are worth on a cold gun, from the same material figures their traits read. */
    private static void aimed(GearBuild d, GunSpec spec, Map<ResourceLocation, Material> mats, List<Use> out) {
        for (ModularTraits.Active a : spec.traits()) {
            if (a.trait() instanceof GunObturator) {
                Material m = fitted(d, mats, "obturator");
                if (m == null)
                    continue;
                float seal = Math.max(0f, 1f - m.hardness().value() / a.params().get("soft_limit", 1f));
                float kick = a.params().get("kick_cut", 0.25f) * seal, spread = a.params().get("spread_cut", 0.15f) * seal;
                out.add(two("gun.seal", kick + spread, Math.round(kick * 100), Math.round(spread * 100)));
            } else if (a.trait() instanceof GunSear) {
                Material m = fitted(d, mats, "magnetic_sear");
                if (m == null)
                    continue;
                float hold = m.separation().magnetic() ? m.separation().magnetism() : 0f;
                float spread = a.params().get("spread_cut", 0.15f) * hold, cycle = a.params().get("cycle_cut", 0.1f) * hold;
                out.add(two("gun.sear", spread + cycle, Math.round(spread * 100), Math.round(cycle * 100)));
            } else if (a.trait() instanceof GunThermalFit) {
                Material m = fitted(d, mats, "thermal_sleeve");
                if (m != null)
                    out.add(pct("gun.sleeve", HandlingPhysics.sleeveFollow(m)));
            } else if (a.trait() instanceof GunReticle) {
                Material m = fitted(d, mats, "lit_reticle");
                if (m == null)
                    continue;
                float spread = a.params().get("spread_cut", 0.2f) * m.get(MaterialFacets.LUMINANCE).orElse(0) / 15f;
                out.add(two("gun.reticle", spread, Math.round(a.params().get("dark_at", 7f)), Math.round(spread * 100)));
            }
        }
    }

    private static Use two(String id, float value, Object first, Object second) {
        return new Use(id, Component.translatable(ModularMeasures.langKey(id), first, second), value);
    }

    private static Material fitted(GearBuild d, Map<ResourceLocation, Material> mats, String kind) {
        for (GearBuild.Fill p : d.fills())
            if (p.part().getPath().equals(kind))
                return mats.get(GearBake.main(p, GearData.known()));
        return null;
    }

    // --- charge: fragments, fuse --------------------------------------------------------------------------------

    private static List<Use> charge(GearBuild d, GearType t, Map<ResourceLocation, Material> mats) {
        Optional<Blast.Packed> read = Blast.read(d, t, mats);
        if (read.isEmpty())
            return List.of();
        Blast.Packed p = read.get();
        List<Use> out = new ArrayList<>();
        out.add(fixed("charge.frag", p.fragDamage(), "%.3g"));
        if (p.impact())
            out.add(new Use("charge.fuse", Component.translatable(ModularMeasures.langKey("charge.fuse"),
                    Component.translatable(ModularMeasures.langKey("charge.fuse") + ".impact")), 0f));
        else
            out.add(num("charge.fuse", p.fuseTicks(), p.fuseTicks() + " t (" + BenchHost.get().number(p.fuseTicks() / FTuning.TICKS_PER_SECOND) + " s)"));
        return out;
    }

    // --- shield: slow, heat -------------------------------------------------------------------------------------

    private static List<Use> shield(GearBuild d, GearType t, Map<ResourceLocation, Material> mats) {
        Optional<ModularFigures> baked = BenchUses.bake(d, GearData.known(), mats, false);
        if (baked.isEmpty())
            return List.of();
        List<Use> out = new ArrayList<>();
        ModularFigures sf = baked.get();
        out.add(pct("shield.slow", ModularShield.slow(sf.get(Fig.MASS))));
        // What the face's hardness and edge toughness do (ShieldHeat): hard takes less of a blow as wear, a brittle edge chips under a heavy one.
        out.add(pct("shield.wear", 1f / ShieldHeat.resist(sf.get(Fig.HARDNESS))));
        out.add(fixed("shield.chip", ShieldHeat.chipDamage(sf.get(Fig.EDGE_TOUGHNESS)), "%.3g"));
        GearBuild.Fill facePart = d.fill(t.primary());
        Material face = facePart == null ? null : mats.get(GearBake.main(facePart, GearData.known()));
        if (face != null) {
            Level level = BenchHost.get().level();
            float ambient = AmbientTable.at(level).value();
            Optional<Float> stands = Grip.stands(face);
            // Capacity holds in full to SHIELD_SOFTEN_ONSET of the way from the room to the face's softening point (ShieldHeat.hold).
            if (stands.isPresent() && stands.get() > ambient)
                out.add(num("shield.hot", ShieldHeat.holdsFullTo(ambient, stands.get(), sf.get(Fig.HARDNESS)),
                        BenchHost.get().number(ShieldHeat.holdsFullTo(ambient, stands.get(), sf.get(Fig.HARDNESS)))));
            else
                out.add(new Use("shield.hot", Component.translatable(ModularMeasures.langKey("shield.hot"),
                        Component.translatable(ModularMeasures.langKey("shield.hot") + ".never")), Float.MAX_VALUE));
        }
        return out;
    }

    // --- bow and crossbow: the shot as the traits shape it ------------------------------------------------------

    private static List<Use> bow(GearBuild d, GearType t, Map<ResourceLocation, Material> mats) {
        Optional<ModularFigures> baked = BenchUses.bake(d, GearData.known(), mats, false);
        if (baked.isEmpty())
            return List.of();
        // Limb length, recurve, rest, stabiliser and magazine all act through the traits: the same fold the draw, launch and arrow read.
        RangedDispatch.Shot shot = RangedDispatch.shot(ModularTraits.actives(d, t), baked.get());
        List<Use> out = new ArrayList<>();
        out.add(fixed("bow.draw", shot.drawTicks(), "%.3g"));
        out.add(fixed("bow.speed", shot.speed(), "%.2f"));
        out.add(fixed("bow.damage", shot.damage(), "%.2f"));
        out.add(fixed("bow.spread", shot.spread(), "%.2f"));
        out.add(num("bow.pierce", shot.pierce(), Integer.toString(shot.pierce())));
        out.add(pct("bow.slow", shot.slow()));
        return out;
    }

    /** The share of a slash, a blunt blow and a fall or blast the plates turn, from the mail and rigid traits' own multiples. */
    private static List<Use> armour(GearBuild d, GearType t) {
        List<Use> out = new ArrayList<>();
        for (ModularTraits.Active a : ModularTraits.actives(d, t)) {
            if (a.trait() instanceof Mail) {
                out.add(pct("armour.slash", 1f - Mail.slashMult(a.params())));
                out.add(pct("armour.blunt", 1f - Mail.bluntMult(a.params())));
            } else if (a.trait() instanceof Rigid)
                out.add(pct("armour.shock", 1f - Rigid.absorbMult(a.params())));
        }
        return out;
    }

    // --- spring gun: pellet -------------------------------------------------------------------------------------

    private static List<Use> spring(GearBuild d, GearType t, Map<ResourceLocation, Material> mats) {
        return LauncherSpec.of(d, t, mats)
                .<List<Use>>map(s -> List.of(fixed("spring.damage", s.shot(ModularTuning.AIR_REF_DENSITY, 0f).damage(), "%.2f")))
                .orElse(List.of());
    }

    // --- spoon: stir, skim, hold --------------------------------------------------------------------------------

    private static List<Use> spoon(GearBuild d, GearType t, Map<ResourceLocation, Material> mats) {
        GearData data = GearData.known();
        GearBuild.Fill bowlPart = d.fill("bowl");
        if (bowlPart == null)
            return List.of();
        Optional<ModularFigures> baked = BenchUses.bake(d, data, mats, false);
        Material wear = mats.get(GearBake.main(bowlPart, data));
        if (baked.isEmpty() || wear == null || wear.density().muPerMb() <= 0f)
            return List.of();
        // The bowl's size as the stack reads it: the baked mass over the density of the wearing part (ModularStacks.volumeMb).
        float bowlSize = ModularSpoon.bowl(baked.get().get(Fig.MASS) / wear.density().muPerMb());
        List<Use> out = new ArrayList<>();
        out.add(fixed("spoon.stir", bowlSize * ModularSpoon.shape(d, "stir"), "%.2f"));
        out.add(fixed("spoon.skim", bowlSize * ModularSpoon.shape(d, "scoop"), "%.2f"));
        GearBuild.Fill handle = d.fill("handle");
        Level level = BenchHost.get().level();
        if (handle != null && level != null) {
            float hold = ModularSpoon.holdsTo(level, GearBake.main(handle, data), ModularSpoon.shape(d, "reach"));
            out.add(num("spoon.hold", hold, BenchHost.get().number(hold)));
        }
        return out;
    }
}
