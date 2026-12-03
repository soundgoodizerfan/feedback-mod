// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.irons;

import java.io.IOException;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.HostMaterials;
import io.github.soundgoodizerfan.feedback.modular.item.ModularArmor;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;

/**
 * Iron's Spells 'n Spellbooks interop that names none of its types (it reads its attributes by registry id): the mana linings, the attributes a
 * converted robe keeps, the mana mode and the ward gauge's reading. What does need its types (stagger interrupting a cast, its mana pool) is in
 * {@code compat/irons/api}, reached by reflection from {@link #init}.
 *
 * <p><b>Linings.</b> A worn {@code ModularArmor} whose underlayer part is made of a material with a {@code conduit} figure grants mana regeneration
 * (conduit above 0: mithril) or spell resistance (below 0: arcane cloth, which soaks a spell), as plain {@code ADD_VALUE} modifiers on Iron's
 * {@code irons_spellbooks:mana_regen} and {@code spell_resist} with Feedback-namespaced ids, per underlayer part by its stock count and its
 * material's figure. Which attributes are written follows the mana unification in force: with Ars 'n Spells loaded only Iron's own (it counts them
 * as native gear and unifies the pool); with Ars Nouveau and Iron's but not Ars 'n Spells, Ars's own regeneration attribute as well; Iron's
 * alone, Iron's. A conduit lining never changes a pool's size, so a tied pool has nothing to clamp; the radiation weave
 * (perk {@code nuclear_weave}) is a nuclear caster's set piece and does add mana, nuclear power and nuclear resistance. Ars 'n Spells, in
 * {@code iss_primary} mode (its default and Feedback's preferred), takes every Iron's mana modifier in full and they compound with its own.
 *
 * <p><b>Converted robes.</b> {@link #carry} stores the attribute modifiers of a converted Iron's piece in the {@code carried_attributes}
 * component and {@link #granted} gives them back to the wearer, so the mana, school power and resistance of a wizard's robe survive the conversion
 * (and modular parts of their own materials add to it).
 *
 * <p>Taken from Iron's Spells 'n Spellbooks (All Rights Reserved; addons and datapacks that use it as a dependency are permitted by its licence):
 * the attribute ids {@code max_mana}, {@code mana_regen}, {@code spell_resist} and its ids of items and damage types. From Ars 'n Spells (GPL-3.0,
 * no API): the mode names, the config key {@code mana_unification_mode} (read from its config file as text, never loaded) and that it counts any
 * Iron's attribute modifier as native gear. Rejected: all code, assets and values, its mixins on the unified pool, and any max-mana lining.
 */
public final class IronsCompat {

    public static final String ISS = "irons_spellbooks";
    public static final String ANS = "ars_n_spells";
    private static final String ARS = "ars_nouveau";

    /** Per underlayer cell of a unit conduit: how much of a mana-regeneration or spell-resistance attribute point a lining gives. */
    private static final double PER_CELL = 0.02;
    /** Per lining cell of radiation weave: the share of nuclear power and resistance, and the mana. */
    private static final double WEAVE_POWER = 0.012, WEAVE_MANA = 7;

    private static final Pattern MODE = Pattern.compile("mana_unification_mode\\s*=\\s*\"?([a-z_]+)\"?");

    private static String mode = "iss_primary";
    private static MethodHandle ironsFill;
    private static MethodHandle arsFill;

    private IronsCompat() {
    }

    public static void init(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener(IronsCompat::attributes);
        modBus.addListener(IronsCompat::loaded);
        try {
            Class.forName("io.github.soundgoodizerfan.feedback.compat.irons.api.IronsApi").getMethod("init", IEventBus.class).invoke(null, modBus);
            ironsFill = MethodHandles.publicLookup().findStatic(Class.forName("io.github.soundgoodizerfan.feedback.compat.irons.api.IronsApi"), "fill",
                    MethodType.methodType(float.class, Player.class));
            if (ModList.get().isLoaded(ARS))
                arsFill = MethodHandles.publicLookup().findStatic(Class.forName("io.github.soundgoodizerfan.feedback.compat.ars.api.ArsMana"), "fill",
                        MethodType.methodType(float.class, Player.class));
        } catch (ReflectiveOperationException | LinkageError e) {
            Feedback.LOGGER.warn("Iron's Spells is present but its compat could not be registered: {}", e.toString());
        }
    }

    /** The mana unification in force, logged once at the end of loading. */
    private static void loaded(FMLLoadCompleteEvent event) {
        boolean ans = ModList.get().isLoaded(ANS);
        boolean ars = ModList.get().isLoaded(ARS);
        if (ans)
            mode = readMode();
        Feedback.LOGGER.info("irons: mana unification: {} (Ars 'n Spells {}, Ars Nouveau {}); linings write {}", ans ? mode : "none", ans ? "loaded" : "absent",
                ars ? "loaded" : "absent", ans ? "Iron's attributes only" : ars ? "Iron's and Ars's own attributes" : "Iron's attributes");
    }

    /** {@code mana_unification_mode} from Ars 'n Spells's config file, as text; its default when none is found. */
    private static String readMode() {
        try (Stream<Path> files = Files.list(FMLPaths.CONFIGDIR.get())) {
            for (Path file : (Iterable<Path>) files.filter(p -> p.getFileName().toString().startsWith("ars_n_spells") && p.toString().endsWith(".toml"))::iterator) {
                Matcher m = MODE.matcher(Files.readString(file));
                if (m.find())
                    return m.group(1);
            }
        } catch (IOException e) {
            Feedback.LOGGER.debug("irons: no readable Ars 'n Spells config ({})", e.toString());
        }
        return "iss_primary";
    }

    /** The share of {@code player}'s mana pool that is full, by the pool that is real in the mode in force. Server side. */
    public static float fill(Player player) {
        try {
            if (ModList.get().isLoaded(ANS) && mode.equals("ars_primary") && arsFill != null)
                return (float) arsFill.invoke(player);
            return ironsFill == null ? 0f : (float) ironsFill.invoke(player);
        } catch (Throwable t) {
            Feedback.LOGGER.warn("irons: the mana pool could not be read ({})", t.toString());
            return 0f;
        }
    }

    private static Holder<Attribute> attribute(String namespace, String path) {
        return BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.fromNamespaceAndPath(namespace, path)).orElse(null);
    }

    private static void attributes(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        ItemAttributeModifiers carried = stack.get(FDataComponents.CARRIED_ATTRIBUTES.get());
        if (carried != null)
            for (ItemAttributeModifiers.Entry e : carried.modifiers())
                event.addModifier(e.attribute(), e.modifier(), e.slot());
        if (!(stack.getItem() instanceof ModularArmor armor))
            return;
        ModularDesign design = ModularStacks.design(stack);
        ModularType type = design == null ? null : ModularTypes.known().get(design.type());
        if (type == null)
            return;
        double regen = 0;
        double resist = 0;
        double weave = 0;
        for (ModularDesign.Part part : design.parts()) {
            ModularType.Role role = type.roles().get(part.role());
            Material m = MaterialTable.get().materials().get(part.material());
            if (role != null && m != null && role.name().equals("underlayer"))
                weave += m.perks().getOrDefault(Material.Perk.NUCLEAR_WEAVE, 0) * Math.max(1, part.count());
            if (role == null || m == null || !role.name().equals("underlayer") || m.conduit().isEmpty())
                continue;
            double c = m.conduit().get() * Math.max(1, part.count());
            if (c > 0)
                regen += c;
            else
                resist -= c;
        }
        EquipmentSlotGroup group = EquipmentSlotGroup.bySlot(armor.getType().getSlot());
        String piece = armor.getType().getName();
        if (regen > 0) {
            add(event, attribute(ISS, "mana_regen"), "lining_mana_regen_" + piece, regen * PER_CELL, group);
            if (!ModList.get().isLoaded(ANS))
                add(event, attribute(ARS, "ars_nouveau.perk.mana_regen"), "lining_ars_mana_regen_" + piece, regen * PER_CELL * 10, group);
        }
        if (resist > 0)
            add(event, attribute(ISS, "spell_resist"), "lining_spell_resist_" + piece, resist * PER_CELL, group);
        if (weave > 0) {
            add(event, attribute(Feedback.MOD_ID, "nuclear_spell_power"), "lining_nuclear_power_" + piece, weave * WEAVE_POWER, group);
            add(event, attribute(Feedback.MOD_ID, "nuclear_magic_resist"), "lining_nuclear_resist_" + piece, weave * WEAVE_POWER, group);
            add(event, attribute(ISS, "max_mana"), "lining_weave_mana_" + piece, weave * WEAVE_MANA, group);
        }
    }

    private static void add(ItemAttributeModifierEvent event, Holder<Attribute> attribute, String id, double amount, EquipmentSlotGroup group) {
        if (attribute != null)
            event.addModifier(attribute, new AttributeModifier(Feedback.id(id), amount, Operation.ADD_VALUE), group);
    }

    /** Keeps what a converted Iron's piece gave its wearer: its modifiers on its own attributes ride the converted stack. */
    public static void carry(ItemStack vanilla, ItemStack converted) {
        if (!ISS.equals(BuiltInRegistries.ITEM.getKey(vanilla.getItem()).getNamespace()))
            return;
        ItemAttributeModifiers.Builder kept = ItemAttributeModifiers.builder();
        boolean any = false;
        for (ItemAttributeModifiers.Entry e : vanilla.getAttributeModifiers().modifiers())
            if (e.attribute().unwrapKey().map(k -> ISS.equals(k.location().getNamespace())).orElse(false)) {
                kept.add(e.attribute(), e.modifier(), e.slot());
                any = true;
            }
        if (any)
            converted.set(FDataComponents.CARRIED_ATTRIBUTES.get(), kept.build());
    }

    /** Whether any part of the stack is made of an Iron's material (for the converted-gear test the other hooks share). */
    public static boolean madeOfIrons(ItemStack stack) {
        return HostMaterials.any(stack, ISS);
    }
}
