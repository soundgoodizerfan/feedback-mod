// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.type;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * The names a build gets. Naming only; what a build does comes from its parts.
 *
 * @param combos       for a twin-headed type: the names of the pairs of heads that have one, keyed by the two
 *                     head kinds sorted and joined with {@code +} ({@code axe_head+pickaxe_head} is a mattock).
 *                     A pair with no name is called by its two heads.
 * @param designations real-world designations, in order, the first that matches naming the build
 *                     ({@link Designation}; a gun's on the tooltip's class line, any other type's in its name, {@link BuildNames}).
 */
public record Naming(Map<String, String> combos, List<Designation> designations) {
    public static final Naming NONE = new Naming(Map.of(), List.of());
    public static final Codec<Naming> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("combos", Map.of()).forGetter(Naming::combos),
            Designation.CODEC.listOf().optionalFieldOf("designations", List.of()).forGetter(Naming::designations)
    ).apply(instance, Naming::new));

    /**
     * A real-world name for a build that a rule reads off its variant, its traits and a few named facts
     * (spec 8.4): a revolver is a handgun with a cylinder, a sawn-off a short double shotgun. Nothing in play
     * depends on it. Every condition that is written must hold; a value may list alternatives with {@code |}.
     *
     * @param name   lang key tail ({@code gun.feedback.designation.<name>}).
     * @param is     facts that must equal one alternative: {@code variant}, {@code action}, {@code feed},
     *               {@code sight}, {@code barrel} (short, medium, long) and {@code calibre} (the barrel's class), {@code bore} (mm) and {@code length} (barrel, whole cm).
     * @param traits trait ids the build must have.
     * @param without trait ids it must not have.
     */
    public record Designation(String name, Map<String, String> is, List<String> traits, List<String> without,
                              int cut, Map<String, List<String>> roles, List<String> adds, List<String> lacks,
                              Optional<String> cuisine, List<String> args, int model) {
        public static final Codec<Designation> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("name").forGetter(Designation::name),
                Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("is", Map.of()).forGetter(Designation::is),
                Codec.STRING.listOf().optionalFieldOf("traits", List.of()).forGetter(Designation::traits),
                Codec.STRING.listOf().optionalFieldOf("without", List.of()).forGetter(Designation::without),
                // Food: the least cut; traits each named part carries (without applies to each part); traits some other part adds or none has;
                // the cuisine the parts vote for; the roles whose material names fill the name's %s slots; a sprite of its own (0 none).
                Codec.INT.optionalFieldOf("cut", 0).forGetter(Designation::cut),
                Codec.unboundedMap(Codec.STRING, Codec.STRING.listOf()).optionalFieldOf("roles", Map.of()).forGetter(Designation::roles),
                Codec.STRING.listOf().optionalFieldOf("adds", List.of()).forGetter(Designation::adds),
                Codec.STRING.listOf().optionalFieldOf("lacks", List.of()).forGetter(Designation::lacks),
                Codec.STRING.optionalFieldOf("cuisine").forGetter(Designation::cuisine),
                Codec.STRING.listOf().optionalFieldOf("args", List.of()).forGetter(Designation::args),
                Codec.INT.optionalFieldOf("model", 0).forGetter(Designation::model)
        ).apply(instance, Designation::new));

        /** Whether every {@code is} condition holds of the facts (a value may list alternatives with {@code |}). */
        public boolean isHolds(Map<String, String> facts) {
            for (Map.Entry<String, String> e : is.entrySet())
                if (!java.util.Arrays.asList(e.getValue().split("\\|")).contains(facts.getOrDefault(e.getKey(), "")))
                    return false;
            return true;
        }

        /** {@link #isHolds}, and the build or food carries every trait of {@code traits} and none of {@code without}. */
        public boolean holds(Map<String, String> facts, java.util.Collection<String> have) {
            return have.containsAll(traits) && without.stream().noneMatch(have::contains) && isHolds(facts);
        }
    }
}
