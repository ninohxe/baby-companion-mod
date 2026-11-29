package dev.babycompanion.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.babycompanion.mixin.ModelPartAccessor;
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
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Draws the companion's accessories on top of the vanilla model:
 * <ul>
 *     <li>a small triangular neck scarf (bandana) under the chin, for animals without a vanilla collar</li>
 *     <li>the chosen hat, scaled to the size of the animal's head</li>
 * </ul>
 * Sizes are taken from the actual head cube of the model, so they also fit models changed by resource packs
 * (as long as they keep the vanilla part names).
 */
public final class AccessoryLayer<S extends LivingEntityRenderState, M extends EntityModel<? super S>> extends RenderLayer<S, M> {
	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("baby-companion", "textures/entity/collar.png");
	private static final float HAT_SCALE = 0.85F;
	private static final Set<String> TYPES = Set.of("cat", "wolf", "fox", "chicken", "pig", "sheep", "rabbit", "panda");

	/** Bandana models per head part (the head size decides the shape). */
	private final Map<ModelPart, ModelPart> bandanas = new IdentityHashMap<>();

	private final LivingEntityRenderer<?, S, ?> renderer;

	@SuppressWarnings("unchecked")
	private AccessoryLayer(LivingEntityRenderer<?, ?, ?> renderer) {
		super((RenderLayerParent<S, M>) renderer);
		this.renderer = (LivingEntityRenderer<?, S, ?>) renderer;
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	public static void register(EntityType<? extends LivingEntity> entityType, LivingEntityRenderer<?, ?, ?> renderer,
			LivingEntityRenderLayerRegistrationCallback.RegistrationHelper helper, EntityRendererProvider.Context context) {
		Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(entityType);
		if (id.getNamespace().equals("minecraft") && TYPES.contains(id.getPath())) {
			helper.register(new AccessoryLayer(renderer));
		}
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, S state, float yRot, float xRot) {
		CompanionRenderData data = state.getData(CompanionRenderData.KEY);
		if (data == null || state.isInvisible) {
			return;
		}
		ModelPart root = getParentModel().root();
		List<ModelPart> path = headPath(root);
		if (path.isEmpty()) {
			return;
		}
		ModelPart head = path.get(path.size() - 1);
		ModelPart.Cube cube = mainCube(head);
		if (cube == null) {
			return;
		}
		// the chick has no head part, its "head" is the whole round body
		boolean headless = ModelPartFinder.child(root, "head") == null && ModelPartFinder.nested(root, "head") == null;

		poseStack.pushPose();
		root.translateAndRotate(poseStack);
		for (ModelPart part : path) {
			part.translateAndRotate(poseStack);
		}

		if (data.eyesClosed() && !headless) {
			EyeLids.Lids lids = EyeLids.get(renderer.getTextureLocation(state), cube, data.vanillaLook());
			if (lids != null) {
				collector.order(1).submitModelPart(lids.lids(), poseStack, RenderTypes.entityCutout(TEXTURE), lightCoords, OverlayTexture.NO_OVERLAY, null,
						lids.lidColor());
				collector.order(1).submitModelPart(lids.lashes(), poseStack, RenderTypes.entityCutout(TEXTURE), lightCoords, OverlayTexture.NO_OVERLAY, null,
						lids.lashColor());
			}
		}

		if (data.bandanaColor() != 0) {
			float depth = data.type().scarfDepth();
			ModelPart bandana = bandanas.computeIfAbsent(head, h -> buildBandana(cube, headless, depth));
			collector.order(1).submitModelPart(bandana, poseStack, RenderTypes.entityCutout(TEXTURE), lightCoords, OverlayTexture.NO_OVERLAY, null,
					data.bandanaColor());
		}

		if (data.hat() != null) {
			submitHat(poseStack, collector, lightCoords, state, data, cube);
		}
		poseStack.popPose();
	}

	private static void submitHat(PoseStack poseStack, SubmitNodeCollector collector, int light, LivingEntityRenderState state,
			CompanionRenderData data, ModelPart.Cube cube) {
		float width = cube.maxX - cube.minX;
		// hats are made for the 8 pixel wide player head; baby heads are small, so make them a bit smaller still
		float s = width / 8.0F * HAT_SCALE;
		float centerX = (cube.minX + cube.maxX) / 2.0F;
		float centerZ = (cube.minZ + cube.maxZ) / 2.0F;
		// virtual player head (8x8x8 * s) placed so that its top matches the top of the animal's head
		float virtualCenterY = cube.minY + 4.0F * s;
		if (data.faceAccessory()) {
			// glasses: align the front of the virtual head with the face, and the eyes roughly with the middle
			float fit = width / 8.0F; // glasses must match the face exactly
			s = fit;
			centerZ = cube.minZ + 4.0F * fit;
			virtualCenterY = cube.minY + (cube.maxY - cube.minY) * 0.38F;
		}
		poseStack.pushPose();
		poseStack.translate(centerX / 16.0F, virtualCenterY / 16.0F, centerZ / 16.0F);
		poseStack.scale(s, s, s);
		// the same as vanilla does for items worn on a player head (CustomHeadLayer)
		poseStack.rotateDegrees(Axis.YP, 180.0F);
		poseStack.scale(0.625F, -0.625F, -0.625F);
		data.hat().submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
		poseStack.popPose();
	}

	/** Triangle scarf hanging under the chin, built from 1 pixel rows (pixel art style). */
	private static ModelPart buildBandana(ModelPart.Cube head, boolean headless, float depthFactor) {
		float width = head.maxX - head.minX;
		float centerX = (head.minX + head.maxX) / 2.0F;
		CubeListBuilder builder = CubeListBuilder.create().texOffs(0, 0);
		float rowHeight;
		float top;
		float z;
		float topWidth;
		if (headless) {
			// chick: on the front of the round body, below the beak
			topWidth = Math.max(3.0F, width - 1.0F);
			rowHeight = 0.8F;
			top = head.minY + (head.maxY - head.minY) * 0.6F;
			z = head.minZ - 0.35F;
		} else {
			topWidth = Math.max(3.0F, Math.round(width) - 1.0F);
			rowHeight = 1.0F;
			top = head.maxY - 0.4F;
			z = head.minZ + Math.min(4.0F, (head.maxZ - head.minZ) * depthFactor);
		}
		// a knot band that wraps a little around the sides
		builder.addBox(centerX - topWidth / 2.0F - 0.3F, top - 0.5F, z - 0.1F, topWidth + 0.6F, 0.8F, 1.2F);
		int row = 0;
		for (float w = topWidth; w >= 0.9F; w -= 2.0F) {
			builder.addBox(centerX - w / 2.0F, top + 0.3F + row * rowHeight, z, w, rowHeight, 0.6F);
			row++;
		}
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("bandana", builder, PartPose.ZERO);
		return LayerDefinition.create(mesh, 16, 16).bakeRoot().getChild("bandana");
	}

	/** Parts from the root to the head (or to the body for the chick, whose head is part of the body). */
	private static List<ModelPart> headPath(ModelPart root) {
		List<ModelPart> path = new ArrayList<>();
		ModelPart direct = ModelPartFinder.child(root, "head");
		if (direct != null) {
			path.add(direct);
			return path;
		}
		ModelPart body = ModelPartFinder.child(root, "body");
		if (body != null) {
			path.add(body);
			ModelPart nested = ModelPartFinder.child(body, "head");
			if (nested != null) {
				path.add(nested);
			}
		}
		return path;
	}

	/** The biggest cube of a part, that is the actual head (not ears or snout). */
	private static ModelPart.@Nullable Cube mainCube(ModelPart part) {
		ModelPart.Cube best = null;
		float bestVolume = -1.0F;
		for (ModelPart.Cube cube : ((ModelPartAccessor) (Object) part).babycompanion$cubes()) {
			float volume = (cube.maxX - cube.minX) * (cube.maxY - cube.minY) * (cube.maxZ - cube.minZ);
			if (volume > bestVolume) {
				bestVolume = volume;
				best = cube;
			}
		}
		return best;
	}

	/** Small helpers to look up model parts without exceptions. */
	static final class ModelPartFinder {
		static @Nullable ModelPart child(ModelPart parent, String name) {
			return parent.hasChild(name) ? parent.getChild(name) : null;
		}

		static @Nullable ModelPart nested(ModelPart root, String name) {
			ModelPart body = child(root, "body");
			return body == null ? null : child(body, name);
		}
	}
}
