// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.goety.api;

import io.github.soundgoodizerfan.feedback.Feedback;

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

    private final ModelPart root, head, rightArm, leftArm, rightLeg, leftLeg, frontFlap, backFlap;

    SuperMutantModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
        this.frontFlap = root.getChild("front_flap");
        this.backFlap = root.getChild("back_flap");
    }

    static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition chest = root.addOrReplaceChild("chest", box(0, 0).addBox(-12, -15, -7, 24, 15, 12),
                PartPose.offsetAndRotation(0, 0, 0, 0.28f, 0, 0));
        chest.addOrReplaceChild("grille", box(100, 89).addBox(-4, -11, -9, 8, 9, 2), PartPose.ZERO);
        root.addOrReplaceChild("neck", box(0, 89).addBox(-6, -4, -4.5f, 12, 7, 9), PartPose.offsetAndRotation(0, -13, -5, 0.45f, 0, 0));
        PartDefinition head = root.addOrReplaceChild("head", box(42, 89).addBox(-4, -7, -5, 8, 8, 8), PartPose.offset(0, -14, -10));
        head.addOrReplaceChild("right_ear", box(66, 105).addBox(-5, -4, -2, 1, 3, 2), PartPose.ZERO);
        head.addOrReplaceChild("left_ear", box(66, 105).mirror().addBox(4, -4, -2, 1, 3, 2), PartPose.ZERO);
        root.addOrReplaceChild("waist", box(68, 27).addBox(-9, -9, -5.5f, 18, 10, 11), PartPose.offset(0, 7, 0));
        PartDefinition belt = root.addOrReplaceChild("belt", box(46, 72).addBox(-10, -2, -6.5f, 20, 3, 13), PartPose.offset(0, 7, 0));
        belt.addOrReplaceChild("plate", box(46, 105).addBox(-4, -4, -8.5f, 8, 7, 2), PartPose.ZERO);
        belt.addOrReplaceChild("right_pouch", box(0, 105).addBox(-12, -1, -3.5f, 3, 6, 5), PartPose.ZERO);
        belt.addOrReplaceChild("left_pouch", box(0, 105).mirror().addBox(9, -1, -3.5f, 3, 6, 5), PartPose.ZERO);
        root.addOrReplaceChild("front_flap", box(74, 89).addBox(-6, 0, -0.5f, 12, 10, 1), PartPose.offset(0, 8, -6));
        root.addOrReplaceChild("back_flap", box(16, 105).addBox(-7, 0, 0, 14, 9, 1), PartPose.offset(0, 8, 5.5f));
        arm(root, "right_arm", -1);
        // The tyre rides the left shoulder only.
        arm(root, "left_arm", 1).addOrReplaceChild("tyre", box(0, 72).mirror().addBox(-4.5f, -6, -6, 11, 5, 12), PartPose.ZERO);
        leg(root, "right_leg", -1);
        leg(root, "left_leg", 1);
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static CubeListBuilder box(int u, int v) {
        return CubeListBuilder.create().texOffs(u, v);
    }

    private static PartDefinition arm(PartDefinition root, String name, int side) {
        PartDefinition upper = root.addOrReplaceChild(name, box(34, 27).mirror(side > 0).addBox(-4, -3, -4.5f, 8, 13, 9),
                PartPose.offsetAndRotation(15 * side, -11, -4, 0, 0, -ARM_OUT * side));
        PartDefinition fore = upper.addOrReplaceChild("forearm", box(0, 27).mirror(side > 0).addBox(-4, 0, -4.5f, 8, 16, 9),
                PartPose.offsetAndRotation(0, 10, 0, ELBOW, 0, 0));
        fore.addOrReplaceChild("bracer", box(48, 52).mirror(side > 0).addBox(-5, 4, -5.5f, 10, 7, 11), PartPose.ZERO);
        return upper;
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
    public void setupAnim(SuperMutant mutant, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        if (mutant.isDowned())
            return;
        head.yRot = headYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        float step = Mth.cos(limbSwing * 0.45f) * limbSwingAmount;
        rightLeg.xRot = step * 0.9f;
        leftLeg.xRot = -step * 0.9f;
        // The flaps are pushed out by whichever leg is on their side.
        frontFlap.xRot = Math.min(rightLeg.xRot, leftLeg.xRot);
        backFlap.xRot = Math.max(rightLeg.xRot, leftLeg.xRot);
        float breath = Mth.sin(age * 0.06f) * 0.03f;
        // A blow, and the slam: both fists up over the head and down.
        float raise = Mth.sin(Mth.sqrt(attackTime) * Mth.PI) * 2.4f;
        rightArm.xRot = -step * 0.6f - raise;
        leftArm.xRot = step * 0.6f - raise;
        rightArm.zRot += breath;
        leftArm.zRot -= breath;
    }
}
