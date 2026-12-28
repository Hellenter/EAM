package io.github.hellenter.eam.world.mithril;

/** Pure rules for obsidian ; {@link MithrilModule} feeds them the block. */
public final class MithrilLogic {
	/** Obsidian's hardness, down from vanilla's 50: an iron pickaxe takes about 15 s with the slower breaking. */
	public static final float OBSIDIAN_HARDNESS = 15.0F;

	private MithrilLogic() {
	}

	/** Hardness of a block: obsidian gets {@link #OBSIDIAN_HARDNESS}, everything else keeps its own. */
	public static float destroySpeed(boolean obsidian, float original) {
		return obsidian ? OBSIDIAN_HARDNESS : original;
	}
}
