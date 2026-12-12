package dev.babycompanion.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * The little cushion bed the companion pops up for itself (see {@code WorldProps}).
 */
public final class CushionRenderer {
	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("baby-companion", "textures/entity/collar.png");
	/** Size of the model in pixels (before scaling to the animal). */
	private static final float SIZE = 12.0F;
	private static final float BASE_HEIGHT = 2.0F;

	private static ModelPart base;
	private static ModelPart rim;

	private CushionRenderer() {
	}

	private static void build() {
		if (base != null) {
			return;
		}
		// y points up here (not flipped like entity models)
		MeshDefinition baseMesh = new MeshDefinition();
		baseMesh.getRoot().addOrReplaceChild("base", CubeListBuilder.create().texOffs(0, 0)
				.addBox(-6.0F, 0.0F, -6.0F, 12.0F, BASE_HEIGHT, 12.0F), PartPose.ZERO);
		base = LayerDefinition.create(baseMesh, 16, 16).bakeRoot().getChild("base");

		MeshDefinition rimMesh = new MeshDefinition();
		rimMesh.getRoot().addOrReplaceChild("rim", CubeListBuilder.create().texOffs(0, 0)
				.addBox(-6.5F, 0.0F, -6.5F, 13.0F, 3.5F, 1.5F)
				.addBox(-6.5F, 0.0F, 5.0F, 13.0F, 3.5F, 1.5F)
				.addBox(-6.5F, 0.0F, -5.0F, 1.5F, 3.5F, 10.0F)
				.addBox(5.0F, 0.0F, -5.0F, 1.5F, 3.5F, 10.0F), PartPose.ZERO);
		rim = LayerDefinition.create(rimMesh, 16, 16).bakeRoot().getChild("rim");
	}

	/** Scale of the cushion model for the given width in blocks, including the pop-up animation. */
	private static float scale(float progress, float size) {
		return size / (SIZE / 16.0F) * easeOutBack(progress);
	}

	/**
	 * @param progress pop-up animation 0..1
	 * @param alpha    1 = solid, lower while fading out
	 */
	public static void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, float progress, float alpha, float size, int color) {
		build();
		float s = scale(progress, size);
		poseStack.pushPose();
		poseStack.scale(s, s, s);
		int a = Math.round(Math.clamp(alpha, 0.0F, 1.0F) * 255.0F) << 24;
		int soft = mix(color, 0xFFFFFFFF, 0.55F) & 0xFFFFFF | a; // lighter inside
		int rimColor = color & 0xFFFFFF | a;
		var type = alpha < 1.0F ? RenderTypes.entityTranslucent(TEXTURE) : RenderTypes.entityCutout(TEXTURE);
		collector.submitModelPart(base, poseStack, type, light, OverlayTexture.NO_OVERLAY, null, soft);
		collector.submitModelPart(rim, poseStack, type, light, OverlayTexture.NO_OVERLAY, null, rimColor);
		poseStack.popPose();
	}

	private static int mix(int a, int b, float t) {
		int r = (int) Mth.lerp(t, (a >> 16) & 0xFF, (b >> 16) & 0xFF);
		int g = (int) Mth.lerp(t, (a >> 8) & 0xFF, (b >> 8) & 0xFF);
		int bl = (int) Mth.lerp(t, a & 0xFF, b & 0xFF);
		return 0xFF000000 | r << 16 | g << 8 | bl;
	}

	private static float easeOutBack(float t) {
		float c1 = 1.70158F;
		float c3 = c1 + 1.0F;
		float x = t - 1.0F;
		return 1.0F + c3 * x * x * x + c1 * x * x;
	}
}
