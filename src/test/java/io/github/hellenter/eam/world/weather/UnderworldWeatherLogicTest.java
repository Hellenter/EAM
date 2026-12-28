package io.github.hellenter.eam.world.weather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.hellenter.eam.world.weather.UnderworldWeatherLogic.Phase;
import io.github.hellenter.eam.world.weather.UnderworldWeatherSettings.Spell;

import org.junit.jupiter.api.Test;

import java.util.function.IntUnaryOperator;

class UnderworldWeatherLogicTest {
	private static final Spell SPELL = new Spell(120, 300, 600, 1500);
	private static final IntUnaryOperator LOWEST = bound -> 0;
	private static final IntUnaryOperator HIGHEST = bound -> bound - 1;

	@Test
	void freshWorldStartsClear() {
		assertEquals(new Phase(false, 600), UnderworldWeatherLogic.step(Phase.UNROLLED, SPELL, LOWEST));
		assertEquals(new Phase(false, 1500), UnderworldWeatherLogic.step(Phase.UNROLLED, SPELL, HIGHEST));
	}

	@Test
	void countsDown() {
		assertEquals(new Phase(true, 9), UnderworldWeatherLogic.step(new Phase(true, 10), SPELL, LOWEST));
	}

	@Test
	void flipsWhenTimeRunsOut() {
		assertEquals(new Phase(true, 120), UnderworldWeatherLogic.step(new Phase(false, 0), SPELL, LOWEST));
		assertEquals(new Phase(true, 300), UnderworldWeatherLogic.step(new Phase(false, 0), SPELL, HIGHEST));
		assertEquals(new Phase(false, 600), UnderworldWeatherLogic.step(new Phase(true, 0), SPELL, LOWEST));
	}
}
