package dev.babycompanion.render;

import dev.babycompanion.util.DyeColors;
import dev.babycompanion.companion.CompanionBrain;
import dev.babycompanion.companion.CompanionManager;
import dev.babycompanion.companion.CompanionType;
import dev.babycompanion.companion.Hats;
import dev.babycompanion.companion.WorldProps;
import dev.babycompanion.config.CompanionConfig;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Extra data attached to the companion's render state while it is extracted, read again when drawing.
 *
 * @param type        the animal
 * @param squash      0..1 strength of the petting squash animation
 * @param bandanaColor ARGB colour of the neck scarf, or 0 for none
 * @param cushionColor ARGB colour of the own cushion bed
 * @param poseStyle   our own pose (loaf / sploot) or null
 * @param poseAmount  0..1 blend into that pose
 * @param lift        how many blocks the companion is lifted (lying in its cushion)
 * @param eyesClosed  draw closed eyes (sleeping)
 * @param hat         the hat item to draw, or null
 * @param faceAccessory hat sits on the face (glasses) instead of on top of the head
 * @param heldPosition smooth position while carried, or null
 * @param vanillaLook  draw with the original Minecraft textures (ignore resource packs)
 */
public record CompanionRenderData(
		CompanionType type,
		float squash,
		int bandanaColor,
		int cushionColor,
		CompanionType.@Nullable Pose poseStyle,
		float poseAmount,
		float lift,
		boolean eyesClosed,
		@Nullable ItemStackRenderState hat,
		boolean faceAccessory,
		@Nullable Vec3 heldPosition,
		boolean vanillaLook
) {
	public static final RenderStateDataKey<CompanionRenderData> KEY = RenderStateDataKey.create(() -> "baby-companion data");

	private static final int DEFAULT_CUSHION = 0xFFC9A27E;

	/** Returns data for the companion (or the preview in the config screen), null for every other entity. */
	public static @Nullable CompanionRenderData create(Entity entity, float partialTick) {
		CompanionConfig config;
		CompanionBrain brain = CompanionManager.brain();
		boolean live = brain != null && entity == brain.mob();
		if (live) {
			config = CompanionConfig.get();
		} else if (entity == CompanionManager.previewEntity()) {
			config = CompanionManager.previewConfig();
		} else {
			return null;
		}
		if (config == null) {
			return null;
		}
		CompanionType type = config.type();
		DyeColor dye = CompanionManager.collarColor(config);
		int bandana = dye != null && type.hasScarf() ? 0xFF000000 | DyeColors.diffuse(dye) : 0;
		int cushionColor = dye != null ? 0xFF000000 | DyeColors.diffuse(dye) : DEFAULT_CUSHION;

		ItemStackRenderState hat = null;
		if (!Hats.NONE.equals(config.hat) && type.allowsHat()) {
			hat = new ItemStackRenderState();
			Minecraft minecraft = Minecraft.getInstance();
			minecraft.getItemModelResolver().updateForTopItem(hat, Hats.stack(config.hat), ItemDisplayContext.HEAD, entity.level(), null, 0);
			if (hat.isEmpty()) {
				hat = null;
			}
		}

		if (!live) {
			return new CompanionRenderData(type, 0.0F, bandana, cushionColor, null, 0.0F, 0.0F, false, hat, Hats.isFaceAccessory(config.hat), null, config.vanillaLook);
		}
		Vec3 held = null;
		if (brain.isHeld() && Minecraft.getInstance().player != null) {
			held = brain.heldPosition(Minecraft.getInstance().player, partialTick);
		}
		float lift = 0.0F;
		WorldProps.Cushion cushion = WorldProps.cushion();
		if (held == null && cushion != null && cushion.contains(entity.position())) {
			lift = cushion.topHeight() * cushion.grow(partialTick);
		}
		boolean eyesClosed = brain.isSleeping() && type.needsOwnClosedEyes();
		return new CompanionRenderData(type, brain.petSquash(partialTick), bandana, cushionColor, brain.poseStyle(),
				brain.poseAmount(partialTick), lift, eyesClosed, hat, Hats.isFaceAccessory(config.hat), held, config.vanillaLook);
	}
}
