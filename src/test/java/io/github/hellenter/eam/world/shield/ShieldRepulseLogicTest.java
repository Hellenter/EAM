package io.github.hellenter.eam.world.shield;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ShieldRepulseLogicTest {
	@Test
	void arcIsCentredOnTheView() {
		// Facing south (yaw 0) is +z; facing west (yaw 90) is -x.
		assertTrue(ShieldRepulseLogic.inFront(0.0F, 0.0, 1.0, 210.0F));
		assertTrue(ShieldRepulseLogic.inFront(90.0F, -1.0, 0.0, 210.0F));
		assertFalse(ShieldRepulseLogic.inFront(0.0F, 0.0, -1.0, 210.0F));
		// 210 degrees reach 15 degrees behind the sides.
		assertTrue(ShieldRepulseLogic.inFront(0.0F, 1.0, -0.2, 210.0F));
		assertFalse(ShieldRepulseLogic.inFront(0.0F, 1.0, -0.4, 210.0F));
		assertTrue(ShieldRepulseLogic.inFront(0.0F, 0.0, 0.0, 210.0F));
	}

	@Test
	void pushSpeedGrowsWithDistance() {
		assertEquals(3.0 / 7.0, ShieldRepulseLogic.pushSpeed(3.0F), 1.0E-6);
		assertTrue(ShieldRepulseLogic.pushSpeed(4.0F) > ShieldRepulseLogic.pushSpeed(3.0F));
		assertEquals(0.0, ShieldRepulseLogic.pushSpeed(-1.0F));
	}
}
