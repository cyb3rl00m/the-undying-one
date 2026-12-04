package dev.cyb3rl00m.undying.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.cyb3rl00m.undying.UndyingOne;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/**
 * The Ice and Fire ghost, rebuilt on vanilla model parts so it can be worn by a player and needs no
 * Citadel or Ice and Fire classes at runtime. Box sizes, texture offsets, pivots and the idle / attack
 * animation are taken from Ice and Fire 1.20.1 (ModelGhost, LGPL-3.0, by Alexthe666 et al.), so the
 * model lines up exactly with Ice and Fire's own 128x64 ghost textures.
 */
public class GhostModel extends EntityModel<AbstractClientPlayer> implements ArmedModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(UndyingOne.MODID, "ghost"), "main");
    /** Ice and Fire draws ghosts at packed light 240: they glow regardless of surroundings. */
    private static final int GHOST_LIGHT = 240;
    private static final float DEG = Mth.DEG_TO_RAD;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart armRight;
    private final ModelPart armLeft;
    private final ModelPart legRight;
    private final ModelPart legLeft;
    /** Set by the renderer every frame (pulsing at night, steady and fainter by day). */
    public float alpha = 1.0F;

    public GhostModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.jaw = head.getChild("mask").getChild("jaw");
        this.armRight = body.getChild("arm_right");
        this.armLeft = body.getChild("arm_left");
        this.legRight = body.getChild("leg_right");
        this.legLeft = body.getChild("leg_left");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F), PartPose.ZERO);

        PartDefinition head = body.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.ZERO);
        head.addOrReplaceChild("hood",
                CubeListBuilder.create().texOffs(60, 0).addBox(-4.5F, -8.6F, -4.5F, 9.0F, 9.0F, 9.0F), PartPose.ZERO);
        PartDefinition mask = head.addOrReplaceChild("mask",
                CubeListBuilder.create().texOffs(40, 8).addBox(-4.0F, -8.6F, -4.4F, 8.0F, 8.0F, 0.0F), PartPose.ZERO);
        mask.addOrReplaceChild("jaw",
                CubeListBuilder.create().texOffs(98, 8).addBox(-2.0F, 0.0F, -4.5F, 4.0F, 2.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, -1.4F, 0.2F, 0.13665928F, 0.0F, 0.0F));

        PartDefinition armRight = body.addOrReplaceChild("arm_right",
                CubeListBuilder.create().texOffs(40, 16).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 12.0F, 2.0F),
                PartPose.offsetAndRotation(-5.0F, 2.0F, 0.0F, -1.4570009F, -0.10000737F, 0.10000737F));
        armRight.addOrReplaceChild("sleeve_right",
                CubeListBuilder.create().texOffs(33, 35).addBox(-2.2F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F),
                PartPose.offset(0.0F, -0.1F, 0.0F));
        PartDefinition armLeft = body.addOrReplaceChild("arm_left",
                CubeListBuilder.create().texOffs(40, 16).mirror().addBox(-1.0F, -2.0F, -1.0F, 2.0F, 12.0F, 2.0F),
                PartPose.offsetAndRotation(5.0F, 2.0F, 0.0F, -1.4570009F, 0.10000737F, -0.10000737F));
        armLeft.addOrReplaceChild("sleeve_left",
                CubeListBuilder.create().texOffs(33, 35).mirror().addBox(-1.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F),
                PartPose.offset(0.0F, -0.1F, 0.0F));

        PartDefinition legRight = body.addOrReplaceChild("leg_right",
                CubeListBuilder.create().texOffs(0, 16).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 12.0F, 2.0F),
                PartPose.offset(-2.3F, 12.0F, 0.1F));
        legRight.addOrReplaceChild("robe_lower_right",
                CubeListBuilder.create().texOffs(48, 35).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.ZERO);
        PartDefinition legLeft = body.addOrReplaceChild("leg_left",
                CubeListBuilder.create().texOffs(0, 16).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 12.0F, 2.0F),
                PartPose.offset(2.2F, 12.0F, 0.1F));
        legLeft.addOrReplaceChild("robe_lower_left",
                CubeListBuilder.create().texOffs(48, 35).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.ZERO);

        body.addOrReplaceChild("robe",
                CubeListBuilder.create().texOffs(4, 34).addBox(-4.5F, 0.0F, -2.5F, 9.0F, 12.0F, 5.0F),
                PartPose.offset(0.0F, 0.1F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.yRot += netHeadYaw * DEG;
        head.xRot += headPitch * DEG;

        // Lean into movement (Ice and Fire: up to 20 degrees).
        float lean = Mth.clamp(limbSwingAmount - 1.29F * DEG, 0.0F, 20.0F * DEG);
        body.xRot = lean;
        head.xRot -= lean;
        armRight.xRot -= lean;
        armLeft.xRot -= lean;

        // Idle sway, same speeds and amplitudes as Ice and Fire's ghost.
        jaw.xRot += swing(0.1F, 0.125F, false, 0.0F, 0.1F, ageInTicks, 1.0F);
        armRight.xRot += swing(0.075F, 0.1F, false, 2.0F, 0.0F, ageInTicks, 1.0F);
        armLeft.xRot += swing(0.075F, 0.1F, true, 2.0F, 0.0F, ageInTicks, 1.0F);
        legLeft.xRot += swing(0.075F, 0.1F, false, 2.0F, 0.2F, ageInTicks, 1.0F);
        legRight.xRot += swing(0.075F, 0.1F, false, 2.0F, 0.2F, ageInTicks, 1.0F);
        body.zRot += swing(0.05F, 0.025F, true, 3.0F, 0.0F, ageInTicks, 1.0F);
        body.y += bob(0.025F, 1.025F, ageInTicks, 1.0F);
        body.y += bob(0.45F, 2.1F, limbSwing, limbSwingAmount);

        // Ice and Fire's "hit" pose (arms thrown overhead, jaw open), driven by the attack swing.
        if (attackTime > 0.0F) {
            float s = Mth.sin(attackTime * Mth.PI);
            head.xRot -= 20.0F * DEG * s;
            jaw.xRot = Mth.lerp(s, jaw.xRot, 70.0F * DEG);
            armRight.xRot = Mth.lerp(s, armRight.xRot, -180.0F * DEG);
            armRight.zRot = Mth.lerp(s, armRight.zRot, -30.0F * DEG);
            armLeft.xRot = Mth.lerp(s, armLeft.xRot, -180.0F * DEG);
            armLeft.zRot = Mth.lerp(s, armLeft.zRot, 30.0F * DEG);
        }
    }

    /** Citadel's walk/flap rotation formula. */
    private static float swing(float speed, float degree, boolean invert, float offset, float weight, float f, float f1) {
        float rotation = Mth.cos(f * speed + offset) * degree * f1 + weight * f1;
        return invert ? -rotation : rotation;
    }

    /** Citadel's bob formula (vertical float). */
    private static float bob(float speed, float degree, float f, float f1) {
        return Mth.sin(f * speed) * f1 * degree - f1 * degree;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay,
                               float red, float green, float blue, float alphaIn) {
        root.render(poseStack, buffer, GHOST_LIGHT, packedOverlay, red, green, blue, alphaIn * alpha);
    }

    @Override
    public void translateToHand(HumanoidArm side, PoseStack poseStack) {
        root.translateAndRotate(poseStack);
        body.translateAndRotate(poseStack);
        (side == HumanoidArm.LEFT ? armLeft : armRight).translateAndRotate(poseStack);
    }

    /** First-person ghost arm: the sleeve and bony hand, hanging straight like a vanilla arm. */
    public void renderFirstPersonArm(HumanoidArm side, PoseStack poseStack, VertexConsumer buffer) {
        ModelPart arm = side == HumanoidArm.LEFT ? armLeft : armRight;
        arm.getAllParts().forEach(ModelPart::resetPose);
        arm.xRot = 0.0F;
        arm.yRot = 0.0F;
        arm.zRot = 0.0F;
        arm.render(poseStack, buffer, GHOST_LIGHT, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, alpha);
    }
}
