package dev.babycompanion;

import dev.babycompanion.companion.CompanionManager;
import dev.babycompanion.companion.PetHandler;
import dev.babycompanion.config.CompanionConfig;
import dev.babycompanion.render.AccessoryLayer;
import dev.babycompanion.render.EmfCompat;
import dev.babycompanion.render.EyeLids;
import dev.babycompanion.render.VanillaTextures;
import dev.babycompanion.render.PropRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.InvalidateRenderStateCallback;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BabyCompanionClient implements ClientModInitializer {
	public static final String MOD_ID = "baby-companion";
	public static final Logger LOGGER = LoggerFactory.getLogger("Baby Companion");

	@Override
	public void onInitializeClient() {
		CompanionConfig.load();

		ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
			PetHandler.tickCooldown();
			CompanionManager.tick(minecraft);
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, minecraft) -> CompanionManager.clear());

		LivingEntityRenderLayerRegistrationCallback.EVENT.register(AccessoryLayer::register);
		LevelRenderEvents.COLLECT_SUBMITS.register(PropRenderer::collectSubmits);
		InvalidateRenderStateCallback.EVENT.register(() -> {
			EyeLids.clearCache();
			VanillaTextures.clear();
		});
		EmfCompat.register();
	}
}
