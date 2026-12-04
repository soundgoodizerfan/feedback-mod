// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.irons;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.item.ModularItem;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/** The calls into {@code compat/irons/api} that modular code makes, by method handle, so a pack without Iron's never loads it. */
public final class IronsGear {

    private static MethodHandle imbue, spear;
    private static boolean looked;

    private IronsGear() {
    }

    public static boolean present() {
        return ModList.get().isLoaded(IronsCompat.ISS) && look();
    }

    private static boolean look() {
        if (!looked) {
            looked = true;
            try {
                Class<?> builds = Class.forName("io.github.soundgoodizerfan.feedback.compat.irons.api.IronsBuilds");
                Class<?> api = Class.forName("io.github.soundgoodizerfan.feedback.compat.irons.api.IronsRelics");
                imbue = MethodHandles.publicLookup().findStatic(builds, "written", MethodType.methodType(void.class, ItemStack.class, ModularDesign.class));
                spear = MethodHandles.publicLookup().findStatic(api, "throwSpear", MethodType.methodType(void.class, ServerPlayer.class, ItemStack.class));
            } catch (ReflectiveOperationException | LinkageError e) {
                Feedback.LOGGER.warn("irons: the relic bridge could not be reached ({})", e.toString());
            }
        }
        return imbue != null;
    }

    /** Called whenever a build is written: its relic spell, its imbue slot, a spellbook's slots ({@code api/IronsBuilds}). */
    public static void apply(ItemStack stack, ModularDesign design) {
        if (!present())
            return;
        try {
            imbue.invoke(stack, design);
        } catch (Throwable t) {
            Feedback.LOGGER.warn("irons: a build's spells could not be set ({})", t.toString());
        }
    }

    /** The modular spellbook or staff as Iron's own kind of item, or a plain modular item where Iron's is not there to be one. */
    public static Item caster(String type, Item.Properties properties) {
        if (ModList.get().isLoaded(IronsCompat.ISS))
            try {
                return (Item) Class.forName("io.github.soundgoodizerfan.feedback.compat.irons.api." + type)
                        .getConstructor(Item.Properties.class).newInstance(properties);
            } catch (ReflectiveOperationException | LinkageError e) {
                Feedback.LOGGER.warn("irons: {} could not be made ({})", type, e.toString());
            }
        return type.equals("IronsStaff") ? new io.github.soundgoodizerfan.feedback.modular.item.ModularStaff(properties) : new ModularItem(properties);
    }

    public static boolean throwSpear(ServerPlayer player, ItemStack weapon) {
        if (!present())
            return false;
        try {
            spear.invoke(player, weapon);
            return true;
        } catch (Throwable t) {
            Feedback.LOGGER.warn("irons: the spear could not be thrown ({})", t.toString());
            return false;
        }
    }
}
