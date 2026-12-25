// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.goety.api;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.api.magic.SpellType;
import com.Polarice3.Goety.common.enchantments.ModEnchantments;
import com.Polarice3.Goety.common.items.magic.MagicFocus;
import com.Polarice3.Goety.common.magic.SpellStat;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.magic.Dose;
import io.github.soundgoodizerfan.feedback.compat.magic.HeldBeam;
import io.github.soundgoodizerfan.feedback.compat.magic.MagicTuning;
import io.github.soundgoodizerfan.feedback.compat.magic.NuclearCore;
import io.github.soundgoodizerfan.feedback.compat.magic.NuclearWorks;
import io.github.soundgoodizerfan.feedback.compat.magic.UtilityWorks;
import io.github.soundgoodizerfan.feedback.compat.magic.Work;
import io.github.soundgoodizerfan.feedback.registry.FCreativeTabs;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Feedback's Goety foci: the nine nuclear spells, filed under Void (so void robes and crown help them), and the eleven utility foci,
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
            if (stored(stack) > 0f)
                tooltip.add(Component.translatable("spell.feedback.goety.holding").withStyle(ChatFormatting.YELLOW));
        }
    }

    private static void focus(String id, boolean nuclear, Supplier<ISpell> spell) {
        ALL.add(ITEMS.register(id + "_focus", () -> new Focus(spell.get(), nuclear)));
    }

    private static void nuclear(String id, int souls, int cast, int cooldown, float damage, List<ResourceKey<Enchantment>> accepted,
                                GoetyFocusSpell.Behaviour act) {
        focus(id, true, () -> new GoetyFocusSpell(SpellType.VOID, souls, cast, cooldown, damage, act).accepting(accepted));
    }

    private static void held(String id, int souls, int cooldown, float damage, List<ResourceKey<Enchantment>> accepted,
                             GoetyFocusSpell.Behaviour act) {
        focus(id, true, () -> new GoetyFocusSpell.Charged(SpellType.VOID, souls, cooldown, damage, act).accepting(accepted));
    }

    private static void utility(String id, SpellType type, int souls, int cast, int cooldown, GoetyFocusSpell.Behaviour act) {
        focus(id, false, () -> new GoetyFocusSpell(type, souls, cast, cooldown, 0, act));
    }

    private static final String STORED = "feedback_stored_dose";

    private static float stored(ItemStack focus) {
        return focus.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getFloat(STORED);
    }

    /** Goety's Decay Ward: the caster's dose goes into the focus, and a crouched cast lets it all go around them. */
    private static void ward(Work w, ItemStack focus) {
        float held = stored(focus);
        if (w.caster().isCrouching()) {
            if (held <= 0f)
                return;
            NuclearWorks.vent(w, held);
            held = 0f;
        } else {
            held += Dose.take(w.caster(), MagicTuning.WARD_STORE - held);
            NuclearWorks.shelter(w, w.caster());
        }
        float now = held;
        CustomData.update(DataComponents.CUSTOM_DATA, focus, tag -> tag.putFloat(STORED, now));
    }

    /** Goety's Gamma Lance: held open from a wand; a spell gun's round, which stands its shooter at the impact only for the call, fires it straight. */
    private static void lance(Work w) {
        if (GoetySpellGun.firing()) {
            Dose.give(w.caster(), MagicTuning.HELD_SELF_DOSE);
            NuclearWorks.gammaLance(w, w.caster().getLookAngle(), w.damage(), MagicTuning.HELD_BEAM_DOSE);
        } else
            HeldBeam.beat(w);
    }

    /** Goety's Fission Bomb: a core planted where the caster looks, which pulls and blows; crouched, ground left hot instead. */
    private static void core(Work w) {
        Vec3 at = NuclearWorks.end(w, MagicTuning.AIM_RANGE);
        if (w.caster().isCrouching())
            NuclearCore.place(w, NuclearCore.Kind.HOT, at, Math.round(MagicTuning.HOT_TICKS * w.duration()));
        else
            NuclearCore.place(w, NuclearCore.Kind.CORE, at.add(0, 0.2, 0), MagicTuning.FUSE_TICKS);
    }

    static {
        var potency = ModEnchantments.POTENCY;
        var range = ModEnchantments.RANGE;
        var radius = ModEnchantments.RADIUS;
        var duration = ModEnchantments.DURATION;
        held("gamma_lance", 7, 240, 6, List.of(potency, range), (w, f) -> lance(w));
        nuclear("fallout_cloud", 32, 30, 400, 8, List.of(potency, range, radius, duration), (w, f) -> NuclearWorks.falloutCloud(w));
        held("meltdown", 4, 200, 4, List.of(potency, range, radius), (w, f) -> NuclearWorks.meltdown(w));
        nuclear("fission_bomb", 96, 60, 1200, 34, List.of(potency, range, radius, duration), (w, f) -> core(w));
        nuclear("decay_ward", 24, 20, 600, 0, List.of(potency, radius), GoetyFoci::ward);
        nuclear("half_life", 56, 20, 800, 8, List.of(potency, range), (w, f) -> NuclearWorks.halfLife(w));
        focus("irradiated_ghoul", true, () -> new GoetyFocusSpell(SpellType.VOID, 36, 40, 200, 5,
                (w, f) -> GhoulServant.raise(w.level(), w.caster(), NuclearWorks.end(w, 8), w.damage())) {
            @Override
            public boolean conditionsMet(ServerLevel level, LivingEntity caster, SpellStat stat) {
                return GhoulServant.room(level, caster) && super.conditionsMet(level, caster, stat);
            }
        }.accepting(List.of(potency, range)));
        nuclear("contamination", 40, 30, 600, 0, List.of(range, radius, duration), (w, f) -> NuclearCore.place(w, NuclearCore.Kind.TAINT,
                NuclearWorks.end(w, MagicTuning.AIM_RANGE), Math.round(MagicTuning.TAINT_TICKS * w.duration())));
        nuclear("transfusion", 12, 15, 100, 0, List.of(potency, range), (w, f) -> NuclearWorks.transfusion(w));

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
        io.github.soundgoodizerfan.feedback.compat.Interop.register(io.github.soundgoodizerfan.feedback.compat.goety.GoetyLink.MOD, ITEMS, modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTab() == FCreativeTabs.WEAPONS.get())
                ALL.forEach(focus -> event.accept(focus.get()));
        });
    }
}
