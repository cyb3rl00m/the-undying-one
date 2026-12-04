package dev.cyb3rl00m.undying.undead;

import dev.cyb3rl00m.undying.UndyingConfig;
import dev.cyb3rl00m.undying.api.Form;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Zombie and Skeleton weaknesses. Undead potion rules (Instant Health harms, Instant Damage heals,
 * no Poison or Regeneration) come from reporting MobType.UNDEAD, see LivingEntityMixin.
 */
public final class UndeadAbilities {
    private static final ResourceLocation HUSK = EntityType.getKey(EntityType.HUSK);

    private UndeadAbilities() {
    }

    public static void tick(ServerPlayer player, Form form, @Nullable ResourceLocation possessed) {
        // Husks, like the real thing, do not burn.
        if (HUSK.equals(possessed)) {
            return;
        }
        boolean burns = form == Form.ZOMBIE
                ? UndyingConfig.get(UndyingConfig.COMMON.zombieSunlightBurn, true)
                : UndyingConfig.get(UndyingConfig.COMMON.skeletonSunlightBurn, true);
        if (!burns || player.isCreative() || player.isSpectator() || !isSunBurnTick(player)) {
            return;
        }
        boolean helmetProtects = form == Form.ZOMBIE
                ? UndyingConfig.get(UndyingConfig.COMMON.zombieHelmetProtects, true)
                : UndyingConfig.get(UndyingConfig.COMMON.skeletonHelmetProtects, true);
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        if (helmetProtects && !helmet.isEmpty()) {
            // Same as vanilla zombies: the helmet takes the sun instead and slowly wears out.
            if (helmet.isDamageableItem()) {
                helmet.hurtAndBreak(player.getRandom().nextInt(2), player,
                        p -> p.broadcastBreakEvent(EquipmentSlot.HEAD));
            }
            return;
        }
        player.setSecondsOnFire(8);
    }

    /** Vanilla Mob#isSunBurnTick, applied to a player. */
    private static boolean isSunBurnTick(ServerPlayer player) {
        Level level = player.level();
        if (!level.isDay()) {
            return false;
        }
        float brightness = player.getLightLevelDependentMagicValue();
        BlockPos eyes = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
        boolean wet = player.isInWaterRainOrBubble() || player.isInPowderSnow || player.wasInPowderSnow;
        return brightness > 0.5F
                && player.getRandom().nextFloat() * 30.0F < (brightness - 0.4F) * 2.0F
                && !wet
                && level.canSeeSky(eyes);
    }
}
