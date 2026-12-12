package dev.babycompanion.screen;

import dev.babycompanion.util.DyeColors;
import dev.babycompanion.companion.CompanionManager;
import dev.babycompanion.companion.CompanionPoses;
import dev.babycompanion.companion.CompanionType;
import dev.babycompanion.companion.CompanionVariants;
import dev.babycompanion.companion.Hats;
import dev.babycompanion.config.CompanionConfig;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.DyeColor;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;

/**
 * Settings screen (opened from ModMenu). Animal, look and hat are chosen from drop-down lists, the colour of the
 * collar / scarf from a colour wheel. A live preview uses the normal entity renderer, so resource packs are respected.
 */
public final class CompanionConfigScreen extends Screen {
	private static final int PREVIEW_SIZE = 110;
	private static final int COLUMN = 200;
	private static final int ROW = 22;
	private static final int TOP = 30;

	private final @Nullable Screen parent;
	private final CompanionConfig working;
	private @Nullable Mob preview;
	private @Nullable CompanionType previewType;
	private boolean previewDirty = true;
	private @Nullable Popup popup;

	public CompanionConfigScreen(@Nullable Screen parent) {
		super(Component.translatable("baby-companion.config.title"));
		this.parent = parent;
		this.working = CompanionConfig.get().copy();
	}

	// ------------------------------------------------------------------------------------------------------------
	// layout
	// ------------------------------------------------------------------------------------------------------------

	private int columnX() {
		return (this.width - (PREVIEW_SIZE + 12 + COLUMN)) / 2 + PREVIEW_SIZE + 12;
	}

	@Override
	protected void init() {
		popup = null;
		int x = columnX();
		int half = (COLUMN - 4) / 2;
		int x2 = x + half + 4;
		int y = TOP;

		addRenderableWidget(CycleButton.onOffBuilder(working.enabled)
				.create(x, y, half, 20, Component.translatable("baby-companion.config.enabled"), (b, v) -> working.enabled = v));
		addRenderableWidget(CycleButton.onOffBuilder(working.sounds)
				.create(x2, y, half, 20, Component.translatable("baby-companion.config.sounds"), (b, v) -> working.sounds = v));
		y += ROW;

		CompanionType type = working.type();
		addRenderableWidget(Button.builder(dropdownLabel("baby-companion.config.mob", Component.translatable(type.translationKey())), b ->
				openDropdown(b, Arrays.asList(CompanionType.values()), t -> Component.translatable(t.translationKey()), type, chosen -> {
					working.mob = chosen.id();
					previewDirty = true;
					rebuildWidgets();
				})).pos(x, y).size(half, 20).build());

		List<String> variants = variantIds(type);
		String currentVariant = working.variant(type);
		Button variant = Button.builder(dropdownLabel("baby-companion.config.variant", variantName(type, currentVariant)), b ->
				openDropdown(b, variants, v -> variantName(type, v), currentVariant, chosen -> {
					working.variants.put(type.id(), chosen);
					previewDirty = true;
					rebuildWidgets();
				})).pos(x2, y).size(half, 20).build();
		variant.active = variants.size() > 1;
		addRenderableWidget(variant);
		y += ROW;

		EditBox name = new EditBox(this.font, x, y, COLUMN, 20, Component.translatable("baby-companion.config.name"));
		name.setMaxLength(32);
		name.setValue(working.name);
		name.setHint(Component.translatable("baby-companion.config.name.hint"));
		name.setResponder(value -> {
			working.name = value;
			previewDirty = true;
		});
		addRenderableWidget(name);
		y += ROW;

		addRenderableWidget(CycleButton.onOffBuilder(working.showName)
				.create(x, y, half, 20, Component.translatable("baby-companion.config.show_name"), (b, v) -> {
					working.showName = v;
					previewDirty = true;
				}));
		String colorKey = type.isReindeer() ? "baby-companion.config.decorations"
				: type.hasNativeCollar() ? "baby-companion.config.collar" : "baby-companion.config.bandana";
		boolean wearsSomething = type.hasNativeCollar() || type.hasScarf() || type.isReindeer();
		Component colorLabel = wearsSomething
				? Component.translatable(colorKey).append(": ").append(colorName(working.collarColor))
				: Component.translatable(colorKey).append(": –");
		Button colorButton = Button.builder(colorLabel, b -> {
			int r = ColorWheelPopup.RADIUS + 6;
			int cx = Math.clamp(b.getX() + b.getWidth() / 2, r, this.width - r);
			int cy = Math.clamp(b.getY() + b.getHeight() / 2, r, this.height - r);
			popup = new ColorWheelPopup(cx, cy, working.collarColor, chosen -> {
				working.collarColor = chosen;
				previewDirty = true;
				rebuildWidgets();
			});
		}).pos(x2, y).size(half, 20).build();
		colorButton.active = wearsSomething;
		if (type.isReindeer()) {
			colorButton.setTooltip(Tooltip.create(Component.translatable("baby-companion.config.decorations.tooltip")));
		}
		if (!wearsSomething) {
			colorButton.setTooltip(Tooltip.create(Component.translatable("baby-companion.config.bandana.none")));
		}
		addRenderableWidget(colorButton);
		y += ROW;

		Button hatButton = Button.builder(dropdownLabel("baby-companion.config.hat", Component.translatable(Hats.translationKey(working.hat))), b ->
				openDropdown(b, Hats.IDS, h -> Component.translatable(Hats.translationKey(h)), working.hat, chosen -> {
					working.hat = chosen;
					previewDirty = true;
					rebuildWidgets();
				})).pos(x, y).size(half, 20).build();
		if (type.isReindeer()) {
			// the reindeer wears no hats: here its gear is chosen instead, with a wheel
			hatButton = Button.builder(Component.translatable("baby-companion.config.gear", Integer.bitCount(working.reindeerGear)), b -> openGearWheel(b))
					.pos(x, y).size(half, 20).build();
			hatButton.setTooltip(Tooltip.create(Component.translatable("baby-companion.config.gear.tooltip")));
			gearButton = hatButton;
		} else {
			gearButton = null;
		}
		addRenderableWidget(hatButton);
		CycleButton<Boolean> pickup = CycleButton.onOffBuilder(working.pickup)
				.create(x2, y, half, 20, Component.translatable("baby-companion.config.pickup"), (b, v) -> working.pickup = v);
		pickup.setTooltip(Tooltip.create(Component.translatable(type.allowsPickup() ? "baby-companion.config.pickup.tooltip"
				: "baby-companion.config.not_for_this_animal")));
		pickup.active = type.allowsPickup();
		addRenderableWidget(pickup);
		y += ROW;

		addRenderableWidget(new IntSlider(x, y, half, "baby-companion.config.sprint_distance", 3, 24, working.sprintDistance,
				v -> working.sprintDistance = v));
		addRenderableWidget(new IntSlider(x2, y, half, "baby-companion.config.wander_radius", 3, 32, working.wanderRadius,
				v -> working.wanderRadius = v));
		y += ROW;
		addRenderableWidget(new IntSlider(x, y, half, "baby-companion.config.teleport_distance", 16, 96, working.teleportDistance,
				v -> working.teleportDistance = v));
		// 0 = both, 1 = only cushion, 2 = only ball, 3 = none
		int props = working.ownCushion ? (working.ball ? 0 : 1) : (working.ball ? 2 : 3);
		CycleButton<Integer> propsButton = CycleButton.builder((Integer v) -> Component.translatable("baby-companion.config.props." + v), props)
				.withValues(0, 1, 2, 3)
				.create(x2, y, half, 20, Component.translatable("baby-companion.config.props"), (b, v) -> {
					working.ownCushion = v == 0 || v == 1;
					working.ball = v == 0 || v == 2;
				});
		propsButton.setTooltip(Tooltip.create(Component.translatable(type.allowsProps() ? "baby-companion.config.props.tooltip"
				: "baby-companion.config.not_for_this_animal")));
		propsButton.active = type.allowsProps();
		addRenderableWidget(propsButton);

		// below the preview: original Minecraft look or the look from resource packs (Fresh Animations, ...)
		CycleButton<Boolean> look = CycleButton.builder((Boolean v) -> Component.translatable(v ? "baby-companion.config.look.vanilla"
						: "baby-companion.config.look.packs"), working.vanillaLook)
				.withValues(true, false)
				.create(columnX() - 12 - PREVIEW_SIZE, TOP + 6 * ROW, PREVIEW_SIZE, 20, Component.translatable("baby-companion.config.look"),
						(b, v) -> {
							working.vanillaLook = v;
							previewDirty = true;
						});
		look.setTooltip(Tooltip.create(Component.translatable("baby-companion.config.look.tooltip")));
		addRenderableWidget(look);

		int buttonsY = this.height - 28;
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> saveAndClose())
				.pos(this.width / 2 - 154, buttonsY).size(150, 20).build());
		addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
				.pos(this.width / 2 + 4, buttonsY).size(150, 20).build());
	}

	private static Component dropdownLabel(String key, Component value) {
		return Component.translatable(key).append(": ").append(value).append(" ▾");
	}

	private <T> void openDropdown(Button anchor, List<T> values, Function<T, Component> label, T current, Consumer<T> onChoose) {
		popup = new DropdownPopup<>(anchor.getX(), anchor.getY() + anchor.getHeight(), Math.max(anchor.getWidth(), 110), this.height,
				values, label, current, onChoose);
	}

	private List<String> variantIds(CompanionType type) {
		List<String> ids = CompanionVariants.ids(type, this.minecraft.level);
		if (ids.size() <= 1 && this.minecraft.level == null) {
			// no world loaded: fall back to the vanilla looks
			ids = switch (type) {
				case CAT -> List.of("tabby", "black", "red", "siamese", "british_shorthair", "calico", "persian", "ragdoll", "white", "jellie", "all_black");
				case WOLF -> List.of("pale", "spotted", "snowy", "black", "ashen", "rusty", "woods", "chestnut", "striped");
				case PIG, CHICKEN -> List.of("temperate", "warm", "cold");
				default -> ids;
			};
		}
		return ids;
	}

	static Component variantName(CompanionType type, String id) {
		if (type == CompanionType.SHEEP) {
			return Component.translatable("color.minecraft." + id);
		}
		String key = CompanionVariants.translationKey(type, id);
		if (net.minecraft.locale.Language.getInstance().has(key)) {
			return Component.translatable(key);
		}
		String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
		StringBuilder pretty = new StringBuilder();
		for (String word : path.split("_")) {
			if (!word.isEmpty()) {
				pretty.append(pretty.isEmpty() ? "" : " ").append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1));
			}
		}
		return Component.literal(pretty.toString());
	}

	static MutableComponent colorName(String color) {
		if (color == null || "none".equals(color)) {
			return Component.translatable("baby-companion.config.collar.none");
		}
		DyeColor dye = DyeColor.byName(color, DyeColor.RED);
		return Component.literal("■ ").withColor(DyeColors.text(dye)).append(Component.translatable("color.minecraft." + dye.getName()));
	}

	// ------------------------------------------------------------------------------------------------------------
	// input: an open popup gets the input first
	// ------------------------------------------------------------------------------------------------------------

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (popup != null) {
			Popup open = popup;
			if (!open.click(event.x(), event.y()) || open.isDone()) {
				if (popup == open) {
					popup = null;
				}
			}
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (popup != null) {
			popup.scroll(scrollY);
			return true;
		}
		return super.mouseScrolled(x, y, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (popup != null && event.key() == 256) { // escape closes only the popup
			popup = null;
			return true;
		}
		return super.keyPressed(event);
	}

	// ------------------------------------------------------------------------------------------------------------
	// saving
	// ------------------------------------------------------------------------------------------------------------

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

	// ------------------------------------------------------------------------------------------------------------
	// preview
	// ------------------------------------------------------------------------------------------------------------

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
			preview.setCustomNameVisible(false); // the name is shown below the preview instead
		}
		CompanionManager.setPreview(preview, working);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		int mouseX = graphics.mouseX();
		int mouseY = graphics.mouseY();
		// while a wheel or list is open, the buttons underneath show no hover or tooltip
		if (popup != null) {
			graphics.extractWithoutMouse(() -> super.extractRenderState(graphics));
		} else {
			super.extractRenderState(graphics);
		}
		graphics.centeredText(this.font, this.title, this.width / 2, 12, 0xFFFFFFFF);

		int x0 = columnX() - 12 - PREVIEW_SIZE;
		int y0 = TOP;
		int x1 = x0 + PREVIEW_SIZE;
		int y1 = Math.min(y0 + 5 * ROW + 20, this.height - 46);
		graphics.fill(x0, y0, x1, y1, 0x66000000);

		updatePreview();
		if (preview != null) {
			float extent = Math.max(preview.getBbHeight(), preview.getBbWidth());
			int size = (int) Math.min(80.0F, 62.0F / Math.max(0.3F, extent));
			// while a popup is open the preview should not follow the mouse into the list
			Mob shown = preview;
			Runnable portrait = () -> EntityPortraitWidget.extractEntityInInventoryFollowsMouse(graphics, x0, y0 + 8, x1, y1 - 14, size, 0.0625F, shown);
			if (popup != null) {
				graphics.extractWithoutMouse(portrait);
			} else {
				portrait.run();
			}
		} else {
			graphics.centeredText(this.font, Component.translatable("baby-companion.config.preview_unavailable"), (x0 + x1) / 2, (y0 + y1) / 2, 0xFFAAAAAA);
		}
		String name = working.name == null ? "" : working.name.trim();
		if (!name.isEmpty()) {
			graphics.centeredText(this.font, Component.literal(name), (x0 + x1) / 2, y1 - 12, 0xFFFFFFFF);
		}
		graphics.centeredText(this.font, Component.translatable("baby-companion.config.hint"), this.width / 2, this.height - 41, 0xFFAAAAAA);

		if (popup != null) {
			graphics.nextStratum();
			popup.extract(graphics, this.font, mouseX, mouseY);
		}
	}

	/** Only for the in-game tests. */
	private void openGearWheel(Button b) {
		int r = GearWheelPopup.RADIUS + 6;
		int cx = Math.clamp(b.getX() + b.getWidth() / 2, r, this.width - r);
		int cy = Math.clamp(b.getY() + b.getHeight() / 2, r, this.height - r - 14);
		net.minecraft.world.item.DyeColor dye = net.minecraft.world.item.DyeColor.byName(working.collarColor, net.minecraft.world.item.DyeColor.RED);
		popup = new GearWheelPopup(cx, cy, working.reindeerGear, DyeColors.diffuse(dye), gear -> {
			working.reindeerGear = gear;
			previewDirty = true;
			Button gearButton = this.gearButton;
			if (gearButton != null) {
				gearButton.setMessage(Component.translatable("baby-companion.config.gear", Integer.bitCount(gear)));
			}
		});
	}

	private @Nullable Button gearButton;

	/** Only for the in-game tests. */
	public void debugOpenGearWheel() {
		if (gearButton != null) {
			openGearWheel(gearButton);
		}
	}

	public void debugOpenColorWheel() {
		popup = new ColorWheelPopup(this.width / 2, this.height / 2, working.collarColor, chosen -> {
		});
	}

	/** Only for the in-game tests. */
	public void debugOpenHatList() {
		popup = new DropdownPopup<>(columnX(), TOP + 5 * ROW, 110, this.height, Hats.IDS,
				h -> Component.translatable(Hats.translationKey(h)), working.hat, chosen -> {
		});
	}

	// ------------------------------------------------------------------------------------------------------------
	// widgets
	// ------------------------------------------------------------------------------------------------------------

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

	/** Something drawn above the screen that takes the mouse input while open. */
	interface Popup {
		void extract(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY);

		/** @return false when the click was outside (closes the popup) */
		boolean click(double x, double y);

		default void scroll(double amount) {
		}

		boolean isDone();
	}
}
