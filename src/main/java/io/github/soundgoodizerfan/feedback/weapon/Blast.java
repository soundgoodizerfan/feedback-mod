// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon;

import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.process.Material;

/**
 * What a packed charge does when it goes up, from its blend and its casing: one rule for the placed
 * block ({@link DemolitionChargeBlockEntity}) and for the figures a charge is designed against
 * (the Blueprint Table, {@code ModularBake}), so the plan and the blast cannot drift.
 */
public final class Blast {

    private Blast() {
    }

    /** How much the casing holds the gas in until it lets go: 1 bare, more for a stronger metal, to a cap. */
    public static float confinement(Material casing) {
        return confinement(casing, 1f);
    }

    /** As {@link #confinement(Material)}, the casing's own bonus scaled by its shape ({@code confine}: a tight casing 1.4, a scored one 0.7). */
    public static float confinement(Material casing, float shape) {
        if (casing == null)
            return 1f;
        return 1f + shape * Math.min(FTuning.DEMO_CONFINE_MAX, casing.mechanical().yieldStrength().map(y -> y.value()).orElse(0f)
                * FTuning.DEMO_CONFINE_PER_ST);
    }

    /**
     * Whether a charge going up at {@code at} is a dud for being wet: powder under water (a fluid in the {@code minecraft:water} tag) will not
     * burn unless its casing keeps the water out. No casing, or a casing of a {@link Material.Trait#POROUS} material (paper, cob), lets it in.
     */
    public static boolean damp(net.minecraft.world.level.Level level, net.minecraft.world.phys.Vec3 at, @org.jetbrains.annotations.Nullable Material casing) {
        boolean sealed = casing != null && !casing.traits().contains(Material.Trait.POROUS);
        return !sealed && level.getFluidState(net.minecraft.core.BlockPos.containing(at)).is(net.minecraft.tags.FluidTags.WATER);
    }

    /** Explosion power: the square root of the burned potential, times the casing's confinement, capped. */
    public static float power(Cartridge.Blend blend, Material casing) {
        return Math.min(FTuning.DEMO_POWER_MAX,
                FTuning.DEMO_POWER_PER_SQRT * (float) Math.sqrt(blend.potential() * blend.burned()) * confinement(casing));
    }

    /** Whether what did not burn goes up as fire: a fuel-rich charge. */
    public static boolean fire(Cartridge.Blend blend) {
        return blend.burned() < FTuning.DEMO_FIRE_BELOW_BURNED;
    }

    /** The sockets of a charge's optional parts; the casing is the type's wearing socket. */
    public static final String FUSE_ROLE = "fuse", PRIMER_ROLE = "primer", PAYLOAD_ROLE = "payload";

    /** Whether {@code role} of a charge holds propellant filler (not the casing, fuse, primer or payload). */
    public static boolean isFiller(io.github.soundgoodizerfan.feedback.modular.schema.GearType type, String role) {
        return !role.equals(type.wearing()) && !role.equals(FUSE_ROLE) && !role.equals(PRIMER_ROLE) && !role.equals(PAYLOAD_ROLE);
    }

    /**
     * What a charge will do when it goes up: its power, whether it throws fire, the casing (null if bare), the fuse, the
     * damage its fragments do (casing hardness times the casing's {@code frag}, plus the payload's), and whether its
     * payload is luminous and blinds (a flash), and how hard the casing's attunement flings what it reaches ({@code shove}: positive
     * away from the blast, negative inward) and how many packets of a discharge the casing's charge throws through it ({@code arc}).
     */
    public record Packed(float power, boolean fire, Material casing, int fuseTicks, boolean impact, float fragDamage, boolean flash, float shove, int arc, boolean shaped) {
    }

    /** A charge item read as the placed block reads its contents. Empty for an item that is not a charge. */
    public static java.util.Optional<Packed> packed(net.minecraft.world.item.ItemStack made) {
        var design = io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.build(made);
        var type = design == null ? null : io.github.soundgoodizerfan.feedback.modular.schema.GearData.known().types().get(design.type());
        if (type == null)
            return java.util.Optional.empty();
        return read(design, type, io.github.soundgoodizerfan.feedback.process.ClientMaterials.known());
    }

    /**
     * Read a charge design: the one rule behind the placed block, the thrown charge and the Blueprint Table's figures.
     * Options are the casing's scoring axis (cut deeper: less confinement, more fragments), the fuse ({@code ticks}, {@code impact}) and
     * the primer ({@code burn_add}, {@code fire}); the payload is raw stock counted by item.
     */
    public static java.util.Optional<Packed> read(io.github.soundgoodizerfan.feedback.modular.schema.GearBuild design,
                                                  io.github.soundgoodizerfan.feedback.modular.schema.GearType type,
                                                  java.util.Map<net.minecraft.resources.ResourceLocation, Material> materials) {
        java.util.List<Piece> pieces = new java.util.ArrayList<>();
        var data = io.github.soundgoodizerfan.feedback.modular.schema.GearData.known();
        for (var socket : design.sockets().entrySet())
            for (var part : socket.getValue()) {
                var view = io.github.soundgoodizerfan.feedback.modular.schema.GearBake.View.of(part, data);
                var params = view == null ? java.util.Map.<String, Float>of() : view.variant().map(io.github.soundgoodizerfan.feedback.modular.schema.GearPart.Variant::params).orElse(java.util.Map.of());
                String name = socket.getKey();
                String job = name.equals(type.wearing()) ? CASING : name.equals(FUSE_ROLE) ? FUSE : name.equals(PRIMER_ROLE) ? PRIMER
                        : name.equals(PAYLOAD_ROLE) ? PAYLOAD : FILLER;
                pieces.add(new Piece(job, io.github.soundgoodizerfan.feedback.modular.schema.GearBake.main(part, data), part.count(), params, view == null ? 50f : view.axis("scoring"),
                        view == null ? GunTuning.DEMO_FUSE_TICKS : view.param("ticks", (float) GunTuning.DEMO_FUSE_TICKS)));
            }
        return read(pieces, io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks.attunements(design), materials);
    }

    /** What a charge's part does in it: the casing, the fuse, the primer, the payload, or filler. */
    public static final String CASING = "casing", FUSE = "fuse", PRIMER = "primer", PAYLOAD = "payload", FILLER = "filler";

    /**
     * One part of a charge as {@link #read(java.util.List, java.util.List, java.util.Map)} reads it.
     *
     * @param job     what it does ({@link #CASING} and the rest).
     * @param scoring the casing's scoring axis, percent.
     * @param ticks   the fuse's ticks.
     */
    public record Piece(String job, net.minecraft.resources.ResourceLocation material, int count, java.util.Map<String, Float> params, float scoring, float ticks) {
    }

    /** As {@link #read(io.github.soundgoodizerfan.feedback.modular.schema.GearBuild, io.github.soundgoodizerfan.feedback.modular.schema.GearType, java.util.Map)} for pieces and the attunements on them. */
    public static java.util.Optional<Packed> read(java.util.List<Piece> pieces, java.util.List<io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks.Attunement> attunements,
                                                  java.util.Map<net.minecraft.resources.ResourceLocation, Material> materials) {
        java.util.List<Cartridge.Charge> filler = new java.util.ArrayList<>();
        float shoved = 0f;
        int arcs = 0, holds = 0;
        for (var a : attunements)
            if (a.kind().equals("blast_arc"))
                arcs += a.level();
            else if (a.kind().equals("blast_dry"))
                arcs -= a.level();
            else if (a.kind().equals("blast_hold"))
                holds += a.level();
            else if (a.kind().equals("blast_vent"))
                holds -= a.level();
        for (var a : attunements)
            shoved += (a.kind().equals("blast_shove") ? 1 : a.kind().equals("blast_pull") ? -1 : 0) * a.level();
        float shove = shoved * GunTuning.BLAST_SHOVE_PER_LEVEL;
        Material casing = null;
        int ticks = GunTuning.DEMO_FUSE_TICKS;
        boolean impact = false, forceFire = false, flash = false, shapedCase = false;
        float confine = 1f, frag = 1f, burnAdd = 0f, payloadFrag = 0f;
        for (Piece part : pieces) {
            var v = part.params();
            Material m = materials.get(part.material());
            switch (part.job()) {
                case CASING -> {
                    casing = m;
                    float scored = part.scoring() / 100f;
                    confine = GunTuning.CASING_CONFINE_UNSCORED - GunTuning.CASING_CONFINE_LOSS * scored;
                    frag = GunTuning.CASING_FRAG_UNSCORED + GunTuning.CASING_FRAG_GAIN * scored;
                    shapedCase = v.getOrDefault("shaped", 0f) > 0f;
                }
                case FUSE -> {
                    ticks = Math.round(part.ticks());
                    impact = v.getOrDefault("impact", 0f) > 0f;
                }
                case PRIMER -> {
                    burnAdd = v.getOrDefault("burn_add", 0f);
                    forceFire = v.getOrDefault("fire", 0f) > 0f;
                }
                case PAYLOAD -> {
                    if (m != null) {
                        payloadFrag += m.hardness().value() * part.count() * GunTuning.GRENADE_PAYLOAD_FRAG;
                        flash |= m.traits().contains(Material.Trait.LUMINOUS);
                    }
                }
                default -> filler.add(new Cartridge.Charge(part.material(), part.count()));
            }
        }
        Material cased = casing;
        // A dry casing carries no charge and quenches the charge other casings carry: never below none.
        int arc = Math.max(0, arcs);
        float held = 1f + GunTuning.BLAST_HOLD_PER_LEVEL * holds;
        float c = confine, f = frag, add = burnAdd, pf = payloadFrag;
        boolean fireAlways = forceFire, flashed = flash, hit = impact, lined = shapedCase;
        int fuse = ticks;
        return Cartridge.Blend.of(materials, filler).map(b -> {
            Cartridge.Blend primed = new Cartridge.Blend(b.potential(), Math.min(1f, b.burned() + add), b.burnRate(), b.ignitionTu(), b.total());
            float damage = Math.min(GunTuning.GRENADE_FRAG_DAMAGE_MAX, (cased == null ? 0f
                    : cased.hardness().value() * GunTuning.GRENADE_FRAG_DAMAGE_PER_HARDNESS * f) + pf);
            float power = Math.min(FTuning.DEMO_POWER_MAX, FTuning.DEMO_POWER_PER_SQRT
                    * (float) Math.sqrt(primed.potential() * primed.burned()) * confinement(cased, c) * held);
            return new Packed(power, fireAlways || fire(primed), cased, fuse, hit, damage, flashed, shove, arc, lined);
        });
    }

    /**
     * What the shrapnel and the flash of a charge going up at {@code at} do: everything alive within reach is hurt by
     * the fragments (more the nearer) and a luminous payload blinds those who can see it.
     */
    public static void scatter(net.minecraft.server.level.ServerLevel level, net.minecraft.world.entity.Entity source,
                               @org.jetbrains.annotations.Nullable net.minecraft.world.entity.Entity owner,
                               net.minecraft.world.phys.Vec3 at, float power, Packed p) {
        if (p.fragDamage() <= 0f && !p.flash() && p.shove() == 0f && p.arc() == 0)
            return;
        float reach = Math.max(power * GunTuning.GRENADE_FRAG_REACH_PER_POWER, p.flash() ? GunTuning.GRENADE_FLASH_REACH : 0f);
        for (var body : level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                new net.minecraft.world.phys.AABB(at, at).inflate(reach))) {
            float near = 1f - (float) Math.sqrt(body.distanceToSqr(at)) / reach;
            if (near <= 0f)
                continue;
            if (p.fragDamage() > 0f)
                body.hurt(level.damageSources().explosion(source, owner), p.fragDamage() * near);
            if (p.shove() != 0f) {
                // Away from the blast (or toward it, mirrored), more the nearer, a little up so it lifts clear of the floor.
                var off = body.position().subtract(at);
                var dir = off.lengthSqr() < 1e-4 ? new net.minecraft.world.phys.Vec3(0, 1, 0) : off.normalize();
                body.setDeltaMovement(body.getDeltaMovement().add(dir.x * p.shove() * near, Math.abs(p.shove()) * 0.3f * near, dir.z * p.shove() * near));
                body.hurtMarked = true;
            }
            if (p.arc() > 0)
                io.github.soundgoodizerfan.feedback.core.hazard.Shock.apply(body, io.github.soundgoodizerfan.feedback.core.unit.VoltageBand.MV,
                        p.arc() * near * io.github.soundgoodizerfan.feedback.core.electric.ElectricRules.packetEu(io.github.soundgoodizerfan.feedback.core.unit.VoltageBand.MV));
            if (p.flash())
                body.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.BLINDNESS,
                        Math.round(GunTuning.GRENADE_FLASH_TICKS * near)));
        }
    }
}
