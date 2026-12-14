package com.reactivemobs;

import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.WitherSkeletonRenderer;

public class CrouchingWitherSkeletonRenderer extends WitherSkeletonRenderer {
    public CrouchingWitherSkeletonRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new CrouchingWitherSkeletonModel(context.bakeLayer(ModelLayers.WITHER_SKELETON));
    }
}
