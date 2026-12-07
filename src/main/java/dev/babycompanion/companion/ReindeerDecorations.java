package dev.babycompanion.companion;

/** The reindeer's gear, as bit flags (chosen in the menu with the gear wheel). */
public final class ReindeerDecorations {
	public static final int HARNESS = 1;
	public static final int SCARF = 2;
	public static final int LIGHTS = 4;
	public static final int BLANKET = 8;
	public static final int ALL = HARNESS | SCARF | LIGHTS | BLANKET;

	private ReindeerDecorations() {
	}
}
