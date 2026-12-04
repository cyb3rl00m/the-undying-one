package dev.cyb3rl00m.undying.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/**
 * Draws a player with the vanilla Zombie or Skeleton model, texture and armor layers, while keeping the
 * player's own pose logic (held items, bows, crouching, swimming, elytra) from PlayerRenderer.
 */
public class UndeadPlayerRenderer extends LivingEntityRenderer<AbstractClientPlayer, HumanoidModel<AbstractClientPlayer>> {
    private final ResourceLocation texture;

    public UndeadPlayerRenderer(EntityRendererProvider.Context context, ModelLayerLocation body,
                                ModelLayerLocation innerArmor, ModelLayerLocation outerArmor,
                                ResourceLocation texture, boolean zombie) {
        super(context, new UndeadModel(context.bakeLayer(body), zombie), 0.5F);
        this.texture = texture;
        addLayer(new HumanoidArmorLayer<>(this, new HumanoidModel<>(context.bakeLayer(innerArmor)),
                new HumanoidModel<>(context.bakeLayer(outerArmor)), context.getModelManager()));
        addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
        addLayer(new ElytraLayer<>(this, context.getModelSet()));
        addLayer(new CustomHeadLayer<>(this, context.getModelSet(), context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(AbstractClientPlayer player) {
        return texture;
    }

    @Override
    public void render(AbstractClientPlayer player, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight) {
        setArmPoses(player);
        super.render(player, entityYaw, partialTick, poseStack, buffers, packedLight);
    }

    private void setArmPoses(AbstractClientPlayer player) {
        HumanoidModel<AbstractClientPlayer> model = getModel();
        model.crouching = player.isCrouching();
        HumanoidModel.ArmPose main = armPose(player, InteractionHand.MAIN_HAND);
        HumanoidModel.ArmPose off = armPose(player, InteractionHand.OFF_HAND);
        if (main.isTwoHanded()) {
            off = player.getOffhandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        }
        if (player.getMainArm() == HumanoidArm.RIGHT) {
            model.rightArmPose = main;
            model.leftArmPose = off;
        } else {
            model.rightArmPose = off;
            model.leftArmPose = main;
        }
    }

    /** Same rules as PlayerRenderer#getArmPose. */
    private static HumanoidModel.ArmPose armPose(AbstractClientPlayer player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty()) {
            return HumanoidModel.ArmPose.EMPTY;
        }
        if (player.getUsedItemHand() == hand && player.getUseItemRemainingTicks() > 0) {
            UseAnim anim = stack.getUseAnimation();
            switch (anim) {
                case BLOCK:
                    return HumanoidModel.ArmPose.BLOCK;
                case BOW:
                    return HumanoidModel.ArmPose.BOW_AND_ARROW;
                case SPEAR:
                    return HumanoidModel.ArmPose.THROW_SPEAR;
                case CROSSBOW:
                    return HumanoidModel.ArmPose.CROSSBOW_CHARGE;
                case SPYGLASS:
                    return HumanoidModel.ArmPose.SPYGLASS;
                case TOOT_HORN:
                    return HumanoidModel.ArmPose.TOOT_HORN;
                case BRUSH:
                    return HumanoidModel.ArmPose.BRUSH;
                default:
                    break;
            }
        } else if (!player.swinging && stack.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(stack)) {
            return HumanoidModel.ArmPose.CROSSBOW_HOLD;
        }
        HumanoidModel.ArmPose custom = IClientItemExtensions.of(stack).getArmPose(player, hand, stack);
        return custom != null ? custom : HumanoidModel.ArmPose.ITEM;
    }

    /** Swimming and elytra body rotation, as PlayerRenderer#setupRotations. */
    @Override
    protected void setupRotations(AbstractClientPlayer player, PoseStack poseStack, float ageInTicks, float bodyYaw, float partialTick) {
        float swim = player.getSwimAmount(partialTick);
        super.setupRotations(player, poseStack, ageInTicks, bodyYaw, partialTick);
        if (player.isFallFlying()) {
            float ticks = player.getFallFlyingTicks() + partialTick;
            float strength = Mth.clamp(ticks * ticks / 100.0F, 0.0F, 1.0F);
            if (!player.isAutoSpinAttack()) {
                poseStack.mulPose(Axis.XP.rotationDegrees(strength * (-90.0F - player.getXRot())));
            }
            Vec3 view = player.getViewVector(partialTick);
            Vec3 motion = player.getDeltaMovementLerped(partialTick);
            double motionSq = motion.horizontalDistanceSqr();
            double viewSq = view.horizontalDistanceSqr();
            if (motionSq > 0.0 && viewSq > 0.0) {
                double cos = (motion.x * view.x + motion.z * view.z) / Math.sqrt(motionSq * viewSq);
                double cross = motion.x * view.z - motion.z * view.x;
                poseStack.mulPose(Axis.YP.rotation((float) (Math.signum(cross) * Math.acos(Mth.clamp(cos, -1.0, 1.0)))));
            }
        } else if (swim > 0.0F) {
            float target = player.isInWater() ? -90.0F - player.getXRot() : -90.0F;
            poseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(swim, 0.0F, target)));
            if (player.isVisuallySwimming()) {
                poseStack.translate(0.0F, -1.0F, 0.3F);
            }
        }
    }

    @Override
    protected void scale(AbstractClientPlayer player, PoseStack poseStack, float partialTick) {
        // Player scale, so the mob model matches the player's hitbox and eye height.
        poseStack.scale(0.9375F, 0.9375F, 0.9375F);
    }

    /** First-person arm with the zombie / skeleton texture (mirrors PlayerRenderer#renderHand). */
    public void renderArm(AbstractClientPlayer player, HumanoidArm side, PoseStack poseStack, MultiBufferSource buffers, int light) {
        HumanoidModel<AbstractClientPlayer> model = getModel();
        model.attackTime = 0.0F;
        model.crouching = false;
        model.swimAmount = 0.0F;
        model.leftArmPose = HumanoidModel.ArmPose.EMPTY;
        model.rightArmPose = HumanoidModel.ArmPose.EMPTY;
        model.setupAnim(player, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        ModelPart arm = side == HumanoidArm.LEFT ? model.leftArm : model.rightArm;
        arm.xRot = 0.0F;
        arm.yRot = 0.0F;
        arm.render(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, OverlayTexture.NO_OVERLAY);
    }

    /** Humanoid model on the zombie or skeleton mesh. Zombies hold their empty arms out; skeleton hands sit on thin arms. */
    static final class UndeadModel extends HumanoidModel<AbstractClientPlayer> {
        private final boolean zombie;

        UndeadModel(ModelPart root, boolean zombie) {
            super(root);
            this.zombie = zombie;
        }

        @Override
        public void setupAnim(AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float ageInTicks,
                              float netHeadYaw, float headPitch) {
            super.setupAnim(player, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            if (zombie && leftArmPose == ArmPose.EMPTY && rightArmPose == ArmPose.EMPTY && swimAmount <= 0.0F) {
                AnimationUtils.animateZombieArms(leftArm, rightArm, attackTime > 0.0F, attackTime, ageInTicks);
            }
        }

        @Override
        public void translateToHand(HumanoidArm side, PoseStack poseStack) {
            if (zombie) {
                super.translateToHand(side, poseStack);
                return;
            }
            // Same offset as SkeletonModel: its arms are 2 pixels wide instead of 4.
            float shift = side == HumanoidArm.RIGHT ? 1.0F : -1.0F;
            ModelPart arm = getArm(side);
            arm.x += shift;
            arm.translateAndRotate(poseStack);
            arm.x -= shift;
        }
    }
}
