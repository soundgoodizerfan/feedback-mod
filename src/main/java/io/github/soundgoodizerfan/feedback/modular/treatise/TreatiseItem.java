// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.treatise;

import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;
import io.github.soundgoodizerfan.feedback.registry.FEngineering;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * One numbered volume of a {@link School}'s treatise. Holding it (in the inventory, in a {@link TreatiseBinderItem}, or in a shelf beside
 * the Blueprint Table) lets the table draw blueprints of that school's types. It is a tool you keep, never used up; anyone holding it can draw.
 */
public class TreatiseItem extends Item {

    private final School school;
    private final int volume;

    public TreatiseItem(School school, int volume, Properties properties) {
        super(properties);
        this.school = school;
        this.volume = volume;
    }

    /** Which volume of the school's treatise this is, from 1. */
    public int volume() {
        return volume;
    }

    public School school() {
        return school;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.feedback.treatise").withStyle(ChatFormatting.GRAY));
        // The age whose specimen yields it (display only; reading is never gated on an age).
        io.github.soundgoodizerfan.feedback.process.Ages.get().ofVolume(school.id(), volume).ifPresent(a ->
                tooltip.add(Component.translatable("tooltip.feedback.treatise_age", Component.translatable("age." + a.id().getNamespace() + "." + a.id().getPath()))
                        .withStyle(ChatFormatting.GRAY)));
        // How well its specimen was read: good notes help whoever assembles with the volume held (never a gate).
        Float notes = stack.get(io.github.soundgoodizerfan.feedback.registry.FModular.NOTES.get());
        if (notes != null)
            tooltip.add(Component.translatable("tooltip.feedback.treatise_notes." + (notes < 0.3f ? 0 : notes < 0.55f ? 1 : notes < 0.78f ? 2 : notes < 0.92f ? 3 : 4))
                    .withStyle(ChatFormatting.DARK_GREEN));
        listing(context).forEach(line -> tooltip.add(Component.literal(line).withStyle(ChatFormatting.DARK_AQUA)));
    }

    /** Characters a tooltip line of the listing runs to before it wraps. */
    private static final int LINE = 64;

    /**
     * What the volume lets you draw or build, as wrapped lines of names, read from the loaded data and never from a list kept here: every
     * type of its volume (a hafted head kind is a type too), each variant and addon role that names the volume (a servo on armour), and the
     * result of every Engineering Table recipe that names it.
     */
    private List<String> listing(TooltipContext context) {
        java.util.Set<String> names = new java.util.TreeSet<>();
        for (var e : ModularTypes.known().entrySet()) {
            ModularType type = e.getValue();
            String path = e.getKey().getPath();
            String typeName = Component.translatableWithFallback("item." + e.getKey().getNamespace() + "." + path, path.replace('_', ' ')).getString();
            if (names(type.school()))
                names.add(typeName);
            for (ModularType.Role role : type.roles().values()) {
                if (role.part().isPresent())
                    for (ModularType.Variant v : role.part().get().variants())
                        if (names(v.school()))
                            names.add(Component.translatableWithFallback("modular.feedback.archetype." + v.name(), v.name().replace('_', ' ')).getString()
                                    + " (" + typeName + ")");
                if (names(role.school()))
                    names.add(Component.translatableWithFallback("modular.feedback.role." + role.name(), role.name()).getString() + " (" + typeName + ")");
            }
        }
        if (context.level() != null)
            for (var holder : context.level().getRecipeManager().getAllRecipesFor(FEngineering.TYPE.get())) {
                if (!names(holder.value().school()))
                    continue;
                ItemStack result = holder.value().getResultItem(context.registries());
                if (!result.isEmpty())
                    names.add(result.getHoverName().getString());
            }
        List<String> lines = new java.util.ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String name : names) {
            if (!line.isEmpty() && line.length() + name.length() + 2 > LINE) {
                lines.add(line + ",");
                line.setLength(0);
            }
            line.append(line.isEmpty() ? "" : ", ").append(name);
        }
        if (!line.isEmpty())
            lines.add(line.toString());
        return lines;
    }

    /** Whether a school field names this volume, alone or among several. */
    private boolean names(String field) {
        for (School.Need n : School.needs(field))
            if (n.school() == school && n.volume() == volume)
                return true;
        return false;
    }
}
