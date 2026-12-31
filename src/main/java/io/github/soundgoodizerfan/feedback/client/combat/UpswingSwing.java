// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.combat;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.hit.OffhandStrike;
import io.github.soundgoodizerfan.feedback.combat.hit.Strike;
import io.github.soundgoodizerfan.feedback.combat.hit.Wielding;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.net.OffhandStrikePayload;
import io.github.soundgoodizerfan.feedback.net.SwingPlayPayload;
import io.github.soundgoodizerfan.feedback.net.SwingStartPayload;
import io.github.soundgoodizerfan.feedback.registry.FCombat;
import net.bettercombat.api.fx.ParticlePlacement;
import net.bettercombat.api.fx.TrailAppearance;
import net.bettercombat.client.BetterCombatClientMod;
import net.bettercombat.client.animation.PlayerAttackAnimatable;
import net.bettercombat.logic.AnimatedHand;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;

/**
 * The melee swing's upswing, Better Combat's mechanic on our own backend. Better Combat's rendering is
 * kept whole -- its attack animation player (speed gearing, mirroring for the left hand, first-person
 * arms, fades), its clips and its sounds, reached through {@link PlayerAttackAnimatable} and by id -- and
 * everything it would read from a weapon-attributes file is decided here, from the weapon's own baked
 * figures, on the fly.
 *
 * <p>A click on an unbroken modular blade, mace or spear, or on an empty hand, does not attack at once. Dual wielding
 * ({@link Wielding}) gives each hand its own button, never alternating: left click is the main hand, right click the off hand
 * (its strike being {@code OffhandStrike} on the server); a two-handed
 * weapon takes the {@code two_handed_*} clips and shuts the off hand.
 * It starts the clip, and the blow (vanilla's attack on whatever the crosshair then holds, or the swept
 * volume for a swing the pick missed, exactly as before) lands when the clip's strike does: {@code length}
 * ticks in all, the strike at {@code length * upswing}. {@code length} is the weapon's own attack delay, so
 * attack speed and Haste still set the pace of the whole swing; the windup itself is a few ticks that grow
 * only with how heavy the weapon is ({@link ParryTuning#heaviness}), never with the delay, and the
 * recovery takes the rest. (It was once a share of the delay, so a heavy weapon paid twice: a mace's
 * blow came so late that a fall slam had to be started before the jump.) The server hears
 * nothing of the windup: the attack packet simply arrives later, and {@code MeleeSweep} rides it as it
 * always has. What it relays is the animation ({@link SwingStartPayload}), so everyone sees the windup
 * begin when it does.
 *
 * <p>Holding the click never repeats a swing: each swing needs the button let go and pressed again (Better Combat's
 * hold-to-keep-attacking is deliberately not carried over; ruled by the author 2026-10-24).
 *
 * <p>A stagger, or any combat move (parry, roll, kick), in the windup cancels the swing: the blow is lost
 * and the clip stops. A click during a windup is swallowed, and one while the cooldown is under
 * {@link #READY} is too, so a swing never starts on a half-charged weapon.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class UpswingSwing {

    /** Cooldown charge below which a click is not a swing: a swing then lands, after its upswing, near full charge. */
    private static final float READY = 0.5f;
    /** A swing is never shorter than this many ticks, whatever the attack speed (a fist's delay is five). */
    private static final float MIN_LENGTH = 10f;
    /** Windup ticks before the strike, lightest to heaviest; a fall slam's blow comes fastest, the fall already being its swing. */
    private static final float WINDUP_LIGHT = 3f, WINDUP_HEAVY = 6f, WINDUP_FIST = 3f, WINDUP_SPEAR = 4f, WINDUP_SLAM = 2f;

    private record Swing(String clip, AnimatedHand hand, InteractionHand arm, float length, float upswing, String sound) {
    }

    private record Pending(long strikeAt, Swing swing) {
    }

    /** Another player's strike sound, due at a game time. */
    private record RemoteStrike(int entity, long at, String sound) {
    }

    /** A gun bludgeon's blow waiting for its clip's strike tick. */
    private record GunStrike(long at, Runnable blow) {
    }

    private static final List<GunStrike> GUN = new ArrayList<>();

    private static Pending pending;
    private static final List<RemoteStrike> REMOTE = new ArrayList<>();
    /** Which of a weapon's two clips comes next, so a swing and its follow-up differ. */
    private static int combo;
    /** A swing started from a press: the next needs the button let go first, so holding the click never repeats a swing. */
    private static boolean needRelease;
    /** Game time of the last off-hand strike, for its own cooldown gate (the server keeps the real one). */
    private static long lastOffhand = -1000;
    /** Same for the main fist in barehanded mode, where the held item's attack speed is not its clock. */
    private static long lastMain = -1000;

    /** How charged the off hand is, 0 to 1; 1 when it cannot strike or is ready, so a gauge shows only while it recharges. */
    public static float offhandCharge(Player player, float partial) {
        boolean bare = OffhandStrikeClient.barehanded();
        if (!bare && !OffhandStrike.strikes(player.getOffhandItem()))
            return 1f;
        double cooldown = OffhandStrike.cooldownTicks(player, bare ? ItemStack.EMPTY : player.getOffhandItem());
        float since = Minecraft.getInstance().level.getGameTime() - lastOffhand + partial;
        return Math.min(1f, (float) (since / cooldown));
    }

    /** How charged the bare main hand is, 0 to 1; 1 unless barehanded (armed, vanilla's own indicator shows it). */
    public static float mainCharge(Player player, float partial) {
        if (!OffhandStrikeClient.barehanded())
            return 1f;
        double cooldown = OffhandStrike.cooldownTicks(player, ItemStack.EMPTY);
        float since = Minecraft.getInstance().level.getGameTime() - lastMain + partial;
        return Math.min(1f, (float) (since / cooldown));
    }

    private UpswingSwing() {
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onAttackKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack() || event.isCanceled())
            return;
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null || mc.gameMode == null || mc.screen != null || !player.isAlive() || player.isSpectator()
                || player.isUsingItem())
            return;
        // Better Combat's "mine with weapon" key flips this; off, a click on a block swings instead of mining.
        // shortcut: its item white/blacklists and attack-when-enemies-close option are not read, add if asked.
        // A spear with something behind the block it points at (grass, a flower) still swings.
        if (BetterCombatClientMod.config.isMiningWithWeaponsEnabled && mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK
                && ChargePick.pick(mc, player) == null)
            return;
        if (player.hasData(FCombat.STATE) && CombatState.of(player).phase() != CombatPhase.IDLE)
            return;
        Swing swing = choose(player, InteractionHand.MAIN_HAND);
        if (swing == null)
            return;
        // Ours from here: nothing of vanilla's attack runs, now or on a click that cannot start a swing.
        event.setCanceled(true);
        event.setSwingHand(false);
        if (needRelease)
            return;
        if (begin(mc, player, swing))
            needRelease = true;
    }

    /**
     * The off hand asked to strike (right click or its key): the same windup as a left click, off-hand clip
     * and all. Does nothing while a windup runs, the off hand is shut by a two-handed weapon, or it cannot strike.
     */
    public static void requestOffhand() {
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null || mc.gameMode == null || !player.isAlive() || player.isSpectator() || player.isUsingItem()
                || (player.hasData(FCombat.STATE) && CombatState.of(player).phase() != CombatPhase.IDLE)
                || Wielding.offHandBlocked(player)
                || !(OffhandStrike.strikes(player.getOffhandItem()) || OffhandStrikeClient.barehanded()))
            return;
        Swing swing = choose(player, InteractionHand.OFF_HAND);
        if (swing != null)
            begin(mc, player, swing);
    }

    /**
     * A gun swung as a bludgeon: the slam clip plays at once (everyone else sees it through {@link SwingStartPayload}) and
     * {@code blow} (the server's hit) runs when the clip strikes, {@code length} ticks in all, so the hit matches the swing.
     */
    public static void gunSwing(LocalPlayer player, boolean off, float length, Runnable blow) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null)
            return;
        float len = Math.max(MIN_LENGTH, length);
        float up = upswing(WINDUP_HEAVY, len);
        AnimatedHand hand = off ? AnimatedHand.OFF_HAND : AnimatedHand.MAIN_HAND;
        String clip = "bettercombat:one_handed_slam";
        play(player, clip, hand, len, up);
        PacketDistributor.sendToServer(new SwingStartPayload(clip, hand.ordinal(), len, up, ""));
        GUN.add(new GunStrike(mc.level.getGameTime() + Math.round(len * up), blow));
    }

    /** Starts the windup if none runs and the hand is charged enough; true if it started. */
    private static boolean begin(Minecraft mc, LocalPlayer player, Swing swing) {
        long now = mc.level.getGameTime();
        boolean bare = OffhandStrikeClient.barehanded();
        boolean ready = bare
                ? now - (swing.arm() == InteractionHand.OFF_HAND ? lastOffhand : lastMain) >= OffhandStrike.cooldownTicks(player, ItemStack.EMPTY) * READY
                : swing.arm() == InteractionHand.OFF_HAND
                ? now - lastOffhand >= OffhandStrike.cooldownTicks(player, player.getOffhandItem()) * READY
                : player.getAttackStrengthScale(0f) >= READY;
        if (pending != null || !ready)
            return false;
        pending = new Pending(now + Math.round(swing.length() * swing.upswing()), swing);
        play(player, swing.clip(), swing.hand(), swing.length(), swing.upswing());
        PacketDistributor.sendToServer(new SwingStartPayload(swing.clip(), swing.hand().ordinal(), swing.length(),
                swing.upswing(), swing.sound()));
        return true;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        var level = mc.level;
        if (player == null || level == null) {
            pending = null;
            GUN.clear();
            REMOTE.clear();
            return;
        }
        long now = level.getGameTime();
        // Stamps from another world (game time restarted lower) would leave the hands uncharged until this world caught up.
        if (lastOffhand > now)
            lastOffhand = -1000;
        if (lastMain > now)
            lastMain = -1000;
        if (!mc.options.keyAttack.isDown())
            needRelease = false;
        if (pending != null) {
            boolean broken = !player.isAlive() || (player.hasData(FCombat.STATE) && CombatState.of(player).phase() != CombatPhase.IDLE);
            if (broken) {
                stop(player, 4f);
                pending = null;
            } else if (now >= pending.strikeAt()) {
                strike(mc, player, pending.swing());
                pending = null;
            }
        }
        for (Iterator<GunStrike> it = GUN.iterator(); it.hasNext(); ) {
            GunStrike g = it.next();
            if (now >= g.at()) {
                it.remove();
                if (player.isAlive())
                    g.blow().run();
            }
        }
        for (Iterator<RemoteStrike> it = REMOTE.iterator(); it.hasNext(); ) {
            RemoteStrike r = it.next();
            if (now >= r.at()) {
                if (level.getEntity(r.entity()) instanceof Player p)
                    sound(p, r.sound());
                it.remove();
            }
        }
    }

    /** The moment the clip strikes: the blow vanilla's click would have made (the server's, for the off hand), and the swing's sound. */
    private static void strike(Minecraft mc, Player player, Swing swing) {
        if (OffhandStrikeClient.barehanded()) {
            boolean main = swing.arm() == InteractionHand.MAIN_HAND;
            if (main)
                lastMain = mc.level.getGameTime();
            else
                lastOffhand = mc.level.getGameTime();
            PacketDistributor.sendToServer(new OffhandStrikePayload(main));
            player.swing(swing.arm());
        } else if (swing.arm() == InteractionHand.OFF_HAND) {
            lastOffhand = mc.level.getGameTime();
            PacketDistributor.sendToServer(new OffhandStrikePayload(false));
            player.swing(InteractionHand.OFF_HAND);
        } else {
            // A spear picks for itself (through blocks with no collision, hitboxes grown a little); anything else takes vanilla's pick.
            net.minecraft.world.entity.Entity spearTarget = ChargePick.pick(mc, player);
            if (spearTarget != null)
                mc.gameMode.attack(player, spearTarget);
            else if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity().isAlive())
                mc.gameMode.attack(player, hit.getEntity());
            else {
                if (mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult b
                        && mc.level.getBlockState(b.getBlockPos()).getBlock() instanceof io.github.soundgoodizerfan.feedback.modular.bench.TestRigBlock)
                    PacketDistributor.sendToServer(new io.github.soundgoodizerfan.feedback.net.MeleeSweepPayload());
                else
                    MeleeSweepClient.sweepIfExpected(player);
                player.resetAttackStrengthTicker();
            }
            player.swing(InteractionHand.MAIN_HAND);
        }
        sound(player, swing.sound());
    }

    /** What to play for {@code player}'s {@code arm}, or null if this is not a swing we handle. */
    private static Swing choose(Player player, InteractionHand arm) {
        boolean off = arm == InteractionHand.OFF_HAND;
        boolean fists = OffhandStrikeClient.barehanded();
        ItemStack held = fists ? ItemStack.EMPTY : off ? player.getOffhandItem() : player.getMainHandItem();
        float delay = Math.max(MIN_LENGTH, off || fists ? (float) OffhandStrike.cooldownTicks(player, held) : player.getCurrentItemAttackStrengthDelay());
        int next = combo++;
        // A dual wielder's two hands swing the same clip, the off hand mirrored; one hand alternates its two.
        boolean dual = Wielding.dualWielding(player);
        boolean right = dual || off || fists ? true : next % 2 == 0;
        AnimatedHand hand = off ? AnimatedHand.OFF_HAND : AnimatedHand.MAIN_HAND;
        if (held.isEmpty())
            // The punch clip is drawn on the other arm than the hand name says, so a fist swaps it.
            return off && !fists ? null : new Swing("bettercombat:" + (right ? "one_handed_punch" : "one_handed_uppercut_right"),
                    fists ? (off ? AnimatedHand.MAIN_HAND : AnimatedHand.OFF_HAND) : hand, arm, delay, upswing(WINDUP_FIST, delay), "bettercombat:fist_punch");
        var design = ModularStacks.build(held);
        if (design == null || ModularStacks.broken(held))
            return null;
        GearType type = GearData.known().types().get(design.type());
        if (type == null)
            return null;
        float h = Wielding.heaviness(held);
        float windup = upswing(Mth.lerp(h, WINDUP_LIGHT, WINDUP_HEAVY), delay);
        boolean two = Wielding.isTwoHanded(player, held);
        if (two && off)
            return null;
        if (two)
            hand = AnimatedHand.TWO_HANDED;
        String kind = WeaponPose.kind(design, type, true);
        boolean staff = kind.equals("staff");
        // A mining tool keeps vanilla's swing; a staff is swung in both hands whatever the grip, and not from the off hand.
        if (!(kind.equals("blade") || kind.equals("hammer") || kind.equals("dig") || staff) || kind.equals("dig") && !OffhandStrike.strikes(held)
                || staff && off)
            return null;
        if (kind.equals("hammer") && !off && !player.onGround() && player.fallDistance > 1.5f)
            return new Swing("bettercombat:two_handed_slam_heavy", AnimatedHand.TWO_HANDED, arm, delay, upswing(WINDUP_SLAM, delay), "bettercombat:hammer_slam");
        Strike.Offered chosen = Strike.of(player, held);
        if (chosen == null)
            return null;
        var style = chosen.style();
        if (staff)
            hand = AnimatedHand.TWO_HANDED;
        String clip = two || staff ? style.clipTwo() : style.clipOne(), sound = style.sound();
        if (clip.isEmpty())
            return null;
        float up = switch (style.windup()) {
            case "spear" -> upswing(WINDUP_SPEAR, delay);
            case "slam" -> upswing(WINDUP_SLAM, delay);
            default -> windup;
        };
        if (staff && style.id().equals("strike")) {
            // Today's staff cycle (the clips Better Combat's own staff attributes name): a slash each way, then a slam.
            if (next % 3 == 2) {
                clip = "bettercombat:two_handed_slam";
                sound = "bettercombat:staff_slam";
                up = upswing(WINDUP_HEAVY, delay);
            } else
                right = next % 3 == 0;
        }
        clip = sided(clip) ? clip + (right ? "_right" : "_left") : clip;
        Feedback.LOGGER.debug("[style-clip] {} -> {} (two-handed {})", style.id(), clip, two || staff);
        return new Swing(clip, hand, arm, delay, up, sound);
    }

    private static final java.util.Map<String, Boolean> SIDED = new java.util.HashMap<>();

    /** Whether Better Combat ships {@code clip} in a left and right form; cached, the resource lookup runs once per clip. */
    private static boolean sided(String clip) {
        return SIDED.computeIfAbsent(clip, c -> {
            var id = ResourceLocation.parse(c);
            return Minecraft.getInstance().getResourceManager()
                    .getResource(id.withPath("player_animations/" + id.getPath() + "_right.json")).isPresent();
        });
    }

    /** The strike's share of a {@code length}-tick swing that lands {@code ticks} in. */
    private static float upswing(float ticks, float length) {
        return Mth.clamp(ticks / length, 0.05f, 0.95f);
    }

    /** Plays a Better Combat clip on {@code player}: its own gearing puts the strike {@code upswing} of {@code length} ticks in. */
    private static void play(Player player, String clip, AnimatedHand hand, float length, float upswing) {
        if (player instanceof PlayerAttackAnimatable animatable) {
            animatable.playAttackAnimation(clip, hand, length, upswing);
            trail(player, animatable, clip, hand, Math.round(length * upswing));
        }
    }

    /**
     * Better Combat's slash trail for a modular weapon's swing, placed by clip (design read from Better Combat's
     * clip-keyed trail table; nothing copied) and coloured by the weapon's primary part's material. Its particles
     * appear when the strike lands, {@code delay} ticks in. No trail for a clip with no placement, or a stack with no design.
     */
    private static void trail(Player player, PlayerAttackAnimatable animatable, String clip, AnimatedHand hand, int delay) {
        boolean off = hand == AnimatedHand.OFF_HAND;
        ItemStack held = off ? player.getOffhandItem() : player.getMainHandItem();
        var design = ModularStacks.build(held);
        GearType type = design == null ? null : GearData.known().types().get(design.type());
        var part = type == null ? null : design.fill(type.primary());
        if (part == null)
            return;
        float roll = clip.endsWith("_left") ? 180f : 0f;
        ParticlePlacement placement;
        if (clip.startsWith("bettercombat:one_handed_slash_horizontal"))
            placement = new ParticlePlacement("slash90", 0f, -0.1f, 0f, 0f, 0f, roll);
        else if (clip.startsWith("bettercombat:two_handed_slash_horizontal"))
            placement = new ParticlePlacement("slash180", 0f, -0.1f, 0f, 0f, 0f, roll - 5f);
        else if (clip.startsWith("bettercombat:two_handed_slash_vertical"))
            placement = new ParticlePlacement("slash180", 0f, -0.1f, 0f, 0f, 0f, 90f);
        else if (clip.startsWith("bettercombat:one_handed_swipe_horizontal"))
            placement = new ParticlePlacement("slash90", 0f, -0.1f, 0f, 0f, 0f, 0f);
        else if (clip.equals("bettercombat:two_handed_spin"))
            placement = new ParticlePlacement("slash360", 0f, -0.1f, 0f, 0f, 0f, 0f);
        else if (clip.contains("handed_stab"))
            placement = new ParticlePlacement("stab", 0f, -0.15f, 0f, 0f, 0f, 0f);
        else
            return;
        long rgb = (MaterialColors.of(part) & 0xFFFFFFL) << 8; // Better Combat's colour is 0xRRGGBBAA
        var look = new TrailAppearance(new TrailAppearance.Part(rgb | 0xFFL, false),
                new TrailAppearance.Part(rgb | 0x99L, false));
        animatable.playAttackParticles(off, (float) player.entityInteractionRange(), delay, List.of(placement), look);
    }

    private static void stop(Player player, float fade) {
        if (player instanceof PlayerAttackAnimatable animatable)
            animatable.stopAttackAnimation(fade);
    }

    private static void sound(Player player, String id) {
        if (id.isEmpty())
            return;
        player.level().playLocalSound(player.getX(), player.getY(), player.getZ(),
                SoundEvent.createVariableRangeEvent(ResourceLocation.parse(id)), SoundSource.PLAYERS, 1f, 1f, false);
    }

    /** Another player's swing, relayed: play the clip now and the strike sound when it lands. */
    public static void playRemote(SwingPlayPayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(p.entity()) instanceof AbstractClientPlayer who))
            return; // a cast's clip (Uppercut) is also sent to its caster; a relayed swing never is
        AnimatedHand[] hands = AnimatedHand.values();
        play(who, p.clip(), hands[Mth.clamp(p.hand(), 0, hands.length - 1)], p.length(), p.upswing());
        REMOTE.add(new RemoteStrike(p.entity(), mc.level.getGameTime() + Math.round(p.length() * p.upswing()), p.sound()));
    }

    /** The sprung plate's punch: the whole clip takes this many ticks, and its strike lands this many in (the window's start, not its end). */
    private static final float PUNCH_LENGTH = 12f, PUNCH_STRIKE = 1.5f;

    /**
     * The sprung plate's parry, drawn as Better Combat's punch: the fist is not there and then it is, the strike
     * landing at the very start of the window, and the draw back is brisk (a short clip, so its second half
     * plays quickly). Its pace is its own, not the window's or the recovery's: the clip is only the look.
     */
    /**
     * The blast chamber's punch: the same Better Combat punch on the gauntlet's arm, run over the whole punch animation
     * ({@code PunchTuning.PUNCH_TICKS}) with the strike {@code PUNCH_STRIKE_TICKS} in, where the server lands the hit.
     */
    public static void knucklePunch(AbstractClientPlayer player) {
        AnimatedHand hand = io.github.soundgoodizerfan.feedback.combat.punch.Punching.hand(player) == InteractionHand.OFF_HAND ? AnimatedHand.OFF_HAND : AnimatedHand.MAIN_HAND;
        float length = io.github.soundgoodizerfan.feedback.combat.punch.PunchTuning.PUNCH_TICKS;
        play(player, "bettercombat:one_handed_punch", hand, length, 3f / length);
    }

    public static void punchParry(AbstractClientPlayer player) {
        AnimatedHand hand = io.github.soundgoodizerfan.feedback.combat.punch.Punching.hand(player) == InteractionHand.OFF_HAND ? AnimatedHand.OFF_HAND : AnimatedHand.MAIN_HAND;
        play(player, "bettercombat:one_handed_punch", hand, PUNCH_LENGTH, PUNCH_STRIKE / PUNCH_LENGTH);
    }
}
