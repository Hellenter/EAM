package io.github.hellenter.eam.world.farming;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Balance numbers for crop and animal growth, read from {@code data/eam/farming/growth.json} so datapacks can override
 * them. A missing or invalid field falls back to its default.
 *
 * @param cropSlowdown  how many times slower crops on farmland grow than in vanilla. At 5 a crop on hydrated farmland
 *                      takes about 2 hours instead of 24 minutes.
 * @param boneMealBoost growth speed multiplier a crop gets from bone meal until it is broken.
 * @param animalSlowdown how many times slower animals age: babies grow up and parents wait to breed again.
 * @param witherMinLight a crop in less light than this (sky light counts at full even at night) is short of light.
 *                       Vanilla crops stop growing below 9.
 * @param witherChance   chance per random tick (about once a minute) that a crop short of light or on dry farmland
 *                       withers. At 0.04 that takes about 25 minutes, a bit over a day.
 * @param deathChance    chance per random tick that a withered crop still short of light or water dies. At 0.02 about
 *                       50 minutes, between two and three days, to save it with bone meal or manure.
 * @param manureInterval average ticks between two manure drops of one grown-up animal: 12000 is half a day.
 */
public record FarmingSettings(double cropSlowdown, double boneMealBoost, int animalSlowdown, int witherMinLight, double witherChance,
		double deathChance, int manureInterval) {
	public static final FarmingSettings DEFAULT = new FarmingSettings(5.0, 1.5, 4, 9, 0.04, 0.02, 12000);

	public static final Codec<FarmingSettings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.doubleRange(0.01, 100.0).fieldOf("crop_slowdown").orElse(DEFAULT.cropSlowdown).forGetter(FarmingSettings::cropSlowdown),
			Codec.doubleRange(1.0, 100.0).fieldOf("bone_meal_boost").orElse(DEFAULT.boneMealBoost).forGetter(FarmingSettings::boneMealBoost),
			Codec.intRange(1, 100).fieldOf("animal_slowdown").orElse(DEFAULT.animalSlowdown).forGetter(FarmingSettings::animalSlowdown),
			Codec.intRange(0, 15).fieldOf("wither_min_light").orElse(DEFAULT.witherMinLight).forGetter(FarmingSettings::witherMinLight),
			Codec.doubleRange(0.0, 1.0).fieldOf("wither_chance").orElse(DEFAULT.witherChance).forGetter(FarmingSettings::witherChance),
			Codec.doubleRange(0.0, 1.0).fieldOf("withered_death_chance").orElse(DEFAULT.deathChance).forGetter(FarmingSettings::deathChance),
			Codec.intRange(20, 10_000_000).fieldOf("manure_interval").orElse(DEFAULT.manureInterval).forGetter(FarmingSettings::manureInterval)
	).apply(instance, FarmingSettings::new));
}
