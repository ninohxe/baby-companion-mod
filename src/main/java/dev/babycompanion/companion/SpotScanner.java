package dev.babycompanion.companion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/**
 * Looks at the blocks around the player every couple of seconds and remembers beds, chests and carpets.
 * Only a small box around the player is scanned, so this is very cheap.
 */
public final class SpotScanner {
	private static final int VERTICAL = 3;
	private static final int MAX_PER_KIND = 48;
	/** Anything with a collision height up to this is treated as a carpet ("Teppich"). */
	private static final double CARPET_MAX_HEIGHT = 1.0 / 16.0 + 1.0E-4;

	private final List<Spot> beds = new ArrayList<>();
	private final List<Spot> chests = new ArrayList<>();
	private final List<Spot> carpets = new ArrayList<>();

	public void scan(Level level, BlockPos center, int radius, float companionHeight) {
		beds.clear();
		chests.clear();
		carpets.clear();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		BlockPos.MutableBlockPos above = new BlockPos.MutableBlockPos();
		int r2 = radius * radius;
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				if (dx * dx + dz * dz > r2) {
					continue;
				}
				for (int dy = -VERTICAL; dy <= VERTICAL; dy++) {
					pos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
					BlockState state = level.getBlockState(pos);
					if (state.isAir()) {
						continue;
					}
					Spot.Kind kind = classify(level, pos, state);
					if (kind == null) {
						continue;
					}
					VoxelShape shape = state.getCollisionShape(level, pos);
					double top = shape.isEmpty() ? 0.0 : shape.max(Direction.Axis.Y);
					// the companion needs head room above the block
					above.set(pos.getX(), pos.getY() + 1, pos.getZ());
					if (!hasRoom(level, above, top, companionHeight)) {
						continue;
					}
					Spot spot = new Spot(kind, pos.immutable(), new Vec3(pos.getX() + 0.5, pos.getY() + top, pos.getZ() + 0.5));
					List<Spot> list = switch (kind) {
						case BED -> beds;
						case CHEST -> chests;
						default -> carpets;
					};
					if (list.size() < MAX_PER_KIND) {
						list.add(spot);
					}
				}
			}
		}
	}

	/** Beds, chests, carpets and cushions: places the companion likes to rest on, so it may walk onto them. */
	public static boolean isRestSpot(BlockGetter level, BlockPos pos, BlockState state) {
		return classify(level, pos, state) != null;
	}

	private static Spot.Kind classify(BlockGetter level, BlockPos pos, BlockState state) {
		if (state.is(BlockTags.BEDS)) {
			return Spot.Kind.BED;
		}
		if (state.getBlock() instanceof ChestBlock || state.getBlock() instanceof EnderChestBlock) {
			return Spot.Kind.CHEST;
		}
		if (state.getBlock() instanceof CarpetBlock || state.is(BlockTags.WOOL_CARPETS)) {
			return Spot.Kind.CARPET;
		}
		// Cushions / pillows from furniture mods count as soft spots, just like carpets.
		String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
		if (path.contains("cushion") || path.contains("pillow") || path.contains("bean_bag") || path.contains("beanbag")) {
			return Spot.Kind.CARPET;
		}
		// Carpets from other mods: very flat blocks that you can stand on.
		VoxelShape shape = state.getCollisionShape(level, pos);
		if (!shape.isEmpty() && shape.max(Direction.Axis.Y) <= CARPET_MAX_HEIGHT && shape.min(Direction.Axis.Y) <= 0.0) {
			return Spot.Kind.CARPET;
		}
		return null;
	}

	private static boolean hasRoom(Level level, BlockPos.MutableBlockPos above, double top, float height) {
		// space needed above the block (top is the height inside the spot block itself)
		double needed = top + height - 1.0;
		int blocks = (int) Math.ceil(Math.max(0.0, needed));
		for (int i = 0; i < Math.max(1, blocks); i++) {
			BlockState s = level.getBlockState(above);
			if (!s.getCollisionShape(level, above).isEmpty()) {
				return false;
			}
			if (!s.getFluidState().isEmpty()) {
				return false;
			}
			above.move(Direction.UP);
		}
		return true;
	}

	public List<Spot> beds() {
		return beds;
	}

	public List<Spot> chests() {
		return chests;
	}

	public List<Spot> carpets() {
		return carpets;
	}
}
