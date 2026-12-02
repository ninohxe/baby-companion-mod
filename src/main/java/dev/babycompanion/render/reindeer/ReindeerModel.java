package dev.babycompanion.render.reindeer;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

import java.util.List;

/**
 * Our own baby reindeer (Minecraft has none). Cubes and texture are generated together by tools/reindeer.py.
 * One model class is used in three passes, see {@link Pass}: the animal itself, the dyed decorations and the glowing
 * bits (red nose, fairy lights). All poses are set in {@link #setupAnim}, because models are drawn later than they
 * are submitted.
 */
public class ReindeerModel extends EntityModel<ReindeerRenderState> {
	public enum Pass {
		/** Fur, eyes, antlers, bell and bulbs. */
		BODY,
		/** Only the parts that take the colour from the colour wheel (harness, scarf, light wire, blanket). */
		DYED,
		/** Only the glowing red nose. */
		NOSE_GLOW,
		/** Only the soft light around the red nose. */
		NOSE_HALO,
		/** Only the glowing light bulbs. */
		LIGHTS_GLOW
	}

	private final Pass pass;
	private final ModelPart body;
	private final ModelPart tail;
	private final ModelPart harness;
	private final ModelPart bell;
	private final ModelPart blanket;
	private final ModelPart head;
	private final ModelPart nose;
	private final ModelPart redNose;
	private final ModelPart noseLight;
	private final ModelPart noseHalo;
	private final ModelPart leftBulbGlow;
	private final ModelPart rightBulbGlow;
	private final ModelPart eyelids;
	private final ModelPart scarf;
	private final ModelPart leftEar;
	private final ModelPart rightEar;
	private final ModelPart leftAntler;
	private final ModelPart rightAntler;
	private final ModelPart leftLights;
	private final ModelPart rightLights;
	private final ModelPart leftBulbs;
	private final ModelPart rightBulbs;
	private final ModelPart leftFrontLeg;
	private final ModelPart rightFrontLeg;
	private final ModelPart leftHindLeg;
	private final ModelPart rightHindLeg;
	/** Parts with the animal's own cubes. */
	private final List<ModelPart> animal;
	/** Parts that are dyed. */
	private final List<ModelPart> dyed;

	public ReindeerModel(ModelPart root, Pass pass) {
		super(root);
		this.pass = pass;
		this.body = root.getChild("body");
		this.tail = body.getChild("tail");
		this.harness = body.getChild("harness");
		this.bell = body.getChild("bell");
		this.blanket = body.getChild("blanket");
		this.head = root.getChild("head");
		this.nose = head.getChild("nose");
		this.redNose = head.getChild("red_nose");
		this.noseLight = head.getChild("nose_light");
		this.noseHalo = head.getChild("nose_halo");
		this.eyelids = head.getChild("eyelids");
		this.scarf = head.getChild("scarf");
		this.leftEar = head.getChild("left_ear");
		this.rightEar = head.getChild("right_ear");
		this.leftAntler = head.getChild("left_antler");
		this.rightAntler = head.getChild("right_antler");
		this.leftLights = leftAntler.getChild("left_lights");
		this.rightLights = rightAntler.getChild("right_lights");
		this.leftBulbs = leftAntler.getChild("left_bulbs");
		this.rightBulbs = rightAntler.getChild("right_bulbs");
		this.leftBulbGlow = leftAntler.getChild("left_bulb_glow");
		this.rightBulbGlow = rightAntler.getChild("right_bulb_glow");
		this.leftFrontLeg = root.getChild("left_front_leg");
		this.rightFrontLeg = root.getChild("right_front_leg");
		this.leftHindLeg = root.getChild("left_hind_leg");
		this.rightHindLeg = root.getChild("right_hind_leg");
		this.animal = List.of(body, tail, head, leftEar, rightEar, leftAntler, rightAntler, leftFrontLeg, rightFrontLeg, leftHindLeg, rightHindLeg);
		this.dyed = List.of(harness, blanket, scarf, leftLights, rightLights);
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-2.5F, -2.0F, -4.0F, 5.0F, 4.0F, 8.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(0.0F, 18.0F, 0.5F, 0.0F, 0.0F, 0.0F));
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(46, 19).addBox(-1.0F, -0.5F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(0.0F, -1.5F, 4.0F, 0.5F, 0.0F, 0.0F));
		PartDefinition harness = body.addOrReplaceChild("harness", CubeListBuilder.create()
				.texOffs(0, 19).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 4.0F, 1.0F, new CubeDeformation(0.25F))
				.texOffs(0, 24).addBox(-2.5F, -0.5F, -4.0F, 5.0F, 1.0F, 2.0F, new CubeDeformation(0.26F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition bell = body.addOrReplaceChild("bell", CubeListBuilder.create()
				.texOffs(24, 19).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.15F)),
				PartPose.offsetAndRotation(0.0F, 0.9F, -4.3F, 0.0F, 0.0F, 0.0F));
		PartDefinition blanket = body.addOrReplaceChild("blanket", CubeListBuilder.create()
				.texOffs(46, 0).addBox(-2.5F, -2.0F, -1.0F, 5.0F, 3.0F, 4.0F, new CubeDeformation(0.3F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 12).addBox(-1.5F, -3.5F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
				.texOffs(26, 0).addBox(-2.5F, -7.5F, -4.0F, 5.0F, 4.0F, 5.0F, new CubeDeformation(0.0F))
				.texOffs(12, 12).addBox(-1.5F, -6.5F, -7.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(0.0F, 16.5F, -3.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition nose = head.addOrReplaceChild("nose", CubeListBuilder.create()
				.texOffs(52, 24).addBox(-1.0F, -6.4F, -7.6F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition rednose = head.addOrReplaceChild("red_nose", CubeListBuilder.create()
				.texOffs(14, 24).addBox(-1.0F, -6.8F, -8.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.05F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition noselight = head.addOrReplaceChild("nose_light", CubeListBuilder.create()
				.texOffs(20, 24).addBox(-1.0F, -6.8F, -8.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.1F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition nosehalo = head.addOrReplaceChild("nose_halo", CubeListBuilder.create()
				.texOffs(26, 24).addBox(-1.0F, -6.8F, -8.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.6F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition eyelids = head.addOrReplaceChild("eyelids", CubeListBuilder.create()
				.texOffs(52, 27).addBox(-2.5F, -6.5F, -4.02F, 1.0F, 1.0F, 0.0F, new CubeDeformation(0.0F))
				.texOffs(54, 27).addBox(1.5F, -6.5F, -4.02F, 1.0F, 1.0F, 0.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition scarf = head.addOrReplaceChild("scarf", CubeListBuilder.create()
				.texOffs(12, 19).addBox(-1.5F, -1.2F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.35F))
				.texOffs(32, 19).addBox(0.3F, 0.6F, -2.3F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition leftear = head.addOrReplaceChild("left_ear", CubeListBuilder.create()
				.texOffs(32, 24).addBox(0.0F, -0.5F, -1.0F, 3.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(2.5F, -7.0F, -1.5F, 0.0F, 0.0F, 0.45F));
		PartDefinition rightear = head.addOrReplaceChild("right_ear", CubeListBuilder.create()
				.texOffs(42, 24).addBox(-3.0F, -0.5F, -1.0F, 3.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-2.5F, -7.0F, -1.5F, 0.0F, 0.0F, -0.45F));
		PartDefinition leftantler = head.addOrReplaceChild("left_antler", CubeListBuilder.create()
				.texOffs(38, 19).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
				.texOffs(58, 24).addBox(-0.5F, -2.2F, -1.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
				.texOffs(0, 27).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.05F)),
				PartPose.offsetAndRotation(1.5F, -7.5F, -2.0F, 0.0F, 0.0F, 0.3F));
		PartDefinition rightantler = head.addOrReplaceChild("right_antler", CubeListBuilder.create()
				.texOffs(42, 19).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
				.texOffs(4, 27).addBox(-0.5F, -2.2F, -1.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
				.texOffs(8, 27).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.05F)),
				PartPose.offsetAndRotation(-1.5F, -7.5F, -2.0F, 0.0F, 0.0F, -0.3F));
		PartDefinition leftlights = leftantler.addOrReplaceChild("left_lights", CubeListBuilder.create()
				.texOffs(12, 27).addBox(-0.5F, -1.6F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.12F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition rightlights = rightantler.addOrReplaceChild("right_lights", CubeListBuilder.create()
				.texOffs(16, 27).addBox(-0.5F, -1.6F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.12F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition leftbulbs = leftantler.addOrReplaceChild("left_bulbs", CubeListBuilder.create()
				.texOffs(20, 27).addBox(0.35F, -1.55F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F))
				.texOffs(24, 27).addBox(-0.5F, -2.75F, -1.2F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition rightbulbs = rightantler.addOrReplaceChild("right_bulbs", CubeListBuilder.create()
				.texOffs(28, 27).addBox(-1.35F, -1.55F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F))
				.texOffs(32, 27).addBox(-0.5F, -2.75F, -1.2F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition leftbulbglow = leftantler.addOrReplaceChild("left_bulb_glow", CubeListBuilder.create()
				.texOffs(36, 27).addBox(0.35F, -1.55F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.22F))
				.texOffs(40, 27).addBox(-0.5F, -2.75F, -1.2F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.22F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition rightbulbglow = rightantler.addOrReplaceChild("right_bulb_glow", CubeListBuilder.create()
				.texOffs(44, 27).addBox(-1.35F, -1.55F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.22F))
				.texOffs(48, 27).addBox(-0.5F, -2.75F, -1.2F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.22F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition leftfrontleg = root.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
				.texOffs(24, 12).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(1.4F, 20.0F, -2.5F, 0.0F, 0.0F, 0.0F));
		PartDefinition rightfrontleg = root.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
				.texOffs(32, 12).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-1.4F, 20.0F, -2.5F, 0.0F, 0.0F, 0.0F));
		PartDefinition lefthindleg = root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
				.texOffs(40, 12).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(1.4F, 20.0F, 3.5F, 0.0F, 0.0F, 0.0F));
		PartDefinition righthindleg = root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
				.texOffs(48, 12).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-1.4F, 20.0F, 3.5F, 0.0F, 0.0F, 0.0F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(ReindeerRenderState state) {
		super.setupAnim(state);
		setVisibility(state);

		// walking, like other four-legged animals
		float pos = state.walkAnimationPos;
		float speed = Math.min(state.walkAnimationSpeed, 1.0F);
		leftFrontLeg.xRot = Mth.cos(pos * 0.6662F + Mth.PI) * 1.3F * speed;
		rightFrontLeg.xRot = Mth.cos(pos * 0.6662F) * 1.3F * speed;
		leftHindLeg.xRot = Mth.cos(pos * 0.6662F) * 1.3F * speed;
		rightHindLeg.xRot = Mth.cos(pos * 0.6662F + Mth.PI) * 1.3F * speed;
		tail.xRot += Mth.cos(pos * 0.6662F) * 0.3F * speed;

		head.yRot = state.yRot * Mth.DEG_TO_RAD;
		head.xRot = state.xRot * Mth.DEG_TO_RAD;

		float age = state.ageInTicks;
		// ears flick now and then, the tail wiggles a little
		float flick = Mth.sin(age * 0.9F) * Math.max(0.0F, Mth.sin(age * 0.07F) - 0.85F) * 4.0F;
		leftEar.zRot += flick * 0.3F;
		rightEar.zRot -= flick * 0.3F;
		tail.xRot += Mth.sin(age * 0.2F) * 0.08F;

		float t = smooth(state.poseAmount);
		if (state.poseStyle == ReindeerRenderState.PoseStyle.SIT && t > 0.0F) {
			sit(t);
		} else if (state.poseStyle == ReindeerRenderState.PoseStyle.LIE && t > 0.0F) {
			lie(t, state.sleeping);
		}
		if (state.poseStyle != ReindeerRenderState.PoseStyle.NONE && t > 0.0F) {
			// slow breathing while resting
			float breath = 1.0F + Mth.sin(age * 0.1F) * 0.025F * t;
			body.xScale = breath;
			body.yScale = breath;
		}

		if (state.joy >= 0.0F) {
			// happy head shake after petting: fast, then fading out
			float j = state.joy;
			float fade = Mth.sin(j * Mth.PI);
			head.zRot += Mth.sin(j * Mth.PI * 7.0F) * 0.38F * fade;
			head.xRot -= 0.25F * fade;
			leftEar.zRot += Mth.sin(j * Mth.PI * 9.0F) * 0.45F * fade;
			rightEar.zRot -= Mth.sin(j * Mth.PI * 9.0F) * 0.45F * fade;
			tail.xRot += 0.6F * fade + Mth.sin(j * Mth.PI * 12.0F) * 0.35F * fade;
		}
	}

	/** Sitting like a dog: hind legs folded forward under the body, chest up. */
	private void sit(float t) {
		body.xRot = -0.45F * t;
		body.y += 2.0F * t;
		head.y += 0.7F * t;
		head.xRot -= 0.1F * t;
		leftFrontLeg.y += 0.4F * t;
		rightFrontLeg.y += 0.4F * t;
		leftFrontLeg.xRot *= 1.0F - t;
		rightFrontLeg.xRot *= 1.0F - t;
		for (ModelPart leg : List.of(leftHindLeg, rightHindLeg)) {
			leg.y += 3.0F * t;
			leg.z -= 0.6F * t;
			leg.xRot = Mth.lerp(t, leg.xRot, -1.5F);
		}
	}

	/** Lying on the belly with all legs folded; when asleep the head rests low and turned to the side. */
	private void lie(float t, boolean sleeping) {
		body.y += 3.4F * t;
		head.y += (sleeping ? 6.0F : 3.0F) * t;
		if (sleeping) {
			// curled up: the head turns back and rests on the side of the body, like sleeping deer do
			head.xRot = Mth.lerp(t, head.xRot, 0.25F);
			head.yRot = Mth.lerp(t, head.yRot, 2.1F);
			head.zRot = Mth.lerp(t, head.zRot, -0.35F);
			head.x -= 1.0F * t;
			head.z += 1.5F * t;
		}
		for (ModelPart leg : List.of(leftFrontLeg, rightFrontLeg)) {
			leg.y += 3.0F * t;
			leg.xRot = Mth.lerp(t, leg.xRot, 1.5F);
			leg.yScale = Mth.lerp(t, 1.0F, 0.8F);
		}
		for (ModelPart leg : List.of(leftHindLeg, rightHindLeg)) {
			leg.y += 3.0F * t;
			leg.xRot = Mth.lerp(t, leg.xRot, -1.5F);
			leg.yScale = Mth.lerp(t, 1.0F, 0.8F);
		}
		tail.xRot -= 0.4F * t;
	}

	private void setVisibility(ReindeerRenderState state) {
		boolean harnessOn = state.has(dev.babycompanion.companion.ReindeerDecorations.HARNESS);
		boolean scarfOn = state.has(dev.babycompanion.companion.ReindeerDecorations.SCARF);
		boolean lightsOn = state.has(dev.babycompanion.companion.ReindeerDecorations.LIGHTS);
		boolean blanketOn = state.has(dev.babycompanion.companion.ReindeerDecorations.BLANKET);
		boolean animalPass = pass == Pass.BODY;
		for (ModelPart part : animal) {
			part.skipDraw = !animalPass; // children (decorations) are still drawn
		}
		harness.visible = pass == Pass.DYED && harnessOn;
		scarf.visible = pass == Pass.DYED && scarfOn;
		blanket.visible = pass == Pass.DYED && blanketOn;
		leftLights.visible = pass == Pass.DYED && lightsOn;
		rightLights.visible = leftLights.visible;
		bell.visible = animalPass && harnessOn;
		leftBulbs.visible = animalPass && lightsOn;
		rightBulbs.visible = leftBulbs.visible;
		leftBulbGlow.visible = pass == Pass.LIGHTS_GLOW && lightsOn;
		rightBulbGlow.visible = leftBulbGlow.visible;
		nose.visible = animalPass && !state.redNose;
		redNose.visible = animalPass && state.redNose;
		noseLight.visible = pass == Pass.NOSE_GLOW && state.redNose;
		noseHalo.visible = pass == Pass.NOSE_HALO && state.redNose;
		eyelids.visible = animalPass && state.sleeping;
	}

	private static float smooth(float t) {
		t = Mth.clamp(t, 0.0F, 1.0F);
		return t * t * (3.0F - 2.0F * t);
	}
}
