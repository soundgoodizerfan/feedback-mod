// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.mca;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.stream.Stream;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.registry.FWeapons;
import io.github.soundgoodizerfan.feedback.weapon.AmmoCrateBlockEntity;
import io.github.soundgoodizerfan.feedback.weapon.Cartridge;
import io.github.soundgoodizerfan.feedback.weapon.GunAmmo;
import io.github.soundgoodizerfan.feedback.weapon.GunSpec;
import io.github.soundgoodizerfan.feedback.weapon.GunUse;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * MCA's guards and archers ({@code VillagerEntityMCA.isGuard}) and the Feedback guns they carry: what a guard holds, where its rounds
 * are, where it fetches more, and how a player hands it a gun. Everything of MCA's is reached by name and reflection (nothing here is
 * linked); {@link GuardGunBehavior} is the brain behaviour that fires.
 *
 * <p>Rounds are the loose cartridge items in the guard's MCA inventory whose bore is the gun's. Out of rounds, a guard walks to a
 * container and takes some: first an {@link AmmoCrateBlockEntity} inside its home village, then a container inside an armory building of
 * that village ({@code Village.getBuildingsOfType("armory")}, {@code Building.containsPos}); never any other container.
 *
 * <p>Design taken from mcaxtacz (Mca x Tacz Compat; MIT per its CurseForge page, see {@code THIRD-PARTY-LICENSES.md}): the player hands a
 * gun and rounds over by right-click, a guard that runs dry takes rounds from a container, a gun-bash is allowed. Rejected: a free
 * magazine on handover, its tick-event driver with wall-clock timers and static per-UUID maps, snapping the body's rotation, erasing the
 * walk target every tick, a fixed 48-block range, no line-of-sight or friendly-fire check, chat spam, a gun that does not drop, TACZ ids.
 * No code or asset is copied.
 */
public final class GuardGuns {

    private GuardGuns() {
    }

    /** How far past a village's border (blocks) an ammunition crate still counts as its own. */
    private static final int CRATE_MARGIN = 8;
    /** The most blocks a guard walks for rounds. */
    private static final double FETCH_RANGE = 64;
    /** The most positions of an armory's box that are looked through in one scan. */
    private static final long ARMORY_SCAN_MAX = 20000;
    /** The most rounds a guard takes from a container at one visit. */
    static final int TAKE_MAX = 24;

    // --- MCA by name -------------------------------------------------------------------------------------------------------------

    private static Class<?> villagerClass;
    private static Method isGuard, getInventory, getResidency, getHomeVillage, withinBorder, ofType, containsPos, pos0, pos1;
    private static boolean broken;

    private static boolean ready() {
        if (broken)
            return false;
        if (villagerClass != null)
            return true;
        try {
            Class<?> v = Class.forName("net.conczin.mca.entity.VillagerEntityMCA");
            isGuard = v.getMethod("isGuard");
            getInventory = v.getMethod("getInventory");
            getResidency = v.getMethod("getResidency");
            getHomeVillage = Class.forName("net.conczin.mca.entity.ai.Residency").getMethod("getHomeVillage");
            Class<?> village = Class.forName("net.conczin.mca.server.world.data.Village");
            withinBorder = village.getMethod("isWithinBorder", BlockPos.class, int.class);
            ofType = village.getMethod("getBuildingsOfType", String.class);
            Class<?> building = Class.forName("net.conczin.mca.server.world.data.Building");
            containsPos = building.getMethod("containsPos", net.minecraft.core.Vec3i.class);
            pos0 = building.getMethod("getPos0");
            pos1 = building.getMethod("getPos1");
            villagerClass = v;
            return true;
        } catch (ReflectiveOperationException | LinkageError e) {
            broken = true;
            Feedback.LOGGER.warn("mca compat: guard guns could not reach MCA ({}), guards keep to bows and swords", e.toString());
            return false;
        }
    }

    /** Whether {@code e} is an MCA guard or archer. */
    public static boolean isGuard(Entity e) {
        if (!ready() || !villagerClass.isInstance(e))
            return false;
        try {
            return (boolean) isGuard.invoke(e);
        } catch (ReflectiveOperationException ex) {
            broken = true;
            return false;
        }
    }

    static SimpleContainer inventory(LivingEntity v) {
        try {
            return (SimpleContainer) getInventory.invoke(v);
        } catch (ReflectiveOperationException ex) {
            broken = true;
            return null;
        }
    }

    private static Optional<?> village(LivingEntity v) {
        try {
            return (Optional<?>) getHomeVillage.invoke(getResidency.invoke(v));
        } catch (ReflectiveOperationException ex) {
            broken = true;
            return Optional.empty();
        }
    }

    // --- the guard and its gun ---------------------------------------------------------------------------------------------------

    /** A guard with a gun in hand that can be fired. */
    public static boolean armed(LivingEntity v) {
        return isGuard(v) && GunUse.usable(v.getMainHandItem());
    }

    /** Loose rounds of {@code bore} in {@code box}. */
    static int loose(Container box, int bore) {
        int n = 0;
        for (int i = 0; i < box.getContainerSize(); i++)
            if (round(box.getItem(i), bore))
                n += box.getItem(i).getCount();
        return n;
    }

    private static boolean round(ItemStack s, int bore) {
        Cartridge c = s.get(FWeapons.CARTRIDGE.get());
        return s.is(FWeapons.CARTRIDGE_ITEM.get()) && c != null && c.boreMm() == bore;
    }

    /** The guard's own loose rounds for {@code design}. */
    public static GunUse.Rounds rounds(LivingEntity v, GunSpec design) {
        SimpleContainer inv = inventory(v);
        return new GunUse.Rounds() {
            @Override
            public int count() {
                return loose(inv, design.boreMm());
            }

            @Override
            public Cartridge take() {
                for (int i = 0; i < inv.getContainerSize(); i++)
                    if (round(inv.getItem(i), design.boreMm())) {
                        Cartridge c = inv.getItem(i).get(FWeapons.CARTRIDGE.get());
                        inv.getItem(i).shrink(1);
                        if (inv.getItem(i).isEmpty())
                            inv.setItem(i, ItemStack.EMPTY);
                        inv.setChanged();
                        return c;
                    }
                return null;
            }
        };
    }

    /** Whether the gun in hand has a round in it or one in the guard's inventory. */
    public static boolean hasRounds(LivingEntity v) {
        ItemStack gun = v.getMainHandItem();
        var design = GunSpec.of(gun);
        return design.isPresent() && (GunAmmo.count(gun) > 0 || loose(inventory(v), design.get().boreMm()) > 0);
    }

    /**
     * Whether the gun in this guard's hand takes the place of a bow or sword: it is fired and has rounds, or the guard is on its way
     * for more. The MCA melee and walk-to-target tasks ask this (through the {@code isHoldingRangedWeapon} mixin) and stand aside.
     */
    public static boolean holding(LivingEntity v) {
        return isGuard(v) && v.getData(FWeapons.GUARD_AMMO_RUN.get()).isPresent() || armed(v) && hasRounds(v);
    }

    // --- equipment ---------------------------------------------------------------------------------------------------------------

    /** MCA is about to dress the guard (it overwrites the hand): the gun in hand goes into the inventory first, so it is never lost. */
    public static void stash(LivingEntity v) {
        if (v.level().isClientSide || !isGuard(v) || GunSpec.of(v.getMainHandItem()).isEmpty())
            return;
        ItemStack left = inventory(v).addItem(takeHand(v));
        if (!left.isEmpty())
            v.spawnAtLocation(left);
    }

    /** MCA has dressed the guard: a gun in the inventory goes back in the hand of a guard on duty. */
    public static void restore(LivingEntity v) {
        if (!v.level().isClientSide && isGuard(v) && GunSpec.of(v.getMainHandItem()).isEmpty() && onDuty(v))
            equipBest(v);
    }

    /** Makes a guard with a target put down a drink it is only sipping (Townstead fills this in). */
    public static java.util.function.Consumer<LivingEntity> freeHand = v -> {
    };

    /** The gun out of the hand. Emptied before the slot is set: MCA files whatever real item a set displaces into the inventory, a second copy of it. */
    private static ItemStack takeHand(LivingEntity v) {
        ItemStack gun = v.getMainHandItem().copyAndClear();
        v.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        return gun;
    }

    private static MemoryModuleType<?> wearsArmor;

    /** MCA remembers {@code WEARS_ARMOR} while the guard is on duty; if its type cannot be found a guard is taken to be on duty. */
    private static boolean onDuty(LivingEntity v) {
        try {
            if (wearsArmor == null)
                wearsArmor = (MemoryModuleType<?>) Class.forName("net.conczin.mca.entity.ai.MemoryModuleTypeMCA").getField("WEARS_ARMOR").get(null);
            return v.getBrain().getMemoryInternal(wearsArmor).isPresent();
        } catch (ReflectiveOperationException | LinkageError | ClassCastException e) {
            return true;
        }
    }

    /** The best gun in the inventory (most rounds in it and for it) goes in hand; MCA files what was there. True if one moved (not while it eats). */
    public static boolean equipBest(LivingEntity v) {
        SimpleContainer inv = inventory(v);
        int best = -1, bestScore = -1;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            var spec = GunSpec.of(inv.getItem(i));
            if (spec.isEmpty() || !GunUse.usable(inv.getItem(i)))
                continue;
            int score = GunAmmo.count(inv.getItem(i)) * 100 + Math.min(99, loose(inv, spec.get().boreMm()));
            if (score > bestScore) {
                best = i;
                bestScore = score;
            }
        }
        if (best < 0)
            return false;
        ItemStack gun = inv.getItem(best);
        inv.setItem(best, ItemStack.EMPTY);
        v.setItemSlot(EquipmentSlot.MAINHAND, gun);
        if (v.getMainHandItem() != gun) { // Townstead refuses any change of a hand that holds a meal
            inv.setItem(best, gun);
            return false;
        }
        Feedback.LOGGER.debug("mca compat: {} takes a gun in hand ({} loaded, {} loose rounds for it)", v.getName().getString(),
                GunAmmo.count(gun), GunSpec.of(gun).map(s -> loose(inv, s.boreMm())).orElse(0));
        McaCompat.applied("a guard's best gun goes in hand");
        return true;
    }

    /** A guard dying: MCA empties the hands before it drops anything, so the gun in hand drops here, whole, with what it holds. */
    public static void dropHand(LivingEntity v) {
        if (v.level().isClientSide || !isGuard(v) || GunSpec.of(v.getMainHandItem()).isEmpty())
            return;
        ItemStack gun = takeHand(v);
        v.spawnAtLocation(gun);
        Feedback.LOGGER.debug("mca compat: guard {} dies, its gun drops with {} rounds", v.getName().getString(), GunAmmo.count(gun));
        McaCompat.applied("a dying guard's gun drops");
    }

    // --- fetching ----------------------------------------------------------------------------------------------------------------

    /** Fireable guns in {@code box}. */
    static int guns(Container box) {
        int n = 0;
        for (int i = 0; i < box.getContainerSize(); i++)
            if (GunSpec.of(box.getItem(i)).isPresent() && GunUse.usable(box.getItem(i)))
                n++;
        return n;
    }

    /** Move the fireable gun with the most rounds in it from {@code box} into the guard's inventory and hand; true if one moved. */
    static boolean takeGun(Container box, LivingEntity v) {
        int best = -1, bestRounds = -1;
        for (int i = 0; i < box.getContainerSize(); i++) {
            ItemStack s = box.getItem(i);
            if (GunSpec.of(s).isPresent() && GunUse.usable(s) && GunAmmo.count(s) > bestRounds) {
                best = i;
                bestRounds = GunAmmo.count(s);
            }
        }
        if (best < 0)
            return false;
        ItemStack gun = box.getItem(best);
        if (!inventory(v).addItem(gun.copy()).isEmpty())
            return false;
        box.setItem(best, ItemStack.EMPTY);
        box.setChanged();
        equipBest(v);
        return true;
    }

    /** A container with rounds the guard's gun takes, or a gun, and where it is. */
    record Source(BlockPos pos, Container box) {
    }

    /**
     * The nearest container that {@code wanted} counts something in (rounds for a gun, or guns) that the guard may take from: an
     * ammunition crate in its home village first, an armory's container second. Never another container. Null if there is none.
     */
    static Source find(ServerLevel level, LivingEntity v, java.util.function.ToIntFunction<Container> wanted) {
        var village = village(v);
        if (village.isEmpty())
            return null;
        Object vil = village.get();
        Source best = null;
        double bestD = FETCH_RANGE * FETCH_RANGE;
        try {
            for (BlockPos p : AmmoCrateBlockEntity.in(level)) {
                double d = v.distanceToSqr(p.getCenter());
                if (d < bestD && level.hasChunkAt(p) && level.getBlockEntity(p) instanceof AmmoCrateBlockEntity crate
                        && (boolean) withinBorder.invoke(vil, p, CRATE_MARGIN) && wanted.applyAsInt(crate) > 0) {
                    best = new Source(p, crate);
                    bestD = d;
                }
            }
            if (best != null)
                return best;
            @SuppressWarnings("unchecked")
            Stream<Object> armories = (Stream<Object>) ofType.invoke(vil, "armory");
            for (Object b : (Iterable<Object>) armories::iterator) {
                BlockPos a = (BlockPos) pos0.invoke(b), z = (BlockPos) pos1.invoke(b);
                long volume = (long) (z.getX() - a.getX() + 1) * (z.getY() - a.getY() + 1) * (z.getZ() - a.getZ() + 1);
                if (volume <= 0 || volume > ARMORY_SCAN_MAX)
                    continue;
                for (BlockPos p : BlockPos.betweenClosed(a, z)) {
                    double d = v.distanceToSqr(p.getCenter());
                    if (d < bestD && level.hasChunkAt(p) && isStore(level.getBlockEntity(p)) && level.getBlockEntity(p) instanceof Container box
                            && wanted.applyAsInt(box) > 0 && (boolean) containsPos.invoke(b, p)) {
                        best = new Source(p.immutable(), box);
                        bestD = d;
                    }
                }
            }
        } catch (ReflectiveOperationException | ClassCastException e) {
            broken = true;
            Feedback.LOGGER.warn("mca compat: a guard could not look for rounds: {}", e.toString());
        }
        return best;
    }

    /** Chests, barrels and the other plain stores (not a hopper or a dispenser, which are machinery). */
    private static boolean isStore(Object be) {
        return be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity
                || be instanceof RandomizableContainerBlockEntity
                        && !(be instanceof net.minecraft.world.level.block.entity.HopperBlockEntity)
                        && !(be instanceof net.minecraft.world.level.block.entity.DispenserBlockEntity);
    }

    /** Move up to {@link #TAKE_MAX} rounds of {@code bore} from {@code box} into the guard's inventory; returns how many. */
    static int take(Container box, LivingEntity v, int bore) {
        SimpleContainer inv = inventory(v);
        int taken = 0;
        for (int i = 0; i < box.getContainerSize() && taken < TAKE_MAX; i++) {
            ItemStack s = box.getItem(i);
            if (!round(s, bore))
                continue;
            int n = Math.min(s.getCount(), TAKE_MAX - taken);
            ItemStack part = s.copyWithCount(n);
            ItemStack left = inv.addItem(part);
            int moved = n - left.getCount();
            s.shrink(moved);
            if (s.isEmpty())
                box.setItem(i, ItemStack.EMPTY);
            taken += moved;
            if (moved < n)
                break;
        }
        if (taken > 0)
            box.setChanged();
        return taken;
    }
}
