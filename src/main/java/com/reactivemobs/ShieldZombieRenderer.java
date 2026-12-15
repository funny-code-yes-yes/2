package com.reactivemobs;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.AbstractZombieRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Zombie;

/** Renders zombies and husks with {@link ShieldZombieModel} so a raised shield is posed like a player's. */
public class ShieldZombieRenderer extends AbstractZombieRenderer<Zombie, ShieldZombieModel<Zombie>> {
    private final ResourceLocation texture;
    private final float modelScale;

    public ShieldZombieRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer,
                                ModelLayerLocation innerArmor, ModelLayerLocation outerArmor,
                                ResourceLocation texture, float modelScale) {
        super(context,
                new ShieldZombieModel<>(context.bakeLayer(layer)),
                new ShieldZombieModel<>(context.bakeLayer(innerArmor)),
                new ShieldZombieModel<>(context.bakeLayer(outerArmor)));
        this.texture = texture;
        this.modelScale = modelScale;
    }

    @Override
    protected void scale(Zombie zombie, PoseStack poseStack, float partialTick) {
        poseStack.scale(modelScale, modelScale, modelScale);
        super.scale(zombie, poseStack, partialTick);
    }

    @Override
    protected void setupRotations(Zombie zombie, PoseStack poseStack, float ageInTicks,
                                  float rotationYaw, float partialTick, float scale) {
        super.setupRotations(zombie, poseStack, ageInTicks, rotationYaw, partialTick, scale);
        if (zombie.getPose() != Pose.SWIMMING) return;

        poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
        poseStack.translate(0.0F, -1.0F, 0.3F);
    }

    @Override
    public ResourceLocation getTextureLocation(Zombie zombie) {
        return texture;
    }
}
