package io.github.hellenter.eam.world.weather;

import io.github.hellenter.eam.world.weather.UnderworldWeatherSettings.Spell;

import java.util.function.IntUnaryOperator;

/** The underworld weather calendar: pure rules, unit tested. */
public final class UnderworldWeatherLogic {
	private UnderworldWeatherLogic() {
	}

	/**
	 * One kind of weather: whether it is on and how many seconds are left before it flips. {@code secondsLeft} below zero
	 * means the clock has not been rolled yet, as in a fresh world: the air starts clear.
	 */
	public record Phase(boolean active, int secondsLeft) {
		public static final Phase UNROLLED = new Phase(false, -1);
	}

	/** The phase one second later. {@code random} returns a number from 0 to its argument, exclusive. */
	public static Phase step(Phase phase, Spell spell, IntUnaryOperator random) {
		if (phase.secondsLeft() < 0) {
			return new Phase(false, roll(spell.minClear(), spell.maxClear(), random));
		}
		if (phase.secondsLeft() > 0) {
			return new Phase(phase.active(), phase.secondsLeft() - 1);
		}
		return start(!phase.active(), spell, random);
	}

	/** The phase right after the weather is turned on or off: a fresh duration or clear stretch. */
	public static Phase start(boolean active, Spell spell, IntUnaryOperator random) {
		return active ? new Phase(true, roll(spell.minDuration(), spell.maxDuration(), random))
				: new Phase(false, roll(spell.minClear(), spell.maxClear(), random));
	}

	static int roll(int min, int max, IntUnaryOperator random) {
		return max <= min ? min : min + random.applyAsInt(max - min + 1);
	}
}
