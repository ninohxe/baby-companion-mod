package dev.babycompanion.mixin;

import dev.babycompanion.render.VanillaTextures;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** While the companion is drawn with the vanilla look, its entity textures are swapped for the vanilla copies. */
@Mixin(RenderTypes.class)
public abstract class RenderTypesMixin {
	@ModifyVariable(
			method = {"entitySolid", "entityCutoutCull", "entityCutout", "entityCutoutZOffset", "entityTranslucent", "entityTranslucentCull"},
			at = @At("HEAD"), argsOnly = true, require = 0)
	private static Identifier babycompanion$vanillaTexture(Identifier texture) {
		return VanillaTextures.active ? VanillaTextures.map(texture) : texture;
	}
}
