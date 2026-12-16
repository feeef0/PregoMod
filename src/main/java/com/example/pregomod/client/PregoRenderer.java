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

/**
 * Desenha o Prego na cabeça usando o modelo 3D (item/prego_worn.json).
 * Faz o mesmo posicionamento que o jogo usa para itens na cabeça (como a abóbora/cabeças);
 * o ajuste fino fica no "display.head" do modelo.
 */
public class PregoRenderer implements ICurioRenderer {

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(
            ItemStack stack, SlotContext slotContext, PoseStack poseStack,
            RenderLayerParent<T, M> parent, MultiBufferSource buffer, int light,
            float limbSwing, float limbSwingAmount, float partialTicks,
            float ageInTicks, float netHeadYaw, float headPitch) {

        if (!(parent.getModel() instanceof HumanoidModel<?> model)) return;
        LivingEntity entity = slotContext.entity();

        poseStack.pushPose();
        model.head.translateAndRotate(poseStack);          // acompanha a rotação da cabeça
        poseStack.translate(0.0F, -0.25F, 0.0F);           // mesma transformação do CustomHeadLayer
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        poseStack.scale(0.625F, -0.625F, -0.625F);
        Minecraft.getInstance().getItemRenderer().renderStatic(
                entity, stack, ItemDisplayContext.HEAD, false, poseStack, buffer,
                entity.level(), light, OverlayTexture.NO_OVERLAY, entity.getId());
        poseStack.popPose();
    }
}
