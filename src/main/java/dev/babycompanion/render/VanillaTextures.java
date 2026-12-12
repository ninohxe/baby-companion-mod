package dev.babycompanion.render;

import com.mojang.blaze3d.platform.NativeImage;
import dev.babycompanion.BabyCompanionClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.jspecify.annotations.Nullable;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * "Vanilla look": copies of the original Minecraft textures, read straight from the game's own resources so that no
 * resource pack can change them. Used only for the companion (and its preview) when the option is on.
 */
public final class VanillaTextures {
	private static final String PREFIX = "vanilla/";
	private static final Map<Identifier, Identifier> COPIES = new HashMap<>();
	/** GPU textures of the copies; the texture manager does not free them by itself. */
	private static final Map<Identifier, TextureResources> GPU = new HashMap<>();

	/** While true, entity render types created right now use the vanilla copies (see RenderTypesMixin). */
	public static boolean active;

	private VanillaTextures() {
	}

	/** The vanilla copy of an entity texture, or the texture itself if there is no vanilla version. */
	public static Identifier map(Identifier texture) {
		if (!"minecraft".equals(texture.getNamespace()) || !texture.getPath().startsWith("textures/entity/")) {
			return texture;
		}
		Identifier copy = COPIES.computeIfAbsent(texture, VanillaTextures::load);
		return copy != null ? copy : texture;
	}

	private static @Nullable Identifier load(Identifier texture) {
		NativeImage image = readVanilla(texture);
		if (image == null) {
			return null; // e.g. extra textures from mods or resource packs: keep them
		}
		Identifier copy = Identifier.fromNamespaceAndPath("baby-companion", PREFIX + texture.getNamespace() + "/" + texture.getPath());
		try (image) {
			TextureResources resources = TextureResources.from2dImage(copy::toString, image);
			GPU.put(copy, resources);
			Minecraft.getInstance().getTextureManager().registerProvider(copy, new ExternalTextureProvider(resources));
		}
		return copy;
	}

	/** Reads a texture from the game's own resources only (no resource packs). The caller must close it. */
	public static @Nullable NativeImage readVanilla(Identifier texture) {
		Optional<Resource> resource = Minecraft.getInstance().getVanillaPackResources().asResourceManager().getResource(texture);
		if (resource.isEmpty()) {
			return null;
		}
		try (InputStream in = resource.get().open()) {
			return NativeImage.read(in);
		} catch (Exception e) {
			BabyCompanionClient.LOGGER.debug("Could not read vanilla texture {}", texture, e);
			return null;
		}
	}

	/** The original texture behind one of our copies, or null if it is not a copy. */
	public static @Nullable Identifier original(Identifier copy) {
		if (!"baby-companion".equals(copy.getNamespace()) || !copy.getPath().startsWith(PREFIX)) {
			return null;
		}
		String rest = copy.getPath().substring(PREFIX.length());
		int slash = rest.indexOf('/');
		return slash < 0 ? null : Identifier.fromNamespaceAndPath(rest.substring(0, slash), rest.substring(slash + 1));
	}

	/** Only for the in-game tests. */
	public static int debugCount() {
		return (int) COPIES.values().stream().filter(java.util.Objects::nonNull).count();
	}

	public static void clear() {
		for (Identifier copy : COPIES.values()) {
			if (copy != null) {
				Minecraft.getInstance().getTextureManager().release(copy);
			}
		}
		COPIES.clear();
		GPU.values().forEach(TextureResources::close);
		GPU.clear();
	}
}
