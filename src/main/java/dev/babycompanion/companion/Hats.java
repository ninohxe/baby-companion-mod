package dev.babycompanion.companion;

import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Hats from the "Custom Hats" resource pack by ninohxe. The models live in assets/baby-companion/models/hat and are
 * rendered as item models (item definition assets/baby-companion/items/hat_*.json), so a resource pack can replace
 * them like any other item model.
 */
public final class Hats {
	public static final String NONE = "none";

	/** Hat ids in the order they appear in the menu. */
	public static final List<String> IDS = List.of(
			NONE, "party_hat", "crown", "wizard_hat", "top_hat_red", "top_hat_green", "top_hat_blue", "captain",
			"straw_hat", "safari_hat", "flower_wreath", "bunny_ears", "bunny_ears_tilted", "glasses");

	private static final Map<String, ItemStack> STACKS = new HashMap<>();

	private Hats() {
	}

	public static boolean isValid(String id) {
		return IDS.contains(id);
	}

	/** Glasses sit on the face, everything else on top of the head. */
	public static boolean isFaceAccessory(String id) {
		return "glasses".equals(id);
	}

	public static ItemStack stack(String id) {
		return STACKS.computeIfAbsent(id, key -> {
			ItemStack stack = new ItemStack(Items.PAPER);
			stack.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("baby-companion", "hat_" + key));
			return stack;
		});
	}

	public static String translationKey(String id) {
		return "baby-companion.hat." + id;
	}
}
