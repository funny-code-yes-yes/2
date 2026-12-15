package com.reactivemobs;

import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Items;

/**
 * Zombie model that raises its offhand shield with the same arm pose a player uses
 * (HumanoidModel.ArmPose.BLOCK). Vanilla's zombie arm animation runs after the pose and
 * overwrites it, so the pose is re-applied once the zombie animation has finished.
 */
public class ShieldZombieModel<T extends Zombie> extends ZombieModel<T> {
    public ShieldZombieModel(ModelPart root) {
        super(root);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        if (entity.getPose() == net.minecraft.world.entity.Pose.SWIMMING) {
            setupCrawlAnimation(ageInTicks);
            return;
        }
        if (!entity.isUsingItem() || entity.getUsedItemHand() != InteractionHand.OFF_HAND
                || !entity.getItemBySlot(EquipmentSlot.OFFHAND).is(Items.SHIELD)) return;

        boolean offhandIsLeft = entity.getMainArm() == HumanoidArm.RIGHT;
        ModelPart arm = offhandIsLeft ? this.leftArm : this.rightArm;
        float walkSwing = Mth.cos(limbSwing * 0.6662F + (offhandIsLeft ? 0.0F : (float) Math.PI))
                * 2.0F * limbSwingAmount * 0.5F;
        arm.xRot = walkSwing * 0.5F - 0.9424779F;
        arm.yRot = offhandIsLeft ? (float) (Math.PI / 6) : (float) (-Math.PI / 6);
        arm.zRot = 0.0F;
    }

    private void setupCrawlAnimation(float ageInTicks) {
        float phase = ageInTicks % 26.0F;
        float pi = (float) Math.PI;
        head.xRot = -pi / 4.0F;
        hat.copyFrom(head);
        body.yRot = 0.0F;

        if (phase < 14.0F) {
            float stroke = quadraticArmUpdate(phase) / quadraticArmUpdate(14.0F);
            leftArm.xRot = 0.0F;
            rightArm.xRot = 0.0F;
            leftArm.yRot = pi;
            rightArm.yRot = pi;
            leftArm.zRot = pi + 1.8707964F * stroke;
            rightArm.zRot = pi - 1.8707964F * stroke;
        } else if (phase < 22.0F) {
            float stroke = (phase - 14.0F) / 8.0F;
            leftArm.xRot = pi / 2.0F * stroke;
            rightArm.xRot = pi / 2.0F * stroke;
            leftArm.yRot = pi;
            rightArm.yRot = pi;
            leftArm.zRot = 5.012389F - 1.8707964F * stroke;
            rightArm.zRot = 1.2707963F + 1.8707964F * stroke;
        } else {
            float stroke = (phase - 22.0F) / 4.0F;
            leftArm.xRot = pi / 2.0F * (1.0F - stroke);
            rightArm.xRot = pi / 2.0F * (1.0F - stroke);
            leftArm.yRot = pi;
            rightArm.yRot = pi;
            leftArm.zRot = pi;
            rightArm.zRot = pi;
        }

        leftLeg.xRot = 0.3F * Mth.cos(ageInTicks / 3.0F + pi);
        rightLeg.xRot = 0.3F * Mth.cos(ageInTicks / 3.0F);
    }

    private static float quadraticArmUpdate(float value) {
        return value * value - 65.0F * value;
    }
}
