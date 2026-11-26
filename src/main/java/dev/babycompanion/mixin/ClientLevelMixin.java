package dev.babycompanion.mixin;

import com.google.common.collect.Iterables;
import dev.babycompanion.companion.CompanionManager;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Hands the companion to the renderer. It is not part of the level's real entity storage, so no other code (and no
 * server packet) ever sees it, but it is drawn like any other mob - including resource pack textures.
 */
@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
	@Inject(method = "entitiesForRendering", at = @At("RETURN"), cancellable = true)
	private void babycompanion$addCompanion(CallbackInfoReturnable<Iterable<Entity>> cir) {
		Mob companion = CompanionManager.entity();
		if (companion != null && companion.level() == (Object) this) {
			cir.setReturnValue(Iterables.concat(cir.getReturnValue(), List.of(companion)));
		}
	}
}
