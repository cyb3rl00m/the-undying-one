package dev.cyb3rl00m.undying.astral;

import dev.cyb3rl00m.undying.UndyingOne;
import dev.cyb3rl00m.undying.api.Form;
import dev.cyb3rl00m.undying.data.UndyingData;
import dev.cyb3rl00m.undying.form.FormManager;
import dev.cyb3rl00m.undying.item.NecklaceOfUndyingItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Necklace of Undying: leave the body as a ghost, once per Minecraft day. Server side only;
 * the client only sends "key pressed".
 */
@Mod.EventBusSubscriber(modid = UndyingOne.MODID)
public final class AstralProjection {
    private AstralProjection() {
    }

    public static boolean isProjecting(Player player) {
        return UndyingData.get(player).map(UndyingData::isProjecting).orElse(false);
    }

    static boolean owns(ServerPlayer owner, PlayerBodyEntity body) {
        return UndyingData.get(owner).map(d -> d.isProjecting() && body.getUUID().equals(d.bodyId())).orElse(false);
    }

    private static void tell(ServerPlayer player, String key, ChatFormatting color) {
        player.displayClientMessage(Component.translatable("message.the_undying_one." + key).withStyle(color), true);
    }

    /** Day number shared by all dimensions. */
    private static long today(ServerPlayer player) {
        return player.server.overworld().getDayTime() / 24000L;
    }

    public static void tryProject(ServerPlayer player) {
        UndyingData data = UndyingData.get(player).orElse(null);
        if (data == null || data.isProjecting()) {
            return;
        }
        if (!NecklaceOfUndyingItem.isWorn(player)) {
            tell(player, "astral.no_necklace", ChatFormatting.GRAY);
            return;
        }
        if (data.form() != Form.NORMAL) {
            tell(player, "astral.not_living", ChatFormatting.DARK_AQUA);
            return;
        }
        if (!player.isAlive() || player.isSleeping() || player.isPassenger() || player.isSpectator()) {
            tell(player, "astral.not_now", ChatFormatting.GRAY);
            return;
        }
        long day = today(player);
        if (data.lastNecklaceDay() == day) {
            tell(player, "astral.used", ChatFormatting.GRAY);
            return;
        }
        PlayerBodyEntity body = ModEntities.PLAYER_BODY.get().create(player.serverLevel());
        if (body == null) {
            return;
        }
        body.copyOwner(player);
        player.serverLevel().addFreshEntity(body);

        data.setLastNecklaceDay(day);
        data.startProjection(body.getUUID(), player.level().dimension().location(), player.position(),
                player.getYRot(), player.getXRot(), player.getHealth());
        FormManager.changeForProjection(player, Form.GHOST, null, "astral.leave");
        // Rise out of the body instead of dropping back into it.
        player.getAbilities().flying = player.getAbilities().mayfly;
        player.onUpdateAbilities();
        player.connection.teleport(player.getX(), player.getY() + 0.5, player.getZ(), player.getYRot(), player.getXRot());
        UndyingOne.debug("{} projected, body {}", player.getName().getString(), body.getUUID());
    }

    /** Puts the spirit back where the body is (or was) and ends the projection. */
    public static void returnToBody(ServerPlayer player, String messageKey) {
        UndyingData data = UndyingData.get(player).orElse(null);
        if (data == null || !data.isProjecting()) {
            return;
        }
        ServerLevel level = player.server.getLevel(ResourceKey.create(Registries.DIMENSION, data.bodyDimension()));
        if (level == null) {
            level = player.server.overworld();
        }
        Vec3 pos = data.bodyPos();
        float yaw = data.bodyYaw();
        float pitch = data.bodyPitch();
        float health = data.bodyHealth();
        Entity entity = data.bodyId() == null ? null : level.getEntity(data.bodyId());
        if (entity instanceof PlayerBodyEntity body && body.isAlive()) {
            pos = body.position();
            yaw = body.getYRot();
            health = body.getHealth();
            body.discard();
        }
        data.endProjection();
        player.teleportTo(level, pos.x, pos.y, pos.z, yaw, pitch);
        FormManager.changeForProjection(player, Form.NORMAL, Math.max(1.0F, health), messageKey);
    }

    static void bodyHurt(ServerPlayer owner, PlayerBodyEntity body, boolean warn) {
        UndyingData.get(owner).ifPresent(d -> d.setBodyHealth(body.getHealth()));
        if (warn) {
            tell(owner, "astral.body_hurt", ChatFormatting.RED);
        }
    }

    /** No body to return to: the projection ends in a real death, and the curse takes over. */
    static void bodyDestroyed(ServerPlayer owner) {
        UndyingData.get(owner).ifPresent(UndyingData::endProjection);
        owner.kill();
    }

    /** A projected ghost that dies is flung back into its body instead. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isProjecting(player)) {
            event.setCanceled(true);
            returnToBody(player, "astral.flung");
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            returnToBody(player, "astral.return");
        }
    }

    /** Only after a crash: a projection that never ended. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            returnToBody(player, "astral.return");
        }
    }
}
