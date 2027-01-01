// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.item;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.modular.attunement.WardKinds;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.item.Meal;
import io.github.soundgoodizerfan.feedback.process.Cooking;
import io.github.soundgoodizerfan.feedback.process.Dip;
import io.github.soundgoodizerfan.feedback.process.Plating;
import io.github.soundgoodizerfan.feedback.process.DishFigures;
import io.github.soundgoodizerfan.feedback.process.FoodState;
import io.github.soundgoodizerfan.feedback.process.HostDish;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.modular.bake.BlockFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularBake;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.bench.Edge;
import io.github.soundgoodizerfan.feedback.modular.bench.ForgeRhythm;
import io.github.soundgoodizerfan.feedback.modular.bench.ModularAssembly;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns;
import io.github.soundgoodizerfan.feedback.modular.prep.DishBake;
import io.github.soundgoodizerfan.feedback.modular.type.BuildNames;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.modular.type.ModularFit;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBehaviours;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearHead;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Everything a modular item does to its own stack: make one from a build, rebake it when it
 * wears a step, and answer the hooks every item class forwards here. The item classes differ only
 * in which vanilla behaviour they inherit (an axe strips logs, a hoe tills); what they all share
 * lives in one place, so two classes cannot end up with two different rules for breaking.
 *
 * <h2>The bake writes vanilla's own components</h2>
 * {@code TOOL} (what it digs, at what speed, behind which hardness gates) and the attribute
 * modifiers (damage, swing speed, reach, armour) are set from the figures, so vanilla's combat and
 * mining read them with no further code -- Silent Gear's {@code GearDiggerTool}, taken: harvest by
 * block tag, here with the gate made of the edge's hardness.
 *
 * <h2>Broken is not destroyed</h2>
 * Tinkers' {@code tic_broken}, taken. An item one point from spent stops there
 * ({@link #cap}): its tool rules and its damage fall back to an empty hand until it is repaired,
 * and it is rebaked at each step of wear on the way down.
 */
public final class ModularStacks {

    private ModularStacks() {
    }

    private static final ResourceLocation DAMAGE_ID = ResourceLocation.withDefaultNamespace("base_attack_damage");
    private static final ResourceLocation SPEED_ID = ResourceLocation.withDefaultNamespace("base_attack_speed");
    private static final ResourceLocation REACH_ID = Feedback.id("modular_reach");

    public static GearBuild build(ItemStack stack) {
        return stack.get(FModular.BUILD.get());
    }

    public static ModularFigures figures(ItemStack stack) {
        return stack.get(FModular.FIGURES.get());
    }

    /** Figure {@code fig} baked on {@code stack}, or {@code absent} when it has none. */
    public static float figure(ItemStack stack, Fig fig, float absent) {
        ModularFigures f = figures(stack);
        return f == null || f.get(fig) <= 0f ? absent : f.get(fig);
    }

    /** Whether the stack is spent: one point from its limit, where it stops. */
    public static boolean broken(ItemStack stack) {
        // A hafted tool is spent only when every head is: the bar shows its most worn head, which may be one of several that still work.
        GearBuild b = build(stack);
        List<GearHead> heads = b == null ? List.of() : GearHead.of(b, GearData.known());
        if (heads.size() > 1)
            return heads.stream().allMatch(GearHead::spent);
        // A giving part bends instead: it stays at its last point, heavily worn, and goes on working until repaired.
        return spent(stack) && bend(stack) >= 0;
    }

    private static boolean spent(ItemStack stack) {
        return stack.isDamageableItem() && stack.getDamageValue() >= stack.getMaxDamage() - 1;
    }

    /**
     * Written levels of Ward across the working and worn parts against Give: 1 when they are tough enough that wear never weakens the thing before it is
     * spent, -1 when they yield enough that it weakens early and bends rather than breaks, 0 between.
     */
    public static int bend(ItemStack stack) {
        GearBuild b = build(stack);
        if (b == null)
            return 0;
        float n = 0f;
        for (var socket : b.sockets().entrySet())
            if (ModularTuning.TOUGH_ROLES.contains(socket.getKey()))
                for (GearBuild.Fill fill : socket.getValue())
                    n += fill.attuned().getOrDefault("attuned.ward", 0f);
        return n >= ModularTuning.TOUGH_LEVEL ? 1 : n <= -ModularTuning.TOUGH_LEVEL ? -1 : 0;
    }

    /** What a hit of {@code amount} points costs after any ward soaks part of it. */
    public static int soak(ItemStack stack, int amount) {
        return WardKinds.soak(stack, amount);
    }

    /** How worn it is, 0 new to 1 spent. */
    public static float worn(ItemStack stack) {
        return stack.isDamageableItem() ? stack.getDamageValue() / (float) Math.max(1, stack.getMaxDamage()) : 0f;
    }

    /** The wear step it should be baked at: the ladder, then one past it for broken. */
    public static int stepOf(ItemStack stack) {
        int bend = bend(stack);
        if (bend < 0)
            return spent(stack) ? ModularTuning.WEAR_STEPS.length : ModularBake.wearStep(Math.min(1f, worn(stack) * ModularTuning.PLIANT_WEAR_SCALE));
        if (bend > 0 && !broken(stack))
            return 0;
        return broken(stack) ? ModularTuning.WEAR_STEPS.length + 1 : ModularBake.wearStep(worn(stack));
    }

    /** The item registered for {@code type}, as a stack with no design yet. */
    public static Optional<ItemStack> blank(ResourceLocation type) {
        return BuiltInRegistries.ITEM.getOptional(type).map(ItemStack::new);
    }

    /**
     * Set {@code design} on {@code stack} and bake it. Returns false, leaving the stack as it was,
     * if the table does not know a part's material or the type.
     */
    public static boolean assemble(ItemStack stack, GearBuild build, Map<ResourceLocation, Material> materials) {
        // known(), not get(): a client on a remote server has no data pack of its own, only the copy the server synced (the Blueprint Table reads designs back here).
        GearData data = GearData.known();
        GearType type = data.any(build.type());
        if (type == null)
            return false;
        int step = stepOf(stack);
        // The coat is stack state: the bake reads it from this thread, for the wearing part's skin (ModularBake.coated, corrosion).
        ModularBake.coat(stack.get(FDataComponents.PLATING.get()));
        Map<String, Float> stats;
        try {
            stats = GearBehaviours.bake(build, data, materials, step, build.edge(), false);
        } finally {
            ModularBake.coat(null);
        }
        if (stats.isEmpty())
            return false;
        // A swapped plug is a new one; the plug's wear stays while any other part is reworked.
        GearBuild before = build(stack);
        if (type.behaviour().equals("engine") && (before == null || !java.util.Objects.equals(before.fill("spark_plug"), build.fill("spark_plug"))))
            stack.remove(io.github.soundgoodizerfan.feedback.registry.FVehicles.PLUG_WEAR.get());
        boolean first = figures(stack) == null;
        stack.set(FModular.BUILD.get(), build);
        ModularFigures baked = ModularFit.adjust(new ModularFigures(stats, step), ModularFit.of(stack));
        stack.set(FModular.FIGURES.get(), baked);
        ModularAssembly.keepCredit(stack, build, type, materials);
        // A gun's wear is its bore's (GunCondition), not a bar of uses; a head's is TOOL_CONDITION, worn by the machine; a machine's is its own state.
        if (barred(type)) {
            // A stack damaged before its first bake (found loot's set_damage) keeps the share of its life it was short, not the points.
            float spentShare = first ? stack.getDamageValue() / (float) Math.max(1, stack.getMaxDamage()) : 0f;
            stack.set(DataComponents.MAX_DAMAGE, (int) baked.get(Fig.DURABILITY));
            if (spentShare > 0f)
                stack.set(DataComponents.DAMAGE, Math.round(spentShare * stack.getMaxDamage()));
            stack.set(DataComponents.DAMAGE, Math.min(stack.getDamageValue(), stack.getMaxDamage() - 1));
        }
        write(stack, build, type, baked, broken(stack));
        // An assembly survives lava only as far as its lowest-melting part does; a Kill Counter changes nothing about its weapon.
        boolean fireproof = !build.fills().isEmpty() && build.fills().stream()
                .filter(f -> !(f.held().getItem() instanceof io.github.soundgoodizerfan.feedback.combat.hit.KillCounter.CounterItem)).map(f -> GearBake.main(f, data)).map(m -> m == null ? null : materials.get(m))
                .allMatch(m -> m != null && m.survivesLava());
        if (fireproof)
            stack.set(DataComponents.FIRE_RESISTANT, net.minecraft.util.Unit.INSTANCE);
        else
            stack.remove(DataComponents.FIRE_RESISTANT);
        switch (type.behaviour()) {
            case "vessel" -> ModularBake.xpStore(build, data, materials, stack.get(FDataComponents.XP_STORE.get()))
                    .ifPresent(x -> stack.set(FDataComponents.XP_STORE.get(), x));
            case "cell" -> ModularBake.cell(build, data, materials).ifPresent(c -> batteryState(stack, c));
            case "machine" -> ModularBake.machine(build, data, materials).ifPresent(m -> machineState(stack, m));
            case "block" -> BlockFigures.of(build, data, materials).ifPresent(t -> {
                // A rebake keeps the wear a pressure shell has taken.
                net.minecraft.nbt.CompoundTag old = stack.get(FDataComponents.BLOCK_FIGURES.get());
                if (old != null && old.contains("Condition"))
                    t.putFloat("Condition", old.getFloat("Condition"));
                stack.set(FDataComponents.BLOCK_FIGURES.get(), t);
            });
            // A tube opened or rebuilt is no longer sealed: its figures were the old parts' and its vacuum is gone.
            case "tube" -> {
                if (before == null || !before.equals(build))
                    stack.remove(FDataComponents.TUBE.get());
            }
            case "element" -> {
                var element = io.github.soundgoodizerfan.feedback.modular.bake.ElementDesign.of(build, data, materials);
                if (element.isPresent())
                    stack.set(FDataComponents.ELEMENT.get(), element.get());
                else
                    stack.remove(FDataComponents.ELEMENT.get());
            }
            case "pressure" -> ModularBake.tank(build, data, materials).ifPresent(v -> {
                net.minecraft.nbt.CompoundTag tag = stack.getOrDefault(FDataComponents.PRESSURE_VESSEL.get(), new net.minecraft.nbt.CompoundTag()).copy();
                tag.putFloat("Volume", v.volumeMb());
                tag.putFloat("Danger", v.dangerPu());
                tag.putFloat("Critical", v.criticalPu());
                tag.putFloat("Mass", v.mass());
                tag.putFloat("Relief", v.reliefMb());
                stack.set(FDataComponents.PRESSURE_VESSEL.get(), tag);
            });
            case "engine" -> ModularBake.engine(build, data, materials).ifPresent(e -> stack.set(io.github.soundgoodizerfan.feedback.registry.FVehicles.ENGINE_DESIGN.get(), e));
            case "propeller" -> ModularBake.propeller(build, data, materials).ifPresent(e -> stack.set(io.github.soundgoodizerfan.feedback.registry.FVehicles.PROP_DESIGN.get(), e));
            case "gearbox" -> ModularBake.gearbox(build, data, materials).ifPresent(t -> stack.set(io.github.soundgoodizerfan.feedback.registry.FVehicles.TRANSMISSION_DESIGN.get(), t));
            case "belt" -> ModularBake.belt(build, data, materials).ifPresent(b -> {
                net.minecraft.nbt.CompoundTag tag = stack.getOrDefault(FDataComponents.BELT.get(), new net.minecraft.nbt.CompoundTag()).copy();
                b.write(tag);
                if (!tag.contains("Condition"))
                    tag.putFloat("Condition", 1f);
                stack.set(FDataComponents.BELT.get(), tag);
            });
            case "dish" -> DishBake.of(build, data, materials).ifPresent(d -> eatable(stack, d));
            default -> { }
        }
        // What an attuned part does to a machine's figures (heat shed, flow, drag, charge held), after every bake above has written them.
        io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.shape(stack, build);
        return true;
    }

    /** Behaviours whose wear is a bar of uses: everything held or worn but a powder gun, a charge, a machine head, a dish and the placed machines. */
    private static final java.util.Set<String> UNBARRED = java.util.Set.of("charge", "head", "dish", "vessel", "cell", "machine", "belt", "engine",
            "gearbox", "propeller", "held_module", "pressure", "block", "tube", "element");

    private static boolean barred(GearType type) {
        if (type.behaviour().equals("ranged"))
            return !io.github.soundgoodizerfan.feedback.weapon.GunKind.POWDER.is(type);
        return !UNBARRED.contains(type.behaviour());
    }

    /** Writes a dynamotor's figures onto its stack, keeping the condition and temperature a rebake finds already there. */
    private static void machineState(ItemStack stack, ModularBake.MachineSpec m) {
        net.minecraft.nbt.CompoundTag tag = stack.getOrDefault(FDataComponents.DYNAMOTOR.get(), new net.minecraft.nbt.CompoundTag()).copy();
        tag.putFloat("FrameSu", m.frameSu());
        tag.putFloat("RatedRpm", m.ratedRpm());
        tag.putFloat("RatedAmps", m.ratedAmps());
        tag.putString("Band", m.band().getSerializedName());
        tag.putFloat("Mass", m.mass());
        tag.putFloat("Leak", m.leak());
        tag.putFloat("ServiceTu", m.serviceTu());
        tag.putFloat("WindingDrop", m.windingDrop());
        tag.putFloat("CoreLoss", m.coreLoss());
        tag.putBoolean("Jacketed", m.jacketed());
        if (!tag.contains("Condition"))
            tag.putFloat("Condition", 1f);
        stack.set(FDataComponents.DYNAMOTOR.get(), tag);
    }

    /** Writes a battery's cell figures onto its stack, keeping the charge, water, acid and condition a rebake finds already there. */
    private static void batteryState(ItemStack stack, ModularBake.CellSpec c) {
        net.minecraft.nbt.CompoundTag tag = stack.getOrDefault(FDataComponents.BATTERY.get(), new net.minecraft.nbt.CompoundTag()).copy();
        tag.putInt("Cells", c.cells());
        tag.putFloat("Capacity", c.capacity());
        tag.putFloat("EmptyShare", c.plates().emptyShare());
        tag.putFloat("ColdFactor", c.plates().coldFactor());
        tag.putFloat("ChargeEfficiency", c.plates().chargeEfficiency());
        tag.putBoolean("Gassing", c.plates().gassing());
        tag.putFloat("PlateResistance", c.plateResistance());
        tag.putString("CaseBand", c.caseBand().getSerializedName());
        tag.putFloat("RunawayTu", c.runawayTu());
        tag.putFloat("RunawayHeat", c.runawayHeat());
        tag.putBoolean("Sealed", c.sealed());
        tag.putFloat("ChargeFloorTu", c.chargeFloorTu());
        if (!tag.contains("Condition"))
            tag.putFloat("Condition", 1f);
        stack.set(FDataComponents.BATTERY.get(), tag);
    }

    /**
     * A pie came through the heat ({@link Cooking#tick}): every food part is cooked, with the pathogen and water the heat
     * left (the share {@code after} kept of the worst part's load, the share of the baked water), and the dish is baked
     * again from them. The old state goes first, or its raw pathogen would be kept as the worse.
     */
    public static void bakeThrough(ItemStack stack, FoodState after) {
        GearBuild build = build(stack);
        DishFigures figures = stack.get(FDataComponents.DISH_FIGURES.get());
        if (build == null || figures == null)
            return;
        Map<ResourceLocation, Material> materials = MaterialTable.get().materials();
        GearData data = GearData.get();
        float load = 0f;
        for (GearBuild.Fill f : build.fills()) {
            Material m = materials.get(GearBake.main(f, data));
            if (m != null && m.get(MaterialFacets.FOOD).isPresent())
                load = Math.max(load, DishBake.stateOf(f, m.get(MaterialFacets.FOOD).get()).pathogen());
        }
        float kept = load > 0f ? Math.min(1f, after.pathogen() / load) : 1f;
        float dry = Math.min(1f, after.moisture() / Math.max(0.01f, figures.moisture()));
        GearBuild cooked = build;
        for (Map.Entry<String, List<GearBuild.Fill>> e : build.sockets().entrySet()) {
            List<GearBuild.Fill> out = new ArrayList<>();
            for (GearBuild.Fill f : e.getValue()) {
                Material m = materials.get(GearBake.main(f, data));
                if (m == null || m.get(MaterialFacets.FOOD).isEmpty()) {
                    out.add(f);
                    continue;
                }
                FoodState st = DishBake.stateOf(f, m.get(MaterialFacets.FOOD).get());
                Map<String, Float> state = new java.util.HashMap<>(f.state());
                state.putAll(DishBake.stateOf(new FoodState(1f, st.moisture() * dry, st.pathogen() * kept, st.toxin(), Math.max(st.charred(), after.charred()),
                        st.rot(), 0L, st.tempTu(), st.smoke(), st.salt())));
                out.add(f.withState(state));
            }
            cooked = cooked.with(e.getKey(), out);
        }
        stack.remove(FDataComponents.FOOD_STATE.get());
        assemble(stack, cooked, materials);
    }

    /** Bake again whatever the wear step: its coat changed. */
    public static void rebake(ItemStack stack) {
        GearBuild build = build(stack);
        if (build != null)
            assemble(stack, build, MaterialTable.get().materials());
    }

    /**
     * Whether the stack is a modular item whose wearing part is a metal (it conducts, so it can be plated), or a breaker, whose contacts are metal and
     * take the coat ({@code BreakerBlockEntity.contactFactor} reads it).
     */
    public static boolean platable(ItemStack stack) {
        if (stack.getItem() instanceof io.github.soundgoodizerfan.feedback.machine.breaker.BreakerItem)
            return true;
        Material m = wearMaterial(stack);
        return m != null && m.kind().filter(k -> k == Material.Kind.METAL).isPresent();
    }

    /** The main material of the stack's wearing part, or null. */
    public static Material wearMaterial(ItemStack stack) {
        GearBuild b = build(stack);
        GearType type = b == null ? null : GearData.known().types().get(b.type());
        GearBuild.Fill wear = type == null ? null : b.fill(type.wearing());
        ResourceLocation id = wear == null ? null : GearBake.main(wear, GearData.known());
        return id == null ? null : MaterialTable.get().materials().get(id);
    }

    /** Rebake at the stack's present wear if the step changed, or if it has no figures yet. */
    public static void refresh(ItemStack stack) {
        GearBuild build = build(stack);
        ModularFigures now = figures(stack);
        if (build == null || (now != null && now.step() == stepOf(stack)))
            return;
        Map<ResourceLocation, Material> materials = MaterialTable.get().materials();
        boolean baked = assemble(stack, build, materials);
        // The log line's thread says which side ran it.
        Feedback.LOGGER.info("[refresh] {} to wear step {}: rebaked {}, {} materials", build.type(), stepOf(stack), baked, materials.size());
    }

    /** What {@link #refresh} last looked at on a stack: the step is a function of exactly these, so the same again needs no look. Server thread only. */
    private static final class Seen {
        GearBuild build;
        ModularFigures figures;
        int damage = -1, max = -1, data = -1;
    }

    private static final Map<ItemStack, Seen> SEEN = new java.util.WeakHashMap<>();

    /** Behaviours whose stacks hold nothing but what the bake writes, so a rebake loses nothing: carried gear. Live-state types (a tube's seal, a cell's charge, a dish) are left out. */
    private static final java.util.Set<String> CARRIED = java.util.Set.of("swung", "staff", "armour", "accessory", "glove", "jewel", "ornament",
            "shield", "bow", "crossbow", "ranged", "shears", "hand");

    private static boolean carried(GearBuild build) {
        GearType type = build == null ? null : GearData.known().any(build.type());
        return type != null && CARRIED.contains(type.behaviour());
    }

    /**
     * {@link #refresh} when anything {@link #stepOf} reads has changed since the last tick's look: the build and figures instances (a component
     * is replaced, never edited), the damage and its limit, the gear data. A hit that wears the stack changes its damage, so the
     * next tick still rebakes at once.
     */
    private static void refreshIfChanged(ItemStack stack) {
        GearBuild build = build(stack);
        ModularFigures figures = figures(stack);
        Seen seen = SEEN.computeIfAbsent(stack, k -> new Seen());
        if (seen.build == build && seen.figures == figures && seen.damage == stack.getDamageValue() && seen.max == stack.getMaxDamage()
                && seen.data == GearData.generation())
            return;
        if (seen.data != GearData.generation() && carried(build)) {
            // Figures are a function of build and data: carried gear first seen since gear data loaded (a world load, a join, a /reload) bakes
            // again, so new part data and bake code reach gear made before. Once per stack per load.
            Feedback.LOGGER.debug("[rebake] {} on gear data generation {}", stack.getHoverName().getString(), GearData.generation());
            rebake(stack);
        } else
            refresh(stack);
        seen.build = build(stack);
        seen.figures = figures(stack);
        seen.damage = stack.getDamageValue();
        seen.max = stack.getMaxDamage();
        seen.data = GearData.generation();
    }

    /** What a modular item does each tick in a player's pack: become something if it is nothing, and wear a step. */
    public static void tick(ItemStack stack, Level level) {
        if (level.isClientSide)
            return;
        if (build(stack) == null) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (GearData.get().all().containsKey(id))
                ToolDesigns.starter(id, GearData.get(), MaterialTable.get().materials()).ifPresent(b ->
                        assemble(stack, b, MaterialTable.get().materials()));
            return;
        }
        refreshIfChanged(stack);
        // A dish nobody has read yet starts its clock the first time a pack holds it.
        DishFigures dish = stack.get(FDataComponents.DISH_FIGURES.get());
        FoodState state = stack.get(FDataComponents.FOOD_STATE.get());
        if (dish != null && state != null && state.stamp() <= 0L)
            Cooking.settle(stack, level, io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable.at(level).value());
    }

    /**
     * A dish is eaten as vanilla food (the {@code food} component) with the pot's {@code meal} so {@code BuffEvents}
     * doses its compounds, and it spoils: the baked figures and a {@code FoodState} sit on the stack and
     * {@link Cooking#apply} derives what is eaten from them. A rebake (the finish) keeps the rot, load and clock it
     * had already earned.
     */
    private static void eatable(ItemStack stack, DishBake.Dish d) {
        float seconds = (ModularTuning.DISH_EAT_BASE_SECONDS + ModularTuning.DISH_EAT_SECONDS_PER_LITRE * d.litres()) * (1f - ModularTuning.DISH_EAT_CUT_SCALE * d.cut())
                * (MaterialPerks.of(stack).containsKey(Material.Perk.FEATHERLIGHT) ? ModularTuning.DISH_FEATHER_EAT_SCALE : 1f);
        // Spilling is remembered across a rebake: what was lost from the wettest part stays lost, up to what the overflow allows.
        DishFigures old = stack.get(FDataComponents.DISH_FIGURES.get());
        HostDish host = stack.get(FDataComponents.HOST_DISH.get());
        Map<ResourceLocation, Float> foods = host == null ? Map.of() : DishBake.amounts(build(stack));
        // Another mod's dish was made to be carried: it is overfull only once the player has changed it.
        float overflow = host != null && host.intact(foods) ? 0f : d.overflow();
        float room = Math.min(1f, overflow / FTuning.DISH_PART_MB);
        float spilled = old == null ? 0f : Math.min(old.spilled(), room);
        float hunger = d.hunger(), saturation = d.saturation();
        // Another mod's dish feeds at least what that mod said, for as much of it as is left; a raw lid or a burnt food is the player's doing and counts as it is.
        net.minecraft.world.food.FoodProperties given = host == null || d.state().cook() < 1f ? null : host.food().orElse(null);
        if (given != null) {
            float left = host.left(foods) * (d.charred() >= 1f ? FTuning.FOOD_CHARRED_SCALE : 1f);
            hunger = Math.max(hunger, given.nutrition() * left);
            saturation = Math.max(saturation, given.saturation() * left);
        }
        DishFigures figures = new DishFigures(Math.max(0f, hunger - d.wetHunger() * spilled), Math.max(0f, saturation - d.wetSaturation() * spilled),
                seconds, d.state().moisture(), spilled, overflow, d.seal());
        FoodState s = d.state(), was = stack.get(FDataComponents.FOOD_STATE.get());
        if (was != null)
            s = new FoodState(Math.max(s.cook(), was.cook()), s.moisture(), Math.max(s.pathogen(), was.pathogen()), Math.max(s.toxin(), was.toxin()), s.charred(),
                    Math.max(s.rot(), was.rot()), was.stamp(), was.tempTu(), s.smoke(), s.salt());
        stack.set(FDataComponents.DISH_FIGURES.get(), figures);
        stack.set(FDataComponents.FOOD_STATE.get(), s);
        stack.set(FDataComponents.MEAL.get(), new Meal("dish", d.pathogen(), d.compounds(), d.fat(), d.fibre(), Map.of()));
        Cooking.apply(stack, Cooking.dishEntry(figures), s);
    }

    /** Vanilla's components, from the figures. A broken item gets none of them: it is an empty hand. */
    private static void write(ItemStack stack, GearBuild build, GearType type, ModularFigures f, boolean broken) {
        ItemAttributeModifiers.Builder attrs = ItemAttributeModifiers.builder();
        EquipmentSlotGroup group = EquipmentSlotGroup.bySlot(type.slot());
        // A tool with heads (a hafted tool, a bench tool with a face) swings and hits as a tool does.
        String verb = !type.heads().isEmpty() ? "swung" : type.behaviour();
        switch (verb) {
            case "swung" -> {
                float damage = broken ? 1f : f.get(Fig.DAMAGE);
                float speed = broken ? 4f : f.get(Fig.ATTACK_SPEED);
                attrs.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(DAMAGE_ID, damage - 1, AttributeModifier.Operation.ADD_VALUE), group);
                attrs.add(Attributes.ATTACK_SPEED, new AttributeModifier(SPEED_ID, speed - 4, AttributeModifier.Operation.ADD_VALUE), group);
                if (!broken && f.get(Fig.REACH) > 0)
                    attrs.add(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(REACH_ID, f.get(Fig.REACH), AttributeModifier.Operation.ADD_VALUE), group);
            }
            case "shears" -> {
                if (!broken && f.get(Fig.REACH) > 0)
                    attrs.add(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(REACH_ID, f.get(Fig.REACH), AttributeModifier.Operation.ADD_VALUE), group);
            }
            case "armour" -> {
                ResourceLocation id = Feedback.id("modular_armour_" + type.slot().getName());
                if (!broken) {
                    attrs.add(Attributes.ARMOR, new AttributeModifier(id, f.get(Fig.ARMOUR), AttributeModifier.Operation.ADD_VALUE), group);
                    attrs.add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, f.get(Fig.ARMOUR_TOUGHNESS), AttributeModifier.Operation.ADD_VALUE), group);
                    attrs.add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(id, f.get(Fig.KNOCKBACK_RESISTANCE), AttributeModifier.Operation.ADD_VALUE), group);
                }
                GearBuild.Fill plate = build.fill(type.wearing());
                if (plate != null)
                    stack.set(DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(MaterialColors.of(plate), false));
            }
            default -> { }
        }
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, attrs.build());
        if (type.behaviour().equals("glove")) {
            // a glove grants what its parts lend, an exo glove the casts its modules give too (the palm mount's volley and ripple)
            List<ResourceLocation> suit = new ArrayList<>();
            if (!broken && f.get(ModularFigures.Fig.SUIT_SLOTS) > 0f)
                suit.addAll(io.github.soundgoodizerfan.feedback.suit.SuitCasts.glove(f));
            if (!broken)
                suit.addAll(partGrants(build, f));
            if (suit.isEmpty())
                stack.remove(FDataComponents.GRANTS.get());
            else
                stack.set(FDataComponents.GRANTS.get(), suit);
        }
        if (type.behaviour().equals("armour")) {
            // armour grants what its parts lend, an exo piece the casts its modules give too, while whole
            List<ResourceLocation> suit = new ArrayList<>();
            if (!broken) {
                suit.addAll(io.github.soundgoodizerfan.feedback.suit.SuitCasts.grantsOf(f, type.slot()));
                suit.addAll(partGrants(build, f));
            }
            if (suit.isEmpty())
                stack.remove(FDataComponents.GRANTS.get());
            else
                stack.set(FDataComponents.GRANTS.get(), suit);
        }
        if (type.behaviour().equals("accessory") && f.get(ModularFigures.Fig.SUIT_SLOTS) > 0f) {
            // a curio with module slots (the exo bracer) grants its modules' casts while whole
            List<ResourceLocation> wrist = broken ? new ArrayList<>() : new ArrayList<>(io.github.soundgoodizerfan.feedback.suit.SuitCasts.wrist(f));
            // a seated Targeting blob gives Mark and Fire, switched on or not: the cast itself asks the bracer
            if (!broken && io.github.soundgoodizerfan.feedback.suit.WristBlobs.seats(build, io.github.soundgoodizerfan.feedback.suit.WristBlobs.TARGETING))
                wrist.add(Feedback.id("mark_and_fire"));
            if (!broken)
                partGrants(build, f).stream().filter(g -> !wrist.contains(g)).forEach(wrist::add);
            if (wrist.isEmpty())
                stack.remove(FDataComponents.GRANTS.get());
            else
                stack.set(FDataComponents.GRANTS.get(), wrist);
        } else if (List.of("accessory", "jewel", "ornament").contains(type.behaviour()))
            grants(stack, build, type, f, broken);
        Tool tool = broken ? null : tool(build, type, f);
        if (tool == null)
            stack.remove(DataComponents.TOOL);
        else
            stack.set(DataComponents.TOOL, tool);
        io.github.soundgoodizerfan.feedback.compat.occultism.OccultismGear.apply(stack, build, tool != null);
        io.github.soundgoodizerfan.feedback.compat.irons.IronsGear.apply(stack, build);
    }

    /**
     * The techniques the build's parts give: those a part or its variant names in its data ({@code GearPart#grants}: a bracer's fitting, hobnails,
     * a claw plate), and Size Up from a worn lens that magnifies enough to read a creature by.
     */
    private static List<ResourceLocation> partGrants(GearBuild build, ModularFigures f) {
        GearData data = GearData.known();
        List<ResourceLocation> out = new ArrayList<>();
        for (GearBuild.Fill fill : build.fills()) {
            var part = data.parts().get(fill.part());
            if (part == null)
                continue;
            out.addAll(part.grants());
            part.variant(fill.variant()).ifPresent(v -> out.addAll(v.grants()));
        }
        GearType type = data.types().get(build.type());
        if (type != null && type.behaviour().equals("accessory")
                && f.get(Fig.MAGNIFICATION) >= io.github.soundgoodizerfan.feedback.modular.bake.CurioTuning.SPECTACLE_SIZE_UP)
            out.add(Feedback.id(io.github.soundgoodizerfan.feedback.combat.skill.SkillKey.SIZE_UP));
        return out.stream().distinct().toList();
    }

    /** The techniques {@code stack}'s own parts lend its wearer, and not those a module, a blob, a stone or a relic gives; none while it is broken. */
    public static List<ResourceLocation> lends(ItemStack stack) {
        GearBuild build = build(stack);
        ModularFigures f = build == null || broken(stack) ? null : figures(stack);
        return f == null ? List.of() : partGrants(build, f);
    }

    /** A tooltip line for a technique a piece grants: what it does where it has a line of its own, else the skill's name. */
    public static net.minecraft.network.chat.Component grantLine(ResourceLocation id) {
        String key = "technique." + id.getNamespace() + "." + id.getPath();
        if (!net.minecraft.locale.Language.getInstance().has(key))
            key = "skill.feedback.move." + id.getPath();
        return net.minecraft.network.chat.Component.translatable("item.feedback.gear.grants", net.minecraft.network.chat.Component.translatable(key))
                .withStyle(net.minecraft.ChatFormatting.GOLD);
    }

    /** The techniques a curio grants: its relic parts', its jewel's cast, a deflector's and, while it is whole, its parts'. */
    private static void grants(ItemStack stack, GearBuild build, GearType type, ModularFigures f, boolean broken) {
        GearData data = GearData.known();
        List<ResourceLocation> out = new ArrayList<>(build.fills().stream().map(fill -> MaterialTable.get().materials().get(GearBake.main(fill, data)))
                .filter(java.util.Objects::nonNull).flatMap(m -> m.get(MaterialFacets.RELIC).stream()).flatMap(r -> r.grants().stream()).distinct().toList());
        // a ring or bangle whose stone is attuned grants the cast of it
        for (ResourceLocation cast : io.github.soundgoodizerfan.feedback.combat.cast.JewelCasts.grantsOf(build))
            if (!out.contains(cast))
                out.add(cast);
        // a shell shaped as a deflector turns spells, whatever it is made of
        GearBuild.Fill main = build.fill(type.primary());
        if (main != null && GearHead.params(main, data).getOrDefault("deflect", 0f) > 0f
                && !out.contains(io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning.MAGIC_DEFLECT))
            out.add(io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning.MAGIC_DEFLECT);
        if (!broken)
            partGrants(build, f).stream().filter(g -> !out.contains(g)).forEach(out::add);
        if (out.isEmpty())
            stack.remove(FDataComponents.GRANTS.get());
        else
            stack.set(FDataComponents.GRANTS.get(), out);
    }

    /** What it digs: the class gates its edge fails, then the tags it mines at its figure. */
    private static Tool tool(GearBuild build, GearType type, ModularFigures f) {
        if (type.behaviour().equals("shears")) {
            // The vanilla rules' speeds, scaled by the pair: cobweb and vines (first and last rule) are fine work, wool and leaves coarse.
            List<Tool.Rule> vanilla = net.minecraft.world.item.ShearsItem.createToolProperties().rules();
            List<Tool.Rule> scaled = new ArrayList<>();
            for (int i = 0; i < vanilla.size(); i++) {
                Tool.Rule r = vanilla.get(i);
                float k = f.get(i == 0 || i == vanilla.size() - 1 ? Fig.CLIP_FINE : Fig.CLIP);
                scaled.add(new Tool.Rule(r.blocks(), r.speed().map(v -> v * k), r.correctForDrops()));
            }
            return new Tool(scaled, 1f, 1);
        }
        GearData data = GearData.known();
        List<GearHead> heads = GearHead.of(build, data);
        if (heads.isEmpty())
            return null;
        // A head shaped to dig nothing (a war pick) is a weapon and no tool: it takes the hand's rules.
        GearBuild.Fill front = build.fill(heads.get(0).socket());
        if (heads.size() == 1 && front != null && GearHead.params(front, data).getOrDefault("digs", 1f) <= 0f)
            return null;
        // Each head digs its own tags at its own speed (the better one where both dig a tag). What
        // drops is gated by the head that digs stone, the only blocks the classes name.
        Map<ResourceLocation, Float> speed = new java.util.LinkedHashMap<>();
        float hardness = f.get(Fig.HARDNESS);
        float toughness = f.get(Fig.EDGE_TOUGHNESS);
        for (int i = 0; i < heads.size(); i++)
            for (GearHead.Mine m : heads.get(i).mines())
                speed.merge(m.tag(), headFigure(f, i, Fig.DIG_SPEED) * m.factor(), Math::max);
        for (int i = heads.size() - 1; i >= 0; i--)
            if (heads.get(i).mines().stream().anyMatch(m -> m.tag().getPath().equals("mineable/pickaxe"))) {
                hardness = headFigure(f, i, Fig.HARDNESS);
                toughness = headFigure(f, i, Fig.EDGE_TOUGHNESS);
            }
        // A versatile material's part digs every tool's blocks at the best speed the tool has anywhere; the classes below still gate what drops.
        if (!speed.isEmpty() && build.fills().stream().anyMatch(p -> {
            Material m = MaterialTable.get().materials().get(GearBake.main(p, data));
            return m != null && m.get(MaterialFacets.PERKS).containsKey(Material.Perk.VERSATILE);
        })) {
            float best = speed.values().stream().max(Float::compare).get();
            for (String mined : List.of("pickaxe", "axe", "shovel", "hoe"))
                speed.merge(ResourceLocation.withDefaultNamespace("mineable/" + mined), best, Math::max);
        }
        List<Tool.Rule> rules = new ArrayList<>();
        // The class of block the edge takes drops: see ModularTuning.harvestClass (a brittle edge is hard enough for the iron class and shatters on it).
        int tier = ModularTuning.harvestClass(hardness, toughness);
        if (tier < 3)
            rules.add(Tool.Rule.deniesDrops(blocks("minecraft:needs_diamond_tool")));
        if (tier < 2)
            rules.add(Tool.Rule.deniesDrops(blocks("minecraft:needs_iron_tool")));
        if (tier < 1)
            rules.add(Tool.Rule.deniesDrops(blocks("minecraft:needs_stone_tool")));
        speed.forEach((tag, v) -> rules.add(Tool.Rule.minesAndDrops(TagKey.create(Registries.BLOCK, tag), v)));
        // A blade head cuts webs and bamboo as a sword does, whatever else the tool has on its other heads.
        boolean blade = heads.stream().anyMatch(h -> h.family().equals("blade"));
        if (blade)
            rules.addAll(net.minecraft.world.item.SwordItem.createToolProperties().rules());
        if (speed.isEmpty() && rules.stream().noneMatch(r -> r.speed().isPresent()))
            return blade ? new Tool(rules, 1f, 1) : null;
        return new Tool(rules, 1f, 1);
    }

    /** A figure of head {@code index}: the second and third heads have figures of their own. */
    private static float headFigure(ModularFigures f, int index, Fig fig) {
        if (index == 0)
            return f.get(fig);
        if (index == 2)
            return f.get(switch (fig) {
                case DIG_SPEED -> Fig.DIG_SPEED_THIRD;
                case HARDNESS -> Fig.HARDNESS_THIRD;
                default -> Fig.EDGE_TOUGHNESS_THIRD;
            });
        return f.get(switch (fig) {
            case DIG_SPEED -> Fig.DIG_SPEED_OFF;
            case HARDNESS -> Fig.HARDNESS_OFF;
            default -> Fig.EDGE_TOUGHNESS_OFF;
        });
    }

    private static TagKey<Block> blocks(String id) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.parse(id));
    }

    // --- hooks the item classes forward --------------------------------------------------------

    /**
     * The volume the piece is, in mB: its baked mass over its wearing part's density (the handle or lining
     * is counted as that metal too -- close enough to size a cathode by, not a figure to show).
     */
    public static float volumeMb(ItemStack stack) {
        ModularFigures f = figures(stack);
        Material m = wearMaterial(stack);
        return f == null || m == null || m.density().muPerMb() <= 0f ? 0f : f.get(Fig.MASS) / m.density().muPerMb();
    }

    /**
     * {@code part} with {@code coat} fired onto it (enamel in a kiln): a whole coat of the row's metal, replacing any
     * coat of another metal and restoring a chipped one of the same. A stack that cannot be plated comes back as it
     * went in -- the frit is spent either way.
     */
    public static ItemStack fired(ItemStack part, Dip.Coat coat) {
        if (!platable(part))
            return part;
        ItemStack out = part.copy();
        float thickness = coat.thickness();
        // A carbon coat on a body that takes carbon into solution grows thin: what dissolves into the metal is not on its face.
        Material body = coat.carbon() ? wearMaterial(part) : null;
        if (body != null)
            thickness *= 1f - ModularTuning.CVD_DISSOLVED_SHARE * ModularBake.carbonSolubility(body, MaterialTable.get().materials());
        out.set(FDataComponents.PLATING.get(), new Plating(coat.metal(), thickness,
                thickness < FTuning.PLATING_POROUS_BELOW_QU ? Plating.Quality.POROUS : Plating.Quality.SOUND));
        rebake(out);
        return out;
    }

    /**
     * A blow of {@code strain} on the piece: a coat of a brittle material (its toughness under {@link ModularBake#fracture})
     * past the strain it takes loses a share of what is left by how far past. Impact only, never time.
     */
    public static void struck(ItemStack stack, float strain) {
        Plating coat = stack.get(FDataComponents.PLATING.get());
        Material m = coat == null || coat.intact() <= 0f ? null : MaterialTable.get().materials().get(coat.metal());
        if (m == null)
            return;
        float limit = ModularBake.coatChipStrain(m);
        if (strain <= limit)
            return;
        stack.set(FDataComponents.PLATING.get(), coat.withIntact(coat.intact() - ModularTuning.COAT_CHIP_SHARE * strain / limit));
        rebake(stack);
    }

    /**
     * A coat of a material that is not a metal (diamond, enamel) burns off a piece taken hot into the air: past its own oxidation temperature
     * the coat is gone. A metal coat grows a protective oxide instead and stays; nothing happens in a sealed vessel (the callers say so).
     */
    public static void coatBurn(ItemStack stack, float tu) {
        Plating coat = stack.get(FDataComponents.PLATING.get());
        Material m = coat == null ? null : MaterialTable.get().materials().get(coat.metal());
        if (m == null || m.kind().filter(k -> k == Material.Kind.METAL).isPresent()
                || m.thermal().oxidationTemperature().filter(t -> tu >= t.value()).isEmpty())
            return;
        stack.remove(FDataComponents.PLATING.get());
        rebake(stack);
    }

    /** The share of the heat from a source at {@code sourceTu} the piece's coat keeps out: none if the coat would melt in it. */
    public static float coatShield(ItemStack stack, float sourceTu) {
        Plating coat = stack.get(FDataComponents.PLATING.get());
        Material m = coat == null ? null : MaterialTable.get().materials().get(coat.metal());
        if (m == null || m.thermal().meltingPoint().map(t -> t.value() <= sourceTu).orElse(true))
            return 0f;
        return ModularTuning.COAT_HEAT_SHIELD * ModularBake.coatHold(coat);
    }

    /**
     * A hot dip that overran: {@code over} Qu of coat past what holds. Each {@link ModularTuning#HOT_DIP_FLAW_PER_QU} of it is a
     * flaw on the wearing part (the intermetallic layer grows brittle: a share of toughness and, by it, durability, as
     * forging flaws cost); past {@link ModularTuning#HOT_DIP_DISSOLVE_ABOVE_QU} the bath also eats the part, thinning it by
     * {@link ModularTuning#HOT_DIP_DISSOLVE_WORK} a dip until it is scrap. Returns what is left to hand back, rebaked.
     */
    public static ItemStack overrun(ItemStack piece, float over) {
        GearBuild b = build(piece);
        GearType type = b == null ? null : GearData.get().types().get(b.type());
        GearBuild.Fill wear = type == null ? null : b.fill(type.wearing());
        if (wear == null || over <= 0f)
            return piece;
        int flaw = Math.max(wear.flaw(), Math.min(ForgeRhythm.MAX_FLAW, (int) Math.ceil(over / ModularTuning.HOT_DIP_FLAW_PER_QU)));
        float work = wear.work();
        if (over > ModularTuning.HOT_DIP_DISSOLVE_ABOVE_QU)
            work += ModularTuning.HOT_DIP_DISSOLVE_WORK;
        if (work >= ModularTuning.HOT_DIP_SCRAP_WORK) {
            Material m = MaterialTable.get().materials().get(GearBake.main(wear, GearData.get()));
            return new ItemStack(io.github.soundgoodizerfan.feedback.process.Failure.item(
                    m == null ? Material.Kind.METAL : m.kind().orElse(Material.Kind.METAL)));
        }
        List<GearBuild.Fill> worn = new ArrayList<>(b.sockets().get(type.wearing()));
        worn.set(0, wear.withFlaw(flaw).withWork(work));
        piece.set(FModular.BUILD.get(), b.with(type.wearing(), worn));
        rebake(piece);
        return piece;
    }

    /**
     * The durability a hit takes from a plate beyond its wear, when the hit is bigger than the plate's toughness holds: a brittle plate (toughness
     * small against its hardness: gems, cast iron) cracks, taking a chunk of its whole durability that grows with how far the hit passes what it
     * holds; a tough plate never does. {@code wear} is what vanilla charges the piece for the hit ({@code ARMOUR_DAMAGE_PER_WEAR} damage a point).
     */
    public static int shatter(float toughness, float hardness, int maxDamage, int wear) {
        float hit = wear * ModularTuning.ARMOUR_DAMAGE_PER_WEAR;
        float hold = Math.max(0.01f, toughness) * ModularTuning.SHATTER_HOLD_PER_TOUGHNESS;
        if (hit <= hold)
            return 0;
        float brittle = 1f - io.github.soundgoodizerfan.feedback.modular.bake.ModularBake.fracture(toughness, hardness);
        float over = Math.min(1f, (hit - hold) / hold);
        return (int) Math.ceil(maxDamage * ModularTuning.SHATTER_CHUNK * brittle * over);
    }

    /** {@link #shatter(float, float, int, int)} for a worn plate stack, from the plate's own figures. */
    public static int shatter(ItemStack stack, int wear) {
        ModularFigures f = figures(stack);
        return f == null ? 0 : shatter(f.get(Fig.EDGE_TOUGHNESS), f.get(Fig.HARDNESS), stack.getMaxDamage(), wear);
    }

    /** Never lets a hit spend the last point: broken, not destroyed. */
    public static int cap(ItemStack stack, int amount) {
        return Math.max(0, Math.min(WardKinds.soak(stack, amount), stack.getMaxDamage() - 1 - stack.getDamageValue()));
    }

    /**
     * The hardest block, in block-hardness terms, that an edge of {@code toughness} cuts without chipping: a block's strain on the edge is
     * its hardness times {@code CHIP_STRAIN_PER_HARDNESS} times the edge's chip, and the edge takes {@code toughness * CHIP_SLACK} of it.
     * {@link #misuse} chips past it and the Blueprint Table prints it, so the figure the player reads is the rule that acts. A brittle edge (toughness
     * small against its hardness, {@code ModularBake.fracture}) holds only a share of that, down to {@code BRITTLE_CHIP_FLOOR}: brittleness is paid in chipping, not in wear.
     */
    public static float cleanHardness(float toughness, float hardness, io.github.soundgoodizerfan.feedback.modular.bench.Edge edge) {
        float keeps = Math.max(ModularTuning.BRITTLE_CHIP_FLOOR, io.github.soundgoodizerfan.feedback.modular.bake.ModularBake.fracture(toughness, hardness));
        return Math.max(0.01f, toughness) * keeps * ModularTuning.CHIP_SLACK / (ModularTuning.CHIP_STRAIN_PER_HARDNESS * edge.chip());
    }

    /**
     * What breaking a block costs beyond the point vanilla charges, and why: an edge on something
     * harder than it can take chips, and a head heavier than its joint carries works loose. Force
     * that cannot go into the work goes into the tool (philosophy, wear rule), and each reason is
     * its own, so a worn tool says what was done to it.
     */
    public static int misuse(ItemStack stack, Level level, BlockState state, net.minecraft.core.BlockPos pos) {
        ModularFigures f = figures(stack);
        GearBuild b = build(stack);
        if (f == null || b == null)
            return 0;
        int extra = 0;
        float hardness = state.getDestroySpeed(level, pos);
        List<GearHead> heads = GearHead.of(b, GearData.known());
        int index = 0;
        for (int i = 0; i < heads.size(); i++)
            if (heads.get(i).digs(state)) {
                index = i;
                break;
            }
        float clean = cleanHardness(headFigure(f, index, Fig.EDGE_TOUGHNESS), headFigure(f, index, Fig.HARDNESS), b.edge());
        if (hardness > clean)
            extra += Math.min(ModularTuning.CHIP_MAX, (int) (hardness / clean));
        if (f.get(Fig.JOINT) > 1 && level.random.nextFloat() < f.get(Fig.JOINT) - 1)
            extra++;
        return extra;
    }

    /**
     * A tool used wet, or a plate struck while its wearer is wet ({@link ModularArmor#damageItem}), gives up a
     * point to rust now and then, by how little its metal and coat resist water. Water and misuse, never time.
     */
    public static int rust(ItemStack stack, LivingEntity miner) {
        ModularFigures f = figures(stack);
        return f != null && miner.isInWaterOrRain()
                && miner.getRandom().nextFloat() < ModularTuning.CORRODE_CHANCE * (1f - f.get(Fig.CORROSION)) ? 1 : 0;
    }

    /**
     * An item used wet (a bow loosed, a blow stopped on a shield, a pot stirred, a punch, a cut at the bench) in rain or water gives up
     * a point to rust now and then, by how little its metal and coat resist water: the same {@link #rust} chance a mined block rolls,
     * so every use of a thing reads the one rule and {@code corrosion} acts wherever the thing is used. Server side only.
     */
    public static void wetUse(ItemStack stack, LivingEntity user) {
        if (user.level() instanceof net.minecraft.server.level.ServerLevel server && !stack.isEmpty() && rust(stack, user) > 0)
            stack.hurtAndBreak(1, server, user, item -> { });
    }

    /** The extra wear to charge for a block mined. */
    public static void mined(ItemStack stack, Level level, BlockState state, net.minecraft.core.BlockPos pos, LivingEntity miner) {
        if (level.isClientSide || state.getDestroySpeed(level, pos) == 0f)
            return;
        struck(stack, state.getDestroySpeed(level, pos) * ModularTuning.CHIP_STRAIN_PER_HARDNESS);
        int extra = misuse(stack, level, state, pos) + rust(stack, miner);
        if (extra > 0)
            stack.hurtAndBreak(extra, miner, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
    }

    /** Whether the stack has an edge to grind: a melee head or a blade. */
    public static boolean edged(ItemStack stack) {
        GearBuild b = build(stack);
        GearType type = b == null ? null : GearData.known().types().get(b.type());
        return type != null && type.edged();
    }

    /**
     * Grind the edge one choice on and bake again, at a grindstone only ({@link ModularEvents}): it
     * costs {@link ModularTuning#GRIND_COST} points, never the last one. Returns the new edge, or
     * null if the stack has none.
     */
    public static Edge grind(ItemStack stack, LivingEntity grinder) {
        if (!edged(stack))
            return null;
        GearBuild b = build(stack).withEdge(build(stack).edge().step(1));
        if (!assemble(stack, b, MaterialTable.get().materials()))
            return null;
        stack.hurtAndBreak(cap(stack, ModularTuning.GRIND_COST), grinder, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        return b.edge();
    }

    /** A bow's or crossbow's launch speed, scaled by what its limbs and string make of it. */
    public static float launch(ItemStack weapon, float velocity) {
        ModularFigures f = figures(weapon);
        return f == null || f.get(Fig.VELOCITY) <= 0 || broken(weapon) ? velocity : velocity * f.get(Fig.VELOCITY);
    }

    /** Limbs stronger than the string holds strain it a little each shot: misuse, and the cost says which. */
    public static void strain(ItemStack weapon, LivingEntity shooter, net.minecraft.world.InteractionHand hand) {
        ModularFigures f = figures(weapon);
        if (f != null && f.get(Fig.JOINT) > 1 && shooter.getRandom().nextFloat() < f.get(Fig.JOINT) - 1)
            weapon.hurtAndBreak(1, shooter, net.minecraft.world.entity.LivingEntity.getSlotForHand(hand));
        wetUse(weapon, shooter);
    }

    /** Ticks to draw: the figure, or vanilla's twenty for an item with none. */
    public static float drawTicks(ItemStack weapon) {
        ModularFigures f = figures(weapon);
        return f == null || f.get(Fig.DRAW) <= 0 ? ModularTuning.DRAW_REFERENCE_TICKS : f.get(Fig.DRAW);
    }

    /** "Iron Pickaxe": the main part's material and the type, as vanilla named its own. */
    public static Component name(ItemStack stack, Component typeName) {
        return io.github.soundgoodizerfan.feedback.combat.hit.KillCounter.ranked(stack, plainName(stack, typeName));
    }

    private static Component plainName(ItemStack stack, Component typeName) {
        ResourceLocation skin = Skins.of(stack);
        if (skin != null)
            return Skins.name(skin);
        GearBuild b = build(stack);
        if (b == null)
            return typeName;
        GearData data = GearData.known();
        GearType type = data.types().get(b.type());
        if (type == null)
            return typeName;
        if (!type.heads().isEmpty())
            return headedName(b, type, data, typeName);
        GearBuild.Fill main = b.fill(type.primary());
        if (main == null)
            return typeName;
        if (BuildNames.names(type)) {
            Optional<Component> built = BuildNames.of(b, type, typeName);
            if (built.isPresent())
                return built.get();
        }
        GearPart part = data.parts().get(main.part());
        if (part != null && !main.variant().isEmpty() && !part.variants().isEmpty() && !main.variant().equals(part.variants().get(0).name()))
            typeName = Component.translatable("modular.feedback.archetype." + main.variant());
        return materialName(b, type, data, GearBake.main(main, data), typeName);
    }

    /** "Iron Sword", or with a set piece "Iron Sword with a Steel Tip". */
    private static Component materialName(GearBuild b, GearType type, GearData data, ResourceLocation main, Component noun) {
        Component material = main == null ? Component.empty() : Material.name(main);
        for (Map.Entry<String, GearType.Socket> e : type.sockets().entrySet()) {
            GearBuild.Fill f = b.fill(e.getKey());
            if (f != null && GearBake.carry(e.getValue().carry()).has("set")) {
                ResourceLocation m = GearBake.main(f, data);
                return Component.translatable("item.feedback.modular_name." + e.getKey(),
                        Material.name(m), material, noun);
            }
        }
        return Component.translatable("item.feedback.modular_name", material, noun);
    }

    /**
     * A tool with heads is named by what it does (spec 3): the player's own name is the blueprint's, else a designation whose rule holds of the front
     * head (a hatchet, a claymore), else its material and the front head's noun; two or more heads are named by the pair ({@link #twinName}).
     */
    public static Component headedName(GearBuild b, GearType type, GearData data, Component typeName) {
        List<GearHead> heads = GearHead.of(b, data);
        if (heads.isEmpty())
            return typeName;
        GearBuild.Fill front = b.fill(heads.get(0).socket());
        Component noun = Component.translatable("modular.feedback.head." + heads.get(0).kind());
        if (heads.size() == 1) {
            Optional<Component> built = BuildNames.of(b, type, noun);
            if (built.isPresent())
                return built.get();
        } else
            noun = twinName(heads, type, noun);
        return materialName(b, type, data, GearBake.main(front, data), noun);
    }

    /** A twin-headed tool by its pair of heads: the pair's own name if the type gives one (a mattock), else "Pick-Axe". */
    private static Component twinName(List<GearHead> heads, GearType type, Component fallback) {
        List<String> kinds = heads.stream().map(GearHead::kind).toList();
        if (kinds.size() < 2)
            return fallback;
        List<String> sorted = kinds.stream().sorted().toList();
        com.google.gson.JsonObject names = type.carried().has("names") ? type.carried().getAsJsonObject("names") : new com.google.gson.JsonObject();
        com.google.gson.JsonObject combos = names.has("combos") ? names.getAsJsonObject("combos") : new com.google.gson.JsonObject();
        String key = sorted.get(0) + "+" + sorted.get(1);
        if (combos.has(key))
            return Component.translatable("modular.feedback.combo." + combos.get(key).getAsString());
        return Component.translatable("modular.feedback.combo.pair",
                Component.translatable("modular.feedback.head." + kinds.get(0)),
                Component.translatable("modular.feedback.head." + kinds.get(1)));
    }

    public static Item.Properties properties() {
        return new Item.Properties().durability(250);
    }
}
