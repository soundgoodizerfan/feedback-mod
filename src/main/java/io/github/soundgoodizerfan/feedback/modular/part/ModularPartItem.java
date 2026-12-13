// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.part;

import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.item.FormBlock;
import io.github.soundgoodizerfan.feedback.process.MadeOf;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementField;
import io.github.soundgoodizerfan.feedback.modular.bench.ForgeRhythm;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * One kind of shaped part -- a pickaxe head, a sword blade, a helmet's plate -- in any material:
 * the material rides on the stack ({@link MadeOf}), so the name is a pattern over the material's
 * ({@code form.feedback.pickaxe_head} = {@code %s Pickaxe Head}) and the sprite is tinted by it.
 * No behaviour: what it does is decided when it is set into a tool.
 */
public class ModularPartItem extends Item {

    public ModularPartItem(Properties properties) {
        super(properties);
    }

    /** A lens in one hand with grit in the other is lapped by hand ({@link LensLapping}). */
    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player,
                                                                       net.minecraft.world.InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(io.github.soundgoodizerfan.feedback.registry.FTags.LENSES))
            return super.use(level, player, hand);
        return LensLapping.use(level, player, hand, stack);
    }

    @Override
    public Component getName(ItemStack stack) {
        GearBuild.Fill made = stack.get(FModular.FILL.get());
        if (made == null)
            return super.getName(stack);
        var gp = GearData.known().parts().get(made.part());
        boolean standard = gp != null && !gp.variants().isEmpty() && gp.variants().get(0).name().equals(made.variant());
        Component name = made.variant().isEmpty() || standard
                ? FormBlock.name(made.material(), BuiltInRegistries.ITEM.getKey(this).getPath())
                : Component.translatable("modular.feedback.variant_of",
                        Component.translatable("material." + made.material().getNamespace() + "." + made.material().getPath()),
                        Component.translatable("modular.feedback.variant." + made.variant()));
        int flaw = flaw(made);
        if (flaw > 0)
            name = Component.translatable("modular.feedback.flaw." + flaw, name);
        return name;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> tooltip,
                                net.minecraft.world.item.TooltipFlag flag) {
        GearBuild.Fill made = stack.get(FModular.FILL.get());
        if (made != null && flaw(made) > 0)
            tooltip.add(Component.translatable("tooltip.feedback.part.flaw", flaw(made), ForgeRhythm.MAX_FLAW)
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
        if (made != null)
            made.materials().forEach((name, id) -> {
                if (!id.equals(made.material()))
                    tooltip.add(Component.translatable("tooltip.feedback.part.slot",
                            Component.translatable("modular.feedback.slot." + name),
                            Component.translatable("material." + id.getNamespace() + "." + id.getPath()))
                            .withStyle(net.minecraft.ChatFormatting.GRAY));
            });
        if (made != null)
            aimed(made, tooltip);
        if (made != null)
            attuned(made, tooltip);
        if (made != null && made.work() != 1f
                && io.github.soundgoodizerfan.feedback.client.tooltip.Readout.exact(io.github.soundgoodizerfan.feedback.instrument.Quantity.FIGURE))
            tooltip.add(Component.translatable("tooltip.feedback.part.worked",
                    io.github.soundgoodizerfan.feedback.client.tooltip.Readout.figure(
                            io.github.soundgoodizerfan.feedback.instrument.Quantity.FIGURE, made.work() * 100f))
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
    }

    /**
     * What the maker cut it to, if a hand did: they remember the figure they set, never how the cut came out (that is the as-built axes, read
     * with an instrument). A machined part has none. The unit and the figure's step come from the role's axis.
     */
    private void aimed(GearBuild.Fill made, java.util.List<Component> tooltip) {
        io.github.soundgoodizerfan.feedback.modular.schema.GearPart gp = GearData.known().parts().get(made.part());
        made.aimed().entrySet().stream().sorted(java.util.Map.Entry.comparingByKey()).forEach(e -> {
            io.github.soundgoodizerfan.feedback.modular.schema.GearAxis axis = gp == null ? null : gp.axes().get(e.getKey());
            Component unit = axis == null || axis.unit().isEmpty() ? Component.empty()
                    : Component.literal(" ").append(Component.translatableWithFallback("modular.feedback.unit." + axis.unit(), axis.unit()));
            String figure = axis != null && axis.grain() < 1f ? String.format(java.util.Locale.ROOT, "%.2f", e.getValue()) : String.valueOf(Math.round(e.getValue()));
            tooltip.add(Component.translatable("tooltip.feedback.part.aimed", Component.translatable("modular.feedback.axis." + e.getKey()), Component.literal(figure).append(unit))
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
        });
    }

    /**
     * The flaw a lone part shows: what its making left, plus what its attunements add to it (overload past its capacity, and each
     * behaviour's own in a socket it could fill). The stamp keeps only the former.
     */
    private int flaw(GearBuild.Fill made) {
        if (made.attuned().isEmpty())
            return made.flaw();
        var materials = io.github.soundgoodizerfan.feedback.process.MaterialIngredient.materialsNow();
        var part = AttunementField.single(made.attuned(), materials.get(made.material()), materials);
        io.github.soundgoodizerfan.feedback.modular.schema.GearPart gp = GearData.known().parts().get(made.part());
        if (gp != null)
            for (var type : GearData.known().types().values())
                for (var socket : type.sockets().entrySet())
                    if (socket.getValue().wants().answeredBy(gp))
                        return Math.max(0, Math.min(ForgeRhythm.MAX_FLAW, made.flaw() + part.flaw(socket.getKey(), socket.getValue().wants().word())));
        return Math.max(0, Math.min(ForgeRhythm.MAX_FLAW, made.flaw() + part.overload()));
    }

    /** The attunement lines of a lone part (shaped, a cutter head, or raw stock the enchanting table stamped), at their acting levels. */
    public static void attuned(GearBuild.Fill made, java.util.List<Component> tooltip) {
        var materials = io.github.soundgoodizerfan.feedback.process.MaterialIngredient.materialsNow();
        var resolved = AttunementField.single(made.attuned(), materials.get(made.material()), materials);
        resolved.acting().forEach((effect, level) -> {
            var line = Component.translatable("tooltip.feedback.part.attuned",
                    Component.translatable("attunement.feedback." + effect.id().getPath() + (level < 0 ? ".mirror" : "")), Math.abs(level))
                    .withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE);
            int way = resolved.grain().getOrDefault(effect, 0);
            if (way != 0)
                line.append(Component.translatable("tooltip.feedback.attuned.grain." + (way > 0 ? "with" : "against")));
            tooltip.add(line);
        });
    }
}
