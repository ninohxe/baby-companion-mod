package dev.babycompanion.companion;

import dev.babycompanion.mixin.FoxAccessor;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.entity.animal.panda.Panda;

/**
 * Maps "sit" / "lie" to vanilla poses where the animal has one. Our own poses (loaf / sploot) are applied at render
 * time, see {@code dev.babycompanion.render.CompanionModelPoses}.
 */
public final class CompanionPoses {
	public enum Kind {
		STAND, SIT, LIE
	}

	private CompanionPoses() {
	}

	/** Which pose style is used for the given kind, or null when standing. */
	public static CompanionType.Pose style(CompanionType type, Kind kind) {
		return switch (kind) {
			case STAND -> null;
			case SIT -> type.sitPose();
			case LIE -> type.liePose();
		};
	}

	public static void apply(Mob mob, CompanionType type, Kind kind) {
		boolean sit = kind == Kind.SIT && type.sitPose() == CompanionType.Pose.REAL;
		boolean lie = kind == Kind.LIE && type.liePose() == CompanionType.Pose.REAL;

		if (mob instanceof Cat cat) {
			cat.setLying(lie);
			cat.setInSittingPose(sit);
		} else if (mob instanceof TamableAnimal tamable) {
			tamable.setInSittingPose(sit || lie);
		} else if (mob instanceof Fox fox) {
			fox.setSitting(sit);
			((FoxAccessor) fox).babycompanion$setSleeping(lie);
		} else if (mob instanceof Panda panda) {
			panda.sit(sit);
			panda.setOnBack(lie);
		}
	}
}
