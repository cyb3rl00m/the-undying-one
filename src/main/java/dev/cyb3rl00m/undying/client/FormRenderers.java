package dev.cyb3rl00m.undying.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cyb3rl00m.undying.api.Form;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/** Holds the three form renderers; rebuilt on every resource reload. */
public final class FormRenderers {
    private static final ResourceLocation ZOMBIE_TEXTURE = new ResourceLocation("textures/entity/zombie/zombie.png");
    private static final ResourceLocation SKELETON_TEXTURE = new ResourceLocation("textures/entity/skeleton/skeleton.png");

    private static GhostPlayerRenderer ghost;
    private static UndeadPlayerRenderer zombie;
    private static UndeadPlayerRenderer skeleton;

    private FormRenderers() {
    }

    public static void build(EntityRendererProvider.Context context) {
        ghost = new GhostPlayerRenderer(context);
        zombie = new UndeadPlayerRenderer(context, ModelLayers.ZOMBIE, ModelLayers.ZOMBIE_INNER_ARMOR,
                ModelLayers.ZOMBIE_OUTER_ARMOR, ZOMBIE_TEXTURE, true);
        skeleton = new UndeadPlayerRenderer(context, ModelLayers.SKELETON, ModelLayers.SKELETON_INNER_ARMOR,
                ModelLayers.SKELETON_OUTER_ARMOR, SKELETON_TEXTURE, false);
    }

    /** @return true if the form was drawn and the normal player render must be skipped */
    public static boolean render(Form form, AbstractClientPlayer player, float partialTick, PoseStack poseStack,
                                 MultiBufferSource buffers, int packedLight) {
        float yaw = Mth.lerp(partialTick, player.yRotO, player.getYRot());
        switch (form) {
            case GHOST -> {
                if (ghost == null || !GhostPlayerRenderer.enabled()) {
                    return false;
                }
                ghost.render(player, yaw, partialTick, poseStack, buffers, packedLight);
            }
            case ZOMBIE -> {
                if (zombie == null) {
                    return false;
                }
                zombie.render(player, yaw, partialTick, poseStack, buffers, packedLight);
            }
            case SKELETON -> {
                if (skeleton == null) {
                    return false;
                }
                skeleton.render(player, yaw, partialTick, poseStack, buffers, packedLight);
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    /** @return true if the first-person arm was drawn */
    public static boolean renderArm(Form form, AbstractClientPlayer player, HumanoidArm side, PoseStack poseStack,
                                    MultiBufferSource buffers, int packedLight) {
        switch (form) {
            case GHOST -> {
                if (ghost == null || !GhostPlayerRenderer.enabled()) {
                    return false;
                }
                ghost.renderArm(player, side, poseStack, buffers);
            }
            case ZOMBIE -> {
                if (zombie == null) {
                    return false;
                }
                zombie.renderArm(player, side, poseStack, buffers, packedLight);
            }
            case SKELETON -> {
                if (skeleton == null) {
                    return false;
                }
                skeleton.renderArm(player, side, poseStack, buffers, packedLight);
            }
            default -> {
                return false;
            }
        }
        return true;
    }
}
