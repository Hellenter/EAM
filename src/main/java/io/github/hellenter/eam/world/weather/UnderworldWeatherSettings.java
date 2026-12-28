package io.github.hellenter.eam.world.weather;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Underworld weather numbers, read from {@code data/eam/events/underworld_weather.json} so datapacks can override them.
 * Every time is in seconds. A missing or invalid field falls back to its default.
 *
 * @param iceStorm the ice storm of the ice and frozen caves
 * @param murk     the murk of the stone wastes, mushroom forest and lake caves
 */
public record UnderworldWeatherSettings(Spell iceStorm, Spell murk) {
	/**
	 * How long one kind of weather lasts and how long the air stays clear between two of them.
	 *
	 * @param minDuration shortest spell
	 * @param maxDuration longest spell
	 * @param minClear    shortest clear stretch before the next spell
	 * @param maxClear    longest clear stretch
	 */
	public record Spell(int minDuration, int maxDuration, int minClear, int maxClear) {
		static final MapCodec<Spell> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
				Codec.intRange(1, 1_000_000).fieldOf("min_duration").forGetter(Spell::minDuration),
				Codec.intRange(1, 1_000_000).fieldOf("max_duration").forGetter(Spell::maxDuration),
				Codec.intRange(1, 1_000_000).fieldOf("min_clear").forGetter(Spell::minClear),
				Codec.intRange(1, 1_000_000).fieldOf("max_clear").forGetter(Spell::maxClear)
		).apply(instance, Spell::new));
		static final Codec<Spell> CODEC = MAP_CODEC.codec();
	}

	public static final UnderworldWeatherSettings DEFAULT = new UnderworldWeatherSettings(
			new Spell(120, 300, 600, 1500),
			new Spell(180, 420, 600, 1500));

	public static final Codec<UnderworldWeatherSettings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Spell.CODEC.fieldOf("ice_storm").orElse(DEFAULT.iceStorm).forGetter(UnderworldWeatherSettings::iceStorm),
			Spell.CODEC.fieldOf("murk").orElse(DEFAULT.murk).forGetter(UnderworldWeatherSettings::murk)
	).apply(instance, UnderworldWeatherSettings::new));
}
