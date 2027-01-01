// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.tether.Tether;
import io.github.soundgoodizerfan.feedback.modular.combat.ThrownWeapon;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.WinchDrive;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Harpoon: the barbed weapon goes into a body on the winch's line and stays there. A second press winches the lighter of the two to the other. The
 * weapon comes back when the line ends or is cut; what rides in the body is only its likeness.
 */
final class Harpoon {

    private Harpoon() {
    }

    static boolean waiting(ServerPlayer p) {
        return Lines.of(p) instanceof Joined;
    }

    static boolean act(ServerPlayer p) {
        if (Lines.of(p) instanceof Joined j)
            return j.pull();
        if (!Casts.melee(p) || !Features.has(p, "winch_barbed"))
            return Casts.refuse(p, "harpoon_bare");
        WinchDrive w = Lines.drive(p, SkillKey.HARPOON);
        if (w == null)
            return false;
        double reach = LineTuning.REACH * w.line();
        LivingEntity t = Casts.ahead(p, reach, LineTuning.AIM);
        if (t == null || !p.hasLineOfSight(t))
            return Casts.refuse(p, "winch_nobody");
        p.swing(InteractionHand.MAIN_HAND, true);
        CastFx.streak(p.serverLevel(), p.getEyePosition().add(0, -0.4, 0), t.getBoundingBox().getCenter(), CastFx.STEEL, 0.07f, 6);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_WHOOSH.get(), 1f, 1.2f);
        if (!Casts.commit(p, t, Casts.blow(p)) || !t.isAlive() || p.getMainHandItem().isEmpty())
            return true; // guarded, dead or broken: the weapon never left the hand for long
        ItemStack thrown = p.getMainHandItem().split(1);
        ThrownWeapon look = ThrownWeapon.bury(p, thrown.copy(), t, ShowTuning.HARPOON_TICKS + 40, ShowTuning.HARPOON_DRAG);
        look.pickup = AbstractArrow.Pickup.DISALLOWED;
        Lines.out(new Joined(p, t, look, reach), new Tether.Anchor.OnEntity(p.getId()), reach);
        Stowed.put(p, Stowed.HARPOON, thrown); // after the line is out: letting an old one go would take this back
        CastFx.sound(p.serverLevel(), t.position(), FSounds.CAST_PUNCH.get(), 1f, 0.9f);
        Feedback.LOGGER.info("[harpoon] {} in {}", p.getScoreboardName(), t.getName().getString());
        return true;
    }

    private static final class Joined extends Lines.Line {
        private final ThrownWeapon look;
        private final double length;
        private int pulling;
        private boolean pulled;

        Joined(ServerPlayer p, LivingEntity body, ThrownWeapon look, double length) {
            super(p, body);
            this.look = look;
            this.length = length;
        }

        boolean pull() {
            if (Lines.busy(by) || WinchDrive.of(by) == null || pulled && body instanceof Player) // a player is drawn once, a second at most
                return Casts.refuse(by, "harpoon_pull");
            pulled = true;
            pulling = ShowTuning.HARPOON_PULL_TICKS;
            if (body instanceof Player)
                pulling /= 2;
            CastFx.sound(by.serverLevel(), by.position(), FSounds.CAST_WHOOSH.get(), 0.8f, 1.6f);
            return true;
        }

        @Override
        boolean tick() {
            WinchDrive w = WinchDrive.of(by);
            if (w == null || ticks >= ShowTuning.HARPOON_TICKS || look.isRemoved() || Lines.busy(by))
                return false;
            double gap = body.distanceTo(by);
            if (pulling > 0) {
                pulling--;
                LivingEntity mine = Lines.mass(body) > Lines.mass(by) || body.isPassenger() || body.isVehicle() || Unmoved.on(body) ? by : body;
                LivingEntity to = mine == by ? body : by;
                if (!WinchDrive.run(by, 1))
                    return false;
                if (gap <= ShowTuning.HARPOON_NEAR + to.getBbWidth() / 2) {
                    pulling = 0;
                    Casts.fling(mine, 0, 0, 0);
                } else
                    Lines.draw(mine, to.position(), Lines.rate(w, mine));
                return true;
            }
            // the line holds a creature at its length; a player it cannot hold, so it parts
            if (gap > length) {
                if (body instanceof Player || Unmoved.on(body) || gap > length + 3)
                    return false;
                Lines.draw(body, by.position(), LineTuning.CHAIN_PULL);
            }
            return true;
        }

        @Override
        void end() {
            Vec3 at = look.position();
            if (!look.isRemoved())
                look.takeOut();
            CastFx.streak(by.serverLevel(), at, by.getEyePosition().add(0, -0.4, 0), CastFx.STEEL, 0.05f, 6);
            Stowed.take(by, Stowed.HARPOON);
        }
    }
}
