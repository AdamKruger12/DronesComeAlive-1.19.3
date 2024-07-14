package net.adam.dronescomealivemod;

import net.adam.dronescomealivemod.entity.CreateDroneEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = DronesComeAliveMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class EntityInit {
    public static final DeferredRegister<EntityType<?>>EntityTypes = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, DronesComeAliveMod.MOD_ID);

    public static final RegistryObject<EntityType<CreateDroneEntity>> CREATE_DRONE_ENTITY = EntityTypes.register("create_drone_entity",
            ()-> EntityType.Builder.<CreateDroneEntity>of(CreateDroneEntity::new, MobCategory.CREATURE )
            .sized(1.0f, 1.0f).build(new ResourceLocation(DronesComeAliveMod.MOD_ID, "create_drone_entity").toString())
            );

    public static AttributeSupplier.Builder createAttributes() {
        return AttributeSupplier.builder()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D);
    }


}


