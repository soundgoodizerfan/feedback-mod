// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.mca;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.process.RowDone;
import io.github.soundgoodizerfan.feedback.village.VillageStanding;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;

/**
 * Minecraft Comes Alive Reborn (GPL-3.0, {@code net.conczin.mca}) beside Feedback. MCA publishes no artifact, so nothing here is linked: classes
 * and methods are reached by name and reflection, the data side is under {@code data/mca} and {@code data/feedback}, and the mixins are
 * {@code @Pseudo} ones in {@code mixin/mca}. Read for interop names only (villager, brain, memories, criterion and screen classes, the chore tool
 * types, building-type and gift data); no code or asset is copied.
 */
public final class McaCompat {

    public static final String MOD_ID = "mca";

    private McaCompat() {
    }

    /** Called once from {@code Feedback} when MCA is loaded. */
    public static void init() {
        VillageStanding.addHearts(new McaHearts());
        RowDone.LISTENERS.add(new McaBabies());
        if (FMLEnvironment.dist.isClient())
            McaClient.init();
        Feedback.LOGGER.info("mca compat: hearts join village standing, baby rows fire MCA criteria, guards take guns and rounds by right-click, button hook {}",
                FMLEnvironment.dist.isClient() ? "armed" : "client only");
    }

    private static final java.util.Set<String> SEEN = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** Logs once that a mixin hook took (its first use proves it applied; a hook that never logs did not). */
    public static void applied(String what) {
        if (SEEN.add(what))
            Feedback.LOGGER.info("mca compat: hook took: {}", what);
    }

    private static java.lang.reflect.Method itemGate;

    /**
     * True when {@code m} is an MCA villager and the held stack is one of its own tools (editor, needle, comb, gender potions): MCA's {@code interactAt}
     * passes those over so the item's own use runs, and Feedback's counter must not take the click first.
     */
    public static boolean ownsItemUse(net.minecraft.world.entity.Entity m, net.minecraft.world.item.ItemStack held) {
        if (!loaded() || !m.getClass().getName().startsWith("net.conczin.mca."))
            return false;
        try {
            if (itemGate == null || !itemGate.getDeclaringClass().isInstance(m))
                itemGate = m.getClass().getMethod("canInteractWithItemStackInHand", net.minecraft.world.item.ItemStack.class);
            return !(Boolean) itemGate.invoke(m, held);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    public static boolean loaded() {
        return ModList.get().isLoaded(MOD_ID);
    }

    /** MCA's villager and zombie villager types (the creatures that carry things in a hand), for the hot-piece glow. */
    public static List<EntityType<? extends LivingEntity>> carriers() {
        List<EntityType<? extends LivingEntity>> out = new ArrayList<>();
        if (!loaded())
            return out;
        for (String id : new String[] { "male_villager", "female_villager", "male_zombie_villager", "female_zombie_villager" })
            BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.fromNamespaceAndPath(MOD_ID, id))
                    .ifPresent(t -> out.add((EntityType<? extends LivingEntity>) t));
        return out;
    }
}
