package dev.babycompanion.render.reindeer;

import dev.babycompanion.companion.ReindeerDecorations;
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
 * One model class is used in several passes, see {@link Pass}: the animal itself, the dyed decorations and the
 * glowing bits (red nose, fairy lights). All poses are set in {@link #setupAnim}, because models are drawn later than
 * they are submitted. The neck bends at its base and the head at the top of the neck; the legs have knees.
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
	private final ModelPart neck;
	private final ModelPart ruff;
	private final ModelPart scarf;
	private final ModelPart head;
	private final ModelPart nose;
	private final ModelPart redNose;
	private final ModelPart noseLight;
	private final ModelPart noseHalo;
	private final ModelPart eyelids;
	private final ModelPart leftEar;
	private final ModelPart rightEar;
	private final ModelPart leftAntler;
	private final ModelPart rightAntler;
	private final ModelPart leftLights;
	private final ModelPart rightLights;
	private final ModelPart leftBulbs;
	private final ModelPart rightBulbs;
	private final ModelPart leftBulbGlow;
	private final ModelPart rightBulbGlow;
	private final ModelPart leftFrontLeg;
	private final ModelPart rightFrontLeg;
	private final ModelPart leftHindLeg;
	private final ModelPart rightHindLeg;
	private final ModelPart leftFrontShin;
	private final ModelPart rightFrontShin;
	private final ModelPart leftHindShin;
	private final ModelPart rightHindShin;
	/** Parts with the animal's own cubes. */
	private final List<ModelPart> animal;

	public ReindeerModel(ModelPart root, Pass pass) {
		super(root);
		this.pass = pass;
		this.body = root.getChild("body");
		this.tail = body.getChild("tail");
		this.harness = body.getChild("harness");
		this.bell = body.getChild("bell");
		this.blanket = body.getChild("blanket");
		this.neck = root.getChild("neck");
		this.ruff = neck.getChild("ruff");
		this.scarf = neck.getChild("scarf");
		this.head = neck.getChild("head");
		this.nose = head.getChild("nose");
		this.redNose = head.getChild("red_nose");
		this.noseLight = head.getChild("nose_light");
		this.noseHalo = head.getChild("nose_halo");
		this.eyelids = head.getChild("eyelids");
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
		this.leftFrontShin = leftFrontLeg.getChild("left_front_shin");
		this.rightFrontShin = rightFrontLeg.getChild("right_front_shin");
		this.leftHindShin = leftHindLeg.getChild("left_hind_shin");
		this.rightHindShin = rightHindLeg.getChild("right_hind_shin");
		this.animal = List.of(body, tail, neck, ruff, head, leftEar, rightEar, leftAntler, rightAntler, leftFrontLeg, rightFrontLeg, leftHindLeg,
				rightHindLeg, leftFrontShin, rightFrontShin, leftHindShin, rightHindShin);
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-3.5F, -3.0F, -5.0F, 7.0F, 6.0F, 10.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(0.0F, 16.0F, 0.5F, 0.0F, 0.0F, 0.0F));
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(36, 32).addBox(-1.5F, -1.0F, -0.5F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(0.0F, -2.5F, 5.0F, 0.5F, 0.0F, 0.0F));
		PartDefinition harness = body.addOrReplaceChild("harness", CubeListBuilder.create()
				.texOffs(0, 25).addBox(-3.5F, -3.0F, -2.5F, 7.0F, 6.0F, 1.0F, new CubeDeformation(0.25F))
				.texOffs(0, 43).addBox(-3.5F, -0.5F, -5.0F, 7.0F, 1.0F, 2.0F, new CubeDeformation(0.26F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition bell = body.addOrReplaceChild("bell", CubeListBuilder.create()
				.texOffs(48, 38).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F)),
				PartPose.offsetAndRotation(0.0F, 1.0F, -5.4F, 0.0F, 0.0F, 0.0F));
		PartDefinition blanket = body.addOrReplaceChild("blanket", CubeListBuilder.create()
				.texOffs(0, 16).addBox(-3.5F, -3.0F, -1.5F, 7.0F, 4.0F, 5.0F, new CubeDeformation(0.3F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create()
				.texOffs(24, 16).addBox(-2.0F, -4.0F, -2.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(0.0F, 14.0F, -4.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition ruff = neck.addOrReplaceChild("ruff", CubeListBuilder.create()
				.texOffs(40, 16).addBox(-2.5F, -1.5F, -2.6F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition scarf = neck.addOrReplaceChild("scarf", CubeListBuilder.create()
				.texOffs(16, 25).addBox(-2.0F, -2.8F, -2.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(0.35F))
				.texOffs(46, 32).addBox(0.3F, -2.6F, -2.75F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(34, 0).addBox(-3.0F, -5.5F, -4.5F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.0F))
				.texOffs(32, 25).addBox(-2.0F, -3.5F, -7.5F, 4.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
				.texOffs(18, 43).addBox(-1.0F, -6.5F, -2.5F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(0.0F, -3.5F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition nose = head.addOrReplaceChild("nose", CubeListBuilder.create()
				.texOffs(0, 46).addBox(-1.0F, -3.4F, -8.1F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition rednose = head.addOrReplaceChild("red_nose", CubeListBuilder.create()
				.texOffs(26, 43).addBox(-1.0F, -3.7F, -8.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.05F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition noselight = head.addOrReplaceChild("nose_light", CubeListBuilder.create()
				.texOffs(32, 43).addBox(-1.0F, -3.7F, -8.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.1F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition nosehalo = head.addOrReplaceChild("nose_halo", CubeListBuilder.create()
				.texOffs(38, 43).addBox(-1.0F, -3.7F, -8.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.6F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition eyelids = head.addOrReplaceChild("eyelids", CubeListBuilder.create()
				.texOffs(62, 46).addBox(-2.0F, -4.5F, -4.52F, 1.0F, 1.0F, 0.0F, new CubeDeformation(0.0F))
				.texOffs(0, 48).addBox(1.0F, -4.5F, -4.52F, 1.0F, 1.0F, 0.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition leftear = head.addOrReplaceChild("left_ear", CubeListBuilder.create()
				.texOffs(44, 43).addBox(0.0F, -0.5F, -1.0F, 3.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(3.0F, -5.0F, -1.5F, 0.0F, 0.0F, 0.45F));
		PartDefinition rightear = head.addOrReplaceChild("right_ear", CubeListBuilder.create()
				.texOffs(54, 43).addBox(-3.0F, -0.5F, -1.0F, 3.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-3.0F, -5.0F, -1.5F, 0.0F, 0.0F, -0.45F));
		PartDefinition leftantler = head.addOrReplaceChild("left_antler", CubeListBuilder.create()
				.texOffs(52, 32).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
				.texOffs(6, 46).addBox(-0.5F, -3.0F, -1.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
				.texOffs(10, 46).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.05F)),
				PartPose.offsetAndRotation(1.8F, -5.5F, -2.0F, 0.0F, 0.0F, 0.3F));
		PartDefinition rightantler = head.addOrReplaceChild("right_antler", CubeListBuilder.create()
				.texOffs(56, 32).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
				.texOffs(14, 46).addBox(-0.5F, -3.0F, -1.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
				.texOffs(18, 46).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.05F)),
				PartPose.offsetAndRotation(-1.8F, -5.5F, -2.0F, 0.0F, 0.0F, -0.3F));
		PartDefinition leftlights = leftantler.addOrReplaceChild("left_lights", CubeListBuilder.create()
				.texOffs(22, 46).addBox(-0.5F, -2.2F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.12F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition rightlights = rightantler.addOrReplaceChild("right_lights", CubeListBuilder.create()
				.texOffs(26, 46).addBox(-0.5F, -2.2F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.12F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition leftbulbs = leftantler.addOrReplaceChild("left_bulbs", CubeListBuilder.create()
				.texOffs(30, 46).addBox(0.35F, -2.15F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F))
				.texOffs(34, 46).addBox(-0.5F, -4.3F, -1.05F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition rightbulbs = rightantler.addOrReplaceChild("right_bulbs", CubeListBuilder.create()
				.texOffs(38, 46).addBox(-1.35F, -2.15F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F))
				.texOffs(42, 46).addBox(-0.5F, -4.3F, -1.05F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition leftbulbglow = leftantler.addOrReplaceChild("left_bulb_glow", CubeListBuilder.create()
				.texOffs(46, 46).addBox(0.35F, -2.15F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.22F))
				.texOffs(50, 46).addBox(-0.5F, -4.3F, -1.05F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.22F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition rightbulbglow = rightantler.addOrReplaceChild("right_bulb_glow", CubeListBuilder.create()
				.texOffs(54, 46).addBox(-1.35F, -2.15F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.22F))
				.texOffs(58, 46).addBox(-0.5F, -4.3F, -1.05F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.22F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition leftfrontleg = root.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
				.texOffs(46, 25).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(2.0F, 19.0F, -2.5F, 0.0F, 0.0F, 0.0F));
		PartDefinition leftfrontshin = leftfrontleg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
				.texOffs(0, 38).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.02F)),
				PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition rightfrontleg = root.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
				.texOffs(0, 32).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-2.0F, 19.0F, -2.5F, 0.0F, 0.0F, 0.0F));
		PartDefinition rightfrontshin = rightfrontleg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
				.texOffs(12, 38).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.02F)),
				PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition lefthindleg = root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
				.texOffs(12, 32).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(2.0F, 19.0F, 3.5F, 0.0F, 0.0F, 0.0F));
		PartDefinition lefthindshin = lefthindleg.addOrReplaceChild("left_hind_shin", CubeListBuilder.create()
				.texOffs(24, 38).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.02F)),
				PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition righthindleg = root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
				.texOffs(24, 32).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-2.0F, 19.0F, 3.5F, 0.0F, 0.0F, 0.0F));
		PartDefinition righthindshin = righthindleg.addOrReplaceChild("right_hind_shin", CubeListBuilder.create()
				.texOffs(36, 38).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.02F)),
				PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(ReindeerRenderState state) {
		super.setupAnim(state);
		setVisibility(state);
		float age = state.ageInTicks;

		// walking: legs swing with a little knee bend, the neck nods with every step
		float pos = state.walkAnimationPos;
		float speed = Math.min(state.walkAnimationSpeed, 1.0F);
		float phase = pos * 0.6662F;
		swing(leftFrontLeg, leftFrontShin, phase + Mth.PI, speed);
		swing(rightFrontLeg, rightFrontShin, phase, speed);
		swing(leftHindLeg, leftHindShin, phase, speed);
		swing(rightHindLeg, rightHindShin, phase + Mth.PI, speed);
		tail.xRot += Mth.cos(phase) * 0.3F * speed;
		float nod = Mth.sin(phase * 2.0F) * 0.07F * speed;
		neck.xRot += nod;
		head.xRot -= nod * 0.6F;

		// looking: the neck takes part of the turn, the head the rest
		float yaw = state.yRot * Mth.DEG_TO_RAD;
		float pitch = state.xRot * Mth.DEG_TO_RAD;
		neck.yRot += yaw * 0.35F;
		head.yRot += yaw * 0.65F;
		neck.xRot += pitch * 0.3F;
		head.xRot += pitch * 0.7F;

		// never quite still: the neck sways, the head rocks and sniffs the air, the ears twitch one at a time
		float alive = state.sleeping ? 0.15F : 1.0F;
		neck.yRot += (Mth.sin(age * 0.031F) * 0.14F + Mth.sin(age * 0.083F) * 0.05F) * alive;
		neck.xRot += Mth.sin(age * 0.047F) * 0.07F * alive;
		head.zRot += Mth.sin(age * 0.039F) * 0.08F * alive;
		float sniff = Math.max(0.0F, Mth.sin(age * 0.05F) - 0.88F) * 8.3F * alive;
		head.xRot -= sniff * 0.18F + Mth.sin(age * 2.2F) * 0.035F * sniff;
		float leftTwitch = Math.max(0.0F, Mth.sin(age * 0.11F) - 0.9F) * 10.0F * alive;
		float rightTwitch = Math.max(0.0F, Mth.sin(age * 0.073F + 2.0F) - 0.9F) * 10.0F * alive;
		leftEar.zRot -= Mth.sin(age * 1.3F) * 0.35F * leftTwitch;
		rightEar.zRot += Mth.sin(age * 1.3F) * 0.35F * rightTwitch;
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

		gesture(state);
		hop(state);

		// floppy ears: they lag behind every jump and landing
		float flop = state.earFlop;
		leftEar.zRot -= flop * 0.9F;
		rightEar.zRot += flop * 0.9F;
		leftEar.xRot -= Math.abs(flop) * 0.25F;
		rightEar.xRot -= Math.abs(flop) * 0.25F;

		if (state.joy >= 0.0F) {
			// happy head shake after petting: fast, then fading out
			float j = state.joy;
			float fade = Mth.sin(j * Mth.PI);
			head.zRot += Mth.sin(j * Mth.PI * 7.0F) * 0.38F * fade;
			neck.zRot += Mth.sin(j * Mth.PI * 7.0F + 0.6F) * 0.1F * fade;
			head.xRot -= 0.25F * fade;
			leftEar.zRot += Mth.sin(j * Mth.PI * 9.0F) * 0.45F * fade;
			rightEar.zRot -= Mth.sin(j * Mth.PI * 9.0F) * 0.45F * fade;
			tail.xRot += 0.6F * fade + Mth.sin(j * Mth.PI * 12.0F) * 0.35F * fade;
		}
	}

	private static void swing(ModelPart leg, ModelPart shin, float phase, float speed) {
		leg.xRot = Mth.cos(phase) * 1.1F * speed;
		// the knee bends while the leg swings forward
		shin.xRot = Math.max(0.0F, Mth.sin(phase)) * 0.7F * speed;
	}

	/** Calm little things it does now and then: look around, graze, tilt its head at you. */
	private void gesture(ReindeerRenderState state) {
		if (state.gesture == ReindeerRenderState.Gesture.NONE) {
			return;
		}
		float p = state.gestureProgress;
		// ease in during the first fifth, ease out during the last fifth
		float env = smooth(Math.min(1.0F, Math.min(p, 1.0F - p) * 5.0F));
		float side = state.gestureSide;
		switch (state.gesture) {
			case LOOK -> {
				// a good look around: first to one side, then over the shoulder a little further
				float sweep = env * (0.8F + 0.25F * Mth.sin(p * Mth.PI * 2.0F));
				neck.yRot += side * 0.85F * sweep;
				head.yRot += side * 0.6F * sweep;
				neck.xRot -= 0.35F * env;
				head.xRot -= 0.15F * env;
				head.zRot -= side * 0.12F * env;
				leftEar.zRot -= 0.35F * env; // ears perk up
				rightEar.zRot += 0.35F * env;
			}
			case GRAZE -> {
				neck.xRot += 1.5F * env;
				neck.y += 1.2F * env;
				head.xRot += 0.55F * env;
				// nibbling and chewing in the middle of it
				head.xRot += Mth.sin(state.ageInTicks * 0.9F) * 0.14F * env * env;
				head.yRot += Mth.sin(state.ageInTicks * 0.23F) * 0.2F * env * env;
				leftEar.zRot += 0.2F * env;
				rightEar.zRot -= 0.2F * env;
			}
			case TILT -> {
				head.zRot += side * 0.7F * env;
				head.xRot -= 0.2F * env;
				neck.zRot += side * 0.12F * env;
				neck.yRot += side * 0.15F * env;
				leftEar.zRot -= (side > 0 ? 0.45F : 0.1F) * env;
				rightEar.zRot += (side < 0 ? 0.45F : 0.1F) * env;
			}
			default -> {
			}
		}
	}

	/** Jumping around: stiff-legged bounces (pronking) or long leaps, mixed. */
	private void hop(ReindeerRenderState state) {
		float a = smooth(state.airborne);
		if (a <= 0.0F || state.hopStyle == ReindeerRenderState.HopStyle.NONE) {
			return;
		}
		if (state.hopStyle == ReindeerRenderState.HopStyle.PRONK) {
			// all four legs stiff and straight, slightly spread, head up and proud
			for (ModelPart leg : List.of(leftFrontLeg, rightFrontLeg, leftHindLeg, rightHindLeg)) {
				leg.xRot = Mth.lerp(a, leg.xRot, 0.0F);
			}
			for (ModelPart shin : List.of(leftFrontShin, rightFrontShin, leftHindShin, rightHindShin)) {
				shin.xRot = Mth.lerp(a, shin.xRot, 0.0F);
			}
			leftFrontLeg.zRot -= 0.12F * a;
			rightFrontLeg.zRot += 0.12F * a;
			leftHindLeg.zRot -= 0.12F * a;
			rightHindLeg.zRot += 0.12F * a;
			neck.xRot -= 0.3F * a;
			tail.xRot -= 0.5F * a;
		} else {
			// long leap: front legs reach forward, hind legs push back, the body follows the flight curve
			float tilt = Math.clamp(-state.verticalSpeed * 2.2F, -0.4F, 0.4F);
			body.xRot += tilt * a;
			neck.xRot += (0.15F + tilt) * a;
			leftFrontLeg.xRot = Mth.lerp(a, leftFrontLeg.xRot, -1.05F);
			rightFrontLeg.xRot = Mth.lerp(a, rightFrontLeg.xRot, -0.9F);
			leftFrontShin.xRot = Mth.lerp(a, leftFrontShin.xRot, 0.7F);
			rightFrontShin.xRot = Mth.lerp(a, rightFrontShin.xRot, 0.6F);
			leftHindLeg.xRot = Mth.lerp(a, leftHindLeg.xRot, 0.95F);
			rightHindLeg.xRot = Mth.lerp(a, rightHindLeg.xRot, 1.05F);
			leftHindShin.xRot = Mth.lerp(a, leftHindShin.xRot, -0.2F);
			rightHindShin.xRot = Mth.lerp(a, rightHindShin.xRot, -0.2F);
			tail.xRot -= 0.3F * a;
		}
	}

	/** Sitting like a dog: hind legs folded forward under the body, chest up. */
	private void sit(float t) {
		body.xRot = -0.45F * t;
		body.y += 2.5F * t;
		neck.y += 0.75F * t;
		neck.z += 1.3F * t;
		head.xRot -= 0.1F * t;
		for (ModelPart leg : List.of(leftFrontLeg, rightFrontLeg)) {
			leg.y += 0.9F * t;
			leg.z += 0.4F * t;
			leg.yScale = Mth.lerp(t, 1.0F, 0.85F);
			leg.xRot *= 1.0F - t;
		}
		for (ModelPart leg : List.of(leftHindLeg, rightHindLeg)) {
			leg.y += 3.5F * t;
			leg.z -= 0.8F * t;
			leg.xRot = Mth.lerp(t, leg.xRot, -1.5F);
		}
		leftFrontShin.xRot *= 1.0F - t;
		rightFrontShin.xRot *= 1.0F - t;
		leftHindShin.xRot = Mth.lerp(t, leftHindShin.xRot, 0.0F);
		rightHindShin.xRot = Mth.lerp(t, rightHindShin.xRot, 0.0F);
	}

	/**
	 * Lying like a real deer: front legs folded at the knee with the hooves pointing back, hind legs folded beside the
	 * body. When asleep the neck curls back and the head rests on the side of the body.
	 */
	private void lie(float t, boolean sleeping) {
		body.y += 3.5F * t;
		body.zRot += 0.05F * t;
		neck.y += (sleeping ? 7.5F : 3.5F) * t;
		if (sleeping) {
			neck.xRot = Mth.lerp(t, neck.xRot, 0.2F);
			neck.yRot = Mth.lerp(t, neck.yRot, 2.1F);
			neck.zRot = Mth.lerp(t, neck.zRot, -0.35F);
			head.xRot = Mth.lerp(t, head.xRot, 0.05F);
			head.yRot = Mth.lerp(t, head.yRot, 0.0F);
			neck.x -= 1.5F * t;
			neck.z += 1.5F * t;
		}
		// front: forearm forward and down, shin folded back underneath
		for (ModelPart leg : List.of(leftFrontLeg, rightFrontLeg)) {
			leg.y += 3.0F * t;
			leg.xRot = Mth.lerp(t, leg.xRot, -1.2F);
		}
		leftFrontShin.xRot = Mth.lerp(t, leftFrontShin.xRot, 2.4F);
		rightFrontShin.xRot = Mth.lerp(t, rightFrontShin.xRot, 2.35F);
		// hind: folded forward and out to the side, the hooves point back again
		leftHindLeg.y += 3.0F * t;
		rightHindLeg.y += 3.0F * t;
		leftHindLeg.xRot = Mth.lerp(t, leftHindLeg.xRot, -1.3F);
		rightHindLeg.xRot = Mth.lerp(t, rightHindLeg.xRot, -1.25F);
		leftHindLeg.zRot = Mth.lerp(t, leftHindLeg.zRot, -0.75F);
		rightHindLeg.zRot = Mth.lerp(t, rightHindLeg.zRot, 0.35F);
		leftHindShin.xRot = Mth.lerp(t, leftHindShin.xRot, 2.5F);
		rightHindShin.xRot = Mth.lerp(t, rightHindShin.xRot, 2.5F);
		tail.xRot -= 0.4F * t;
	}

	private void setVisibility(ReindeerRenderState state) {
		boolean harnessOn = state.has(ReindeerDecorations.HARNESS);
		boolean scarfOn = state.has(ReindeerDecorations.SCARF);
		boolean lightsOn = state.has(ReindeerDecorations.LIGHTS);
		boolean blanketOn = state.has(ReindeerDecorations.BLANKET);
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
		t = Math.clamp(t, 0.0F, 1.0F);
		return t * t * (3.0F - 2.0F * t);
	}
}
