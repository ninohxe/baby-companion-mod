package dev.babycompanion.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;

/**
 * A simple coloured collar for animals that have none in vanilla. It is a thin band attached to the head (or the
 * body for the chick), so it follows head movement. The sizes are tuned to the vanilla baby models.
 */
public final class CollarLayer<S extends LivingEntityRenderState, M extends EntityModel<? super S>> extends RenderLayer<S, M> {
	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("baby-companion", "textures/entity/collar.png");

	/**
	 * @param path names of the model parts from the root to the part the collar is attached to
	 * @param box  x, y, z, width, height, depth of the band in that part's coordinates (pixels)
	 */
	private record Spec(String[] path, float[] box) {
	}

	private static final Map<String, Spec> SPECS = Map.of(
			"pig", new Spec(new String[]{"head"}, new float[]{-3.8F, -5.3F, -2.7F, 7.6F, 6.6F, 1.0F}),
			"sheep", new Spec(new String[]{"head"}, new float[]{-3.4F, -5.4F, -1.9F, 6.8F, 6.8F, 1.0F}),
			"panda", new Spec(new String[]{"head"}, new float[]{-3.8F, -3.3F, -1.2F, 7.6F, 6.6F, 1.0F}),
			"fox", new Spec(new String[]{"head"}, new float[]{-3.3F, -2.4F, -1.5F, 6.6F, 5.6F, 1.0F}),
			"rabbit", new Spec(new String[]{"body", "head"}, new float[]{-2.8F, -3.3F, -0.6F, 5.6F, 4.6F, 1.0F}),
			"chicken", new Spec(new String[]{"body"}, new float[]{-2.3F, 0.8F, -1.05F, 4.6F, 0.8F, 4.6F})
	);

	private final String[] path;
	private final ModelPart band;

	private CollarLayer(RenderLayerParent<S, M> parent, Spec spec) {
		super(parent);
		this.path = spec.path();
		float[] b = spec.box();
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("collar", CubeListBuilder.create().texOffs(0, 0).addBox(b[0], b[1], b[2], b[3], b[4], b[5]), PartPose.ZERO);
		this.band = LayerDefinition.create(mesh, 16, 16).bakeRoot().getChild("collar");
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	public static void register(EntityType<? extends LivingEntity> entityType, LivingEntityRenderer<?, ?, ?> renderer,
			LivingEntityRenderLayerRegistrationCallback.RegistrationHelper helper, EntityRendererProvider.Context context) {
		Spec spec = SPECS.get(BuiltInRegistries.ENTITY_TYPE.getKey(entityType).getPath());
		if (spec != null && BuiltInRegistries.ENTITY_TYPE.getKey(entityType).getNamespace().equals("minecraft")) {
			helper.register(new CollarLayer((RenderLayerParent) renderer, spec));
		}
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, S state, float yRot, float xRot) {
		CompanionRenderData data = state.getData(CompanionRenderData.KEY);
		if (data == null || data.collarColor() == 0 || state.isInvisible || !state.isBaby) {
			return;
		}
		ModelPart part = getParentModel().root();
		poseStack.pushPose();
		part.translateAndRotate(poseStack);
		for (String name : path) {
			if (!part.hasChild(name)) {
				poseStack.popPose();
				return;
			}
			part = part.getChild(name);
			if (!part.visible) {
				poseStack.popPose();
				return;
			}
			part.translateAndRotate(poseStack);
		}
		collector.order(1).submitModelPart(band, poseStack, RenderTypes.entityCutout(TEXTURE), lightCoords, OverlayTexture.NO_OVERLAY, null,
				data.collarColor());
		poseStack.popPose();
	}
}
