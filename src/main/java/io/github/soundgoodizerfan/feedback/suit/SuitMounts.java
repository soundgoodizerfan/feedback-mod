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
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;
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
    /** The shape a part is cut to: its variant, or the role's base shape when it is cut to that (a base part stores no variant name). */
    public static String shape(ModularType.Role role, ModularDesign.Part part) {
        return role.variant(part).map(ModularType.Variant::name).filter(n -> !n.isEmpty())
                .orElseGet(() -> role.part().map(ModularType.Shaping::base).orElse(""));
    }

    /** The mount kind of a mount part, base shape included. */
    public static int kindOf(ModularType.Role role, ModularDesign.Part part) {
        return kindOf(shape(role, part));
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

    /** Whether {@code kind} takes an electric gun only (the chest and palm mounts are beams). */
    public static boolean beamOnly(int kind) {
        return kind == 4 || kind == 6;
    }

    /** Whether {@code gun} was built with a mount grip: it cannot be fired by hand. */
    public static boolean gripped(ItemStack gun) {
        ModularDesign d = gun.isEmpty() ? null : ModularStacks.design(gun);
        ModularType t = d == null ? null : ModularTypes.known(d.type());
        if (t == null)
            return false;
        for (ModularDesign.Part p : d.parts()) {
            var role = t.roles().get(p.role());
            if (role != null && role.name().equals("grip") && p.variant().endsWith("mount"))
                return true;
        }
        return false;
    }

    /** The receiver variant of {@code gun}: its receiver part's variant, or {@code launcher} for the one-receiver launcher, empty for none. */
    public static String receiver(ItemStack gun) {
        ModularDesign d = ModularStacks.design(gun);
        ModularType t = d == null ? null : ModularTypes.known(d.type());
        if (t == null)
            return "";
        if (t.family() == ModularType.Family.AIR_GUN)
            return "launcher";
        for (ModularDesign.Part p : d.parts()) {
            var role = t.roles().get(p.role());
            // a receiver cut to the role's base shape stores no variant name: it is the base (a handgun)
            if (role != null && role.name().equals("receiver"))
                return shape(role, p);
        }
        return "";
    }

    /** Whether {@code gun} is electric (the beam mounts take only these). */
    public static boolean electric(ItemStack gun) {
        ModularDesign d = ModularStacks.design(gun);
        ModularType t = d == null ? null : ModularTypes.known(d.type());
        return t != null && t.family() == ModularType.Family.ELECTRIC_GUN;
    }

    /** One mounted gun: where it sits, and where to write it back. */
    private record Mount(ItemStack piece, int slotPart, int kind, int pieceIndex, ItemStack module, ItemStack gun) {
    }

    /** The worn exo glove, or empty. */
    public static ItemStack glove(net.minecraft.world.entity.player.Player player) {
        ItemStack[] out = {ItemStack.EMPTY};
        CuriosApi.getCuriosInventory(player).ifPresent(inv -> inv.findCurios(s -> s.getItem() instanceof io.github.soundgoodizerfan.feedback.modular.item.ModularGlove
                && ModularStacks.figures(s) != null && ModularStacks.figures(s).get(io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig.SUIT_SLOTS) > 0f)
                .stream().findFirst().ifPresent(r -> out[0] = r.stack()));
        return out[0];
    }

    private static List<Mount> mounts(ServerPlayer p) {
        List<Mount> out = new ArrayList<>();
        ItemStack[] pieces = {p.getItemBySlot(EquipmentSlot.HEAD), p.getItemBySlot(EquipmentSlot.CHEST), p.getItemBySlot(EquipmentSlot.LEGS),
                p.getItemBySlot(EquipmentSlot.FEET), glove(p)};
        for (int k = 0; k < pieces.length; k++) {
            ItemStack piece = pieces[k];
            ModularDesign d = piece.isEmpty() ? null : ModularStacks.design(piece);
            ModularType t = d == null ? null : ModularTypes.known(d.type());
            if (t == null)
                continue;
            List<ModularDesign.Part> parts = d.parts();
            for (int i = 0; i < parts.size(); i++) {
                ModularDesign.Part slot = parts.get(i);
                var role = t.roles().get(slot.role());
                if (role == null || !role.name().startsWith("upgrade") || slot.sub().isEmpty() || ModularStacks.broken(slot.sub()))
                    continue;
                ModularDesign md = ModularStacks.design(slot.sub());
                ModularType mt = md == null ? null : ModularTypes.known(md.type());
                if (mt == null)
                    continue;
                int kind = 0;
                ItemStack gun = ItemStack.EMPTY;
                for (ModularDesign.Part mp : md.parts()) {
                    var mr = mt.roles().get(mp.role());
                    if (mr == null)
                        continue;
                    if (mr.name().equals("module_mount"))
                        kind = kindOf(mr, mp);
                    else if (mr.name().equals("mounted_gun"))
                        gun = mp.sub();
                }
                if (kind == 0 || gun.isEmpty() || pieceOf(kind) != k)
                    continue;
                out.add(new Mount(piece, i, kind, k, slot.sub(), gun));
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
        ItemStack gun = m.gun.copy();
        GunMechanism mech = gun.getItem() instanceof GunItem g ? g.mechanism() : null;
        if (mech == null)
            return false;
        // supply: a firearm is fed rounds from the pack when its feed is empty
        GunSpec spec = GunSpec.of(gun).orElse(null);
        if (spec != null && GunAmmo.count(gun) == 0)
            GunAmmo.loadLoose(p.getInventory(), gun, spec);
        Vec3 origin = muzzle(p, m.kind);
        float yaw = p.getYRot(), pitch = p.getXRot();
        float noise = SuitModules.noise(mod);
        // a circuit aims the mount: it picks the nearest hostile in range and line of sight, wide of it by its noise
        if (SuitModules.hasCircuit(mod)) {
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
        Tu before = ItemHeat.get(gun, p.level());
        boolean fired;
        io.github.soundgoodizerfan.feedback.weapon.GunShots.muzzle(origin);
        try {
            fired = mech.trigger(p.serverLevel(), p, gun, yaw, pitch, System.currentTimeMillis(), true, net.minecraft.world.InteractionHand.MAIN_HAND);
        } finally {
            io.github.soundgoodizerfan.feedback.weapon.GunShots.muzzle(null);
        }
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

    /** Whether the glove {@code piece} carries a palm boss addon. */
    private static boolean palmBoss(ItemStack piece) {
        ModularDesign d = ModularStacks.design(piece);
        ModularType t = d == null ? null : ModularTypes.known(d.type());
        if (t == null)
            return false;
        for (ModularDesign.Part p : d.parts()) {
            var role = t.roles().get(p.role());
            if (role != null && role.name().equals("palm_boss"))
                return true;
        }
        return false;
    }

    /** Puts the fired gun back in its module and the module back in its piece, so what it spent stays spent. */
    private static void writeBack(Mount m, ItemStack gun) {
        ModularDesign md = ModularStacks.design(m.module);
        ModularType mt = ModularTypes.known(md.type());
        List<ModularDesign.Part> mparts = new ArrayList<>(md.parts());
        for (int i = 0; i < mparts.size(); i++) {
            var mp = mparts.get(i);
            if (mt.roles().get(mp.role()).name().equals("mounted_gun"))
                mparts.set(i, new ModularDesign.Part(mp.role(), mp.material(), mp.form(), mp.count(), mp.kind(), mp.variant(), mp.flaw(), mp.measures(), gun.copyWithCount(1)));
        }
        ItemStack module = m.module.copy();
        module.set(FModular.DESIGN.get(), md.withParts(mparts));
        ModularDesign pd = ModularStacks.design(m.piece);
        List<ModularDesign.Part> pparts = new ArrayList<>(pd.parts());
        var slot = pparts.get(m.slotPart);
        pparts.set(m.slotPart, new ModularDesign.Part(slot.role(), slot.material(), slot.form(), slot.count(), slot.kind(), slot.variant(), slot.flaw(), slot.measures(), module));
        m.piece.set(FModular.DESIGN.get(), pd.withParts(pparts));
    }
}
