// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import io.github.soundgoodizerfan.feedback.combat.hit.WeaponProfile;
import io.github.soundgoodizerfan.feedback.combat.hit.Wielding;
import io.github.soundgoodizerfan.feedback.combat.hit.Stances;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearHead;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.suit.DoserDrive;
import io.github.soundgoodizerfan.feedback.suit.ExoSuit;
import io.github.soundgoodizerfan.feedback.suit.SuitModules;
import io.github.soundgoodizerfan.feedback.suit.SuitServer;
import io.github.soundgoodizerfan.feedback.suit.WinchDrive;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.weapon.GunItem;
import io.github.soundgoodizerfan.feedback.weapon.GunLayout;
import io.github.soundgoodizerfan.feedback.weapon.GunSpec;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;

import java.util.function.Predicate;

/**
 * What a weapon skill needs the thing in hand to have: a physical feature read off the build, never a shape's name
 * standing for an ability. A style's skill names one in {@code needs_feature}.
 */
public final class Features {

    private Features() {
    }

    /** Whether {@code who} holds or wears something with {@code feature} (a shield in either hand, thrust on the suit, the rest in the main hand). */
    public static boolean has(LivingEntity who, String feature) {
        ItemStack main = who.getMainHandItem();
        return switch (feature) {
            case "revolver" -> revolver(main);
            case "hook" -> hook(main);
            case "blade" -> "blade".equals(io.github.soundgoodizerfan.feedback.combat.hit.WeaponProfile.shape(main)) && !ModularStacks.broken(main);
            case "shield" -> shield(main) || shield(who.getOffhandItem());
            case "cloak" -> who instanceof Player p && !worn(p).isEmpty();
            case "mirror" -> mirror(main) || mirror(who.getOffhandItem()) || mirror(who.getItemBySlot(EquipmentSlot.CHEST));
            case "staff" -> staff(main);
            case "thrust" -> who instanceof Player p && thrust(p);
            case "winch" -> who instanceof Player p && WinchDrive.fitted(p);
            case "coil" -> fitted(who.getItemBySlot(EquipmentSlot.CHEST), "chest", SuitModules.COIL, false);
            case "coil_cell" -> fitted(who.getItemBySlot(EquipmentSlot.CHEST), "chest", SuitModules.COIL, true);
            case "coil_boots" -> fitted(who.getItemBySlot(EquipmentSlot.FEET), "feet", SuitModules.COIL, false);
            case "pump" -> fitted(who.getItemBySlot(EquipmentSlot.CHEST), "chest", SuitModules.HEATPUMP, false);
            case "doser" -> who instanceof Player p && DoserDrive.fitted(p);
            case "heavy" -> heavy(struck(who));
            case "quick" -> quick(who);
            case "light" -> !struck(who).isEmpty() && quick(who);
            default -> MoveGear.has(who, feature) || FightGear.has(who, feature) || ShowGear.has(who, feature) || TeamGear.has(who, feature);
        };
    }

    /** Whether {@code stack} is what would bring {@code feature}, for a hint on an item nobody has to be holding. */
    public static boolean carries(ItemStack stack, String feature) {
        return switch (feature) {
            case "shield" -> shield(stack);
            case "cloak" -> cloak(stack);
            case "mirror" -> mirror(stack);
            case "thrust" -> thruster(stack);
            case "winch" -> winch(stack);
            case "coil" -> fitted(stack, "chest", SuitModules.COIL, false);
            case "coil_cell" -> fitted(stack, "chest", SuitModules.COIL, true);
            case "coil_boots" -> fitted(stack, "feet", SuitModules.COIL, false);
            case "pump" -> fitted(stack, "chest", SuitModules.HEATPUMP, false);
            case "doser" -> fitted(stack, "chest", SuitModules.DISPENSER, false) || stack.is(FModular.EXO_BRACER.get()) && SuitModules.has(stack, SuitModules.DISPENSER);
            default -> MoveGear.carries(stack, feature) || FightGear.carries(stack, feature) || ShowGear.carries(stack, feature) || TeamGear.carries(stack, feature);
        };
    }

    /**
     * Whether the suit {@code p} wears has a thruster on the chest or the boots, whatever its power and fuel. The server asks this every
     * tick for a slotted cast, so it reads the running suit's own answer; a client has no run and reads the worn stacks.
     */
    private static boolean thrust(Player p) {
        if (!p.level().isClientSide)
            return SuitServer.lifts(p);
        return ExoSuit.hasBay(p.getItemBySlot(EquipmentSlot.CHEST)) && ExoSuit.of(p).lifts();
    }

    /** A winch module, or a chestplate or exo bracer with one fitted. */
    private static boolean winch(ItemStack stack) {
        GearBuild d = ModularStacks.build(stack);
        GearType type = d == null ? null : GearData.known().types().get(d.type());
        if (type == null || ModularStacks.broken(stack))
            return false;
        ModularFigures f = ModularStacks.figures(stack);
        if (type.behaviour().equals("held_module"))
            return f != null && Math.round(f.get(Fig.SUIT_ATT_1)) == SuitModules.WINCH;
        return (type.equip().equals("chest") || stack.is(FModular.EXO_BRACER.get())) && SuitModules.has(stack, SuitModules.WINCH);
    }

    /** A module of {@code mechanism}, or the piece worn on {@code slot} with one fitted; with {@code cell}, one that holds a cell. */
    private static boolean fitted(ItemStack stack, String slot, int mechanism, boolean cell) {
        GearBuild d = ModularStacks.build(stack);
        GearType type = d == null ? null : GearData.known().types().get(d.type());
        ModularFigures f = type == null || ModularStacks.broken(stack) ? null : ModularStacks.figures(stack);
        if (f == null || !type.behaviour().equals("held_module") && !type.equip().equals(slot))
            return false;
        int slots = type.behaviour().equals("held_module") ? 1 : Fig.ATTACHMENTS;
        for (int i = 0; i < slots; i++)
            if (Math.round(f.get(Fig.att(i))) == mechanism && f.get(Fig.pow(i)) > 0f && (!cell || (Math.round(f.get(Fig.sup(i))) & Fig.SUP_CELL) != 0))
                return true;
        return false;
    }

    /** A thruster module, or a chestplate or boots with one fitted: a thruster on the legs only dashes. */
    private static boolean thruster(ItemStack stack) {
        GearBuild d = ModularStacks.build(stack);
        GearType type = d == null ? null : GearData.known().types().get(d.type());
        if (type == null || ModularStacks.broken(stack))
            return false;
        ModularFigures f = ModularStacks.figures(stack);
        if (f == null)
            return false;
        if (type.behaviour().equals("held_module"))
            return Math.round(f.get(Fig.SUIT_ATT_1)) == SuitModules.THRUSTER;
        if (!type.equip().equals("chest") && !type.equip().equals("feet"))
            return false;
        for (int i = 0; i < Fig.ATTACHMENTS; i++)
            if (Math.round(f.get(Fig.att(i))) == SuitModules.THRUSTER && f.get(Fig.pow(i)) > 0f)
                return true;
        return false;
    }

    /** STAND-INS: the one line between heavy and quick on {@link Wielding#heaviness} (builds vary: metal swords run up to 0.41, metal axes from 0.38), and the swings a second at or under which a weapon without figures is heavy. */
    private static final float HEAVY = 0.4f;
    private static final double SLOW = 1.1;
    /** The families that are swung: a shield or a lump of anything else has weight but is no heavy weapon. */
    private static final java.util.Set<String> MELEE = java.util.Set.of("blade", "hammer", "dig", "staff");

    /** What {@code who} strikes with: nothing in a bare grip, whatever is stowed in the hand. */
    public static ItemStack struck(LivingEntity who) {
        return who instanceof Player p ? Stances.mainHand(p) : who.getMainHandItem();
    }

    /** A melee weapon that hits by its weight: an axe or a mace of metal, whatever is dense enough. Every other melee weapon is {@link #quick}. */
    public static boolean heavy(ItemStack weapon) {
        if (weapon.isEmpty() || shoots(weapon) || ModularStacks.broken(weapon))
            return false;
        if (ModularStacks.figures(weapon) != null) {
            String family = WeaponProfile.combat(weapon);
            return family != null && MELEE.contains(family) && Wielding.heaviness(weapon) > HEAVY;
        }
        double[] swing = {4}; // a player's own
        weapon.forEachModifier(EquipmentSlot.MAINHAND, (attribute, m) -> {
            if (attribute.is(Attributes.ATTACK_SPEED) && m.operation() == AttributeModifier.Operation.ADD_VALUE)
                swing[0] += m.amount();
        });
        return swing[0] <= SLOW;
    }

    /** Bare hands, or a melee weapon light enough not to be {@link #heavy}. */
    public static boolean quick(LivingEntity who) {
        ItemStack weapon = struck(who);
        return !shoots(weapon) && !heavy(weapon) && !ModularStacks.broken(weapon);
    }

    /** Whether what {@code who} strikes with is too loud for a quiet blow. */
    public static boolean loud(LivingEntity who) {
        ItemStack weapon = struck(who);
        if (shoots(weapon)) // swung as a club: no shot, so its weight and not its report
            return Wielding.heaviness(weapon) > HEAVY;
        WeaponProfile w = WeaponProfile.of(who);
        return w == WeaponProfile.NONE ? heavy(weapon) : w.stealth() < LOUD;
    }

    /** STAND-IN: the stealth under which a weapon is loud (iron swords run from 0.37 up, iron axes down from 0.36). */
    private static final float LOUD = 0.365f;

    private static boolean shoots(ItemStack stack) {
        return stack.getItem() instanceof GunItem || stack.getItem() instanceof ProjectileWeaponItem;
    }

    public static boolean staff(ItemStack stack) {
        GearBuild d = ModularStacks.build(stack);
        GearType type = d == null ? null : GearData.known().types().get(d.type());
        return type != null && type.behaviour().equals("staff") && !ModularStacks.broken(stack);
    }

    /** A staff with a focus at either end. */
    public static boolean focused(ItemStack stack) {
        if (!staff(stack))
            return false;
        return io.github.soundgoodizerfan.feedback.modular.bake.MagicGear.focused(ModularStacks.build(stack), GearData.known());
    }

    /** A hammer and a cylinder: what can be fanned. */
    public static boolean revolver(ItemStack gun) {
        return gun.getItem() instanceof GunItem
                && GunSpec.of(gun).map(s -> s.layout().feed() == GunLayout.Feed.CYLINDER).orElse(false);
    }

    /** Anything that catches behind an edge: a bearded axe, a war pick's beak, a barbed point. */
    public static boolean hook(ItemStack weapon) {
        return face(weapon, p -> p.variant().equals("bearded") || p.variant().equals("war_pick") || p.axis("barb", 0f) >= 1f);
    }

    public static boolean shield(ItemStack stack) {
        GearBuild d = ModularStacks.build(stack);
        GearType type = d == null ? null : GearData.known().types().get(d.type());
        return type != null && type.behaviour().equals("shield") && !ModularStacks.broken(stack);
    }

    /** STAND-IN: the reflectivity from which a face throws a clean image of the sun (brass and gold do; iron and steel do not). */
    private static final float MIRROR = 0.7f;

    /** A shield or a chestplate whose face is bright metal or mirror glass, with nothing smeared over it. */
    public static boolean mirror(ItemStack stack) {
        GearBuild d = ModularStacks.build(stack);
        GearType type = d == null ? null : GearData.known().types().get(d.type());
        if (type == null || !type.behaviour().equals("shield") && !type.equip().equals("chest") || ModularStacks.broken(stack)
                || stack.has(io.github.soundgoodizerfan.feedback.registry.FDataComponents.SMEAR.get()))
            return false;
        var face = io.github.soundgoodizerfan.feedback.combat.kick.Boot.wearingMaterial(stack);
        // white cloth and paper throw as much light back, but scatter it
        var kind = face == null ? null : face.kind().orElse(null);
        return (kind == io.github.soundgoodizerfan.feedback.process.Material.Kind.METAL || kind == io.github.soundgoodizerfan.feedback.process.Material.Kind.GLASS)
                && face.separation().reflectivity().orElse(0f) >= MIRROR;
    }

    /** Loose cloth hung from the shoulders. */
    public static boolean cloak(ItemStack stack) {
        GearBuild d = ModularStacks.build(stack);
        return d != null && d.fill("cloak_cloth") != null && !ModularStacks.broken(stack);
    }

    private static java.util.Optional<top.theillusivec4.curios.api.SlotResult> hung(Player p) {
        return top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(p).flatMap(inv -> inv.findFirstCurio(Features::cloak));
    }

    /** The cloak {@code p} wears, or empty: the worn stack itself. */
    public static ItemStack worn(Player p) {
        return hung(p).map(top.theillusivec4.curios.api.SlotResult::stack).orElse(ItemStack.EMPTY);
    }

    /** Takes the worn cloak off {@code p}. @return it, or empty with none worn */
    public static ItemStack takeCloak(Player p) {
        var found = hung(p).orElse(null);
        if (found == null)
            return ItemStack.EMPTY;
        ItemStack cloak = found.stack().copy();
        top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(p)
                .ifPresent(inv -> inv.setEquippedCurio(found.slotContext().identifier(), found.slotContext().index(), ItemStack.EMPTY));
        return cloak;
    }

    /** Wears {@code p}'s cloak by {@code amount}, never to its end. */
    public static void wearCloak(Player p, int amount) {
        ItemStack cloak = worn(p);
        if (!cloak.isEmpty() && !p.hasInfiniteMaterials())
            cloak.setDamageValue(cloak.getDamageValue() + ModularStacks.cap(cloak, amount));
    }

    private static boolean face(ItemStack weapon, Predicate<GearBuild.Fill> test) {
        GearBuild d = ModularStacks.build(weapon);
        GearType type = d == null ? null : GearData.known().types().get(d.type());
        return type != null && !type.heads().isEmpty() && !ModularStacks.broken(weapon)
                && type.heads().stream().map(d::fill).anyMatch(p -> p != null && p.state(GearHead.SPENT, 0f) <= 0f && test.test(p));
    }
}
