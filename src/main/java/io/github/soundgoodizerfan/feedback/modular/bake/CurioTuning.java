// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.bake;

/**
 * Every figure of the modular curios ({@code modular/schema/GearCurio}). The shared quality curve and the parry, roll
 * and mass numbers are {@code combat/gear/GearTuning}'s. All placeholder until played.
 */
public final class CurioTuning {

    /** Belt: how far each axis moves its figure either side of the default (a narrow band rolls further, a wide one recovers sooner). */
    public static final float BELT_WIDTH_SWING = 0.25f, BELT_TAIL_SHAVE = 0.35f;
    /** Belt: share of sneaking speed the longest tail costs. */
    public static final float BELT_TAIL_SNEAK = 0.2f;

    /** Bracer: how far length moves the joint share and armour; swing speed the longest costs; the recovery ticks the widest flare adds. */
    public static final float BRACER_LENGTH_SWING = 0.3f, BRACER_LONG_DRAG = 0.05f, BRACER_FLARE_JOINT = 0.25f, BRACER_FLARE_SNAG = 1.5f;
    /** Bracer: share of a glove plate's armour a full-length vambrace gives with a perfectly hard shell. */
    public static final float BRACER_ARMOUR_SHARE = 0.5f;

    /** Back plate: the cells of stock the carried mass is counted at, for a slab of the default size. */
    public static final float BACKPLATE_REF_PLATES = 3f;

    /** Cloak: heat and cold share a perfectly insulating cape of the default cut keeps off; the lining's share on top; the most. */
    public static final float CLOAK_HEAT = 0.25f, CLOAK_LINING = 0.15f, CLOAK_HEAT_MAX = 0.4f;
    /** Cloak: share of fall damage the widest, longest cloak takes off, and the share of walking speed its length and mass may cost. */
    public static final float CLOAK_FALL = 0.2f, CLOAK_LONG_SLOW = 0.04f, CLOAK_SLOW_PER_MU = 0.01f, CLOAK_SLOW_MAX = 0.1f;
    /** Cloak hood addon: heat and cold share a perfectly insulating hood keeps off, on top of the cloak's. */
    public static final float CLOAK_HOOD = 0.04f;
    /** Cowl: heat and cold share a perfectly insulating hood of the default depth keeps off; the lining's share on top; the most. */
    public static final float COWL_HEAT = 0.1f, COWL_LINING = 0.06f, COWL_HEAT_MAX = 0.18f;
    /** Overgarment: heat and cold share a perfectly insulating tabard of the default length keeps off; the lining's share; the most; the walking speed its length may cost. */
    public static final float OVERGARMENT_HEAT = 0.1f, OVERGARMENT_LINING = 0.08f, OVERGARMENT_HEAT_MAX = 0.2f, OVERGARMENT_LONG_SLOW = 0.015f;

    /** Scarf: heat and cold share a perfect insulator of the default length keeps off; fume share the closest weave cuts; breath it costs. */
    public static final float SCARF_HEAT = 0.12f, SCARF_FUME = 0.3f, SCARF_DRAG = 0.04f;
    /** Scarf: the weave below which it costs no breath. */
    public static final float SCARF_FREE_WEAVE = 3f;

    /** Back plate: share of swimming speed the widest span costs. Cloak: share of walking speed a wet, long, absorbent cloak costs at most. Mask: share of splash a full-coverage shell turns away. Quiver: chance per tick the smallest case saves a draw tick. [OPEN] until played */
    public static final float BACKPLATE_WATER_DRAG = 0.25f, CLOAK_WET = 0.08f, MASK_SPLASH = 0.8f, QUIVER_DRAW = 0.5f;
    /** Pendant locket: share of area reach the longest chain adds, and the chain share (0 to 1) at or below which a pendant is a choker. */
    public static final float LOCKET_REACH = 0.5f, CHOKER_SHARE = 0.1f;

    /** Cloak: ticks between the wear and the extra burning a flammable cloak gives a wearer on fire, and the burning added. */
    public static final int CLOAK_FLAME_PERIOD = 20, CLOAK_FLAME_EXTRA = 10;

    /** Mask: heat share a full-coverage shell of a perfect insulator stops, and the breath it costs. */
    public static final float MASK_HEAT = 0.12f, MASK_DRAG = 0.03f;

    /** Spectacles: zoom added by the strongest lens of a high refractive index; the index that counts as full; glare cut of the darkest tint. */
    public static final float SPECTACLE_ZOOM = 0.8f, SPECTACLE_FULL_INDEX = 1.9f, SPECTACLE_GLARE = 0.8f;

    /** Spectacles: blocks of block interaction range per point of magnification over 1, while worn whole. */
    public static final float SPECTACLE_REACH = 2.5f;

    /** The curio types whose attunements act passively while worn, at half a level (they carry the armour rows of a face piece or lining). */
    public static final java.util.Set<String> PASSIVE_JEWELS = java.util.Set.of("pendant", "circlet", "mask");

    /** The most worn curios together may keep off heat and cold, shave off a fall, or cut of a fume. */
    public static final float MAX_HEAT_KEPT = 0.5f, MAX_FALL_SOFTEN = 0.25f, MAX_FUME_CUT = 0.3f;
    /** A roll's recovery may be lengthened this much by snagging gear, no more. */
    public static final float MAX_RECOVERY_ADDED = 3f;

    private CurioTuning() {
    }
}
