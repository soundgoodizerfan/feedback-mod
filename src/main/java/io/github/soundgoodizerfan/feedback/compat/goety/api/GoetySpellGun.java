// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.goety.api;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.Polarice3.Goety.api.items.magic.IFocus;
import com.Polarice3.Goety.api.magic.IChargingSpell;
import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.api.magic.SpellType;
import com.Polarice3.Goety.common.magic.SpellStat;
import com.Polarice3.Goety.utils.SEHelper;
import com.Polarice3.Goety.utils.WandUtil;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.Later;
import io.github.soundgoodizerfan.feedback.weapon.spell.ImpactCast;
import io.github.soundgoodizerfan.feedback.weapon.spell.SchoolElements;
import io.github.soundgoodizerfan.feedback.weapon.spell.SpellCoreItem;
import io.github.soundgoodizerfan.feedback.weapon.spell.SpellGunTuning;
import io.github.soundgoodizerfan.feedback.weapon.spell.SpellGuns;
import io.github.soundgoodizerfan.feedback.weapon.spell.SpellImpact;
import io.github.soundgoodizerfan.feedback.weapon.spell.SpellLoad;
import io.github.soundgoodizerfan.feedback.weapon.spell.SpellSide;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The Ballistic Soul Channeler: a weapon with it holds one focus, put in and taken out as a bundle's item is, and every round casts the
 * focus's spell where it hits, paid in the shooter's own souls. The shooter is stood at the impact for the instant; a spell that acts on
 * its caster (item tag {@code feedback:gun_spell/self}) is cast as the body struck; a charged one fires a short burst; a moving one
 * ({@code feedback:gun_spell/movement}) leaves the shooter where the impact put them. Cooldown is the focus's, plus the spell's cast time.
 *
 * <p>Taken from Goety (Polarice3; MIT, {@code com/Polarice3/**} only): {@code IFocus}, {@code ISpell}'s cost, cast-condition and result
 * methods, {@code IChargingSpell}, {@code WandUtil.getStats} and {@code SEHelper}'s soul and cooldown calls. Rejected: its wands'
 * casting loop and anything of the Vivideru additions.
 */
final class GoetySpellGun {

    private GoetySpellGun() {
    }

    private static final TagKey<Item> SELF = tag("gun_spell/self"), MOVEMENT = tag("gun_spell/movement"), NUCLEAR = tag("gun_spell/nuclear");

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, Feedback.id(path));
    }

    /** Potency a round of full power adds. */
    private static final float POTENCY_PER_POWER = 4f;

    private static boolean firing;

    /** Whether the cast running now is a spell gun round's. Server thread only. */
    static boolean firing() {
        return firing;
    }

    static void init() {
        SpellGuns.focuses(stack -> stack.getItem() instanceof IFocus focus && focus.getSpell() != null);
        SpellGuns.host(SpellCoreItem.Kind.SOUL, GoetySpellGun::read);
    }

    private static Optional<SpellLoad> read(ServerPlayer shooter, ItemStack gun) {
        ItemStack focus = SpellGuns.focus(gun);
        if (!(focus.getItem() instanceof IFocus held) || held.getSpell() == null)
            return Optional.empty();
        return Optional.of(new Load(shooter, gun, focus, held.getSpell()));
    }

    private record Load(ServerPlayer shooter, ItemStack gun, ItemStack focus, ISpell spell) implements SpellLoad {

        @Override
        public Component name() {
            return focus.getHoverName();
        }

        @Override
        public List<SpellSide> sides() {
            if (focus.is(NUCLEAR))
                return List.of(SchoolElements.of("feedback:nuclear"));
            List<SpellSide> sides = new ArrayList<>();
            for (SpellType type : spell.getSpellTypes())
                sides.add(SchoolElements.of("goety:" + type.getBaseName()));
            return sides;
        }

        @Override
        public float capPerPoint() {
            return SpellGunTuning.CAP_SOULS_PER_POINT;
        }

        @Override
        public int level() {
            return 1;
        }

        /** A charged spell is paid for the whole burst. */
        @Override
        public float cost(int level) {
            int beats = spell instanceof IChargingSpell ? SpellGunTuning.CHANNEL_TICKS / SpellGunTuning.CHANNEL_STEP : 1;
            return spell.soulCost(shooter, gun) * beats;
        }

        @Override
        public float have(ServerPlayer player) {
            return SEHelper.getSoulAmountInt(player);
        }

        @Override
        public void spend(ServerPlayer player, float amount) {
            SEHelper.decreaseSoulsNoDiscount(player, (int) Math.ceil(amount));
            SEHelper.sendSEUpdatePacket(player);
        }

        @Override
        public boolean cooling(ServerPlayer player) {
            return !player.isCreative() && SEHelper.isOnCooldown(player, focus);
        }

        @Override
        public void startCooldown(ServerPlayer player, int level) {
            if (player.isCreative())
                return;
            int cast = spell instanceof IChargingSpell charged ? charged.castUp(player, gun) : spell.castDuration(player, gun);
            int rest = spell instanceof IChargingSpell charged ? charged.Cooldown() : spell.spellCooldown(player);
            SEHelper.addCooldown(player, focus.getItem(), rest + cast);
        }

        @Override
        public void land(ServerPlayer player, SpellImpact impact, int level, float power) {
            Feedback.LOGGER.debug("goety spell gun: {} at {}", BuiltInRegistries.ITEM.getKey(focus.getItem()), impact.at());
            // The weapon stands in for the wand: a copy that carries the focus.
            ItemStack staff = gun.copy();
            SpellGuns.setFocus(staff, focus);
            if (focus.is(SELF)) {
                if (impact.entity() instanceof LivingEntity struck)
                    cast(impact.level(), struck, staff, power);
            } else if (spell instanceof IChargingSpell) {
                for (int tick = 0; tick < SpellGunTuning.CHANNEL_TICKS; tick += SpellGunTuning.CHANNEL_STEP)
                    Later.in(tick + 1, () -> {
                        if (!player.isRemoved())
                            ImpactCast.run(player, impact, false, () -> cast(impact.level(), player, staff, power));
                    });
            } else
                ImpactCast.run(player, impact, focus.is(MOVEMENT), () -> cast(impact.level(), player, staff, power));
            // What the spell wrote on its focus goes back onto the very weapon that fired, if it still holds that focus as it was.
            ItemStack written = SpellGuns.focus(staff);
            if (!ItemStack.isSameItemSameComponents(written, focus) && ItemStack.isSameItemSameComponents(SpellGuns.focus(gun), focus))
                SpellGuns.setFocus(gun, written);
        }

        private void cast(ServerLevel level, LivingEntity caster, ItemStack staff, float power) {
            SpellStat stat = WandUtil.getStats(caster, spell).increasePotency(Math.max(0, Math.round((power - 1) * POTENCY_PER_POWER)));
            if (!spell.conditionsMet(level, caster, stat))
                return;
            firing = true;
            try {
                spell.startSpell(level, caster, staff, stat);
                spell.SpellResult(level, caster, staff, stat);
                spell.stopSpell(level, caster, staff, SpellGuns.focus(staff), 0, stat);
            } finally {
                firing = false;
            }
        }
    }
}
