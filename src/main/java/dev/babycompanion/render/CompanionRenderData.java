package dev.babycompanion.render;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;

/**
 * Extra data attached to the companion's render state while it is extracted, read again by the layers when drawing.
 *
 * @param squash      0..1 strength of the petting squash animation
 * @param collarColor ARGB colour of the custom collar, or 0 for none
 */
public record CompanionRenderData(float squash, int collarColor) {
	public static final RenderStateDataKey<CompanionRenderData> KEY = RenderStateDataKey.create(() -> "baby-companion data");
}
