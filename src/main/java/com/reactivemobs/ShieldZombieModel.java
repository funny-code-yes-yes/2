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
}
