package dev.babycompanion.companion;

/**
 * The animals that can be chosen as a companion. Only ids are stored here, the actual {@code EntityType}/
 * {@code SoundEvent} objects are looked up from the registries at runtime.
 */
public enum CompanionType {
	CAT("cat", Pose.REAL, Pose.REAL, true, 0.0F, "entity.cat.ambient", "entity.cat.purr"),
	WOLF("wolf", Pose.REAL, Pose.SPLOOT, true, 2.5F, "entity.wolf.ambient", "entity.wolf.pant"),
	FOX("fox", Pose.REAL, Pose.REAL, false, 0.0F, "entity.fox.ambient", "entity.fox.sniff"),
	CHICKEN("chicken", Pose.LOAF, Pose.LOAF, false, 2.0F, "entity.chicken.ambient", "entity.chicken.ambient"),
	PIG("pig", Pose.LOAF, Pose.SPLOOT, false, 2.0F, "entity.pig.ambient", "entity.pig.ambient"),
	SHEEP("sheep", Pose.LOAF, Pose.SPLOOT, false, 4.5F, "entity.sheep.ambient", "entity.sheep.ambient"),
	RABBIT("rabbit", Pose.LOAF, Pose.LOAF, false, 1.0F, "entity.rabbit.ambient", "entity.rabbit.ambient"),
	// the vanilla sitting / lying-on-back poses of the baby panda look distorted, so it gets our own poses
	PANDA("panda", Pose.LOAF, Pose.SPLOOT, false, 2.0F, "entity.panda.ambient", "entity.panda.eat"),
	// Minecraft has no reindeer: an own model on top of an invisible grown-up goat (only used for movement and collision,
	// its 0.9 x 1.3 hitbox matches the size of the reindeer model).
	// LOAF = sitting, SPLOOT = lying, both drawn by the reindeer model itself.
	REINDEER("reindeer", "goat", Pose.LOAF, Pose.SPLOOT, false, 0.0F, "entity.goat.ambient", "entity.goat.ambient");

	public enum Pose {
		/** The vanilla model has a real pose for this. */
		REAL,
		/** Own pose: legs tucked under the body like a loaf of bread. */
		LOAF,
		/** Own pose: lying flat on the belly, front legs forward and hind legs stretched back. */
		SPLOOT
	}

	private final String id;
	private final String entityId;
	private final Pose sit;
	private final Pose lie;
	private final boolean nativeCollar;
	/** How many model pixels the body sinks when the legs are tucked away / stretched out. */
	private final float legLength;
	private final String ambientSound;
	private final String petSound;

	CompanionType(String id, Pose sit, Pose lie, boolean nativeCollar, float legLength, String ambientSound, String petSound) {
		this(id, id, sit, lie, nativeCollar, legLength, ambientSound, petSound);
	}

	CompanionType(String id, String entityId, Pose sit, Pose lie, boolean nativeCollar, float legLength, String ambientSound, String petSound) {
		this.id = id;
		this.entityId = entityId;
		this.sit = sit;
		this.lie = lie;
		this.nativeCollar = nativeCollar;
		this.legLength = legLength;
		this.ambientSound = ambientSound;
		this.petSound = petSound;
	}

	public String id() {
		return id;
	}

	/** The vanilla entity used underneath (for the reindeer: a baby goat that is never drawn). */
	public String entityId() {
		return entityId;
	}

	/** The entity underneath is a baby (all real animals) or grown up (the reindeer, to get a fitting hitbox). */
	public boolean babyEntity() {
		return this != REINDEER;
	}

	/** Our own model instead of the vanilla one. */
	public boolean isReindeer() {
		return this == REINDEER;
	}

	/** Own cushion bed and ball: not for the reindeer. */
	public boolean allowsProps() {
		return this != REINDEER;
	}

	/** Shift + right click to carry it: not for the reindeer. */
	public boolean allowsPickup() {
		return this != REINDEER;
	}

	/** Hats: not for the reindeer (antlers). */
	public boolean allowsHat() {
		return this != REINDEER;
	}

	/** Ticks until it can be petted again (the reindeer is a little shy). */
	public int petCooldown() {
		return this == REINDEER ? 200 : 0;
	}

	public Pose sitPose() {
		return sit;
	}

	public Pose liePose() {
		return lie;
	}

	public boolean hasNativeCollar() {
		return nativeCollar;
	}

	/** The chick has no neck, so no scarf. */
	public boolean hasScarf() {
		return this != CHICKEN && this != REINDEER && !nativeCollar;
	}

	/** Where under the head the scarf sits: 0 = at the snout, 1 = at the back of the head. */
	public float scarfDepth() {
		return switch (this) {
			case FOX -> 0.72F;
			case PANDA -> 0.75F;
			default -> 0.3F;
		};
	}

	/** Fox has a real sleeping texture with closed eyes. */
	public boolean needsOwnClosedEyes() {
		return this != FOX;
	}

	public float legLength() {
		return legLength;
	}

	public String ambientSound() {
		return ambientSound;
	}

	public String petSound() {
		return petSound;
	}

	public String translationKey() {
		return "baby-companion.mob." + id;
	}

	public static CompanionType byId(String id) {
		for (CompanionType type : values()) {
			if (type.id.equalsIgnoreCase(id)) {
				return type;
			}
		}
		return CAT;
	}
}
