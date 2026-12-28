package io.github.hellenter.eam.world.farming;

import java.util.function.IntUnaryOperator;

/** Pure growth and harvest math, unit tested. */
public final class FarmingLogic {
	private FarmingLogic() {
	}

	/**
	 * Bound of the vanilla {@code random.nextInt(bound) == 0} growth roll, scaled so a crop grows {@code slowdown} times
	 * slower, or {@code boost} times faster than that once bone meal was used on it.
	 */
	public static int growthBound(int vanillaBound, double slowdown, double boost) {
		return Math.max(1, (int) Math.round(vanillaBound * slowdown / boost));
	}

	/**
	 * How many steps an animal ages on this tick when it ages {@code speed} steps in {@code slowdown} ticks: 0 or 1 while
	 * slower than vanilla, more when faster.
	 */
	public static int ageSteps(int tickCount, int slowdown, double speed) {
		double rate = speed / Math.max(1, slowdown);
		return (int) (Math.floor((tickCount + 1L) * rate) - Math.floor(tickCount * rate));
	}

	/** {@code age} moved {@code steps} towards 0, where a baby is grown up and a parent can breed again. */
	public static int stepAge(int age, int steps) {
		return age < 0 ? Math.min(0, age + steps) : Math.max(0, age - steps);
	}

	/** Extra produce for one stack broken with a Harvest tool: 0 to {@code maxBonus} items, evenly, like Fortune's bonus count. */
	public static int harvestExtra(int maxBonus, IntUnaryOperator random) {
		return maxBonus <= 0 ? 0 : random.applyAsInt(maxBonus + 1);
	}

	/**
	 * Whether a crop is short of light or water: less light than {@code minLight}, or farmland under it gone dry
	 * ({@code moisture} 0; soil that is not farmland passes a moisture above 0).
	 */
	public static boolean isStressed(int brightness, int moisture, int minLight) {
		return brightness < minLight || moisture <= 0;
	}

	/** Chance per check, made every {@code period} ticks, of something that happens on average every {@code interval} ticks. */
	public static double chancePerCheck(int period, int interval) {
		return Math.min(1.0, (double) period / Math.max(1, interval));
	}
}
