package dev.babycompanion.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.babycompanion.companion.SleepZs;
import dev.babycompanion.companion.WorldProps;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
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
	private static final Identifier BALL_TEXTURE = Identifier.fromNamespaceAndPath("baby-companion", "textures/entity/ball.png");
	private static ModelPart ballCube;

	private PropRenderer() {
	}

	public static void collectSubmits(LevelSubmitContext context) {
		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		if (level == null) {
			return;
		}
		WorldProps.Cushion cushion = WorldProps.cushion();
		WorldProps.Ball ball = WorldProps.ball();
		if (cushion == null && ball == null && SleepZs.all().isEmpty()) {
			return;
		}
		float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		Vec3 camera = context.levelState().cameraRenderState.pos;
		PoseStack poseStack = context.poseStack();
		SubmitNodeCollector collector = context.submitNodeCollector();

		if (cushion != null) {
			float grow = cushion.grow(partialTick);
			if (grow > 0.0F) {
				// pops up with a bounce, fades out when it goes away
				boolean fading = cushion.isFadingOut();
				poseStack.pushPose();
				poseStack.translate(cushion.pos.x - camera.x, cushion.pos.y - camera.y, cushion.pos.z - camera.z);
				poseStack.rotateDegrees(Axis.YP, -cushion.yaw);
				CushionRenderer.submit(poseStack, collector, light(level, WorldProps.lightPos(cushion.pos)), fading ? 1.0F : grow,
						fading ? grow : 1.0F, cushion.size, cushion.color);
				poseStack.popPose();
			}
		}

		if (ball != null) {
			float grow = ball.grow(partialTick);
			if (grow > 0.0F) {
				buildBall();
				boolean fading = ball.isFadingOut();
				float scale = fading ? 1.0F : grow;
				int alpha = Math.round((fading ? grow : 1.0F) * 255.0F) << 24;
				Vec3 pos = ball.renderPos(partialTick);
				poseStack.pushPose();
				poseStack.translate(pos.x - camera.x, pos.y + WorldProps.Ball.RADIUS - camera.y, pos.z - camera.z);
				poseStack.rotateDegrees(Axis.XP, Mth.lerp(partialTick, ball.rollXO, ball.rollX) * Mth.RAD_TO_DEG);
				poseStack.rotateDegrees(Axis.ZP, Mth.lerp(partialTick, ball.rollZO, ball.rollZ) * Mth.RAD_TO_DEG);
				poseStack.scale(scale, scale, scale);
				int light = light(level, WorldProps.lightPos(pos));
				var type = fading ? RenderTypes.entityTranslucent(BALL_TEXTURE) : RenderTypes.entityCutout(BALL_TEXTURE);
				collector.submitModelPart(ballCube, poseStack, type, light, OverlayTexture.NO_OVERLAY, null, ball.color & 0xFFFFFF | alpha);
				poseStack.popPose();
			}
		}

		if (!SleepZs.all().isEmpty()) {
			submitZs(level, context.levelState().cameraRenderState, camera, poseStack, collector, partialTick);
		}
	}

	private static final FormattedCharSequence BIG_Z = Component.literal("Z").getVisualOrderText();
	private static final FormattedCharSequence SMALL_Z = Component.literal("z").getVisualOrderText();

	/** The sleeping "z z z": always facing the camera, like name tags. */
	private static void submitZs(ClientLevel level, CameraRenderState cameraState, Vec3 camera, PoseStack poseStack, SubmitNodeCollector collector,
			float partialTick) {
		Font font = Minecraft.getInstance().font;
		for (SleepZs.Z z : SleepZs.all()) {
			float alpha = z.alpha(partialTick);
			int a = Math.round(alpha * 255.0F);
			if (a < 8) {
				continue; // fully transparent text would be discarded anyway
			}
			Vec3 pos = z.position(partialTick);
			float s = 0.025F * z.scale(partialTick);
			FormattedCharSequence text = z.big ? BIG_Z : SMALL_Z;
			poseStack.pushPose();
			poseStack.translate(pos.x - camera.x, pos.y - camera.y, pos.z - camera.z);
			poseStack.rotateDegrees(Axis.YP, 180.0F - cameraState.yRot);
			poseStack.rotateDegrees(Axis.XP, -cameraState.xRot);
			poseStack.scale(s, -s, s);
			int light = light(level, BlockPos.containing(pos));
			collector.submitText(poseStack, -font.width(text) / 2.0F, -4.0F, text, false, Font.DisplayMode.NORMAL, light,
					a << 24 | 0xE6ECFF, 0, 0);
			poseStack.popPose();
		}
	}

	private static int light(ClientLevel level, BlockPos pos) {
		return LightCoordsUtil.pack(level.getBrightness(LightLayer.BLOCK, pos), level.getBrightness(LightLayer.SKY, pos));
	}

	/** A simple, Minecraft-style cube "ball" (5 pixels), with a darker pixel border from the texture. */
	private static void buildBall() {
		if (ballCube != null) {
			return;
		}
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("cube", CubeListBuilder.create().texOffs(0, 0)
				.addBox(-2.5F, -2.5F, -2.5F, 5.0F, 5.0F, 5.0F), PartPose.ZERO);
		ballCube = LayerDefinition.create(mesh, 20, 10).bakeRoot().getChild("cube");
	}
}
