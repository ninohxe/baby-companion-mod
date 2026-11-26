package dev.babycompanion.mixin;

import dev.babycompanion.render.CompanionModelPoses;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.entity.state.ChickenRenderState;
import net.minecraft.client.model.animal.chicken.ChickenModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies our own resting poses after the vanilla animation. */
@Mixin(ChickenModel.class)
public abstract class ChickenModelPoseMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/ChickenRenderState;)V", at = @At("TAIL"))
	private void babycompanion$pose(ChickenRenderState state, CallbackInfo ci) {
		CompanionModelPoses.apply((Model<?>) (Object) this, state);
	}
}
