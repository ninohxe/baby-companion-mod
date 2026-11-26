package dev.babycompanion.mixin;

import dev.babycompanion.companion.PetHandler;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
	@Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
	private void babycompanion$kickBall(CallbackInfoReturnable<Boolean> cir) {
		if (PetHandler.tryKickBall((Minecraft) (Object) this)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
	private void babycompanion$petInsteadOfUse(CallbackInfo ci) {
		if (PetHandler.tryPet((Minecraft) (Object) this)) {
			ci.cancel();
		}
	}
}
