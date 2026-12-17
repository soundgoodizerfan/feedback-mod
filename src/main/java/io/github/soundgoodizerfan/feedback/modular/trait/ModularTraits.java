// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.combat.StrikeSource;
import io.github.soundgoodizerfan.feedback.modular.item.ModularArmor;
import io.github.soundgoodizerfan.feedback.modular.item.ModularCurio;
import io.github.soundgoodizerfan.feedback.modular.item.ModularGlove;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearAxis;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Finds the {@link ModularTrait} an item has and hands the game's events to it (spec 5.4). The
 * trait is the main part's variant's, else the type's own. Item classes forward their use hooks
 * here ({@code ModularItem}, {@code ModularAxe}); everything that is an event is subscribed to
 * once, here, so a trait class never subscribes to anything.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class ModularTraits {

    private ModularTraits() {
    }

    private static final Map<String, ModularTrait> REGISTRY = new HashMap<>();

    static {
        // One line per trait, the id its data names. A trait is built by replacing its stub.
        register("hack", new io.github.soundgoodizerfan.feedback.modular.trait.Hack());
        register("overhead", new io.github.soundgoodizerfan.feedback.modular.trait.Overhead());
        register("timber", new io.github.soundgoodizerfan.feedback.modular.trait.Timber());
        register("throw", new io.github.soundgoodizerfan.feedback.modular.trait.Throw());
        register("vein", new io.github.soundgoodizerfan.feedback.modular.trait.Vein());
        // armour (worn; one line each)
        register("open_face", new io.github.soundgoodizerfan.feedback.modular.trait.OpenFace());
        register("closed_visor", new io.github.soundgoodizerfan.feedback.modular.trait.ClosedVisor());
        register("studded", new io.github.soundgoodizerfan.feedback.modular.trait.Studded());
        register("rigid", new io.github.soundgoodizerfan.feedback.modular.trait.Rigid());
        register("mail", new io.github.soundgoodizerfan.feedback.modular.trait.Mail());
        register("push_through", new io.github.soundgoodizerfan.feedback.modular.trait.PushThrough());
        register("braced", new io.github.soundgoodizerfan.feedback.modular.trait.Braced());
        register("trample", new io.github.soundgoodizerfan.feedback.modular.trait.Trample());
        register("scoop", new io.github.soundgoodizerfan.feedback.modular.trait.Scoop());
        register("trench", new io.github.soundgoodizerfan.feedback.modular.trait.Trench());
        register("quarry", new io.github.soundgoodizerfan.feedback.modular.trait.Quarry());
        register("kama", new io.github.soundgoodizerfan.feedback.modular.trait.Kama());
        register("rake", new io.github.soundgoodizerfan.feedback.modular.trait.Rake());
        register("scythe", new io.github.soundgoodizerfan.feedback.modular.trait.Scythe());
        register("billhook", new io.github.soundgoodizerfan.feedback.modular.trait.Billhook());
        register("reaping", new io.github.soundgoodizerfan.feedback.modular.trait.Reaping());
        register("pierce", new io.github.soundgoodizerfan.feedback.modular.trait.Pierce());
        register("butcher", new io.github.soundgoodizerfan.feedback.modular.trait.Butcher());
        register("gun_rangefinder", new io.github.soundgoodizerfan.feedback.modular.trait.GunRangefinder());
        register("gun_laser", new io.github.soundgoodizerfan.feedback.modular.trait.GunLaser());
        register("line_cut", new io.github.soundgoodizerfan.feedback.modular.trait.LineCut());
        register("spring", new io.github.soundgoodizerfan.feedback.modular.trait.Spring());
        register("limb_handling", new io.github.soundgoodizerfan.feedback.modular.trait.Handling());
        register("recurve", new io.github.soundgoodizerfan.feedback.modular.trait.Recurve());
        register("stalker", new io.github.soundgoodizerfan.feedback.modular.trait.Stalker());
        register("repeater", new io.github.soundgoodizerfan.feedback.modular.trait.Repeater());
        register("parry", new io.github.soundgoodizerfan.feedback.modular.trait.Parry());
        register("blocking", new io.github.soundgoodizerfan.feedback.modular.trait.Blocking());
        register("ping", new io.github.soundgoodizerfan.feedback.modular.trait.Ping());
        register("flex", new io.github.soundgoodizerfan.feedback.modular.trait.Flex());
        register("draw_cut", new io.github.soundgoodizerfan.feedback.modular.trait.DrawCut());
        register("belly", new io.github.soundgoodizerfan.feedback.modular.trait.Belly());
        register("cord_cutter", new io.github.soundgoodizerfan.feedback.modular.trait.CordCutter());
        register("ice_axe", new io.github.soundgoodizerfan.feedback.modular.trait.IceAxe());
        register("piton", new io.github.soundgoodizerfan.feedback.modular.trait.PlantedPickTrait());
        register("slope", new io.github.soundgoodizerfan.feedback.modular.trait.Slope());
        register("plant", new io.github.soundgoodizerfan.feedback.modular.trait.Plant());
        register("open_gate", new io.github.soundgoodizerfan.feedback.modular.trait.OpenGate());
        register("rowel", new io.github.soundgoodizerfan.feedback.modular.trait.Rowel());
        register("bulwark", new io.github.soundgoodizerfan.feedback.modular.trait.Bulwark());
        // a gun's mechanisms (spec 8.4): read off its parts, any number to a gun
        for (String id : new String[]{"hammer", "manual_cycle", "select_fire", "double_barrel", "closed_bolt", "off_hand", "bayonet"})
            register(id, new io.github.soundgoodizerfan.feedback.modular.trait.GunMechanism());
        register("thermal_fit", new io.github.soundgoodizerfan.feedback.modular.trait.GunThermalFit());
        register("counterweight", new io.github.soundgoodizerfan.feedback.modular.trait.GunCounterweight());
        register("jacket_damping", new io.github.soundgoodizerfan.feedback.modular.trait.GunJacket());
        register("resonance", new io.github.soundgoodizerfan.feedback.modular.trait.GunResonance());
        register("blowback", new io.github.soundgoodizerfan.feedback.modular.trait.GunBlowback());
        register("lockup", new io.github.soundgoodizerfan.feedback.modular.trait.GunLockup());
        register("gas_operated", new io.github.soundgoodizerfan.feedback.modular.trait.GunGasOperated());
        register("gun_rifling", new io.github.soundgoodizerfan.feedback.modular.trait.GunRifling());
        register("gun_obturator", new io.github.soundgoodizerfan.feedback.modular.trait.GunObturator());
        register("gun_buffer", new io.github.soundgoodizerfan.feedback.modular.trait.GunBuffer());
        register("gun_reticle", new io.github.soundgoodizerfan.feedback.modular.trait.GunReticle());
        register("gun_fire_control", new io.github.soundgoodizerfan.feedback.modular.trait.GunFireControl());
        register("gun_sear", new io.github.soundgoodizerfan.feedback.modular.trait.GunSear());
        register("gun_bipod", new io.github.soundgoodizerfan.feedback.modular.trait.GunBipod());
        register("gun_braced", new io.github.soundgoodizerfan.feedback.modular.trait.GunBraced());
        register("gun_foregrip", new io.github.soundgoodizerfan.feedback.modular.trait.GunForegrip());
        register("open_bolt", new io.github.soundgoodizerfan.feedback.modular.trait.GunOpenBolt());
        register("belt_fed", new io.github.soundgoodizerfan.feedback.modular.trait.GunBeltFed());
        register("cramped", new io.github.soundgoodizerfan.feedback.modular.trait.Cramped());
        register("crown_lever", new io.github.soundgoodizerfan.feedback.modular.trait.CrownLever());
        register("leg_drag", new io.github.soundgoodizerfan.feedback.modular.trait.LegDrag());
        register("shaft_seal", new io.github.soundgoodizerfan.feedback.modular.trait.ShaftSeal());
        register("cushion_sole", new io.github.soundgoodizerfan.feedback.modular.trait.CushionSole());
        register("cowl", new io.github.soundgoodizerfan.feedback.modular.trait.Cowl());
        register("ender_mask", new io.github.soundgoodizerfan.feedback.modular.trait.EnderMask());
        register("collar", new io.github.soundgoodizerfan.feedback.modular.trait.Collar());
        register("pauldron", new io.github.soundgoodizerfan.feedback.modular.trait.Pauldron());
        register("poleyn", new io.github.soundgoodizerfan.feedback.modular.trait.Poleyn());
        register("vambrace", new io.github.soundgoodizerfan.feedback.modular.trait.Vambrace());
        register("hobnails", new io.github.soundgoodizerfan.feedback.modular.trait.Hobnails());
        register("talons", new io.github.soundgoodizerfan.feedback.modular.trait.Talons());
        register("camo_netting", new io.github.soundgoodizerfan.feedback.modular.trait.CamoNetting());
        register("glare_brim", new io.github.soundgoodizerfan.feedback.modular.trait.GlareBrim());
        register("antenna", new io.github.soundgoodizerfan.feedback.modular.trait.Antenna());
        register("insulated_sole", new io.github.soundgoodizerfan.feedback.modular.trait.InsulatedSole());
        register("snow_plates", new io.github.soundgoodizerfan.feedback.modular.trait.SnowPlates());
        register("skate_blades", new io.github.soundgoodizerfan.feedback.modular.trait.SkateBlades());
        register("stride", new io.github.soundgoodizerfan.feedback.modular.trait.Stride());
        register("steady", new io.github.soundgoodizerfan.feedback.modular.trait.Steady());
        register("stabiliser", new io.github.soundgoodizerfan.feedback.modular.trait.Stabiliser());
        register("lanyard", new io.github.soundgoodizerfan.feedback.modular.trait.Lanyard());
        register("boss", new io.github.soundgoodizerfan.feedback.modular.trait.Boss());
        // perks a material grants (Material.Perk from DRENCH on): the id is the perk's serialized name
        register("drench", new StrikePerk(PerkEffects::drench));
        register("dispel", new StrikePerk(PerkEffects::dispel));
        register("placate", new StrikePerk(PerkEffects::placate));
        register("dread", new StrikePerk(PerkEffects::dread));
        register("rend", new StrikePerk(PerkEffects::rend));
        register("wither", new StrikePerk(PerkEffects::wither));
        register("stifle", new StrikePerk(PerkEffects::stifle));
        register("hex", new StrikePerk(PerkEffects::hex));
        register("dazzle", new StrikePerk(PerkEffects::dazzle));
        register("contagion", new StrikePerk(PerkEffects::contagion));
        register("yank", new StrikePerk(PerkEffects::yank));
        register("insight", new StrikePerk(PerkEffects::insight));
        register("etch", new BlowPerks.Etch());
        register("leech", new BlowPerks.Leech());
        register("exchange", new BlowPerks.Exchange());
        register("arc", new BlowPerks.Arc());
        register("brace", new BlowPerks.Brace());
        register("swift", new BlowPerks.Swift());
        register("exact", new BlowPerks.Exact());
        register("ratchet", new BlowPerks.Ratchet());
        register("covet", new StancePerks.Covet());
        register("relentless", new StancePerks.Relentless());
        register("verdant", new StancePerks.Verdant());
        register("shard", new StancePerks.Shard());
        register("anchor", new StancePerks.Anchor());
        register("glide", new StancePerks.Glide());
        register("shroud", new StancePerks.Shroud());
        register("phase", StancePerks.MARKER_PHASE);
        register("salvage", StancePerks.MARKER_SALVAGE);
        register("versatile", StancePerks.MARKER_VERSATILE);
        register("rapport", StancePerks.MARKER_RAPPORT);
        register("soul_drink", new io.github.soundgoodizerfan.feedback.compat.goety.SoulDrink());
        register("soul_discount", StancePerks.MARKER_SOUL_DISCOUNT);
        register("soul_edge", new StrikePerk(io.github.soundgoodizerfan.feedback.compat.malum.MalumCompat::expose));
        register("beam", new BotaniaPerks.Beam());
        register("stars", new BotaniaPerks.Stars());
        register("hellfire", StancePerks.MARKER_FOREIGN);
        register("skullfire", StancePerks.MARKER_FOREIGN);
        register("rime", StancePerks.MARKER_FOREIGN);
        register("volt", StancePerks.MARKER_FOREIGN);
        register("gale", new IronsPerks.Gale());
        register("immolate", StancePerks.MARKER_FOREIGN);
        register("mana_well", StancePerks.MARKER_FOREIGN);
        register("mana_flow", StancePerks.MARKER_FOREIGN);
        register("spell_force", StancePerks.MARKER_FOREIGN);
        register("guard", StancePerks.MARKER_FOREIGN);
        register("feeble", StancePerks.MARKER_FOREIGN);
        register("ender", new GoetyPerks.Ender());
        register("death_slash", new GoetyPerks.DeathSlash());
        register("quake", new GoetyPerks.Quake(false));
        register("pull", new GoetyPerks.Quake(true));
    }

    /**
     * The perks of the materials {@code design}'s parts are made of that are traits, as actives: a material grants a trait as a variant would
     * (author 2026-11-27). Each id once, with no numbers (a perk's sizes are {@code ModularTuning}'s).
     */
    private static void perks(GearBuild design, List<Active> out) {
        for (GearBuild.Fill part : design.fills()) {
            io.github.soundgoodizerfan.feedback.process.Material m = io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials().get(GearBake.main(part, GearData.known()));
            if (m == null)
                continue;
            for (io.github.soundgoodizerfan.feedback.process.Material.Perk perk : m.get(MaterialFacets.PERKS).keySet())
                if (perk.isTrait() && out.stream().noneMatch(o -> o.id().equals(perk.getSerializedName())))
                    out.add(new Active(perk.getSerializedName(), REGISTRY.get(perk.getSerializedName()), new ModularTrait.Params(Map.of())));
        }
    }

    /** A player's main-hand swing has begun. */
    public static void swung(net.minecraft.server.level.ServerPlayer player, int strikeTicks) {
        ItemStack weapon = player.getMainHandItem();
        actives(weapon).forEach(a -> a.trait().onSwing(player, weapon, strikeTicks, a.params()));
    }

    /** A machine head made of a perk's material strikes {@code target}: the blow perks, then the traits that have no wielder. */
    public static void machineHit(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos at, ItemStack head, LivingEntity target) {
        io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks.affect(io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks.of(head), target);
        actives(head).forEach(a -> a.trait().onMachineStrike(level, at, target, a.params()));
    }

    private static void register(String id, ModularTrait trait) {
        REGISTRY.put(id, trait);
    }

    /** Every registered trait, for setup that has to reach all of them (client hooks). */
    public static Iterable<ModularTrait> all() {
        return REGISTRY.values();
    }

    /** A trait, the id its data names it by, and the numbers it reads for a stack. */
    public record Active(String id, ModularTrait trait, ModularTrait.Params params) {}

    /** The first id of a comma-separated list of trait ids that is registered, else empty. */
    private static Optional<String> firstId(String ids) {
        for (String id : ids.split(","))
            if (REGISTRY.containsKey(id.trim()))
                return Optional.of(id.trim());
        return Optional.empty();
    }

    private static Optional<String> firstId(List<String> ids) {
        return firstId(String.join(",", ids));
    }

    private static GearData data() {
        return GearData.known();
    }

    /** The sockets of {@code type} with the primary one first, then in the type's own order. */
    private static List<String> primaryFirst(GearType type) {
        List<String> order = new ArrayList<>(type.sockets().keySet());
        order.remove(type.primary());
        order.add(0, type.primary());
        return order;
    }

    /** The view of the part filling {@code socket}, or null when it is empty or unknown. */
    private static GearBake.View view(GearBuild design, String socket) {
        GearBuild.Fill fill = design.fill(socket);
        return fill == null ? null : GearBake.View.of(fill, data());
    }

    /**
     * The variant that gives {@code design} its trait: the primary part's if it has one, else the
     * first other part's in socket order (a sword's guard can be a blocking one).
     */
    public static Optional<GearPart.Variant> traitVariant(GearBuild design, GearType type) {
        for (String key : primaryFirst(type)) {
            GearBake.View view = view(design, key);
            if (view == null)
                continue;
            Optional<GearPart.Variant> v = view.variant().filter(x -> firstId(x.features()).isPresent());
            if (v.isPresent())
                return v;
        }
        return Optional.empty();
    }

    /**
     * The addon traits {@code stack} has: the features each filled part brings itself, in socket order.
     * An addon adds to what the item does and never replaces what its parts' variants give, so these run beside {@link #of}.
     */
    public static List<Active> addons(ItemStack stack) {
        GearBuild design = ModularStacks.build(stack);
        GearType type = design == null ? null : data().types().get(design.type());
        return type == null ? List.of() : addons(design, type);
    }

    /** As {@link #addons(ItemStack)} for a build and its type (the Blueprint Table reads a drawing through this). */
    public static List<Active> addons(GearBuild design, GearType type) {
        List<Active> out = new ArrayList<>(2);
        for (String key : type.sockets().keySet()) {
            GearBake.View view = view(design, key);
            if (view == null)
                continue;
            Optional<String> id = firstId(view.part().features());
            if (id.isPresent())
                out.add(new Active(id.get(), REGISTRY.get(id.get()), id.get().equals("limb_handling")
                        ? LimbHandling.derive(view) : new ModularTrait.Params(view.part().params())));
        }
        return out;
    }

    /**
     * The traits the bands of {@code design}'s axes grant, in socket order: where physics has no model of a range (a closed face opening is a
     * closed visor, a long blade swings overhead), the band names the trait and its numbers ({@link GearAxis.Band}).
     */
    public static List<Active> bands(GearBuild design, GearType type) {
        List<Active> out = new ArrayList<>(2);
        for (String key : type.sockets().keySet()) {
            GearBake.View view = view(design, key);
            if (view == null)
                continue;
            for (Map.Entry<String, GearAxis> a : view.axes().entrySet()) {
                GearAxis.Band band = a.getValue().band(view.axis(a.getKey()));
                Optional<String> id = band == null ? Optional.empty() : firstId(band.trait());
                if (id.isPresent())
                    out.add(new Active(id.get(), REGISTRY.get(id.get()), new ModularTrait.Params(band.params())));
            }
        }
        return out;
    }

    /** The traits that fire on {@code stack}'s hooks: the one its variants or type give, then its addons (each id once). */
    public static List<Active> actives(ItemStack stack) {
        GearBuild design = ModularStacks.build(stack);
        GearType type = design == null ? null : data().types().get(design.type());
        return type == null ? List.of() : actives(design, type);
    }

    /** As {@link #actives(ItemStack)} for a build and its type: what the runtime asks of a stack, a drawing answers the same way. */
    public static List<Active> actives(GearBuild design, GearType type) {
        // Pure in the design, the type and the data and material tables, so one answer per design instance until a reload; immutable, shared.
        var data = data();
        Memoed memoed = ACTIVES.get(design, GearData.generation() * 31L + io.github.soundgoodizerfan.feedback.process.MaterialTable.generation(), data,
                io.github.soundgoodizerfan.feedback.process.MaterialIngredient.materialsNow(), d -> new Memoed(type, List.copyOf(computeActives(d, type))));
        return memoed.type() == type ? memoed.list() : computeActives(design, type);
    }

    private record Memoed(GearType type, List<Active> list) {}

    private static final io.github.soundgoodizerfan.feedback.modular.schema.BuildMemo<Memoed> ACTIVES =
            new io.github.soundgoodizerfan.feedback.modular.schema.BuildMemo<>("Trait actives");

    private static List<Active> computeActives(GearBuild design, GearType type) {
        List<Active> out = new ArrayList<>(2);
        of(design, type).ifPresent(out::add);
        List<Active> more = new ArrayList<>(variants(design, type));
        more.addAll(addons(design, type));
        more.addAll(bands(design, type));
        for (Active a : more)
            if (out.stream().noneMatch(o -> o.id().equals(a.id())))
                out.add(a);
        perks(design, out);
        return out;
    }

    /**
     * Every trait any part's variant names, each id of its feature list, the primary part's first: a blade's shape and its
     * guard both act.
     */
    private static List<Active> variants(GearBuild design, GearType type) {
        Map<String, Active> out = new java.util.LinkedHashMap<>();
        for (String key : primaryFirst(type)) {
            GearBake.View view = view(design, key);
            if (view != null)
                view.variant().ifPresent(v -> add(out, String.join(",", v.features()), v.params()));
        }
        return List.copyOf(out.values());
    }

    /** The first of {@code stack}'s active traits that is a {@code kind}: ask this, never whether the primary trait is one. */
    public static Optional<Active> find(ItemStack stack, Class<? extends ModularTrait> kind) {
        return actives(stack).stream().filter(a -> kind.isInstance(a.trait())).findFirst();
    }

    /** The litres of the filled sockets of {@code stack} whose part brings the trait {@code id}: how much of an addon is fitted. */
    public static float addonVolume(ItemStack stack, String id) {
        GearBuild design = ModularStacks.build(stack);
        float litres = 0f;
        if (design != null)
            for (GearBuild.Fill fill : design.fills()) {
                GearBake.View view = GearBake.View.of(fill, data());
                if (view != null && view.part().features().contains(id))
                    litres += view.volume();
            }
        return litres;
    }

    /** The trait {@code stack} has, if it is a modular item and its variant or type names a known one. */
    public static Optional<Active> of(ItemStack stack) {
        GearBuild design = ModularStacks.build(stack);
        GearType type = design == null ? null : data().types().get(design.type());
        return type == null ? Optional.empty() : of(design, type);
    }

    /** As {@link #of(ItemStack)} for a build and its type. */
    public static Optional<Active> of(GearBuild design, GearType type) {
        Optional<GearPart.Variant> variant = traitVariant(design, type);
        if (variant.isPresent()) {
            String id = firstId(variant.get().features()).get();
            return Optional.of(new Active(id, REGISTRY.get(id), new ModularTrait.Params(variant.get().params())));
        }
        List<Active> banded = bands(design, type);
        if (!banded.isEmpty())
            return Optional.of(banded.get(0));
        // shortcut: the type's own signature trait rides in carry.trait; no type has one yet, move it to a feature when one does.
        var carried = type.carried();
        String own = carried.has("trait") ? carried.get("trait").getAsString() : "";
        if (!own.isEmpty() && REGISTRY.containsKey(own))
            return Optional.of(new Active(own, REGISTRY.get(own), new ModularTrait.Params(Map.of())));
        return Optional.empty();
    }

    /**
     * Every trait {@code stack} has, each id once: a gun has several, read off its parts (spec 8.4). In socket
     * order with the primary part first, a part's variant may name several and a fitted option adds its own
     * ({@link io.github.soundgoodizerfan.feedback.weapon.GunOption#trait}); the first part to name a trait gives the numbers it reads.
     */
    public static List<Active> allOf(ItemStack stack) {
        GearBuild design = ModularStacks.build(stack);
        GearType type = design == null ? null : data().types().get(design.type());
        return type == null ? List.of() : allOf(design, type);
    }

    /** Adds each trait of {@code ids} (comma-separated) the registry knows, with {@code params}, unless {@code out} already holds it. */
    public static void add(Map<String, Active> out, String ids, Map<String, Float> params) {
        for (String id : ids.split(","))
            if (REGISTRY.containsKey(id.trim()))
                out.putIfAbsent(id.trim(), new Active(id.trim(), REGISTRY.get(id.trim()), new ModularTrait.Params(params)));
    }

    /** As {@link #allOf(ItemStack)} for a build and its type: what the bake of a gun applies. */
    public static List<Active> allOf(GearBuild design, GearType type) {
        Map<String, Active> out = new java.util.LinkedHashMap<>();
        boolean powder = !type.sockets().containsKey("tank") && !type.sockets().containsKey("piston") && !type.sockets().containsKey("seat");
        for (String key : primaryFirst(type)) {
            GearBuild.Fill fill = design.fill(key);
            GearBake.View view = fill == null ? null : GearBake.View.of(fill, data());
            if (fill == null)
                continue;
            if (view != null) {
                view.variant().ifPresent(v -> add(out, String.join(",", v.features()), v.params()));
                if (type.behaviour().equals("ranged") && powder)
                    io.github.soundgoodizerfan.feedback.weapon.GunOptions.ofForm(fill.part().getPath()).ifPresent(o -> add(out, o.trait(), o.params()));
            }
            // shortcut: a held circuit's trait is not in the converted data; the fire control's is named here, move it to the socket's data.
            if (key.equals("fire_control") && !fill.held().isEmpty())
                add(out, "gun_fire_control", Map.of());
            // A barrel with its jacket slot filled stores the barrel's vibration (the jacket material's damping).
            if (fill.materials().containsKey("jacket"))
                add(out, "jacket_damping", Map.of());
        }
        // An open bolt holds no round in the chamber, whatever the action fitted to it says.
        if (out.containsKey("open_bolt"))
            out.remove("closed_bolt");
        return List.copyOf(out.values());
    }

    // --- a gun's hooks ----------------------------------------------------------------------------

    public static io.github.soundgoodizerfan.feedback.weapon.GunFigures gunBaked(io.github.soundgoodizerfan.feedback.weapon.GunFigures f,
                                                                                  io.github.soundgoodizerfan.feedback.weapon.GunSpec spec) {
        for (Active a : spec.traits())
            f = a.trait().gunBaked(f, spec, a.params());
        return f;
    }

    /** Crouched and still, the stock's and the bipod's cut of kick and spread, baked on the gun ({@code Fig.BRACE_KICK}, {@code BRACE_SPREAD}). */
    private static io.github.soundgoodizerfan.feedback.weapon.GunFigures braced(Player shooter, ItemStack gun,
                                                                                  io.github.soundgoodizerfan.feedback.weapon.GunFigures f) {
        if (!shooter.isCrouching() || shooter.getDeltaMovement().horizontalDistanceSqr() > 1.0E-3)
            return f;
        var figs = io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.figures(gun);
        if (figs == null)
            return f;
        // A bipod only braces with its legs fully down; folded (or still coming down) the stock alone does.
        boolean legsDown = !GunFitting.has(gun, "bipod")
                || io.github.soundgoodizerfan.feedback.weapon.GunSwitches.legs(gun, shooter.level().getGameTime()).carrying();
        float kick = figs.get(legsDown ? io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig.BRACE_KICK : io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig.FOLDED_BRACE_KICK),
                spread = figs.get(legsDown ? io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig.BRACE_SPREAD : io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig.FOLDED_BRACE_SPREAD);
        return kick <= 0f || spread <= 0f ? f : f.withKick(kick).withSpread(spread);
    }

    public static io.github.soundgoodizerfan.feedback.weapon.GunFigures gunAimed(Player shooter, ItemStack gun,
                                                                                  io.github.soundgoodizerfan.feedback.weapon.GunFigures f) {
        for (Active a : allOf(gun))
            f = a.trait().gunAimed(shooter, gun, f, a.params());
        f = braced(shooter, gun, f);
        return io.github.soundgoodizerfan.feedback.weapon.GunBalance.apply(shooter, gun,
                io.github.soundgoodizerfan.feedback.weapon.FittingHeat.soften(shooter, gun, f));
    }

    /** As {@link #gunAimed(Player, ItemStack, io.github.soundgoodizerfan.feedback.weapon.GunFigures)} with the gun's traits already listed ({@link #allOf(ItemStack)}). */
    public static io.github.soundgoodizerfan.feedback.weapon.GunFigures gunAimed(Player shooter, ItemStack gun,
                                                                                  io.github.soundgoodizerfan.feedback.weapon.GunFigures f, List<Active> traits) {
        for (Active a : traits)
            f = a.trait().gunAimed(shooter, gun, f, a.params());
        f = braced(shooter, gun, f);
        return io.github.soundgoodizerfan.feedback.weapon.GunBalance.apply(shooter, gun,
                io.github.soundgoodizerfan.feedback.weapon.FittingHeat.soften(shooter, gun, f));
    }

    public static void gunFired(net.minecraft.server.level.ServerPlayer shooter, ItemStack gun,
                                io.github.soundgoodizerfan.feedback.weapon.GunFigures f) {
        for (Active a : allOf(gun))
            a.trait().gunFired(shooter, gun, f, a.params());
    }

    public static void gunReloaded(Player shooter, ItemStack gun) {
        for (Active a : allOf(gun))
            a.trait().gunReloaded(shooter, gun, a.params());
    }

    public static void gunRoundLanded(net.minecraft.server.level.ServerLevel level, Player shooter, ItemStack gun,
                                      net.minecraft.world.phys.Vec3 at, net.minecraft.world.entity.Entity hit, float energy) {
        for (Active a : allOf(gun))
            a.trait().gunRoundLanded(level, shooter, gun, at, hit, energy, a.params());
    }

    public static float gunReloadMult(ItemStack gun) {
        float m = 1f;
        for (Active a : allOf(gun))
            m *= a.trait().gunReloadMult(gun, a.params());
        return m;
    }

    /** Whether a round left in the gun's hot chamber may cook off: a closed bolt has one there, an open bolt has none. */
    public static boolean cooksOff(ItemStack gun) {
        return has(gun, "closed_bolt");
    }

    /** Whether {@code stack} has the trait {@code id} (a gun's, usually). */
    public static boolean has(ItemStack stack, String id) {
        return allOf(stack).stream().anyMatch(a -> a.id().equals(id))
                || io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks.of(stack).keySet().stream()
                        .anyMatch(p -> p.isTrait() && p.getSerializedName().equals(id));
    }

    // --- item hooks, forwarded by the item classes ---------------------------------------------

    public static InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand, ItemStack stack) {
        for (Active a : actives(stack)) {
            InteractionResultHolder<ItemStack> result = a.trait().use(level, player, hand, stack, a.params());
            if (result.getResult() != net.minecraft.world.InteractionResult.PASS)
                return result;
        }
        return InteractionResultHolder.pass(stack);
    }

    /** The trait that holds the use: the first active one with a use duration, else the primary. */
    private static Optional<Active> using(ItemStack stack) {
        return actives(stack).stream().filter(a -> a.trait().useDuration(stack, a.params()) > 0).findFirst().or(() -> of(stack));
    }

    public static int useDuration(ItemStack stack) {
        return using(stack).map(a -> a.trait().useDuration(stack, a.params())).orElse(0);
    }

    public static UseAnim useAnimation(ItemStack stack) {
        return using(stack).map(a -> a.trait().useAnimation(stack, a.params())).orElse(UseAnim.NONE);
    }

    /** Every active trait ticks while the item is held in use, whichever of them started it. */
    public static void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        for (Active a : actives(stack))
            a.trait().onUseTick(level, user, stack, remaining, a.params());
    }

    public static void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
        using(stack).ifPresent(a -> a.trait().releaseUsing(stack, level, user, remaining, a.params()));
    }

    // --- worn traits ----------------------------------------------------------------------------

    /** A trait on a worn piece, with the numbers its data gives and the slot the piece sits in. */
    public record Worn(String id, ModularTrait trait, ModularTrait.Params params, ItemStack piece, EquipmentSlot slot) {}

    private static final EquipmentSlot[] ARMOUR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /**
     * The traits {@code entity}'s armour has. <b>Stacking: each trait id once</b>, on the first
     * piece (head, chest, legs, feet) that carries it, so four pieces of one trait are never four
     * bonuses; the archetypes are one per slot, so in practice every worn trait is its own.
     */
    public static List<Worn> worn(LivingEntity entity) {
        List<Worn> out = new ArrayList<>(4);
        for (EquipmentSlot slot : ARMOUR) {
            ItemStack piece = entity.getItemBySlot(slot);
            if (!(piece.getItem() instanceof ModularArmor))
                continue;
            for (Active a : actives(piece)) {
                String id = a.id();
                if (a.trait() != null && out.stream().noneMatch(w -> w.id().equals(id)))
                    out.add(new Worn(id, a.trait(), a.params(), piece, slot));
            }
        }
        // Gloves and modular curios are worn in Curios slots; their traits (a vambrace bracer) count with the armour, after it.
        if (entity instanceof Player player)
            top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).ifPresent(inv -> inv
                    .findCurios(s -> (s.getItem() instanceof ModularGlove || s.getItem() instanceof ModularCurio) && !ModularStacks.broken(s))
                    .forEach(found -> {
                        ItemStack curio = found.stack();
                        for (Active a : actives(curio)) {
                            String id = a.id();
                            if (a.trait() != null && out.stream().noneMatch(w -> w.id().equals(id)))
                                out.add(new Worn(id, a.trait(), a.params(), curio, EquipmentSlot.MAINHAND));
                        }
                    }));
        return out;
    }

    /** Trait ids each player wore last tick, to notice one taken off. */
    private static final io.github.soundgoodizerfan.feedback.modular.trait.WielderState<Set<String>> WORN_LAST =
            new io.github.soundgoodizerfan.feedback.modular.trait.WielderState<>();

    // --- events ---------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onHurt(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof LivingEntity attacker && !attacker.level().isClientSide
                && event.getSource().getDirectEntity() == attacker) {
            ItemStack weapon = StrikeSource.weapon(attacker, event.getSource());
            ModularStacks.struck(weapon, event.getAmount());
            actives(weapon).forEach(a -> a.trait().onAttack(event, attacker, weapon, a.params()));
        }
    }

    /** After the attacker's own traits have raised the blow, so a worn trait that cuts a bonus sees it. */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOW)
    public static void onWornHurt(LivingIncomingDamageEvent event) {
        LivingEntity wearer = event.getEntity();
        if (wearer.level().isClientSide)
            return;
        for (Worn w : worn(wearer))
            w.trait().onWornHurt(event, wearer, w.piece(), w.params());
    }

    @SubscribeEvent
    public static void onWornCrit(net.neoforged.neoforge.event.entity.player.CriticalHitEvent event) {
        if (!(event.getTarget() instanceof LivingEntity wearer) || wearer.level().isClientSide)
            return;
        for (Worn w : worn(wearer))
            w.trait().onWornCrit(event, wearer, w.piece(), w.params());
    }

    @SubscribeEvent
    public static void onWornFall(LivingFallEvent event) {
        LivingEntity wearer = event.getEntity();
        if (wearer.level().isClientSide)
            return;
        for (Worn w : worn(wearer))
            w.trait().onWornFall(event, wearer, w.piece(), w.params());
    }

    @SubscribeEvent
    public static void onWornKnockback(LivingKnockBackEvent event) {
        LivingEntity wearer = event.getEntity();
        if (wearer.level().isClientSide)
            return;
        for (Worn w : worn(wearer))
            w.trait().onWornKnockback(event, wearer, w.piece(), w.params());
    }

    @SubscribeEvent
    public static void onWornVisibility(LivingEvent.LivingVisibilityEvent event) {
        LivingEntity wearer = event.getEntity();
        if (wearer.level().isClientSide)
            return;
        for (Worn w : wornThisTick(wearer))
            w.trait().onWornVisibility(event, wearer, w.piece(), w.params());
    }

    // Every mob that can see a wearer asks this event once a tick (a crowd of them, each tick); what is worn does not change between those asks, so the first answer of the tick serves the rest.
    private static java.util.UUID visionWearer;
    private static long visionTick = Long.MIN_VALUE;
    private static List<Worn> visionWorn = List.of();

    private static List<Worn> wornThisTick(LivingEntity wearer) {
        long now = wearer.level().getGameTime();
        if (now != visionTick || !wearer.getUUID().equals(visionWearer)) {
            visionWorn = worn(wearer);
            visionTick = now;
            visionWearer = wearer.getUUID();
        }
        return visionWorn;
    }

    /** Worn traits tick for players only (a mob in modular armour gets the event hooks, not a per-tick one). */
    @SubscribeEvent
    public static void onWornTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide)
            return;
        List<Worn> worn = worn(player);
        Set<String> now = new HashSet<>();
        for (Worn w : worn) {
            now.add(w.id());
            w.trait().onWornTick(player, w.piece(), w.params());
        }
        Set<String> last = WORN_LAST.get(player.getUUID());
        if (last != null)
            for (String id : last)
                if (!now.contains(id))
                    REGISTRY.get(id).onWornRemoved(player);
        if (now.isEmpty())
            WORN_LAST.remove(player.getUUID());
        else
            WORN_LAST.put(player.getUUID(), now);
    }

    /** The item's own use on a block, by the first active trait that wants it. */
    public static net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context) {
        for (Active a : actives(context.getItemInHand())) {
            var result = a.trait().useOn(context, a.params());
            if (result != net.minecraft.world.InteractionResult.PASS)
                return result;
        }
        return net.minecraft.world.InteractionResult.PASS;
    }

    @SubscribeEvent
    public static void onHeld(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide)
            return;
        ItemStack weapon = player.getMainHandItem();
        if (ModularStacks.build(weapon) != null)
            actives(weapon).forEach(a -> a.trait().onHeldTick(player, weapon, a.params()));
    }

    @SubscribeEvent
    public static void onBlocked(net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent event) {
        if (event.getBlocked() && event.getDamageSource().getDirectEntity() instanceof LivingEntity attacker && !attacker.level().isClientSide) {
            ItemStack weapon = StrikeSource.weapon(attacker, event.getDamageSource());
            actives(weapon).forEach(a -> a.trait().onBlockedByTarget(event, attacker, weapon, a.params()));
        }
    }

    @SubscribeEvent
    public static void onProjectile(net.neoforged.neoforge.event.entity.ProjectileImpactEvent event) {
        if (!(event.getRayTraceResult() instanceof net.minecraft.world.phys.EntityHitResult hit)
                || !(hit.getEntity() instanceof LivingEntity blocker) || blocker.level().isClientSide || !blocker.isBlocking())
            return;
        ItemStack shield = blocker.getUseItem();
        for (Active a : actives(shield))
            if (a.trait().onProjectileOnShield(event.getProjectile(), blocker, shield, a.params())) {
                event.setCanceled(true);
                return;
            }
    }

    @SubscribeEvent
    public static void onLeftClickBlock(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || event.getAction() != net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock.Action.START)
            return;
        ItemStack weapon = player.getMainHandItem();
        actives(weapon).forEach(a -> a.trait().onGroundHit(event, player, weapon, a.params()));
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof LivingEntity attacker && !attacker.level().isClientSide) {
            ItemStack weapon = StrikeSource.weapon(attacker, event.getSource());
            actives(weapon).forEach(a -> a.trait().onKill(event, attacker, weapon, a.params()));
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        ItemStack weapon = event.getPlayer().getMainHandItem();
        actives(weapon).forEach(a -> a.trait().onBlockBreak(event, weapon, a.params()));
    }
}
