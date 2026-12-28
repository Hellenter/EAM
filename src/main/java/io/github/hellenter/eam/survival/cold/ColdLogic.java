package io.github.hellenter.eam.survival.cold;

import net.minecraft.util.Mth;

/** How the cold of the ice caves builds up in a player and wears off again: pure rules, unit tested. */
public final class ColdLogic {
	private ColdLogic() {
	}

	/**
	 * Change of chill over one second.
	 *
	 * @param biomeCold  chill the biome adds per second, 0 outside the cold biomes
	 * @param iceStorm   an ice storm blows over the player
	 * @param warmPieces pieces of warm clothing worn, 0 to 4
	 * @param nearHeat   a heat source is close by
	 */
	public static float change(ColdSettings settings, float biomeCold, boolean iceStorm, int warmPieces, boolean nearHeat) {
		if (nearHeat) {
			return -settings.heatWarmUp();
		}
		if (biomeCold <= 0.0F) {
			return -settings.outsideWarmUp();
		}
		float cold = biomeCold + (iceStorm ? settings.iceStorm() : 0.0F) - warmPieces * settings.warmthPerPiece();
		return cold > 0.0F ? cold : -settings.warmUp();
	}

	/** Chill after one second, kept between 0 and the maximum. */
	public static float chillAfter(ColdSettings settings, float chill, float change) {
		return Mth.clamp(chill + change, 0.0F, settings.maxChill());
	}

	/**
	 * The vanilla frozen ticks that show {@code chill}: frost creeps over the screen, the player slows down, and at the
	 * maximum the player shakes, frozen through, as in powder snow.
	 */
	public static int frozenTicks(ColdSettings settings, float chill, int ticksToFreeze) {
		return Mth.ceil(Mth.clamp(chill / settings.maxChill(), 0.0F, 1.0F) * ticksToFreeze);
	}

	public static boolean frozenThrough(ColdSettings settings, float chill) {
		return chill >= settings.maxChill();
	}
}
