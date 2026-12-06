// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import io.github.soundgoodizerfan.feedback.modular.item.ModularCurio;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * Worn charms: an attuned charm fires the burst of its attunement's side on its variant's trigger, centred on the wearer, with the cost,
 * wear, cooldown and charges of any jewel cast ({@link JewelCasts#fire}); two charms of the same side and trigger share a pool. A charm takes no
 * cast slot. Triggers: talisman when hurt, lucky foot on a fall that would hurt, fang on dropping under a third of health, knot while burning
 * or drowning. A guard or movement burst fires on the incoming event, before the damage or landing that set it off.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class JewelCharms {

    private JewelCharms() {
    }

    static final String TALISMAN = "talisman", FOOT = "lucky_foot", FANG = "fang", KNOT = "knot";

    private static String variantOf(ModularDesign design, ModularType type) {
        ModularDesign.Part body = design.part("B");
        ModularType.Role role = type.roles().get("B");
        return body == null || role == null ? null : role.variant(body).map(ModularType.Variant::name).orElse(null);
    }

    /** Fires every group of worn charms that share {@code trigger}. */
    private static void trigger(Player who, String trigger) {
        if (!(who instanceof ServerPlayer p) || p.level().isClientSide)
            return;
        Map<String, List<ItemStack>> groups = new LinkedHashMap<>();
        Map<String, JewelCasts.Spec> specs = new LinkedHashMap<>();
        CuriosApi.getCuriosInventory(p).ifPresent(inv -> inv.findCurios(s -> s.getItem() instanceof ModularCurio && !ModularStacks.broken(s)).forEach(f -> {
            ModularDesign design = ModularStacks.design(f.stack());
            ModularType type = design == null ? null : ModularTypes.known(design.type());
            if (type == null || !design.type().getPath().equals("charm") || !trigger.equals(variantOf(design, type)))
                return;
            MaterialPerks.Attunement best = null;
            for (MaterialPerks.Attunement a : MaterialPerks.attunements(f.stack()))
                if (a.kind().startsWith("cast_") && a.level() > 0 && (best == null || a.level() > best.level()) && JewelCasts.parseKind(a.kind(), true) != null)
                    best = a;
            if (best == null)
                return;
            JewelCasts.Spec spec = JewelCasts.parseKind(best.kind(), true);
            String id = "charm_" + spec.effect() + (spec.mirror() ? "_mirror" : "") + "_" + trigger;
            groups.computeIfAbsent(id, k -> new ArrayList<>()).add(f.stack());
            specs.put(id, spec);
        }));
        groups.forEach((id, stacks) -> {
            boolean did = JewelCasts.fire(p, id, specs.get(id), stacks);
            Feedback.LOGGER.debug("charm {} on {}: {}", id, trigger, did ? "fired" : "did not fire");
        });
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHurt(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player p && event.getAmount() > 0f)
            trigger(p, TALISMAN);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player p && event.getDistance() > 3f && event.getDamageMultiplier() > 0f)
            trigger(p, FOOT);
    }

    @SubscribeEvent
    public static void onHurtDone(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof Player p && p.getHealth() > 0f && p.getHealth() < p.getMaxHealth() / 3f)
            trigger(p, FANG);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player p = event.getEntity();
        if (p.tickCount % 10 == 0 && (p.isOnFire() || p.getAirSupply() <= 0 && p.isEyeInFluid(net.minecraft.tags.FluidTags.WATER)))
            trigger(p, KNOT);
    }
}
