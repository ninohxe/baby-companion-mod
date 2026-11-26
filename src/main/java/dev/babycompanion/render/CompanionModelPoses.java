package dev.babycompanion.render;

import dev.babycompanion.companion.CompanionType;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * Our own resting poses, applied after the vanilla animation of the model (see the model mixins).
 * <ul>
 *     <li>LOAF: legs tucked under the body, like a loaf of bread.</li>
 *     <li>SPLOOT: lying flat on the belly, front legs stretched forward, hind legs backward, chin down.</li>
 * </ul>
 * Both slowly "breathe". The body is lowered by the renderer mixin so it rests on the ground.
 * Written from scratch for this mod (inspired by the cosy look of animation packs, no assets copied).
 */
public final class CompanionModelPoses {
	private static final String[] FRONT_LEGS = {"right_front_leg", "left_front_leg"};
	private static final String[] HIND_LEGS = {"right_hind_leg", "left_hind_leg"};
	private static final String[] OTHER_LEGS = {"right_leg", "left_leg", "frontlegs"};

	private CompanionModelPoses() {
	}

	public static void apply(Model<?> model, Object renderState) {
		if (!(renderState instanceof LivingEntityRenderState state)) {
			return;
		}
		CompanionRenderData data = state.getData(CompanionRenderData.KEY);
		if (data == null || data.poseStyle() == null || data.poseAmount() <= 0.0F) {
			return;
		}
		float t = smooth(data.poseAmount());
		ModelPart root = model.root();
		ModelPart head = find(root, "head");
		ModelPart body = find(root, "body");
		float breath = Mth.sin(state.ageInTicks * 0.09F) * t;

		if (data.poseStyle() == CompanionType.Pose.LOAF) {
			for (String name : FRONT_LEGS) {
				tuck(find(root, name), t);
			}
			for (String name : HIND_LEGS) {
				tuck(find(root, name), t);
			}
			for (String name : OTHER_LEGS) {
				tuck(find(root, name), t);
			}
			if (head != null) {
				head.xRot += 0.12F * t;
			}
		} else {
			for (String name : FRONT_LEGS) {
				ModelPart leg = find(root, name);
				if (leg != null) {
					leg.xRot = Mth.lerp(t, leg.xRot, -1.45F);
					leg.zRot = Mth.lerp(t, leg.zRot, name.startsWith("right") ? 0.12F : -0.12F);
				}
			}
			for (String name : HIND_LEGS) {
				ModelPart leg = find(root, name);
				if (leg != null) {
					leg.xRot = Mth.lerp(t, leg.xRot, 1.45F);
					leg.zRot = Mth.lerp(t, leg.zRot, name.startsWith("right") ? 0.2F : -0.2F);
				}
			}
			if (head != null) {
				head.xRot = Mth.lerp(t, head.xRot, 0.35F) + breath * 0.03F;
				head.zRot += 0.12F * t;
			}
		}
		if (body != null) {
			body.yScale = 1.0F + 0.03F * breath;
			body.xScale = 1.0F + 0.015F * breath;
		}
	}

	/** Model pixels the whole model has to sink so it rests on the ground. */
	public static float lowering(CompanionRenderData data) {
		if (data.poseStyle() == null || data.poseAmount() <= 0.0F) {
			return 0.0F;
		}
		float legs = data.type().legLength();
		float amount = data.poseStyle() == CompanionType.Pose.LOAF ? legs : Math.max(0.0F, legs - 1.0F);
		return amount * smooth(data.poseAmount());
	}

	private static void tuck(@Nullable ModelPart leg, float t) {
		if (leg != null) {
			leg.yScale = Mth.lerp(t, 1.0F, 0.05F);
			leg.xRot *= 1.0F - t;
		}
	}

	private static float smooth(float t) {
		return t * t * (3.0F - 2.0F * t);
	}

	/** Finds a part by name anywhere below root (rabbit legs and heads are nested). */
	public static @Nullable ModelPart find(ModelPart root, String name) {
		if (root.hasChild(name)) {
			return root.getChild(name);
		}
		for (String child : new String[]{"body", "frontlegs", "backlegs"}) {
			if (root.hasChild(child)) {
				ModelPart sub = root.getChild(child);
				if (sub.hasChild(name)) {
					return sub.getChild(name);
				}
			}
		}
		return null;
	}
}
