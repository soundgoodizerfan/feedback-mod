// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.suit;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.weapon.GunAmmo;
import io.github.soundgoodizerfan.feedback.weapon.GunItem;
import io.github.soundgoodizerfan.feedback.weapon.GunMechanism;
import io.github.soundgoodizerfan.feedback.weapon.GunSpec;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * Guns on the suit. A gun built with a mount grip (variant {@code mount} of its grip role) cannot be fired by hand; held whole in a mount module's
 * {@code mounted_gun} role it is fired by the suit's {@link SuitCast#VOLLEY} (every mount at once) and {@link SuitCast#RIPPLE} (one after another).
 * Which mount kind takes which gun is read from the gun's receiver variant ({@link #fits}); which piece a kind sits on is {@link #pieceOf}.
 */
public final class SuitMounts {

    private SuitMounts() {
    }

    /** Mount kinds, the index being what a module bakes into its second figure. */
    private static final String[] KINDS = {"", "back", "arm", "shoulder", "chest", "hip", "palm"};

    /** Kind index of a mount variant name ({@code back_mount} and so on), 0 for none. */
    /** The shape a part is cut to: its variant name, else the part's first (standard) variant. */
    public static String shape(GearBuild.Fill part) {
        if (!part.variant().isEmpty())
            return part.variant();
        var def = GearData.known().parts().get(part.part());
        return def == null || def.variants().isEmpty() ? "" : def.variants().get(0).name();
    }

    /** The mount kind of a mount part. */
    public static int kindOf(GearBuild.Fill part) {
        return kindOf(shape(part));
    }

    public static int kindOf(String variant) {
        for (int i = 1; i < KINDS.length; i++)
            if (variant.equals(KINDS[i] + "_mount"))
                return i;
        return 0;
    }

    /** The suit piece mount kind {@code kind} sits on, -1 for none. */
    public static int pieceOf(int kind) {
        return switch (kind) {
            case 1, 2, 3, 4 -> SuitModules.CHEST;
            case 5 -> SuitModules.LEGS;
            case 6 -> SuitModules.HANDS;
            default -> -1;
        };
    }

    /** Whether a gun of {@code receiver} fits mount {@code kind} (the receiver room table of the spec). */
    public static boolean fits(int kind, String receiver) {
        return switch (kind) {
            case 1 -> receiver.equals("handgun") || receiver.equals("long_gun") || receiver.equals("squirt_frame");
            case 2 -> receiver.equals("handgun") || receiver.equals("long_gun") || receiver.equals("machine_gun") || receiver.equals("squirt_frame")
                    || receiver.equals("lance_frame");
            case 3 -> !receiver.isEmpty();
            case 4, 5, 6 -> receiver.equals("handgun");
            default -> false;
        };
    }

    /** Whether {@code gun} was built with a mount grip: it cannot be fired by hand. */
    public static boolean gripped(ItemStack gun) {
        GearBuild d = gun.isEmpty() ? null : ModularStacks.build(gun);
        GearBuild.Fill grip = d == null ? null : d.fill("grip");
        return grip != null && grip.variant().endsWith("mount");
    }

    /** The receiver variant of {@code gun}: its receiver part's variant, or {@code launcher} for the one-receiver launcher, empty for none. */
    public static String receiver(ItemStack gun) {
        GearBuild d = ModularStacks.build(gun);
        GearType t = d == null ? null : GearData.known().types().get(d.type());
        if (t == null)
            return "";
        if (io.github.soundgoodizerfan.feedback.weapon.GunKind.LAUNCHER.is(t))
            return "launcher";
        GearBuild.Fill receiver = d.fill("receiver");
        return receiver == null ? "" : shape(receiver);
    }

    /** Whether {@code gun} is electric (the beam mounts take only these). */
    public static boolean electric(ItemStack gun) {
        GearBuild d = ModularStacks.build(gun);
        GearType t = d == null ? null : GearData.known().types().get(d.type());
        return io.github.soundgoodizerfan.feedback.weapon.GunKind.PULSE.is(t);
    }

    /** One mounted gun: where it sits, and where to write it back. */
    private record Mount(ItemStack piece, String slotSocket, int slotPart, int kind, int pieceIndex, ItemStack module, ItemStack gun, int number) {
    }

    /** The worn exo glove, or empty. */
    public static ItemStack glove(net.minecraft.world.entity.player.Player player) {
        ItemStack[] out = {ItemStack.EMPTY};
        CuriosApi.getCuriosInventory(player).ifPresent(inv -> inv.findCurios(s -> s.getItem() instanceof io.github.soundgoodizerfan.feedback.modular.item.ModularGlove
                && ModularStacks.figures(s) != null && ModularStacks.figures(s).get(io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig.SUIT_SLOTS) > 0f)
                .stream().findFirst().ifPresent(r -> out[0] = r.stack()));
        return out[0];
    }

    private static List<Mount> mounts(net.minecraft.world.entity.player.Player p) {
        List<Mount> out = new ArrayList<>();
        ItemStack[] pieces = {p.getItemBySlot(EquipmentSlot.HEAD), p.getItemBySlot(EquipmentSlot.CHEST), p.getItemBySlot(EquipmentSlot.LEGS),
                p.getItemBySlot(EquipmentSlot.FEET), glove(p)};
        for (int k = 0; k < pieces.length; k++) {
            ItemStack piece = pieces[k];
            GearBuild d = piece.isEmpty() ? null : ModularStacks.build(piece);
            if (d == null)
                continue;
            for (var socket : d.sockets().entrySet()) {
                if (!socket.getKey().startsWith("upgrade"))
                    continue;
                List<GearBuild.Fill> slots = socket.getValue();
                for (int i = 0; i < slots.size(); i++) {
                    GearBuild.Fill slot = slots.get(i);
                    if (slot.held().isEmpty() || ModularStacks.broken(slot.held()))
                        continue;
                    GearBuild md = ModularStacks.build(slot.held());
                    if (md == null)
                        continue;
                    GearBuild.Fill mount = md.fill("mechanism");
                    GearBuild.Fill held = md.fill("mounted_gun");
                    int kind = mount == null ? 0 : kindOf(mount);
                    ItemStack gun = held == null ? ItemStack.EMPTY : held.held();
                    if (kind == 0 || gun.isEmpty() || pieceOf(kind) != k)
                        continue;
                    out.add(new Mount(piece, socket.getKey(), i, kind, k, slot.held(), gun, out.size()));
                }
            }
        }
        return out;
    }

    /** Where a mount's muzzle is: a fixed offset from the body (right, up, forward), turned with the body. */
    private static Vec3 muzzle(ServerPlayer p, int kind) {
        double[] o = switch (kind) {
            case 1 -> new double[] {0.0, 1.55, -0.35};
            case 2 -> new double[] {0.4, 1.15, 0.45};
            case 3 -> new double[] {0.4, 1.7, 0.3};
            case 4 -> new double[] {0.0, 1.3, 0.4};
            case 5 -> new double[] {0.3, 0.9, 0.3};
            default -> new double[] {-0.4, 1.0, 0.5};
        };
        float yaw = p.yBodyRot * Mth.DEG_TO_RAD;
        double sin = Mth.sin(yaw), cos = Mth.cos(yaw);
        // forward is (-sin, cos); right is (-cos, -sin)
        return p.position().add(o[2] * -sin + o[0] * -cos, o[1], o[2] * cos + o[0] * -sin);
    }

    // --- the fight casts' view of the mounts ----------------------------------------------------

    /** Whether {@code p} wears a mount with a gun in it; read off the worn stacks, so both sides answer alike. */
    public static boolean armed(net.minecraft.world.entity.player.Player p) {
        return !mounts(p).isEmpty();
    }

    /** Whether {@code piece} is a suit piece with a gun on a mount in one of its upgrade slots. */
    public static boolean holdsGun(ItemStack piece) {
        GearBuild d = piece.isEmpty() ? null : ModularStacks.build(piece);
        if (d == null)
            return false;
        for (var socket : d.sockets().entrySet())
            if (socket.getKey().startsWith("upgrade"))
                for (GearBuild.Fill slot : socket.getValue()) {
                    GearBuild md = slot.held().isEmpty() ? null : ModularStacks.build(slot.held());
                    GearBuild.Fill held = md == null ? null : md.fill("mounted_gun");
                    if (held != null && !held.held().isEmpty())
                        return true;
                }
        return false;
    }

    /**
     * Every mounted gun fires once, now, the {@code i}th at {@code at.apply(i)}: a fighter's own aim, which no circuit overrides (it still
     * wanders by its noise). The same shot, supply, charge and heat as a volley.
     *
     * @return the summed recoil impulse of the guns that fired (kg m/s), negative when none did
     */
    public static float salvo(ServerPlayer p, java.util.function.IntFunction<Vec3> at) {
        float[] worn = ExoSuit.of(p).mod(), mod = worn == null ? new float[SuitModules.SLOTS] : worn;
        List<Mount> list = mounts(p);
        float impulse = 0f;
        boolean any = false;
        for (int i = 0; i < list.size(); i++) {
            Mount m = list.get(i);
            var figures = m.gun.getItem() instanceof GunItem ? GunItem.figures(m.gun) : null;
            if (shoot(p, m, mod, at.apply(i))) {
                any = true;
                impulse += figures == null ? 0f : figures.impulse();
            }
        }
        return any ? impulse : -1f;
    }

    // --- firing ---------------------------------------------------------------------------------

    /** Ripple shots waiting: per player, the mounts still to fire and the ticks to the next. */
    private static final class Queue {
        final List<Mount> left = new ArrayList<>();
        int wait;
        float[] mod;
    }

    private static final Map<UUID, Queue> RIPPLES = new HashMap<>();

    /** Fires every mount at once ({@code ripple} false) or queues them to fire one after another; false when nothing could fire. */
    static boolean fire(ServerPlayer p, boolean ripple, float[] mod) {
        List<Mount> list = mounts(p);
        if (list.isEmpty())
            return false;
        if (!ripple) {
            boolean any = false;
            for (Mount m : list)
                any |= shoot(p, m, mod);
            return any;
        }
        Queue q = new Queue();
        q.left.addAll(list);
        q.mod = mod;
        RIPPLES.put(p.getUUID(), q);
        return shootNext(p, q);
    }

    private static boolean shootNext(ServerPlayer p, Queue q) {
        while (!q.left.isEmpty()) {
            Mount m = q.left.remove(0);
            q.wait = SuitTuning.RIPPLE_GAP;
            if (shoot(p, m, q.mod))
                return true;
        }
        RIPPLES.remove(p.getUUID());
        return false;
    }

    /** Called every tick for a wearer: the next ripple shot when its gap is over. */
    static void tick(ServerPlayer p) {
        Queue q = RIPPLES.get(p.getUUID());
        if (q == null)
            return;
        if (q.wait-- > 0)
            return;
        if (!shootNext(p, q))
            RIPPLES.remove(p.getUUID());
    }

    static void forget(UUID id) {
        RIPPLES.remove(id);
    }

    private static boolean shoot(ServerPlayer p, Mount m, float[] mod) {
        return shoot(p, m, mod, null);
    }

    /** {@code aim} is the point to hit, or null for the volley's own aim (the look, or what a circuit picks). */
    private static boolean shoot(ServerPlayer p, Mount m, float[] mod, Vec3 aim) {
        ItemStack gun = m.gun.copy();
        GunMechanism mech = gun.getItem() instanceof GunItem g ? g.mechanism() : null;
        if (mech == null)
            return false;
        // supply: a firearm is fed rounds from the pack when its feed is empty
        GunSpec spec = GunSpec.of(gun).orElse(null);
        if (spec != null && GunAmmo.count(gun) == 0)
            GunAmmo.loadLoose(p.getInventory(), gun, spec);
        // a caster's empty tank is topped up from a fluid item carried in the pack
        if (gun.getItem() instanceof io.github.soundgoodizerfan.feedback.modular.item.ModularCaster)
            io.github.soundgoodizerfan.feedback.modular.item.ModularCaster.topUp(p.getInventory(), gun);
        Vec3 origin = muzzle(p, m.kind);
        float yaw = p.getYRot(), pitch = p.getXRot();
        float noise = SuitModules.noise(mod);
        // a circuit aims the mount: it picks the nearest hostile in range and line of sight, wide of it by its noise
        if (aim != null) {
            Vec3 to = aim.subtract(origin);
            float err = SuitModules.hasCircuit(mod) ? SuitTuning.MOUNT_AIM_NOISE_DEG * noise * (m.kind == 6 && palmBoss(m.piece) ? SuitTuning.PALM_BOSS_STEADY : 1f) : 0f;
            yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90f + (p.getRandom().nextFloat() - 0.5f) * 2f * err;
            pitch = (float) -(Mth.atan2(to.y, Math.hypot(to.x, to.z)) * Mth.RAD_TO_DEG) + (p.getRandom().nextFloat() - 0.5f) * 2f * err;
        } else if (SuitModules.hasCircuit(mod)) {
            double range = SuitTuning.MOUNT_AIM_BASE + SuitTuning.MOUNT_AIM_RANGE * (SuitModules.reachGain(mod) - 1f) / Math.max(1e-3f, SuitTuning.CIRCUIT_REACH);
            LivingEntity target = null;
            double best = range * range;
            for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range), e -> e instanceof Enemy && e.isAlive() && p.hasLineOfSight(e))) {
                double d = e.distanceToSqr(p);
                if (d < best) {
                    best = d;
                    target = e;
                }
            }
            if (target != null) {
                Vec3 to = target.getBoundingBox().getCenter().subtract(origin);
                yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90f;
                pitch = (float) -(Mth.atan2(to.y, Math.hypot(to.x, to.z)) * Mth.RAD_TO_DEG);
                // a palm boss seats a palm-mounted gun against the hand: it wanders less off the aim
                float err = SuitTuning.MOUNT_AIM_NOISE_DEG * noise * (m.kind == 6 && palmBoss(m.piece) ? SuitTuning.PALM_BOSS_STEADY : 1f);
                yaw += (p.getRandom().nextFloat() - 0.5f) * 2f * err;
                pitch += (p.getRandom().nextFloat() - 0.5f) * 2f * err;
            }
        }
        if (io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.is(gun))
            return false; // a prototype fires from a hand only
        Tu before = ItemHeat.get(gun, p.level());
        boolean fired;
        io.github.soundgoodizerfan.feedback.weapon.GunShots.muzzle(origin, m.number);
        try {
            fired = mech.trigger(p.serverLevel(), p, gun, yaw, pitch, System.currentTimeMillis(), true, net.minecraft.world.InteractionHand.MAIN_HAND);
        } finally {
            io.github.soundgoodizerfan.feedback.weapon.GunShots.muzzle(null);
        }
        io.github.soundgoodizerfan.feedback.Feedback.LOGGER.info("[mount] k={} slot={} {} fired={} left={} yaw={} pitch={} aim={} from={}", m.pieceIndex, m.slotPart, m.slotSocket, fired, GunAmmo.count(gun), yaw, pitch, aim, origin);
        if (!fired)
            return false;
        // the barrel sits against the suit: its heat goes into the suit's, and the gun stays at the heat it had
        Tu after = ItemHeat.get(gun, p.level());
        // a palm boss is a block of metal between barrel and hand: it takes part of that heat off the suit
        SuitServer.addHeat(p, Math.max(0f, after.value() - before.value()) * SuitTuning.MOUNT_HEAT_SHARE
                * (m.kind == 6 && palmBoss(m.piece) ? SuitTuning.PALM_BOSS_HEAT : 1f));
        ItemHeat.set(gun, before, p.level());
        SuitServer.draw(p, SuitTuning.MOUNT_FIRE_COST);
        writeBack(m, gun);
        return true;
    }

    /** A kill by {@code fired}, the copy a mount shot with: counted on the gun in the module it came from. */
    public static void tally(net.minecraft.world.entity.player.Player player, ItemStack fired) {
        if (!(player instanceof ServerPlayer p))
            return;
        for (Mount m : mounts(p))
            if (io.github.soundgoodizerfan.feedback.combat.hit.KillCounter.count(m.gun) >= 0 && io.github.soundgoodizerfan.feedback.combat.hit.KillCounter.same(m.gun, fired)) {
                ItemStack gun = m.gun.copy();
                io.github.soundgoodizerfan.feedback.combat.hit.KillCounter.tally(gun);
                writeBack(m, gun);
                return;
            }
    }

    /** Whether the glove {@code piece} carries a palm boss addon. */
    private static boolean palmBoss(ItemStack piece) {
        GearBuild d = ModularStacks.build(piece);
        return d != null && d.fill("palm_boss") != null;
    }

    /** Puts the fired gun back in its module and the module back in its piece, so what it spent stays spent. */
    private static void writeBack(Mount m, ItemStack gun) {
        GearBuild md = ModularStacks.build(m.module);
        ItemStack module = m.module.copy();
        GearBuild.Fill held = md.fill("mounted_gun");
        module.set(FModular.BUILD.get(), md.with("mounted_gun", List.of(held.withHeld(gun.copyWithCount(1)))));
        GearBuild pd = ModularStacks.build(m.piece);
        List<GearBuild.Fill> slots = new ArrayList<>(pd.sockets().get(m.slotSocket));
        slots.set(m.slotPart, slots.get(m.slotPart).withHeld(module));
        m.piece.set(FModular.BUILD.get(), pd.with(m.slotSocket, slots));
    }
}
