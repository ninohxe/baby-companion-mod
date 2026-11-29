package dev.babycompanion.mixin;

import dev.babycompanion.companion.AwkwardBlocks;
import dev.babycompanion.companion.CompanionManager;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Only for the companion: paths go around {@link AwkwardBlocks} (neither through nor on top of them). */
@Mixin(WalkNodeEvaluator.class)
public abstract class WalkNodeEvaluatorMixin {
	@Inject(method = "getPathTypeOfMob", at = @At("RETURN"), cancellable = true)
	private void babycompanion$avoidPartialBlocks(PathfindingContext context, int x, int y, int z, Mob mob, CallbackInfoReturnable<PathType> cir) {
		if (!CompanionManager.isCompanion(mob)) {
			return;
		}
		PathType type = cir.getReturnValue();
		if (type == PathType.BLOCKED || mob.getPathfindingMalus(type) < 0.0F) {
			return;
		}
		BlockPos pos = new BlockPos(x, y, z);
		if (AwkwardBlocks.isAwkward(context.level(), pos) || AwkwardBlocks.isAwkward(context.level(), pos.below())) {
			cir.setReturnValue(PathType.BLOCKED);
		}
	}
}
