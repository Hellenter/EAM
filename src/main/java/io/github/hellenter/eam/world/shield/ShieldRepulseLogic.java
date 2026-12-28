package io.github.hellenter.eam.world.shield;

import net.minecraft.util.Mth;

/** Pure numbers of Repulse. */
public final class ShieldRepulseLogic {
	/** Upward speed of the push, enough to lift a target off the ground so it flies instead of skidding. */
	public static final double LIFT = 0.35;
	/**
	 * Blocks a push of speed 1 carries a target with {@link #LIFT}: about half a second in the air, slowed by air drag
	 * (0.91 a tick), then a short skid on the ground.
	 */
	private static final double BLOCKS_PER_SPEED = 7.0;

	private ShieldRepulseLogic() {
	}

	/** Horizontal speed that throws a target about {@code blocks} back. */
	public static double pushSpeed(float blocks) {
		return Math.max(0.0F, blocks) / BLOCKS_PER_SPEED;
	}

	/**
	 * Whether the point ({@code dx}, {@code dz}) away lies within the {@code arc} degrees centred on the view of one
	 * facing {@code yaw}. A point right on the holder counts.
	 */
	public static boolean inFront(float yaw, double dx, double dz, float arc) {
		if (dx * dx + dz * dz < 1.0E-4) {
			return true;
		}
		float toward = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
		return Math.abs(Mth.wrapDegrees(toward - yaw)) <= arc / 2.0F;
	}
}
