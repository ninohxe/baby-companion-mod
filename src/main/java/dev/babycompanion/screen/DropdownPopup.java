package dev.babycompanion.screen;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/** A simple drop-down list that opens below a button. Scrolls with the mouse wheel when it is long. */
final class DropdownPopup<T> implements CompanionConfigScreen.Popup {
	private static final int ROW = 12;

	private final int x;
	private final int y;
	private final int width;
	private final int visibleRows;
	private final List<T> values;
	private final Function<T, Component> label;
	private final T current;
	private final Consumer<T> onChoose;
	private int scroll;
	private boolean done;

	DropdownPopup(int x, int y, int width, int screenHeight, List<T> values, Function<T, Component> label, T current, Consumer<T> onChoose) {
		this.x = x;
		this.width = width;
		this.values = values;
		this.label = label;
		this.current = current;
		this.onChoose = onChoose;
		int space = Math.max(3, (screenHeight - y - 6) / ROW);
		this.visibleRows = Math.min(values.size(), Math.min(10, space));
		this.y = y;
		int index = values.indexOf(current);
		this.scroll = Math.clamp(index - visibleRows / 2, 0, Math.max(0, values.size() - visibleRows));
	}

	@Override
	public void extract(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
		int height = visibleRows * ROW + 4;
		graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xFFA0A0A0);
		graphics.fill(x, y, x + width, y + height, 0xF0101010);
		for (int i = 0; i < visibleRows; i++) {
			int index = scroll + i;
			if (index >= values.size()) {
				break;
			}
			T value = values.get(index);
			int rowY = y + 2 + i * ROW;
			boolean hovered = mouseX >= x && mouseX < x + width && mouseY >= rowY && mouseY < rowY + ROW;
			if (hovered) {
				graphics.fill(x + 1, rowY, x + width - 1, rowY + ROW, 0x66FFFFFF);
			}
			int color = value.equals(current) ? 0xFFFFE066 : 0xFFFFFFFF;
			graphics.text(font, label.apply(value), x + 5, rowY + 2, color);
		}
		if (values.size() > visibleRows) {
			// scroll bar
			int barHeight = Math.max(8, height * visibleRows / values.size());
			int barY = y + (height - barHeight) * scroll / Math.max(1, values.size() - visibleRows);
			graphics.fill(x + width - 3, barY, x + width - 1, barY + barHeight, 0xFFC0C0C0);
		}
	}

	@Override
	public boolean click(double mx, double my) {
		int height = visibleRows * ROW + 4;
		if (mx < x || mx >= x + width || my < y || my >= y + height) {
			return false;
		}
		int index = scroll + (int) ((my - y - 2) / ROW);
		if (index >= 0 && index < values.size()) {
			done = true;
			onChoose.accept(values.get(index));
		}
		return true;
	}

	@Override
	public void scroll(double amount) {
		scroll = Math.clamp(scroll - (int) Math.signum(amount), 0, Math.max(0, values.size() - visibleRows));
	}

	@Override
	public boolean isDone() {
		return done;
	}
}
