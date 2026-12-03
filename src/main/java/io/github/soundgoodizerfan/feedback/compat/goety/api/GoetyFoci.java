// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.goety.api;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.api.magic.SpellType;
import com.Polarice3.Goety.common.items.magic.MagicFocus;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.magic.NuclearWorks;
import io.github.soundgoodizerfan.feedback.compat.magic.UtilityWorks;
import io.github.soundgoodizerfan.feedback.registry.FCreativeTabs;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Feedback's Goety foci: the thirteen nuclear spells, filed under Void (so void robes and crown help them), and the eleven utility foci,
 * one to a school. They exist only with Goety. All figures invented.
 *
 * <p>Taken from Goety (Polarice3; MIT, {@code com/Polarice3/**} only): the {@code MagicFocus} item and the {@code SpellType} schools.
 * Rejected: its own foci, recipes and art; patching a school into its enum; the Vivideru additions were not read.
 */
final class GoetyFoci {

    private GoetyFoci() {
    }

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Feedback.MOD_ID);
    private static final List<DeferredItem<Item>> ALL = new ArrayList<>();

    private static final class Focus extends MagicFocus {
        private final boolean nuclear;

        Focus(ISpell spell, boolean nuclear) {
            super(spell);
            this.nuclear = nuclear;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            super.appendHoverText(stack, context, tooltip, flag);
            if (nuclear)
                tooltip.add(Component.translatable("spell.feedback.goety.nuclear").withStyle(ChatFormatting.GREEN));
        }
    }

    private static void focus(String id, boolean nuclear, Supplier<ISpell> spell) {
        ALL.add(ITEMS.register(id + "_focus", () -> new Focus(spell.get(), nuclear)));
    }

    private static void nuclear(String id, int souls, int cast, int cooldown, float damage, GoetyFocusSpell.Behaviour act) {
        focus(id, true, () -> new GoetyFocusSpell(SpellType.VOID, souls, cast, cooldown, damage, act));
    }

    private static void utility(String id, SpellType type, int souls, int cast, int cooldown, GoetyFocusSpell.Behaviour act) {
        focus(id, false, () -> new GoetyFocusSpell(type, souls, cast, cooldown, 0, act));
    }

    static {
        nuclear("alpha_dart", 4, 10, 20, 5, (w, f) -> NuclearWorks.alphaDart(w));
        nuclear("beta_spray", 10, 15, 80, 5, (w, f) -> NuclearWorks.betaSpray(w));
        nuclear("gamma_lance", 28, 30, 240, 12, (w, f) -> NuclearWorks.gammaLance(w));
        nuclear("neutron_bolt", 16, 15, 160, 10, (w, f) -> NuclearWorks.neutronBolt(w));
        nuclear("criticality_flash", 48, 20, 600, 12, (w, f) -> NuclearWorks.criticalityFlash(w));
        nuclear("fallout_cloud", 32, 30, 400, 8, (w, f) -> NuclearWorks.falloutCloud(w));
        nuclear("chain_reaction", 28, 20, 300, 7, (w, f) -> NuclearWorks.chainReaction(w));
        focus("meltdown", true, () -> new GoetyFocusSpell.Charged(SpellType.VOID, 4, 200, 4, (w, f) -> NuclearWorks.meltdown(w)));
        nuclear("fission_bomb", 96, 60, 1200, 34, (w, f) -> NuclearWorks.fissionBomb(w));
        nuclear("decay_ward", 24, 20, 600, 0, (w, f) -> NuclearWorks.decayWard(w, w.caster()));
        nuclear("half_life", 56, 20, 800, 8, (w, f) -> NuclearWorks.halfLife(w));
        nuclear("irradiated_husk", 36, 40, 600, 5, (w, f) -> NuclearWorks.irradiatedHusk(w, 1));
        nuclear("cherenkov_step", 12, 5, 160, 0, (w, f) -> NuclearWorks.cherenkovStep(w));

        utility("gravedigger", SpellType.NECROMANCY, 10, 20, 100, (w, f) -> UtilityWorks.gravedigger(w));
        focus("hellforge", false, () -> new GoetyFocusSpell.Charged(SpellType.NETHER, 3, 80, 0, (w, f) -> UtilityWorks.kilnHand(w)));
        utility("fang_hammer", SpellType.ILL, 6, 5, 30, (w, f) -> UtilityWorks.phantomSmith(w));
        utility("quench", SpellType.FROST, 8, 10, 80, (w, f) -> UtilityWorks.quench(w));
        utility("avaricious_eye", SpellType.GEOMANCY, 20, 30, 600, (w, f) -> UtilityWorks.dowse(w));
        utility("bellows", SpellType.WIND, 6, 5, 20, (w, f) -> UtilityWorks.bellows(w));
        focus("dynamo", false, () -> new GoetyFocusSpell.Charged(SpellType.STORM, 5, 80, 0, (w, f) -> UtilityWorks.sparkCharge(w)));
        utility("compost", SpellType.WILD, 16, 20, 300, (w, f) -> UtilityWorks.quickening(w));
        utility("siphon", SpellType.ABYSS, 8, 10, 40, UtilityWorks::siphon);
        utility("relay", SpellType.VOID, 10, 10, 60, UtilityWorks::relay);
        utility("dosimeter", SpellType.VOID, 14, 20, 400, (w, f) -> UtilityWorks.geigerSight(w));
    }

    static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTab() == FCreativeTabs.WEAPONS.get())
                ALL.forEach(focus -> event.accept(focus.get()));
        });
    }
}
