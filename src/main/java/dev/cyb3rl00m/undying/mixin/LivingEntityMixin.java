package dev.cyb3rl00m.undying.mixin;

import dev.cyb3rl00m.undying.UndyingConfig;
import dev.cyb3rl00m.undying.api.Form;
import dev.cyb3rl00m.undying.api.UndyingApi;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Zombie and Skeleton players report MobType.UNDEAD, which gives them every vanilla undead rule:
 * Instant Health harms, Instant Damage heals, Poison and Regeneration do not apply, Smite hurts more.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @Inject(method = "getMobType", at = @At("HEAD"), cancellable = true)
    private void the_undying_one$undeadPlayers(CallbackInfoReturnable<MobType> cir) {
        if (!((Object) this instanceof Player player)) {
            return;
        }
        Form form = UndyingApi.getForm(player);
        boolean undead = switch (form) {
            case ZOMBIE -> UndyingConfig.get(UndyingConfig.COMMON.zombieUndeadPotions, true);
            case SKELETON -> UndyingConfig.get(UndyingConfig.COMMON.skeletonUndeadPotions, true);
            default -> false;
        };
        if (undead) {
            cir.setReturnValue(MobType.UNDEAD);
        }
    }
}
