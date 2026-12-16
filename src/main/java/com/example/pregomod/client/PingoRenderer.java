package com.example.pregomod.client;

import com.example.pregomod.PingoEntity;
import com.example.pregomod.PregoMod;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

public class PingoRenderer extends HumanoidMobRenderer<PingoEntity, PingoModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(PregoMod.MOD_ID, "textures/entity/pingo.png");

    public PingoRenderer(EntityRendererProvider.Context context) {
        super(context, new PingoModel(context.bakeLayer(PingoModel.LAYER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(PingoEntity entity) {
        return TEXTURE;
    }
}
