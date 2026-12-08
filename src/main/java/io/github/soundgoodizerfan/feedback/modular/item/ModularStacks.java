// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.item;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.modular.attunement.WardKinds;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign.Part;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.item.Meal;
import io.github.soundgoodizerfan.feedback.process.Cooking;
import io.github.soundgoodizerfan.feedback.process.Dip;
import io.github.soundgoodizerfan.feedback.process.Plating;
import io.github.soundgoodizerfan.feedback.process.DishFigures;
import io.github.soundgoodizerfan.feedback.process.FoodState;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.Measures;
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
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularFaces;
import io.github.soundgoodizerfan.feedback.modular.type.ModularFit;
import io.github.soundgoodizerfan.feedback.modular.type.ModularHeads;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;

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
 * Everything a modular item does to its own stack: make one from a design, rebake it when it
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

    public static ModularDesign design(ItemStack stack) {
        return stack.get(FModular.DESIGN.get());
    }

    public static ModularFigures figures(ItemStack stack) {
        return stack.get(FModular.FIGURES.get());
    }

    /** Whether the stack is spent: one point from its limit, where it stops. */
    public static boolean broken(ItemStack stack) {
        // a rigid or pliant cast holds a worn piece to its work for a while
        if (io.github.soundgoodizerfan.feedback.combat.cast.JewelCasts.marked(stack, "held"))
            return false;
        // A hafted tool is spent only when every face is: the bar shows its most worn face, which may be one of several that still work.
        ModularDesign d = design(stack);
        if (d != null && ModularFaces.hafted(d))
            return ModularFaces.allSpent(d);
        // A pliant part bends instead: it stays at its last point, heavily worn, and goes on working until repaired.
        return spent(stack) && bend(stack) >= 0;
    }

    private static boolean spent(ItemStack stack) {
        return stack.isDamageableItem() && stack.getDamageValue() >= stack.getMaxDamage() - 1;
    }

    /** Written levels of Rigid across the parts (positive: wear never weakens it before it is spent) against Pliant (negative: it weakens early and bends rather than breaks). */
    public static int bend(ItemStack stack) {
        ModularDesign d = design(stack);
        if (d == null)
            return 0;
        float n = 0f;
        for (ModularDesign.Part part : d.parts())
            n += part.measures().attuned().getOrDefault("attuned.rigid", 0f);
        return n > 0f ? 1 : n < 0f ? -1 : 0;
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
    public static boolean assemble(ItemStack stack, ModularDesign design, Map<ResourceLocation, Material> materials,
                                   Map<ResourceLocation, ModularType> types) {
        ModularType base = types.get(design.type());
        if (base == null)
            return false;
        ModularType type = ModularFaces.view(base, design);
        int step = stepOf(stack);
        Optional<ModularFigures> baked = ModularBake.bake(design, type, materials, step, stack.get(FDataComponents.PLATING.get()));
        if (baked.isEmpty())
            return false;
        // A swapped plug is a new one; the plug's wear stays while any other part is reworked.
        ModularDesign before = design(stack);
        if (type.family() == ModularType.Family.ENGINE && (before == null || !java.util.Objects.equals(before.part(ModularBake.ENGINE_PLUG), design.part(ModularBake.ENGINE_PLUG))))
            stack.remove(io.github.soundgoodizerfan.feedback.registry.FVehicles.PLUG_WEAR.get());
        stack.set(FModular.DESIGN.get(), design);
        // Fire resistant only if its lowest-melting part survives lava (the way a plain material's items are, FormItems).
        if (!design.parts().isEmpty() && design.parts().stream().allMatch(p -> {
            Material pm = materials.get(p.material());
            return pm != null && pm.survivesLava();
        }))
            stack.set(net.minecraft.core.component.DataComponents.FIRE_RESISTANT, net.minecraft.util.Unit.INSTANCE);
        else
            stack.remove(net.minecraft.core.component.DataComponents.FIRE_RESISTANT);
        baked = Optional.of(ModularFit.adjust(baked.get(), ModularFit.of(stack)));
        stack.set(FModular.FIGURES.get(), baked.get());
        ModularAssembly.keepCredit(stack, design, type, materials);
        // A gun's wear is its bore's (GunCondition), not a bar of uses; a head's is TOOL_CONDITION, worn by the machine.
        if (type.family() != ModularType.Family.GUN && type.family() != ModularType.Family.CHARGE
                && type.family() != ModularType.Family.HEAD && type.family() != ModularType.Family.DISH
                && type.family() != ModularType.Family.VESSEL && type.family() != ModularType.Family.CELL
                && type.family() != ModularType.Family.MACHINE && type.family() != ModularType.Family.BELT
                && type.family() != ModularType.Family.ENGINE && type.family() != ModularType.Family.GEARBOX
                && type.family() != ModularType.Family.PROPELLER && type.family() != ModularType.Family.SUIT_MODULE
                && type.family() != ModularType.Family.PRESSURE && type.family() != ModularType.Family.BLOCK
                && type.family() != ModularType.Family.TUBE && type.family() != ModularType.Family.ELEMENT) {
            stack.set(DataComponents.MAX_DAMAGE, (int) baked.get().get(Fig.DURABILITY));
            stack.set(DataComponents.DAMAGE, Math.min(stack.getDamageValue(), stack.getMaxDamage() - 1));
        }
        write(stack, design, type, baked.get(), broken(stack));
        // An assembly survives lava only as far as its lowest-melting part does.
        boolean fireproof = !design.parts().isEmpty() && design.parts().stream().map(p -> materials.get(p.material()))
                .filter(java.util.Objects::nonNull).allMatch(Material::survivesLava);
        if (fireproof)
            stack.set(DataComponents.FIRE_RESISTANT, net.minecraft.util.Unit.INSTANCE);
        else
            stack.remove(DataComponents.FIRE_RESISTANT);
        if (type.family() == ModularType.Family.VESSEL)
            ModularBake.xpStore(design, type, materials, stack.get(FDataComponents.XP_STORE.get()))
                    .ifPresent(s -> stack.set(FDataComponents.XP_STORE.get(), s));
        if (type.family() == ModularType.Family.CELL)
            ModularBake.cell(design, type, materials).ifPresent(c -> batteryState(stack, c));
        if (type.family() == ModularType.Family.MACHINE)
            ModularBake.machine(design, type, materials).ifPresent(m -> machineState(stack, m));
        if (type.family() == ModularType.Family.BLOCK)
            BlockFigures.of(design, type, materials).ifPresent(t -> {
                // A rebake keeps the wear a pressure shell has taken.
                net.minecraft.nbt.CompoundTag old = stack.get(FDataComponents.BLOCK_FIGURES.get());
                if (old != null && old.contains("Condition"))
                    t.putFloat("Condition", old.getFloat("Condition"));
                stack.set(FDataComponents.BLOCK_FIGURES.get(), t);
            });
        // A tube opened or rebuilt is no longer sealed: its figures were the old parts' and its vacuum is gone.
        if (type.family() == ModularType.Family.TUBE && (before == null || !before.equals(design)))
            stack.remove(FDataComponents.TUBE.get());
        if (type.family() == ModularType.Family.ELEMENT) {
            var element = io.github.soundgoodizerfan.feedback.modular.bake.ElementDesign.of(design, type, materials);
            if (element.isPresent())
                stack.set(FDataComponents.ELEMENT.get(), element.get());
            else
                stack.remove(FDataComponents.ELEMENT.get());
        }
        if (type.family() == ModularType.Family.PRESSURE)
            ModularBake.tank(design, type, materials).ifPresent(v -> {
                net.minecraft.nbt.CompoundTag tag = stack.getOrDefault(FDataComponents.PRESSURE_VESSEL.get(), new net.minecraft.nbt.CompoundTag()).copy();
                tag.putFloat("Volume", v.volumeMb());
                tag.putFloat("Danger", v.dangerPu());
                tag.putFloat("Critical", v.criticalPu());
                tag.putFloat("Mass", v.mass());
                tag.putFloat("Relief", v.reliefMb());
                stack.set(FDataComponents.PRESSURE_VESSEL.get(), tag);
            });
        if (type.family() == ModularType.Family.ENGINE)
            ModularBake.engine(design, type, materials).ifPresent(e -> stack.set(io.github.soundgoodizerfan.feedback.registry.FVehicles.ENGINE_DESIGN.get(), e));
        if (type.family() == ModularType.Family.PROPELLER)
            ModularBake.propeller(design, type, materials).ifPresent(p -> stack.set(io.github.soundgoodizerfan.feedback.registry.FVehicles.PROP_DESIGN.get(), p));
        if (type.family() == ModularType.Family.GEARBOX)
            ModularBake.gearbox(design, type, materials).ifPresent(t -> stack.set(io.github.soundgoodizerfan.feedback.registry.FVehicles.TRANSMISSION_DESIGN.get(), t));
        if (type.family() == ModularType.Family.BELT)
            ModularBake.belt(design, type, materials).ifPresent(b -> {
                net.minecraft.nbt.CompoundTag tag = stack.getOrDefault(FDataComponents.BELT.get(), new net.minecraft.nbt.CompoundTag()).copy();
                b.write(tag);
                if (!tag.contains("Condition"))
                    tag.putFloat("Condition", 1f);
                stack.set(FDataComponents.BELT.get(), tag);
            });
        if (type.family() == ModularType.Family.DISH)
            DishBake.of(design, type, materials).ifPresent(d -> eatable(stack, d));
        // What an attuned part does to a machine's figures (heat shed, flow, drag, charge held), after every bake above has written them.
        io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.shape(stack, design);
        return true;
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
        ModularDesign design = design(stack);
        DishFigures figures = stack.get(FDataComponents.DISH_FIGURES.get());
        if (design == null || figures == null)
            return;
        Map<ResourceLocation, Material> materials = MaterialTable.get().materials();
        float load = 0f;
        for (Part p : design.parts()) {
            Material m = materials.get(p.material());
            if (m != null && m.food().isPresent())
                load = Math.max(load, DishBake.stateOf(p, m.food().get()).pathogen());
        }
        float kept = load > 0f ? Math.min(1f, after.pathogen() / load) : 1f;
        float dry = Math.min(1f, after.moisture() / Math.max(0.01f, figures.moisture()));
        ModularDesign cooked = design;
        for (Part p : design.parts()) {
            Material m = materials.get(p.material());
            if (m == null || m.food().isEmpty())
                continue;
            FoodState s = DishBake.stateOf(p, m.food().get());
            Map<String, Float> state = new java.util.HashMap<>(p.measures().state());
            state.putAll(DishBake.stateOf(new FoodState(1f, s.moisture() * dry, s.pathogen() * kept, s.toxin(), Math.max(s.charred(), after.charred()),
                    s.rot(), 0L, s.envTu(), s.smoke(), s.salt())));
            cooked = cooked.withPart(new Part(p.role(), p.material(), p.form(), p.count(), p.kind(), p.variant(), p.flaw(), p.measures().withState(state)));
        }
        stack.remove(FDataComponents.FOOD_STATE.get());
        assemble(stack, cooked, materials, ModularTypes.get().types());
    }

    /** Bake again whatever the wear step: its coat changed. */
    public static void rebake(ItemStack stack) {
        ModularDesign design = design(stack);
        if (design != null)
            assemble(stack, design, MaterialTable.get().materials(), ModularTypes.get().types());
    }

    /**
     * Whether the stack is a modular item whose wearing part is a metal (it conducts, so it can be plated), or a breaker, whose contacts are metal and
     * take the coat ({@code BreakerBlockEntity.contactFactor} reads it).
     */
    public static boolean platable(ItemStack stack) {
        if (stack.getItem() instanceof io.github.soundgoodizerfan.feedback.machine.breaker.BreakerItem)
            return true;
        ModularDesign d = design(stack);
        ModularType type = d == null ? null : ModularTypes.known(d.type());
        Part wear = type == null ? null : d.part(type.wearRole());
        Material m = wear == null ? null : MaterialTable.get().materials().get(wear.material());
        return m != null && m.kind().filter(k -> k == Material.Kind.METAL).isPresent();
    }

    /** Rebake at the stack's present wear if the step changed, or if it has no figures yet. */
    public static void refresh(ItemStack stack) {
        ModularDesign design = design(stack);
        ModularFigures now = figures(stack);
        if (design == null || (now != null && now.step() == stepOf(stack)))
            return;
        assemble(stack, design, MaterialTable.get().materials(), ModularTypes.get().types());
    }

    /** What a modular item does each tick in a player's pack: become something if it is nothing, and wear a step. */
    public static void tick(ItemStack stack, Level level) {
        if (level.isClientSide)
            return;
        if (design(stack) == null) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            ModularType type = ModularTypes.get().types().get(id);
            if (type != null)
                ToolDesigns.starter(id, ModularTypes.get().types(), MaterialTable.get().materials()).ifPresent(d ->
                        assemble(stack, d, MaterialTable.get().materials(), ModularTypes.get().types()));
            return;
        }
        refresh(stack);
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
        float room = Math.min(1f, d.overflow() / FTuning.DISH_PART_MB);
        float spilled = old == null ? 0f : Math.min(old.spilled(), room);
        DishFigures figures = new DishFigures(Math.max(0f, d.hunger() - d.wetHunger() * spilled), Math.max(0f, d.saturation() - d.wetSaturation() * spilled),
                seconds, d.state().moisture(), spilled, d.overflow(), d.seal());
        FoodState s = d.state(), was = stack.get(FDataComponents.FOOD_STATE.get());
        if (was != null)
            s = new FoodState(Math.max(s.cook(), was.cook()), s.moisture(), Math.max(s.pathogen(), was.pathogen()), Math.max(s.toxin(), was.toxin()), s.charred(),
                    Math.max(s.rot(), was.rot()), was.stamp(), was.envTu(), s.smoke(), s.salt());
        stack.set(FDataComponents.DISH_FIGURES.get(), figures);
        stack.set(FDataComponents.FOOD_STATE.get(), s);
        stack.set(FDataComponents.MEAL.get(), new Meal("dish", d.pathogen(), d.compounds(), d.fat(), d.fibre(), Map.of()));
        Cooking.apply(stack, Cooking.dishEntry(figures), s);
    }

    /** Vanilla's components, from the figures. A broken item gets none of them: it is an empty hand. */
    private static void write(ItemStack stack, ModularDesign design, ModularType type, ModularFigures f, boolean broken) {
        ItemAttributeModifiers.Builder attrs = ItemAttributeModifiers.builder();
        EquipmentSlotGroup group = EquipmentSlotGroup.bySlot(type.slot().equipment());
        // A hafted tool whose front face is a bench tool still swings and hits as a tool does.
        switch (type.family() == ModularType.Family.HAND && !type.strikers().isEmpty() ? ModularType.Family.DIG : type.family()) {
            case DIG, BLADE, HAMMER -> {
                float damage = broken ? 1f : f.get(Fig.DAMAGE);
                float speed = broken ? 4f : f.get(Fig.ATTACK_SPEED);
                attrs.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(DAMAGE_ID, damage - 1, AttributeModifier.Operation.ADD_VALUE), group);
                attrs.add(Attributes.ATTACK_SPEED, new AttributeModifier(SPEED_ID, speed - 4, AttributeModifier.Operation.ADD_VALUE), group);
                if (!broken && f.get(Fig.REACH) > 0)
                    attrs.add(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(REACH_ID, f.get(Fig.REACH), AttributeModifier.Operation.ADD_VALUE), group);
            }
            case SHEARS -> {
                if (!broken && f.get(Fig.REACH) > 0)
                    attrs.add(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(REACH_ID, f.get(Fig.REACH), AttributeModifier.Operation.ADD_VALUE), group);
            }
            case ARMOUR -> {
                ResourceLocation id = Feedback.id("modular_armour_" + type.slot().getSerializedName());
                if (!broken) {
                    attrs.add(Attributes.ARMOR, new AttributeModifier(id, f.get(Fig.ARMOUR), AttributeModifier.Operation.ADD_VALUE), group);
                    attrs.add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, f.get(Fig.ARMOUR_TOUGHNESS), AttributeModifier.Operation.ADD_VALUE), group);
                    attrs.add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(id, f.get(Fig.KNOCKBACK_RESISTANCE), AttributeModifier.Operation.ADD_VALUE), group);
                    attrs.add(Attributes.MOVEMENT_SPEED, new AttributeModifier(id, -f.get(Fig.SLOW), AttributeModifier.Operation.ADD_MULTIPLIED_BASE), group);
                }
                Part plate = design.part(type.wearRole());
                if (plate != null)
                    stack.set(DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(MaterialColors.of(plate), false));
            }
            default -> { }
        }
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, attrs.build());
        if (type.family() == ModularType.Family.GLOVE && f.get(ModularFigures.Fig.SUIT_SLOTS) > 0f) {
            // an exo glove grants the casts its modules give (the palm mount's volley and ripple)
            List<ResourceLocation> suit = broken ? List.of() : io.github.soundgoodizerfan.feedback.suit.SuitCasts.glove(f);
            if (suit.isEmpty())
                stack.remove(FDataComponents.GRANTS.get());
            else
                stack.set(FDataComponents.GRANTS.get(), suit);
        }
        if (type.family() == ModularType.Family.ARMOUR) {
            // an exo piece grants the casts its modules give, while whole
            List<ResourceLocation> suit = broken ? List.of() : io.github.soundgoodizerfan.feedback.suit.SuitCasts.grantsOf(f, type.slot().equipment());
            if (suit.isEmpty())
                stack.remove(FDataComponents.GRANTS.get());
            else
                stack.set(FDataComponents.GRANTS.get(), suit);
        }
        if (type.family() == ModularType.Family.ACCESSORY || type.family() == ModularType.Family.JEWEL || type.family() == ModularType.Family.ORNAMENT)
            grants(stack, design);
        Tool tool = broken ? null : tool(design, type, f);
        if (tool == null)
            stack.remove(DataComponents.TOOL);
        else
            stack.set(DataComponents.TOOL, tool);
        io.github.soundgoodizerfan.feedback.compat.occultism.OccultismGear.apply(stack, design, tool != null);
        io.github.soundgoodizerfan.feedback.compat.irons.IronsGear.apply(stack, design);
    }

    /** The techniques the relic parts in a curio grant. */
    private static void grants(ItemStack stack, ModularDesign design) {
        List<ResourceLocation> out = new ArrayList<>(design.parts().stream().map(p -> MaterialTable.get().materials().get(p.material()))
                .filter(java.util.Objects::nonNull).flatMap(m -> m.relic().stream()).flatMap(r -> r.grants().stream()).distinct().toList());
        // a shell shaped as a deflector turns spells, whatever it is made of
        // a ring or bangle whose stone is attuned grants the cast of it
        for (ResourceLocation cast : io.github.soundgoodizerfan.feedback.combat.cast.JewelCasts.grantsOf(design))
            if (!out.contains(cast))
                out.add(cast);
        ModularType type = ModularTypes.known(design.type());
        ModularDesign.Part main = type == null ? null : design.part(type.primary());
        if (main != null && type.roles().get(type.primary()).variant(main).map(v -> v.params().getOrDefault("deflect", 0f) > 0f).orElse(false)
                && !out.contains(io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning.MAGIC_DEFLECT))
            out.add(io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning.MAGIC_DEFLECT);
        if (out.isEmpty())
            stack.remove(FDataComponents.GRANTS.get());
        else
            stack.set(FDataComponents.GRANTS.get(), out);
    }

    /** What it digs: the class gates its edge fails, then the tags it mines at its figure. */
    private static Tool tool(ModularDesign design, ModularType type, ModularFigures f) {
        if (type.family() == ModularType.Family.BLADE && type.strikers().isEmpty())
            return net.minecraft.world.item.SwordItem.createToolProperties();
        if (type.family() == ModularType.Family.SHEARS) {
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
        List<ModularHeads> heads = heads(design, type);
        if (heads.isEmpty())
            return null;
        // A head shaped to dig nothing (a war pick) is a weapon and no tool: it takes the hand's rules.
        Part wearing = design.part(type.wearRole());
        if (heads.size() == 1 && wearing != null
                && type.roles().get(type.wearRole()).variant(wearing).map(v -> v.params().getOrDefault("digs", 1f) <= 0f).orElse(false))
            return null;
        // Each head digs its own tags at its own speed (the better one where both dig a tag). What
        // drops is gated by the head that digs stone, the only blocks the classes name.
        Map<ResourceLocation, Float> speed = new java.util.LinkedHashMap<>();
        float hardness = f.get(Fig.HARDNESS);
        float toughness = f.get(Fig.EDGE_TOUGHNESS);
        for (int i = 0; i < heads.size(); i++)
            for (ModularType.Mine m : heads.get(i).mines())
                speed.merge(m.tag(), headFigure(f, i, Fig.DIG_SPEED) * m.factor(), Math::max);
        for (int i = heads.size() - 1; i >= 0; i--)
            if (heads.get(i).mines().stream().anyMatch(m -> m.tag().getPath().equals("mineable/pickaxe"))) {
                hardness = headFigure(f, i, Fig.HARDNESS);
                toughness = headFigure(f, i, Fig.EDGE_TOUGHNESS);
            }
        // A versatile material's part digs every tool's blocks at the best speed the tool has anywhere; the classes below still gate what drops.
        if (!speed.isEmpty() && design.parts().stream().anyMatch(p -> {
            Material m = MaterialTable.get().materials().get(p.material());
            return m != null && m.perks().containsKey(Material.Perk.VERSATILE);
        })) {
            float best = speed.values().stream().max(Float::compare).get();
            for (String mined : List.of("pickaxe", "axe", "shovel", "hoe"))
                speed.merge(ResourceLocation.withDefaultNamespace("mineable/" + mined), best, Math::max);
        }
        List<Tool.Rule> rules = new ArrayList<>();
        if (hardness < ModularTuning.DIAMOND_CLASS_HARDNESS)
            rules.add(Tool.Rule.deniesDrops(blocks("minecraft:needs_diamond_tool")));
        // A brittle edge (stone) is hard enough for the iron class and shatters on it; only a
        // diamond-hard one gets by without the toughness.
        if (hardness < ModularTuning.IRON_CLASS_HARDNESS
                || (toughness < ModularTuning.IRON_CLASS_TOUGHNESS && hardness < ModularTuning.DIAMOND_CLASS_HARDNESS))
            rules.add(Tool.Rule.deniesDrops(blocks("minecraft:needs_iron_tool")));
        if (hardness < ModularTuning.STONE_CLASS_HARDNESS)
            rules.add(Tool.Rule.deniesDrops(blocks("minecraft:needs_stone_tool")));
        speed.forEach((tag, v) -> rules.add(Tool.Rule.minesAndDrops(TagKey.create(Registries.BLOCK, tag), v)));
        // A blade face cuts webs and bamboo as a sword does, whatever else the tool has on its other faces.
        if (heads.stream().anyMatch(h -> h.combat() == ModularType.Family.BLADE && !h.mines().isEmpty() || h.combat() == ModularType.Family.BLADE))
            rules.addAll(net.minecraft.world.item.SwordItem.createToolProperties().rules());
        if (speed.isEmpty() && rules.stream().noneMatch(r -> r.speed().isPresent()))
            return heads.stream().anyMatch(h -> h.combat() == ModularType.Family.BLADE) ? new Tool(rules, 1f, 1) : null;
        return new Tool(rules, 1f, 1);
    }

    /** The heads of a design, first head first: a single-head type's own, or what each striking part is. */
    private static List<ModularHeads> heads(ModularDesign design, ModularType type) {
        List<String> strikers = type.strikers();
        if (strikers.isEmpty()) {
            // The shape the wearing part was made in may dig other tags than the type does (a serrated blade saws foliage).
            Part wearing = design.part(type.wearRole());
            ModularType.Role wearRole = type.roles().get(type.wearRole());
            List<ModularType.Mine> mines = wearing == null || wearRole == null ? type.mines()
                    : wearRole.variant(wearing).map(ModularType.Variant::mines).filter(m -> !m.isEmpty()).orElse(type.mines());
            return mines.isEmpty() ? List.of() : List.of(new ModularHeads(mines, type.strike(), 0, null, type.family(), type.wearLitres(), type.actions(), null, type.school(), type.trait(), type.traitParams()));
        }
        List<ModularHeads> out = new ArrayList<>();
        for (String role : strikers) {
            Part p = design.part(role);
            if (p != null)
                ModularHeads.of(ModularHeads.kindOf(p, type.roles().get(role))).ifPresent(h -> out.add(ModularFaces.spent(p)
                        ? new ModularHeads(List.of(), h.strike(), h.cells(), h.shaping(), h.combat(), h.wearLitres(), List.of(), h.role(), h.school(), h.trait(), h.traitParams()) : h));
        }
        return out;
    }

    /** A figure of head {@code index}: the second head's has a figure of its own. */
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
        ModularDesign d = design(stack);
        ModularType type = d == null ? null : ModularTypes.known(d.type());
        Part wear = type == null ? null : d.part(type.wearRole());
        Material m = wear == null ? null : MaterialTable.get().materials().get(wear.material());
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
        out.set(FDataComponents.PLATING.get(), new Plating(coat.metal(), coat.thickness(), Plating.Quality.SOUND));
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
        ModularDesign d = design(piece);
        ModularType type = d == null ? null : ModularTypes.known(d.type());
        Part wear = type == null ? null : d.part(type.wearRole());
        if (wear == null || over <= 0f)
            return piece;
        int flaw = Math.max(wear.flaw(), Math.min(ForgeRhythm.MAX_FLAW, (int) Math.ceil(over / ModularTuning.HOT_DIP_FLAW_PER_QU)));
        float work = wear.measures().work();
        if (over > ModularTuning.HOT_DIP_DISSOLVE_ABOVE_QU)
            work += ModularTuning.HOT_DIP_DISSOLVE_WORK;
        if (work >= ModularTuning.HOT_DIP_SCRAP_WORK) {
            Material m = MaterialTable.get().materials().get(wear.material());
            return new ItemStack(io.github.soundgoodizerfan.feedback.process.Failure.item(
                    m == null ? Material.Kind.METAL : m.kind().orElse(Material.Kind.METAL)));
        }
        Measures measured = wear.measures().withWork(work);
        piece.set(FModular.DESIGN.get(), d.withPart(new Part(wear.role(), wear.material(), wear.form(), wear.count(),
                wear.kind(), wear.variant(), flaw, measured)));
        rebake(piece);
        return piece;
    }

    /** Never lets a hit spend the last point: broken, not destroyed. */
    public static int cap(ItemStack stack, int amount) {
        return Math.max(0, Math.min(WardKinds.soak(stack, amount), stack.getMaxDamage() - 1 - stack.getDamageValue()));
    }

    /**
     * The hardest block, in block-hardness terms, that an edge of {@code toughness} cuts without chipping: a block's strain on the edge is
     * its hardness times {@code CHIP_STRAIN_PER_HARDNESS} times the edge's chip, and the edge takes {@code toughness * CHIP_SLACK} of it.
     * {@link #misuse} chips past it and the Blueprint Table prints it, so the figure the player reads is the rule that acts.
     */
    public static float cleanHardness(float toughness, io.github.soundgoodizerfan.feedback.modular.bench.Edge edge) {
        return Math.max(0.01f, toughness) * ModularTuning.CHIP_SLACK / (ModularTuning.CHIP_STRAIN_PER_HARDNESS * edge.chip());
    }

    /**
     * What breaking a block costs beyond the point vanilla charges, and why: an edge on something
     * harder than it can take chips, and a head heavier than its joint carries works loose. Force
     * that cannot go into the work goes into the tool (philosophy, wear rule), and each reason is
     * its own, so a worn tool says what was done to it.
     */
    public static int misuse(ItemStack stack, Level level, BlockState state, net.minecraft.core.BlockPos pos) {
        ModularFigures f = figures(stack);
        ModularDesign d = design(stack);
        if (f == null || d == null)
            return 0;
        ModularType type = ModularTypes.known(d.type());
        int extra = 0;
        float hardness = state.getDestroySpeed(level, pos);
        List<ModularHeads> heads = type == null ? List.of() : heads(d, type);
        int index = 0;
        for (int i = 0; i < heads.size(); i++)
            if (heads.get(i).digs(state)) {
                index = i;
                break;
            }
        float clean = cleanHardness(headFigure(f, index, Fig.EDGE_TOUGHNESS), d.edge());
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
        ModularDesign d = design(stack);
        ModularType type = d == null ? null : ModularTypes.known(d.type());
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
        ModularDesign d = design(stack).withEdge(design(stack).edge().step(1));
        if (!assemble(stack, d, MaterialTable.get().materials(), ModularTypes.get().types()))
            return null;
        stack.hurtAndBreak(cap(stack, ModularTuning.GRIND_COST), grinder, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        return d.edge();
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
        ModularDesign d = design(stack);
        if (d == null)
            return typeName;
        ModularType type = ModularTypes.known(d.type());
        if (type != null && type.family() == ModularType.Family.HAFTED)
            return haftedName(d, type, typeName);
        Part main = d.part(type != null ? type.primary() : d.parts().get(0).role());
        if (main == null)
            return typeName;
        if (type != null && BuildNames.names(type)) {
            Optional<Component> built = BuildNames.of(d, type, typeName);
            if (built.isPresent())
                return built.get();
        }
        if (!main.variant().isEmpty() && type != null && type.strikers().isEmpty())
            typeName = Component.translatable("modular.feedback.archetype." + main.variant());
        Component material = Component.translatable("material." + main.material().getNamespace() + "." + main.material().getPath());
        if (type != null && !type.strikers().isEmpty())
            typeName = twinName(d, type, typeName);
        for (Part p : d.parts()) {
            ModularType.Role r = type == null ? null : type.roles().get(p.role());
            if (r != null && r.set())
                return Component.translatable("item.feedback.modular_name." + r.name(),
                        Component.translatable("material." + p.material().getNamespace() + "." + p.material().getPath()), material, typeName);
        }
        return Component.translatable("item.feedback.modular_name", material, typeName);
    }

    /**
     * A hafted tool is named by what it does (spec 3): the player's own name is the blueprint's, else a designation whose rule holds of the front
     * face (a hatchet, a claymore), else its material and the front face's noun; two or more faces are named by the pair ({@link #twinName}).
     */
    public static Component haftedName(ModularDesign d, ModularType base, Component typeName) {
        List<Part> faces = ModularFaces.faces(d);
        if (faces.isEmpty())
            return typeName;
        ModularType type = ModularFaces.view(base, d);
        Part front = faces.get(0);
        Component noun = Component.translatable("modular.feedback.head." + ModularHeads.kindOf(front, base.roles().get(front.role())));
        if (faces.size() == 1) {
            Optional<Component> built = BuildNames.of(d, type, noun);
            if (built.isPresent())
                return built.get();
        } else
            noun = twinName(d, type, noun);
        Component material = Component.translatable("material." + front.material().getNamespace() + "." + front.material().getPath());
        for (Part p : d.parts()) {
            ModularType.Role r = type.roles().get(p.role());
            if (r != null && r.set())
                return Component.translatable("item.feedback.modular_name." + r.name(),
                        Component.translatable("material." + p.material().getNamespace() + "." + p.material().getPath()), material, noun);
        }
        return Component.translatable("item.feedback.modular_name", material, noun);
    }

    /** A twin-headed tool by its pair of heads: the pair's own name if the type gives one (a mattock), else "Pick-Axe". */
    private static Component twinName(ModularDesign d, ModularType type, Component fallback) {
        List<String> kinds = new ArrayList<>();
        for (String role : type.strikers()) {
            Part p = d.part(role);
            if (p != null)
                kinds.add(ModularHeads.kindOf(p, type.roles().get(role)));
        }
        if (kinds.size() < 2)
            return fallback;
        List<String> sorted = kinds.stream().sorted().toList();
        String named = type.combos().get(sorted.get(0) + "+" + sorted.get(1));
        if (named != null)
            return Component.translatable("modular.feedback.combo." + named);
        return Component.translatable("modular.feedback.combo.pair",
                Component.translatable("modular.feedback.head." + kinds.get(0)),
                Component.translatable("modular.feedback.head." + kinds.get(1)));
    }

    public static Item.Properties properties() {
        return new Item.Properties().durability(250);
    }
}
