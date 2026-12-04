package dev.cyb3rl00m.undying.undead;

import dev.cyb3rl00m.undying.UndyingConfig;
import dev.cyb3rl00m.undying.api.Form;
import dev.cyb3rl00m.undying.data.UndyingData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;

/** Skeleton ranged attack. Triggered by a client request; form and cooldown are checked here, on the server. */
public final class SkeletonAbilities {
    private static final float ARROW_VELOCITY = 2.0F;
    private static final float ARROW_INACCURACY = 1.0F;

    private SkeletonAbilities() {
    }

    public static void tryShoot(ServerPlayer player) {
        if (!UndyingConfig.get(UndyingConfig.COMMON.skeletonRangedAttack, true)
                || !player.isAlive() || player.isSpectator() || !player.getMainHandItem().isEmpty()) {
            return;
        }
        UndyingData data = UndyingData.get(player).orElse(null);
        if (data == null || data.form() != Form.SKELETON) {
            return;
        }
        long now = player.level().getGameTime();
        if (now < data.nextArrowTick()) {
            return;
        }
        data.setNextArrowTick(now + UndyingConfig.get(UndyingConfig.COMMON.skeletonArrowCooldownTicks, 30));

        Arrow arrow = new Arrow(player.level(), player);
        arrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, ARROW_VELOCITY, ARROW_INACCURACY);
        arrow.setBaseDamage(UndyingConfig.get(UndyingConfig.COMMON.skeletonArrowDamage, 2.0));
        // Conjured arrows cannot be picked up, so the ability cannot farm arrows.
        arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
        player.level().addFreshEntity(arrow);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SKELETON_SHOOT,
                SoundSource.PLAYERS, 1.0F, 1.0F / (player.getRandom().nextFloat() * 0.4F + 0.8F));
        player.swing(InteractionHand.MAIN_HAND, true);
    }
}
