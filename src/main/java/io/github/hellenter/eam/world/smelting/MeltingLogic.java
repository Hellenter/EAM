package io.github.hellenter.eam.world.smelting;

/**
 * Pure rules for melting worn metal gear back into nuggets. A new piece gives the recipe's full count, a piece at its
 * last point of durability the worn count, and wear in between scales linearly. The recipe data keeps the full count
 * well below the metal the piece took, and its drop with wear below what the anvil charges to mend that wear, so neither
 * melting new gear nor mending and then melting gains metal.
 */
public final class MeltingLogic {
	private MeltingLogic() {
	}

	/**
	 * Nuggets from a piece with {@code damage} of {@code maxDamage} used; undamageable items give the full count. Never
	 * less than one, or the furnace would hold the piece forever.
	 */
	public static int yield(int full, int worn, int damage, int maxDamage) {
		full = Math.max(1, full);
		int low = Math.min(full, Math.max(1, worn));
		if (maxDamage <= 0 || damage <= 0) {
			return full;
		}
		float left = 1.0F - Math.min(1.0F, damage / (float) maxDamage);
		return low + Math.round((full - low) * left);
	}
}
