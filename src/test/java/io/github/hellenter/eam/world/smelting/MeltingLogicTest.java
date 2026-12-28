package io.github.hellenter.eam.world.smelting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.hellenter.eam.world.forging.RepairLogic;

import org.junit.jupiter.api.Test;

class MeltingLogicTest {
	@Test
	void wearLowersTheYieldDownToTheWornCount() {
		assertEquals(24, MeltingLogic.yield(24, 16, 0, 240));
		assertEquals(20, MeltingLogic.yield(24, 16, 120, 240));
		assertEquals(16, MeltingLogic.yield(24, 16, 239, 240));
		assertEquals(5, MeltingLogic.yield(5, 9, 0, 0));
		assertEquals(1, MeltingLogic.yield(4, 0, 240, 240));
	}

	@Test
	void mendingThenMeltingGainsNothing() {
		// An iron chestplate: 8 slots, 24 nuggets new, 16 worn out; the anvil mends 75% with 8 nuggets.
		int maxDamage = 240;
		float perNugget = RepairLogic.perNugget(maxDamage, 8);
		for (int damage = 1; damage < maxDamage; damage++) {
			int nuggetsToMend = RepairLogic.itemsUsed(damage, perNugget, 64);
			int gained = MeltingLogic.yield(24, 16, 0, maxDamage) - MeltingLogic.yield(24, 16, damage, maxDamage);
			assertTrue(gained <= nuggetsToMend, "damage " + damage);
		}
	}
}
