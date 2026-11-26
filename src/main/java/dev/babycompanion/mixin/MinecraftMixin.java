package dev.babycompanion.mixin;

import dev.babycompanion.companion.PetHandler;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
	@Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
	private void babycompanion$petInsteadOfUse(CallbackInfo ci) {
		if (PetHandler.tryPet((Minecraft) (Object) this)) {
			ci.cancel();
		}
	}
}
