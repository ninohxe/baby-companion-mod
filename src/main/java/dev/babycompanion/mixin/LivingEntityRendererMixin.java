package dev.babycompanion.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.babycompanion.render.CompanionModelPoses;
import dev.babycompanion.render.CompanionRenderData;
import dev.babycompanion.render.CushionRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cushion bed, petting squash and lowering the body for our own resting poses. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
	private static final String SUBMIT = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V";

	@Inject(method = SUBMIT, at = @At("HEAD"))
	private void babycompanion$cushion(LivingEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
		CompanionRenderData data = state.getData(CompanionRenderData.KEY);
		if (data != null && data.cushion() > 0.0F) {
			poseStack.pushPose();
			poseStack.rotateDegrees(Axis.YP, 180.0F - state.bodyRot);
			CushionRenderer.submit(poseStack, collector, state.lightCoords, data.cushion(), state.boundingBoxWidth, data.cushionColor());
			poseStack.popPose();
		}
	}

	@Inject(method = SUBMIT, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0, shift = At.Shift.AFTER))
	private void babycompanion$onCushion(LivingEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
		CompanionRenderData data = state.getData(CompanionRenderData.KEY);
		if (data != null && data.cushion() > 0.0F) {
			poseStack.translate(0.0F, CushionRenderer.topHeight(data.cushion(), state.boundingBoxWidth), 0.0F);
		}
	}

	@Inject(
			method = SUBMIT,
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;scale(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V",
					shift = At.Shift.AFTER
			)
	)
	private void babycompanion$squash(LivingEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
		CompanionRenderData data = state.getData(CompanionRenderData.KEY);
		if (data == null) {
			return;
		}
		// y is flipped at this point (down is positive) and the origin is still at the feet
		float lower = CompanionModelPoses.lowering(data);
		if (lower > 0.0F) {
			poseStack.translate(0.0F, lower / 16.0F, 0.0F);
		}
		if (data.squash() > 0.0F) {
			float s = data.squash();
			poseStack.scale(1.0F + 0.18F * s, 1.0F - 0.28F * s, 1.0F + 0.18F * s);
		}
	}
}
