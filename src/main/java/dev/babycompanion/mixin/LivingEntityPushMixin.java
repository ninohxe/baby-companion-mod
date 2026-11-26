package dev.babycompanion.mixin;

import dev.babycompanion.companion.CompanionManager;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The companion must never push you (vanilla mobs push the local player on the client). */
@Mixin(LivingEntity.class)
public abstract class LivingEntityPushMixin {
	@Inject(method = "pushEntities", at = @At("HEAD"), cancellable = true)
	private void babycompanion$noPushing(CallbackInfo ci) {
		Object self = this;
		if (CompanionManager.isCompanion((LivingEntity) self) || self == CompanionManager.previewEntity()) {
			ci.cancel();
		}
	}
}
