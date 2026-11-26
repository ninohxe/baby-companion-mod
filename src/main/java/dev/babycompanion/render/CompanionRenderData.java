package dev.babycompanion.render;

import dev.babycompanion.companion.CompanionBrain;
import dev.babycompanion.companion.CompanionManager;
import dev.babycompanion.config.CompanionConfig;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.DyeColor;
import org.jspecify.annotations.Nullable;

/**
 * Extra data attached to the companion's render state while it is extracted, read again when drawing.
 *
 * @param squash      0..1 strength of the petting squash animation
 * @param collarColor ARGB colour of the custom collar, or 0 for none
 */
public record CompanionRenderData(float squash, int collarColor) {
	public static final RenderStateDataKey<CompanionRenderData> KEY = RenderStateDataKey.create(() -> "baby-companion data");

	/** Returns data for the companion (or the preview in the config screen), null for every other entity. */
	public static @Nullable CompanionRenderData create(Entity entity, float partialTick) {
		CompanionConfig config;
		float squash = 0.0F;
		CompanionBrain brain = CompanionManager.brain();
		if (brain != null && entity == brain.mob()) {
			config = CompanionConfig.get();
			squash = brain.petSquash(partialTick);
		} else if (entity == CompanionManager.previewEntity()) {
			config = CompanionManager.previewConfig();
		} else {
			return null;
		}
		if (config == null) {
			return null;
		}
		int collar = 0;
		if (!config.type().hasNativeCollar()) {
			DyeColor color = CompanionManager.collarColor(config);
			if (color != null) {
				collar = 0xFF000000 | color.getTextureDiffuseColor();
			}
		}
		return new CompanionRenderData(squash, collar);
	}
}
