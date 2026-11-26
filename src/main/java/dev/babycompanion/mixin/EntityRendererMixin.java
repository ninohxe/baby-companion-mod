package dev.babycompanion.mixin;

import dev.babycompanion.companion.CompanionBrain;
import dev.babycompanion.companion.CompanionManager;
import dev.babycompanion.config.CompanionConfig;
import dev.babycompanion.render.CompanionRenderData;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.DyeColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void babycompanion$extract(Entity entity, EntityRenderState state, float partialTick, CallbackInfo ci) {
		CompanionBrain brain = CompanionManager.brain();
		if (brain == null || entity != brain.mob()) {
			// render states are reused between entities, so always reset
			if (state.getData(CompanionRenderData.KEY) != null) {
				state.setData(CompanionRenderData.KEY, null);
			}
			return;
		}
		int collar = 0;
		if (!CompanionConfig.get().type().hasNativeCollar()) {
			DyeColor color = CompanionManager.collarColor(CompanionConfig.get());
			if (color != null) {
				collar = 0xFF000000 | color.getTextureDiffuseColor();
			}
		}
		state.setData(CompanionRenderData.KEY, new CompanionRenderData(brain.petSquash(partialTick), collar));
	}
}
