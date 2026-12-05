// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.part;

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
        MadeOf made = stack.get(FDataComponents.MADE_OF.get());
        if (made == null)
            return super.getName(stack);
        Component name = made.variant().isEmpty()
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
        MadeOf made = stack.get(FDataComponents.MADE_OF.get());
        if (made != null && flaw(made) > 0)
            tooltip.add(Component.translatable("tooltip.feedback.part.flaw", flaw(made), ForgeRhythm.MAX_FLAW)
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
        if (made != null)
            made.measures().slots().forEach((name, slot) -> tooltip.add(Component.translatable("tooltip.feedback.part.slot",
                    Component.translatable("modular.feedback.slot." + name),
                    Component.translatable("material." + slot.material().getNamespace() + "." + slot.material().getPath()))
                    .withStyle(net.minecraft.ChatFormatting.GRAY)));
        if (made != null)
            aimed(made, tooltip);
        if (made != null)
            attuned(made, tooltip);
        if (made != null && made.measures().work() != 1f
                && io.github.soundgoodizerfan.feedback.client.tooltip.Readout.exact(io.github.soundgoodizerfan.feedback.instrument.Quantity.FIGURE))
            tooltip.add(Component.translatable("tooltip.feedback.part.worked",
                    io.github.soundgoodizerfan.feedback.client.tooltip.Readout.figure(
                            io.github.soundgoodizerfan.feedback.instrument.Quantity.FIGURE, made.measures().work() * 100f))
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
    }

    /**
     * What the maker cut it to, if a hand did: they remember the figure they set, never how the cut came out (that is the as-built axes, read
     * with an instrument). A machined part has none. The unit and the figure's step come from the role's axis.
     */
    private void aimed(MadeOf made, java.util.List<Component> tooltip) {
        made.measures().aimed().entrySet().stream().sorted(java.util.Map.Entry.comparingByKey()).forEach(e -> {
            io.github.soundgoodizerfan.feedback.modular.type.ModularType.Axis axis = null;
            for (var type : io.github.soundgoodizerfan.feedback.modular.type.ModularTypes.known().values())
                for (var role : type.roles().values())
                    if (axis == null && role.part().isPresent() && role.part().get().item().equals(BuiltInRegistries.ITEM.getKey(this)))
                        axis = role.axes().get(e.getKey());
            Component unit = axis == null || axis.unit().isEmpty() ? Component.empty()
                    : Component.literal(" ").append(Component.translatableWithFallback("modular.feedback.unit." + axis.unit(), axis.unit()));
            String figure = axis != null && axis.grain() < 1f ? String.format(java.util.Locale.ROOT, "%.2f", e.getValue()) : String.valueOf(Math.round(e.getValue()));
            tooltip.add(Component.translatable("tooltip.feedback.part.aimed", Component.translatable("modular.feedback.axis." + e.getKey()), Component.literal(figure).append(unit))
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
        });
    }

    /**
     * The flaw a lone part shows: what its making left, plus what its attunements add to it (overload past its capacity, and each
     * behaviour's own in a role it could fill). The stamp keeps only the former.
     */
    private int flaw(MadeOf made) {
        if (made.measures().attuned().isEmpty())
            return made.flaw();
        var materials = io.github.soundgoodizerfan.feedback.process.MaterialIngredient.materialsNow();
        var part = AttunementField.single(made.measures().attuned(), materials.get(made.material()), materials);
        net.minecraft.resources.ResourceLocation item = BuiltInRegistries.ITEM.getKey(this);
        for (var type : io.github.soundgoodizerfan.feedback.modular.type.ModularTypes.known().values())
            for (var role : type.roles().values())
                if (role.part().isPresent() && role.part().get().item().equals(item))
                    return Math.max(0, Math.min(ForgeRhythm.MAX_FLAW, made.flaw() + part.flaw(role.name(), role.cls())));
        return Math.max(0, Math.min(ForgeRhythm.MAX_FLAW, made.flaw() + part.overload()));
    }

    /** The attunement lines of a lone part (shaped, a cutter head, or raw stock the enchanting table stamped), at their acting levels. */
    public static void attuned(MadeOf made, java.util.List<Component> tooltip) {
        var materials = io.github.soundgoodizerfan.feedback.process.MaterialIngredient.materialsNow();
        var resolved = AttunementField.single(made.measures().attuned(), materials.get(made.material()), materials);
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
