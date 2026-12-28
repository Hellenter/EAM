package io.github.hellenter.eam.survival.cold;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ColdLogicTest {
	private static final ColdSettings SETTINGS = ColdSettings.DEFAULT;
	private static final float ICE_CAVES = 3.0F;

	@Test
	void bareSkinFreezesInTwoMinutesInTheIceCaves() {
		float change = ColdLogic.change(SETTINGS, ICE_CAVES, false, 0, false);
		assertEquals(3.0F, change);
		assertEquals(120.0F, SETTINGS.maxChill() / change);
	}

	@Test
	void fullLeatherKeepsTheCavesOffButNotTheStorm() {
		assertEquals(-SETTINGS.warmUp(), ColdLogic.change(SETTINGS, ICE_CAVES, false, 4, false));
		assertEquals(3.0F, ColdLogic.change(SETTINGS, ICE_CAVES, true, 4, false));
		assertEquals(6.0F, ColdLogic.change(SETTINGS, ICE_CAVES, true, 0, false));
	}

	@Test
	void eachPieceTakesAQuarterOff() {
		assertEquals(2.25F, ColdLogic.change(SETTINGS, ICE_CAVES, false, 1, false));
		assertEquals(0.75F, ColdLogic.change(SETTINGS, ICE_CAVES, false, 3, false));
	}

	@Test
	void fireWarmsEvenInAStorm() {
		assertEquals(-SETTINGS.heatWarmUp(), ColdLogic.change(SETTINGS, ICE_CAVES, true, 0, true));
	}

	@Test
	void outsideTheColdChillWearsOff() {
		assertEquals(-SETTINGS.outsideWarmUp(), ColdLogic.change(SETTINGS, 0.0F, false, 0, false));
	}

	@Test
	void chillStaysInRange() {
		assertEquals(0.0F, ColdLogic.chillAfter(SETTINGS, 2.0F, -6.0F));
		assertEquals(SETTINGS.maxChill(), ColdLogic.chillAfter(SETTINGS, SETTINGS.maxChill() - 1.0F, 6.0F));
	}

	@Test
	void frozenTicksFollowChill() {
		assertEquals(0, ColdLogic.frozenTicks(SETTINGS, 0.0F, 140));
		assertEquals(70, ColdLogic.frozenTicks(SETTINGS, 180.0F, 140));
		assertEquals(140, ColdLogic.frozenTicks(SETTINGS, 360.0F, 140));
		assertTrue(ColdLogic.frozenThrough(SETTINGS, 360.0F));
		assertFalse(ColdLogic.frozenThrough(SETTINGS, 359.0F));
	}
}
