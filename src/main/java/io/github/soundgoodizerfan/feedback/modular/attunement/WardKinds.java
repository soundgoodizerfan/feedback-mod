// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The runtime kinds of the Ward effect. Registers its handlers with
 * {@link AttunementKinds} for the three shared moments, and subscribes to any other event itself, reading a part's
 * attunements through {@link MaterialPerks#attunements}.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class WardKinds {

    /** Give, the flip of soak: extra points of wear a level costs a part per point, and the share of a blow a level takes off the wearer (the most the outfit can), which the parts wear for. [OPEN] until played */
    private static final float GIVE_WEAR_PER_LEVEL = 0.5f, GIVE_SHARE_PER_LEVEL = 0.1f, GIVE_SHARE_MOST = 0.5f, GIVE_WORN_PER_POINT = 0.5f;

    private WardKinds() {
    }

    /**
     * What a use costs a Ward-soaked tool: each point of wear is turned away with chance {@code n / (n + 1)}, {@code n}
     * being the Ward levels across its parts (Unbreaking's odds). Called from {@link ModularStacks#cap}, so it only
     * ever shortens wear a use or a misuse already caused.
     */
    public static int soak(ItemStack stack, int amount) {
        if (io.github.soundgoodizerfan.feedback.combat.cast.JewelCasts.marked(stack, "nowear"))
            return 0;
        int n = levels(stack), give = kindLevels(stack, "give");
        if (n == 0 && give == 0)
            return amount;
        int kept = 0;
        for (int i = 0; i < amount; i++)
            if (java.util.concurrent.ThreadLocalRandom.current().nextInt(n + 1) == 0)
                kept++;
        // Give: each point that gets through costs more, a whole point per two levels and the odd half by chance.
        float extra = give * GIVE_WEAR_PER_LEVEL * kept;
        return kept + (int) extra + (java.util.concurrent.ThreadLocalRandom.current().nextFloat() < extra - (int) extra ? 1 : 0);
    }

    private static int kindLevels(ItemStack stack, String kind) {
        return level(stack, kind);
    }

    /** The Ward levels across {@code stack}'s parts. A gun's bore wear is divided by {@code levels + 1}, the same odds as a tool's. */
    public static int levels(ItemStack stack) {
        int n = 0;
        for (MaterialPerks.Attunement a : MaterialPerks.attunements(stack))
            if (a.kind().equals("soak"))
                n += a.level();
        return n;
    }

    /**
     * The share of a machine's wear that gets through its soaking parts: {@code 1 / (levels + 1)}, the mean of {@link #soak}'s odds,
     * for wear that is a fraction of condition and not whole points. {@code design} is what the machine was built from (null: none).
     * Misuse still wears; this only turns some of it away.
     */
    public static float wearShare(io.github.soundgoodizerfan.feedback.modular.schema.GearBuild design) {
        int n = 0;
        for (MaterialPerks.Attunement a : MaterialPerks.attunements(design))
            if (a.kind().equals("soak"))
                n += a.level();
        int give = 0;
        for (MaterialPerks.Attunement a : MaterialPerks.attunements(design))
            if (a.kind().equals("give"))
                give += a.level();
        return (1f + give * GIVE_WEAR_PER_LEVEL) / (n + 1);
    }

    /** A part that gives: the blow is turned off the wearer by a share and the part wears for it. */
    @SubscribeEvent
    public static void onGive(LivingIncomingDamageEvent event) {
        LivingEntity wearer = event.getEntity();
        if (wearer.level().isClientSide)
            return;
        java.util.Map<ItemStack, Integer> giving = new java.util.LinkedHashMap<>();
        int total = 0;
        for (ItemStack worn : GearKinds.worn(wearer)) {
            int n = level(worn, "give");
            if (n > 0) {
                giving.put(worn, n);
                total += n;
            }
        }
        if (total == 0)
            return;
        float taken = event.getAmount() * Math.min(GIVE_SHARE_MOST, total * GIVE_SHARE_PER_LEVEL);
        event.setAmount(event.getAmount() - taken);
        for (var e : giving.entrySet()) {
            ItemStack piece = e.getKey();
            int wear = Math.max(1, Math.round(taken * GIVE_WORN_PER_POINT * e.getValue() / total));
            if (piece.isDamageableItem())
                piece.setDamageValue(Math.max(piece.getDamageValue(), Math.min(piece.getMaxDamage() - 1, piece.getDamageValue() + wear)));
        }
    }

    public static void register() {
    }

    /**
     * The written damage ward: a damage type tagged {@code feedback:element/<element>} (or {@code <element>_mirror}) is cut by the
     * levels of kind {@code ward_<tag>} on the worn armour and a raised shield, from the plain world and from spells alike.
     */
    @SubscribeEvent
    public static void onIncoming(LivingIncomingDamageEvent event) {
        LivingEntity wearer = event.getEntity();
        if (wearer.level().isClientSide)
            return;
        for (AttunementElement element : AttunementElement.values())
            for (boolean mirror : new boolean[] {false, true}) {
                String side = element.getSerializedName() + (mirror ? "_mirror" : "");
                if (!event.getSource().is(TagKey.create(Registries.DAMAGE_TYPE, Feedback.id("element/" + side))))
                    continue;
                String kind = "ward_" + side;
                int levels = 0;
                for (ItemStack worn : wearer.getArmorSlots())
                    levels += level(worn, kind);
                for (ItemStack jewel : GearKinds.jewels(wearer))
                    levels += level(jewel, kind);
                if (wearer.isBlocking())
                    levels += level(wearer.getUseItem(), kind);
                levels += lee(wearer, event.getSource(), kind);
                if (levels == 0)
                    return;
                float cut = Math.min(ModularTuning.WRITTEN_WARD_MOST, ModularTuning.WRITTEN_WARD_PER_LEVEL * levels);
                Feedback.LOGGER.debug("written ward: {} level {} on {} takes {} off {}", kind, levels, wearer.getName().getString(), cut,
                        event.getAmount());
                event.setAmount(event.getAmount() * (1f - cut));
                return;
            }
    }

    /**
     * The ward levels of the placed machines that stand between a blow's source and its victim: a housing whose casing is warded
     * against the element takes the blow for what is behind it. Each machine counts once, along the line from the source to the victim.
     */
    private static int lee(LivingEntity victim, net.minecraft.world.damagesource.DamageSource source, String kind) {
        net.minecraft.world.phys.Vec3 from = source.getSourcePosition();
        if (from == null)
            return 0;
        net.minecraft.world.phys.Vec3 to = victim.getBoundingBox().getCenter();
        int steps = (int) Math.min(LEE_REACH * 2, Math.ceil(from.distanceTo(to) * 2));
        java.util.Set<net.minecraft.core.BlockPos> seen = new java.util.HashSet<>();
        int n = 0;
        for (int i = 1; i < steps; i++) {
            net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.containing(from.lerp(to, (double) i / steps));
            if (!seen.add(at) || at.equals(victim.blockPosition()))
                continue;
            net.minecraft.world.level.block.entity.BlockEntity be = victim.level().getBlockEntity(at);
            if (be != null)
                n += MachineAura.levelsOf(be).getOrDefault(kind, 0);
        }
        if (n > 0)
            Feedback.LOGGER.debug("written ward lee: {} level {} of machines between {} and the blow", kind, n, victim.getName().getString());
        return n;
    }

    private static final int LEE_REACH = 16;

    private static int level(ItemStack stack, String kind) {
        int n = 0;
        if (!stack.isEmpty())
            for (MaterialPerks.Attunement a : MaterialPerks.attunements(stack))
                if (a.kind().equals(kind))
                    n += a.level();
        return n;
    }
}
