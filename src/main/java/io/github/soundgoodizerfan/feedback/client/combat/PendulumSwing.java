// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.combat;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.tether.GrappleHook;
import io.github.soundgoodizerfan.feedback.combat.tether.Tether;
import io.github.soundgoodizerfan.feedback.registry.FCombat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** The Pendulum cast's swing, run on the swinger's own client: the line holds them to its length and the air takes nothing from the swing. */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class PendulumSwing {

    /** What the air and the fall leave of a velocity in a tick, undone while on the line. */
    private static final double AIR = 0.91, FALL = 0.98;

    private PendulumSwing() {
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof LocalPlayer p) || p != Minecraft.getInstance().player || !p.hasData(FCombat.TETHERS))
            return;
        for (Tether t : p.getData(FCombat.TETHERS).all()) {
            if (t.reelRate() != Tether.SWING || !(t.anchor() instanceof Tether.Anchor.AtPoint at))
                continue;
            Vec3 v = p.getDeltaMovement();
            if (!p.onGround() && !p.isInWater())
                v = new Vec3(v.x / AIR, v.y / FALL, v.z / AIR);
            p.setDeltaMovement(GrappleHook.constrain(at.point().subtract(p.position().add(0, p.getBbHeight() * 0.5, 0)), t.ropeLength(), v));
        }
    }
}
