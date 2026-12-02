// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.guide;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import guideme.compiler.PageCompiler;
import guideme.compiler.tags.BlockTagCompiler;
import guideme.document.block.LytBlock;
import guideme.document.block.LytBlockContainer;
import guideme.document.block.recipes.LytCraftingRecipe;
import guideme.libs.mdast.mdx.model.MdxJsxElementFields;
import io.github.soundgoodizerfan.feedback.client.card.CardKinds;
import io.github.soundgoodizerfan.feedback.client.card.CardView;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * {@code <feedback:Recipes id="..."/>}: what a wiki {@code ```recipe} line names, resolved when the page is opened. The id is a recipe id
 * (that recipe), an item id (how it is crafted, else every card that makes it) or {@code item@category} (every card of that category
 * that holds the item), the same three things the web wiki's recipe blocks mean ({@code wiki-site/hooks.py}).
 */
public class RecipesTag extends BlockTagCompiler {

    /** Cards a single tag may add, so one common item does not fill a page. */
    private static final int MOST = 8;
    /** A block slower than this to resolve is logged: it is felt as a stall when the page opens. */
    private static final long SLOW_MS = 100;
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();

    @Override
    public Set<String> getTagNames() {
        return Set.of("feedback:Recipes");
    }

    @Override
    protected void compile(PageCompiler compiler, LytBlockContainer parent, MdxJsxElementFields el) {
        String id = el.getAttributeString("id", "");
        if (id.isEmpty()) {
            parent.appendError(compiler, "id is required", el);
            return;
        }
        var level = Minecraft.getInstance().level;
        if (level == null) {
            parent.appendError(compiler, "recipes show only in a world: " + id, el);
            return;
        }
        long start = System.nanoTime();
        List<LytBlock> blocks = resolve(id, level.getRecipeManager());
        long millis = (System.nanoTime() - start) / 1_000_000;
        if (millis >= SLOW_MS)
            LOG.info("guide recipe block {} took {} ms ({} cards)", id, millis, blocks.size());
        else
            LOG.debug("guide recipe block {} took {} ms ({} cards)", id, millis, blocks.size());
        if (blocks.isEmpty())
            parent.appendError(compiler, "no recipe or card for " + id, el);
        blocks.forEach(parent::append);
    }

    @SuppressWarnings("unchecked")
    static List<LytBlock> resolve(String spec, net.minecraft.world.item.crafting.RecipeManager manager) {
        List<LytBlock> out = new ArrayList<>();
        int at = spec.indexOf('@');
        ResourceLocation id = ResourceLocation.tryParse(at < 0 ? spec : spec.substring(0, at));
        if (id == null)
            return out;
        if (at >= 0) {
            Item item = BuiltInRegistries.ITEM.get(id);
            String category = spec.substring(at + 1);
            if (category.equals("minecraft:crafting")) {
                for (RecipeHolder<CraftingRecipe> r : manager.getAllRecipesFor(RecipeType.CRAFTING))
                    if (out.size() < MOST && r.value().getResultItem(Minecraft.getInstance().level.registryAccess()).is(item))
                        out.add(new LytCraftingRecipe(r));
                return out;
            }
            for (CardView card : CardKinds.of(category))
                if (out.size() < MOST && card.involves(item))
                    out.add(new LytCard(card));
            return out;
        }
        var holder = manager.byKey(id);
        if (holder.isPresent()) {
            if (holder.get().value() instanceof CraftingRecipe)
                out.add(new LytCraftingRecipe((RecipeHolder<CraftingRecipe>) (RecipeHolder<?>) holder.get()));
            else if (holder.get().value() instanceof io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringRecipe e)
                out.add(new LytCard(io.github.soundgoodizerfan.feedback.client.card.cards.EngineeringCard.of(holder.get().id(), e)));
            return out;
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        for (RecipeHolder<CraftingRecipe> r : manager.getAllRecipesFor(RecipeType.CRAFTING))
            if (out.size() < MOST && r.value().getResultItem(Minecraft.getInstance().level.registryAccess()).is(item))
                out.add(new LytCraftingRecipe(r));
        for (var eng : manager.getAllRecipesFor(io.github.soundgoodizerfan.feedback.registry.FEngineering.TYPE.get()))
            if (out.size() < MOST && eng.value().getResultItem(Minecraft.getInstance().level.registryAccess()).is(item))
                out.add(new LytCard(io.github.soundgoodizerfan.feedback.client.card.cards.EngineeringCard.of(eng.id(), eng.value())));
        if (out.isEmpty())
            for (String kind : CardKinds.ids())
                if (!kind.equals(io.github.soundgoodizerfan.feedback.client.card.cards.EngineeringCard.KIND))
                  for (CardView card : CardKinds.of(kind))
                    if (card.makes(item) && out.size() < MOST)
                        out.add(new LytCard(card));
        return out;
    }
}
