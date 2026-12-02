package dev.babycompanion.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.babycompanion.companion.CompanionManager;
import dev.babycompanion.render.reindeer.ReindeerRenderState;
import dev.babycompanion.render.reindeer.ReindeerRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The reindeer companion is a goat underneath: draw it with our own reindeer renderer instead. */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
	@Inject(method = "onResourceManagerReload", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/entity/EntityRenderers;createEntityRenderers(Lnet/minecraft/client/renderer/entity/EntityRendererProvider$Context;)Ljava/util/Map;"))
	private void babycompanion$createReindeerRenderer(CallbackInfo ci, @Local EntityRendererProvider.Context context) {
		new ReindeerRenderer(context);
	}

	@SuppressWarnings({"rawtypes", "unchecked"})
	@Inject(method = "getRenderer(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/client/renderer/entity/EntityRenderer;", at = @At("HEAD"),
			cancellable = true)
	private void babycompanion$reindeerForEntity(Entity entity, CallbackInfoReturnable cir) {
		ReindeerRenderer reindeer = ReindeerRenderer.instance();
		if (reindeer != null && entity.getId() < 0 && CompanionManager.isReindeer(entity)) {
			cir.setReturnValue(reindeer);
		}
	}

	@SuppressWarnings({"rawtypes", "unchecked"})
	@Inject(method = "getRenderer(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;)Lnet/minecraft/client/renderer/entity/EntityRenderer;",
			at = @At("HEAD"), cancellable = true)
	private void babycompanion$reindeerForState(EntityRenderState state, CallbackInfoReturnable cir) {
		ReindeerRenderer reindeer = ReindeerRenderer.instance();
		if (reindeer != null && state instanceof ReindeerRenderState) {
			cir.setReturnValue(reindeer);
		}
	}
}
