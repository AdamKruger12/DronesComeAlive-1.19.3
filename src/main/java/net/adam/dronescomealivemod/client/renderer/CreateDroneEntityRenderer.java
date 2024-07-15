package net.adam.dronescomealivemod.client.renderer;

import net.adam.dronescomealivemod.DronesComeAliveMod;
import net.adam.dronescomealivemod.client.model.CreateDroneEntityModel;
import net.adam.dronescomealivemod.entity.CreateDroneEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class CreateDroneEntityRenderer extends MobRenderer<CreateDroneEntity, CreateDroneEntityModel<CreateDroneEntity>> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(DronesComeAliveMod.MOD_ID, "textures/entity/create_drone_entity.png");

    public CreateDroneEntityRenderer(EntityRendererProvider.Context context) {
        super(context, new CreateDroneEntityModel<>(context.bakeLayer(CreateDroneEntityModel.LAYER_LOCATION)), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(CreateDroneEntity entity) {
        return TEXTURE;
    }
}
