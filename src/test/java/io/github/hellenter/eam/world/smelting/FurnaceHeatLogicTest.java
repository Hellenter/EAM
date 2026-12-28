package io.github.hellenter.eam.world.smelting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FurnaceHeatLogicTest {
	@Test
	void inputHeatTakesTheHottestTag() {
		assertEquals(0, FurnaceHeatLogic.inputHeat(false, false));
		assertEquals(FurnaceHeatLogic.OBSIDIAN, FurnaceHeatLogic.inputHeat(false, true));
		assertEquals(FurnaceHeatLogic.NETHER, FurnaceHeatLogic.inputHeat(true, true));
	}

	@Test
	void aFurnaceCooksUpToItsOwnHeat() {
		assertTrue(FurnaceHeatLogic.mayCook(0, 0));
		assertFalse(FurnaceHeatLogic.mayCook(0, FurnaceHeatLogic.OBSIDIAN));
		assertTrue(FurnaceHeatLogic.mayCook(FurnaceHeatLogic.OBSIDIAN, FurnaceHeatLogic.OBSIDIAN));
		assertFalse(FurnaceHeatLogic.mayCook(FurnaceHeatLogic.OBSIDIAN, FurnaceHeatLogic.NETHER));
		assertTrue(FurnaceHeatLogic.mayCook(FurnaceHeatLogic.NETHER, FurnaceHeatLogic.OBSIDIAN));
		assertTrue(FurnaceHeatLogic.mayCook(FurnaceHeatLogic.NETHER, FurnaceHeatLogic.NETHER));
	}

	@Test
	void hotterBlastFurnacesCookCoolerInputsFaster() {
		int nether = FurnaceHeatLogic.NETHER;
		int obsidian = FurnaceHeatLogic.OBSIDIAN;
		// Iron -50%, mithril -25%, netherite as is in the nether brick furnace.
		assertEquals(50, FurnaceHeatLogic.cookTime(100, true, nether, 0));
		assertEquals(75, FurnaceHeatLogic.cookTime(100, true, nether, obsidian));
		assertEquals(100, FurnaceHeatLogic.cookTime(100, true, nether, nether));
		// Iron -25% in the obsidian furnace; the vanilla blast furnace and plain furnaces get nothing.
		assertEquals(75, FurnaceHeatLogic.cookTime(100, true, obsidian, 0));
		assertEquals(100, FurnaceHeatLogic.cookTime(100, true, 0, 0));
		assertEquals(200, FurnaceHeatLogic.cookTime(200, false, nether, 0));
		assertEquals(1, FurnaceHeatLogic.cookTime(1, true, nether, 0));
	}
}
