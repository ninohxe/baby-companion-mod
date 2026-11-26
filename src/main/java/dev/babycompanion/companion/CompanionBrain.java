package dev.babycompanion.companion;

import dev.babycompanion.config.CompanionConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Small, cheap state machine that drives the companion. Runs once per client tick.
 * <p>
 * Movement is done with {@link Mob#move(MoverType, Vec3)}, which uses the normal block collision of the client world,
 * so the companion cannot walk through blocks. Paths are computed with the vanilla path finder, but only when needed
 * and at most every few ticks.
 */
public final class CompanionBrain {
	private enum Mode {
		IDLE, WANDER, GOTO_SPOT, RESTING, FOLLOW
	}

	private static final double WALK_SPEED = 0.11;
	private static final double SPRINT_SPEED = 0.26;
	private static final double FOLLOW_STOP_DISTANCE = 2.6;
	private static final int SCAN_INTERVAL = 40;
	private static final int PET_DURATION = 12;

	private final Mob mob;
	private final CompanionType type;
	private final SpotScanner scanner = new SpotScanner();
	private final RandomSource random = RandomSource.create();

	private Mode mode = Mode.IDLE;
	private int modeTicks = 40;
	private Spot spot;
	private Spot lastSpot;
	private Vec3 moveTarget;
	private int moveAccuracy;
	private double speed = WALK_SPEED;

	private Path path;
	private int pathIndex;
	private BlockPos pathGoal;
	private int repathCooldown;
	private int stuckTicks;
	private Vec3 lastProgressPos = Vec3.ZERO;
	private int failedPaths;

	private double velX, velY, velZ;
	private CompanionPoses.Kind pose = CompanionPoses.Kind.STAND;

	private int scanCooldown;
	private int ambientCooldown = 600;
	private int petTicks;
	private int lookAtPlayerTicks;

	public CompanionBrain(Mob mob, CompanionType type) {
		this.mob = mob;
		this.type = type;
	}

	public Mob mob() {
		return mob;
	}

	/** Short description of what the companion is doing, for debugging and tests. */
	public String debugState() {
		return mode + "/" + pose + (spot != null ? "@" + spot.kind() : "");
	}

	public boolean isBeingPetted() {
		return petTicks > 0;
	}

	// ------------------------------------------------------------------------------------------------------------
	// main tick
	// ------------------------------------------------------------------------------------------------------------

	public void tick(Player player, CompanionConfig config) {
		Level level = mob.level();
		double distance = mob.position().distanceTo(player.position());

		if (distance > config.teleportDistance || (distance > 6.0 && failedPaths >= 4)) {
			if (teleportNear(player)) {
				failedPaths = 0;
				setMode(Mode.IDLE, 20);
				return;
			}
		}

		if (--scanCooldown <= 0) {
			scanCooldown = SCAN_INTERVAL;
			scanner.scan(level, player.blockPosition(), Math.min(config.wanderRadius, 12), mob.getBbHeight());
		}

		if (petTicks > 0) {
			petTicks--;
		}
		if (lookAtPlayerTicks > 0) {
			lookAtPlayerTicks--;
		}

		updateMode(player, config, distance);
		boolean moving = runMovement();
		updateRotation(player, moving);
		ambientSounds(player, config);
	}

	private void updateMode(Player player, CompanionConfig config, double distance) {
		int wander = config.wanderRadius;
		boolean tooFar = distance > wander + 0.5;

		if (mode != Mode.FOLLOW && tooFar) {
			setMode(Mode.FOLLOW, 0);
		}

		switch (mode) {
			case FOLLOW -> {
				speed = distance > config.sprintDistance ? SPRINT_SPEED : WALK_SPEED * 1.3;
				setMoveTarget(player.position(), 1);
				if (distance < FOLLOW_STOP_DISTANCE && mob.onGround()) {
					stopMoving();
					setMode(Mode.IDLE, 30 + random.nextInt(60));
					lookAtPlayerTicks = 60;
				}
			}
			case IDLE -> {
				stopMoving();
				if (--modeTicks <= 0) {
					chooseActivity(player, config);
				}
			}
			case WANDER -> {
				speed = WALK_SPEED;
				if (moveTarget == null || reached(moveTarget, 0.6) || --modeTicks <= 0) {
					stopMoving();
					setMode(Mode.IDLE, 40 + random.nextInt(80));
				}
			}
			case GOTO_SPOT -> {
				speed = WALK_SPEED;
				if (spot == null || !spotStillValid(spot) || spot.point().distanceTo(player.position()) > wander + 1) {
					stopMoving();
					setMode(Mode.IDLE, 20);
				} else if (reachedSpot(spot)) {
					stopMoving();
					startResting(spot);
				} else if (--modeTicks <= 0) {
					// could not get there in time
					lastSpot = spot;
					stopMoving();
					setMode(Mode.IDLE, 40);
				}
			}
			case RESTING -> {
				stopMoving();
				boolean spotGone = spot != null && spot.kind() != Spot.Kind.GROUND && !spotStillValid(spot);
				if (--modeTicks <= 0 || spotGone || !mob.onGround() && mob.getDeltaMovement().y < -0.1) {
					setPose(CompanionPoses.Kind.STAND);
					lastSpot = spot;
					setMode(Mode.IDLE, 40 + random.nextInt(80));
				}
			}
		}
	}

	private void chooseActivity(Player player, CompanionConfig config) {
		boolean night = isNight(mob.level());
		List<Spot> beds = scanner.beds();
		List<Spot> chests = scanner.chests();
		List<Spot> carpets = scanner.carpets();

		int wBed = beds.isEmpty() ? 0 : (night ? 70 : 20);
		int wChest = chests.isEmpty() ? 0 : 22;
		int wCarpet = carpets.isEmpty() ? 0 : 32; // carpets are preferred over plain ground
		int wWander = 22;
		int wSitHere = type.sitPose() == CompanionType.Pose.NONE ? 4 : 12;
		int total = wBed + wChest + wCarpet + wWander + wSitHere;
		int roll = random.nextInt(total);

		Spot chosen = null;
		if ((roll -= wBed) < 0) {
			chosen = pick(beds, player, config);
		} else if ((roll -= wChest) < 0) {
			chosen = pick(chests, player, config);
		} else if ((roll -= wCarpet) < 0) {
			chosen = pick(carpets, player, config);
		} else if ((roll -= wWander) < 0) {
			Vec3 target = randomGroundTarget(player, config);
			if (target != null) {
				setMoveTarget(target, 0);
				setMode(Mode.WANDER, 200);
				return;
			}
		} else {
			startResting(new Spot(Spot.Kind.GROUND, mob.blockPosition(), mob.position()));
			return;
		}

		if (chosen != null) {
			spot = chosen;
			int accuracy = chosen.kind() == Spot.Kind.CARPET ? 0 : 1;
			setMoveTarget(chosen.point(), accuracy);
			setMode(Mode.GOTO_SPOT, 300);
		} else {
			setMode(Mode.IDLE, 20 + random.nextInt(40));
		}
	}

	private Spot pick(List<Spot> spots, Player player, CompanionConfig config) {
		Spot best = null;
		double bestScore = Double.MAX_VALUE;
		for (Spot s : spots) {
			if (lastSpot != null && s.block().equals(lastSpot.block())) {
				continue;
			}
			if (s.point().distanceTo(player.position()) > config.wanderRadius) {
				continue;
			}
			if (player.getBoundingBox().intersects(new AABB(s.block().above()))) {
				continue; // the player stands there
			}
			double score = s.point().distanceToSqr(mob.position()) + random.nextDouble() * 24.0;
			if (score < bestScore) {
				bestScore = score;
				best = s;
			}
		}
		return best;
	}

	private Vec3 randomGroundTarget(Player player, CompanionConfig config) {
		Level level = mob.level();
		for (int attempt = 0; attempt < 8; attempt++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double dist = 2.0 + random.nextDouble() * Math.max(1.0, config.wanderRadius - 2.0);
			int x = Mth.floor(player.getX() + Math.cos(angle) * dist);
			int z = Mth.floor(player.getZ() + Math.sin(angle) * dist);
			int baseY = Mth.floor(player.getY());
			for (int dy = 2; dy >= -3; dy--) {
				BlockPos feet = new BlockPos(x, baseY + dy, z);
				if (isStandable(level, feet)) {
					return new Vec3(x + 0.5, feet.getY(), z + 0.5);
				}
			}
		}
		return null;
	}

	private void startResting(Spot restSpot) {
		spot = restSpot;
		CompanionPoses.Kind kind = switch (restSpot.kind()) {
			case BED -> CompanionPoses.Kind.LIE;
			case CHEST -> CompanionPoses.Kind.SIT;
			case CARPET -> random.nextInt(3) == 0 ? CompanionPoses.Kind.LIE : CompanionPoses.Kind.SIT;
			case GROUND -> random.nextInt(4) == 0 ? CompanionPoses.Kind.LIE : CompanionPoses.Kind.SIT;
		};
		setPose(kind);
		int base = switch (restSpot.kind()) {
			case BED -> isNight(mob.level()) ? 1200 : 400; // naps during the day, sleeps at night
			case GROUND -> 160;
			default -> 360;
		};
		setMode(Mode.RESTING, base + random.nextInt(base));
	}

	// ------------------------------------------------------------------------------------------------------------
	// movement
	// ------------------------------------------------------------------------------------------------------------

	private void setMode(Mode newMode, int ticks) {
		if (newMode != Mode.RESTING && pose != CompanionPoses.Kind.STAND) {
			setPose(CompanionPoses.Kind.STAND);
		}
		this.mode = newMode;
		this.modeTicks = ticks;
		if (newMode != Mode.GOTO_SPOT && newMode != Mode.RESTING) {
			spot = null;
		}
		stuckTicks = 0;
	}

	private void setPose(CompanionPoses.Kind kind) {
		pose = kind;
		CompanionPoses.apply(mob, type, kind);
	}

	private void setMoveTarget(Vec3 target, int accuracy) {
		this.moveTarget = target;
		this.moveAccuracy = accuracy;
	}

	private void stopMoving() {
		moveTarget = null;
		path = null;
		pathGoal = null;
	}

	/**
	 * @return whether the companion is actively walking
	 */
	private boolean runMovement() {
		Level level = mob.level();
		boolean inWater = isInFluid(level);
		boolean wantsToMove = moveTarget != null && pose == CompanionPoses.Kind.STAND;
		double wantX = 0, wantZ = 0;
		boolean jump = false;

		if (wantsToMove) {
			Vec3 waypoint = nextWaypoint(level);
			double dx = waypoint.x - mob.getX();
			double dz = waypoint.z - mob.getZ();
			double horizontal = Math.sqrt(dx * dx + dz * dz);
			if (horizontal > 0.05) {
				double s = Math.min(speed, horizontal * 0.6 + 0.02);
				wantX = dx / horizontal * s;
				wantZ = dz / horizontal * s;
			}
			double dy = waypoint.y - mob.getY();
			if (mob.onGround() && (mob.horizontalCollision && horizontal > 0.1 || dy > 0.6 && horizontal < 1.6)) {
				jump = true;
			}
			trackProgress();
		}

		// horizontal velocity: accelerate on the ground, little control in the air
		double control = mob.onGround() ? 0.45 : (inWater ? 0.2 : 0.08);
		velX += (wantX - velX) * control;
		velZ += (wantZ - velZ) * control;
		if (!wantsToMove && mob.onGround()) {
			velX *= 0.5;
			velZ *= 0.5;
		}

		// vertical velocity
		if (inWater) {
			velY = Math.min(velY + 0.04, 0.12);
		} else if (jump) {
			velY = 0.42;
		} else if (mob.onGround() && velY <= 0) {
			velY = -0.08; // keeps onGround detection stable
		} else {
			velY = (velY - 0.08) * 0.98;
		}

		Vec3 before = mob.position();
		mob.move(MoverType.SELF, new Vec3(velX, velY, velZ));
		Vec3 moved = mob.position().subtract(before);
		if (mob.onGround() && velY < 0) {
			velY = 0;
		}
		if (mob.verticalCollision && velY > 0) {
			velY = 0;
		}
		mob.setDeltaMovement(moved);
		return moved.x * moved.x + moved.z * moved.z > 1.0E-4;
	}

	/** Returns the point the companion should walk to right now (next path node or the final target). */
	private Vec3 nextWaypoint(Level level) {
		Vec3 target = moveTarget;
		double directDistance = target.distanceTo(mob.position());
		// close by and nothing in between: just go straight there (also handles hopping onto chests / beds)
		if (directDistance < 2.2) {
			return target;
		}

		BlockPos goal = BlockPos.containing(target);
		if (repathCooldown > 0) {
			repathCooldown--;
		}
		boolean goalMoved = pathGoal == null || pathGoal.distSqr(goal) > 2.25;
		if ((path == null || goalMoved) && repathCooldown <= 0) {
			path = computePath(goal, moveAccuracy);
			pathGoal = goal;
			pathIndex = 0;
			repathCooldown = 10;
			if (path == null) {
				failedPaths++;
			} else {
				failedPaths = 0;
			}
		}
		if (path == null) {
			return target;
		}
		while (pathIndex < path.getNodeCount()) {
			Node node = path.getNode(pathIndex);
			double nx = node.x + 0.5 - mob.getX();
			double nz = node.z + 0.5 - mob.getZ();
			double ny = node.y - mob.getY();
			boolean last = pathIndex == path.getNodeCount() - 1;
			if (nx * nx + nz * nz < (last ? 0.12 : 0.36) && Math.abs(ny) < 1.1) {
				pathIndex++;
			} else {
				return new Vec3(node.x + 0.5, node.y, node.z + 0.5);
			}
		}
		path = null;
		return target;
	}

	private Path computePath(BlockPos goal, int accuracy) {
		try {
			return mob.getNavigation().createPath(goal, accuracy);
		} catch (RuntimeException e) {
			return null;
		}
	}

	private void trackProgress() {
		if (++stuckTicks % 40 == 0) {
			if (mob.position().distanceTo(lastProgressPos) < 0.3) {
				// stuck: try a new path, give up on the current goal after a while
				path = null;
				repathCooldown = 0;
				failedPaths++;
				if (mode == Mode.WANDER || mode == Mode.GOTO_SPOT) {
					lastSpot = spot;
					stopMoving();
					setMode(Mode.IDLE, 30);
				}
			}
			lastProgressPos = mob.position();
		}
	}

	private boolean reached(Vec3 target, double tolerance) {
		double dx = target.x - mob.getX();
		double dz = target.z - mob.getZ();
		return dx * dx + dz * dz < tolerance * tolerance && Math.abs(target.y - mob.getY()) < 1.0;
	}

	private boolean reachedSpot(Spot s) {
		double dx = s.point().x - mob.getX();
		double dz = s.point().z - mob.getZ();
		return mob.onGround() && dx * dx + dz * dz < 0.2 && Math.abs(s.point().y - mob.getY()) < 0.3;
	}

	private boolean spotStillValid(Spot s) {
		BlockState state = mob.level().getBlockState(s.block());
		return switch (s.kind()) {
			case BED, CHEST, CARPET -> !state.isAir();
			case GROUND -> true;
		};
	}

	// ------------------------------------------------------------------------------------------------------------
	// looking around
	// ------------------------------------------------------------------------------------------------------------

	private void updateRotation(Player player, boolean moving) {
		float bodyYaw = mob.getYRot();
		if (moving && pose == CompanionPoses.Kind.STAND) {
			Vec3 m = mob.getDeltaMovement();
			float wanted = (float) (Mth.atan2(m.z, m.x) * Mth.RAD_TO_DEG) - 90.0F;
			bodyYaw = Mth.approachDegrees(bodyYaw, wanted, 25.0F);
			mob.setYRot(bodyYaw);
		}

		float headYaw = bodyYaw;
		float headPitch = 0.0F;
		boolean look = lookAtPlayerTicks > 0 || petTicks > 0 || !moving && mob.distanceTo(player) < 8.0F;
		if (pose == CompanionPoses.Kind.LIE && petTicks <= 0) {
			look = false;
		}
		if (look) {
			double dx = player.getX() - mob.getX();
			double dz = player.getZ() - mob.getZ();
			double dy = player.getEyeY() - mob.getEyeY();
			float toPlayer = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
			float diff = Mth.wrapDegrees(toPlayer - bodyYaw);
			if (!moving && Math.abs(diff) > 70.0F && pose == CompanionPoses.Kind.STAND) {
				// turn the whole body a bit when standing
				bodyYaw = Mth.approachDegrees(bodyYaw, toPlayer, 6.0F);
				mob.setYRot(bodyYaw);
				diff = Mth.wrapDegrees(toPlayer - bodyYaw);
			}
			headYaw = bodyYaw + Mth.clamp(diff, -70.0F, 70.0F);
			headPitch = (float) -(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * Mth.RAD_TO_DEG);
			headPitch = Mth.clamp(headPitch, -40.0F, 40.0F);
		}
		mob.setYHeadRot(Mth.approachDegrees(mob.getYHeadRot(), headYaw, 12.0F));
		mob.setXRot(Mth.approach(mob.getXRot(), headPitch, 6.0F));
	}

	// ------------------------------------------------------------------------------------------------------------
	// petting & sounds
	// ------------------------------------------------------------------------------------------------------------

	public void onPetted(Player player) {
		petTicks = PET_DURATION;
		lookAtPlayerTicks = 60;
		if (mode == Mode.WANDER || mode == Mode.GOTO_SPOT) {
			stopMoving();
			setMode(Mode.IDLE, 40);
		} else if (mode == Mode.IDLE) {
			modeTicks = Math.max(modeTicks, 40);
		}
		Level level = mob.level();
		for (int i = 0; i < 3; i++) {
			level.addParticle(CompanionSounds.heartParticle(),
					mob.getX() + (random.nextDouble() - 0.5) * mob.getBbWidth(),
					mob.getY() + mob.getBbHeight() + 0.1 + random.nextDouble() * 0.2,
					mob.getZ() + (random.nextDouble() - 0.5) * mob.getBbWidth(),
					0.0, 0.05, 0.0);
		}
		if (dev.babycompanion.config.CompanionConfig.get().sounds) {
			CompanionSounds.play(mob, type.petSound(), 0.7F);
		}
	}

	/** 0..1 squash amount for the petting animation. */
	public float petSquash(float partialTick) {
		if (petTicks <= 0) {
			return 0.0F;
		}
		float t = 1.0F - (petTicks - partialTick) / PET_DURATION;
		return Mth.sin(Mth.clamp(t, 0.0F, 1.0F) * Mth.PI);
	}

	private void ambientSounds(Player player, CompanionConfig config) {
		if (!config.sounds || --ambientCooldown > 0) {
			return;
		}
		ambientCooldown = 700 + random.nextInt(1400);
		if (pose != CompanionPoses.Kind.LIE && mob.distanceTo(player) < 16.0F) {
			CompanionSounds.play(mob, type.ambientSound(), 0.45F);
		}
	}

	// ------------------------------------------------------------------------------------------------------------
	// helpers
	// ------------------------------------------------------------------------------------------------------------

	public boolean teleportNear(Player player) {
		Level level = mob.level();
		BlockPos base = player.blockPosition();
		for (int radius = 1; radius <= 3; radius++) {
			for (int attempt = 0; attempt < 10; attempt++) {
				int x = base.getX() + random.nextInt(radius * 2 + 1) - radius;
				int z = base.getZ() + random.nextInt(radius * 2 + 1) - radius;
				if (x == base.getX() && z == base.getZ()) {
					continue;
				}
				for (int dy = 1; dy >= -2; dy--) {
					BlockPos feet = new BlockPos(x, base.getY() + dy, z);
					if (isStandable(level, feet)) {
						placeAt(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
						return true;
					}
				}
			}
		}
		return false;
	}

	public void placeAt(double x, double y, double z) {
		stopMoving();
		setPose(CompanionPoses.Kind.STAND);
		mob.setPos(x, y, z);
		mob.setOldPosAndRot();
		velX = velY = velZ = 0;
		lastProgressPos = mob.position();
	}

	private boolean isStandable(Level level, BlockPos feet) {
		BlockState below = level.getBlockState(feet.below());
		if (below.getCollisionShape(level, feet.below()).isEmpty() || !below.getFluidState().isEmpty()) {
			return false;
		}
		AABB box = mob.getDimensions(mob.getPose()).makeBoundingBox(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
		return level.noCollision(mob, box) && !level.containsAnyLiquid(box);
	}

	private boolean isInFluid(Level level) {
		BlockPos pos = BlockPos.containing(mob.getX(), mob.getY() + mob.getBbHeight() * 0.4, mob.getZ());
		return level.getFluidState(pos).is(FluidTags.WATER) || level.getFluidState(pos).is(FluidTags.LAVA);
	}

	private static boolean isNight(Level level) {
		return level.isDarkOutside();
	}

	@SuppressWarnings("unused")
	private static boolean isSolidAbove(Level level, BlockPos pos) {
		return !level.getBlockState(pos.relative(Direction.UP)).getCollisionShape(level, pos.above()).isEmpty();
	}
}
