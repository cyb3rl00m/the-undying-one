package dev.cyb3rl00m.undying.client;

import dev.cyb3rl00m.undying.UndyingConfig;
import dev.cyb3rl00m.undying.UndyingOne;
import dev.cyb3rl00m.undying.api.Form;
import dev.cyb3rl00m.undying.api.UndyingApi;
import dev.cyb3rl00m.undying.network.SkeletonShootPacket;
import dev.cyb3rl00m.undying.network.UndyingNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Locale;

public final class ClientEvents {
    private ClientEvents() {
    }

    @Mod.EventBusSubscriber(modid = UndyingOne.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBus {
        @SubscribeEvent
        public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(GhostModel.LAYER, GhostModel::createBodyLayer);
        }

        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.AddLayers event) {
            FormRenderers.build(event.getContext());
        }

        @SubscribeEvent
        public static void reload(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener((ResourceManagerReloadListener) resourceManager -> {
                GhostPlayerRenderer.resetTextureCache();
                GhostVision.reset();
            });
        }

        @SubscribeEvent
        public static void overlays(RegisterGuiOverlaysEvent event) {
            event.registerBelowAll("ghost_vision", GhostVision::renderOverlay);
        }
    }

    @Mod.EventBusSubscriber(modid = UndyingOne.MODID, value = Dist.CLIENT)
    public static final class ForgeBus {
        @SubscribeEvent(priority = EventPriority.HIGH)
        public static void renderPlayer(RenderPlayerEvent.Pre event) {
            if (!(event.getEntity() instanceof AbstractClientPlayer player)) {
                return;
            }
            Form form = UndyingApi.getForm(player);
            if (form != Form.NORMAL && FormRenderers.render(form, player, event.getPartialTick(), event.getPoseStack(),
                    event.getMultiBufferSource(), event.getPackedLight())) {
                event.setCanceled(true);
            }
        }

        @SubscribeEvent
        public static void renderArm(RenderArmEvent event) {
            AbstractClientPlayer player = event.getPlayer();
            Form form = UndyingApi.getForm(player);
            if (form != Form.NORMAL && FormRenderers.renderArm(form, player, event.getArm(), event.getPoseStack(),
                    event.getMultiBufferSource(), event.getPackedLight())) {
                event.setCanceled(true);
            }
        }

        @SubscribeEvent
        public static void renderLevel(RenderLevelStageEvent event) {
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
                GhostVision.renderShader(event.getPartialTick());
            }
        }

        @SubscribeEvent
        public static void clientTick(TickEvent.ClientTickEvent event) {
            Minecraft mc = Minecraft.getInstance();
            if (event.phase == TickEvent.Phase.START) {
                // Before other mods read their key bindings in their own tick handlers.
                if (rpgSuspended(mc)) {
                    for (KeyMapping key : mc.options.keyMappings) {
                        if (matchesRpgStats(key.getName()) || matchesRpgStats(key.getCategory())) {
                            while (key.consumeClick()) {
                                // swallow the press
                            }
                        }
                    }
                }
            } else {
                GhostVision.tick(mc);
            }
        }

        /** Skeleton ranged attack: right-click air with an empty main hand. The server decides if it fires. */
        @SubscribeEvent
        public static void rightClickAir(PlayerInteractEvent.RightClickEmpty event) {
            if (event.getHand() == InteractionHand.MAIN_HAND && UndyingApi.getForm(event.getEntity()) == Form.SKELETON) {
                UndyingNetwork.CHANNEL.sendToServer(new SkeletonShootPacket());
            }
        }

        @SubscribeEvent
        public static void hideRpgHud(RenderGuiOverlayEvent.Pre event) {
            if (rpgSuspended(Minecraft.getInstance()) && matchesRpgStats(event.getOverlay().id().getNamespace())) {
                event.setCanceled(true);
            }
        }

        @SubscribeEvent
        public static void blockRpgScreens(ScreenEvent.Opening event) {
            if (event.getNewScreen() != null && rpgSuspended(Minecraft.getInstance())
                    && matchesRpgStats(event.getNewScreen().getClass().getName())) {
                event.setCanceled(true);
            }
        }

        private static boolean rpgSuspended(Minecraft mc) {
            return mc.player != null && UndyingApi.isRpgSuspended(mc.player)
                    && UndyingConfig.get(UndyingConfig.CLIENT.rpgStatsClientSuppression, true);
        }

        private static boolean matchesRpgStats(String text) {
            String lower = text.toLowerCase(Locale.ROOT);
            List<? extends String> tokens = UndyingConfig.get(UndyingConfig.CLIENT.rpgStatsClientTokens, List.of("rpgstats"));
            for (String token : tokens) {
                if (!token.isBlank() && lower.contains(token.toLowerCase(Locale.ROOT))) {
                    return true;
                }
            }
            return false;
        }
    }
}
