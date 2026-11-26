package dev.babycompanion.companion;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * A place the companion likes to go to.
 *
 * @param block the block the spot belongs to (the chest, bed or carpet block)
 * @param point the exact point the companion's feet should end up at
 */
public record Spot(Kind kind, BlockPos block, Vec3 point) {
	public enum Kind {
		BED, CHEST, CARPET, GROUND, CUSHION
	}
}
