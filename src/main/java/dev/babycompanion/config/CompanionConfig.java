package dev.babycompanion.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.babycompanion.BabyCompanionClient;
import dev.babycompanion.companion.CompanionType;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Plain JSON config stored in config/baby-companion.json.
 * Field names are the JSON keys, so keep them stable.
 */
public final class CompanionConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("baby-companion.json");

	private static CompanionConfig instance;

	// --- persisted values -------------------------------------------------
	public boolean enabled = true;
	/** One of {@link CompanionType} ids, e.g. "cat". */
	public String mob = CompanionType.CAT.id();
	public String name = "";
	public boolean showName = true;
	/** Dye colour name (e.g. "red") or "none" for no collar. */
	public String collarColor = "red";
	/** From this distance on the companion sprints after you. */
	public int sprintDistance = 7;
	/** How far from you it may wander around, sit down or lie down. */
	public int wanderRadius = 10;
	/** If you are further away than this, it teleports to you. */
	public int teleportDistance = 28;
	public boolean sounds = true;
	/** Chosen look per animal id, e.g. "wolf" -> "rusty". */
	public java.util.Map<String, String> variants = new java.util.HashMap<>();
	/** One of {@link dev.babycompanion.companion.Hats#IDS}. */
	public String hat = "none";
	/** Shift + right click picks the companion up. */
	public boolean pickup = true;
	/** Now and then the companion pops up its own cushion bed. */
	public boolean ownCushion = true;
	/** Now and then the companion pops up a ball to play with. */
	public boolean ball = true;
	/** Always draw the companion with the original Minecraft textures and models, ignoring resource packs. */
	public boolean vanillaLook = true;
	/** The reindeer's gear as flags (harness, scarf, fairy lights, saddle blanket), see ReindeerDecorations. */
	public int reindeerGear = 3;

	// ----------------------------------------------------------------------

	public static CompanionConfig get() {
		if (instance == null) {
			load();
		}
		return instance;
	}

	public static void load() {
		CompanionConfig loaded = null;
		if (Files.exists(FILE)) {
			try (Reader reader = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
				loaded = GSON.fromJson(reader, CompanionConfig.class);
			} catch (Exception e) {
				BabyCompanionClient.LOGGER.warn("Could not read {}, using defaults", FILE, e);
			}
		}
		instance = loaded != null ? loaded : new CompanionConfig();
		instance.sanitize();
		if (loaded == null) {
			save();
		}
	}

	public static void save() {
		CompanionConfig config = get();
		config.sanitize();
		try {
			Files.createDirectories(FILE.getParent());
			try (Writer writer = Files.newBufferedWriter(FILE, StandardCharsets.UTF_8)) {
				GSON.toJson(config, writer);
			}
		} catch (IOException e) {
			BabyCompanionClient.LOGGER.warn("Could not save {}", FILE, e);
		}
	}

	public CompanionConfig copy() {
		return GSON.fromJson(GSON.toJson(this), CompanionConfig.class);
	}

	public void applyFrom(CompanionConfig other) {
		this.enabled = other.enabled;
		this.mob = other.mob;
		this.name = other.name;
		this.showName = other.showName;
		this.collarColor = other.collarColor;
		this.sprintDistance = other.sprintDistance;
		this.wanderRadius = other.wanderRadius;
		this.teleportDistance = other.teleportDistance;
		this.sounds = other.sounds;
		this.variants = new java.util.HashMap<>(other.variants);
		this.hat = other.hat;
		this.pickup = other.pickup;
		this.ownCushion = other.ownCushion;
		this.ball = other.ball;
		this.vanillaLook = other.vanillaLook;
		this.reindeerGear = other.reindeerGear;
		sanitize();
	}

	public CompanionType type() {
		return CompanionType.byId(mob);
	}

	public String variant(CompanionType type) {
		String v = variants.get(type.id());
		return v == null || v.isEmpty() ? dev.babycompanion.companion.CompanionVariants.defaultId(type) : v;
	}

	private void sanitize() {
		if (name == null) name = "";
		if (name.length() > 32) name = name.substring(0, 32);
		mob = CompanionType.byId(mob).id();
		if (collarColor == null) collarColor = "none";
		if (variants == null) variants = new java.util.HashMap<>();
		if (hat == null || !dev.babycompanion.companion.Hats.isValid(hat)) hat = "none";
		sprintDistance = clamp(sprintDistance, 3, 24);
		wanderRadius = clamp(wanderRadius, 3, 32);
		teleportDistance = clamp(teleportDistance, Math.max(16, sprintDistance + 4), 96);
	}

	private static int clamp(int v, int min, int max) {
		return Math.max(min, Math.min(max, v));
	}
}
