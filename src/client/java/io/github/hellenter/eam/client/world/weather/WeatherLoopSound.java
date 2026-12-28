package io.github.hellenter.eam.client.world.weather;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** A weather loop heard everywhere around the player, as loud as the weather is strong; it stops once the weather is gone. */
final class WeatherLoopSound extends AbstractTickableSoundInstance {
	@FunctionalInterface
	interface Volume {
		float get();
	}

	private final Volume intensity;

	WeatherLoopSound(SoundEvent event, Volume intensity) {
		super(event, SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
		this.intensity = intensity;
		this.looping = true;
		this.delay = 0;
		this.relative = true;
		this.volume = Math.max(0.01F, intensity.get());
	}

	@Override
	public void tick() {
		float value = intensity.get();
		if (value <= 0.0F) {
			stop();
		}
		volume = Math.max(0.01F, value);
	}
}
