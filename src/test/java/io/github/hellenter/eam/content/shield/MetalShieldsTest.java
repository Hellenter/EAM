package io.github.hellenter.eam.content.shield;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MetalShieldsTest {
	@Test
	void shieldsLastLikeTheirMetalsArmor() {
		assertEquals(540, MetalShields.ANCIENT_METAL_DURABILITY);
		assertEquals(740, MetalShields.MITHRIL_DURABILITY);
		assertEquals(830, MetalShields.ADAMANTIUM_DURABILITY);
		assertEquals(2490, MetalShields.NETHERITE_DURABILITY);
	}
}
