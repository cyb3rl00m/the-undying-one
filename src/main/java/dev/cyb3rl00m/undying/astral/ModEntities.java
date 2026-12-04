package dev.cyb3rl00m.undying.astral;

import dev.cyb3rl00m.undying.UndyingOne;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = UndyingOne.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, UndyingOne.MODID);
    public static final RegistryObject<EntityType<PlayerBodyEntity>> PLAYER_BODY = ENTITY_TYPES.register("player_body",
            () -> EntityType.Builder.<PlayerBodyEntity>of(PlayerBodyEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(10)
                    .build("player_body"));

    private ModEntities() {
    }

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(PLAYER_BODY.get(), PlayerBodyEntity.createAttributes().build());
    }
}
