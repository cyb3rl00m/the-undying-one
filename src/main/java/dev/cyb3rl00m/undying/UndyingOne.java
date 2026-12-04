package dev.cyb3rl00m.undying;

import com.mojang.logging.LogUtils;
import dev.cyb3rl00m.undying.astral.ModEntities;
import dev.cyb3rl00m.undying.item.AppleRecipeCondition;
import dev.cyb3rl00m.undying.item.ModItems;
import dev.cyb3rl00m.undying.network.UndyingNetwork;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(UndyingOne.MODID)
public final class UndyingOne {
    public static final String MODID = "the_undying_one";
    public static final Logger LOGGER = LogUtils.getLogger();

    public UndyingOne() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(modBus);
        ModEntities.ENTITY_TYPES.register(modBus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, UndyingConfig.COMMON_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, UndyingConfig.CLIENT_SPEC);
        CraftingHelper.register(AppleRecipeCondition.Serializer.INSTANCE);
        modBus.addListener(UndyingOne::commonSetup);
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(UndyingNetwork::register);
    }

    public static void debug(String message, Object... args) {
        if (UndyingConfig.get(UndyingConfig.COMMON.debugLogging, false)) {
            LOGGER.info("[Undying] " + message, args);
        }
    }
}
