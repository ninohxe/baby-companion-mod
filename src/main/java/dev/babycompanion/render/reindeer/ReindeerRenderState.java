package dev.babycompanion.render.reindeer;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** Everything the reindeer model needs, copied from the companion when the frame is prepared. */
public class ReindeerRenderState extends LivingEntityRenderState {
	public enum PoseStyle { NONE, SIT, LIE }

	public PoseStyle poseStyle = PoseStyle.NONE;
	public float poseAmount;
	public boolean sleeping;
	/** 0..1 progress of the happy head shake, -1 when not shaking. */
	public float joy = -1.0F;
	public int decorations;
	public boolean redNose;
	/** ARGB colour of the dyed decorations. */
	public int dyeColor = 0xFFB02E26;

	public boolean has(int decoration) {
		return (decorations & decoration) != 0;
	}
}
