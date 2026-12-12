package dev.babycompanion.util;

import net.minecraft.world.item.DyeColor;

/** The 16 dye colours as RGB, the same values Minecraft uses for dyed wool and collars and for chat text. */
public final class DyeColors {
	private DyeColors() {
	}

	/** Colour used to tint dyed things (collars, wool, banners), 0xRRGGBB. */
	public static int diffuse(DyeColor dye) {
		return switch (dye) {
			case WHITE -> 0xF9FFFE;
			case ORANGE -> 0xF9801D;
			case MAGENTA -> 0xC74EBD;
			case LIGHT_BLUE -> 0x3AB3DA;
			case YELLOW -> 0xFED83D;
			case LIME -> 0x80C71F;
			case PINK -> 0xF38BAA;
			case GRAY -> 0x474F52;
			case LIGHT_GRAY -> 0x9D9D97;
			case CYAN -> 0x169C9C;
			case PURPLE -> 0x8932B8;
			case BLUE -> 0x3C44AA;
			case BROWN -> 0x835432;
			case GREEN -> 0x5E7C16;
			case RED -> 0xB02E26;
			case BLACK -> 0x1D1D21;
		};
	}

	/** Bright colour for text (like the colour names on signs), 0xRRGGBB. */
	public static int text(DyeColor dye) {
		return switch (dye) {
			case WHITE -> 0xFFFFFF;
			case ORANGE -> 0xFF681F;
			case MAGENTA -> 0xFF00FF;
			case LIGHT_BLUE -> 0x9AC0CD;
			case YELLOW -> 0xFFFF00;
			case LIME -> 0xBFFF00;
			case PINK -> 0xFF69B4;
			case GRAY -> 0x808080;
			case LIGHT_GRAY -> 0xD3D3D3;
			case CYAN -> 0x00FFFF;
			case PURPLE -> 0xA020F0;
			case BLUE -> 0x0000FF;
			case BROWN -> 0x8B4513;
			case GREEN -> 0x00FF00;
			case RED -> 0xFF0000;
			case BLACK -> 0x000000;
		};
	}
}
