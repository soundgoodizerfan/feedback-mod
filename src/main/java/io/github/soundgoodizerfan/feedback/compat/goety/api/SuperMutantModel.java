// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.goety.api;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.magic.MagicTuning;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Client only: the super mutant's shape. A heavy forward-leaning chest on a wide waist and thick legs, a small head set low in front of it
 * on a short neck, long arms, and scrap gear: a chest grille, a tyre on one shoulder, bracers, a plated belt, torn flaps and boots. The boxes
 * and their skin are made by {@code art/super_mutant_model.py}; change both together.
 */
final class SuperMutantModel extends HierarchicalModel<SuperMutant> {

    static final ModelLayerLocation LAYER = new ModelLayerLocation(Feedback.id("super_mutant"), "main");

    /** How far each arm hangs out from the chest, and each forearm forward of its upper arm. */
    private static final float ARM_OUT = 0.1f, ELBOW = -0.15f;

    /** Where the trunk, neck, head and arms turn from: the waist. */
    private static final float WAIST = 7;

    private final ModelPart root, upper, head, rightArm, leftArm, rightLeg, leftLeg, frontFlap, backFlap;
    private float partial;

    SuperMutantModel(ModelPart root) {
        this.root = root;
        this.upper = root.getChild("upper");
        this.head = upper.getChild("head");
        this.rightArm = upper.getChild("right_arm");
        this.leftArm = upper.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
        this.frontFlap = root.getChild("front_flap");
        this.backFlap = root.getChild("back_flap");
    }

    static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition upper = root.addOrReplaceChild("upper", CubeListBuilder.create(), PartPose.offset(0, WAIST, 0));
        PartDefinition chest = upper.addOrReplaceChild("chest", box(0, 0).addBox(-12, -15, -7, 24, 15, 12),
                PartPose.offsetAndRotation(0, -WAIST, 0, 0.28f, 0, 0));
        chest.addOrReplaceChild("grille", box(100, 89).addBox(-4, -11, -9, 8, 9, 2), PartPose.ZERO);
        upper.addOrReplaceChild("neck", box(0, 89).addBox(-6, -4, -4.5f, 12, 7, 9),
                PartPose.offsetAndRotation(0, -13 - WAIST, -5, 0.45f, 0, 0));
        PartDefinition head = upper.addOrReplaceChild("head", box(42, 89).addBox(-4, -7, -5, 8, 8, 8), PartPose.offset(0, -14 - WAIST, -10));
        head.addOrReplaceChild("right_ear", box(66, 105).addBox(-5, -4, -2, 1, 3, 2), PartPose.ZERO);
        head.addOrReplaceChild("left_ear", box(66, 105).mirror().addBox(4, -4, -2, 1, 3, 2), PartPose.ZERO);
        root.addOrReplaceChild("waist", box(68, 27).addBox(-9, -9, -5.5f, 18, 10, 11), PartPose.offset(0, 7, 0));
        PartDefinition belt = root.addOrReplaceChild("belt", box(46, 72).addBox(-10, -2, -6.5f, 20, 3, 13), PartPose.offset(0, 7, 0));
        belt.addOrReplaceChild("plate", box(46, 105).addBox(-4, -4, -8.5f, 8, 7, 2), PartPose.ZERO);
        belt.addOrReplaceChild("right_pouch", box(0, 105).addBox(-12, -1, -3.5f, 3, 6, 5), PartPose.ZERO);
        belt.addOrReplaceChild("left_pouch", box(0, 105).mirror().addBox(9, -1, -3.5f, 3, 6, 5), PartPose.ZERO);
        root.addOrReplaceChild("front_flap", box(74, 89).addBox(-6, 0, -0.5f, 12, 10, 1), PartPose.offset(0, 8, -6));
        root.addOrReplaceChild("back_flap", box(16, 105).addBox(-7, 0, 0, 14, 9, 1), PartPose.offset(0, 8, 5.5f));
        arm(upper, "right_arm", -1);
        // The tyre rides the left shoulder only.
        arm(upper, "left_arm", 1).addOrReplaceChild("tyre", box(0, 72).mirror().addBox(-4.5f, -6, -6, 11, 5, 12), PartPose.ZERO);
        leg(root, "right_leg", -1);
        leg(root, "left_leg", 1);
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static CubeListBuilder box(int u, int v) {
        return CubeListBuilder.create().texOffs(u, v);
    }

    private static PartDefinition arm(PartDefinition trunk, String name, int side) {
        PartDefinition arm = trunk.addOrReplaceChild(name, box(34, 27).mirror(side > 0).addBox(-4, -3, -4.5f, 8, 13, 9),
                PartPose.offsetAndRotation(15 * side, -11 - WAIST, -4, 0, 0, -ARM_OUT * side));
        PartDefinition fore = arm.addOrReplaceChild("forearm", box(0, 27).mirror(side > 0).addBox(-4, 0, -4.5f, 8, 16, 9),
                PartPose.offsetAndRotation(0, 10, 0, ELBOW, 0, 0));
        fore.addOrReplaceChild("bracer", box(48, 52).mirror(side > 0).addBox(-5, 4, -5.5f, 10, 7, 11), PartPose.ZERO);
        return arm;
    }

    private static void leg(PartDefinition root, String name, int side) {
        PartDefinition leg = root.addOrReplaceChild(name, box(72, 0).mirror(side > 0).addBox(-4.5f, 0, -5, 9, 17, 10),
                PartPose.offset(6.5f * side, 6, 0));
        leg.addOrReplaceChild("boot", box(0, 52).mirror(side > 0).addBox(-5.5f, 11, -7.5f, 11, 7, 13), PartPose.ZERO);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(SuperMutant mutant, float limbSwing, float limbSwingAmount, float partialTick) {
        partial = partialTick;
    }

    /** How far over onto its back it is, from how far gone down: it drops to its knees first, then topples. */
    static float topple(float fallen) {
        float t = Mth.clamp((fallen - 0.45f) / 0.55f, 0, 1);
        return t * t;
    }

    @Override
    public void setupAnim(SuperMutant mutant, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        rightLeg.yScale = leftLeg.yScale = 1;
        float fallen = mutant.fallen(partial);
        if (fallen > 0) {
            down(fallen, age);
            return;
        }
        head.yRot = headYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        float born = mutant.born(partial);
        if (born < SuperMutant.BIRTH_TICKS - SuperMutant.ROAR_TICKS) {
            curl(1 - born / (SuperMutant.BIRTH_TICKS - SuperMutant.ROAR_TICKS), age);
            return;
        }
        walk(mutant, limbSwing, limbSwingAmount, age);
        float roar = mutant.roaring(partial), slam = mutant.slamming(partial);
        if (roar < SuperMutant.ROAR_TICKS)
            roar(roar, age);
        else if (slam < SuperMutant.SLAM_TICKS)
            slam(slam);
        else {
            punch(mutant.punching(false, partial), rightArm, -1);
            punch(mutant.punching(true, partial), leftArm, 1);
        }
        // Struck, it flinches back from the blow and bares its neck.
        float flinch = Mth.clamp((mutant.hurtTime - partial) / 10f, 0, 1);
        upper.xRot -= 0.18f * flinch;
        upper.zRot += 0.08f * flinch;
        head.zRot += 0.25f * flinch;
        frontFlap.xRot = Math.min(rightLeg.xRot, leftLeg.xRot);
        backFlap.xRot = Math.max(rightLeg.xRot, leftLeg.xRot);
    }

    private void walk(SuperMutant mutant, float limbSwing, float amount, float age) {
        amount = Math.min(1, amount);
        float phase = limbSwing * 0.45f, step = Mth.cos(phase) * amount;
        rightLeg.xRot = step * 0.9f;
        leftLeg.xRot = -step * 0.9f;
        float breath = Mth.sin(age * 0.06f) * 0.03f;
        // Its weight rolls from foot to foot, and drops onto each.
        upper.zRot = Mth.sin(phase) * 0.1f * amount;
        upper.yRot = step * 0.12f;
        upper.y += (Math.abs(Mth.cos(phase)) * 2f - 1f) * amount;
        upper.xRot = breath * 0.7f;
        head.zRot = -upper.zRot * 0.6f;
        rightArm.xRot = -step * 0.6f;
        leftArm.xRot = step * 0.6f;
        rightArm.zRot += breath;
        leftArm.zRot -= breath;
        if (mutant.isAggressive()) {
            // It charges hunched, head up, arms trailing wide.
            upper.xRot += 0.28f;
            head.xRot -= 0.25f;
            rightArm.xRot += 0.15f;
            leftArm.xRot += 0.15f;
            rightArm.zRot += 0.15f;
            leftArm.zRot -= 0.15f;
        } else if (amount < 0.05f)
            fidget(age + mutant.getId() * 37);
    }

    /** Standing idle, now and then: a roll of the shoulders, a look about, or a fist worked in front of it. */
    private void fidget(float clock) {
        float t = clock % 160;
        if (t >= 36)
            return;
        float e = Mth.sin(t / 36f * Mth.PI);
        switch ((int) (clock / 160) % 3) {
            case 0 -> {
                rightArm.y += Mth.sin(t * 0.35f) * 2 * e;
                leftArm.y += Mth.cos(t * 0.35f) * 2 * e;
                upper.xRot -= 0.1f * e;
            }
            case 1 -> {
                head.yRot += Mth.sin(t / 36f * Mth.TWO_PI) * 0.8f;
                head.zRot += 0.2f * e;
            }
            default -> {
                rightArm.xRot -= (1.0f + Mth.sin(t * 0.8f) * 0.15f) * e;
                rightArm.zRot -= 0.45f * e;
                head.xRot += 0.3f * e;
            }
        }
    }

    /** A hook: the arm drawn back and out, whipped across the body, and let fall. {@code side} is -1 for the right arm, 1 for the left. */
    private void punch(float t, ModelPart arm, int side) {
        if (t >= SuperMutant.PUNCH_TICKS)
            return;
        float held = key(t, new float[]{0, 2, 5, 8, SuperMutant.PUNCH_TICKS}, new float[]{0, 1, 1, 1, 0});
        arm.xRot = Mth.lerp(held, arm.xRot, key(t, new float[]{0, 3, 5, 8, 14}, new float[]{0, 0.7f, -1.7f, -1.5f, 0}));
        // Out wide as it is drawn, in across the chest as it lands.
        arm.zRot += side * -held * key(t, new float[]{0, 3, 6, 14}, new float[]{0, 1.1f, -0.55f, 0});
        float twist = key(t, new float[]{0, 3, 6, 9, 14}, new float[]{0, -0.45f, 0.6f, 0.45f, 0});
        upper.yRot += side * twist;
        head.yRot -= side * twist * 0.7f;
        upper.xRot += 0.2f * held;
    }

    /** Fists up over the head, leaning back, then the whole weight down behind them. */
    private void slam(float t) {
        float[] at = {0, 6, 13, 16, 22, SuperMutant.SLAM_TICKS};
        float reach = key(t, at, new float[]{0, -2.2f, -3.0f, -0.65f, -0.65f, 0});
        float held = key(t, at, new float[]{0, 1, 1, 1, 1, 0});
        rightArm.xRot = Mth.lerp(held, rightArm.xRot, reach);
        leftArm.xRot = Mth.lerp(held, leftArm.xRot, reach);
        float in = key(t, at, new float[]{0, 0.05f, 0.15f, -0.25f, -0.25f, 0});
        rightArm.zRot += in;
        leftArm.zRot -= in;
        upper.xRot += key(t, at, new float[]{0, -0.2f, -0.42f, 0.8f, 0.7f, 0});
        head.xRot += key(t, at, new float[]{0, -0.2f, -0.3f, -0.5f, -0.45f, 0});
        crouch(key(t, at, new float[]{0, 0.15f, -0.15f, 1, 0.9f, 0}));
        // The ground rings back up its arms.
        if (t >= MagicTuning.SLAM_WINDUP && t < MagicTuning.SLAM_WINDUP + 4)
            upper.y += Mth.sin(t * 4f) * 0.8f;
    }

    /** Legs braced wide and bent under it. */
    private void crouch(float depth) {
        root.y += 4 * depth;
        rightLeg.zRot += 0.28f * depth;
        leftLeg.zRot -= 0.28f * depth;
        rightLeg.yScale = leftLeg.yScale = 1 - 0.18f * depth;
    }

    /** Chest out, head back and shaking, arms flung wide. */
    private void roar(float t, float age) {
        float e = key(t, new float[]{0, 5, 19, SuperMutant.ROAR_TICKS}, new float[]{0, 1, 1, 0});
        upper.xRot = Mth.lerp(e, upper.xRot, -0.35f);
        head.xRot = Mth.lerp(e, head.xRot, -0.65f);
        head.zRot += Mth.sin(age * 2.3f) * 0.16f * e;
        rightArm.xRot = Mth.lerp(e, rightArm.xRot, 0.35f);
        leftArm.xRot = Mth.lerp(e, leftArm.xRot, 0.35f);
        float wide = (1.15f + Mth.sin(age * 1.9f) * 0.07f) * e;
        rightArm.zRot += wide;
        leftArm.zRot -= wide;
        upper.zRot += Mth.sin(age * 2.9f) * 0.025f * e;
        crouch(0.5f * e);
    }

    /** Just grown: doubled over and wrapped in its own arms, unfolding. */
    private void curl(float left, float age) {
        float e = Mth.sin(Math.min(1, left * 1.4f) * Mth.HALF_PI);
        upper.xRot = 0.95f * e;
        head.xRot += 0.6f * e;
        rightArm.xRot = -1.1f * e;
        leftArm.xRot = -1.1f * e;
        rightArm.zRot -= 0.6f * e;
        leftArm.zRot += 0.6f * e;
        upper.zRot = Mth.sin(age * 1.7f) * 0.07f * e;
        crouch(e);
    }

    /** Going down, down, or getting up: onto its knees, then over onto its back, where it twitches. */
    private void down(float fallen, float age) {
        float flat = topple(fallen);
        float knees = Mth.clamp(fallen / 0.45f, 0, 1) * (1 - flat);
        root.y += 11 * knees;
        rightLeg.xRot = 1.35f * knees;
        leftLeg.xRot = 1.35f * knees;
        upper.xRot = 0.4f * knees;
        head.xRot = 0.6f * knees;
        // Getting up it plants its fists and pushes; flat, its arms lie flung out.
        float push = Mth.sin(Mth.clamp(fallen, 0, 1) * Mth.PI);
        rightArm.xRot = -0.8f * push;
        leftArm.xRot = -0.55f * push;
        rightArm.zRot += 1.0f * flat;
        leftArm.zRot -= 0.8f * flat;
        head.zRot = 0.45f * flat;
        rightLeg.zRot = 0.2f * flat;
        leftLeg.zRot = -0.14f * flat;
        if (fallen >= 1) {
            float t = age % 47;
            if (t < 6)
                rightArm.xRot -= Mth.sin(t * 1.6f) * 0.3f;
            float u = age % 71;
            if (u < 8)
                leftLeg.xRot -= Math.abs(Mth.sin(u * 1.2f)) * 0.22f;
            float v = age % 113;
            if (v < 10)
                head.yRot = Mth.sin(v * 0.9f) * 0.3f;
        }
    }

    /** The value at {@code t} along keys given as times and values, eased between neighbours. */
    private static float key(float t, float[] times, float[] values) {
        if (t <= times[0])
            return values[0];
        for (int i = 1; i < times.length; i++)
            if (t < times[i]) {
                float k = (t - times[i - 1]) / (times[i] - times[i - 1]);
                return Mth.lerp(k * k * (3 - 2 * k), values[i - 1], values[i]);
            }
        return values[values.length - 1];
    }
}
