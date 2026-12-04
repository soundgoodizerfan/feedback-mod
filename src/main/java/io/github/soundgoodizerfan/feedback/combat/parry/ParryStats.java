// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.parry;

import java.util.Optional;

import io.github.soundgoodizerfan.feedback.combat.gear.CombatGear;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * What one weapon makes of a parry: window, recovery and cone, read off its baked figures (no item ids;
 * the family decides who may parry). Pure, so the server, the debug command and a later client pose all
 * ask the same thing.
 *
 * @param window       ticks of the active window, before the ping pad
 * @param recovery     ticks of lockout after it
 * @param coneHalfDeg  half-angle of the frontal cone, degrees
 * @param mass         the weapon's baked mass, Mu (for a wearer of a bracer, scaled by the bracer's joint share: the mass the parry rates the weapon against)
 * @param hand         which hand holds it
 * @param stack        the weapon
 * @param projectilesOnly a shield that deflects: it turns projectiles back and does not parry a melee blow
 * @param redirect     a turned projectile's speed over its incoming speed
 * @param knock        how hard a parried melee attacker is thrown back (0 for none)
 */
public record ParryStats(int window, int recovery, float coneHalfDeg, float mass, InteractionHand hand, ItemStack stack,
                         boolean projectilesOnly, float redirect, float knock) {

    /** The weapon {@code who} would parry with: the main hand's if it can, else the off hand's. */
    public static Optional<ParryStats> of(LivingEntity who) {
        Optional<ParryStats> main = of(who.getMainHandItem(), InteractionHand.MAIN_HAND);
        Optional<ParryStats> held = main.isPresent() ? main : of(who.getOffhandItem(), InteractionHand.OFF_HAND);
        if (held.isEmpty() && io.github.soundgoodizerfan.feedback.combat.skill.Skills.unlocked(who, "gun_fu_return_fire"))
            held = returning(who.getMainHandItem(), InteractionHand.MAIN_HAND).or(() -> returning(who.getOffhandItem(), InteractionHand.OFF_HAND));
        return (held.isPresent() ? held : bare(who))
                .map(s -> s.worn(who))
                .map(st -> io.github.soundgoodizerfan.feedback.combat.skill.Skills.tune(who, st));
    }

    /** Any shield in the hands of one who has learnt Return fire: it turns projectiles on the parry key, and no blow. */
    private static Optional<ParryStats> returning(ItemStack stack, InteractionHand hand) {
        var figures = ModularStacks.figures(stack);
        if (figures == null || !io.github.soundgoodizerfan.feedback.combat.skill.Features.shield(stack))
            return Optional.empty();
        float mass = figures.get(Fig.MASS);
        ParryTuning.Profile profile = ParryTuning.profile(mass, figures.get(Fig.REACH), figures.get(Fig.BALANCE));
        return Optional.of(new ParryStats(profile.window(), profile.recovery(), ParryTuning.CONE_SHIELD_DEG, mass, hand, stack, true,
                ParryTuning.REDIRECT_SPEED, 0f));
    }

    /** Whether a build of {@code design} parries with a blow (a blade, mace or spear): the families that read {@link ParryTuning#profile}. */
    public static boolean melee(io.github.soundgoodizerfan.feedback.modular.type.ModularDesign design, ModularType type) {
        ModularType.Family family = io.github.soundgoodizerfan.feedback.modular.type.ModularFaces.shape(design, type);
        return family == ModularType.Family.BLADE || family == ModularType.Family.HAMMER || family == ModularType.Family.STAFF;
    }

    /** A bare hand in a plated glove turns a melee blow aside and nothing else: no projectile, no bullet. */
    public boolean bare() {
        return stack.getItem() instanceof io.github.soundgoodizerfan.feedback.modular.item.ModularGlove;
    }

    private static Optional<ParryStats> bare(LivingEntity who) {
        ItemStack main = who instanceof net.minecraft.world.entity.player.Player p
                ? io.github.soundgoodizerfan.feedback.combat.hit.Stances.mainHand(p) : who.getMainHandItem();
        if (!main.isEmpty())
            return Optional.empty();
        ItemStack glove = CombatGear.platedGlove(who);
        var figures = ModularStacks.figures(glove);
        if (glove.isEmpty() || figures == null)
            return Optional.empty();
        float mass = figures.get(Fig.MASS);
        float heaviness = ParryTuning.heaviness(mass, 0f);
        return Optional.of(new ParryStats(ParryTuning.window(heaviness), ParryTuning.recovery(heaviness),
                ParryTuning.coneHalfDegrees(0.5f), mass, InteractionHand.MAIN_HAND, glove, false, 0f, 0f));
    }

    /**
     * What the wearer's gear adds ({@link CombatGear}, already capped): whole ticks on the window,
     * and the bracer's share of the blow, which raises the mass the weapon's joint is rated against.
     * Recovery and cone are untouched, so gear widens the window and never makes a parry free.
     */
    private ParryStats worn(LivingEntity who) {
        CombatGear.Figures gear = CombatGear.of(who);
        float strain = who instanceof net.minecraft.world.entity.player.Player p
                ? io.github.soundgoodizerfan.feedback.combat.hit.Wielding.strain(p, stack) : 0f;
        return new ParryStats(Math.max(1, Math.round(window / (1f + io.github.soundgoodizerfan.feedback.combat.hit.Wielding.STRAIN_WINDOW * strain))) + gear.windowTicks(),
                Math.round(recovery * (1f + io.github.soundgoodizerfan.feedback.combat.hit.Wielding.STRAIN_RECOVERY * strain)),
                coneHalfDeg, mass * (1f + gear.joint()), hand, stack,
                projectilesOnly, redirect, knock);
    }

    /**
     * A blade or hammer that is not broken parries; so does a shield whose trait says it does (data in
     * {@code modular_type/shield.json}): {@code parry} (the buckler: its {@code parry_ticks} replace the curve's
     * window, its {@code cone} the shield default, its {@code knock} throws the attacker back). A bow, a tool, a gun
     * and a shield without it do not, until Return fire teaches it projectiles.
     */
    public static Optional<ParryStats> of(ItemStack stack, InteractionHand hand) {
        var design = ModularStacks.design(stack);
        var figures = ModularStacks.figures(stack);
        if (design == null || figures == null || ModularStacks.broken(stack))
            return Optional.empty();
        ModularType type = ModularTypes.known(design.type());
        if (type == null)
            return Optional.empty();
        ModularType.Family family = io.github.soundgoodizerfan.feedback.modular.type.ModularFaces.shape(design, type);
        if (family != ModularType.Family.BLADE && family != ModularType.Family.HAMMER
                && family != ModularType.Family.SHIELD && family != ModularType.Family.STAFF)
            return Optional.empty();
        ModularTraits.Active trait = family == ModularType.Family.SHIELD
                ? ModularTraits.actives(stack).stream().filter(a -> a.id().equals("parry")).findFirst().orElse(null) : null;
        boolean parries = trait != null;
        if (family == ModularType.Family.SHIELD && !parries)
            return Optional.empty();
        float mass = figures.get(Fig.MASS);
        ParryTuning.Profile profile = family == ModularType.Family.STAFF
                ? ParryTuning.profile(mass, staffReach(design, type), ParryTuning.STAFF_BALANCE)
                : ParryTuning.profile(mass, figures.get(Fig.REACH), figures.get(Fig.BALANCE));
        float cone = family == ModularType.Family.SHIELD ? ParryTuning.CONE_SHIELD_DEG : profile.coneHalfDeg();
        int window = profile.window();
        float redirect = ParryTuning.REDIRECT_SPEED, knock = 0;
        if (parries) {
            window = Math.round(trait.params().get("parry_ticks", window));
            cone = trait.params().get("cone", cone * 2) / 2;
            knock = trait.params().get("knock", 0f);
        }
        return Optional.of(new ParryStats(window, profile.recovery(), cone, mass, hand, stack, false, redirect, knock));
    }

    /** A staff bakes no reach figure: its rod's length past the nominal one, in metres, is what makes it slow to bring round. */
    private static float staffReach(io.github.soundgoodizerfan.feedback.modular.type.ModularDesign design, ModularType type) {
        for (var role : type.roles().entrySet()) {
            var part = design.part(role.getKey());
            if (part != null && role.getValue().name().equals("rod"))
                return Math.max(0f, (role.getValue().axis(part, "length") - ParryTuning.STAFF_NOMINAL_CM) / 100f);
        }
        return 0f;
    }
}
