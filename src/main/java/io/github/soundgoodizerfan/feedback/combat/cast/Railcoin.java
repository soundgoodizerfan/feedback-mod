// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.unit.Mu;
import io.github.soundgoodizerfan.feedback.core.unit.Pu;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.CoilDrive;
import io.github.soundgoodizerfan.feedback.weapon.CoinShot;
import io.github.soundgoodizerfan.feedback.weapon.GunFigures;
import io.github.soundgoodizerfan.feedback.weapon.GunFuTuning;
import io.github.soundgoodizerfan.feedback.weapon.GunShots;
import io.github.soundgoodizerfan.feedback.weapon.GunTuning;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Railcoin: a coin out through the coil, as the shot itself. A magnetic metal takes the field whole, another by the current it carries; a heavier one carries more of it. */
final class Railcoin {

    private Railcoin() {
    }

    /** 0 to 1: how much of the field a coin of {@code m} leaves with. */
    private static float couples(Material m) {
        float runs = CoilTuning.COIN_LEAST + CoilTuning.COIN_CONDUCTS * Math.min(1f, m.electrical().conductivity().orElse(0f));
        return Math.max(m.separation().magnetism(), runs);
    }

    static boolean act(ServerPlayer p) {
        CoilDrive c = Coils.drive(p, SkillKey.RAILCOIN, false);
        if (c == null)
            return false;
        CoinShot.Taken coin = CoinShot.take(p, m -> m.kind().filter(k -> k == Material.Kind.METAL).isPresent());
        if (coin == null)
            return Casts.refuse(p, "coil_coin");
        c.run(p, CoilTuning.COIN_EU);
        Material m = coin.material();
        float mass = m.density().muPerMb() * GunFuTuning.COIN_MB / 1000f;
        float hurt = CoilTuning.COIN_HURT * couples(m) * (float) Math.sqrt(mass / CoilTuning.COIN_MASS) * c.power() * Casts.power(p);
        float energy = hurt / GunTuning.GUN_DAMAGE_PER_WORK, mps = (float) Math.sqrt(2 * energy / mass);
        GunFigures f = new GunFigures(new Pu(0f), new Pu(0f), mps / FTuning.TICKS_PER_SECOND, energy, new Mu(mass), new Mu(0f), mass * mps, 0, 0f, 0f, 0f, 0f, 1f);
        Vec3 look = p.getLookAngle(), from = p.getEyePosition().add(look.scale(0.4)).add(0, -0.2, 0);
        GunShots.launch(p, from, look, f, m.hardness().value(), m.separation().magnetic(), coin.rgb(), SkillKey.RAILCOIN);
        CastFx.pulse(p.serverLevel(), from.add(look.scale(0.6)), look, CastFx.ICE, 0.8f, 6);
        CastFx.streak(p.serverLevel(), from, from.add(look.scale(6)), coin.rgb() & 0xFFFFFF, 0.08f, 5);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.GUN_EGUN_SHOCK.get(), 1f, 0.7f);
        Feedback.LOGGER.info("[railcoin] {}: {} Mu at {} m/s, {} hurt", p.getScoreboardName(), mass, mps, hurt);
        return true;
    }
}
