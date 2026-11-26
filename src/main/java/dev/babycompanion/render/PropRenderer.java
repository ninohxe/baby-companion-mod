package dev.babycompanion.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.babycompanion.companion.WorldProps;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;

/** Draws the cushion bed and the ball, which live in the world independent of the companion. */
public final class PropRenderer {
	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("baby-companion", "textures/entity/collar.png");
	private static ModelPart ballBody;
	private static ModelPart ballStripe;

	private PropRenderer() {
	}

	public static void collectSubmits(LevelRenderContext context) {
		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		if (level == null) {
			return;
		}
		WorldProps.Cushion cushion = WorldProps.cushion();
		WorldProps.Ball ball = WorldProps.ball();
		if (cushion == null && ball == null) {
			return;
		}
		float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		Vec3 camera = context.levelState().cameraRenderState.pos;
		PoseStack poseStack = context.poseStack();
		SubmitNodeCollector collector = context.submitNodeCollector();

		if (cushion != null) {
			float grow = cushion.grow(partialTick);
			if (grow > 0.0F) {
				poseStack.pushPose();
				poseStack.translate(cushion.pos.x - camera.x, cushion.pos.y - camera.y, cushion.pos.z - camera.z);
				poseStack.rotateDegrees(Axis.YP, -cushion.yaw);
				CushionRenderer.submit(poseStack, collector, light(level, WorldProps.lightPos(cushion.pos)), grow, cushion.size, cushion.color);
				poseStack.popPose();
			}
		}

		if (ball != null) {
			float grow = ball.grow(partialTick);
			if (grow > 0.0F) {
				buildBall();
				Vec3 pos = ball.renderPos(partialTick);
				poseStack.pushPose();
				poseStack.translate(pos.x - camera.x, pos.y + WorldProps.Ball.RADIUS - camera.y, pos.z - camera.z);
				poseStack.rotateDegrees(Axis.XP, Mth.lerp(partialTick, ball.rollXO, ball.rollX) * Mth.RAD_TO_DEG);
				poseStack.rotateDegrees(Axis.ZP, Mth.lerp(partialTick, ball.rollZO, ball.rollZ) * Mth.RAD_TO_DEG);
				poseStack.scale(grow, grow, grow);
				int light = light(level, WorldProps.lightPos(pos));
				collector.submitModelPart(ballBody, poseStack, RenderTypes.entityCutout(TEXTURE), light, OverlayTexture.NO_OVERLAY, null, ball.color);
				collector.submitModelPart(ballStripe, poseStack, RenderTypes.entityCutout(TEXTURE), light, OverlayTexture.NO_OVERLAY, null, 0xFFFFFFFF);
				poseStack.popPose();
			}
		}
	}

	private static int light(ClientLevel level, BlockPos pos) {
		return LightCoordsUtil.pack(level.getBrightness(LightLayer.BLOCK, pos), level.getBrightness(LightLayer.SKY, pos));
	}

	/** A round-ish ball (about 5 pixels) made of a few boxes, with a white stripe. */
	private static void buildBall() {
		if (ballBody != null) {
			return;
		}
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0)
				.addBox(-2.0F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F)
				.addBox(-2.5F, -1.5F, -1.5F, 5.0F, 3.0F, 3.0F)
				.addBox(-1.5F, -2.5F, -1.5F, 3.0F, 5.0F, 3.0F)
				.addBox(-1.5F, -1.5F, -2.5F, 3.0F, 3.0F, 5.0F), PartPose.ZERO);
		ballBody = LayerDefinition.create(mesh, 16, 16).bakeRoot().getChild("body");
		MeshDefinition stripe = new MeshDefinition();
		stripe.getRoot().addOrReplaceChild("stripe", CubeListBuilder.create().texOffs(0, 0)
				.addBox(-2.6F, -0.5F, -1.6F, 5.2F, 1.0F, 3.2F)
				.addBox(-1.6F, -0.5F, -2.6F, 3.2F, 1.0F, 5.2F)
				.addBox(-2.1F, -0.5F, -2.1F, 4.2F, 1.0F, 4.2F), PartPose.ZERO);
		ballStripe = LayerDefinition.create(stripe, 16, 16).bakeRoot().getChild("stripe");
	}
}
