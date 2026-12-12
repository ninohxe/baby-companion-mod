package dev.babycompanion.render.reindeer;

import dev.babycompanion.util.DyeColors;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.babycompanion.companion.CompanionBrain;
import dev.babycompanion.companion.CompanionManager;
import dev.babycompanion.companion.CompanionType;
import dev.babycompanion.config.CompanionConfig;
import dev.babycompanion.render.CompanionRenderData;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.DyeColor;
import org.jspecify.annotations.Nullable;

/**
 * Draws the companion as a baby reindeer. The entity underneath is an invisible grown-up goat (movement and collision: 0.9 x 1.3 blocks, about the size of this model);
 * {@code EntityRenderDispatcherMixin} hands it to this renderer instead of the goat renderer.
 */
public class ReindeerRenderer extends MobRenderer<Mob, ReindeerRenderState, ReindeerModel> {
	public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("baby-companion", "textures/entity/reindeer.png");
	/** Size of the drawn model: the top of the head is about 1.3 blocks high (19 model pixels). */
	private static final float MODEL_SCALE = 1.3F * 16.0F / 19.0F;
	private static final int FULL_BRIGHT = 0xF000F0;

	private static @Nullable ReindeerRenderer instance;

	public ReindeerRenderer(EntityRendererProvider.Context context) {
		super(context, new ReindeerModel(ReindeerModel.createBodyLayer().bakeRoot(), ReindeerModel.Pass.BODY), 0.5F);
		ReindeerModel dyed = new ReindeerModel(ReindeerModel.createBodyLayer().bakeRoot(), ReindeerModel.Pass.DYED);
		ReindeerModel nose = new ReindeerModel(ReindeerModel.createBodyLayer().bakeRoot(), ReindeerModel.Pass.NOSE_GLOW);
		ReindeerModel halo = new ReindeerModel(ReindeerModel.createBodyLayer().bakeRoot(), ReindeerModel.Pass.NOSE_HALO);
		ReindeerModel lights = new ReindeerModel(ReindeerModel.createBodyLayer().bakeRoot(), ReindeerModel.Pass.LIGHTS_GLOW);
		addLayer(new RenderLayer<>(this) {
			@Override
			public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, ReindeerRenderState state, float yRot, float xRot) {
				if (state.decorations != 0) {
					coloredCutoutModelCopyLayerRender(dyed, TEXTURE, poseStack, collector, light, state, state.dyeColor, 1);
				}
			}
		});
		addLayer(new RenderLayer<>(this) {
			@Override
			public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, ReindeerRenderState state, float yRot, float xRot) {
				if (state.isInvisible) {
					return;
				}
				int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0F);
				if (state.redNose) {
					// the nose shines by itself (also at night) and a soft red light slowly swells and fades around it
					float pulse = 0.5F + 0.5F * Mth.sin(state.ageInTicks * 0.08F);
					collector.order(2).submitModel(nose, state, poseStack, RenderTypes.entityTranslucentEmissive(TEXTURE), FULL_BRIGHT, overlay,
							argb(1.0F, 0.85F + 0.15F * pulse), null, state.outlineColor);
					collector.order(3).submitModel(halo, state, poseStack, RenderTypes.entityTranslucentEmissive(TEXTURE), FULL_BRIGHT, overlay,
							argb(0.08F + 0.3F * pulse, 1.0F), null, state.outlineColor);
				}
				if (state.has(dev.babycompanion.companion.ReindeerDecorations.LIGHTS)) {
					// fairy lights twinkle a bit faster
					float twinkle = 0.55F + 0.45F * Math.abs(Mth.sin(state.ageInTicks * 0.13F));
					collector.order(2).submitModel(lights, state, poseStack, RenderTypes.entityTranslucentEmissive(TEXTURE), FULL_BRIGHT, overlay,
							argb(twinkle, 1.0F), null, state.outlineColor);
				}
			}
		});
		instance = this;
	}

	public static @Nullable ReindeerRenderer instance() {
		return instance;
	}

	private static int argb(float alpha, float brightness) {
		int a = Math.clamp((int) (alpha * 255.0F), 0, 255);
		int v = Math.clamp((int) (brightness * 255.0F), 0, 255);
		return a << 24 | v << 16 | v << 8 | v;
	}

	@Override
	public ReindeerRenderState createRenderState() {
		return new ReindeerRenderState();
	}

	@Override
	public Identifier getTextureLocation(ReindeerRenderState state) {
		return TEXTURE;
	}

	@Override
	public void extractRenderState(Mob entity, ReindeerRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		CompanionRenderData data = state.getData(CompanionRenderData.KEY);
		state.poseStyle = ReindeerRenderState.PoseStyle.NONE;
		state.poseAmount = 0.0F;
		state.sleeping = false;
		state.joy = -1.0F;
		state.gesture = ReindeerRenderState.Gesture.NONE;
		state.hopStyle = ReindeerRenderState.HopStyle.NONE;
		state.airborne = 0.0F;
		state.earFlop = 0.0F;
		state.verticalSpeed = (float) entity.getDeltaMovement().y;
		if (data != null) {
			if (data.poseStyle() == CompanionType.Pose.LOAF) {
				state.poseStyle = ReindeerRenderState.PoseStyle.SIT;
			} else if (data.poseStyle() == CompanionType.Pose.SPLOOT) {
				state.poseStyle = ReindeerRenderState.PoseStyle.LIE;
			}
			state.poseAmount = data.poseAmount();
			state.sleeping = data.eyesClosed();
		}
		CompanionBrain brain = CompanionManager.brain();
		if (brain != null && entity == brain.mob()) {
			state.joy = brain.joy(partialTick);
			state.gesture = brain.gesture();
			state.gestureProgress = brain.gestureProgress(partialTick);
			state.gestureSide = brain.gestureSide();
			state.hopStyle = brain.hopStyle();
			state.airborne = brain.airborne(partialTick);
			state.earFlop = brain.earFlop(partialTick);
		}
		CompanionConfig config = entity == CompanionManager.previewEntity() ? CompanionManager.previewConfig() : CompanionConfig.get();
		if (config == null) {
			config = CompanionConfig.get();
		}
		state.redNose = "red_nose".equals(config.variant(CompanionType.REINDEER));
		state.decorations = CompanionManager.reindeerDecorations(entity);
		DyeColor dye = CompanionManager.collarColor(config);
		state.dyeColor = 0xFF000000 | (dye != null ? DyeColors.diffuse(dye) : DyeColors.diffuse(DyeColor.RED));
	}

	@Override
	protected void scale(ReindeerRenderState state, PoseStack poseStack) {
		float own = state.scale > 0.01F ? state.scale : 1.0F;
		float s = MODEL_SCALE / own;
		poseStack.scale(s, s, s);
	}
}
