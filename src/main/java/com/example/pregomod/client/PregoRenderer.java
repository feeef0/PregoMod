package com.example.pregomod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/** Desenha um prego de cada lado da cabeça (estilo Stein). */
public class PregoRenderer implements ICurioRenderer {

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(
            ItemStack stack, SlotContext slotContext, PoseStack poseStack,
            RenderLayerParent<T, M> parent, MultiBufferSource buffer, int light,
            float limbSwing, float limbSwingAmount, float partialTicks,
            float ageInTicks, float netHeadYaw, float headPitch) {

        if (!(parent.getModel() instanceof HumanoidModel<?> model)) return;
        LivingEntity entity = slotContext.entity();

        for (int side = -1; side <= 1; side += 2) {
            poseStack.pushPose();
            model.head.translateAndRotate(poseStack);       // acompanha a rotação da cabeça
            poseStack.translate(side * 0.27D, -0.25D, 0.0D); // lateral da cabeça (ajuste aqui)
            poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            poseStack.scale(0.6F, -0.6F, -0.6F);
            Minecraft.getInstance().getItemRenderer().renderStatic(
                    entity, stack, ItemDisplayContext.FIXED, false, poseStack, buffer,
                    entity.level(), light, OverlayTexture.NO_OVERLAY, entity.getId());
            poseStack.popPose();
        }
    }
}
