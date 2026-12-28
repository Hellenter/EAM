package io.github.hellenter.eam.world.shield;

/**
 * How adamantium and netherite shields stand up to the attacks other shields cannot stop (Maxim, 2026-12-28):
 * <ul>
 * <li>an attack followed by a parry window goes on as before;</li>
 * <li>damage that went through a shield is halved, and the shield is knocked out as before;</li>
 * <li>a series of blows that knocks a shield out does it two blows later, but always by the last blow of the series;</li>
 * <li>magic goes through with a quarter less damage, unless it is a splash on the ground.</li>
 * </ul>
 */
public final class HeavyShieldLogic {
	/** Share of the damage that went through a shield which still goes through a heavy one. */
	public static final float PIERCE_SHARE = 0.5F;
	/** Share of magic damage that goes through a heavy shield held towards it. */
	public static final float MAGIC_SHARE = 0.75F;
	/** Extra blows of a series a heavy shield holds out. */
	public static final int EXTRA_BLOWS = 2;

	private HeavyShieldLogic() {
	}

	/** Damage through a shield, {@code through}, after a heavy shield. */
	public static float pierced(float through, boolean heavy) {
		return heavy ? through * PIERCE_SHARE : through;
	}

	/** Magic damage after a heavy shield held towards it. */
	public static float magic(float damage, boolean heavy) {
		return heavy ? damage * MAGIC_SHARE : damage;
	}

	/**
	 * The blow (counted from 1) of a series of {@code blows} that knocks a shield out, when {@code knocking} does it for
	 * other shields. {@code blows} 0 means an open-ended series: any number of blows.
	 */
	public static int knockingBlow(int knocking, int blows, boolean heavy) {
		if (!heavy) {
			return knocking;
		}
		int later = knocking + EXTRA_BLOWS;
		return blows > 0 ? Math.min(later, Math.max(blows, knocking)) : later;
	}
}
