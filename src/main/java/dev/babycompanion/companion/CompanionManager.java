package dev.babycompanion.companion;

import dev.babycompanion.BabyCompanionClient;
import dev.babycompanion.config.CompanionConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.DyeColor;
import org.jspecify.annotations.Nullable;

/**
 * Owns the one companion entity. The entity only exists on this client: it is never added to the level's entity
 * list and never sent to the server. It is ticked from here and handed to the renderer through a small mixin.
 */
public final class CompanionManager {
	/** Far away from ids the server hands out. */
	private static final int ENTITY_ID = -1_337_420;

	private static @Nullable CompanionBrain brain;
	private static @Nullable ClientLevel level;
	private static @Nullable CompanionType type;
	private static boolean dirty = true;

	private CompanionManager() {
	}

	public static @Nullable Mob entity() {
		return brain == null ? null : brain.mob();
	}

	public static @Nullable CompanionBrain brain() {
		return brain;
	}

	public static boolean isCompanion(Entity entity) {
		return brain != null && entity == brain.mob();
	}

	/** Re-apply name / collar / animal after the config changed. */
	public static void markDirty() {
		dirty = true;
	}

	public static void clear() {
		brain = null;
		level = null;
		type = null;
	}

	public static void tick(Minecraft minecraft) {
		CompanionConfig config = CompanionConfig.get();
		LocalPlayer player = minecraft.player;
		ClientLevel currentLevel = minecraft.level;
		if (player == null || currentLevel == null || !config.enabled || player.isSpectator()) {
			clear();
			return;
		}

		if (brain == null || level != currentLevel || type != config.type() || brain.mob().isRemoved()) {
			spawn(currentLevel, player, config);
			if (brain == null) {
				return;
			}
		}
		if (dirty) {
			applyAppearance(brain.mob(), config);
			dirty = false;
		}

		Mob mob = brain.mob();
		mob.setOldPosAndRot();
		float oldHeadRot = mob.getYHeadRot();
		mob.tickCount++;
		brain.tick(player, config);
		try {
			// Vanilla tick for animations (tail, sitting/lying transitions, ...). On the client this does not move
			// the entity, our own movement above already did that.
			mob.tick();
		} catch (RuntimeException e) {
			BabyCompanionClient.LOGGER.debug("Companion tick failed", e);
		}
		mob.yHeadRotO = oldHeadRot;
	}

	private static void spawn(ClientLevel currentLevel, LocalPlayer player, CompanionConfig config) {
		clear();
		CompanionType wanted = config.type();
		EntityType<?> entityType = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace(wanted.id()));
		Entity created = entityType == null ? null : entityType.create(currentLevel, EntitySpawnReason.LOAD);
		if (!(created instanceof Mob mob)) {
			BabyCompanionClient.LOGGER.warn("Could not create companion of type {}", wanted.id());
			return;
		}
		mob.setId(ENTITY_ID);
		if (mob instanceof AgeableMob ageable) {
			ageable.setBaby(true);
		}
		mob.setSilent(true);
		AttributeInstance followRange = mob.getAttribute(Attributes.FOLLOW_RANGE);
		if (followRange != null) {
			followRange.setBaseValue(48.0);
		}

		CompanionBrain newBrain = new CompanionBrain(mob, wanted);
		newBrain.placeAt(player.getX(), player.getY(), player.getZ());
		newBrain.teleportNear(player);
		mob.setYRot(player.getYRot() + 180.0F);
		mob.yBodyRot = mob.getYRot();
		mob.setYHeadRot(mob.getYRot());
		mob.setOldPosAndRot();

		brain = newBrain;
		level = currentLevel;
		type = wanted;
		dirty = true;
	}

	private static void applyAppearance(Mob mob, CompanionConfig config) {
		String name = config.name == null ? "" : config.name.trim();
		if (name.isEmpty()) {
			mob.setCustomName(null);
			mob.setCustomNameVisible(false);
		} else {
			mob.setCustomName(Component.literal(name));
			mob.setCustomNameVisible(config.showName);
		}

		DyeColor collar = collarColor(config);
		if (mob instanceof Wolf wolf) {
			wolf.setTame(collar != null, false);
			if (collar != null) {
				wolf.setCollarColor(collar);
			}
		} else if (mob instanceof Cat cat) {
			cat.setTame(collar != null, false);
			if (collar != null) {
				cat.setCollarColor(collar);
			}
		}
	}

	public static @Nullable DyeColor collarColor(CompanionConfig config) {
		if (config.collarColor == null || config.collarColor.equals("none")) {
			return null;
		}
		for (DyeColor color : DyeColor.values()) {
			if (color.getName().equals(config.collarColor)) {
				return color;
			}
		}
		return null;
	}
}
