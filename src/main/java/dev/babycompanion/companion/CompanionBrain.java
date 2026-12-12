package dev.babycompanion.companion;

import dev.babycompanion.render.reindeer.ReindeerRenderState;

import dev.babycompanion.config.CompanionConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.core.particles.ParticleTypes;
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
		IDLE, WANDER, GOTO_SPOT, RESTING, FOLLOW, HELD, PLAY,
		/** Carries the ball back to you. */
		FETCH,
		/** The reindeer bounces around you for a few seconds, now and then. */
		HOP
	}

	/** What happens while you carry the companion. */
	public enum HeldStyle {
		/** In your arms, wiggling happily. */
		CUDDLE,
		/** Lifted up high, like presenting it to the world. */
		LIFT
	}

	private static final double WALK_SPEED = 0.11;
	private static final double SPRINT_SPEED = 0.26;
	private static final double FOLLOW_STOP_DISTANCE = 2.6;
	private static final int SCAN_INTERVAL = 40;
	private static final int PET_DURATION = 12;
	/** Happy head shake of the reindeer right after the petting squash. */
	private static final int JOY_DURATION = 32;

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
	/** Counts down petting + joy animation. */
	private int joyTicks;
	/** Until it can be petted again (only some animals have one). */
	private int petCooldown;
	private int lookAtPlayerTicks;

	/** Ticks spent in the current resting pose (for falling asleep and changing poses). */
	private int poseTicks;
	private int kickCooldown;
	/** After bringing the ball back: sit for a moment, then go on as usual. */
	private boolean restingAfterFetch;

	/** Where to swim to when in water (nearest land towards the goal), refreshed once a second. */
	private Vec3 shore;
	private int shoreCooldown;
	/** The current lie-down on a bed / cushion was already turned into a proper sleep. */
	private boolean sleepStarted;
	/** After bumping into an awkward block: use the path finder even close to the goal for a moment. */
	private int forcePath;

	/** Chance that the companion brings the ball back to you instead of nudging it away. */
	public static float fetchChance = 0.05F;

	/** Blend between standing and the current sit / lie pose, for our own poses. */
	private float poseAmount;
	private float poseAmountO;
	private CompanionType.Pose poseStyle;

	private HeldStyle heldStyle;
	private int heldTicks;
	private int hopCooldown;

	// ---- reindeer only: hopping around, floppy ears, calm little gestures
	private static final int HOP_DURATION = 100;
	/** Ticks until the next round of hopping (about every 4 to 7 minutes). */
	private int hopTimer = -1;
	private int hopRetarget;
	private double hopJumpVelocity = 0.36;
	private ReindeerRenderState.HopStyle hopStyle = ReindeerRenderState.HopStyle.NONE;
	/** Only for the in-game tests: always this kind of jump. */
	public static ReindeerRenderState.HopStyle debugHopStyle;
	/** Only for the in-game tests: jumps while hopping around, per kind. */
	public int debugPronks;
	public int debugLeaps;
	private float airborne;
	private float airborneO;
	private float earFlop;
	private float earFlopO;
	private float earVelocity;
	private double lastVerticalSpeed;
	private boolean wasOnGround = true;
	private ReindeerRenderState.Gesture gesture = ReindeerRenderState.Gesture.NONE;
	private int gestureTicks;
	private int gestureLength = 1;
	private float gestureSide = 1.0F;
	private int gestureCooldown = 200;
	private int tiltCooldown;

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

	/** Only for the in-game tests: freeze in a pose. */
	public void debugSetPose(CompanionPoses.Kind kind) {
		stopMoving();
		setPose(kind);
		mode = Mode.RESTING;
		modeTicks = 100000;
	}

	/** Only for the in-game tests: pop up the own cushion and lie down on it. */
	public void debugRestOnCushion() {
		stopMoving();
		spawnOwnCushion();
		startResting(cushionSpot(WorldProps.cushion()), CompanionPoses.Kind.LIE);
		modeTicks = 100000;
	}

	/** Only for the in-game tests: lie down on the cushion with a short rest, which should turn into a long nap. */
	public void debugNapOnCushion() {
		debugRestOnCushion();
		modeTicks = 80;
	}

	public int debugModeTicks() {
		return modeTicks;
	}

	public boolean debugInWater() {
		return isInFluid(mob.level());
	}

	/** Only for the in-game tests: pop up a ball and play with it. */
	public void debugPlayWithBall() {
		stopMoving();
		WorldProps.spawnBall(mob.level(), mob.position().add(Vec3.directionFromRotation(0.0F, mob.getYRot()).scale(0.8)));
		setMode(Mode.PLAY, 600);
	}

	public boolean isBeingPetted() {
		return petTicks > 0;
	}

	public CompanionType type() {
		return type;
	}

	/** Sleeping: lying on a bed or cushion for a moment. The eyes are drawn closed then. */
	/** Only for the in-game tests: show closed eyes while standing, to check them from the front. */
	public static boolean debugEyesClosed;

	public boolean isSleeping() {
		return debugEyesClosed || mode == Mode.RESTING && pose == CompanionPoses.Kind.LIE && poseTicks > 50 && spot != null
				&& (spot.kind() == Spot.Kind.BED || spot.kind() == Spot.Kind.CUSHION);
	}

	public boolean isPlaying() {
		return mode == Mode.PLAY;
	}

	public float poseAmount(float partialTick) {
		return Mth.lerp(partialTick, poseAmountO, poseAmount);
	}

	/** The own pose style (loaf / sploot) that is shown right now, null for none. */
	public CompanionType.Pose poseStyle() {
		return poseStyle == CompanionType.Pose.REAL ? null : poseStyle;
	}

	public boolean isHeld() {
		return mode == Mode.HELD;
	}

	public HeldStyle heldStyle() {
		return heldStyle;
	}

	public int heldTicks() {
		return heldTicks;
	}

	// ------------------------------------------------------------------------------------------------------------
	// main tick
	// ------------------------------------------------------------------------------------------------------------

	public void tick(Player player, CompanionConfig config) {
		Level level = mob.level();
		tickAnimations();
		if (mode == Mode.HELD) {
			tickHeld(player, config);
			return;
		}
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

		tickPetting();
		if (lookAtPlayerTicks > 0) {
			lookAtPlayerTicks--;
		}

		if (type.isReindeer()) {
			if (hopTimer < 0) {
				hopTimer = randomHopPause();
			} else if (hopTimer > 0) {
				hopTimer--;
			}
		}
		updateMode(player, config, distance);
		boolean moving = runMovement();
		if (type.isReindeer()) {
			tickGestures(player, moving);
		}
		updateRotation(player, moving);
		if (mode == Mode.FETCH && WorldProps.ball() != null && WorldProps.ball().isCarried()) {
			holdBallInMouth(WorldProps.ball());
		}
		ambientSounds(player, config);
	}

	private void updateMode(Player player, CompanionConfig config, double distance) {
		int wander = config.wanderRadius;
		boolean tooFar = distance > wander + 0.5;

		if (mode == Mode.HOP && distance <= wander + 4.0) {
			tooFar = false; // a long leap may overshoot a little: keep hopping, the next target is near you again
		}
		if (mode != Mode.FOLLOW && mode != Mode.FETCH && tooFar) {
			setMode(Mode.FOLLOW, 0);
		}
		if (type.isReindeer() && hopTimer == 0 && (mode == Mode.IDLE || mode == Mode.WANDER) && pose == CompanionPoses.Kind.STAND
				&& mob.onGround()) {
			startHopping();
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
			case HOP -> {
				speed = WALK_SPEED * 1.4;
				if (moveTarget == null || reached(moveTarget, 0.8) || --hopRetarget <= 0) {
					// zigzag: a new spot near you every second or so
					double angle = random.nextDouble() * Mth.TWO_PI;
					double radius = 1.5 + random.nextDouble() * Math.max(1.0, Math.min(config.wanderRadius - 2.5, 4.0));
					setMoveTarget(player.position().add(Math.cos(angle) * radius, 0.0, Math.sin(angle) * radius), 0);
					hopRetarget = 15 + random.nextInt(15);
				}
				if (--modeTicks <= 0 && mob.onGround()) {
					stopMoving();
					setMode(Mode.IDLE, 40 + random.nextInt(60));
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
					snapTo(spot);
					velX = velZ = 0;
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
				poseTicks++;
				if (spot != null && spot.kind() == Spot.Kind.CUSHION && WorldProps.cushion() != null) {
					WorldProps.cushion().use();
				}
				boolean sleepSpot = spot != null && (spot.kind() == Spot.Kind.BED || spot.kind() == Spot.Kind.CUSHION);
				if (sleepSpot && pose == CompanionPoses.Kind.LIE && !sleepStarted) {
					// lying down on a bed or cushion means a proper nap: 30 seconds to a minute
					sleepStarted = true;
					modeTicks = Math.max(modeTicks, 600 + random.nextInt(600));
				}
				// a bit of variety: now and then change between sitting and lying (not while sleeping)
				if (!sleepStarted && poseTicks > 200 && pose != CompanionPoses.Kind.STAND && random.nextInt(260) == 0 && spot != null
						&& spot.kind() != Spot.Kind.CHEST) {
					setPose(pose == CompanionPoses.Kind.LIE ? CompanionPoses.Kind.SIT : CompanionPoses.Kind.LIE);
				}
				if (isSleeping()) {
					SleepZs.sleeping(headTop());
				}
				boolean spotGone = spot != null && !spotStillValid(spot);
				if (--modeTicks <= 0 || spotGone || !mob.onGround() && mob.getDeltaMovement().y < -0.1) {
					setPose(CompanionPoses.Kind.STAND);
					lastSpot = spot;
					sleepStarted = false;
					// after bringing the ball the 5 second break is over: back to the normal rhythm
					setMode(Mode.IDLE, restingAfterFetch ? 10 : 40 + random.nextInt(80));
					restingAfterFetch = false;
				}
			}
			case PLAY -> tickPlay(player, config);
			case FETCH -> tickFetch(player);
			case HELD -> {
			}
		}
	}

	private void chooseActivity(Player player, CompanionConfig config) {
		boolean night = isNight(mob.level());
		List<Spot> beds = scanner.beds();
		List<Spot> chests = scanner.chests();
		List<Spot> carpets = scanner.carpets();

		// The surroundings come first: beds, carpets/cushions and chests. Popping up an own cushion or a ball is rare.
		int sleepWeight = night ? 40 : 22;
		WorldProps.Cushion existingCushion = WorldProps.usableCushion(player.position(), config.wanderRadius);
		WorldProps.Ball ball = WorldProps.playableBall(player.position(), config.wanderRadius + 4);
		int wBed = beds.isEmpty() ? 0 : sleepWeight;
		int wCarpet = carpets.isEmpty() ? 0 : sleepWeight; // carpets are preferred over plain ground
		int wCushion = existingCushion == null ? 0 : sleepWeight;
		int wOwnBed = config.ownCushion && type.allowsProps() && existingCushion == null && mob.onGround() && !isInFluid(mob.level()) ? 4 : 0;
		int wPlay = ball == null || !type.allowsProps() ? 0 : 35;
		int wNewBall = config.ball && type.allowsProps() && ball == null && WorldProps.ball() == null ? 3 : 0;
		int wChest = chests.isEmpty() ? 0 : 22;
		int wWander = 22;
		int wSitHere = 10;
		int total = wBed + wChest + wCarpet + wCushion + wOwnBed + wPlay + wNewBall + wWander + wSitHere;
		int roll = random.nextInt(total);

		Spot chosen = null;
		if ((roll -= wOwnBed) < 0) {
			spawnOwnCushion();
			startResting(cushionSpot(WorldProps.cushion()), null);
			return;
		} else if ((roll -= wNewBall) < 0) {
			WorldProps.spawnBall(mob.level(), mob.position().add(Vec3.directionFromRotation(0.0F, mob.getYRot()).scale(0.7)));
			setMode(Mode.PLAY, 500 + random.nextInt(400));
			return;
		} else if ((roll -= wPlay) < 0) {
			setMode(Mode.PLAY, 400 + random.nextInt(400));
			return;
		} else if ((roll -= wCushion) < 0) {
			chosen = cushionSpot(existingCushion);
		} else if ((roll -= wBed) < 0) {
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
		startResting(restSpot, null);
	}

	private void startResting(Spot restSpot, CompanionPoses.Kind forced) {
		spot = restSpot;
		sleepStarted = false;
		CompanionPoses.Kind kind = forced != null ? forced : switch (restSpot.kind()) {
			case BED -> random.nextInt(4) == 0 ? CompanionPoses.Kind.SIT : CompanionPoses.Kind.LIE;
			case CHEST -> CompanionPoses.Kind.SIT;
			case CARPET, CUSHION -> random.nextBoolean() ? CompanionPoses.Kind.SIT : CompanionPoses.Kind.LIE;
			case GROUND -> random.nextInt(4) == 0 ? CompanionPoses.Kind.LIE : CompanionPoses.Kind.SIT;
		};
		setPose(kind);
		int base = switch (restSpot.kind()) {
			case BED, CUSHION -> isNight(mob.level()) ? 1200 : 400; // naps during the day, sleeps at night
			case GROUND -> 160;
			default -> 360;
		};
		setMode(Mode.RESTING, base + random.nextInt(base));
	}

	// ------------------------------------------------------------------------------------------------------------
	// movement
	// ------------------------------------------------------------------------------------------------------------

	private void setMode(Mode newMode, int ticks) {
		if (mode == Mode.FETCH && newMode != Mode.FETCH) {
			dropBall(); // e.g. teleported or picked up while carrying it
		}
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
		if (kind != pose) {
			poseTicks = 0;
		}
		pose = kind;
		CompanionType.Pose style = CompanionPoses.style(type, kind);
		if (style != null) {
			poseStyle = style;
		}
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
		if (inWater && pose != CompanionPoses.Kind.STAND) {
			setPose(CompanionPoses.Kind.STAND);
		}
		// in water: no path finding, just swim to the nearest bit of land (towards the goal) and climb out
		Vec3 swimTo = inWater ? shoreTarget(level) : null;
		boolean wantsToMove = swimTo != null || moveTarget != null && pose == CompanionPoses.Kind.STAND;
		double wantX = 0, wantZ = 0;
		boolean jump = false;

		if (wantsToMove) {
			Vec3 waypoint = swimTo != null ? swimTo : nextWaypoint(level);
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
				if (swimTo == null && horizontal > 0.1 && blockedByAwkward(level, dx / horizontal, dz / horizontal)) {
					// bumped into a shelf, anvil, workstation, ...: do not climb it, find a way around instead
					jump = false;
					path = null;
					repathCooldown = 0;
					forcePath = 20;
				}
			}
			trackProgress();
		}

		boolean reindeerHop = mode == Mode.HOP && !inWater;
		boolean hopper = (mob instanceof Rabbit || reindeerHop) && !inWater;
		if (hopper) {
			// bunnies do not walk: they stand still on the ground and move in little hops
			if (hopCooldown > 0) {
				hopCooldown--;
			}
			if (mob.onGround()) {
				velX *= 0.3;
				velZ *= 0.3;
				if (reindeerHop && hopCooldown <= 0) {
					// mixed: stiff-legged bounces and long leaps
					hopStyle = debugHopStyle != null ? debugHopStyle
							: random.nextBoolean() ? ReindeerRenderState.HopStyle.PRONK : ReindeerRenderState.HopStyle.LEAP;
					boolean leap = hopStyle == ReindeerRenderState.HopStyle.LEAP;
					double boost = leap ? 2.0 : 1.1;
					velX = wantX * boost;
					velZ = wantZ * boost;
					hopJumpVelocity = leap ? 0.32 : 0.38;
					jump = true;
					hopCooldown = leap ? 2 : 3;
					jingle(1.0F);
					if (leap) {
						debugLeaps++;
					} else {
						debugPronks++;
					}
				} else if (!reindeerHop && wantsToMove && hopCooldown <= 0 && (Math.abs(wantX) + Math.abs(wantZ)) > 0.01) {
					double boost = speed > WALK_SPEED * 1.5 ? 2.4 : 2.0;
					velX = wantX * boost;
					velZ = wantZ * boost;
					jump = true;
					hopCooldown = speed > WALK_SPEED * 1.5 ? 4 : 7;
					mob.handleEntityEvent((byte) 1); // hop animation
				}
			}
		} else {
			// horizontal velocity: accelerate on the ground, little control in the air
			double control = mob.onGround() ? 0.45 : (inWater ? 0.2 : 0.08);
			velX += (wantX - velX) * control;
			velZ += (wantZ - velZ) * control;
			if (!wantsToMove && mob.onGround()) {
				velX *= 0.5;
				velZ *= 0.5;
			}
		}

		// vertical velocity
		if (inWater && mob.horizontalCollision && wantsToMove) {
			velY = 0.42; // climb out onto the bank
		} else if (inWater) {
			velY = Math.min(velY + 0.04, 0.12);
		} else if (jump) {
			velY = reindeerHop ? hopJumpVelocity : hopper && !mob.horizontalCollision ? 0.3 : 0.42;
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

	/** Nearest standable land block around the companion, preferring the direction of its goal. Cheap: once a second. */
	private Vec3 shoreTarget(Level level) {
		if (--shoreCooldown > 0 && shore != null) {
			return shore;
		}
		shoreCooldown = 20;
		Vec3 goal = moveTarget;
		BlockPos base = mob.blockPosition();
		Vec3 best = null;
		double bestScore = Double.MAX_VALUE;
		for (int dx = -6; dx <= 6; dx++) {
			for (int dz = -6; dz <= 6; dz++) {
				for (int dy = -1; dy <= 2; dy++) {
					BlockPos feet = base.offset(dx, dy, dz);
					if (!level.getFluidState(feet).isEmpty() || !isStandable(level, feet)) {
						continue;
					}
					Vec3 p = new Vec3(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
					double score = p.distanceTo(mob.position()) + (goal != null ? 0.5 * p.distanceTo(goal) : 0.0);
					if (score < bestScore) {
						bestScore = score;
						best = p;
					}
				}
			}
		}
		// nothing near: swim towards the goal (or the player via follow) anyway
		shore = best != null ? best : goal;
		return shore;
	}

	/** Is there a block to walk around right in front (in walking direction), at feet height? */
	private boolean blockedByAwkward(Level level, double dirX, double dirZ) {
		double reach = mob.getBbWidth() * 0.5 + 0.3;
		BlockPos ahead = BlockPos.containing(mob.getX() + dirX * reach, mob.getY() + 0.2, mob.getZ() + dirZ * reach);
		if (spot != null && ahead.equals(spot.block())) {
			return false; // that is where it wants to sit
		}
		return AwkwardBlocks.isAwkward(level, ahead);
	}

	/** Point above the head, where the z's start. */
	private Vec3 headTop() {
		float yaw = mob.getYHeadRot() * Mth.DEG_TO_RAD;
		double forward = mob.getBbWidth() * 0.35;
		return new Vec3(mob.getX() - Mth.sin(yaw) * forward, mob.getY() + mob.getBbHeight() * (type.isReindeer() ? 0.5 : 0.8), mob.getZ() + Mth.cos(yaw) * forward);
	}

	/** Returns the point the companion should walk to right now (next path node or the final target). */
	private Vec3 nextWaypoint(Level level) {
		Vec3 target = moveTarget;
		double directDistance = target.distanceTo(mob.position());
		// close by and nothing in between: just go straight there (also handles hopping onto chests / beds)
		if (forcePath > 0) {
			forcePath--;
		}
		if (directDistance < 2.2 && forcePath <= 0) {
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
		// cushions are small: only settle down when really in the middle
		double tolerance = s.kind() == Spot.Kind.CUSHION ? 0.12 : 0.25;
		return mob.onGround() && Math.sqrt(dx * dx + dz * dz) < tolerance && Math.abs(s.point().y - mob.getY()) < 0.3;
	}

	/** Moves the last bit to the exact middle of the spot, if nothing is in the way. */
	private void snapTo(Spot s) {
		Vec3 target = new Vec3(s.point().x, mob.getY(), s.point().z);
		AABB box = mob.getBoundingBox().move(target.subtract(mob.position()));
		if (mob.level().noCollision(mob, box)) {
			mob.setPos(target.x, target.y, target.z);
		}
	}

	private boolean spotStillValid(Spot s) {
		BlockState state = mob.level().getBlockState(s.block());
		return switch (s.kind()) {
			case BED, CHEST, CARPET -> !state.isAir();
			case GROUND -> true;
			case CUSHION -> WorldProps.cushion() != null && WorldProps.cushion().pos.equals(s.point()) && !WorldProps.cushion().isRemoving();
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
			headYaw = bodyYaw + Math.clamp(diff, -70.0F, 70.0F);
			headPitch = (float) -(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * Mth.RAD_TO_DEG);
			headPitch = Math.clamp(headPitch, -40.0F, 40.0F);
		}
		mob.setYHeadRot(Mth.approachDegrees(mob.getYHeadRot(), headYaw, 12.0F));
		mob.setXRot(Mth.approach(mob.getXRot(), headPitch, 6.0F));
	}

	// ------------------------------------------------------------------------------------------------------------
	// petting & sounds
	// ------------------------------------------------------------------------------------------------------------

	public RandomSource random() {
		return random;
	}

	/** Can it be petted right now? The reindeer needs a little break in between. */
	public boolean canBePetted() {
		return petCooldown <= 0;
	}

	private void tickPetting() {
		if (petTicks > 0) {
			petTicks--;
		}
		if (petCooldown > 0) {
			petCooldown--;
		}
		if (joyTicks > 0) {
			joyTicks--;
			if (joyTicks == JOY_DURATION - 1 && type.isReindeer() && (CompanionManager.reindeerDecorations(mob) & ReindeerDecorations.HARNESS) != 0
					&& CompanionConfig.get().sounds) {
				jingle(1.0F); // the little bell jingles
			}
		}
	}

	// ------------------------------------------------------------------------------------------------ reindeer extras

	private int randomHopPause() {
		return 4800 + random.nextInt(3600); // 4 to 7 minutes
	}

	private void startHopping() {
		hopTimer = randomHopPause();
		hopRetarget = 0;
		gesture = ReindeerRenderState.Gesture.NONE;
		path = null;
		setMode(Mode.HOP, HOP_DURATION);
	}

	/** The little bell on the harness rings (chime), each time a bit differently. */
	private void jingle(float volume) {
		if ((CompanionManager.reindeerDecorations(mob) & ReindeerDecorations.HARNESS) != 0 && CompanionConfig.get().sounds) {
			CompanionSounds.play(mob, "block.note_block.chime", 0.3F * volume, 1.3F + random.nextFloat() * 0.6F);
		}
	}

	/** Ears that lag behind jumps and landings (a small spring), and how far it is in the air. */
	private void tickReindeerMotion() {
		double vy = mob.getDeltaMovement().y;
		double change = vy - lastVerticalSpeed;
		lastVerticalSpeed = vy;
		earFlopO = earFlop;
		earVelocity += (float) (-change * 4.0) - earFlop * 0.3F;
		earVelocity *= 0.72F;
		earFlop = Math.clamp(earFlop + earVelocity, -1.2F, 1.2F);
		airborneO = airborne;
		airborne += ((mob.onGround() && !debugInAir ? 0.0F : 1.0F) - airborne) * 0.5F;
		if (mob.onGround() && !wasOnGround && mode == Mode.HOP) {
			jingle(0.6F); // landing
		}
		wasOnGround = mob.onGround();
		if (mode != Mode.HOP && mob.onGround() && !debugInAir) {
			hopStyle = ReindeerRenderState.HopStyle.NONE;
		}
		if (gesture != ReindeerRenderState.Gesture.NONE && ++gestureTicks >= gestureLength) {
			gesture = ReindeerRenderState.Gesture.NONE;
		}
	}

	/** Calm little things while standing or resting: look around, graze, tilt the head when you look at it. */
	private void tickGestures(Player player, boolean moving) {
		if (tiltCooldown > 0) {
			tiltCooldown--;
		}
		boolean standing = mode == Mode.IDLE && pose == CompanionPoses.Kind.STAND && !moving;
		boolean resting = mode == Mode.RESTING && !isSleeping();
		if (gesture != ReindeerRenderState.Gesture.NONE) {
			if (!standing && !resting || joyTicks > 0) {
				gesture = ReindeerRenderState.Gesture.NONE;
			}
			return;
		}
		if (!standing && !resting || joyTicks > 0) {
			return;
		}
		if (tiltCooldown <= 0 && mob.distanceTo(player) < 4.0F && isLookedAtBy(player)) {
			startGesture(ReindeerRenderState.Gesture.TILT, 45);
			tiltCooldown = 400;
			return;
		}
		if (--gestureCooldown > 0) {
			return;
		}
		gestureCooldown = 200 + random.nextInt(240); // calm: every 10 to 22 seconds
		if (standing && random.nextInt(100) < 35) {
			startGesture(ReindeerRenderState.Gesture.GRAZE, 100 + random.nextInt(40));
		} else {
			startGesture(ReindeerRenderState.Gesture.LOOK, 60 + random.nextInt(30));
		}
	}

	private boolean isLookedAtBy(Player player) {
		Vec3 toMe = mob.position().add(0.0, mob.getBbHeight() * 0.7, 0.0).subtract(player.getEyePosition()).normalize();
		return player.getViewVector(1.0F).dot(toMe) > 0.96;
	}

	private void startGesture(ReindeerRenderState.Gesture kind, int length) {
		gesture = kind;
		gestureTicks = 0;
		gestureLength = length;
		gestureSide = random.nextBoolean() ? 1.0F : -1.0F;
	}

	public ReindeerRenderState.Gesture gesture() {
		return gesture;
	}

	public float gestureProgress(float partialTick) {
		return Math.clamp((gestureTicks + partialTick) / gestureLength, 0.0F, 1.0F);
	}

	public float gestureSide() {
		return gestureSide;
	}

	public ReindeerRenderState.HopStyle hopStyle() {
		return hopStyle;
	}

	public float airborne(float partialTick) {
		return Mth.lerp(partialTick, airborneO, airborne);
	}

	public float earFlop(float partialTick) {
		return Mth.lerp(partialTick, earFlopO, earFlop);
	}

	public boolean isHopping() {
		return mode == Mode.HOP;
	}

	/** Only for the in-game tests: show this kind of jump while hanging in the air (frozen). */
	public void debugHopPose(ReindeerRenderState.HopStyle style) {
		hopStyle = style;
		debugInAir = style != ReindeerRenderState.HopStyle.NONE;
	}

	private boolean debugInAir;

	/** Only for the in-game tests. */
	public void debugStartHopping() {
		startHopping();
	}

	/** Only for the in-game tests. */
	public void debugGesture(ReindeerRenderState.Gesture kind, float progress) {
		startGesture(kind, 200);
		gestureTicks = (int) (progress * 200);
		gestureSide = 1.0F;
	}

	/** Only for the in-game tests. */
	public int debugPetCooldown() {
		return petCooldown;
	}

	/** 0..1 progress of the happy head shake after petting, or -1 when not shaking. */
	public float joy(float partialTick) {
		if (!type.isReindeer() || joyTicks <= 0 || joyTicks > JOY_DURATION) {
			return -1.0F;
		}
		return Math.clamp(1.0F - (joyTicks - partialTick) / JOY_DURATION, 0.0F, 1.0F);
	}

	public void onPetted(Player player) {
		if (!canBePetted()) {
			return;
		}
		petCooldown = type.petCooldown();
		joyTicks = PET_DURATION + JOY_DURATION;
		petTicks = PET_DURATION;
		lookAtPlayerTicks = 60;
		if (mode == Mode.HELD) {
			// stays in your arms
		} else if (mode == Mode.WANDER || mode == Mode.GOTO_SPOT) {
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
		return Mth.sin(Math.clamp(t, 0.0F, 1.0F) * Mth.PI);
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
	// animations, cushion, carrying
	// ------------------------------------------------------------------------------------------------------------

	/** Only animations, used while the brain is frozen by the in-game tests. */
	public void tickFrozen() {
		tickAnimations();
		tickPetting();
	}

	private void tickAnimations() {
		if (type.isReindeer()) {
			tickReindeerMotion();
		}
		poseAmountO = poseAmount;
		boolean customPose = pose != CompanionPoses.Kind.STAND && CompanionPoses.style(type, pose) != CompanionType.Pose.REAL;
		poseAmount = Math.clamp(poseAmount + (customPose ? 0.125F : -0.125F), 0.0F, 1.0F);
	}

	private void poof() {
		Level level = mob.level();
		for (int i = 0; i < 6; i++) {
			level.addParticle(ParticleTypes.POOF,
					mob.getX() + (random.nextDouble() - 0.5) * 0.8, mob.getY() + 0.1, mob.getZ() + (random.nextDouble() - 0.5) * 0.8,
					0.0, 0.02, 0.0);
		}
	}

	public void pickUp(Player player) {
		if (mode == Mode.FETCH) {
			dropBall();
		}
		stopMoving();
		setPose(CompanionPoses.Kind.STAND);
		heldStyle = random.nextBoolean() ? HeldStyle.CUDDLE : HeldStyle.LIFT;
		heldTicks = 0;
		mode = Mode.HELD;
		spot = null;
		mob.setCustomNameVisible(false);
		Vec3 pos = heldPosition(player, 1.0F);
		mob.setPos(pos.x, pos.y, pos.z);
		mob.setOldPosAndRot();
		if (CompanionConfig.get().sounds) {
			CompanionSounds.play(mob, type.ambientSound(), 0.6F);
		}
	}

	public void putDown(Player player) {
		mode = Mode.IDLE;
		modeTicks = 30;
		heldStyle = null;
		velX = velY = velZ = 0;
		// in front of the player if possible
		Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot());
		Level level = mob.level();
		boolean placed = false;
		for (double dist = 1.2; dist >= 0.6 && !placed; dist -= 0.3) {
			BlockPos base = BlockPos.containing(player.getX() + look.x * dist, player.getY(), player.getZ() + look.z * dist);
			for (int dy = 1; dy >= -2 && !placed; dy--) {
				BlockPos feet = base.offset(0, dy, 0);
				if (isStandable(level, feet)) {
					placeAt(player.getX() + look.x * dist, feet.getY(), player.getZ() + look.z * dist);
					placed = true;
				}
			}
		}
		if (!placed) {
			teleportNear(player);
		}
		mob.setYRot(player.getYRot() + 180.0F);
		mob.yBodyRot = mob.getYRot();
		CompanionManager.markDirty(); // shows the name tag again
		lookAtPlayerTicks = 60;
	}

	private void tickHeld(Player player, CompanionConfig config) {
		heldTicks++;
		tickPetting();
		Vec3 pos = heldPosition(player, 1.0F);
		mob.setPos(pos.x, pos.y, pos.z);
		velX = velY = velZ = 0;
		float yaw = heldYaw(player, 1.0F);
		mob.setYRot(yaw);
		mob.yBodyRot = yaw;
		mob.setYHeadRot(yaw + (heldStyle == HeldStyle.CUDDLE ? Mth.sin(heldTicks * 0.15F) * 20.0F : 0.0F));
		mob.setXRot(heldStyle == HeldStyle.LIFT ? -25.0F : -15.0F); // looks up at you
		Level level = mob.level();
		if (heldStyle == HeldStyle.CUDDLE && heldTicks % 30 == 0) {
			Vec3 away = Vec3.directionFromRotation(0.0F, player.getYRot()).scale(0.25);
			level.addParticle(ParticleTypes.HEART, pos.x + away.x, pos.y + mob.getBbHeight() + 0.1, pos.z + away.z, 0.0, 0.05, 0.0);
			if (config.sounds && heldTicks % 90 == 0) {
				CompanionSounds.play(mob, type.petSound(), 0.4F);
			}
		} else if (heldStyle == HeldStyle.LIFT && heldTicks % 8 == 0) {
			level.addParticle(ParticleTypes.HAPPY_VILLAGER,
					pos.x + (random.nextDouble() - 0.5) * 0.6, pos.y + random.nextDouble() * 0.5, pos.z + (random.nextDouble() - 0.5) * 0.6,
					0.0, 0.0, 0.0);
		}
		if (mob.isRemoved() || player.isSpectator() || player.isPassenger()) {
			putDown(player);
		}
	}

	/** Where the companion is while carried: low at the right side of the screen, in your arm. */
	public Vec3 heldPosition(Player player, float partialTick) {
		float yaw = player.getYRot(partialTick);
		float rad = yaw * Mth.DEG_TO_RAD;
		Vec3 forward = new Vec3(-Mth.sin(rad), 0.0, Mth.cos(rad));
		Vec3 right = new Vec3(-Mth.cos(rad), 0.0, -Mth.sin(rad));
		Vec3 eye = player.getEyePosition(partialTick);
		if (heldStyle == HeldStyle.LIFT) {
			// lifted up proudly next to you
			return eye.add(forward.scale(1.0)).add(right.scale(0.5)).add(0.0, -0.42, 0.0);
		}
		// cuddled in your arm
		return eye.add(forward.scale(0.9)).add(right.scale(0.45)).add(0.0, -0.72, 0.0);
	}

	/** Turned towards your face, so it looks at you. */
	public float heldYaw(Player player, float partialTick) {
		Vec3 pos = heldPosition(player, partialTick);
		Vec3 eye = player.getEyePosition(partialTick);
		float toPlayer = (float) (Mth.atan2(eye.z - pos.z, eye.x - pos.x) * Mth.RAD_TO_DEG) - 90.0F;
		float t = heldTicks + partialTick;
		float wiggle = heldStyle == HeldStyle.CUDDLE ? Mth.sin(t * 0.06F) * 4.0F : Mth.sin(t * 0.05F) * 6.0F;
		return toPlayer + wiggle;
	}

	// ------------------------------------------------------------------------------------------------------------
	// own cushion & ball
	// ------------------------------------------------------------------------------------------------------------

	private void spawnOwnCushion() {
		WorldProps.spawnCushion(mob.level(), new Vec3(mob.getX(), Math.floor(mob.getY() + 0.01), mob.getZ()), mob.yBodyRot, mob.getBbWidth());
	}

	private static Spot cushionSpot(WorldProps.Cushion cushion) {
		return new Spot(Spot.Kind.CUSHION, BlockPos.containing(cushion.pos), cushion.pos);
	}

	private void tickPlay(Player player, CompanionConfig config) {
		WorldProps.Ball ball = WorldProps.playableBall(player.position(), config.wanderRadius + 6);
		if (ball == null || --modeTicks <= 0) {
			stopMoving();
			setMode(Mode.IDLE, 40 + random.nextInt(60));
			return;
		}
		speed = SPRINT_SPEED * 0.8;
		if (kickCooldown > 0) {
			kickCooldown--;
		}
		double dx = ball.pos.x - mob.getX();
		double dz = ball.pos.z - mob.getZ();
		double dist = Math.sqrt(dx * dx + dz * dz);
		if (dist < 0.55 + mob.getBbWidth() / 2 && Math.abs(ball.pos.y - mob.getY()) < 0.8) {
			if (kickCooldown <= 0 && random.nextFloat() < fetchChance) {
				// sometimes it picks the ball up and brings it to you
				ball.setCarried(true);
				stopMoving();
				setMode(Mode.FETCH, 400);
				return;
			}
			if (kickCooldown <= 0) {
				// nudge the ball, roughly away from us, sometimes with a little hop
				Vec3 dir = new Vec3(dx, 0.0, dz).normalize();
				float turn = (random.nextFloat() - 0.5F) * 0.8F;
				dir = dir.yRot(turn);
				ball.kick(dir.scale(0.22 + random.nextDouble() * 0.12).add(0.0, 0.1 + random.nextDouble() * 0.1, 0.0));
				kickCooldown = 18 + random.nextInt(20);
				if (mob.onGround() && random.nextInt(3) == 0) {
					velY = 0.32;
				}
			}
			stopMoving();
		} else {
			setMoveTarget(ball.pos, 0);
		}
	}

	/** Carrying the ball in its mouth to you; then sits down and puts the ball in front of itself. */
	private void tickFetch(Player player) {
		WorldProps.Ball ball = WorldProps.ball();
		if (ball == null || !ball.isCarried() || ball.isFadingOut() || --modeTicks <= 0) {
			stopMoving();
			setMode(Mode.IDLE, 20);
			return;
		}
		double dx = player.getX() - mob.getX();
		double dz = player.getZ() - mob.getZ();
		double dist = Math.sqrt(dx * dx + dz * dz);
		if (dist < 1.4 + mob.getBbWidth() / 2 && mob.onGround() && Math.abs(player.getY() - mob.getY()) < 1.5) {
			// arrived: face you, sit down and put the ball down in front
			stopMoving();
			float toPlayer = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
			mob.setYRot(toPlayer);
			mob.yBodyRot = toPlayer;
			mob.setYHeadRot(toPlayer);
			dropBall();
			startResting(new Spot(Spot.Kind.GROUND, mob.blockPosition(), mob.position()), CompanionPoses.Kind.SIT);
			modeTicks = 100; // 5 seconds
			restingAfterFetch = true;
			lookAtPlayerTicks = 100;
			kickCooldown = 0;
			return;
		}
		speed = WALK_SPEED * 1.5; // proud little trot
		setMoveTarget(player.position(), 1);
	}

	/** Moves the carried ball to the front of the head. */
	private void holdBallInMouth(WorldProps.Ball ball) {
		float yaw = mob.getYHeadRot() * Mth.DEG_TO_RAD;
		double reach = mob.getBbWidth() / 2.0 + 0.12;
		Vec3 mouth = new Vec3(mob.getX() - Mth.sin(yaw) * reach, mob.getY() + mob.getBbHeight() * 0.35, mob.getZ() + Mth.cos(yaw) * reach);
		ball.holdAt(mouth);
	}

	/** Puts a carried ball down in front of the companion. */
	private void dropBall() {
		WorldProps.Ball ball = WorldProps.ball();
		if (ball == null || !ball.isCarried()) {
			return;
		}
		float yaw = mob.yBodyRot * Mth.DEG_TO_RAD;
		double reach = mob.getBbWidth() / 2.0 + 0.25;
		Vec3 front = new Vec3(mob.getX() - Mth.sin(yaw) * reach, mob.getY() + 0.05, mob.getZ() + Mth.cos(yaw) * reach);
		ball.holdAt(front);
		ball.setCarried(false);
		ball.vel = Vec3.ZERO;
	}

	/** Only for the in-game tests. */
	public String debugMode() {
		return mode.name();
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
