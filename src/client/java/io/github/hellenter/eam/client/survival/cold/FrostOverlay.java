package io.github.hellenter.eam.client.survival.cold;

/** How opaque the frost overlay is drawn: the vanilla one, from cold or powder snow, scaled down. */
public final class FrostOverlay {
	/** Opacity of the frost at its thickest, when the player is frozen through. */
	static final float MAX_ALPHA = 0.6F;

	private FrostOverlay() {
	}

	public static float alpha(float percentFrozen) {
		return percentFrozen * MAX_ALPHA;
	}
}
