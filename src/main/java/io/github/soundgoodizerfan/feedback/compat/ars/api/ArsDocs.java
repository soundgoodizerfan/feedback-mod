// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

import com.hollingsworth.arsnouveau.api.documentation.DocCategory;
import com.hollingsworth.arsnouveau.api.documentation.ReloadDocumentationEvent;
import com.hollingsworth.arsnouveau.api.documentation.builder.DocEntryBuilder;
import com.hollingsworth.arsnouveau.api.registry.DocumentationRegistry;
import com.hollingsworth.arsnouveau.setup.registry.BlockRegistry;
import com.hollingsworth.arsnouveau.setup.registry.ItemsRegistry;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.registry.FItems;

import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Feedback's entries in the Ars Nouveau guide book, written in the book's own plain manual voice. The book is not Patchouli: entries are
 * built with its own builder and registered on its documentation event, which fires again on every world load (so adding is idempotent: an
 * entry registered twice overwrites itself). Client only: {@link ArsApi#init} calls {@link #init} on the client.
 *
 * <p>Taken from Ars Nouveau (All Rights Reserved; reading allowed by its owner for compatibility): the documentation event
 * {@code ReloadDocumentationEvent.AddEntries}, {@code DocEntryBuilder} and {@code DocumentationRegistry.registerEntry}, and the book's voice
 * as a style to match. Rejected: its pages' text and layout (every sentence here is written for Feedback), and recipe pages (an Engineering
 * Table recipe does not render as one, so ingredients are named in the text).
 */
final class ArsDocs {

    private ArsDocs() {
    }

    static void init() {
        NeoForge.EVENT_BUS.addListener(ArsDocs::add);
    }

    private static void add(ReloadDocumentationEvent.AddEntries event) {
        item(DocumentationRegistry.SOURCE, FItems.SOURCE_GAUGE.get(), 900, BlockRegistry.SOURCE_JAR.asItem());
        item(DocumentationRegistry.SOURCE, FItems.SOURCE_HEARTH.get(), 910, BlockRegistry.SOURCE_JAR.asItem());
        for (int i = 0; i < Sourcelinks.LINKS.size(); i++)
            item(DocumentationRegistry.SOURCE, Sourcelinks.LINKS.get(i).get(), 920 + i, BlockRegistry.SOURCE_JAR.asItem());
        item(DocumentationRegistry.CRAFTING, FItems.SPELL_RECEIVER.get(), 900, BlockRegistry.SPELL_SENSOR.asItem());
        item(DocumentationRegistry.CRAFTING, io.github.soundgoodizerfan.feedback.registry.FWeapons.SOURCE_TUNER.get(), 910, BlockRegistry.SCRIBES_BLOCK.asItem());
        named(DocumentationRegistry.GETTING_STARTED, "machines_and_spells", FItems.SPELL_RECEIVER.get(), 900);
        named(DocumentationRegistry.FIELD_GUIDE, "magical_fibres", ItemsRegistry.MAGE_FIBER.asItem(), 900);
        named(DocumentationRegistry.ENCHANTING, "feedback_rites", BlockRegistry.ENCHANTING_APP_BLOCK.asItem(), 900);
        named(DocumentationRegistry.ARMOR, "feedback_mage_armor", ItemsRegistry.ARCHMAGE_SPELLBOOK.asItem(), 900);
    }

    /** An entry for one of Feedback's items, titled with its name, its text under {@code feedback.page1.<id>}. */
    private static void item(DocCategory category, ItemLike item, int sort, ItemLike connected) {
        DocEntryBuilder builder = new DocEntryBuilder(Feedback.MOD_ID, category, item).withSortNum(sort).withLocalizedText(item).addConnectedSearch(connected);
        DocumentationRegistry.registerEntry(category, builder.build());
    }

    /** An entry with its own title ({@code feedback.page.<name>}) and text ({@code feedback.page1.<name>}), shown under {@code icon}. */
    private static void named(DocCategory category, String name, ItemLike icon, int sort) {
        DocEntryBuilder builder = new DocEntryBuilder(Feedback.MOD_ID, category, name).withSortNum(sort).withIcon(icon).withLocalizedText();
        DocumentationRegistry.registerEntry(category, builder.build());
    }
}
