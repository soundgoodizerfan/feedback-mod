// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.village;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;


import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * An order in words, built from translation keys the client resolves, so the server can word an order (for the ledger board) without a client
 * class. Bands and names only: never the figures behind them.
 */
public final class OrderWords {

    private OrderWords() {
    }

    /** The type's name: a hafted face (sword, spear) is no item of its own, so the name comes from the type id's item key, not the registry. */
    public static Component typeName(ResourceLocation type) {
        return Component.translatable("item." + type.getNamespace() + "." + type.getPath());
    }

    /**
     * The name of what an order wants: its type, or for a hafted order the head it names ({@code axe_head} is an "Axe", {@code blade} a "Blade"),
     * behind the head shape when it asks for one.
     */
    public static Component typeName(ResourceLocation type, String head, String variant) {
        Component name = head.isEmpty() ? typeName(type)
                : Component.translatable("item." + type.getNamespace() + "." + headWord(head));
        return variant.isEmpty() ? name : Component.translatable("modular.feedback.archetype." + variant).append(" ").append(name);
    }

    public static Component typeName(Order o) {
        return typeName(o.type(), o.head(), o.variant());
    }

    /** A head part's id path as the tool's name key: {@code pickaxe_head} is {@code pickaxe}. */
    private static String headWord(String head) {
        return head.endsWith("_head") ? head.substring(0, head.length() - 5) : head;
    }

    /** The type's icon: its own item, or the haft for a hafted face. */
    public static ItemStack icon(ResourceLocation type) {
        var item = BuiltInRegistries.ITEM.get(type);
        return new ItemStack(item == net.minecraft.world.item.Items.AIR ? io.github.soundgoodizerfan.feedback.registry.FModular.HAFTED_TOOL.get() : item);
    }

    /** One term: {@code noun: word}, a must worded as at least or at most. */
    public static Component term(Order.Term t) {
        String fig = t.fig().name().toLowerCase(Locale.ROOT);
        Component word = Component.translatable("village.feedback.term." + fig + "." + t.band());
        return Component.translatable("village.feedback.line", Component.translatable("village.feedback.noun." + fig),
                t.must() ? Component.translatable("village.feedback.must." + (t.above() ? "above" : "below"), word) : word);
    }

    /** "blade: bronze" or "blade: any metal": the part by the type's own name, then the material or its class. */
    public static Component ask(ResourceLocation type, Order.Ask a) {
        var role = a.role();
        Component what = a.material() != null
                ? Component.translatable("material." + a.material().getNamespace() + "." + a.material().getPath())
                : Component.translatable("village.feedback.ask.class",
                        Component.translatable("feedback.jei.kind." + a.kind().name().toLowerCase(Locale.ROOT)).getString().toLowerCase(Locale.ROOT));
        return Component.translatable("village.feedback.ask", role, what);
    }

    /** What an order asks, as lines: the parts of a tool order, or the stated terms of a dish. */
    public static List<Component> asked(Order o) {
        List<Component> out = new ArrayList<>();
        for (Order.Ask a : o.asks())
            out.add(ask(o.type(), a));
        for (Order.Term t : o.terms())
            out.add(term(t));
        return out;
    }

    /** The asks joined on one line, for a list row. */
    public static Component oneLine(Order o) {
        net.minecraft.network.chat.MutableComponent line = Component.empty();
        boolean first = true;
        for (Component c : asked(o)) {
            if (!first)
                line.append(Component.literal(", "));
            line.append(c);
            first = false;
        }
        return line;
    }
}
