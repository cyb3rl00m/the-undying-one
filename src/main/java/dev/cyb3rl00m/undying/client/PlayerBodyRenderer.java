package dev.cyb3rl00m.undying.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cyb3rl00m.undying.astral.PlayerBodyEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** The empty body left behind by astral projection, drawn with its owner's skin (wide or slim arms). */
public class PlayerBodyRenderer extends LivingEntityRenderer<PlayerBodyEntity, PlayerModel<PlayerBodyEntity>> {
    private final PlayerModel<PlayerBodyEntity> wide;
    private final PlayerModel<PlayerBodyEntity> slim;

    public PlayerBodyRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        wide = model;
        slim = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        addLayer(new HumanoidArmorLayer<>(this, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), context.getModelManager()));
        addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
        addLayer(new ElytraLayer<>(this, context.getModelSet()));
        addLayer(new CustomHeadLayer<>(this, context.getModelSet(), context.getItemInHandRenderer()));
    }

    @Nullable
    private static PlayerInfo info(PlayerBodyEntity body) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        return connection == null ? null : body.owner().map(connection::getPlayerInfo).orElse(null);
    }

    @Override
    public void render(PlayerBodyEntity body, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight) {
        PlayerInfo info = info(body);
        UUID id = body.owner().orElse(body.getUUID());
        boolean slimArms = "slim".equals(info != null ? info.getModelName() : DefaultPlayerSkin.getSkinModelName(id));
        model = slimArms ? slim : wide;
        model.rightArmPose = body.getMainHandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        model.leftArmPose = body.getOffhandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        super.render(body, entityYaw, partialTick, poseStack, buffers, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(PlayerBodyEntity body) {
        PlayerInfo info = info(body);
        return info != null ? info.getSkinLocation() : DefaultPlayerSkin.getDefaultSkin(body.owner().orElse(body.getUUID()));
    }

    @Override
    protected void scale(PlayerBodyEntity body, PoseStack poseStack, float partialTick) {
        poseStack.scale(0.9375F, 0.9375F, 0.9375F);
    }
}
