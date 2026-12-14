package com.reactivemobs;

import net.minecraft.client.model.SkeletonModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.monster.WitherSkeleton;

public class CrouchingWitherSkeletonModel extends SkeletonModel<WitherSkeleton> {
    public CrouchingWitherSkeletonModel(ModelPart root) {
        super(root);
    }

    @Override
    public void setupAnim(WitherSkeleton skeleton, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(skeleton, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        if (!skeleton.isCrouching()) return;
        body.xRot = 0.5F;
        body.y += 2.5F;
        rightArm.xRot += 0.35F;
        leftArm.xRot += 0.35F;
        head.y += 2.5F;
        rightLeg.xRot -= 0.35F;
        leftLeg.xRot -= 0.35F;
        rightLeg.z = 2.0F;
        leftLeg.z = 2.0F;
    }
}
