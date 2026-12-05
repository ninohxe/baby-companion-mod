package dev.babycompanion.companion;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;

public final class CompanionSounds {
	private CompanionSounds() {
	}

	/** With an own pitch (e.g. the reindeer's bell). */
	public static void play(Mob mob, String soundId, float volume, float pitch) {
		SoundEvent sound = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.withDefaultNamespace(soundId));
		if (sound != null) {
			mob.level().playLocalSound(mob.getX(), mob.getY(), mob.getZ(), sound, SoundSource.NEUTRAL, volume, pitch, false);
		}
	}

	public static void play(Mob mob, String soundId, float volume) {
		SoundEvent sound = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.withDefaultNamespace(soundId));
		if (sound == null) {
			return;
		}
		float pitch = 1.45F + (mob.getRandom().nextFloat() - 0.5F) * 0.2F; // baby voice
		mob.level().playLocalSound(mob.getX(), mob.getY(), mob.getZ(), sound, SoundSource.NEUTRAL, volume, pitch, false);
	}

	public static ParticleOptions heartParticle() {
		return ParticleTypes.HEART;
	}
}
