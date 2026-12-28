package io.github.hellenter.eam.client.world.weather;

import io.github.hellenter.eam.content.EamParticles;
import io.github.hellenter.eam.content.EamSounds;
import io.github.hellenter.eam.dimension.UnderworldDimension;
import io.github.hellenter.eam.world.weather.UnderworldWeatherModule;
import io.github.hellenter.eam.world.weather.UnderworldWeatherPayload;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;

import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * Draws the underworld weather where the camera is: an ice storm closes the view to a pale blue whiteout, drives snow
 * and torn sheets of it sideways on a slowly turning wind and howls; the murk thickens the air into a haze the colour of
 * its biome, with stone grit, glowing spores or damp drops hanging in it, and drones low. Both fade in and out over a few
 * seconds, at a biome edge too. Players in the cold caves breathe out puffs of steam.
 */
public final class UnderworldWeatherFx {
	private static final Vector3fc STORM_COLOR = new Vector3f(0.52F, 0.58F, 0.66F);
	private static final Vector3fc WASTES_MURK = new Vector3f(0.24F, 0.22F, 0.19F);
	private static final Vector3fc MUSHROOM_MURK = new Vector3f(0.25F, 0.19F, 0.28F);
	private static final Vector3fc LAKE_MURK = new Vector3f(0.17F, 0.22F, 0.25F);
	private static final Vector3fc PLAIN_MURK = new Vector3f(0.21F, 0.21F, 0.21F);
	private static final float STORM_FOG_START = -4.0F;
	private static final float STORM_FOG_END = 14.0F;
	private static final float MURK_FOG_START = 0.0F;
	private static final float MURK_FOG_END = 22.0F;
	/** Intensity change per tick: about five seconds from clear air to full weather. */
	private static final float FADE = 0.01F;

	private static boolean iceStorm;
	private static boolean murk;
	private static float storm;
	private static float haze;
	private static final Vector3f murkColor = new Vector3f(PLAIN_MURK);
	private static Mote mote = Mote.DUST;
	private static WeatherLoopSound stormSound;
	private static WeatherLoopSound murkSound;

	private enum Mote {
		DUST, SPORE, MIST
	}

	private UnderworldWeatherFx() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(UnderworldWeatherPayload.TYPE, (payload, context) -> {
			iceStorm = payload.iceStorm();
			murk = payload.murk();
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			iceStorm = false;
			murk = false;
			storm = 0.0F;
			haze = 0.0F;
		});
		ClientTickEvents.END_CLIENT_TICK.register(UnderworldWeatherFx::tick);
	}

	/** The murk colour of the biome the camera is in, blended over the last seconds. */
	public static Vector3fc murkColor() {
		return murkColor;
	}

	private static void tick(Minecraft minecraft) {
		ClientLevel level = minecraft.level;
		if (level == null || minecraft.isPaused()) {
			return;
		}
		Camera camera = minecraft.gameRenderer.mainCamera();
		Vec3 eye = camera.position();
		boolean underworld = UnderworldDimension.is(level);
		Holder<Biome> biome = level.getBiome(BlockPos.containing(eye));
		float stormTarget = underworld && iceStorm && biome.is(UnderworldWeatherModule.ICE_STORM_BIOMES) ? 1.0F : 0.0F;
		float murkTarget = underworld && murk && biome.is(UnderworldWeatherModule.MURK_BIOMES) ? 1.0F : 0.0F;
		storm += Mth.clamp(stormTarget - storm, -FADE, FADE);
		haze += Mth.clamp(murkTarget - haze, -FADE, FADE);
		if (murkTarget > 0.0F) {
			ResourceKey<Biome> key = biome.unwrapKey().orElse(null);
			Vector3fc target = UnderworldDimension.STONE_WASTES.equals(key) ? WASTES_MURK
					: UnderworldDimension.MUSHROOM_FOREST.equals(key) ? MUSHROOM_MURK
					: UnderworldDimension.LAKE_CAVES.equals(key) ? LAKE_MURK : PLAIN_MURK;
			murkColor.lerp(target, 0.02F);
			mote = target == MUSHROOM_MURK ? Mote.SPORE : target == LAKE_MURK ? Mote.MIST : Mote.DUST;
		}

		float amount = switch (minecraft.options.particles().get()) {
			case ALL -> 1.0F;
			case DECREASED -> 0.5F;
			case MINIMAL -> 0.2F;
		};
		RandomSource random = level.getRandom();
		if (storm > 0.0F) {
			spawnStorm(level, eye, random, storm * amount);
		}
		if (haze > 0.0F) {
			spawnMurk(level, eye, random, haze * amount);
		}
		if (underworld) {
			breathe(level, eye, random);
		}
		stormSound = loop(minecraft, stormSound, EamSounds.UNDERWORLD_ICE_STORM_LOOP, storm, () -> storm);
		murkSound = loop(minecraft, murkSound, EamSounds.UNDERWORLD_MURK_LOOP, haze, () -> haze);
	}

	// --- Wind ---

	/** The wind's heading, in radians: it turns slowly round over about ten minutes and wavers. */
	private static float windAngle(long time) {
		return (float) (time / 12000.0 * Mth.TWO_PI + 0.7 * Math.sin(time / 900.0));
	}

	/** How hard the wind blows now: gusts on top of a steady blow, 0.55 to 1. */
	private static float gust(long time) {
		return 0.775F + 0.225F * Mth.sin(time / 37.0F) * Mth.sin(time / 71.0F + 1.3F);
	}

	private static void spawnStorm(ClientLevel level, Vec3 eye, RandomSource random, float intensity) {
		long time = level.getGameTime();
		float angle = windAngle(time);
		float windX = Mth.cos(angle);
		float windZ = Mth.sin(angle);
		float gust = gust(time);
		int flakes = Math.round(36 * intensity);
		for (int i = 0; i < flakes; i++) {
			// Upwind of the camera, so the snow blows past it.
			double x = eye.x + (random.nextDouble() * 2.0 - 1.0) * 14.0 - windX * 6.0;
			double y = eye.y + random.nextDouble() * 10.0 - 4.0;
			double z = eye.z + (random.nextDouble() * 2.0 - 1.0) * 14.0 - windZ * 6.0;
			if (!open(level, x, y, z)) {
				continue;
			}
			float speed = (0.4F + random.nextFloat() * 0.35F) * gust;
			level.addParticle(EamParticles.ICE_STORM_FLAKE, x, y, z, windX * speed + random.nextGaussian() * 0.04,
					-0.03 - random.nextFloat() * 0.05, windZ * speed + random.nextGaussian() * 0.04);
		}
		if (random.nextFloat() < 0.8F * intensity) {
			double x = eye.x + (random.nextDouble() * 2.0 - 1.0) * 10.0 - windX * 8.0;
			double y = eye.y + random.nextDouble() * 5.0 - 2.0;
			double z = eye.z + (random.nextDouble() * 2.0 - 1.0) * 10.0 - windZ * 8.0;
			if (open(level, x, y, z)) {
				float speed = 0.8F * gust;
				level.addParticle(EamParticles.ICE_STORM_GUST, x, y, z, windX * speed, -0.01, windZ * speed);
			}
		}
	}

	private static void spawnMurk(ClientLevel level, Vec3 eye, RandomSource random, float intensity) {
		long time = level.getGameTime();
		float angle = windAngle(time + 5000);
		float driftX = Mth.cos(angle) * 0.008F;
		float driftZ = Mth.sin(angle) * 0.008F;
		if (random.nextFloat() < 1.6F * intensity) {
			double x = eye.x + (random.nextDouble() * 2.0 - 1.0) * 12.0;
			double y = eye.y + random.nextDouble() * 6.0 - 2.5;
			double z = eye.z + (random.nextDouble() * 2.0 - 1.0) * 12.0;
			if (open(level, x, y, z)) {
				level.addParticle(EamParticles.MURK_HAZE, x, y, z, driftX, 0.0, driftZ);
			}
		}
		SimpleParticleType type = switch (mote) {
			case DUST -> EamParticles.MURK_DUST;
			case SPORE -> EamParticles.MURK_SPORE;
			case MIST -> EamParticles.MURK_MIST;
		};
		int motes = Math.round(8 * intensity);
		for (int i = 0; i < motes; i++) {
			double x = eye.x + (random.nextDouble() * 2.0 - 1.0) * 10.0;
			double y = eye.y + random.nextDouble() * 6.0 - 3.0;
			double z = eye.z + (random.nextDouble() * 2.0 - 1.0) * 10.0;
			if (open(level, x, y, z)) {
				level.addParticle(type, x, y, z, driftX + random.nextGaussian() * 0.004, random.nextGaussian() * 0.002,
						driftZ + random.nextGaussian() * 0.004);
			}
		}
	}

	private static boolean open(ClientLevel level, double x, double y, double z) {
		return level.getBlockState(BlockPos.containing(x, y, z)).isAir();
	}

	// --- Breath ---

	private static void breathe(ClientLevel level, Vec3 camera, RandomSource random) {
		for (Player player : level.players()) {
			if (player.isSpectator() || player.isUnderWater() || player.distanceToSqr(camera) > 24 * 24
					|| (player.tickCount + player.getId() * 17) % 60 != 0
					|| !level.getBiome(BlockPos.containing(player.getEyePosition())).is(UnderworldWeatherModule.ICE_STORM_BIOMES)) {
				continue;
			}
			Vec3 look = player.getLookAngle();
			Vec3 mouth = player.getEyePosition().add(look.scale(0.45)).add(0.0, -0.12, 0.0);
			for (int i = 0; i < 3; i++) {
				level.addParticle(EamParticles.COLD_BREATH, mouth.x, mouth.y, mouth.z, look.x * 0.04 + random.nextGaussian() * 0.006,
						0.008 + random.nextFloat() * 0.006, look.z * 0.04 + random.nextGaussian() * 0.006);
			}
		}
	}

	// --- Sound ---

	private static WeatherLoopSound loop(Minecraft minecraft, WeatherLoopSound sound, SoundEvent event, float intensity,
			WeatherLoopSound.Volume volume) {
		if (intensity <= 0.0F) {
			return sound;
		}
		if (sound == null || sound.isStopped() || !minecraft.getSoundManager().isActive(sound)) {
			sound = new WeatherLoopSound(event, volume);
			minecraft.getSoundManager().play(sound);
		}
		return sound;
	}

	// --- Fog ---

	/** Closes in and tints the fog in the open air while the weather is on; water, lava and powder snow keep theirs. */
	public static FogData applyFog(FogData fog, Camera camera) {
		if ((storm <= 0.0F && haze <= 0.0F) || camera.getFluidInCamera() != FogType.NONE) {
			return fog;
		}
		if (haze > 0.0F) {
			closeIn(fog, haze, MURK_FOG_START, MURK_FOG_END);
			tint(fog, murkColor, haze * 0.85F);
		}
		if (storm > 0.0F) {
			closeIn(fog, storm, STORM_FOG_START, STORM_FOG_END);
			tint(fog, STORM_COLOR, storm * 0.9F);
		}
		return fog;
	}

	private static void closeIn(FogData fog, float intensity, float start, float end) {
		float eased = intensity * intensity * (3.0F - 2.0F * intensity);
		fog.environmentalStart = Mth.lerp(eased, fog.environmentalStart, Math.min(fog.environmentalStart, start));
		fog.environmentalEnd = Mth.lerp(eased, fog.environmentalEnd, Math.min(fog.environmentalEnd, end));
		fog.skyEnd = Math.min(fog.skyEnd, Math.max(fog.environmentalEnd, Mth.lerp(eased, fog.skyEnd, end)));
		fog.cloudEnd = Math.min(fog.cloudEnd, Math.max(fog.environmentalEnd, Mth.lerp(eased, fog.cloudEnd, end)));
	}

	private static void tint(FogData fog, Vector3fc color, float amount) {
		fog.color.x += (color.x() - fog.color.x) * amount;
		fog.color.y += (color.y() - fog.color.y) * amount;
		fog.color.z += (color.z() - fog.color.z) * amount;
	}
}
