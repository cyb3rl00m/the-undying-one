package dev.cyb3rl00m.undying.compat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import top.theillusivec4.curios.api.CuriosApi;

/** The only class that touches the Curios API; only loaded when Curios is installed. */
public final class CuriosCompat {
    private CuriosCompat() {
    }

    public static boolean isWearing(LivingEntity entity, Item item) {
        return CuriosApi.getCuriosInventory(entity).map(inventory -> inventory.isEquipped(item)).orElse(false);
    }
}
