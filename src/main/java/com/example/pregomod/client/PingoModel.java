package com.example.pregomod.client;

import com.example.pregomod.PingoEntity;
import com.example.pregomod.PregoMod;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/**
 * Modelo do Pingo, convertido do modelPngoNPC.json (Blockbench/Bedrock) para o formato Java.
 * Corpo humanoide + 3 cubos rotacionados na cabeça (chifres/chamas).
 * Posições Java = Bedrock com o eixo Y invertido (y_java = 24 - y_bedrock).
 */
public class PingoModel extends HumanoidModel<PingoEntity> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(PregoMod.MOD_ID, "pingo"), "main");

    private static final float DEG = (float) (Math.PI / 180.0D);

    public PingoModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                PartPose.ZERO);
        // Cubos decorativos da cabeça (pivô x,y,z e rotação x,y,z do modelo original)
        horn(head, "chama_1", -2.75F, -6.5F, -4.5F, -7.5F, 20.0F, 15.0F);
        horn(head, "chama_2", -0.25F, -7.25F, -4.0F, 26.47045F, -17.68317F, 15.6237F);
        horn(head, "chama_3", -1.5F, -6.5F, -2.25F, 26.47045F, -17.68317F, 15.6237F);

        // A camada "hat" é exigida pelo HumanoidModel; fica vazia.
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);

        root.addOrReplaceChild("body",
                CubeListBuilder.create()
                        .texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F)
                        .texOffs(16, 32).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.25F)),
                PartPose.ZERO);

        // Atenção: nesta skin os braços têm UVs trocados em relação à skin padrão (como no seu modelo).
        root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(32, 48).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(40, 16).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(5.0F, 2.0F, 0.0F));

        root.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(16, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(1.9F, 12.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    private static void horn(PartDefinition head, String name,
                             float pivotX, float pivotY, float pivotZ,
                             float rotX, float rotY, float rotZ) {
        head.addOrReplaceChild(name,
                CubeListBuilder.create().texOffs(48, 0).addBox(-3.0F, -2.0F, -1.0F, 4.0F, 4.0F, 4.0F),
                PartPose.offsetAndRotation(pivotX, pivotY, pivotZ, rotX * DEG, rotY * DEG, rotZ * DEG));
    }
}
