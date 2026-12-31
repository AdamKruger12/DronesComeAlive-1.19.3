package net.adam.dronescomealivemod;

import net.adam.dronescomealivemod.entity.CreateDroneEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = DronesComeAliveMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class EntityInit {
    public static final DeferredRegister<EntityType<?>> EntityTypes = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, DronesComeAliveMod.MOD_ID);

    public static final RegistryObject<EntityType<CreateDroneEntity>> CREATE_DRONE_ENTITY = EntityTypes.register("creative_drone_entity",
            () -> EntityType.Builder.<CreateDroneEntity>of(CreateDroneEntity::new, MobCategory.CREATURE)
                    // Matches the visible model (about 0.15-0.75 blocks above the entity's feet), not a player-sized box.
                    .sized(1.0F, 0.75F)
                    .build("creative_drone_entity"));

    @SubscribeEvent
    public static void onRegisterAttributes(EntityAttributeCreationEvent event) {
        event.put(CREATE_DRONE_ENTITY.get(), CreateDroneEntity.createAttributes().build());
    }
}
