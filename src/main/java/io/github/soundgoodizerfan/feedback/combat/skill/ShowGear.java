// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import io.github.soundgoodizerfan.feedback.combat.hit.StrikeStyle;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.combat.BladeCharge;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.suit.ExoSuit;
import io.github.soundgoodizerfan.feedback.suit.SuitMounts;
import io.github.soundgoodizerfan.feedback.suit.SuitServer;
import io.github.soundgoodizerfan.feedback.suit.WinchDrive;
import io.github.soundgoodizerfan.feedback.weapon.Blast;
import io.github.soundgoodizerfan.feedback.weapon.GunItem;
import io.github.soundgoodizerfan.feedback.weapon.GunSpec;
import io.github.soundgoodizerfan.feedback.weapon.ModularCharge;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.TntBlock;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** What the gear of {@code ShowCasts} has to have. {@link Features} asks here for what it does not know itself. */
public final class ShowGear {

    /** STAND-INS: the extra reach (blocks) that makes a pointed weapon long, the face (square cm) that makes a hammer broad. */
    private static final float LONG_REACH = 0.4f, BROAD_FACE = 125f;
    /** STAND-INS: the least liquid a Spill throws, and the conductivity (copper 1) from which a point draws lightning. */
    public static final int SPILL_MB = 250;
    private static final float CONDUCTS = 0.5f;

    private static final Set<String> CORD_FORMS = Set.of("string", "wire", "fine_wire");
    private static final TagKey<Item> ROPES = TagKey.create(net.minecraft.core.registries.Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "ropes"));

    private ShowGear() {
    }

    /** {@link Features#has}, on either side. */
    static boolean has(LivingEntity who, String feature) {
        if (!(who instanceof Player p))
            return false;
        ItemStack main = p.getMainHandItem(), off = p.getOffhandItem();
        return switch (feature) {
            case "long_point", "broad_face", "shovel", "bipod_gun", "lightning_point", "digger" -> carries(main, feature)
                    || feature.equals("broad_face") && Features.shield(off);
            case "winch_barbed" -> barbed(main) && WinchDrive.fitted(p);
            case "offhand_charge" -> charge(off);
            case "explosive_block", "any_charge" -> carries(main, feature) || carries(off, feature);
            case "carried_liquid" -> liquid(p) != null;
            case "cord" -> cord(main) || cord(off);
            case "powered_gloves" -> poweredGloves(p);
            case "sculk_lining" -> damped(p);
            case "lamp" -> lamp(main) || lamp(off) || lamp(p.getItemBySlot(EquipmentSlot.HEAD)) || lampWorn(p);
            case "two_pistols" -> GunItem.oneHanded(main) && GunItem.oneHanded(off);
            default -> false;
        };
    }

    /** {@link Features#carries}. */
    static boolean carries(ItemStack stack, String feature) {
        if (stack.isEmpty() || ModularStacks.broken(stack))
            return false;
        return switch (feature) {
            case "long_point" -> longPoint(stack);
            case "winch_barbed" -> barbed(stack);
            case "offhand_charge" -> charge(stack);
            case "explosive_block" -> charge(stack) || tnt(stack);
            case "any_charge" -> charge(stack) || tnt(stack);
            case "carried_liquid" -> holds(stack);
            case "broad_face" -> broadFace(stack);
            case "cord" -> cord(stack);
            case "shovel" -> stack.canPerformAction(ItemAbilities.SHOVEL_DIG);
            case "bipod_gun" -> stack.getItem() instanceof GunItem && GunSpec.of(stack).map(g -> g.hand().bipod() != null).orElse(false);
            case "lightning_point" -> conducts(stack);
            case "digger" -> stack.canPerformAction(ItemAbilities.PICKAXE_DIG);
            case "sculk_lining" -> damping(stack);
            case "lamp" -> lamp(stack);
            case "two_pistols" -> GunItem.oneHanded(stack);
            default -> false;
        };
    }

    /** A drill, pick or hammer that mines, and still whole. */
    public static boolean carriesDigger(ItemStack stack) {
        return carries(stack, "digger");
    }

    private static boolean longPoint(ItemStack stack) {
        ModularFigures f = ModularStacks.figures(stack);
        return f != null && f.get(StrikeStyle.key("thrust")) > 0f && f.get(Fig.REACH) >= LONG_REACH;
    }

    private static boolean barbed(ItemStack stack) {
        return !stack.isEmpty() && !ModularStacks.broken(stack) && BladeCharge.barb(stack) > 0f;
    }

    /** A thrown charge, grenades among them. */
    public static boolean charge(ItemStack stack) {
        return stack.getItem() instanceof ModularCharge && Blast.packed(stack).isPresent();
    }

    /** A block that goes up when lit, by what it is and not which. */
    public static boolean tnt(ItemStack stack) {
        return stack.getItem() instanceof BlockItem b && b.getBlock() instanceof TntBlock;
    }

    private static boolean holds(ItemStack stack) {
        IFluidHandler h = stack.getCapability(Capabilities.FluidHandler.ITEM);
        if (h == null)
            return false;
        for (int i = 0; i < h.getTanks(); i++) {
            FluidStack in = h.getFluidInTank(i);
            if (in.getAmount() >= SPILL_MB)
                return true;
        }
        return false;
    }

    /** What of {@code p}'s holds enough liquid to spill: a hand, then the back, or null. The stack itself. */
    public static ItemStack liquid(Player p) {
        for (ItemStack s : List.of(p.getMainHandItem(), p.getOffhandItem(), p.getItemBySlot(EquipmentSlot.CHEST)))
            if (holds(s))
                return s;
        return worn(p, ShowGear::holds);
    }

    private static ItemStack worn(Player p, Predicate<ItemStack> test) {
        return CuriosApi.getCuriosInventory(p).flatMap(inv -> inv.findFirstCurio(test)).map(SlotResult::stack).orElse(null);
    }

    private static boolean broadFace(ItemStack stack) {
        if (Features.shield(stack) || stack.canPerformAction(ItemAbilities.SHOVEL_DIG))
            return true;
        ModularFigures f = ModularStacks.figures(stack);
        return f != null && f.get("face_area") >= BROAD_FACE;
    }

    /** String, rope or wire, by its form or its common tag. */
    public static boolean cord(ItemStack stack) {
        if (stack.isEmpty())
            return false;
        if (stack.is(Tags.Items.STRINGS) || stack.is(ROPES))
            return true;
        return Material.find(ClientMaterials.known(), stack).map(l -> CORD_FORMS.contains(l.form())).orElse(false);
    }

    private static boolean poweredGloves(Player p) {
        ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
        if (!ExoSuit.hasBay(chest) || SuitMounts.glove(p).isEmpty())
            return false;
        // a client has no running suit: it reads the battery in the bay
        return p.level().isClientSide ? ExoSuit.chargeShare(chest) > 0f : SuitServer.powered(p);
    }

    private static boolean conducts(ItemStack stack) {
        Material.Located loose = Material.find(ClientMaterials.known(), stack).orElse(null);
        if (loose != null && loose.form().equals("rod"))
            return conducts(loose.material());
        GearBuild d = ModularStacks.build(stack);
        GearType type = d == null ? null : GearData.known().types().get(d.type());
        if (type == null)
            return false;
        // a weapon's heads, or a staff's focus and rod
        List<String> points = new ArrayList<>(type.heads());
        if (type.behaviour().equals("staff"))
            points.addAll(List.of("focus", "rod"));
        for (String socket : points) {
            GearBuild.Fill fill = d.fill(socket);
            ResourceLocation id = fill == null ? null : GearBake.main(fill, GearData.known());
            Material m = id == null ? null : ClientMaterials.known().get(id);
            if (m != null && conducts(m))
                return true;
        }
        return false;
    }

    private static boolean conducts(Material m) {
        return m.electrical().conductivity().orElse(0f) >= CONDUCTS;
    }

    private static boolean damped(Player p) {
        for (EquipmentSlot slot : EquipmentSlot.values())
            if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR && damping(p.getItemBySlot(slot)))
                return true;
        return damping(Features.worn(p));
    }

    /** Whether any part of {@code stack} is of a material that states how it damps sound, as sculk does. */
    private static boolean damping(ItemStack stack) {
        GearBuild d = stack.isEmpty() ? null : ModularStacks.build(stack);
        if (d == null || ModularStacks.broken(stack))
            return false;
        for (GearBuild.Fill fill : d.fills()) {
            ResourceLocation id = GearBake.main(fill, GearData.known());
            Material m = id == null ? null : ClientMaterials.known().get(id);
            if (m != null && m.mechanical().damping().isPresent())
                return true;
        }
        return false;
    }

    /** A block that shines, held; a helm with a side lamp; a pack with a lamp on its bracket. */
    private static boolean lamp(ItemStack stack) {
        if (stack.isEmpty())
            return false;
        if (stack.getItem() instanceof BlockItem b && (b.getBlock().defaultBlockState().getLightEmission() > 0
                || b.getBlock() instanceof io.github.soundgoodizerfan.feedback.machine.lamp.LampBlock))
            return true;
        GearBuild d = ModularStacks.build(stack);
        return d != null && !ModularStacks.broken(stack) && (d.fill("side_lamp") != null || d.fill("lamp_bracket") != null);
    }

    private static boolean lampWorn(Player p) {
        return lamp(p.getItemBySlot(EquipmentSlot.CHEST)) || worn(p, ShowGear::lamp) != null;
    }
}
