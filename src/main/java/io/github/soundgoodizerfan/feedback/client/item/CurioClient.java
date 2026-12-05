// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.item;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.combat.gear.CombatGear;
import io.github.soundgoodizerfan.feedback.combat.gear.GearTuning;
import io.github.soundgoodizerfan.feedback.modular.bake.CurioTuning;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * What worn curios do to the wearer's own view: spectacles bring the far closer while crouched, a dark lens
 * dims the world, and a worn instrument reads out in the top left corner.
 */
public final class CurioClient {

    private CurioClient() {
    }

    /** The first worn whole curio of the type {@code id}, or empty. */
    private static ItemStack worn(LocalPlayer player, String id) {
        return CuriosApi.getCuriosInventory(player)
                .flatMap(inv -> inv.findFirstCurio(s -> s.is(FModular.curio(id)) && !ModularStacks.broken(s)))
                .map(r -> r.stack()).orElse(ItemStack.EMPTY);
    }

    @EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
    public static final class Zoom {
        @SubscribeEvent
        public static void onFov(ComputeFovModifierEvent event) {
            if (!(event.getPlayer() instanceof LocalPlayer player) || !player.isCrouching() || player.isScoping()
                    || !Minecraft.getInstance().options.getCameraType().isFirstPerson())
                return;
            ModularFigures f = ModularStacks.figures(worn(player, "spectacles"));
            if (f != null && f.get(Fig.MAGNIFICATION) > 1f)
                event.setNewFovModifier(event.getNewFovModifier() / f.get(Fig.MAGNIFICATION));
        }
    }

    @EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Layers {
        @SubscribeEvent
        public static void register(RegisterGuiLayersEvent event) {
            event.registerBelowAll(Feedback.id("curio_tint"), CurioClient::tint);
            event.registerAboveAll(Feedback.id("curio_instrument"), CurioClient::readings);
        }
    }

    /** The darkest lens takes this share of the view. */
    private static final float DARKEST = 0.35f;

    private static void tint(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.options.getCameraType().isFirstPerson())
            return;
        float glare = CombatGear.of(mc.player).glareCut();
        int alpha = Math.round(255 * DARKEST * Math.min(1f, glare / CurioTuning.SPECTACLE_GLARE));
        if (alpha > 0)
            g.fill(0, 0, g.guiWidth(), g.guiHeight(), alpha << 24);
    }

    private static void readings(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen())
            return;
        List<Component> lines = new ArrayList<>();
        CuriosApi.getCuriosInventory(mc.player).ifPresent(inv -> inv
                .findCurios(s -> s.is(FModular.curio("instrument")) && !ModularStacks.broken(s))
                .forEach(r -> reading(mc, r.stack(), lines)));
        int y = 4;
        for (Component line : lines) {
            int w = mc.font.width(line);
            GuiStyle.hudCard(g, 4, y, 4 + w + 10, y + 14, 1f);
            g.drawString(mc.font, line, 9, y + 3, 0xFF000000 | GuiSkin.VANILLA.ink() & 0xFFFFFF, false);
            y += 17;
        }
    }

    /** The coarsest steps a soft dial reads in (minutes, degrees, blocks), and the share of them a perfectly hard one takes off. */
    private static final float CLOCK_STEP = 60f, COMPASS_STEP = 45f, HEIGHT_STEP = 16f, DIAL_GAIN = 0.9f;

    /** One instrument's line, quantised to what its dial's metal holds. */
    private static void reading(Minecraft mc, ItemStack stack, List<Component> lines) {
        ModularDesign design = ModularStacks.design(stack);
        ModularType type = design == null ? null : ModularTypes.known(design.type());
        ModularDesign.Part dial = design == null ? null : design.part("D");
        if (type == null || dial == null)
            return;
        Material metal = ClientMaterials.get().get(dial.material());
        float fine = 1f - DIAL_GAIN * (metal == null ? 0f : GearTuning.saturate(metal.hardness().value(), GearTuning.HARDNESS_HALF));
        String shape = type.roles().get("D").variant(dial).map(ModularType.Variant::name).orElse("");
        switch (shape) {
            case "compass_dial" -> {
                // 0 is north, turning clockwise
                float heading = Mth.positiveModulo(mc.player.getYRot() + 180f, 360f);
                int step = Math.max(1, Math.round(COMPASS_STEP * fine));
                lines.add(Component.translatable("hud.feedback.instrument.heading", Math.round(heading / step) * step % 360));
            }
            case "pressure_dial" -> {
                int step = Math.max(1, Math.round(HEIGHT_STEP * fine));
                int height = Math.floorDiv(mc.player.blockPosition().getY(), step) * step;
                String sky = mc.level.isThundering() ? "storm" : mc.level.isRaining() ? "rain" : "fair";
                lines.add(Component.translatable("hud.feedback.instrument.height", height, Component.translatable("hud.feedback.instrument." + sky)));
            }
            default -> {
                int step = Math.max(1, Math.round(CLOCK_STEP * fine));
                // day tick 0 is six in the morning
                int minutes = (int) ((mc.level.getDayTime() + 6000L) % 24000L * 1440L / 24000L) / step * step;
                lines.add(Component.translatable("hud.feedback.instrument.time", String.format("%02d:%02d", minutes / 60, minutes % 60)));
            }
        }
    }
}
