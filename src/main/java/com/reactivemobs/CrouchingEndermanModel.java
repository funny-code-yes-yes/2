package com.reactivemobs;

import net.minecraft.client.model.EndermanModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.monster.EnderMan;

/** Re-applies humanoid crouching offsets after EndermanModel resets its tall-limb pose. */
public class CrouchingEndermanModel extends EndermanModel<EnderMan> {
    public CrouchingEndermanModel(ModelPart root) {
        super(root);
    }

    @Override
    public void setupAnim(EnderMan enderman, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(enderman, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        if (!enderman.isCrouching()) return;

        body.xRot = 0.5F;
        body.y += 3.2F;
        rightArm.xRot += 0.4F;
        leftArm.xRot += 0.4F;
        head.y += 4.2F;
        rightLeg.y += 0.2F;
        leftLeg.y += 0.2F;
        rightLeg.z = 4.0F;
        leftLeg.z = 4.0F;
    }
}
