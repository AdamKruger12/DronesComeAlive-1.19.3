package net.adam.dronescomealivemod.client.model;


import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.adam.dronescomealivemod.DronesComeAliveMod;
import net.adam.dronescomealivemod.entity.CreateDroneEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;

public class CreateDroneEntityModel<T extends CreateDroneEntity> extends EntityModel<T> {
    // This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(DronesComeAliveMod.MOD_ID, "creative_drone_entity"), "main");
    private final ModelPart body;
    private final ModelPart bodyupper;
    private final ModelPart bodylower;
    private final ModelPart leftWing;
    private final ModelPart leftEngine;
    private final ModelPart leftcasing;
    private final ModelPart leftinnerengin;
    private final ModelPart leftmotor;
    private final ModelPart fansleft;
    private final ModelPart rightWing;
    private final ModelPart rightEngine;
    private final ModelPart rightcasing;
    private final ModelPart rightinnerengin;
    private final ModelPart rightmotor;
    private final ModelPart fansright;

    public CreateDroneEntityModel(ModelPart root) {
        this.body = root.getChild("body");
        this.bodyupper = body.getChild("bodyupper");
        this.bodylower = body.getChild("bodylower");
        this.leftWing = body.getChild("leftWing");
        this.leftEngine = leftWing.getChild("leftEngine");
        this.leftcasing = leftEngine.getChild("leftcasing");
        this.leftinnerengin = leftEngine.getChild("leftinnerengin");
        this.leftmotor = leftinnerengin.getChild("leftmotor");
        this.fansleft = leftinnerengin.getChild("fansleft");
        this.rightWing = body.getChild("rightWing");
        this.rightEngine = rightWing.getChild("rightEngine");
        this.rightcasing = rightEngine.getChild("rightcasing");
        this.rightinnerengin = rightEngine.getChild("rightinnerengin");
        this.rightmotor = rightinnerengin.getChild("rightmotor");
        this.fansright = rightinnerengin.getChild("fansright");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 21.0F, 0.0F));

        PartDefinition bodyupper = body.addOrReplaceChild("bodyupper", CubeListBuilder.create().texOffs(150, 122).addBox(-4.01F, -6.7944F, -0.3796F, 8.0F, 2.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(137, 161).addBox(-4.01F, -6.7944F, 5.6204F, 8.0F, 2.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(79, 134).addBox(-2.0F, -8.0F, -1.0F, 4.0F, 2.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

        PartDefinition cube_r1 = bodyupper.addOrReplaceChild("cube_r1", CubeListBuilder.create().texOffs(0, 12).addBox(-2.0F, -2.0F, -1.0F, 4.0F, 2.0F, 2.0F, new CubeDeformation(0.01F)), PartPose.offsetAndRotation(-0.01F, -5.7793F, -1.3588F, 0.3054F, 0.0F, 0.0F));

        PartDefinition cube_r2 = bodyupper.addOrReplaceChild("cube_r2", CubeListBuilder.create().texOffs(52, 169).addBox(-4.0F, -2.0F, -5.0F, 8.0F, 2.0F, 4.0F, new CubeDeformation(-0.01F)), PartPose.offsetAndRotation(-0.09F, -4.8617F, 0.861F, 0.0873F, 0.0F, 0.0F));

        PartDefinition cube_r3 = bodyupper.addOrReplaceChild("cube_r3", CubeListBuilder.create().texOffs(0, 171).addBox(-4.0F, -2.0F, -5.0F, 8.0F, 2.0F, 4.0F, new CubeDeformation(-0.1F)), PartPose.offsetAndRotation(0.0F, -5.0F, -2.6F, 0.3491F, 0.0F, 0.0F));

        PartDefinition bodylower = body.addOrReplaceChild("bodylower", CubeListBuilder.create().texOffs(149, 105).addBox(-4.01F, 4.7944F, -0.3796F, 8.0F, 2.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(111, 161).addBox(-4.01F, 4.7944F, 5.6204F, 8.0F, 2.0F, 5.0F, new CubeDeformation(0.0F))
                .texOffs(141, 38).addBox(-1.0F, 6.0F, -1.0F, 2.0F, 2.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -8.0F, 0.0F));

        PartDefinition cube_r4 = bodylower.addOrReplaceChild("cube_r4", CubeListBuilder.create().texOffs(10, 18).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.001F)), PartPose.offsetAndRotation(-0.01F, 5.7793F, -1.3588F, -0.3054F, 0.0F, 0.0F));

        PartDefinition cube_r5 = bodylower.addOrReplaceChild("cube_r5", CubeListBuilder.create().texOffs(67, 135).addBox(-4.0F, 0.0F, -5.0F, 8.0F, 2.0F, 4.0F, new CubeDeformation(-0.01F)), PartPose.offsetAndRotation(0.0F, 4.9F, 0.8F, -0.0873F, 0.0F, 0.0F));

        PartDefinition cube_r6 = bodylower.addOrReplaceChild("cube_r6", CubeListBuilder.create().texOffs(169, 30).addBox(-4.0F, 0.0F, -5.0F, 8.0F, 2.0F, 4.0F, new CubeDeformation(-0.1F)), PartPose.offsetAndRotation(0.09F, 5.0383F, -2.661F, -0.3491F, 0.0F, 0.0F));

        PartDefinition leftWing = body.addOrReplaceChild("leftWing", CubeListBuilder.create().texOffs(141, 53).addBox(2.0F, -8.0F, 4.0F, 10.0F, 2.0F, 6.0F, new CubeDeformation(-0.01F))
                .texOffs(20, 24).addBox(11.99F, -7.99F, 6.01F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(72, 148).addBox(3.99F, -9.7944F, 0.6204F, 5.0F, 2.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(142, 146).addBox(3.99F, -6.2056F, 0.6204F, 5.0F, 2.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(83, 161).addBox(1.0F, -11.0F, 3.0F, 10.0F, 2.0F, 4.0F, new CubeDeformation(0.001F))
                .texOffs(160, 145).addBox(1.0F, -5.0F, 3.0F, 10.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 3.0F, 0.0F));

        PartDefinition cube_r7 = leftWing.addOrReplaceChild("cube_r7", CubeListBuilder.create().texOffs(0, 24).addBox(-2.0F, -2.0F, -2.0F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.01F)), PartPose.offsetAndRotation(11.4F, -6.0F, 1.6F, 0.0F, 0.7069F, 0.0F));

        PartDefinition cube_r8 = leftWing.addOrReplaceChild("cube_r8", CubeListBuilder.create().texOffs(0, 6).addBox(-3.0F, -2.0F, -3.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(0.003F)), PartPose.offsetAndRotation(13.59F, -5.99F, 5.51F, 0.0F, 0.3927F, 0.0F));

        PartDefinition cube_r9 = leftWing.addOrReplaceChild("cube_r9", CubeListBuilder.create().texOffs(168, 151).addBox(-9.0F, -2.0F, -2.0F, 10.0F, 2.0F, 3.0F, new CubeDeformation(0.02F)), PartPose.offsetAndRotation(9.9F, -6.0F, -0.3F, 0.0F, 0.5672F, 0.0F));

        PartDefinition cube_r10 = leftWing.addOrReplaceChild("cube_r10", CubeListBuilder.create().texOffs(132, 95).addBox(-9.0F, -2.0F, -7.0F, 10.0F, 2.0F, 8.0F, new CubeDeformation(-0.03F)), PartPose.offsetAndRotation(8.4F, -6.0F, -2.4F, 0.0F, 0.7854F, 0.0F));

        PartDefinition cube_r11 = leftWing.addOrReplaceChild("cube_r11", CubeListBuilder.create().texOffs(0, 160).addBox(-9.0F, -2.0F, -3.0F, 10.0F, 2.0F, 4.0F, new CubeDeformation(0.01F)), PartPose.offsetAndRotation(10.8F, -6.0F, 3.2F, 0.0F, 0.1745F, 0.0F));

        PartDefinition leftEngine = leftWing.addOrReplaceChild("leftEngine", CubeListBuilder.create().texOffs(18, 120).addBox(10.1F, -2.4F, -3.0F, 2.0F, 2.0F, 14.0F, new CubeDeformation(0.0F))
                .texOffs(120, 0).addBox(10.0F, -9.6F, -3.0F, 2.0F, 2.0F, 14.0F, new CubeDeformation(0.0F))
                .texOffs(0, 118).addBox(13.75F, -6.0F, -3.0F, 2.0F, 2.0F, 14.0F, new CubeDeformation(0.0F)), PartPose.offset(0.6F, -2.0F, 0.0F));

        PartDefinition cube_r12 = leftEngine.addOrReplaceChild("cube_r12", CubeListBuilder.create().texOffs(32, 0).addBox(-1.0F, -0.4122F, -0.0111F, 2.0F, 1.0F, 2.0F, new CubeDeformation(-0.001F)), PartPose.offsetAndRotation(14.9183F, -5.001F, -4.8518F, 0.2182F, 0.0F, 1.5708F));

        PartDefinition cube_r13 = leftEngine.addOrReplaceChild("cube_r13", CubeListBuilder.create().texOffs(28, 30).addBox(-1.0F, -0.3827F, -1.9239F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(14.9183F, -5.001F, -4.8518F, 0.3927F, 0.0F, 1.5708F));

        PartDefinition cube_r14 = leftEngine.addOrReplaceChild("cube_r14", CubeListBuilder.create().texOffs(32, 6).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(11.1F, -8.7336F, -5.8763F, 0.3927F, 0.0F, 0.0F));

        PartDefinition cube_r15 = leftEngine.addOrReplaceChild("cube_r15", CubeListBuilder.create().texOffs(32, 3).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(-0.001F)), PartPose.offsetAndRotation(11.1F, -9.35F, -4.0F, 0.2182F, 0.0F, 0.0F));

        PartDefinition cube_r16 = leftEngine.addOrReplaceChild("cube_r16", CubeListBuilder.create().texOffs(32, 9).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(11.1F, -1.2664F, -5.8763F, -0.3927F, 0.0F, 0.0F));

        PartDefinition cube_r17 = leftEngine.addOrReplaceChild("cube_r17", CubeListBuilder.create().texOffs(32, 12).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(-0.001F)), PartPose.offsetAndRotation(11.1F, -0.65F, -4.0F, -0.2182F, 0.0F, 0.0F));

        PartDefinition leftcasing = leftEngine.addOrReplaceChild("leftcasing", CubeListBuilder.create().texOffs(157, 38).addBox(-5.0F, -0.7956F, -4.0F, 12.0F, 1.5913F, 3.0F, new CubeDeformation(-0.003F))
                .texOffs(156, 20).addBox(-5.0F, -0.7956F, 1.0F, 12.0F, 1.5913F, 3.0F, new CubeDeformation(-0.008F))
                .texOffs(168, 100).addBox(-5.0F, 1.0F, -0.7956F, 12.0F, 3.0F, 1.5913F, new CubeDeformation(0.0013F))
                .texOffs(28, 167).addBox(-5.0F, -4.0F, -0.7956F, 12.0F, 3.0F, 1.5913F, new CubeDeformation(0.0017F)), PartPose.offsetAndRotation(11.0F, -5.0F, 3.0F, 0.0F, -1.5708F, 0.0F));

        PartDefinition hexadecagon_r1 = leftcasing.addOrReplaceChild("hexadecagon_r1", CubeListBuilder.create().texOffs(167, 15).addBox(-5.0F, -4.0F, -0.7956F, 12.0F, 3.0F, 1.5913F, new CubeDeformation(0.0019F))
                .texOffs(80, 167).addBox(-5.0F, 1.0F, -0.7956F, 12.0F, 3.0F, 1.5913F, new CubeDeformation(0.0014F))
                .texOffs(30, 155).addBox(-5.0F, -0.7956F, 1.0F, 12.0F, 1.5913F, 3.0F, new CubeDeformation(-0.009F))
                .texOffs(155, 156).addBox(-5.0F, -0.7956F, -4.0F, 12.0F, 1.5913F, 3.0F, new CubeDeformation(-0.004F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.3927F, 0.0F, 0.0F));

        PartDefinition hexadecagon_r2 = leftcasing.addOrReplaceChild("hexadecagon_r2", CubeListBuilder.create().texOffs(167, 50).addBox(-5.0F, -4.0F, -0.7956F, 12.0F, 3.0F, 1.5913F, new CubeDeformation(0.0016F))
                .texOffs(108, 168).addBox(-5.0F, 1.0F, -0.7956F, 12.0F, 3.0F, 1.5913F, new CubeDeformation(0.0012F))
                .texOffs(156, 25).addBox(-5.0F, -0.7956F, 1.0F, 12.0F, 1.5913F, 3.0F, new CubeDeformation(-0.007F))
                .texOffs(157, 43).addBox(-5.0F, -0.7956F, -4.0F, 12.0F, 1.5913F, 3.0F, new CubeDeformation(-0.002F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.3927F, 0.0F, 0.0F));

        PartDefinition hexadecagon_r3 = leftcasing.addOrReplaceChild("hexadecagon_r3", CubeListBuilder.create().texOffs(0, 155).addBox(-5.0F, -0.7956F, 1.0F, 12.0F, 1.5913F, 3.0F, new CubeDeformation(-0.0011F))
                .texOffs(125, 156).addBox(-5.0F, -0.7956F, -4.0F, 12.0F, 1.5913F, 3.0F, new CubeDeformation(-0.005F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.7854F, 0.0F, 0.0F));

        PartDefinition hexadecagon_r4 = leftcasing.addOrReplaceChild("hexadecagon_r4", CubeListBuilder.create().texOffs(95, 156).addBox(-5.0F, -0.7956F, 1.0F, 12.0F, 1.5913F, 3.0F, new CubeDeformation(-0.006F))
                .texOffs(57, 158).addBox(-5.0F, -0.7956F, -4.0F, 12.0F, 1.5913F, 3.0F, new CubeDeformation(-0.001F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.7854F, 0.0F, 0.0F));

        PartDefinition leftinnerengin = leftEngine.addOrReplaceChild("leftinnerengin", CubeListBuilder.create().texOffs(100, 20).addBox(-0.4973F, 1.5F, -8.0F, 0.9946F, 1.0F, 18.0F, new CubeDeformation(-0.0003F))
                .texOffs(20, 95).addBox(-0.4973F, -2.5F, -8.0F, 0.9946F, 1.0F, 18.0F, new CubeDeformation(-0.0009F))
                .texOffs(40, 58).addBox(1.5F, -0.4973F, -8.0F, 1.0F, 0.9946F, 18.0F, new CubeDeformation(0.0021F))
                .texOffs(50, 1).addBox(-2.5F, -0.4973F, -8.0F, 1.0F, 0.9946F, 18.0F, new CubeDeformation(0.0012F)), PartPose.offset(11.0F, -5.0F, 3.0F));

        PartDefinition hexadecagon_r5 = leftinnerengin.addOrReplaceChild("hexadecagon_r5", CubeListBuilder.create().texOffs(40, 39).addBox(-2.5F, -0.4973F, -8.0F, 1.0F, 0.9946F, 18.0F, new CubeDeformation(0.0002F))
                .texOffs(20, 57).addBox(1.5F, -0.4973F, -8.0F, 1.0F, 0.9946F, 18.0F, new CubeDeformation(0.0001F))
                .texOffs(0, 94).addBox(-0.4973F, -2.5F, -8.0F, 0.9946F, 1.0F, 18.0F, new CubeDeformation(0.0001F))
                .texOffs(100, 1).addBox(-0.4973F, 1.5F, -8.0F, 0.9946F, 1.0F, 18.0F, new CubeDeformation(-0.0005F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.3927F));

        PartDefinition hexadecagon_r6 = leftinnerengin.addOrReplaceChild("hexadecagon_r6", CubeListBuilder.create().texOffs(0, 56).addBox(-2.5F, -0.4973F, -8.0F, 1.0F, 0.9946F, 18.0F, new CubeDeformation(0.0002F))
                .texOffs(60, 21).addBox(1.5F, -0.4973F, -8.0F, 1.0F, 0.9946F, 18.0F, new CubeDeformation(-0.0001F))
                .texOffs(80, 95).addBox(-0.4973F, -2.5F, -8.0F, 0.9946F, 1.0F, 18.0F, new CubeDeformation(-0.0008F))
                .texOffs(100, 39).addBox(-0.4973F, 1.5F, -8.0F, 0.9946F, 1.0F, 18.0F, new CubeDeformation(-0.0022F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.3927F));

        PartDefinition hexadecagon_r7 = leftinnerengin.addOrReplaceChild("hexadecagon_r7", CubeListBuilder.create().texOffs(80, 76).addBox(-0.4973F, -2.5F, -8.0F, 0.9946F, 1.0F, 18.0F, new CubeDeformation(0.0045F))
                .texOffs(60, 97).addBox(-0.4973F, 1.5F, -8.0F, 0.9946F, 1.0F, 18.0F, new CubeDeformation(-0.0006F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));

        PartDefinition hexadecagon_r8 = leftinnerengin.addOrReplaceChild("hexadecagon_r8", CubeListBuilder.create().texOffs(40, 96).addBox(-0.4973F, -2.5F, -8.0F, 0.9946F, 1.0F, 18.0F, new CubeDeformation(-0.0017F))
                .texOffs(100, 58).addBox(-0.4973F, 1.5F, -8.0F, 0.9946F, 1.0F, 18.0F, new CubeDeformation(-0.0001F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.7854F));

        PartDefinition leftmotor = leftinnerengin.addOrReplaceChild("leftmotor", CubeListBuilder.create().texOffs(52, 138).addBox(-6.3978F, -8.0F, -2.0F, 0.7956F, 4.0F, 13.0F, new CubeDeformation(0.003F))
                .texOffs(57, 121).addBox(-8.0F, -6.3978F, -2.0F, 4.0F, 0.7956F, 13.0F, new CubeDeformation(0.006F)), PartPose.offset(6.0F, 6.0F, -3.0F));

        PartDefinition hexadecagon_r9 = leftmotor.addOrReplaceChild("hexadecagon_r9", CubeListBuilder.create().texOffs(120, 58).addBox(-2.0F, -0.3978F, -8.0F, 4.0F, 0.7956F, 13.0F, new CubeDeformation(0.007F))
                .texOffs(15, 138).addBox(-0.3978F, -2.0F, -8.0F, 0.7956F, 4.0F, 13.0F, new CubeDeformation(0.0034F)), PartPose.offsetAndRotation(-6.0F, -6.0F, 6.0F, 0.0F, 0.0F, 0.3927F));

        PartDefinition hexadecagon_r10 = leftmotor.addOrReplaceChild("hexadecagon_r10", CubeListBuilder.create().texOffs(101, 127).addBox(-2.0F, -0.3978F, -8.0F, 4.0F, 0.7956F, 13.0F, new CubeDeformation(0.005F))
                .texOffs(139, 3).addBox(-0.3978F, -2.0F, -8.0F, 0.7956F, 4.0F, 13.0F, new CubeDeformation(0.002F)), PartPose.offsetAndRotation(-6.0F, -6.0F, 6.0F, 0.0F, 0.0F, -0.3927F));

        PartDefinition hexadecagon_r11 = leftmotor.addOrReplaceChild("hexadecagon_r11", CubeListBuilder.create().texOffs(122, 137).addBox(-0.3978F, -2.0F, -8.0F, 0.7956F, 4.0F, 13.0F, new CubeDeformation(0.004F)), PartPose.offsetAndRotation(-6.0F, -6.0F, 6.0F, 0.0F, 0.0F, 0.7854F));

        PartDefinition hexadecagon_r12 = leftmotor.addOrReplaceChild("hexadecagon_r12", CubeListBuilder.create().texOffs(141, 21).addBox(-0.3978F, -2.0F, -8.0F, 0.7956F, 4.0F, 13.0F, new CubeDeformation(0.001F)), PartPose.offsetAndRotation(-6.0F, -6.0F, 6.0F, 0.0F, 0.0F, -0.7854F));

        PartDefinition fansleft = leftinnerengin.addOrReplaceChild("fansleft", CubeListBuilder.create().texOffs(100, 91).addBox(0.0F, -2.0F, -7.0F, 0.0F, 4.0F, 16.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

        PartDefinition cube_r18 = fansleft.addOrReplaceChild("cube_r18", CubeListBuilder.create().texOffs(100, 69).addBox(0.0F, -2.0F, 0.0F, 0.0F, 4.0F, 16.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -7.0F, 0.0F, 0.0F, -2.5307F));

        PartDefinition cube_r19 = fansleft.addOrReplaceChild("cube_r19", CubeListBuilder.create().texOffs(100, 73).addBox(0.0F, -2.0F, 0.0F, 0.0F, 4.0F, 16.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -7.0F, 0.0F, 0.0F, -1.9635F));

        PartDefinition cube_r20 = fansleft.addOrReplaceChild("cube_r20", CubeListBuilder.create().texOffs(100, 79).addBox(0.0F, -2.0F, 0.0F, 0.0F, 4.0F, 16.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -7.0F, 0.0F, 0.0F, -1.4835F));

        PartDefinition cube_r21 = fansleft.addOrReplaceChild("cube_r21", CubeListBuilder.create().texOffs(100, 83).addBox(0.0F, -2.0F, 0.0F, 0.0F, 4.0F, 16.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -7.0F, 0.0F, 0.0F, -0.9599F));

        PartDefinition cube_r22 = fansleft.addOrReplaceChild("cube_r22", CubeListBuilder.create().texOffs(100, 87).addBox(0.0F, -2.0F, 0.0F, 0.0F, 4.0F, 16.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -7.0F, 0.0F, 0.0F, -0.4363F));

        PartDefinition rightWing = body.addOrReplaceChild("rightWing", CubeListBuilder.create().texOffs(137, 137).addBox(-12.0F, -8.0F, 4.0F, 10.0F, 2.0F, 6.0F, new CubeDeformation(-0.01F))
                .texOffs(20, 18).addBox(-14.99F, -7.99F, 6.01F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(160, 94).addBox(-11.0F, -5.0F, 3.0F, 10.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(28, 160).addBox(-11.0F, -11.0F, 3.0F, 10.0F, 2.0F, 4.0F, new CubeDeformation(0.001F))
                .texOffs(103, 146).addBox(-8.99F, -6.2056F, 0.6204F, 5.0F, 2.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(141, 61).addBox(-8.99F, -9.7944F, 0.6204F, 5.0F, 2.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 3.0F, 0.0F));

        PartDefinition cube_r23 = rightWing.addOrReplaceChild("cube_r23", CubeListBuilder.create().texOffs(0, 18).addBox(-1.0F, -2.0F, -2.0F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.01F)), PartPose.offsetAndRotation(-11.4F, -6.0F, 1.6F, 0.0F, -0.7069F, 0.0F));

        PartDefinition cube_r24 = rightWing.addOrReplaceChild("cube_r24", CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, -2.0F, -3.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(0.003F)), PartPose.offsetAndRotation(-13.59F, -5.99F, 5.51F, 0.0F, -0.3927F, 0.0F));

        PartDefinition cube_r25 = rightWing.addOrReplaceChild("cube_r25", CubeListBuilder.create().texOffs(136, 168).addBox(-1.0F, -2.0F, -2.0F, 10.0F, 2.0F, 3.0F, new CubeDeformation(0.02F)), PartPose.offsetAndRotation(-9.9F, -6.0F, -0.3F, 0.0F, -0.5672F, 0.0F));

        PartDefinition cube_r26 = rightWing.addOrReplaceChild("cube_r26", CubeListBuilder.create().texOffs(122, 127).addBox(-1.0F, -2.0F, -7.0F, 10.0F, 2.0F, 8.0F, new CubeDeformation(-0.03F)), PartPose.offsetAndRotation(-8.4F, -6.0F, -2.4F, 0.0F, -0.7854F, 0.0F));

        PartDefinition cube_r27 = rightWing.addOrReplaceChild("cube_r27", CubeListBuilder.create().texOffs(159, 61).addBox(-1.0F, -2.0F, -3.0F, 10.0F, 2.0F, 4.0F, new CubeDeformation(0.01F)), PartPose.offsetAndRotation(-10.8F, -6.0F, 3.2F, 0.0F, -0.1745F, 0.0F));

        PartDefinition rightEngine = rightWing.addOrReplaceChild("rightEngine", CubeListBuilder.create().texOffs(82, 118).addBox(-12.1F, -2.4F, -3.0F, 2.0F, 2.0F, 14.0F, new CubeDeformation(0.0F))
                .texOffs(118, 79).addBox(-12.0F, -9.6F, -3.0F, 2.0F, 2.0F, 14.0F, new CubeDeformation(0.0F))
                .texOffs(116, 111).addBox(-15.75F, -6.0F, -3.0F, 2.0F, 2.0F, 14.0F, new CubeDeformation(0.0F)), PartPose.offset(-0.6F, -2.0F, 0.0F));

        PartDefinition cube_r28 = rightEngine.addOrReplaceChild("cube_r28", CubeListBuilder.create().texOffs(10, 24).addBox(-1.0F, -0.4122F, -0.0111F, 2.0F, 1.0F, 2.0F, new CubeDeformation(-0.001F)), PartPose.offsetAndRotation(-14.9183F, -5.001F, -4.8518F, 0.2182F, 0.0F, -1.5708F));

        PartDefinition cube_r29 = rightEngine.addOrReplaceChild("cube_r29", CubeListBuilder.create().texOffs(0, 30).addBox(-1.0F, -0.3827F, -1.9239F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-14.9183F, -5.001F, -4.8518F, 0.3927F, 0.0F, -1.5708F));

        PartDefinition cube_r30 = rightEngine.addOrReplaceChild("cube_r30", CubeListBuilder.create().texOffs(8, 30).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-11.1F, -8.7336F, -5.8763F, 0.3927F, 0.0F, 0.0F));

        PartDefinition cube_r31 = rightEngine.addOrReplaceChild("cube_r31", CubeListBuilder.create().texOffs(30, 19).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(-0.001F)), PartPose.offsetAndRotation(-11.1F, -9.35F, -4.0F, 0.2182F, 0.0F, 0.0F));

        PartDefinition cube_r32 = rightEngine.addOrReplaceChild("cube_r32", CubeListBuilder.create().texOffs(20, 30).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-11.1F, -1.2664F, -5.8763F, -0.3927F, 0.0F, 0.0F));

        PartDefinition cube_r33 = rightEngine.addOrReplaceChild("cube_r33", CubeListBuilder.create().texOffs(30, 24).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(-0.001F)), PartPose.offsetAndRotation(-11.1F, -0.65F, -4.0F, -0.2182F, 0.0F, 0.0F));

        PartDefinition rightcasing = rightEngine.addOrReplaceChild("rightcasing", CubeListBuilder.create().texOffs(154, 0).addBox(-7.0F, -0.7956F, -4.0F, 12.0F, 1.5913F, 3.0F, new CubeDeformation(-0.003F))
                .texOffs(149, 113).addBox(-7.0F, -0.7956F, 1.0F, 12.0F, 1.5913F, 3.0F, new CubeDeformation(-0.008F))
                .texOffs(0, 166).addBox(-7.0F, 1.0F, -0.7956F, 12.0F, 3.0F, 1.5913F, new CubeDeformation(0.0013F))
                .texOffs(163, 135).addBox(-7.0F, -4.0F, -0.7956F, 12.0F, 3.0F, 1.5913F, new CubeDeformation(0.0017F)), PartPose.offsetAndRotation(-11.0F, -5.0F, 3.0F, 0.0F, 1.5708F, 0.0F));

        PartDefinition hexadecagon_r13 = rightcasing.addOrReplaceChild("hexadecagon_r13", CubeListBuilder.create().texOffs(158, 161).addBox(-7.0F, -4.0F, -0.7956F, 12.0F, 3.0F, 1.5913F, new CubeDeformation(0.0019F))
                .texOffs(164, 81).addBox(-7.0F, 1.0F, -0.7956F, 12.0F, 3.0F, 1.5913F, new CubeDeformation(0.0014F))
                .texOffs(99, 141).addBox(-7.0F, -0.7956F, 1.0F, 12.0F, 1.5913F, 3.0F, new CubeDeformation(-0.009F))
                .texOffs(151, 76).addBox(-7.0F, -0.7956F, -4.0F, 12.0F, 1.5913F, 3.0F, new CubeDeformation(-0.004F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.3927F, 0.0F, 0.0F));

        PartDefinition hexadecagon_r14 = rightcasing.addOrReplaceChild("hexadecagon_r14", CubeListBuilder.create().texOffs(54, 164).addBox(-7.0F, -4.0F, -0.7956F, 12.0F, 3.0F, 1.5913F, new CubeDeformation(0.0016F))
                .texOffs(161, 166).addBox(-7.0F, 1.0F, -0.7956F, 12.0F, 3.0F, 1.5913F, new CubeDeformation(0.0012F))
                .texOffs(150, 89).addBox(-7.0F, -0.7956F, 1.0F, 12.0F, 1.5913F, 3.0F, new CubeDeformation(-0.007F))
                .texOffs(154, 5).addBox(-7.0F, -0.7956F, -4.0F, 12.0F, 1.5913F, 3.0F, new CubeDeformation(-0.002F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.3927F, 0.0F, 0.0F));

        PartDefinition hexadecagon_r15 = rightcasing.addOrReplaceChild("hexadecagon_r15", CubeListBuilder.create().texOffs(100, 118).addBox(-7.0F, -0.7956F, 1.0F, 12.0F, 1.5913F, 3.0F, new CubeDeformation(-0.0011F))
                .texOffs(151, 71).addBox(-7.0F, -0.7956F, -4.0F, 12.0F, 1.5913F, 3.0F, new CubeDeformation(-0.005F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.7854F, 0.0F, 0.0F));

        PartDefinition hexadecagon_r16 = rightcasing.addOrReplaceChild("hexadecagon_r16", CubeListBuilder.create().texOffs(150, 130).addBox(-7.0F, -0.7956F, 1.0F, 12.0F, 1.5913F, 3.0F, new CubeDeformation(-0.006F))
                .texOffs(154, 10).addBox(-7.0F, -0.7956F, -4.0F, 12.0F, 1.5913F, 3.0F, new CubeDeformation(-0.001F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.7854F, 0.0F, 0.0F));

        PartDefinition rightinnerengin = rightEngine.addOrReplaceChild("rightinnerengin", CubeListBuilder.create().texOffs(80, 19).addBox(-0.4973F, 1.5F, -8.0F, 0.9946F, 1.0F, 18.0F, new CubeDeformation(-0.0003F))
                .texOffs(70, 0).addBox(-0.4973F, -2.5F, -8.0F, 0.9946F, 1.0F, 18.0F, new CubeDeformation(-0.0009F))
                .texOffs(20, 38).addBox(-2.5F, -0.4973F, -8.0F, 1.0F, 0.9946F, 18.0F, new CubeDeformation(0.0021F))
                .texOffs(20, 19).addBox(1.5F, -0.4973F, -8.0F, 1.0F, 0.9946F, 18.0F, new CubeDeformation(0.0012F)), PartPose.offset(-11.0F, -5.0F, 3.0F));

        PartDefinition hexadecagon_r17 = rightinnerengin.addOrReplaceChild("hexadecagon_r17", CubeListBuilder.create().texOffs(0, 18).addBox(1.5F, -0.4973F, -8.0F, 1.0F, 0.9946F, 18.0F, new CubeDeformation(0.0002F))
                .texOffs(0, 37).addBox(-2.5F, -0.4973F, -8.0F, 1.0F, 0.9946F, 18.0F, new CubeDeformation(0.0001F))
                .texOffs(60, 59).addBox(-0.4973F, -2.5F, -8.0F, 0.9946F, 1.0F, 18.0F, new CubeDeformation(0.0001F))
                .texOffs(60, 78).addBox(-0.4973F, 1.5F, -8.0F, 0.9946F, 1.0F, 18.0F, new CubeDeformation(-0.0005F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.3927F));

        PartDefinition hexadecagon_r18 = rightinnerengin.addOrReplaceChild("hexadecagon_r18", CubeListBuilder.create().texOffs(30, 0).addBox(1.5F, -0.4973F, -8.0F, 1.0F, 0.9946F, 18.0F, new CubeDeformation(0.0002F))
                .texOffs(40, 20).addBox(-2.5F, -0.4973F, -8.0F, 1.0F, 0.9946F, 18.0F, new CubeDeformation(-0.0001F))
                .texOffs(0, 75).addBox(-0.4973F, -2.5F, -8.0F, 0.9946F, 1.0F, 18.0F, new CubeDeformation(-0.0008F))
                .texOffs(80, 38).addBox(-0.4973F, 1.5F, -8.0F, 0.9946F, 1.0F, 18.0F, new CubeDeformation(-0.0022F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.3927F));

        PartDefinition hexadecagon_r19 = rightinnerengin.addOrReplaceChild("hexadecagon_r19", CubeListBuilder.create().texOffs(60, 40).addBox(-0.4973F, -2.5F, -8.0F, 0.9946F, 1.0F, 18.0F, new CubeDeformation(0.0045F))
                .texOffs(40, 77).addBox(-0.4973F, 1.5F, -8.0F, 0.9946F, 1.0F, 18.0F, new CubeDeformation(-0.0006F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.7854F));

        PartDefinition hexadecagon_r20 = rightinnerengin.addOrReplaceChild("hexadecagon_r20", CubeListBuilder.create().texOffs(20, 76).addBox(-0.4973F, -2.5F, -8.0F, 0.9946F, 1.0F, 18.0F, new CubeDeformation(-0.0017F))
                .texOffs(80, 57).addBox(-0.4973F, 1.5F, -8.0F, 0.9946F, 1.0F, 18.0F, new CubeDeformation(-0.0001F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));

        PartDefinition rightmotor = rightinnerengin.addOrReplaceChild("rightmotor", CubeListBuilder.create().texOffs(37, 134).addBox(5.6022F, -8.0F, -2.0F, 0.7956F, 4.0F, 13.0F, new CubeDeformation(0.003F))
                .texOffs(36, 120).addBox(4.0F, -6.3978F, -2.0F, 4.0F, 0.7956F, 13.0F, new CubeDeformation(0.006F)), PartPose.offset(-6.0F, 6.0F, -3.0F));

        PartDefinition hexadecagon_r21 = rightmotor.addOrReplaceChild("hexadecagon_r21", CubeListBuilder.create().texOffs(120, 20).addBox(-2.0F, -0.3978F, -8.0F, 4.0F, 0.7956F, 13.0F, new CubeDeformation(0.007F))
                .texOffs(0, 134).addBox(-0.3978F, -2.0F, -8.0F, 0.7956F, 4.0F, 13.0F, new CubeDeformation(0.0034F)), PartPose.offsetAndRotation(6.0F, -6.0F, 6.0F, 0.0F, 0.0F, -0.3927F));

        PartDefinition hexadecagon_r22 = rightmotor.addOrReplaceChild("hexadecagon_r22", CubeListBuilder.create().texOffs(120, 39).addBox(-2.0F, -0.3978F, -8.0F, 4.0F, 0.7956F, 13.0F, new CubeDeformation(0.005F))
                .texOffs(134, 105).addBox(-0.3978F, -2.0F, -8.0F, 0.7956F, 4.0F, 13.0F, new CubeDeformation(0.002F)), PartPose.offsetAndRotation(6.0F, -6.0F, 6.0F, 0.0F, 0.0F, 0.3927F));

        PartDefinition hexadecagon_r23 = rightmotor.addOrReplaceChild("hexadecagon_r23", CubeListBuilder.create().texOffs(90, 0).addBox(-0.3978F, -2.0F, -8.0F, 0.7956F, 4.0F, 13.0F, new CubeDeformation(0.004F)), PartPose.offsetAndRotation(6.0F, -6.0F, 6.0F, 0.0F, 0.0F, -0.7854F));

        PartDefinition hexadecagon_r24 = rightmotor.addOrReplaceChild("hexadecagon_r24", CubeListBuilder.create().texOffs(136, 72).addBox(-0.3978F, -2.0F, -8.0F, 0.7956F, 4.0F, 13.0F, new CubeDeformation(0.001F)), PartPose.offsetAndRotation(6.0F, -6.0F, 6.0F, 0.0F, 0.0F, 0.7854F));

        PartDefinition fansright = rightinnerengin.addOrReplaceChild("fansright", CubeListBuilder.create().texOffs(100, 65).addBox(0.0F, -2.0F, -7.0F, 0.0F, 4.0F, 16.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

        PartDefinition cube_r34 = fansright.addOrReplaceChild("cube_r34", CubeListBuilder.create().texOffs(0, 98).addBox(0.0F, -2.0F, 0.0F, 0.0F, 4.0F, 16.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -7.0F, 0.0F, 0.0F, 2.5307F));

        PartDefinition cube_r35 = fansright.addOrReplaceChild("cube_r35", CubeListBuilder.create().texOffs(98, 98).addBox(0.0F, -2.0F, 0.0F, 0.0F, 4.0F, 16.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -7.0F, 0.0F, 0.0F, 1.9635F));

        PartDefinition cube_r36 = fansright.addOrReplaceChild("cube_r36", CubeListBuilder.create().texOffs(32, 100).addBox(0.0F, -2.0F, 0.0F, 0.0F, 4.0F, 16.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -7.0F, 0.0F, 0.0F, 1.4835F));

        PartDefinition cube_r37 = fansright.addOrReplaceChild("cube_r37", CubeListBuilder.create().texOffs(100, 61).addBox(0.0F, -2.0F, 0.0F, 0.0F, 4.0F, 16.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -7.0F, 0.0F, 0.0F, 0.9599F));

        PartDefinition cube_r38 = fansright.addOrReplaceChild("cube_r38", CubeListBuilder.create().texOffs(64, 100).addBox(0.0F, -2.0F, 0.0F, 0.0F, 4.0F, 16.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -7.0F, 0.0F, 0.0F, 0.4363F));

        return LayerDefinition.create(meshdefinition, 256, 256);
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
    }

    @Override
    public void setupAnim(CreateDroneEntity entity, float swing, float swingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

        this.fansleft.zRot = (float) (Math.PI * 180);
        // Calculate rotation based on ageInTicks
        float rotationAngle = ageInTicks * 50;

        // Apply rotation to the fans
        this.fansleft.zRot = (float) Math.toRadians(rotationAngle);
        this.fansright.zRot = (float) Math.toRadians(rotationAngle);
    }

}