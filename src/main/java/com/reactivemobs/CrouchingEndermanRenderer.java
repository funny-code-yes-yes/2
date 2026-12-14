package com.reactivemobs;

import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EndermanRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class CrouchingEndermanRenderer extends EndermanRenderer {
    public CrouchingEndermanRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new CrouchingEndermanModel(context.bakeLayer(ModelLayers.ENDERMAN));
    }
}
