// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.bake;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.core.hazard.HazardTuning;
import java.util.EnumMap;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.hazard.HotContact;
import io.github.soundgoodizerfan.feedback.core.hazard.Protection;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.Material.Perk;
import io.github.soundgoodizerfan.feedback.process.MaterialIngredient;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementField;
import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementKinds;
import io.github.soundgoodizerfan.feedback.modular.attunement.GearKinds;
import io.github.soundgoodizerfan.feedback.modular.attunement.Twist;
import io.github.soundgoodizerfan.feedback.modular.attunement.Attunements;
import io.github.soundgoodizerfan.feedback.modular.combat.StrikeSource;
import io.github.soundgoodizerfan.feedback.modular.combat.ThrownWeapon;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ExperienceOrb;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * What the stuff a weapon is made of does to a blow (spec 2.4): the {@code perks} of its parts'
 * material files, the qualitative counterpart to the stats. Nothing here names a material; a part
 * gives a perk because its file says so, and the level is the highest any part gives (two silver
 * parts are not two levels).
 *
 * <p>Fire aspect is the one with a cost. A part of a material that burns is a flame in the hand,
 * so the wielder is burned as a piece at the material's flame temperature would burn them
 * ({@link HotContact}), unless gloves or tongs rate for that heat ({@link Protection}) -- the
 * hazard pipeline every other hot thing already uses, a consequence and never a lock. The other
 * reading, keeping the weapon at a heat, was not taken: a workpiece's heat is stamped once and
 * cools linearly ({@code ItemHeat}), whereas a blaze rod is a fire that does not go out, and a
 * source fixed at its flame temperature is {@code HeatSource}'s idea, not a workpiece's.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class MaterialPerks {

    private MaterialPerks() {
    }

    /** The perks {@code stack}'s parts give, each at the highest level any part gives it. */
    public static Map<Perk, Integer> of(ItemStack stack) {
        Map<Perk, Integer> out = new EnumMap<>(Perk.class);
        GearBuild design = ModularStacks.build(stack);
        if (design != null) {
            GearData data = GearData.known();
            for (GearBuild.Fill part : design.fills()) {
                if (!part.held().isEmpty())
                    continue;
                Material m = MaterialTable.get().materials().get(GearBake.main(part, data));
                if (m != null)
                    m.get(MaterialFacets.PERKS).forEach((perk, level) -> out.merge(perk, level, Math::max));
            }
        }
        return out;
    }

    /**
     * An attuned effect resolved for the role its part sits in: what it does there, its acting level, the part's material, the twists that say
     * when it acts, how it acts there, and what the opposite word does there (empty for nothing).
     */
    public record Attunement(String kind, int level, Material material, java.util.Set<Twist> twists, Twist.Reach reach, String opposite) {
        public Attunement(String kind, int level, Material material) {
            this(kind, level, material, java.util.Set.of(), Twist.Reach.NONE, "");
        }

        /** The same at another level, as the opposite word when {@code lost}. */
        public Attunement at(int level, boolean lost) {
            return new Attunement(lost ? opposite : kind, level, material, twists, reach, lost ? kind : opposite);
        }

        /** Hedged: nothing resists it. */
        public boolean sure() {
            return twists.contains(Twist.HEDGE);
        }
    }

    /**
     * The attunements acting on {@code stack}'s parts whatever its holder does: twisted words are left out, since a twist is met by
     * someone. A reader that knows who holds the thing asks {@link #attunements(ItemStack, LivingEntity)}.
     */
    public static java.util.List<Attunement> attunements(ItemStack stack) {
        return untwisted(written(stack));
    }

    /** The attunements acting on {@code stack}'s parts for {@code holder} at this moment: a twisted word at the level its twist gives it now, or not at all. */
    public static java.util.List<Attunement> attunements(ItemStack stack, LivingEntity holder) {
        return resolved(written(stack), holder);
    }

    private static java.util.List<Attunement> untwisted(java.util.List<Attunement> all) {
        return all.stream().allMatch(a -> a.twists().isEmpty()) ? all : all.stream().filter(a -> a.twists().isEmpty()).toList();
    }

    /** Every attunement on {@code stack}'s parts at its written level, whatever its twists: for what a word makes the part (a store's size), not when it acts. */
    public static java.util.List<Attunement> all(ItemStack stack) {
        return written(stack);
    }

    /** The twisted words alone, unresolved. */
    public static java.util.List<Attunement> twisted(ItemStack stack) {
        return twisted(written(stack));
    }

    public static java.util.List<Attunement> twisted(GearBuild design) {
        return twisted(written(design));
    }

    private static java.util.List<Attunement> twisted(java.util.List<Attunement> all) {
        return all.stream().allMatch(a -> a.twists().isEmpty()) ? java.util.List.of() : all.stream().filter(a -> !a.twists().isEmpty()).toList();
    }

    private static java.util.List<Attunement> resolved(java.util.List<Attunement> all, LivingEntity holder) {
        if (all.stream().allMatch(a -> a.twists().isEmpty()))
            return all;
        return all.stream().map(a -> a.twists().isEmpty() ? a : Twist.resolve(a, holder)).filter(java.util.Objects::nonNull).toList();
    }

    /**
     * The attunements on a tool's parts, twisted ones included, written there or leaked in ({@link AttunementField}), each resolved through the
     * effect's entry for <em>that part's role</em> (its mirror entry when the level is negative) -- never by what the
     * whole tool is called. A role the effect has no entry for does nothing. The level is the acting magnitude; the side is already in the kind.
     */
    private static java.util.List<Attunement> written(ItemStack stack) {
        // A saw or plasma head is a single stamped part with attunements of its own, in the role of a working face.
        if (stack.getItem() instanceof io.github.soundgoodizerfan.feedback.machine.cutter.CutterHeadItem) {
            java.util.List<Attunement> out = new java.util.ArrayList<>();
            GearBuild.Fill made = stack.get(io.github.soundgoodizerfan.feedback.registry.FModular.FILL.get());
            var materials = MaterialIngredient.materialsNow();
            Material m = made == null ? null : materials.get(GearBake.main(made, GearData.known()));
            if (m != null)
                add(out, AttunementField.single(made.attuned(), m, materials),
                        io.github.soundgoodizerfan.feedback.machine.cutter.CutterHeadItem.ROLE, "working_face", m);
            return out;
        }
        // A blueprint's design is a drawing: it has no made parts to attune.
        if (stack.getItem() instanceof io.github.soundgoodizerfan.feedback.modular.blueprint.ModularBlueprintItem)
            return java.util.List.of();
        java.util.List<Attunement> all = io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicVirtual.addTo(stack, written(ModularStacks.build(stack)));
        if (!(stack.getItem() instanceof io.github.soundgoodizerfan.feedback.modular.item.ModularCurio))
            return all;
        GearBuild design = ModularStacks.build(stack);
        if (design == null || !CurioTuning.PASSIVE_JEWELS.contains(design.type().getPath()))
            return all;
        // Jewellery is no second armour set: a pendant, circlet or mask acts at half a level, rounded up so a single level still does something.
        return all.stream().map(a -> a.at((a.level() + 1) / 2, false)).toList();
    }

    /** The same for a bare design: a placed machine keeps the design it was built from, not the stack. Its twisted words are settled by {@link io.github.soundgoodizerfan.feedback.modular.attunement.MachineAura}. */
    public static java.util.List<Attunement> attunements(GearBuild design) {
        return untwisted(written(design));
    }

    private static java.util.List<Attunement> written(GearBuild design) {
        if (design == null)
            return new java.util.ArrayList<>();
        // Pure in the design and the data, material and attunement tables: one immutable answer per design instance until any reloads
        // ({@link AttunementField#clear} runs on the material and effect reloads and calls {@link #forgetAttunements}).
        return ATTUNEMENTS.get(design, GearData.generation() * 31L + io.github.soundgoodizerfan.feedback.process.MaterialTable.generation(),
                GearData.known(), MaterialIngredient.materialsNow(), d -> java.util.List.copyOf(resolveAttunements(d)));
    }

    private static final io.github.soundgoodizerfan.feedback.modular.schema.BuildMemo<java.util.List<Attunement>> ATTUNEMENTS =
            new io.github.soundgoodizerfan.feedback.modular.schema.BuildMemo<>("Attunements");

    /** Drops the memo of {@link #attunements(GearBuild)}: the effects or materials it read have been reloaded or synced. */
    public static void forgetAttunements() {
        ATTUNEMENTS.clear();
    }

    private static java.util.List<Attunement> resolveAttunements(GearBuild design) {
        java.util.List<Attunement> out = new java.util.ArrayList<>();
        GearData data = GearData.known();
        GearType type = design == null ? null : data.types().get(design.type());
        if (type == null)
            return out;
        AttunementField.Field field = AttunementField.of(design);
        int i = -1;
        for (Map.Entry<String, java.util.List<GearBuild.Fill>> e : design.sockets().entrySet())
            for (GearBuild.Fill part : e.getValue()) {
                i++;
                // A suit module fitted in an armour piece acts as a part of that piece: its parts read like worn armour parts.
                if (!part.held().isEmpty()) {
                    GearBuild held = ModularStacks.build(part.held());
                    GearType heldType = held == null ? null : data.types().get(held.type());
                    if (heldType != null && heldType.behaviour().equals("held_module"))
                        out.addAll(written(held));
                    continue;
                }
                GearPart gp = data.parts().get(part.part());
                Material m = MaterialIngredient.materialsNow().get(GearBake.main(part, data));
                if (gp != null && m != null)
                    add(out, field.part(i), type.roleOf(e.getKey(), gp), Attunements.classOf(gp), m);
            }
        return out;
    }

    private static void add(java.util.List<Attunement> out, AttunementField.Resolved part, String role, String cls, Material m) {
        part.acting().forEach((effect, level) -> {
            Attunements.Behaviour b = effect.on(role, cls, level < 0);
            if (b != null && !b.kind().isEmpty())
                out.add(attunement(effect, b, level, role, cls, m, part.twists().getOrDefault(effect, java.util.Set.of())));
        });
    }

    /** The word as it sits on the part, with the twists that mean something there. */
    private static Attunement attunement(Attunements.Effect effect, Attunements.Behaviour b, int level, String role, String cls, Material m, java.util.Set<Twist> on) {
        Attunements.Behaviour other = on.isEmpty() ? null : effect.on(role, cls, level >= 0);
        return new Attunement(b.kind(), Math.abs(level), m,
                on.isEmpty() ? on : on.stream().filter(t -> effect.takes(t, role, cls, level < 0)).collect(java.util.stream.Collectors.toUnmodifiableSet()),
                b.reach(), other == null ? "" : other.kind());
    }

    /** The hottest flame among the parts of {@code stack} that give fire aspect, or null, as it burns {@code holder} now. */
    private static Tu flame(ItemStack stack, Player holder) {
        // A blueprint (or any non-modular stack) carries a design as a drawing, not as parts: its ignitium is paper, not a flame.
        GearBuild design = stack.getItem() instanceof io.github.soundgoodizerfan.feedback.modular.type.Modular ? ModularStacks.build(stack) : null;
        Tu hottest = null;
        if (design != null)
            for (GearBuild.Fill part : design.fills()) {
                if (!part.held().isEmpty())
                    continue;
                Material m = MaterialTable.get().materials().get(GearBake.main(part, GearData.known()));
                if (m == null || !m.get(MaterialFacets.PERKS).containsKey(Perk.FIRE_ASPECT))
                    continue;
                Tu t = m.get(MaterialFacets.COMBUSTION).flatMap(Material.Combustion::flameTemperature).orElse(null);
                if (t != null && (hottest == null || t.value() > hottest.value()))
                    hottest = t;
            }
        for (Attunement attunement : attunements(stack, holder)) {
            Tu t = AttunementKinds.flame(attunement);
            if (t != null && (hottest == null || t.value() > hottest.value()))
                hottest = t;
        }
        return hottest;
    }

    public static void onHurt(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker.level().isClientSide || AttunementKinds.landing())
            return;
        // A thrown weapon carries its attunements too; its perks are applied by the projectile itself.
        if (event.getSource().getDirectEntity() instanceof ThrownWeapon thrown) {
            for (Attunement attunement : attunements(thrown.getWeaponItem(), attacker))
                AttunementKinds.strike(event, attunement);
            return;
        }
        // An arrow carries what the string that threw it says; a word on what the archer holds acts on the archer, not on the arrow.
        if (event.getSource().getDirectEntity() instanceof net.minecraft.world.entity.projectile.AbstractArrow arrow && arrow.getWeaponItem() != null
                && (arrow.getWeaponItem().getItem() instanceof io.github.soundgoodizerfan.feedback.modular.item.ModularBow
                || arrow.getWeaponItem().getItem() instanceof io.github.soundgoodizerfan.feedback.modular.item.ModularCrossbow)) {
            for (Attunement attunement : attunements(arrow.getWeaponItem(), attacker))
                if (!Attunements.onHolder(attunement.kind()))
                    AttunementKinds.strike(event, attunement);
            return;
        }
        if (event.getSource().getDirectEntity() != attacker)
            return;
        ItemStack weapon = StrikeSource.weapon(attacker, event.getSource());
        if (weapon.isEmpty() && attacker instanceof Player puncher) {
            punch(event, puncher);
            return;
        }
        for (Attunement attunement : attunements(weapon, attacker))
            AttunementKinds.strike(event, attunement);
        Map<Perk, Integer> perks = of(weapon);
        if (perks.isEmpty())
            return;
        LivingEntity target = event.getEntity();
        float bonus = bonus(perks, target);
        if (bonus > 0f)
            event.setAmount(event.getAmount() + bonus);
        affect(perks, target, attacker);
    }

    /**
     * A bare-handed blow from a wearer of a plated glove: the metacarpal plate acts as a blade's edge, so what is written on
     * the plate and what its material does to a blow ({@code perks}) land with the fist, at the share the plate's variant carries
     * (a gauntlet all of it, knuckles and claws half, rounded up so a single level still does something). The body and lining never strike.
     */
    private static void punch(LivingIncomingDamageEvent event, Player puncher) {
        ItemStack glove = io.github.soundgoodizerfan.feedback.combat.gear.CombatGear.platedGlove(puncher);
        GearBuild design = glove.isEmpty() ? null : ModularStacks.build(glove);
        GearData data = GearData.known();
        GearType type = design == null ? null : data.types().get(design.type());
        ModularFigures figures = glove.isEmpty() ? null : ModularStacks.figures(glove);
        if (type == null || figures == null || figures.get(ModularFigures.Fig.ATTUNE) <= 0f)
            return;
        float share = figures.get(ModularFigures.Fig.ATTUNE);
        AttunementField.Field field = AttunementField.of(design);
        int i = -1;
        for (GearBuild.Fill part : design.fills()) {
            i++;
            String socket = null;
            for (Map.Entry<String, java.util.List<GearBuild.Fill>> e : design.sockets().entrySet())
                if (e.getValue().contains(part))
                    socket = e.getKey();
            GearPart gp = data.parts().get(part.part());
            Material m = part.held().isEmpty() ? MaterialIngredient.materialsNow().get(GearBake.main(part, data)) : null;
            if (gp == null || m == null || !io.github.soundgoodizerfan.feedback.modular.item.ModularGlove.PLATE.equals(socket))
                continue;
            java.util.List<Attunement> written = new java.util.ArrayList<>();
            add(written, field.part(i), socket, Attunements.classOf(gp), m);
            for (Attunement a : resolved(written, puncher))
                AttunementKinds.strike(event, a.at((int) Math.ceil(a.level() * share), false));
            Map<Perk, Integer> perks = new EnumMap<>(Perk.class);
            m.get(MaterialFacets.PERKS).forEach((perk, level) -> perks.put(perk, (int) Math.ceil(level * share)));
            if (perks.isEmpty())
                continue;
            float bonus = bonus(perks, event.getEntity());
            if (bonus > 0f)
                event.setAmount(event.getAmount() + bonus);
            affect(perks, event.getEntity(), puncher);
        }
    }

    /** A worn plate acts on whoever touches it with a blow: an archer or a gunner is out of its reach. */
    public static void onWornHit(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || event.getEntity().level().isClientSide
                || event.getSource().getDirectEntity() != attacker || AttunementKinds.landing() || io.github.soundgoodizerfan.feedback.combat.DamageResolver.bullet())
            return;
        for (ItemStack worn : GearKinds.worn(event.getEntity())) {
            for (Attunement attunement : attunements(worn, event.getEntity()))
                AttunementKinds.struck(attacker, event.getEntity(), attunement);
            // A worn plate answers a blow with the perks that only need a target: it burns, chills, clings, poisons whoever struck.
            Map<Perk, Integer> answer = new EnumMap<>(Perk.class);
            of(worn).forEach((perk, level) -> {
                if (HIT_BACK.contains(perk))
                    answer.put(perk, level);
            });
            if (!answer.isEmpty())
                affect(answer, attacker, event.getEntity());
        }
    }

    /** The existing blow perks a worn plate gives back to whoever strikes its wearer. */
    private static final java.util.Set<Perk> HIT_BACK = java.util.EnumSet.of(Perk.FIRE_ASPECT, Perk.CHILL, Perk.CLING, Perk.TOXIC);

    /** Extra damage a blow with {@code perks} deals {@code target}. */
    public static float bonus(Map<Perk, Integer> perks, LivingEntity target) {
        float bonus = 0f;
        if (perks.containsKey(Perk.SMITE) && target.getType().is(EntityTypeTags.UNDEAD))
            bonus += perks.get(Perk.SMITE) * ModularTuning.PERK_DAMAGE_PER_LEVEL;
        if (perks.containsKey(Perk.IMPALING) && target.getType().is(EntityTypeTags.SENSITIVE_TO_IMPALING))
            bonus += perks.get(Perk.IMPALING) * ModularTuning.PERK_DAMAGE_PER_LEVEL;
        return bonus;
    }

    /** What a blow that landed does to {@code target} besides damage; shared by the swung and the thrown. */
    public static void affect(Map<Perk, Integer> perks, LivingEntity target) {
        affect(perks, target, null);
    }

    /** As {@link #affect(Map, LivingEntity)}, with the one who struck (a ringing blow calls mobs on them); null for an unattributed blow. */
    public static void affect(Map<Perk, Integer> perks, LivingEntity target, LivingEntity striker) {
        if (perks.containsKey(Perk.FIRE_ASPECT))
            target.igniteForSeconds(perks.get(Perk.FIRE_ASPECT) * ModularTuning.PERK_IGNITE_SECONDS_PER_LEVEL);
        if (perks.containsKey(Perk.ECHO)) {
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, ModularTuning.PERK_ECHO_GLOW_TICKS));
            target.gameEvent(ModularTuning.PERK_ECHO_EVENT);
        }
        if (perks.containsKey(Perk.CHILL) && target.canFreeze())
            target.setTicksFrozen(Math.max(target.getTicksFrozen(),
                    perks.get(Perk.CHILL) * ModularTuning.PERK_CHILL_TICKS_PER_LEVEL));
        if (perks.containsKey(Perk.TOXIC))
            target.addEffect(new MobEffectInstance(MobEffects.POISON,
                    perks.get(Perk.TOXIC) * ModularTuning.PERK_TOXIC_TICKS_PER_LEVEL));
        if (perks.containsKey(Perk.RADIANT)) {
            target.addEffect(new MobEffectInstance(MobEffects.WITHER,
                    perks.get(Perk.RADIANT) * ModularTuning.RADIANT_WITHER_TICKS_PER_LEVEL));
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, ModularTuning.RADIANT_GLOW_TICKS));
        }
        if (perks.containsKey(Perk.BOUNCE)) {
            target.push(0, perks.get(Perk.BOUNCE) * ModularTuning.PERK_BOUNCE_PER_LEVEL, 0);
            target.hurtMarked = true;
        }
        if (perks.containsKey(Perk.CLING))
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    perks.get(Perk.CLING) * ModularTuning.PERK_CLING_TICKS_PER_LEVEL));
        if (perks.containsKey(Perk.RING))
            ring(perks.get(Perk.RING), target, striker);
    }

    /** A ringing blow: the target is slowed by the sound, the sound is heard by sculk, and hostile mobs within earshot turn on the striker. */
    private static void ring(int level, LivingEntity target, LivingEntity striker) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, level * ModularTuning.PERK_RING_SLOW_TICKS_PER_LEVEL));
        target.gameEvent(ModularTuning.PERK_ECHO_EVENT);
        target.level().playSound(null, target.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.0f, 0.9f);
        if (striker == null)
            return;
        for (net.minecraft.world.entity.Mob mob : target.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class,
                target.getBoundingBox().inflate(ModularTuning.PERK_RING_CALL_BLOCKS),
                m -> m != target && m != striker && m instanceof net.minecraft.world.entity.monster.Enemy && m.getTarget() == null))
            mob.setTarget(striker);
    }

    /** The share of {@code m}'s mass a swing feels: whole unless a featherlight perk takes some off. */
    public static float heft(Material m) {
        Integer level = m.get(MaterialFacets.PERKS).get(Perk.FEATHERLIGHT);
        return level == null ? 1f : Math.max(ModularTuning.PERK_FEATHER_FLOOR,
                1f - level * ModularTuning.PERK_FEATHER_PER_LEVEL);
    }

    /** A melee kill: the siphon's extra experience, the blink's step into the victim's place. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker.level().isClientSide
                || event.getSource().getDirectEntity() != attacker)
            return;
        Map<Perk, Integer> perks = of(StrikeSource.weapon(attacker, event.getSource()));
        LivingEntity victim = event.getEntity();
        if (perks.containsKey(Perk.SIPHON) && attacker.level() instanceof ServerLevel server)
            ExperienceOrb.award(server, victim.position(), perks.get(Perk.SIPHON) * ModularTuning.PERK_SIPHON_XP_PER_LEVEL);
        if (perks.containsKey(Perk.BLINK) && attacker.distanceTo(victim) <= ModularTuning.PERK_BLINK_MAX_BLOCKS
                && attacker.randomTeleport(victim.getX(), victim.getY(), victim.getZ(), true))
            attacker.level().playSound(null, attacker.blockPosition(), SoundEvents.ENDERMAN_TELEPORT,
                    SoundSource.PLAYERS, 0.6f, 1.2f);
    }

    /** Whether {@code stack} burns {@code holder} with a hedged word, which no glove turns. */
    private static boolean sureFlame(ItemStack stack, Player holder) {
        return attunements(stack, holder).stream().anyMatch(a -> a.sure() && AttunementKinds.flame(a) != null);
    }

    /** A flame in the hand, checked as often as any other hot thing held. */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % HazardTuning.CONTACT_INTERVAL_TICKS != 0
                || player.isCreative() || player.isSpectator())
            return;
        float safe = Protection.handlesUpToTu(player);
        for (InteractionHand hand : InteractionHand.values()) {
            Tu flame = flame(player.getItemInHand(hand), player);
            if (flame != null && (flame.value() > safe || sureFlame(player.getItemInHand(hand), player)) && HotContact.burn(player, flame)
                    && player instanceof ServerPlayer sp)
                sp.displayClientMessage(Component.translatable("hazard.feedback.hot_hand"), true);
        }
        // A Heat lining burns its wearer the same way.
        Tu lining = null;
        boolean sure = false;
        for (ItemStack piece : GearKinds.worn(player)) {
            sure |= sureFlame(piece, player);
            for (Attunement attunement : attunements(piece, player)) {
                Tu t = AttunementKinds.flame(attunement);
                if (t != null && (lining == null || t.value() > lining.value()))
                    lining = t;
            }
        }
        if (lining != null && (lining.value() > safe || sure) && HotContact.burn(player, lining) && player instanceof ServerPlayer sp)
            sp.displayClientMessage(Component.translatable("hazard.feedback.hot_worn"), true);
    }
}
