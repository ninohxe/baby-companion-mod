package dev.babycompanion.mixin;

import dev.babycompanion.render.CompanionRenderData;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void babycompanion$extract(Entity entity, EntityRenderState state, float partialTick, CallbackInfo ci) {
		CompanionRenderData data = CompanionRenderData.create(entity, partialTick);
		if (data != null) {
			state.setData(CompanionRenderData.KEY, data);
			if (data.heldPosition() != null) {
				// follow the camera every frame while carried, not only every tick
				state.x = data.heldPosition().x;
				state.y = data.heldPosition().y;
				state.z = data.heldPosition().z;
			}
		}
	}
}
