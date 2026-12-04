package dev.cyb3rl00m.undying.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cyb3rl00m.undying.UndyingConfig;
import dev.cyb3rl00m.undying.UndyingOne;
import dev.cyb3rl00m.undying.data.UndyingData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import org.jetbrains.annotations.Nullable;

/**
 * Renders a ghost player with the Ice and Fire ghost model. The texture is read from the installed
 * Ice and Fire jar at runtime (never copied into this mod); without it a built-in texture is used.
 * No armor or player skin layer is added, only held items.
 */
public class GhostPlayerRenderer extends LivingEntityRenderer<AbstractClientPlayer, GhostModel> {
    private static final ResourceLocation[] ICE_AND_FIRE = {
            new ResourceLocation("iceandfire", "textures/models/ghost/ghost_green.png"),
            new ResourceLocation("iceandfire", "textures/models/ghost/ghost_white.png"),
            new ResourceLocation("iceandfire", "textures/models/ghost/ghost_blue.png"),
    };
    private static final ResourceLocation FALLBACK = new ResourceLocation(UndyingOne.MODID, "textures/entity/ghost.png");
    @Nullable
    private static Boolean iceAndFirePresent;

    public GhostPlayerRenderer(EntityRendererProvider.Context context) {
        super(context, new GhostModel(context.bakeLayer(GhostModel.LAYER)), 0.0F);
        addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    /** Re-checked after every resource reload. */
    public static void resetTextureCache() {
        iceAndFirePresent = null;
    }

    private static boolean iceAndFireTextures() {
        if (iceAndFirePresent == null) {
            iceAndFirePresent = Minecraft.getInstance().getResourceManager().getResource(ICE_AND_FIRE[0]).isPresent();
        }
        return iceAndFirePresent && UndyingConfig.get(UndyingConfig.CLIENT.useIceAndFireTexture, true);
    }

    /** False only when Ice and Fire is missing and the fallback model is switched off. */
    public static boolean enabled() {
        return iceAndFireTextures() || UndyingConfig.get(UndyingConfig.CLIENT.fallbackGhostModel, true);
    }

    private static boolean night(AbstractClientPlayer player) {
        return UndyingData.get(player).map(UndyingData::isPhasing).orElse(false);
    }

    /** Night: Ice and Fire's pulsing glow. Day: a steady, fainter ghost. */
    private static float alpha(AbstractClientPlayer player, float partialTick) {
        if (!night(player)) {
            return 0.55F;
        }
        float wave = (Mth.sin((player.tickCount + partialTick) * 0.1F) + 1.0F) * 0.5F;
        return 0.35F + 0.65F * wave;
    }

    @Override
    public void render(AbstractClientPlayer player, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight) {
        model.alpha = alpha(player, partialTick);
        super.render(player, entityYaw, partialTick, poseStack, buffers, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(AbstractClientPlayer player) {
        if (iceAndFireTextures()) {
            return ICE_AND_FIRE[UndyingConfig.get(UndyingConfig.CLIENT.ghostColor, UndyingConfig.GhostColor.GREEN).ordinal()];
        }
        return FALLBACK;
    }

    @Nullable
    @Override
    protected RenderType getRenderType(AbstractClientPlayer player, boolean bodyVisible, boolean translucent, boolean glowing) {
        ResourceLocation texture = getTextureLocation(player);
        if (!bodyVisible && !translucent) {
            return glowing ? RenderType.outline(texture) : null;
        }
        return night(player) ? GhostRenderType.spectral(texture) : RenderType.entityTranslucent(texture);
    }

    @Override
    protected void scale(AbstractClientPlayer player, PoseStack poseStack, float partialTick) {
        poseStack.scale(0.9375F, 0.9375F, 0.9375F);
    }

    @Override
    protected float getFlipDegrees(AbstractClientPlayer player) {
        return 0.0F;
    }

    public void renderArm(AbstractClientPlayer player, HumanoidArm side, PoseStack poseStack, MultiBufferSource buffers) {
        model.alpha = alpha(player, 0.0F);
        ResourceLocation texture = getTextureLocation(player);
        RenderType type = night(player) ? GhostRenderType.spectral(texture) : RenderType.entityTranslucent(texture);
        model.renderFirstPersonArm(side, poseStack, buffers.getBuffer(type));
    }
}
