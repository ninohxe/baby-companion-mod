package dev.babycompanion.mixin;

import dev.babycompanion.render.CompanionModelPoses;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.entity.state.RabbitRenderState;
import net.minecraft.client.model.animal.rabbit.RabbitModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies our own resting poses after the vanilla animation. */
@Mixin(RabbitModel.class)
public abstract class RabbitModelPoseMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/RabbitRenderState;)V", at = @At("TAIL"))
	private void babycompanion$pose(RabbitRenderState state, CallbackInfo ci) {
		CompanionModelPoses.apply((Model<?>) (Object) this, state);
	}
}
