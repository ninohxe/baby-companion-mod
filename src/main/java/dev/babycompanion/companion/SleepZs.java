package dev.babycompanion.companion;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * The little "z z z" rising above a sleeping companion. Each Z fades in, grows while it rises about 1.5 blocks with a
 * gentle sway, then fades out. Purely visual, drawn by {@code PropRenderer}.
 */
public final class SleepZs {
	public static final int LIFETIME = 60; // 3 seconds
	public static final double RISE = 1.5;

	public static final class Z {
		public final Vec3 start;
		public final float phase;
		/** Big "Z" or small "z". */
		public final boolean big;
		int age;

		Z(Vec3 start, float phase, boolean big) {
			this.start = start;
			this.phase = phase;
			this.big = big;
		}

		/** 0 at the start, 1 at the end of its life. */
		public float progress(float partialTick) {
			return Math.clamp((age + partialTick) / LIFETIME, 0.0F, 1.0F);
		}

		public Vec3 position(float partialTick) {
			float t = progress(partialTick);
			// rises with ease-out, sways a little to the side
			double up = RISE * (1.0 - (1.0 - t) * (1.0 - t));
			double sway = Mth.sin(t * Mth.PI * 2.0F + phase) * 0.12;
			return start.add(sway, up, sway * 0.5);
		}

		/** Fade in over the first 20 %, fade out over the last 35 %. */
		public float alpha(float partialTick) {
			float t = progress(partialTick);
			if (t < 0.2F) {
				return t / 0.2F;
			}
			if (t > 0.65F) {
				return (1.0F - t) / 0.35F;
			}
			return 1.0F;
		}

		/** Grows while rising. */
		public float scale(float partialTick) {
			float t = progress(partialTick);
			return (big ? 1.0F : 0.75F) * (0.45F + 0.75F * t);
		}
	}

	private static final List<Z> ZS = new ArrayList<>();
	private static final RandomSource RANDOM = RandomSource.create();
	private static int cooldown;
	private static boolean nextBig;

	private SleepZs() {
	}

	public static List<Z> all() {
		return ZS;
	}

	/** Called every tick while the companion sleeps, with the point above its head. */
	public static void sleeping(Vec3 head) {
		if (ZS.isEmpty()) {
			cooldown = Math.min(cooldown, 6); // the first z comes quickly
		}
		if (--cooldown > 0) {
			return;
		}
		cooldown = 22 + RANDOM.nextInt(10);
		ZS.add(new Z(head, RANDOM.nextFloat() * Mth.PI * 2.0F, nextBig));
		nextBig = !nextBig;
	}

	public static void tick() {
		Iterator<Z> it = ZS.iterator();
		while (it.hasNext()) {
			Z z = it.next();
			if (++z.age >= LIFETIME) {
				it.remove();
			}
		}
	}

	public static void clear() {
		ZS.clear();
	}
}
