package dev.babycompanion.render.reindeer;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** Everything the reindeer model needs, copied from the companion when the frame is prepared. */
public class ReindeerRenderState extends LivingEntityRenderState {
	public enum PoseStyle { NONE, SIT, LIE }

	/** Calm little gestures while standing around. */
	public enum Gesture { NONE, LOOK, GRAZE, TILT }

	/** Kind of the current jump while hopping around. */
	public enum HopStyle { NONE, PRONK, LEAP }

	public PoseStyle poseStyle = PoseStyle.NONE;
	public float poseAmount;
	public boolean sleeping;
	/** 0..1 progress of the happy head shake, -1 when not shaking. */
	public float joy = -1.0F;
	public int decorations;
	public boolean redNose;
	/** ARGB colour of the dyed decorations. */
	public int dyeColor = 0xFFB02E26;

	public Gesture gesture = Gesture.NONE;
	/** 0..1 progress of the gesture. */
	public float gestureProgress;
	/** -1 or 1: to which side it looks or tilts its head. */
	public float gestureSide = 1.0F;
	public HopStyle hopStyle = HopStyle.NONE;
	/** 0 on the ground .. 1 in the air (smoothed). */
	public float airborne;
	/** Blocks per tick, positive while rising. */
	public float verticalSpeed;
	/** How far the ears are swung up (positive) or down (negative) by jumping and landing. */
	public float earFlop;

	public boolean has(int decoration) {
		return (decorations & decoration) != 0;
	}
}
