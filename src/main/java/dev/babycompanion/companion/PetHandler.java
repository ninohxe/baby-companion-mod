package dev.babycompanion.companion;

import dev.babycompanion.config.CompanionConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * Right click on the companion pets it, shift + right click picks it up (and puts it down again). The click is
 * cancelled before vanilla handles it, so nothing is ever sent to the server for it.
 */
public final class PetHandler {
	private static int cooldown;

	private PetHandler() {
	}

	public static void tickCooldown() {
		if (cooldown > 0) {
			cooldown--;
		}
	}

	/**
	 * Called from {@code Minecraft.startUseItem} (see mixin). Returns true if the click was used for petting and
	 * vanilla must not handle it.
	 */
	public static boolean tryPet(Minecraft minecraft) {
		CompanionBrain brain = CompanionManager.brain();
		LocalPlayer player = minecraft.player;
		if (brain == null || player == null) {
			return false;
		}
		boolean sneaking = player.isShiftKeyDown() || minecraft.options.keyShift.isDown();
		if (sneaking) {
			// Shift + right click: pick up / put down (can be switched off in the settings)
			if (brain.isHeld()) {
				if (cooldown <= 0) {
					cooldown = 8;
					brain.putDown(player);
				}
				return true;
			}
			if (CompanionConfig.get().pickup && brain.type().allowsPickup() && isAimingAt(minecraft, player, brain.mob())) {
				if (cooldown <= 0) {
					cooldown = 8;
					brain.pickUp(player);
				}
				return true;
			}
			return false;
		}
		if (!brain.isHeld() && !isAimingAt(minecraft, player, brain.mob())) {
			return false;
		}
		if (brain.isHeld() && !isAimingAt(minecraft, player, brain.mob())) {
			return false; // carrying it does not block normal right clicks
		}
		if (cooldown <= 0) {
			cooldown = 6;
			brain.onPetted(player);
		}
		return true;
	}

	/** Left click on the ball kicks it in the direction you look. */
	public static boolean tryKickBall(Minecraft minecraft) {
		WorldProps.Ball ball = WorldProps.ball();
		LocalPlayer player = minecraft.player;
		if (ball == null || player == null || ball.isCarried() || !isAimingAt(minecraft, player, ball.box().inflate(0.1))) {
			return false;
		}
		Vec3 look = player.getViewVector(1.0F);
		ball.kick(new Vec3(look.x, 0.0, look.z).normalize().scale(0.55).add(0.0, 0.28 + Math.max(0.0, look.y) * 0.4, 0.0));
		return true;
	}

	public static boolean isAimingAt(Minecraft minecraft, LocalPlayer player, Mob mob) {
		return isAimingAt(minecraft, player, mob.getBoundingBox().inflate(0.15));
	}

	public static boolean isAimingAt(Minecraft minecraft, LocalPlayer player, AABB box) {
		double reach = player.entityInteractionRange();
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getViewVector(1.0F).scale(reach));
		Optional<Vec3> hit = box.clip(eye, end);
		if (hit.isEmpty() && !box.contains(eye)) {
			return false;
		}
		double distance = hit.map(eye::distanceTo).orElse(0.0);
		HitResult vanilla = minecraft.hitResult;
		if (vanilla != null && vanilla.getType() != HitResult.Type.MISS) {
			return vanilla.getLocation().distanceTo(eye) + 0.05 >= distance;
		}
		return true;
	}
}
