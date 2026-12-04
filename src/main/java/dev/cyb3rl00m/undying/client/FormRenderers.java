package dev.cyb3rl00m.undying.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cyb3rl00m.undying.api.Form;
import dev.cyb3rl00m.undying.data.UndyingData;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** Holds the three form renderers; rebuilt on every resource reload. */
public final class FormRenderers {
    private static GhostPlayerRenderer ghost;
    private static UndeadPlayerRenderer zombie;
    private static UndeadPlayerRenderer skeleton;
    /** The exact creature that was possessed, by entity type id. */
    private static final Map<ResourceLocation, UndeadPlayerRenderer> VARIANTS = new HashMap<>();

    private FormRenderers() {
    }

    public static void build(EntityRendererProvider.Context context) {
        ghost = new GhostPlayerRenderer(context);
        VARIANTS.clear();
        zombie = variant(context, EntityType.ZOMBIE, ModelLayers.ZOMBIE, ModelLayers.ZOMBIE_INNER_ARMOR,
                ModelLayers.ZOMBIE_OUTER_ARMOR, "zombie/zombie", true);
        variant(context, EntityType.HUSK, ModelLayers.HUSK, ModelLayers.HUSK_INNER_ARMOR,
                ModelLayers.HUSK_OUTER_ARMOR, "zombie/husk", true);
        variant(context, EntityType.DROWNED, ModelLayers.DROWNED, ModelLayers.DROWNED_INNER_ARMOR,
                ModelLayers.DROWNED_OUTER_ARMOR, "zombie/drowned", true);
        variant(context, EntityType.ZOMBIE_VILLAGER, ModelLayers.ZOMBIE_VILLAGER, ModelLayers.ZOMBIE_VILLAGER_INNER_ARMOR,
                ModelLayers.ZOMBIE_VILLAGER_OUTER_ARMOR, "zombie_villager/zombie_villager", true);
        skeleton = variant(context, EntityType.SKELETON, ModelLayers.SKELETON, ModelLayers.SKELETON_INNER_ARMOR,
                ModelLayers.SKELETON_OUTER_ARMOR, "skeleton/skeleton", false);
        variant(context, EntityType.STRAY, ModelLayers.STRAY, ModelLayers.STRAY_INNER_ARMOR,
                ModelLayers.STRAY_OUTER_ARMOR, "skeleton/stray", false);
    }

    private static UndeadPlayerRenderer variant(EntityRendererProvider.Context context, EntityType<?> type, ModelLayerLocation body,
                                                ModelLayerLocation inner, ModelLayerLocation outer, String texture, boolean zombieArms) {
        UndeadPlayerRenderer renderer = new UndeadPlayerRenderer(context, body, inner, outer,
                new ResourceLocation("textures/entity/" + texture + ".png"), zombieArms);
        VARIANTS.put(EntityType.getKey(type), renderer);
        return renderer;
    }

    @Nullable
    private static UndeadPlayerRenderer undead(Form form, AbstractClientPlayer player) {
        ResourceLocation possessed = UndyingData.get(player).map(UndyingData::possessed).orElse(null);
        UndeadPlayerRenderer exact = possessed == null ? null : VARIANTS.get(possessed);
        if (exact != null) {
            return exact;
        }
        return form == Form.ZOMBIE ? zombie : skeleton;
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
            case ZOMBIE, SKELETON -> {
                UndeadPlayerRenderer renderer = undead(form, player);
                if (renderer == null) {
                    return false;
                }
                renderer.render(player, yaw, partialTick, poseStack, buffers, packedLight);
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
            case ZOMBIE, SKELETON -> {
                UndeadPlayerRenderer renderer = undead(form, player);
                if (renderer == null) {
                    return false;
                }
                renderer.renderArm(player, side, poseStack, buffers, packedLight);
            }
            default -> {
                return false;
            }
        }
        return true;
    }
}
