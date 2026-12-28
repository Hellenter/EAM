package io.github.hellenter.eam.world.smelting;

/**
 * Pure rules for furnace heat. Every furnace has a heat tier: the furnace, smoker and blast furnace 0, the obsidian blast
 * furnace 1, the nether brick blast furnace 2. So has every input: 0 by default, 1 for what only the obsidian furnace melts
 * (mithril, adamantium), 2 for what only the nether brick furnace melts (netherite). A furnace cooks inputs up to its own
 * heat, and a blast furnace upgrade cooks cooler inputs {@link #SPEED_PER_TIER} faster per tier of difference.
 */
public final class FurnaceHeatLogic {
	/** Heat tier of the obsidian blast furnace and of what only it (or hotter) melts. */
	public static final int OBSIDIAN = 1;
	/** Heat tier of the nether brick blast furnace and of what only it melts. */
	public static final int NETHER = 2;
	/** Share of the cooking time saved per heat tier the furnace is above its input: iron in the nether furnace, -50%. */
	public static final float SPEED_PER_TIER = 0.25F;

	private FurnaceHeatLogic() {
	}

	/** Heat an input needs: nether-only wins over obsidian-only, anything else needs none. */
	public static int inputHeat(boolean netherOnly, boolean obsidianOnly) {
		return netherOnly ? NETHER : obsidianOnly ? OBSIDIAN : 0;
	}

	/** Whether a furnace of {@code furnaceHeat} may cook an input that needs {@code inputHeat}. */
	public static boolean mayCook(int furnaceHeat, int inputHeat) {
		return furnaceHeat >= inputHeat;
	}

	/**
	 * Cooking time in ticks. Only blast furnaces (the vanilla one and its upgrades) speed up, by {@link #SPEED_PER_TIER}
	 * of the time per tier their heat is above the input's; never below one tick, never more than three tiers.
	 */
	public static int cookTime(int original, boolean blast, int furnaceHeat, int inputHeat) {
		int tiers = Math.min(3, furnaceHeat - inputHeat);
		if (!blast || tiers <= 0 || original <= 1) {
			return original;
		}
		return Math.max(1, Math.round(original * (1.0F - SPEED_PER_TIER * tiers)));
	}
}
