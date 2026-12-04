package dev.cyb3rl00m.undying.form;

import dev.cyb3rl00m.undying.UndyingConfig;
import dev.cyb3rl00m.undying.UndyingOne;
import dev.cyb3rl00m.undying.api.Form;
import dev.cyb3rl00m.undying.api.UndyingApi;
import dev.cyb3rl00m.undying.astral.AstralProjection;
import dev.cyb3rl00m.undying.data.UndyingData;
import dev.cyb3rl00m.undying.network.UndyingNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

@Mod.EventBusSubscriber(modid = UndyingOne.MODID)
public final class FormEvents {
    private FormEvents() {
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            FormManager.apply(player);
            UndyingNetwork.syncToAll(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            FormManager.onRespawn(player, event.isEndConquered());
        }
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            FormManager.apply(player);
            UndyingNetwork.syncToAll(player);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer seen && event.getEntity() instanceof ServerPlayer viewer) {
            UndyingNetwork.syncTo(viewer, seen);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) {
            FormManager.tick(player);
        }
    }

    /**
     * Player.tick() resets noPhysics to isSpectator() and then calls LivingEntity.tick(), which fires
     * this event before any movement. Setting noPhysics here, on both sides, is what lets a ghost pass
     * through blocks. The server only allows it when it has decided the ghost may phase, so a modified
     * client that sets noPhysics on its own is rubber-banded by vanilla's movement checks.
     */
    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        if (event.getEntity() instanceof Player player && player.getAbilities().flying) {
            UndyingData.get(player).ifPresent(data -> {
                if (data.form() == Form.GHOST && data.isPhasing()) {
                    player.noPhysics = true;
                }
            });
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player && UndyingApi.getForm(player) == Form.GHOST) {
            event.setCanceled(true);
        }
    }

    /** Ghost right-clicks a zombie or skeleton: possess its form. The mob itself is left alone. */
    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        Player player = event.getEntity();
        if (event.getHand() != InteractionHand.MAIN_HAND || UndyingApi.getForm(player) != Form.GHOST) {
            return;
        }
        Form target = possessable(event.getTarget());
        if (target == null || !UndyingConfig.get(UndyingConfig.COMMON.enableTransformations, true)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (player instanceof ServerPlayer serverPlayer) {
            if (AstralProjection.isProjecting(serverPlayer)) {
                serverPlayer.displayClientMessage(Component.translatable("message.the_undying_one.astral.possess_blocked")
                        .withStyle(ChatFormatting.DARK_AQUA), true);
                return;
            }
            FormManager.possess(serverPlayer, (Mob) event.getTarget(), target);
        }
    }

    @Nullable
    private static Form possessable(Entity entity) {
        if (!(entity instanceof Mob mob) || !mob.isAlive()) {
            return null;
        }
        if (entity instanceof Zombie && !(entity instanceof ZombifiedPiglin)) {
            return Form.ZOMBIE;
        }
        if (entity instanceof AbstractSkeleton && !(entity instanceof WitherSkeleton)) {
            return Form.SKELETON;
        }
        return null;
    }
}
