package io.github.hellenter.eam.client.world.weather;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/**
 * Underworld weather and cold breath. The spawner gives each particle its starting motion; the particle keeps most of
 * it (wind-driven snow) or lets it die down (haze, motes, breath), and fades in and out instead of popping.
 */
public class WeatherParticle extends SingleQuadParticle {
	/**
	 * How each kind looks and moves. Gravity is in vanilla particle units; a negative one rises.
	 *
	 * @param animated frames play out over the particle's life; otherwise one is picked at random
	 * @param tinted   takes the murk colour of the biome the camera is in
	 * @param grow     how much bigger it gets by the end of its life, 0 for none
	 * @param glow     block light it carries itself, 0..15, so it shows in dark caves
	 */
	public enum Style {
		/** Snow driven sideways by an ice storm. */
		FLAKE(26, 44, 0.035F, 0.075F, 0.006F, 0.995F, 0.08F, false, false, true, 0.0F, 7, 0.95F),
		/** A torn sheet of blown snow racing past. */
		GUST(16, 26, 0.6F, 1.1F, 0.0F, 1.0F, 0.0F, false, false, false, 0.4F, 5, 0.3F),
		/** A slow cloud of the murk. */
		HAZE(140, 220, 1.4F, 2.6F, 0.0F, 0.99F, 0.01F, false, true, false, 0.35F, 3, 0.2F),
		/** Grit, spores or damp drops hanging in the murk. */
		MOTE(90, 150, 0.025F, 0.05F, 0.0005F, 0.98F, 0.02F, false, false, false, 0.0F, 6, 0.85F),
		/** A glowing spore: a mote that gives off more light. */
		SPORE(90, 150, 0.03F, 0.055F, -0.0008F, 0.98F, 0.02F, false, false, false, 0.0F, 10, 0.9F),
		/** A puff of breath in the cold, opening up and rising. */
		BREATH(18, 26, 0.07F, 0.1F, -0.002F, 0.9F, 0.0F, true, false, false, 1.6F, 8, 0.55F);

		final int minLife;
		final int maxLife;
		final float minSize;
		final float maxSize;
		final float gravity;
		final float friction;
		final float spin;
		final boolean animated;
		final boolean tinted;
		final boolean physics;
		final float grow;
		final int glow;
		final float alpha;

		Style(int minLife, int maxLife, float minSize, float maxSize, float gravity, float friction, float spin, boolean animated,
				boolean tinted, boolean physics, float grow, int glow, float alpha) {
			this.minLife = minLife;
			this.maxLife = maxLife;
			this.minSize = minSize;
			this.maxSize = maxSize;
			this.gravity = gravity;
			this.friction = friction;
			this.spin = spin;
			this.animated = animated;
			this.tinted = tinted;
			this.physics = physics;
			this.grow = grow;
			this.glow = glow;
			this.alpha = alpha;
		}
	}

	private final Style style;
	private final SpriteSet sprites;
	private final float baseSize;
	private final float spinSpeed;

	private WeatherParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites, Style style) {
		super(level, x, y, z, sprites.first());
		this.style = style;
		this.sprites = sprites;
		this.lifetime = style.minLife + random.nextInt(style.maxLife - style.minLife + 1);
		this.gravity = style.gravity;
		this.friction = style.friction;
		this.hasPhysics = style.physics;
		this.xd = xd;
		this.yd = yd;
		this.zd = zd;
		this.baseSize = Mth.lerp(random.nextFloat(), style.minSize, style.maxSize);
		this.quadSize = baseSize;
		this.spinSpeed = (random.nextFloat() * 2.0F - 1.0F) * style.spin;
		this.roll = random.nextFloat() * Mth.TWO_PI;
		this.oRoll = roll;
		if (style.tinted) {
			Vector3fc color = UnderworldWeatherFx.murkColor();
			float shade = 0.9F + random.nextFloat() * 0.2F;
			setColor(Math.min(1.0F, color.x() * 2.2F * shade), Math.min(1.0F, color.y() * 2.2F * shade), Math.min(1.0F, color.z() * 2.2F * shade));
		}
		if (style.animated) {
			setSpriteFromAge(sprites);
		} else {
			setSprite(sprites.get(random));
		}
	}

	@Override
	public void tick() {
		oRoll = roll;
		roll += spinSpeed;
		super.tick();
		if (removed) {
			return;
		}
		if (style.animated) {
			setSpriteFromAge(sprites);
		}
		if (style.grow > 0.0F) {
			quadSize = baseSize * (1.0F + style.grow * age / (float) lifetime);
		}
		if (onGround && style.physics) {
			// Snow that hits the ground or a wall is gone in a moment.
			lifetime = Math.min(lifetime, age + 4);
		}
	}

	@Override
	public void extract(QuadParticleRenderState state, Camera camera, float partialTick) {
		float time = age + partialTick;
		float in = Mth.clamp(time / (lifetime * 0.2F), 0.0F, 1.0F);
		float out = Mth.clamp((lifetime - time) / (lifetime * 0.4F), 0.0F, 1.0F);
		alpha = style.alpha * Math.min(in, out);
		super.extract(state, camera, partialTick);
	}

	@Override
	public int getLightCoords(float partialTick) {
		return LightCoordsUtil.lightCoordsWithEmission(super.getLightCoords(partialTick), style.glow);
	}

	@Override
	protected SingleQuadParticle.Layer getLayer() {
		return SingleQuadParticle.Layer.TRANSLUCENT;
	}

	public static class Provider implements ParticleProvider<SimpleParticleType> {
		private final SpriteSet sprites;
		private final Style style;

		public Provider(SpriteSet sprites, Style style) {
			this.sprites = sprites;
			this.style = style;
		}

		@Override
		public @Nullable Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux,
				double zAux, RandomSource random) {
			return new WeatherParticle(level, x, y, z, xAux, yAux, zAux, sprites, style);
		}
	}
}
