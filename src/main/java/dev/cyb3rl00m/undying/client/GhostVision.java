package dev.cyb3rl00m.undying.client;

import com.google.gson.JsonSyntaxException;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.cyb3rl00m.undying.UndyingConfig;
import dev.cyb3rl00m.undying.UndyingOne;
import dev.cyb3rl00m.undying.api.Form;
import dev.cyb3rl00m.undying.api.UndyingApi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.fml.ModList;

import java.io.IOException;

/**
 * The ghost's spectral sight: a client-only post-processing pass (green tint, desaturation, haze,
 * vignette) over the rendered world, faded in and out. It runs after the level and before the hand
 * and HUD, so menus and HUD stay untouched. It never changes world lighting or other players' screens.
 * When shaders are unsuitable (Oculus, or the shader failed to load) a light overlay is drawn instead.
 */
public final class GhostVision {
    private static final ResourceLocation CHAIN = new ResourceLocation(UndyingOne.MODID, "shaders/post/ghost_vision.json");
    private static final ResourceLocation VIGNETTE = new ResourceLocation(UndyingOne.MODID, "textures/misc/ghost_vignette.png");
    /** Program files live in assets/minecraft/shaders/program/ so the name needs no namespace. */
    private static final String PROGRAM = "the_undying_one_ghost";

    private static PostChain chain;
    private static PostPass pass;
    private static boolean shaderFailed;
    private static int width = -1;
    private static int height = -1;
    private static float intensity;
    private static float previousIntensity;

    private GhostVision() {
    }

    private static boolean localGhost(Minecraft mc) {
        return mc.player != null && UndyingApi.getForm(mc.player) == Form.GHOST;
    }

    private static UndyingConfig.VisionMode mode() {
        UndyingConfig.VisionMode mode = UndyingConfig.get(UndyingConfig.CLIENT.ghostVision, UndyingConfig.VisionMode.AUTO);
        if (mode == UndyingConfig.VisionMode.AUTO) {
            return shaderFailed || ModList.get().isLoaded("oculus") ? UndyingConfig.VisionMode.OVERLAY : UndyingConfig.VisionMode.SHADER;
        }
        return mode == UndyingConfig.VisionMode.SHADER && shaderFailed ? UndyingConfig.VisionMode.OVERLAY : mode;
    }

    /** Client tick: fade in over 1 s when becoming a ghost, fade out over ~0.6 s when leaving. */
    public static void tick(Minecraft mc) {
        previousIntensity = intensity;
        boolean on = localGhost(mc) && mode() != UndyingConfig.VisionMode.OFF;
        intensity = on ? Math.min(1.0F, intensity + 0.05F) : Math.max(0.0F, intensity - 0.08F);
        if (on && !mc.isPaused() && UndyingConfig.get(UndyingConfig.CLIENT.ghostWisps, true)) {
            spawnWisps(mc.player);
        }
    }

    private static float strength(float partialTick) {
        float strength = (float) (double) UndyingConfig.get(UndyingConfig.CLIENT.ghostVisionStrength, 1.0);
        return Mth.lerp(partialTick, previousIntensity, intensity) * strength;
    }

    private static void spawnWisps(LocalPlayer player) {
        RandomSource random = player.getRandom();
        if (random.nextInt(3) == 0) {
            player.level().addParticle(ParticleTypes.WHITE_ASH,
                    player.getX() + (random.nextDouble() - 0.5) * 10.0, player.getY() + random.nextDouble() * 3.0,
                    player.getZ() + (random.nextDouble() - 0.5) * 10.0, 0.0, 0.0, 0.0);
        }
        if (random.nextInt(60) == 0) {
            player.level().addParticle(ParticleTypes.SOUL,
                    player.getX() + (random.nextDouble() - 0.5) * 6.0, player.getY() + random.nextDouble() * 2.0,
                    player.getZ() + (random.nextDouble() - 0.5) * 6.0, 0.0, 0.01, 0.0);
        }
    }

    /** Called at RenderLevelStageEvent.Stage.AFTER_LEVEL. */
    public static void renderShader(float partialTick) {
        float k = strength(partialTick);
        if (k <= 0.001F || mode() != UndyingConfig.VisionMode.SHADER) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        RenderTarget main = mc.getMainRenderTarget();
        if (chain == null && !load(mc, main)) {
            return;
        }
        if (main.width != width || main.height != height) {
            width = main.width;
            height = main.height;
            chain.resize(width, height);
        }
        pass.getEffect().safeGetUniform("Intensity").set(k);
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.resetTextureMatrix();
        chain.process(partialTick);
        main.bindWrite(true);
        RenderSystem.enableDepthTest();
    }

    private static boolean load(Minecraft mc, RenderTarget main) {
        try {
            PostChain created = new PostChain(mc.getTextureManager(), mc.getResourceManager(), main, CHAIN);
            RenderTarget swap = created.getTempTarget("swap");
            pass = created.addPass(PROGRAM, main, swap);
            created.addPass("blit", swap, main);
            width = main.width;
            height = main.height;
            created.resize(width, height);
            chain = created;
            return true;
        } catch (IOException | JsonSyntaxException | IllegalStateException e) {
            UndyingOne.LOGGER.warn("Ghost vision shader unavailable, using the overlay instead", e);
            shaderFailed = true;
            pass = null;
            return false;
        }
    }

    /** Resource reload: drop the shader so it is rebuilt from the new resources. */
    public static void reset() {
        if (chain != null) {
            chain.close();
        }
        chain = null;
        pass = null;
        shaderFailed = false;
        width = -1;
        height = -1;
    }

    /** Fallback: a soft green vignette drawn under the HUD. */
    public static void renderOverlay(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        float k = strength(partialTick);
        if (k <= 0.001F || mode() != UndyingConfig.VisionMode.OVERLAY) {
            return;
        }
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.setColor(1.0F, 1.0F, 1.0F, k);
        graphics.blit(VIGNETTE, 0, 0, 0.0F, 0.0F, screenWidth, screenHeight, screenWidth, screenHeight);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }
}
