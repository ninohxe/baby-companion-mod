package dev.babycompanion.mixin;

import net.minecraft.world.entity.animal.fox.Fox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Fox.class)
public interface FoxAccessor {
	@Invoker("setSleeping")
	void babycompanion$setSleeping(boolean sleeping);
}
