package io.github.hellenter.eam.world.shield;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class HeavyShieldLogicTest {
	@Test
	void seriesKnocksTwoBlowsLaterButByItsLast() {
		assertEquals(1, HeavyShieldLogic.knockingBlow(1, 3, false));
		assertEquals(3, HeavyShieldLogic.knockingBlow(1, 3, true));
		assertEquals(3, HeavyShieldLogic.knockingBlow(2, 3, true));
		assertEquals(4, HeavyShieldLogic.knockingBlow(2, 6, true));
		assertEquals(4, HeavyShieldLogic.knockingBlow(2, 0, true));
	}

	@Test
	void piercingIsHalvedAndMagicLosesAQuarter() {
		assertEquals(3.0F, HeavyShieldLogic.pierced(6.0F, true));
		assertEquals(6.0F, HeavyShieldLogic.pierced(6.0F, false));
		assertEquals(6.0F, HeavyShieldLogic.magic(8.0F, true));
		assertEquals(8.0F, HeavyShieldLogic.magic(8.0F, false));
	}
}
