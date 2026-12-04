package dev.cyb3rl00m.undying.item;

import dev.cyb3rl00m.undying.UndyingOne;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = UndyingOne.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, UndyingOne.MODID);
    public static final RegistryObject<Item> REFLESHING_APPLE = ITEMS.register("refleshing_apple", RefleshingAppleItem::new);
    public static final RegistryObject<Item> NECKLACE_OF_UNDYING = ITEMS.register("necklace_of_undying", NecklaceOfUndyingItem::new);

    private ModItems() {
    }

    @SubscribeEvent
    public static void addToTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(REFLESHING_APPLE.get());
        }
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(NECKLACE_OF_UNDYING.get());
        }
    }
}
