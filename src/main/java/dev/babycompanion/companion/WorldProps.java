package dev.babycompanion.companion;

import dev.babycompanion.util.DyeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Things the companion can pop into the world: its own cushion bed and a ball to play with. Both only exist on this
 * client, stay where they were placed and disappear again after a while.
 */
public final class WorldProps {
	private static final RandomSource RANDOM = RandomSource.create();

	private WorldProps() {
	}

	// ------------------------------------------------------------------------------------------------------------
	// cushion
	// ------------------------------------------------------------------------------------------------------------

	public static final class Cushion {
		public final Vec3 pos;
		public final float yaw;
		/** Width in blocks. */
		public final float size;
		public final int color;
		int age;
		int lifetime;
		float grow;
		float growO;
		boolean removing;

		Cushion(Vec3 pos, float yaw, float size, int color, int lifetime) {
			// lifetime: tick at which it disappears unless it is used again
			this.pos = pos;
			this.yaw = yaw;
			this.size = size;
			this.color = color;
			this.lifetime = lifetime;
		}

		public float grow(float partialTick) {
			return Mth.lerp(partialTick, growO, grow);
		}

		/** Height of the soft surface in blocks (at full size). */
		public float topHeight() {
			return size * 2.0F / 12.0F;
		}

		public boolean contains(Vec3 p) {
			double dx = p.x - pos.x;
			double dz = p.z - pos.z;
			double half = size * 0.45;
			return Math.abs(dx) < half && Math.abs(dz) < half && Math.abs(p.y - pos.y) < 0.3;
		}

		public boolean isRemoving() {
			return removing;
		}

		public boolean isFadingOut() {
			return removing;
		}

		/** Being used: the 30 seconds until it disappears start again. */
		public void use() {
			lifetime = age + UNUSED_TICKS;
		}
	}

	private static @Nullable Cushion cushion;

	public static @Nullable Cushion cushion() {
		return cushion;
	}

	/** Despawns after this many ticks without being used by you or the companion. */
	private static final int UNUSED_TICKS = 600;

	public static Cushion spawnCushion(Level level, Vec3 pos, float yaw, float entityWidth) {
		float size = Math.clamp(entityWidth * 1.7F, 0.5F, 1.0F);
		cushion = new Cushion(pos, yaw, size, randomColor(), UNUSED_TICKS);
		poof(level, pos, size);
		return cushion;
	}

	// ------------------------------------------------------------------------------------------------------------
	// ball
	// ------------------------------------------------------------------------------------------------------------

	public static final class Ball {
		public static final float RADIUS = 5.0F / 32.0F; // a 5 pixel cube
		public Vec3 pos;
		public Vec3 posO;
		public Vec3 vel = Vec3.ZERO;
		/** Rolling rotation around x / z in radians. */
		public float rollX;
		public float rollZ;
		public float rollXO;
		public float rollZO;
		public final int color;
		int age;
		int idle;
		float grow;
		float growO;
		boolean removing;
		boolean onGround;

		Ball(Vec3 pos, int color) {
			this.pos = pos;
			this.posO = pos;
			this.color = color;
		}

		public AABB box() {
			return new AABB(pos.x - RADIUS, pos.y, pos.z - RADIUS, pos.x + RADIUS, pos.y + RADIUS * 2, pos.z + RADIUS);
		}

		public Vec3 renderPos(float partialTick) {
			return posO.lerp(pos, partialTick);
		}

		public float grow(float partialTick) {
			return Mth.lerp(partialTick, growO, grow);
		}

		public boolean isFadingOut() {
			return removing;
		}

		private boolean carried;

		/** Carried in the companion's mouth: no physics, follows the companion. */
		public boolean isCarried() {
			return carried;
		}

		public void setCarried(boolean value) {
			carried = value;
			idle = 0;
		}

		/** Moves the ball (keeps the old position for smooth movement between ticks). */
		public void holdAt(Vec3 p) {
			posO = pos;
			pos = p;
			rollXO = rollX;
			rollZO = rollZ;
		}

		public void kick(Vec3 impulse) {
			if (carried) {
				return; // the companion has it
			}
			vel = vel.add(impulse);
			idle = 0;
		}
	}

	private static @Nullable Ball ball;

	public static @Nullable Ball ball() {
		return ball;
	}

	public static Ball spawnBall(Level level, Vec3 pos) {
		ball = new Ball(pos.add(0, 0.3, 0), randomColor());
		ball.vel = new Vec3((RANDOM.nextDouble() - 0.5) * 0.1, 0.25, (RANDOM.nextDouble() - 0.5) * 0.1);
		poof(level, pos, 0.4F);
		return ball;
	}

	private static int randomColor() {
		DyeColor[] colors = DyeColor.values();
		return 0xFF000000 | DyeColors.diffuse(colors[RANDOM.nextInt(colors.length)]);
	}

	// ------------------------------------------------------------------------------------------------------------
	// ticking
	// ------------------------------------------------------------------------------------------------------------

	/** Lets the props fade out when they were switched off in the settings. */
	public static void applySettings(boolean cushionAllowed, boolean ballAllowed) {
		if (!cushionAllowed && cushion != null) {
			cushion.removing = true;
		}
		if (!ballAllowed && ball != null) {
			ball.removing = true;
		}
	}

	public static void clear() {
		cushion = null;
		ball = null;
	}

	public static void tick(Level level, Player player) {
		Cushion c = cushion;
		if (c != null) {
			c.age++;
			// standing on it counts as using it, too
			if (!c.removing && player.getBoundingBox().intersects(new AABB(c.pos.x - c.size / 2, c.pos.y, c.pos.z - c.size / 2,
					c.pos.x + c.size / 2, c.pos.y + 0.3, c.pos.z + c.size / 2))) {
				c.use();
			}
			c.growO = c.grow;
			if (!c.removing && (c.age > c.lifetime || c.pos.distanceTo(player.position()) > 48.0)) {
				c.removing = true;
				poof(level, c.pos, c.size);
			}
			// pops up with a bounce, disappears quickly
			c.grow = Math.clamp(c.grow + (c.removing ? -0.1F : 0.1F), 0.0F, 1.0F); // fades out in half a second
			if (c.removing && c.grow <= 0.0F) {
				cushion = null;
			}
		}

		Ball b = ball;
		if (b != null) {
			b.age++;
			b.idle++;
			b.growO = b.grow;
			if (!b.removing && (b.idle > UNUSED_TICKS || b.pos.distanceTo(player.position()) > 40.0)) {
				b.removing = true;
				poof(level, b.pos, 0.4F);
			}
			b.grow = Math.clamp(b.grow + (b.removing ? -0.1F : 0.15F), 0.0F, 1.0F);
			if (b.removing && b.grow <= 0.0F) {
				ball = null;
				return;
			}
			tickBall(level, player, b);
		}
	}

	private static void tickBall(Level level, Player player, Ball b) {
		if (b.carried) {
			b.idle = 0; // the companion moves it
			b.vel = Vec3.ZERO;
			return;
		}
		b.posO = b.pos;
		b.rollXO = b.rollX;
		b.rollZO = b.rollZ;

		// walking into the ball nudges it
		if (player.getBoundingBox().inflate(0.05).intersects(b.box())) {
			Vec3 push = new Vec3(b.pos.x - player.getX(), 0.0, b.pos.z - player.getZ());
			if (push.lengthSqr() < 1.0E-4) {
				push = Vec3.directionFromRotation(0.0F, player.getYRot());
			}
			Vec3 playerSpeed = player.getDeltaMovement().multiply(1.0, 0.0, 1.0);
			b.kick(push.normalize().scale(0.18 + playerSpeed.length() * 1.2).add(0.0, 0.12, 0.0));
		}

		Vec3 vel = b.vel.add(0.0, -0.04, 0.0);
		Vec3 moved = Entity.collideBoundingBox((Entity) null, vel, b.box(), level, List.of());
		boolean hitX = Math.abs(moved.x - vel.x) > 1.0E-5;
		boolean hitY = Math.abs(moved.y - vel.y) > 1.0E-5;
		boolean hitZ = Math.abs(moved.z - vel.z) > 1.0E-5;
		b.pos = b.pos.add(moved);
		b.onGround = hitY && vel.y < 0.0;

		double vx = hitX ? -vel.x * 0.55 : vel.x;
		double vy = hitY ? (Math.abs(vel.y) > 0.12 ? -vel.y * 0.55 : 0.0) : vel.y;
		double vz = hitZ ? -vel.z * 0.55 : vel.z;
		double friction = b.onGround ? 0.9 : 0.985;
		b.vel = new Vec3(vx * friction, vy * 0.98, vz * friction);
		if (b.onGround && b.vel.horizontalDistanceSqr() < 1.0E-5) {
			b.vel = new Vec3(0.0, b.vel.y, 0.0);
		}

		// rolling
		b.rollX += (float) (moved.z / Ball.RADIUS);
		b.rollZ -= (float) (moved.x / Ball.RADIUS);

		if (b.pos.y < level.getMinY() - 16) {
			ball = null;
		}
	}

	private static void poof(Level level, Vec3 pos, float size) {
		for (int i = 0; i < 8; i++) {
			level.addParticle(ParticleTypes.POOF,
					pos.x + (RANDOM.nextDouble() - 0.5) * size, pos.y + 0.1 + RANDOM.nextDouble() * 0.2, pos.z + (RANDOM.nextDouble() - 0.5) * size,
					0.0, 0.02, 0.0);
		}
	}

	/** Is there a ball the companion could play with? */
	public static @Nullable Ball playableBall(Vec3 near, double radius) {
		Ball b = ball;
		return b != null && !b.removing && b.pos.distanceTo(near) < radius ? b : null;
	}

	/** Is there a cushion the companion could use? */
	public static @Nullable Cushion usableCushion(Vec3 near, double radius) {
		Cushion c = cushion;
		return c != null && !c.removing && c.age < c.lifetime - 200 && c.pos.distanceTo(near) < radius ? c : null;
	}

	/** Block position of a prop, for light. */
	public static BlockPos lightPos(Vec3 pos) {
		return BlockPos.containing(pos.x, pos.y + 0.2, pos.z);
	}
}
