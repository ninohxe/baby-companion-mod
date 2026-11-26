package dev.babycompanion.companion;

/**
 * The animals that can be chosen as a companion. Only entity ids and sound ids are stored here, the actual
 * {@code EntityType}/{@code SoundEvent} objects are looked up from the registries at runtime.
 */
public enum CompanionType {
	CAT("cat", Pose.REAL, Pose.REAL, true, "entity.cat.ambient", "entity.cat.purr"),
	WOLF("wolf", Pose.REAL, Pose.SIT_INSTEAD, true, "entity.wolf.ambient", "entity.wolf.pant"),
	FOX("fox", Pose.REAL, Pose.REAL, false, "entity.fox.ambient", "entity.fox.sniff"),
	CHICKEN("chicken", Pose.NONE, Pose.NONE, false, "entity.chicken.ambient", "entity.chicken.ambient"),
	PIG("pig", Pose.NONE, Pose.NONE, false, "entity.pig.ambient", "entity.pig.ambient"),
	SHEEP("sheep", Pose.NONE, Pose.NONE, false, "entity.sheep.ambient", "entity.sheep.ambient"),
	RABBIT("rabbit", Pose.NONE, Pose.NONE, false, "entity.rabbit.ambient", "entity.rabbit.ambient"),
	PANDA("panda", Pose.REAL, Pose.REAL, false, "entity.panda.ambient", "entity.panda.eat");

	public enum Pose {
		/** The vanilla model has a real pose for this. */
		REAL,
		/** No lying pose, sits instead. */
		SIT_INSTEAD,
		/** No pose at all, just rests standing. */
		NONE
	}

	private final String id;
	private final Pose sit;
	private final Pose lie;
	private final boolean nativeCollar;
	private final String ambientSound;
	private final String petSound;

	CompanionType(String id, Pose sit, Pose lie, boolean nativeCollar, String ambientSound, String petSound) {
		this.id = id;
		this.sit = sit;
		this.lie = lie;
		this.nativeCollar = nativeCollar;
		this.ambientSound = ambientSound;
		this.petSound = petSound;
	}

	public String id() {
		return id;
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

	public String ambientSound() {
		return ambientSound;
	}

	public String petSound() {
		return petSound;
	}

	public String translationKey() {
		return "baby-companion.mob." + id;
	}

	public CompanionType next() {
		CompanionType[] values = values();
		return values[(ordinal() + 1) % values.length];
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
