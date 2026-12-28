// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.bake;

import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement;
import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementField;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.weapon.spell.SchoolElements;

import net.minecraft.resources.ResourceLocation;

/**
 * What a modular spellbook or staff is worth to a caster, read off its parts. Names Iron's attributes by id only, so the Blueprint Table
 * ({@code client/bench/MagicUses}) and the item ({@code compat/irons/api}) read the same figures with or without Iron's on the classpath.
 * Shapes and addons state their trades as params in {@code modular_type/spellbook.json} and {@code staff.json}. Figures invented.
 */
public final class MagicGear {

    private MagicGear() {
    }

    /** Iron's schools and Feedback's own, as {@code <mod>:<school>}. */
    public static final List<String> SCHOOLS = List.of("irons_spellbooks:fire", "irons_spellbooks:ice", "irons_spellbooks:lightning",
            "irons_spellbooks:holy", "irons_spellbooks:ender", "irons_spellbooks:blood", "irons_spellbooks:evocation",
            "irons_spellbooks:nature", "irons_spellbooks:eldritch", "feedback:nuclear");

    public static final String MAX_MANA = "irons_spellbooks:max_mana", MANA_REGEN = "irons_spellbooks:mana_regen",
            COOLDOWN = "irons_spellbooks:cooldown_reduction", CAST_TIME = "irons_spellbooks:cast_time_reduction",
            MOVESPEED = "irons_spellbooks:casting_movespeed", SPELL_POWER = "irons_spellbooks:spell_power",
            RESIST = "irons_spellbooks:spell_resist", SUMMON = "irons_spellbooks:summon_damage";

    /** The attribute a school's power is: {@code <mod>:<school>_spell_power}. */
    public static String power(String school) {
        return school + "_spell_power";
    }

    /** A school gains this much power per point of its element's capacity above the floor. */
    private static final double SCHOOL_PER_POINT = 0.004;
    private static final int SCHOOL_FLOOR = 25;

    /** The mean capacity of a page material over every side of every element that gives the fewest slots, and the one that gives the most. */
    private static final float PAGE_MEAN_LOW = 10f, PAGE_MEAN_HIGH = 30f;
    public static final int SLOTS_LOW = 4, SLOTS_HIGH = 12;
    /** General spell power for each slot a book is bound below what its pages could hold. */
    private static final double SLOT_POWER = 0.03;

    private static final double MANA_BASE = 25, MANA_PER_POINT = 2, REGEN_PER_FLOW = 0.003;

    /** A spine inlay takes the general pool, gives its school this many times it and every other school this many times it. */
    private static final double FOCUS_GAIN = 1.2, FOCUS_OTHERS = -0.5;

    private static final double COOLDOWN_PER_FLOW = 0.005, COOLDOWN_MAX = 0.3, ROD_SCHOOL_SHARE = 0.5;
    private static final double DAMAGE_BASE = 2, DAMAGE_PER_MU = 0.35, DAMAGE_MAX = 8, SWING = -3.0;

    /** The sockets at a staff's two ends, top first: each takes a focus or a butt. */
    public static final List<String> STAFF_ENDS = List.of("focus", "butt");
    /** The word a focus answers to. */
    private static final String FOCUS_WORD = "staff_focus";
    /** What each of two foci gives of what it would give alone: the staff's casting is split between them. */
    private static final float FOCUS_PAIR_SHARE = 2f / 3;

    /** The rod length, cm, that neither gains nor loses; and what a cm past it is worth in school power, casting time and blocks of reach. */
    private static final double LENGTH_NOMINAL = 120, POWER_PER_CM = 0.0025, CAST_PER_CM = 0.002, REACH_PER_CM = 0.006;

    /**
     * @param shares attribute id to a share of its base ({@code ADD_MULTIPLIED_BASE}).
     * @param mana   most mana, as a flat figure.
     * @param damage a staff's blow, added attack damage; 0 for a book.
     * @param swing  a staff's attack speed modifier; 0 for a book.
     * @param reach  a staff's added melee reach, blocks; 0 for a book.
     * @param slots  a book's spell slots; 0 for a staff.
     * @param most   the most slots its pages hold; 0 for a staff.
     * @param focus  the school a spine inlay turned the general pool to, or null.
     */
    public record Stats(Map<String, Double> shares, double mana, double damage, double swing, double reach, int slots, int most,
                        @Nullable String focus) {
        public double share(String attribute) {
            return shares.getOrDefault(attribute, 0.0);
        }
    }

    private record Held(String socket, GearBuild.Fill part, GearBake.View view, Material material) {
        float param(String name, float fallback) {
            return view.param(name, view.part().params().getOrDefault(name, fallback));
        }

        float axis(String name) {
            return view.axis(name);
        }
    }

    @Nullable
    private static Held held(GearBuild build, GearData data, String socket, Map<ResourceLocation, Material> materials) {
        GearBuild.Fill part = build.fill(socket);
        GearBake.View v = part == null ? null : GearBake.View.of(part, data);
        ResourceLocation id = v == null ? null : GearBake.main(part, data);
        Material m = id == null ? null : materials.get(id);
        return m == null ? null : new Held(socket, part, v, m);
    }

    /** The most a material allows on the axis whose {@code max_by} is {@code figure}. */
    public static float axisMost(String figure, Material material, Map<ResourceLocation, Material> materials) {
        return figure.equals("page_slots") ? mostSlots(material, materials) : Float.MAX_VALUE;
    }

    /** The most spell slots pages of {@code material} hold: by how strongly it leans over the element pairs ({@link AttunementField#meanCapacity}). */
    public static int mostSlots(Material material, Map<ResourceLocation, Material> materials) {
        float t = (AttunementField.meanCapacity(material, materials) - PAGE_MEAN_LOW) / (PAGE_MEAN_HIGH - PAGE_MEAN_LOW);
        return Math.max(SLOTS_LOW, Math.min(SLOTS_HIGH, Math.round(SLOTS_LOW + t * (SLOTS_HIGH - SLOTS_LOW))));
    }

    /** The slots {@code design}'s pages are bound with; {@link #SLOTS_LOW} for a book without pages. */
    public static int slots(GearBuild design, GearData data, Map<ResourceLocation, Material> materials) {
        Held pages = held(design, data, "pages", materials);
        return pages == null ? SLOTS_LOW : Math.round(pages.axis("spell_slots"));
    }

    private static int capacity(Material material, String school, Map<ResourceLocation, Material> materials) {
        return SchoolElements.of(school).capacity(material, materials);
    }

    /** The school power {@code material} lends at {@code share} of full, by the capacity of each school's element. */
    private static void schools(Material material, double share, Map<String, Double> into, Map<ResourceLocation, Material> materials) {
        for (String school : SCHOOLS) {
            int over = capacity(material, school, materials) - SCHOOL_FLOOR;
            if (over > 0)
                add(into, power(school), over * SCHOOL_PER_POINT * share);
        }
    }

    /** Whether {@code material} leans far enough toward {@code school}'s side to lend it any power. */
    public static boolean lends(Material material, String school, Map<ResourceLocation, Material> materials) {
        return capacity(material, school, materials) > SCHOOL_FLOOR;
    }

    /** The school {@code material} conducts best: the one whose element side it holds most of, the first listed on a tie. */
    public static String bestSchool(Material material, Map<ResourceLocation, Material> materials) {
        String best = SCHOOLS.get(0);
        for (String school : SCHOOLS)
            if (capacity(material, school, materials) > capacity(material, best, materials))
                best = school;
        return best;
    }

    private static void add(Map<String, Double> into, String attribute, double amount) {
        if (amount != 0)
            into.merge(attribute, amount, Double::sum);
    }

    /** The params every written or shaped piece may state, each an Iron's share by the same name. */
    private static double trades(Held h, Map<String, Double> shares) {
        return trades(h, shares, 1);
    }

    /** As above, each at {@code part} of what the piece states. */
    private static double trades(Held h, Map<String, Double> shares, double part) {
        add(shares, MANA_REGEN, part * h.param("mana_regen", 0));
        add(shares, COOLDOWN, part * h.param("cooldown", 0));
        add(shares, CAST_TIME, part * h.param("cast_time", 0));
        add(shares, MOVESPEED, part * h.param("movespeed", 0));
        add(shares, RESIST, part * h.param("resist", 0));
        add(shares, SUMMON, part * h.param("summon", 0));
        return part * h.param("mana", 0);
    }

    /** Whether {@code fill} is a staff's focus (at either end), not a butt; false for none. */
    public static boolean isFocus(@Nullable GearBuild.Fill fill, GearData data) {
        GearPart part = fill == null ? null : data.parts().get(fill.part());
        return part != null && part.answers().contains(FOCUS_WORD);
    }

    /** Whether a staff has a focus at either end. */
    public static boolean focused(GearBuild staff, GearData data) {
        return STAFF_ENDS.stream().anyMatch(end -> isFocus(staff.fill(end), data));
    }

    /**
     * A spellbook: cover, pages and what is fitted to it.
     *
     * @param held the slots the written book really has (never cut below a filled one), or 0 for what the design binds.
     */
    public static Stats book(GearBuild design, GearData data, Map<ResourceLocation, Material> materials, int held) {
        Map<String, Double> shares = new LinkedHashMap<>();
        double mana = 0, pool = 0;
        int slots = held > 0 ? held : slots(design, data, materials), most = SLOTS_LOW;
        Held cover = held(design, data, "cover", materials);
        if (cover != null) {
            schools(cover.material(), 1, shares, materials);
            mana += MANA_BASE + MANA_PER_POINT * AttunementField.manaCapacity(cover.material(), materials);
            mana += trades(cover, shares);
        }
        Held pages = held(design, data, "pages", materials);
        if (pages != null) {
            most = mostSlots(pages.material(), materials);
            pool = Math.max(0, most - slots) * SLOT_POWER + pages.param("spell_power", 0);
            mana += trades(pages, shares);
        }
        Held clasp = held(design, data, "clasp", materials);
        if (clasp != null) {
            add(shares, MANA_REGEN, AttunementField.manaFlow(clasp.material(), materials) * REGEN_PER_FLOW);
            mana += trades(clasp, shares);
        }
        Held ribbons = held(design, data, "ribbons", materials);
        if (ribbons != null)
            mana += trades(ribbons, shares);
        String focus = null;
        Held inlay = held(design, data, "inlay", materials);
        if (inlay != null && pool > 0) {
            focus = bestSchool(inlay.material(), materials);
            for (String school : SCHOOLS)
                add(shares, power(school), pool * (school.equals(focus) ? FOCUS_GAIN : FOCUS_OTHERS));
        } else {
            add(shares, SPELL_POWER, pool);
        }
        return new Stats(shares, mana, 0, 0, 0, slots, most, focus);
    }

    /** A casting staff: rod, grip, and a focus or a butt at each end. Two butts both count whole; two foci share. {@code mass} is the whole staff's, which is its blow. */
    public static Stats staff(GearBuild design, GearData data, Map<ResourceLocation, Material> materials, double mass) {
        Map<String, Double> shares = new LinkedHashMap<>();
        double mana = 0, damage = Math.min(DAMAGE_MAX, DAMAGE_BASE + DAMAGE_PER_MU * mass), swing = SWING, reach = 0, length = LENGTH_NOMINAL;
        Held rod = held(design, data, "rod", materials);
        if (rod != null)
            length = rod.axis("length");
        double over = length - LENGTH_NOMINAL;
        Map<String, Double> lent = new LinkedHashMap<>();
        if (rod != null) {
            schools(rod.material(), ROD_SCHOOL_SHARE, lent, materials);
            add(shares, COOLDOWN, Math.min(COOLDOWN_MAX, AttunementField.manaFlow(rod.material(), materials) * COOLDOWN_PER_FLOW));
            add(shares, CAST_TIME, -over * CAST_PER_CM);
            reach = over * REACH_PER_CM;
        }
        double each = STAFF_ENDS.stream().allMatch(end -> isFocus(design.fill(end), data)) ? FOCUS_PAIR_SHARE : 1;
        for (String socket : STAFF_ENDS) {
            Held end = held(design, data, socket, materials);
            if (end == null)
                continue;
            boolean focus = isFocus(end.part(), data);
            double part = focus ? each : 1;
            if (focus) {
                // The core is what the school goes through; the frame only holds it.
                Material core = ModularBake.slotMaterial(end.socket(), end.part(), "core", materials);
                schools(core != null ? core : end.material(), part * end.param("school_scale", 1), lent, materials);
            }
            mana += trades(end, shares, part);
            damage += part * end.param("damage", 0);
            swing += part * end.param("swing", 0);
        }
        lent.forEach((school, amount) -> add(shares, school, amount * (1 + over * POWER_PER_CM)));
        return new Stats(shares, mana, damage, swing, reach, 0, 0, null);
    }
}
