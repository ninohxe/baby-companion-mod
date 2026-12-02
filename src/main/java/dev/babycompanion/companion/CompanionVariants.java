package dev.babycompanion.companion;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.entity.animal.panda.Panda;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * The different looks ("Arten") of each animal. Data-driven variants (cats, wolves, pigs, chickens) are read from
 * the registries, so variants added by data packs show up too.
 */
public final class CompanionVariants {
	private CompanionVariants() {
	}

	/** All variant ids for the type, default first. Needs a level for the registry based ones. */
	public static List<String> ids(CompanionType type, Level level) {
		List<String> ids = new ArrayList<>();
		switch (type) {
			case CAT -> addRegistry(ids, level, Registries.CAT_VARIANT, "tabby");
			case WOLF -> addRegistry(ids, level, Registries.WOLF_VARIANT, "pale");
			case PIG -> addRegistry(ids, level, Registries.PIG_VARIANT, "temperate");
			case CHICKEN -> addRegistry(ids, level, Registries.CHICKEN_VARIANT, "temperate");
			case FOX -> {
				for (Fox.Variant v : Fox.Variant.values()) {
					ids.add(v.getSerializedName());
				}
			}
			case RABBIT -> {
				for (Rabbit.Variant v : Rabbit.Variant.values()) {
					ids.add(v.getSerializedName());
				}
			}
			case SHEEP -> {
				for (DyeColor c : DyeColor.values()) {
					ids.add(c.getName());
				}
			}
			case PANDA -> {
				for (Panda.Gene g : Panda.Gene.values()) {
					if (g != Panda.Gene.WEAK) { // the sneezing panda is left out on purpose
						ids.add(g.getSerializedName());
					}
				}
			}
			case REINDEER -> {
				ids.add("classic");
				ids.add("red_nose");
			}
		}
		return ids;
	}

	private static <T> void addRegistry(List<String> ids, Level level, ResourceKey<Registry<T>> key, String preferredFirst) {
		if (level == null) {
			ids.add(preferredFirst);
			return;
		}
		Optional<? extends Registry<T>> registry = level.registryAccess().lookup(key);
		if (registry.isEmpty()) {
			ids.add(preferredFirst);
			return;
		}
		List<String> found = new ArrayList<>();
		for (var id : registry.get().keySet()) {
			found.add(id.getNamespace().equals("minecraft") ? id.getPath() : id.toString());
		}
		found.sort(Comparator.<String, Boolean>comparing(s -> !s.equals(preferredFirst)).thenComparing(s -> s));
		ids.addAll(found);
	}

	public static String defaultId(CompanionType type) {
		return switch (type) {
			case REINDEER -> "classic";
			case CAT -> "tabby";
			case WOLF -> "pale";
			case PIG, CHICKEN -> "temperate";
			case FOX -> "red";
			case RABBIT -> "brown";
			case SHEEP -> "white";
			case PANDA -> "normal";
		};
	}

	/** Applies the variant to the entity. Unknown ids are ignored. */
	public static void apply(Mob mob, CompanionType type, String id) {
		if (id == null || id.isEmpty()) {
			return;
		}
		try {
			switch (type) {
				case CAT -> applyRegistry(mob, Registries.CAT_VARIANT, id, DataComponents.CAT_VARIANT);
				case WOLF -> applyRegistry(mob, Registries.WOLF_VARIANT, id, DataComponents.WOLF_VARIANT);
				case PIG -> applyRegistry(mob, Registries.PIG_VARIANT, id, DataComponents.PIG_VARIANT);
				case CHICKEN -> applyRegistry(mob, Registries.CHICKEN_VARIANT, id, DataComponents.CHICKEN_VARIANT);
				case FOX -> {
					for (Fox.Variant v : Fox.Variant.values()) {
						if (v.getSerializedName().equals(id)) {
							mob.setComponent(DataComponents.FOX_VARIANT, v);
						}
					}
				}
				case RABBIT -> {
					for (Rabbit.Variant v : Rabbit.Variant.values()) {
						if (v.getSerializedName().equals(id)) {
							mob.setComponent(DataComponents.RABBIT_VARIANT, v);
						}
					}
				}
				case SHEEP -> mob.setComponent(DataComponents.SHEEP_COLOR, DyeColor.byName(id, DyeColor.WHITE));
				case PANDA -> {
					if (mob instanceof Panda panda) {
						for (Panda.Gene g : Panda.Gene.values()) {
							if (g != Panda.Gene.WEAK && g.getSerializedName().equals(id)) {
								panda.setMainGene(g);
								panda.setHiddenGene(g);
							}
						}
					}
				}
			}
		} catch (RuntimeException ignored) {
			// an unknown or removed variant: keep the default look
		}
	}

	private static <T> void applyRegistry(Mob mob, ResourceKey<Registry<T>> registryKey, String id,
			net.minecraft.core.component.DataComponentType<Holder<T>> component) {
		Optional<? extends Registry<T>> registry = mob.registryAccess().lookup(registryKey);
		if (registry.isEmpty()) {
			return;
		}
		net.minecraft.resources.Identifier identifier = id.contains(":")
				? net.minecraft.resources.Identifier.parse(id)
				: net.minecraft.resources.Identifier.withDefaultNamespace(id);
		registry.get().get(ResourceKey.create(registryKey, identifier)).ifPresent(holder -> mob.setComponent(component, holder));
	}

	/** Translation key for the variant name; falls back to a prettified id in the screen. */
	public static String translationKey(CompanionType type, String id) {
		return "baby-companion.variant." + type.id() + "." + id.toLowerCase(Locale.ROOT).replace(':', '.');
	}
}
