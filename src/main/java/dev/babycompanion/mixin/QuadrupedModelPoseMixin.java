package dev.babycompanion.mixin;

import dev.babycompanion.render.CompanionModelPoses;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.model.QuadrupedModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies our own resting poses after the vanilla animation. */
@Mixin(QuadrupedModel.class)
public abstract class QuadrupedModelPoseMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)V", at = @At("TAIL"))
	private void babycompanion$pose(LivingEntityRenderState state, CallbackInfo ci) {
		CompanionModelPoses.apply((Model<?>) (Object) this, state);
	}
}
