package dev.babycompanion.companion;

import dev.babycompanion.mixin.FoxAccessor;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.entity.animal.panda.Panda;

/**
 * Maps "sit" / "lie" to whatever the vanilla model of the chosen animal can show.
 */
public final class CompanionPoses {
	public enum Kind {
		STAND, SIT, LIE
	}

	private CompanionPoses() {
	}

	public static void apply(Mob mob, CompanionType type, Kind kind) {
		boolean sit = kind == Kind.SIT;
		boolean lie = kind == Kind.LIE;
		if (lie && type.liePose() == CompanionType.Pose.SIT_INSTEAD) {
			sit = true;
			lie = false;
		}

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
