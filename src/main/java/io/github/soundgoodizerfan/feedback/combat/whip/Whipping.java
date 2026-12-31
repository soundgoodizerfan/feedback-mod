// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.whip;

import java.util.List;

import io.github.soundgoodizerfan.feedback.combat.cast.Stamina;
import io.github.soundgoodizerfan.feedback.combat.feel.FeelTuning;
import io.github.soundgoodizerfan.feedback.combat.gear.CombatGear;
import io.github.soundgoodizerfan.feedback.combat.grab.Grabbing;
import io.github.soundgoodizerfan.feedback.combat.punch.Punching;
import io.github.soundgoodizerfan.feedback.combat.tether.GrappleHook;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/**
 * A line launcher, server side: a worn bracer granting {@link WhipTuning#WHIPLASH}. Its own key throws a barbed {@link GrappleHook} from
 * the arm (the hands stay free for a sword or a gun). The spear lands where it likes and the line reels at once, until wearer and spear are
 * together: a creature lighter than the wearer is dragged in, a heavier one or a block pulls the wearer to it, an item is fetched, a
 * projectile is carried back and sent along the look, and a coin the spear touches is knocked back up. Pressing the key with a line out
 * only retrieves that spear; a further press throws a new one. The line is the launcher's own, so its rating is that material's, as any
 * grapple line's, and its length is the launcher's. Throws spend stamina and wear the arm. The client only says the key went down.
 */
public final class Whipping {

    /** Game tick each player last threw: the arm's own cooldown, apart from the fists'. */
    private static final io.github.soundgoodizerfan.feedback.core.Transient<Long> LAST = io.github.soundgoodizerfan.feedback.core.Transient.create(1200);

    private Whipping() {
    }

    private static ItemStack arm(ServerPlayer player) {
        return CombatGear.granting(player, WhipTuning.WHIPLASH);
    }

    /** The hooks {@code player} has out from the arm. */
    private static List<GrappleHook> hooks(ServerPlayer player) {
        return GrappleHook.allOf(player.level(), player).stream().filter(h -> h.has(GrappleHook.WHIP)).toList();
    }

    private static void denied(ServerPlayer player) {
        player.playNotifySound(FSounds.PRESS_DENIED.get(), SoundSource.PLAYERS, FeelTuning.DENY_VOLUME, FeelTuning.DENY_PITCH);
    }

    /** The key went down: a line that is out is retrieved (and nothing else); with none out, throws the hook. */
    public static void press(ServerPlayer player) {
        ItemStack arm = arm(player);
        if (arm.isEmpty() || player.isSpectator() || player.isPassenger() || player.isSleeping() || Grabbing.holding(player)) {
            denied(player);
            return;
        }
        List<GrappleHook> out = hooks(player);
        if (!out.isEmpty()) {
            out.forEach(GrappleHook::discard);
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        Long last = LAST.get(player.getUUID());
        if (last != null && now - last < WhipTuning.COOLDOWN || !Stamina.spend(player, WhipTuning.STAMINA)) {
            denied(player);
            return;
        }
        LAST.put(player.getUUID(), now);
        GrappleHook hook = new GrappleHook(level, player);
        hook.setFittings(GrappleHook.WHIP | GrappleHook.BARB | GrappleHook.WINCH);
        load(hook, arm);
        hook.shootFromRotation(player, player.getXRot(), player.getYRot(), 0f, ModularTuning.GRAPPLE_SPEED, 0f);
        level.addFreshEntity(hook);
        player.swing(Punching.hand(player), true);
        level.playSound(null, player, SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.8f, 1.3f);
        arm.hurtAndBreak(WhipTuning.WEAR_THROW, player, EquipmentSlot.MAINHAND);
    }

    /** Gives {@code hook} the launcher's line: its material, which sets its load as a grapple line's does, and its length. */
    private static void load(GrappleHook hook, ItemStack arm) {
        hook.setReach(ModularStacks.figure(arm, ModularFigures.Fig.LINE_REACH, ModularTuning.GRAPPLE_ROPE));
        GearBuild design = ModularStacks.build(arm);
        GearBuild.Fill launcher = design == null ? null : design.fill("bracer_fitting");
        GearPart part = launcher == null ? null : GearData.known().parts().get(launcher.part());
        if (part != null)
            hook.setLine(GearBake.material(part, launcher, "line"));
    }

    /** A punch cancels the reel, keeping the wearer's momentum: the lines let go. */
    public static void cancel(ServerPlayer player) {
        hooks(player).forEach(GrappleHook::discard);
    }
}
