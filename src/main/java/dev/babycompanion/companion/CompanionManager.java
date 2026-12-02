package dev.babycompanion.companion;

import dev.babycompanion.BabyCompanionClient;
import dev.babycompanion.config.CompanionConfig;
import dev.babycompanion.mixin.CatAccessor;
import dev.babycompanion.mixin.WolfAccessor;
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
import net.minecraft.world.level.Level;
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
	private static boolean frozen;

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

	/** Stops the brain (used by the in-game tests to take screenshots). */
	public static void setFrozen(boolean value) {
		frozen = value;
	}

	/** Re-apply name / collar / animal after the config changed. */
	public static void markDirty() {
		dirty = true;
	}

	public static void clear() {
		WorldProps.clear();
		SleepZs.clear();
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

		if (minecraft.isPaused()) {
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
		mob.commonTick(); // old position/rotation for interpolation + tickCount, like ClientLevel does
		if (brain.isHeld()) {
			// in your arms it counts as standing: no flapping, no falling animations
			mob.setOnGround(true);
		}
		float oldHeadRot = mob.getYHeadRot();
		if (!frozen) {
			brain.tick(player, config);
		} else {
			brain.tickFrozen();
		}
		try {
			// Vanilla tick for animations (tail, sitting/lying transitions, ...). On the client this does not move
			// the entity, our own movement above already did that.
			mob.tick();
		} catch (RuntimeException e) {
			BabyCompanionClient.LOGGER.debug("Companion tick failed", e);
		}
		mob.yHeadRotO = oldHeadRot;
		WorldProps.applySettings(config.ownCushion && config.type().allowsProps(), config.ball && config.type().allowsProps());
		WorldProps.tick(currentLevel, player);
		SleepZs.tick();
		if (brain.isHeld()) {
			// vanilla animates walking from the change in position: you walking would make it "run" in your arms
			mob.walkAnimation.stop();
			// vanilla turns the body towards the walking direction, but in your arms it should keep its pose
			float yaw = brain.heldYaw(player, 1.0F);
			mob.yBodyRot = yaw;
			mob.yBodyRotO = yaw;
		}
	}

	private static void spawn(ClientLevel currentLevel, LocalPlayer player, CompanionConfig config) {
		clear();
		CompanionType wanted = config.type();
		Mob mob = createBaby(currentLevel, wanted);
		if (mob == null) {
			return;
		}
		mob.setId(ENTITY_ID);
		mob.setSilent(true);
		mob.setNoAi(true); // vanilla must never move it, our brain does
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
		reindeerDecorations = ReindeerDecorations.roll(newBrain.random());
		level = currentLevel;
		type = wanted;
		dirty = true;
	}

	/** Creates a client-only baby of the given type (also used for the preview in the config screen). */
	public static @Nullable Mob createBaby(Level level, CompanionType companionType) {
		EntityType<?> entityType = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace(companionType.entityId()));
		Entity created;
		try {
			created = entityType == null ? null : entityType.create(level, EntitySpawnReason.LOAD);
		} catch (RuntimeException e) {
			BabyCompanionClient.LOGGER.warn("Could not create companion of type {}", companionType.id(), e);
			return null;
		}
		if (!(created instanceof Mob mob)) {
			BabyCompanionClient.LOGGER.warn("Could not create companion of type {}", companionType.id());
			return null;
		}
		if (mob instanceof AgeableMob ageable) {
			ageable.setBaby(companionType.babyEntity());
		}
		return mob;
	}

	// --- preview used by the config screen -------------------------------------------------------------------

	private static @Nullable Mob previewEntity;
	private static int reindeerDecorations = ReindeerDecorations.HARNESS;
	private static int previewDecorations = ReindeerDecorations.HARNESS;

	/** The reindeer's decorations for this appearance (a random mix, chosen each time it appears). */
	public static int reindeerDecorations(Entity entity) {
		return entity == previewEntity ? previewDecorations : reindeerDecorations;
	}

	/** Is this the companion (or its preview) shown as a reindeer? */
	public static boolean isReindeer(Entity entity) {
		if (brain != null && entity == brain.mob()) {
			return CompanionConfig.get().type().isReindeer();
		}
		return entity == previewEntity && previewEntity != null && previewConfig != null && previewConfig.type().isReindeer();
	}

	/** Only for the in-game tests. */
	public static void debugSetReindeerDecorations(int decorations) {
		reindeerDecorations = decorations;
		previewDecorations = decorations;
	}
	private static @Nullable CompanionConfig previewConfig;

	public static void setPreview(@Nullable Mob entity, @Nullable CompanionConfig config) {
		if (entity != previewEntity) {
			previewDecorations = ReindeerDecorations.roll(net.minecraft.util.RandomSource.create());
		}
		previewEntity = entity;
		previewConfig = config;
	}

	public static @Nullable Mob previewEntity() {
		return previewEntity;
	}

	public static @Nullable CompanionConfig previewConfig() {
		return previewConfig;
	}

	public static void applyAppearance(Mob mob, CompanionConfig config) {
		CompanionType type = config.type();
		CompanionVariants.apply(mob, type, config.variant(type));
		String name = config.name == null ? "" : config.name.trim();
		if (name.isEmpty()) {
			mob.setCustomName(null);
			mob.setCustomNameVisible(false);
		} else {
			mob.setCustomName(Component.literal(name));
			mob.setCustomNameVisible(config.showName && !(brain != null && brain.mob() == mob && brain.isHeld()));
		}

		DyeColor collar = collarColor(config);
		if (mob instanceof Wolf wolf) {
			wolf.setTame(collar != null, false);
			if (collar != null) {
				((WolfAccessor) wolf).babycompanion$setCollarColor(collar);
			}
		} else if (mob instanceof Cat cat) {
			cat.setTame(collar != null, false);
			if (collar != null) {
				((CatAccessor) cat).babycompanion$setCollarColor(collar);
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
