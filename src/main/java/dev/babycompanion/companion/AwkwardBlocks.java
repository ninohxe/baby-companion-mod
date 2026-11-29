package dev.babycompanion.companion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.PoiTypeTags;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.AbstractCauldronBlock;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Odd, partial blocks the companion walks around instead of over (shelves, villager workstations, anvils, pots,
 * lanterns, open trapdoors, ...): small animals tend to get stuck on them. Fences and walls count as full blocks.
 * Beds, chests, carpets, cushions, slabs and stairs stay walkable. Cached per block state, so it costs almost nothing.
 */
public final class AwkwardBlocks {
	private static final Map<BlockState, Boolean> AWKWARD = new IdentityHashMap<>();

	private AwkwardBlocks() {
	}

	/** True for blocks the companion should walk around instead of over. */
	public static boolean isAwkward(BlockGetter level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.isAir()) {
			return false;
		}
		Boolean cached = AWKWARD.get(state);
		if (cached == null) {
			cached = classify(level, pos, state);
			AWKWARD.put(state, cached);
		}
		return cached;
	}

	private static boolean classify(BlockGetter level, BlockPos pos, BlockState state) {
		Block block = state.getBlock();
		// open trapdoors stand up like a thin wall (or leave a hole): go around; closed ones are just a flat plate
		if (block instanceof TrapDoorBlock) {
			return state.getValue(TrapDoorBlock.OPEN);
		}
		// treated like full blocks: never climb onto or squeeze past them
		if (block instanceof FenceBlock || block instanceof WallBlock || block instanceof AnvilBlock || isWorkstation(state)
				|| block instanceof AbstractCauldronBlock || block instanceof BrewingStandBlock || block instanceof BellBlock) {
			return true;
		}
		// vanilla already handles these well, and the companion likes to rest on beds, chests and carpets
		if (block instanceof SlabBlock || block instanceof StairBlock || block instanceof DoorBlock || block instanceof FenceGateBlock
				|| SpotScanner.isRestSpot(level, pos, state)) {
			return false;
		}
		VoxelShape shape = state.getCollisionShape(level, pos);
		if (shape.isEmpty() || Block.isShapeFullBlock(shape) || shape.max(Direction.Axis.Y) <= 0.1) {
			return false; // air-like, full blocks, carpets and other very flat things
		}
		// one flat box over the whole block (snow layers, daylight sensors, ...) is fine to walk over
		List<AABB> boxes = shape.toAabbs();
		if (boxes.size() == 1) {
			AABB box = boxes.getFirst();
			if (box.minX <= 0.01 && box.minZ <= 0.01 && box.maxX >= 0.99 && box.maxZ >= 0.99) {
				return false;
			}
		}
		return true; // shelves, pots, lanterns, hoppers, ...
	}

	/** Villager job site blocks (lectern, composter, grindstone, stonecutter, ...). */
	private static boolean isWorkstation(BlockState state) {
		return PoiTypes.forState(state).map(poi -> poi.is(PoiTypeTags.ACQUIRABLE_JOB_SITE)).orElse(false);
	}
}
