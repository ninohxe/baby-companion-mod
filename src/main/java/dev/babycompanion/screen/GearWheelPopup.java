package dev.babycompanion.screen;

import dev.babycompanion.companion.ReindeerDecorations;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.function.IntConsumer;

/**
 * A round picker for the reindeer's gear: four pieces (harness, scarf, fairy lights, saddle blanket), each switched on
 * or off with a click. The middle closes the wheel.
 */
final class GearWheelPopup implements CompanionConfigScreen.Popup {
	static final int RADIUS = 46;
	private static final int INNER = 14;
	/** Clockwise from the top. */
	private static final List<Piece> PIECES = List.of(
			new Piece(ReindeerDecorations.HARNESS, "harness", new ItemStack(Items.BELL)),
			new Piece(ReindeerDecorations.SCARF, "scarf", icon("red_wool")),
			new Piece(ReindeerDecorations.LIGHTS, "lights", new ItemStack(Items.GLOW_BERRIES)),
			new Piece(ReindeerDecorations.BLANKET, "blanket", icon("red_carpet")));

	private static ItemStack icon(String id) {
		return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(id)));
	}

	private record Piece(int flag, String id, ItemStack icon) {
		Component name() {
			return Component.translatable("baby-companion.gear." + id);
		}
	}

	private final int cx;
	private final int cy;
	private final int onColor;
	private final IntConsumer onChange;
	private int gear;
	private boolean done;

	/**
	 * @param onColor  colour of a piece that is switched on (the dye colour)
	 * @param onChange gets the new set of pieces after every click
	 */
	GearWheelPopup(int cx, int cy, int gear, int onColor, IntConsumer onChange) {
		this.cx = cx;
		this.cy = cy;
		this.gear = gear;
		this.onColor = 0xFF000000 | onColor;
		this.onChange = onChange;
	}

	/** -1 = outside, 4 = centre (close), else index into {@link #PIECES}. */
	private int slotAt(double x, double y) {
		double dx = x - cx;
		double dy = y - cy;
		double dist = Math.sqrt(dx * dx + dy * dy);
		if (dist > RADIUS) {
			return -1;
		}
		if (dist < INNER) {
			return 4;
		}
		double angle = Math.atan2(dy, dx) + Math.PI / 2.0 + Math.PI / 4.0; // 0 = top, each piece a quarter around it
		if (angle < 0) {
			angle += Math.PI * 2.0;
		}
		return (int) (angle / (Math.PI * 2.0) * 4.0) % 4;
	}

	@Override
	public void extract(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
		int hovered = slotAt(mouseX + 0.5, mouseY + 0.5);
		// row by row, merging pixels of the same colour into one rectangle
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
		// item icons in the middle of each piece, with a small tick when it is on
		for (int i = 0; i < PIECES.size(); i++) {
			double angle = i * Math.PI / 2.0 - Math.PI / 2.0;
			int ix = cx + (int) Math.round(Math.cos(angle) * 30.0);
			int iy = cy + (int) Math.round(Math.sin(angle) * 30.0);
			graphics.fakeItem(PIECES.get(i).icon(), ix - 8, iy - 8);
			if ((gear & PIECES.get(i).flag()) != 0) {
				graphics.text(font, "✔", ix + 4, iy + 2, 0xFFFFFFFF, true);
			}
		}
		graphics.centeredText(font, "✕", cx, cy - 4, hovered == 4 ? 0xFFFFFFFF : 0xFFBBBBBB);

		Component label;
		if (hovered >= 0 && hovered < 4) {
			Piece piece = PIECES.get(hovered);
			label = Component.translatable((gear & piece.flag()) != 0 ? "baby-companion.gear.on" : "baby-companion.gear.off", piece.name());
		} else if (hovered == 4) {
			label = Component.translatable("gui.done");
		} else {
			label = Component.translatable("baby-companion.gear.hint");
		}
		int w = font.width(label) + 8;
		graphics.fill(cx - w / 2, cy + RADIUS + 4, cx + w / 2, cy + RADIUS + 17, 0xE0101010);
		graphics.centeredText(font, label, cx, cy + RADIUS + 6, 0xFFFFFFFF);
	}

	private int pixel(int x, int y, int hovered) {
		double dist = Math.sqrt((x + 0.5) * (x + 0.5) + (y + 0.5) * (y + 0.5));
		if (dist > RADIUS + 1.5) {
			return 0;
		}
		if (dist > RADIUS) {
			return 0xFF202020; // outline
		}
		int slot = slotAt(cx + x + 0.5, cy + y + 0.5);
		if (slot == 4) {
			if (dist > INNER - 1.2) {
				return 0xFF202020;
			}
			return hovered == 4 ? 0xFF5A5A5A : 0xFF404040;
		}
		// thin dark lines between the pieces
		if (Math.abs(Math.abs(x + 0.5) - Math.abs(y + 0.5)) < 0.8) {
			return 0xFF202020;
		}
		boolean on = (gear & PIECES.get(slot).flag()) != 0;
		int color = on ? onColor : 0xFF4A4A4A;
		if (slot == hovered) {
			color = brighten(color);
		}
		if (on && dist > RADIUS - 2.5) {
			return 0xFFFFFFFF; // white rim for switched on pieces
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
		if (slot == 4) {
			done = true;
			return true;
		}
		gear ^= PIECES.get(slot).flag();
		onChange.accept(gear);
		return true;
	}

	@Override
	public boolean isDone() {
		return done;
	}
}
