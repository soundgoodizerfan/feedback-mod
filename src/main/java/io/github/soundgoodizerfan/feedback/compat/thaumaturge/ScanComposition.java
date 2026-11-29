// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.thaumaturge;

import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.part.ModularPartItem;
import io.github.soundgoodizerfan.feedback.modular.type.Modular;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.process.MadeOf;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * The research key a built thing is scanned under. Thaumaturge records a scanned item by its id, but one modular id covers every
 * build, so the key also carries each role's material, part kind and variant: each new combination is a new thing to scan.
 * Counts, stock forms, forging and wear are left out. A replacement keeps the plain key, as it scans as the vanilla item it
 * stands for.
 */
public final class ScanComposition {

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("feedback/aspects");
    /** Keys already logged: the readouts ask every frame. */
    private static final Set<ResourceLocation> LOGGED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private ScanComposition() {
    }

    /** {@code base} for a stack that is not built of something, else {@code base} with its composition appended. */
    public static ResourceLocation key(ResourceLocation base, ItemStack stack) {
        if (!(stack.getItem() instanceof Modular || stack.getItem() instanceof ModularPartItem)
                || AspectReplacements.map().containsKey(stack.getItem()))
            return base;
        Set<String> made = new TreeSet<>();
        gather(stack, "", made, 0);
        if (made.isEmpty())
            return base;
        String digest = UUID.nameUUIDFromBytes(String.join(",", made).getBytes(StandardCharsets.UTF_8)).toString();
        ResourceLocation key = base.withSuffix("/" + digest);
        if (LOGGED.add(key))
            LOG.info("scan key {} for {}", key, made);
        return key;
    }

    /** Adds {@code role=material:kind:variant} for each part, a held item's own parts under its role. */
    private static void gather(ItemStack stack, String path, Set<String> out, int depth) {
        if (depth > 4)
            return;
        MadeOf own = stack.get(FDataComponents.MADE_OF.get());
        if (own != null)
            out.add(path + "=" + own.material() + "::" + own.variant());
        ModularDesign design = ModularStacks.design(stack);
        if (design == null)
            return;
        for (ModularDesign.Part part : design.parts()) {
            out.add(path + part.role() + "=" + part.material() + ":" + part.kind() + ":" + part.variant());
            if (!part.sub().isEmpty())
                gather(part.sub(), path + part.role() + "/", out, depth + 1);
        }
    }
}
