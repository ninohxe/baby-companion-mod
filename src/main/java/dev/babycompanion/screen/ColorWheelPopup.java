package dev.babycompanion.screen;

import dev.babycompanion.util.DyeColors;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;

import java.util.List;
import java.util.function.Consumer;

/** A round colour picker with the 16 dye colours; the middle means "none". */
final class ColorWheelPopup implements CompanionConfigScreen.Popup {
	static final int RADIUS = 46;
	private static final int INNER = 14;
	/** Colours sorted around the wheel like a rainbow, the greys at the end. */
	private static final List<DyeColor> ORDER = List.of(
			DyeColor.RED, DyeColor.ORANGE, DyeColor.YELLOW, DyeColor.LIME, DyeColor.GREEN, DyeColor.CYAN, DyeColor.LIGHT_BLUE,
			DyeColor.BLUE, DyeColor.PURPLE, DyeColor.MAGENTA, DyeColor.PINK, DyeColor.BROWN, DyeColor.BLACK, DyeColor.GRAY,
			DyeColor.LIGHT_GRAY, DyeColor.WHITE);

	private final int cx;
	private final int cy;
	private final String current;
	private final Consumer<String> onChoose;
	private boolean done;

	ColorWheelPopup(int cx, int cy, String current, Consumer<String> onChoose) {
		this.cx = cx;
		this.cy = cy;
		this.current = current;
		this.onChoose = onChoose;
	}

	/** -1 = outside, 16 = centre ("none"), else index into {@link #ORDER}. */
	private int slotAt(double x, double y) {
		double dx = x - cx;
		double dy = y - cy;
		double dist = Math.sqrt(dx * dx + dy * dy);
		if (dist > RADIUS) {
			return -1;
		}
		if (dist < INNER) {
			return 16;
		}
		double angle = Math.atan2(dy, dx) + Math.PI / 2.0; // 0 = top
		if (angle < 0) {
			angle += Math.PI * 2.0;
		}
		return (int) (angle / (Math.PI * 2.0) * 16.0) % 16;
	}

	@Override
	public void extract(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
		int hovered = slotAt(mouseX + 0.5, mouseY + 0.5);
		// draw row by row, merging pixels of the same colour into one rectangle
		for (int y = -RADIUS - 2; y <= RADIUS + 2; y++) {
			int runStart = 0;
			int runColor = 0;
			boolean inRun = false;
			for (int x = -RADIUS - 2; x <= RADIUS + 3; x++) {
				int color = x <= RADIUS + 2 ? pixel(x, y, hovered) : 0;
				if (inRun && color != runColor) {
					graphics.fill(cx + runStart, cy + y, cx + x, cy + y + 1, runColor);
					inRun = false;
				}
				if (!inRun && color != 0) {
					inRun = true;
					runStart = x;
					runColor = color;
				}
			}
		}
		Component name;
		if (hovered == 16) {
			name = Component.translatable("baby-companion.config.collar.none");
		} else if (hovered >= 0) {
			name = Component.translatable("color.minecraft." + ORDER.get(hovered).getName());
		} else {
			name = Component.translatable("baby-companion.config.color_wheel");
		}
		int w = font.width(name) + 8;
		graphics.fill(cx - w / 2, cy + RADIUS + 4, cx + w / 2, cy + RADIUS + 17, 0xE0101010);
		graphics.centeredText(font, name, cx, cy + RADIUS + 6, 0xFFFFFFFF);
	}

	private int pixel(int x, int y, int hovered) {
		double dist = Math.sqrt((x + 0.5) * (x + 0.5) + (y + 0.5) * (y + 0.5));
		if (dist > RADIUS + 1.5) {
			return 0;
		}
		if (dist > RADIUS) {
			return 0xFF202020; // dark outline
		}
		int slot = slotAt(cx + x + 0.5, cy + y + 0.5);
		if (slot == 16) {
			if (dist > INNER - 1.2) {
				return 0xFF202020;
			}
			// "none": light checker look
			boolean selected = "none".equals(current);
			int base = ((x >> 2) + (y >> 2) & 1) == 0 ? 0xFFDDDDDD : 0xFFAAAAAA;
			return hovered == 16 || selected ? brighten(base) : base;
		}
		DyeColor dye = ORDER.get(slot);
		int color = 0xFF000000 | DyeColors.diffuse(dye);
		boolean selected = dye.getName().equals(current);
		if (slot == hovered || selected) {
			// pop the hovered / selected wedge a little: brighter, with a white rim at the outside
			if (dist > RADIUS - 2.5) {
				return selected ? 0xFFFFFFFF : 0xFFE0E0E0;
			}
			return brighten(color);
		}
		return color;
	}

	private static int brighten(int color) {
		int r = Math.min(255, ((color >> 16) & 0xFF) + 40);
		int g = Math.min(255, ((color >> 8) & 0xFF) + 40);
		int b = Math.min(255, (color & 0xFF) + 40);
		return 0xFF000000 | r << 16 | g << 8 | b;
	}

	@Override
	public boolean click(double x, double y) {
		int slot = slotAt(x, y);
		if (slot < 0) {
			return false;
		}
		done = true;
		onChoose.accept(slot == 16 ? "none" : ORDER.get(slot).getName());
		return true;
	}

	@Override
	public boolean isDone() {
		return done;
	}
}
