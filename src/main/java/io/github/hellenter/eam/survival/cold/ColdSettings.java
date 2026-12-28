package io.github.hellenter.eam.survival.cold;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Map;

/**
 * Cold numbers, read from {@code data/eam/survival/cold.json} so datapacks can override them. Chill is counted in points;
 * rates are points per second. A missing or invalid field falls back to its default.
 *
 * @param biomeCold       chill a biome adds per second to a player with no protection, by biome id
 * @param iceStorm        extra chill per second while an ice storm blows over the player
 * @param warmthPerPiece  chill per second each piece of warm clothing (item tag {@code eam:warm_clothing}) keeps off
 * @param maxChill        chill at which the player is frozen through and starts taking damage
 * @param warmUp          chill lost per second in the cold when the clothes keep it all off
 * @param outsideWarmUp   chill lost per second outside the cold biomes
 * @param heatWarmUp      chill lost per second next to a heat source (block tag {@code eam:warming_heat_sources})
 * @param heatRadius      how far a heat source warms, in blocks, sideways; half as far up and down
 * @param damage          damage dealt every {@code damageInterval} ticks to a player frozen through
 * @param damageInterval  ticks between two hits of the frost
 */
public record ColdSettings(Map<String, Float> biomeCold, float iceStorm, float warmthPerPiece, float maxChill, float warmUp,
		float outsideWarmUp, float heatWarmUp, int heatRadius, float damage, int damageInterval) {
	public static final ColdSettings DEFAULT = new ColdSettings(
			Map.of("eam:ice_caves", 3.0F, "eam:frozen_caves", 2.0F),
			3.0F, 0.75F, 360.0F, 3.0F, 6.0F, 15.0F, 4, 1.0F, 40);

	private static final Codec<Float> RATE = Codec.floatRange(0.0F, 1000.0F);

	public static final Codec<ColdSettings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.unboundedMap(Codec.STRING, RATE).fieldOf("biome_cold").orElse(DEFAULT.biomeCold).forGetter(ColdSettings::biomeCold),
			RATE.fieldOf("ice_storm").orElse(DEFAULT.iceStorm).forGetter(ColdSettings::iceStorm),
			RATE.fieldOf("warmth_per_piece").orElse(DEFAULT.warmthPerPiece).forGetter(ColdSettings::warmthPerPiece),
			Codec.floatRange(1.0F, 100_000.0F).fieldOf("max_chill").orElse(DEFAULT.maxChill).forGetter(ColdSettings::maxChill),
			RATE.fieldOf("warm_up").orElse(DEFAULT.warmUp).forGetter(ColdSettings::warmUp),
			RATE.fieldOf("outside_warm_up").orElse(DEFAULT.outsideWarmUp).forGetter(ColdSettings::outsideWarmUp),
			RATE.fieldOf("heat_warm_up").orElse(DEFAULT.heatWarmUp).forGetter(ColdSettings::heatWarmUp),
			Codec.intRange(0, 16).fieldOf("heat_radius").orElse(DEFAULT.heatRadius).forGetter(ColdSettings::heatRadius),
			Codec.floatRange(0.0F, 100.0F).fieldOf("damage").orElse(DEFAULT.damage).forGetter(ColdSettings::damage),
			Codec.intRange(1, 1200).fieldOf("damage_interval").orElse(DEFAULT.damageInterval).forGetter(ColdSettings::damageInterval)
	).apply(instance, ColdSettings::new));
}
