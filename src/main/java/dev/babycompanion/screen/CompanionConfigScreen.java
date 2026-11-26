package dev.babycompanion.screen;

import dev.babycompanion.companion.CompanionManager;
import dev.babycompanion.companion.CompanionPoses;
import dev.babycompanion.companion.CompanionType;
import dev.babycompanion.config.CompanionConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.DyeColor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * Settings screen (opened from ModMenu). Shows a live preview of the companion, using the normal entity renderer so
 * resource packs are respected.
 */
public final class CompanionConfigScreen extends Screen {
	private static final String NONE = "none";
	private static final int PREVIEW_SIZE = 110;

	private final @Nullable Screen parent;
	private final CompanionConfig working;
	private @Nullable Mob preview;
	private @Nullable CompanionType previewType;
	private boolean previewDirty = true;

	public CompanionConfigScreen(@Nullable Screen parent) {
		super(Component.translatable("baby-companion.config.title"));
		this.parent = parent;
		this.working = CompanionConfig.get().copy();
	}

	@Override
	protected void init() {
		int columnWidth = 200;
		int totalWidth = PREVIEW_SIZE + 12 + columnWidth;
		int left = (this.width - totalWidth) / 2;
		int x = left + PREVIEW_SIZE + 12;
		int half = (columnWidth - 4) / 2;
		int y = 36;
		int row = 24;

		addRenderableWidget(CycleButton.onOffBuilder(working.enabled)
				.create(x, y, half, 20, Component.translatable("baby-companion.config.enabled"), (b, v) -> working.enabled = v));
		addRenderableWidget(CycleButton.onOffBuilder(working.sounds)
				.create(x + half + 4, y, half, 20, Component.translatable("baby-companion.config.sounds"), (b, v) -> working.sounds = v));
		y += row;

		addRenderableWidget(CycleButton.builder((CompanionType t) -> Component.translatable(t.translationKey()), working.type())
				.withValues(CompanionType.values())
				.create(x, y, columnWidth, 20, Component.translatable("baby-companion.config.mob"), (b, v) -> {
					working.mob = v.id();
					previewDirty = true;
				}));
		y += row;

		EditBox name = new EditBox(this.font, x, y, columnWidth, 20, Component.translatable("baby-companion.config.name"));
		name.setMaxLength(32);
		name.setValue(working.name);
		name.setHint(Component.translatable("baby-companion.config.name.hint"));
		name.setResponder(value -> {
			working.name = value;
			previewDirty = true;
		});
		addRenderableWidget(name);
		y += row;

		addRenderableWidget(CycleButton.onOffBuilder(working.showName)
				.create(x, y, half, 20, Component.translatable("baby-companion.config.show_name"), (b, v) -> {
					working.showName = v;
					previewDirty = true;
				}));
		List<String> colors = new ArrayList<>();
		colors.add(NONE);
		for (DyeColor color : DyeColor.values()) {
			colors.add(color.getName());
		}
		String currentColor = colors.contains(working.collarColor) ? working.collarColor : NONE;
		addRenderableWidget(CycleButton.builder(CompanionConfigScreen::colorName, currentColor)
				.withValues(colors)
				.create(x + half + 4, y, half, 20, Component.translatable("baby-companion.config.collar"), (b, v) -> {
					working.collarColor = v;
					previewDirty = true;
				}));
		y += row;

		addRenderableWidget(new IntSlider(x, y, columnWidth, "baby-companion.config.sprint_distance", 3, 24, working.sprintDistance,
				v -> working.sprintDistance = v));
		y += row;
		addRenderableWidget(new IntSlider(x, y, columnWidth, "baby-companion.config.wander_radius", 3, 32, working.wanderRadius,
				v -> working.wanderRadius = v));
		y += row;
		addRenderableWidget(new IntSlider(x, y, columnWidth, "baby-companion.config.teleport_distance", 16, 96, working.teleportDistance,
				v -> working.teleportDistance = v));

		int buttonsY = this.height - 28;
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> saveAndClose())
				.pos(this.width / 2 - 154, buttonsY).size(150, 20).build());
		addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
				.pos(this.width / 2 + 4, buttonsY).size(150, 20).build());
	}

	private static Component colorName(String color) {
		if (NONE.equals(color)) {
			return Component.translatable("baby-companion.config.collar.none");
		}
		DyeColor dye = DyeColor.byName(color, DyeColor.RED);
		return Component.translatable("color.minecraft." + dye.getName()).withColor(dye.getTextColor());
	}

	private void saveAndClose() {
		CompanionConfig.get().applyFrom(working);
		CompanionConfig.save();
		CompanionManager.markDirty();
		onClose();
	}

	@Override
	public void onClose() {
		CompanionManager.setPreview(null, null);
		this.minecraft.gui.setScreen(parent);
	}

	@Override
	public void tick() {
		super.tick();
		if (preview != null) {
			preview.tickCount++;
		}
	}

	private void updatePreview() {
		if (!previewDirty) {
			return;
		}
		previewDirty = false;
		if (this.minecraft.level == null) {
			preview = null;
			CompanionManager.setPreview(null, null);
			return;
		}
		CompanionType type = working.type();
		if (preview == null || previewType != type) {
			preview = CompanionManager.createBaby(this.minecraft.level, type);
			previewType = type;
			if (preview != null) {
				preview.setId(-1_337_421);
				preview.setNoAi(true);
				CompanionPoses.apply(preview, type, CompanionPoses.Kind.STAND);
			}
		}
		if (preview != null) {
			CompanionManager.applyAppearance(preview, working);
			// the name tag would be cut off in the small preview box
			preview.setCustomNameVisible(false);
		}
		CompanionManager.setPreview(preview, working);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.centeredText(this.font, this.title, this.width / 2, 14, 0xFFFFFFFF);

		int totalWidth = PREVIEW_SIZE + 12 + 200;
		int x0 = (this.width - totalWidth) / 2;
		int y0 = 36;
		int x1 = x0 + PREVIEW_SIZE;
		int y1 = Math.min(y0 + PREVIEW_SIZE + 54, this.height - 46);
		graphics.fill(x0, y0, x1, y1, 0x66000000);

		updatePreview();
		if (preview != null) {
			float extent = Math.max(preview.getBbHeight(), preview.getBbWidth());
			int size = (int) Math.min(90.0F, 70.0F / Math.max(0.3F, extent));
			InventoryScreen.extractEntityInInventoryFollowsMouse(graphics, x0, y0, x1, y1 - 14, size, 0.0625F, mouseX, mouseY, preview);
		} else {
			graphics.centeredText(this.font, Component.translatable("baby-companion.config.preview_unavailable"), (x0 + x1) / 2, (y0 + y1) / 2, 0xFFAAAAAA);
		}
		String name = working.name == null ? "" : working.name.trim();
		if (!name.isEmpty()) {
			graphics.centeredText(this.font, Component.literal(name), (x0 + x1) / 2, y1 - 12, 0xFFFFFFFF);
		}
		graphics.centeredText(this.font, Component.translatable("baby-companion.config.hint"), this.width / 2, this.height - 42, 0xFFAAAAAA);
	}

	/** Slider for whole numbers. */
	private static final class IntSlider extends AbstractSliderButton {
		private final String key;
		private final int min;
		private final int max;
		private final IntConsumer setter;

		IntSlider(int x, int y, int width, String key, int min, int max, int initial, IntConsumer setter) {
			super(x, y, width, 20, Component.empty(), (Math.max(min, Math.min(max, initial)) - min) / (double) (max - min));
			this.key = key;
			this.min = min;
			this.max = max;
			this.setter = setter;
			setTooltip(Tooltip.create(Component.translatable(key + ".tooltip")));
			updateMessage();
		}

		private int intValue() {
			return min + (int) Math.round(this.value * (max - min));
		}

		@Override
		protected void updateMessage() {
			setMessage(Component.translatable(key, intValue()));
		}

		@Override
		protected void applyValue() {
			setter.accept(intValue());
		}
	}
}
