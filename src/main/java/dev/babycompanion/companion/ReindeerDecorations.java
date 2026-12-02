package dev.babycompanion.companion;

import net.minecraft.util.RandomSource;

/** The reindeer's decorations, as bit flags. A new random mix is picked every time it appears. */
public final class ReindeerDecorations {
	public static final int HARNESS = 1;
	public static final int SCARF = 2;
	public static final int LIGHTS = 4;
	public static final int BLANKET = 8;
	public static final int ALL = HARNESS | SCARF | LIGHTS | BLANKET;

	private ReindeerDecorations() {
	}

	/** Sometimes nothing, usually one to three things, rarely everything. */
	public static int roll(RandomSource random) {
		if (random.nextInt(10) == 0) {
			return 0;
		}
		if (random.nextInt(12) == 0) {
			return ALL;
		}
		int flags;
		do {
			flags = 0;
			for (int flag = HARNESS; flag <= BLANKET; flag <<= 1) {
				if (random.nextInt(100) < 40) {
					flags |= flag;
				}
			}
		} while (flags == 0 || flags == ALL);
		return flags;
	}
}
