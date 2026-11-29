package dev.babycompanion.render;

import dev.babycompanion.BabyCompanionClient;
import dev.babycompanion.companion.CompanionManager;
import dev.babycompanion.config.CompanionConfig;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

import java.lang.reflect.Method;
import java.util.UUID;
import java.util.function.Function;

/**
 * Optional support for Entity Model Features (used by Fresh Animations): with the "vanilla look" option the companion
 * keeps the original Minecraft model. Uses reflection, so EMF stays an optional dependency.
 */
public final class EmfCompat {
	private EmfCompat() {
	}

	public static void register() {
		if (!FabricLoader.getInstance().isModLoaded("entity_model_features")) {
			return;
		}
		try {
			Class<?> api = Class.forName("traben.entity_model_features.EMFAnimationApi");
			for (Method method : api.getMethods()) {
				if (method.getName().equals("registerVanillaModelCondition") && method.getParameterCount() == 1
						&& method.getParameterTypes()[0].isAssignableFrom(Function.class)) {
					Function<Object, Boolean> condition = EmfCompat::useVanillaModel;
					method.invoke(null, condition);
					BabyCompanionClient.LOGGER.info("Registered vanilla model condition with Entity Model Features");
					return;
				}
			}
			BabyCompanionClient.LOGGER.info("Entity Model Features has no vanilla model condition API, companion may use pack models");
		} catch (Throwable e) {
			BabyCompanionClient.LOGGER.warn("Could not register with Entity Model Features", e);
		}
	}

	private static Boolean useVanillaModel(Object emfEntity) {
		try {
			Mob live = CompanionManager.entity();
			Mob preview = CompanionManager.previewEntity();
			if (live != null && matches(emfEntity, live)) {
				return CompanionConfig.get().vanillaLook;
			}
			if (preview != null && matches(emfEntity, preview)) {
				CompanionConfig config = CompanionManager.previewConfig();
				return config != null && config.vanillaLook;
			}
		} catch (Throwable ignored) {
			// never break other entities' rendering
		}
		return false;
	}

	private static boolean matches(Object emfEntity, Entity entity) throws ReflectiveOperationException {
		if (emfEntity == entity) {
			return true;
		}
		if (emfEntity instanceof Entity) {
			return false;
		}
		Method uuid = emfEntity.getClass().getMethod("etf$getUuid");
		return entity.getUUID().equals((UUID) uuid.invoke(emfEntity));
	}
}
