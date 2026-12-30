// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.kick;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.cast.Unmoved;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.combat.grab.GrabTuning;
import io.github.soundgoodizerfan.feedback.combat.grab.Grabbing;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Bodies a sticky throw has left on a wall: each hangs where it struck, neither moving nor falling, staggered and
 * {@link FightState#PINNED}, until its time is up, it dies, or something moves it off. Server only; costs nothing while nobody is pinned.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class WallPins {

    private static final ResourceLocation ID = Feedback.id("wall_pin");
    /** What a pin takes away whole: the fall, the walk and the jump. */
    private static final List<Holder<Attribute>> HELD = List.of(Attributes.GRAVITY, Attributes.MOVEMENT_SPEED, Attributes.JUMP_STRENGTH);

    private record Pin(LivingEntity body, Level level, Vec3 at, long until) {
    }

    private static final Map<UUID, Pin> PINS = new HashMap<>();

    /** Players lately on a wall. Their own count, not the grab's: whoever is thrown has just been let go of. */
    private static final Transient<Boolean> LATELY = Transient.create(GrabTuning.AGAIN_TICKS);

    private WallPins() {
    }

    /** Sticks {@code body}, which {@code by} threw, where it is now. A player hangs briefly and not again straight after. */
    static void pin(ServerPlayer by, LivingEntity body) {
        boolean player = body instanceof Player;
        if (!body.isAlive() || Unmoved.on(body) || player && LATELY.get(body.getUUID()) != null)
            return;
        int ticks = player ? GrabTuning.PLAYER_TICKS : KickTuning.WALL_PIN_TICKS;
        for (Holder<Attribute> held : HELD) {
            var attribute = body.getAttribute(held);
            attribute.removeModifier(ID);
            attribute.addTransientModifier(new AttributeModifier(ID, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        FightStates.put(body, FightState.PINNED, ticks, by);
        PINS.put(body.getUUID(), new Pin(body, body.level(), body.position(), body.level().getGameTime() + ticks));
    }

    /** Takes {@code body} off its wall, if it is on one: whatever moves or takes hold of it has it now. */
    public static void free(LivingEntity body) {
        Pin pin = PINS.remove(body.getUUID());
        if (pin != null)
            end(pin);
    }

    private static void end(Pin pin) {
        LivingEntity body = pin.body();
        for (Holder<Attribute> held : HELD)
            body.getAttribute(held).removeModifier(ID);
        FightStates.put(body, FightState.PINNED, 0, null);
        if (body instanceof Player) {
            LATELY.put(body.getUUID(), true);
            Grabbing.markLetGo(body);
            CombatTicker.steady(body);
        }
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        if (PINS.isEmpty())
            return;
        for (Iterator<Pin> it = PINS.values().iterator(); it.hasNext(); ) {
            Pin pin = it.next();
            LivingEntity body = pin.body();
            if (!body.isAlive() || body.isRemoved() || body.level() != pin.level() || body.level().getGameTime() >= pin.until()
                    || body.position().distanceTo(pin.at()) > KickTuning.WALL_PIN_DRIFT) {
                it.remove();
                end(pin);
                continue;
            }
            body.setDeltaMovement(pin.at().subtract(body.position()).scale(KickTuning.WALL_PIN_DRAW));
            body.hurtMarked = true;
            body.resetFallDistance();
            CombatTicker.hold(body, 2, ParryTuning.STAGGER_SLOW);
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        PINS.clear();
    }
}
