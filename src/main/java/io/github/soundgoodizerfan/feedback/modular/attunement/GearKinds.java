// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.modular.bake.CurioTuning;
import io.github.soundgoodizerfan.feedback.modular.item.ModularCurio;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.part.ModularBackpack;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * What a creature wears for the worn-kind readings: its armour and, for a player, the pack on its back. A pack's shell and
 * hard liner carry the armour kinds of a plate and a lining (the attunement rows say which), so every effect that reads worn
 * parts reads the pack through here.
 */
public final class GearKinds {

    private GearKinds() {
    }

    /** Armour pieces, the worn pack and the worn passive jewels. Allocates; call gated. */
    public static List<ItemStack> worn(LivingEntity wearer) {
        List<ItemStack> out = new ArrayList<>(5);
        wearer.getArmorSlots().forEach(out::add);
        if (wearer instanceof Player p) {
            ItemStack pack = ModularBackpack.wornStack(p);
            if (!pack.isEmpty())
                out.add(pack);
        }
        out.addAll(jewels(wearer));
        return out;
    }

    /**
     * The whole modular jewels (pendant, circlet, mask) a creature wears in Curios slots: they carry the face-piece and lining rows of the
     * armour attunements, at half a level ({@code MaterialPerks.attunements}). Nothing for a creature with no Curios inventory.
     */
    public static List<ItemStack> jewels(LivingEntity wearer) {
        List<ItemStack> out = new ArrayList<>(3);
        top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(wearer).ifPresent(inv -> inv
                .findCurios(s -> s.getItem() instanceof ModularCurio && !ModularStacks.broken(s) && isJewel(s))
                .forEach(found -> out.add(found.stack())));
        return out;
    }

    /** Whether the stack is a passive jewel: a pendant, circlet or mask. */
    public static boolean isJewel(ItemStack stack) {
        ModularDesign design = ModularStacks.design(stack);
        return design != null && CurioTuning.PASSIVE_JEWELS.contains(design.type().getPath());
    }

    /** Levels of {@code kind} on the pack a player wears (0 with none). */
    public static int packLevel(Player p, String kind) {
        ItemStack pack = ModularBackpack.wornStack(p);
        return pack.isEmpty() ? 0 : TideKinds.level(pack, kind);
    }

    /** Share of a pack's carry rating its strap parts leave: clamp holds more, slip lets the load ride and carries less. */
    private static final float CARRY_PER_LEVEL = 0.08f;
    /** Share of misuse wear one level of slip turns into slipping instead. */
    private static final float SLIP_WEAR_PER_LEVEL = 0.5f;

    public static float carryShare(ItemStack bag) {
        return Math.max(0.3f, 1f + CARRY_PER_LEVEL * (TideKinds.level(bag, "clamp") - TideKinds.level(bag, "slip")));
    }

    /** The wear a pack takes from {@code amount} of misuse: soak turns whole points away, slip turns a share into slipping. */
    public static int packWear(ItemStack bag, int amount) {
        float share = 1f / (1f + SLIP_WEAR_PER_LEVEL * TideKinds.level(bag, "slip"));
        float want = WardKinds.soak(bag, amount) * share;
        int whole = (int) want;
        return java.util.concurrent.ThreadLocalRandom.current().nextFloat() < want - whole ? whole + 1 : whole;
    }
}
