package io.github.hellenter.eam.world.swamp;

import com.google.common.collect.MapMaker;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunctions;
import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;

import java.util.Map;

import org.jspecify.annotations.Nullable;

/**
 * Lays the swamp plain into the overworld terrain. Around each swamp vanilla's own {@code offset}, {@code factor} and
 * {@code jaggedness} are eased toward a low, calm lowland over a broad basin ({@link SwampyForestLogic#basin}), so the
 * hills sink toward the swamp the way vanilla's terrain flows from one biome into the next. The final density then
 * becomes a {@link SwampyGround}: the plain's exact surface and crust over that density, blended in by the swamp's
 * {@link SwampyFlatness}. The preliminary surface (what the aquifers and surface rules read) follows the eased terrain
 * and blends to the plain's {@link SwampyHeight}. Caves below are untouched, and the biome map is not involved.
 *
 * <p>The chunk generator asks its random state for samplers of the functions in its settings, not in the router the
 * random state was made with, so {@link #substitute} swaps the settings' final density for the swamp one there.
 */
public final class SwampyForestTerrain {
	/** Routers this class rewrote, by identity, with the rewrite to apply to their aquifer settings too. */
	private static final Map<NoiseRouter, SwampyForestTerrain> REWRITTEN = new MapMaker().weakKeys().makeMap();

	/**
	 * Vanilla's terrain offset of the swamp plain, about y 66. The offset function includes vanilla's constant -0.50375
	 * (y 63.5) and rises 1 per 128 blocks.
	 */
	static final float PLAIN_OFFSET = -0.50375F + 5.5F / 128.0F;
	/**
	 * At the bottom of the basin the land sinks by at most this much offset (40 blocks): hills are levelled to the plain,
	 * mountains keep their shape and only lose their foot.
	 */
	static final float MAX_SINK = 40.0F / 128.0F;
	/** Vanilla's terrain factor: the higher, the less the 3D noise bends the ground. Flat plains are about 6. */
	static final float MIN_FACTOR = 12.0F;

	/**
	 * Preliminary surface the aquifers see under the swamp: low enough that every lake bed below sea level counts as
	 * under the sea, so the lakes fill with water to sea level instead of being left as dry pits.
	 */
	static final float AQUIFER_SURFACE = SwampyForestLogic.SEA_LEVEL - 13;

	private final DfRewriteRule rule;
	private final DensityFunction weight;
	private final DensityFunction vanillaFinalDensity;
	private @Nullable DensityFunction finalDensity;
	private volatile Aquifer.@Nullable Config aquifersIn;
	private volatile Aquifer.@Nullable Config aquifersOut;

	private SwampyForestTerrain(DensityFunction weight, DensityFunction basin, DensityFunction height, DensityFunction vanillaFinalDensity) {
		this.weight = weight;
		this.vanillaFinalDensity = vanillaFinalDensity;
		this.rule = new DfRewriteRule() {
			@Override
			public DensityFunction rewrite(DensityFunction function) {
				if (function instanceof DensityFunctions.HolderHolder(Holder<DensityFunction> holder)) {
					String name = terrainFunction(holder);
					if (name != null) {
						return DensityFunctions.cache(flatten(name, function, this, weight, basin, height));
					}
				}
				return function.rewriteChildren(this);
			}
		};
	}

	/** The overworld router with flat swamps, or the router unchanged when the swamp is off or it is another dimension. */
	public static NoiseRouter flatten(NoiseRouter router) {
		if (!SwampyForestBiomes.enabled() || !isOverworld(router.finalDensity())) {
			return router;
		}
		DensityFunction weight = DensityFunctions.cache(new SwampyFlatness(router.temperature(), router.vegetation(), router.continents(),
				router.erosion(), router.ridges(), false));
		DensityFunction basin = DensityFunctions.cache(new SwampyFlatness(router.temperature(), router.vegetation(), router.continents(),
				router.erosion(), router.ridges(), true));
		DensityFunction height = DensityFunctions.cache(new SwampyHeight(router.vegetation()));
		SwampyForestTerrain terrain = new SwampyForestTerrain(weight, basin, height, router.finalDensity());
		DensityFunction finalDensity = new SwampyGround(terrain.rule.rewrite(router.finalDensity()), weight, height);
		terrain.finalDensity = finalDensity;
		// Biome depth is 0 on the plain's surface and grows by 1 every 128 blocks down, so caves keep their biomes under it.
		DensityFunction plainDepth = DensityFunctions.add(DensityFunctions.yClampedGradient(-64, 320, 0.5F, -2.5F),
				height.mul(1.0F / 128.0F));
		NoiseRouter flat = new NoiseRouter(router.temperature(), router.vegetation(), router.continents(), router.erosion(),
				DensityFunctions.lerp(weight, terrain.rule.rewrite(router.depth()), plainDepth), router.ridges(), terrain.rule.rewrite(router.chunkSurfaceLevel()), finalDensity);
		REWRITTEN.put(flat, terrain);
		return flat;
	}

	/** The function a random state with this router should really sample: the swamp's final density for vanilla's. */
	public static DensityFunction substitute(NoiseRouter router, DensityFunction function) {
		SwampyForestTerrain terrain = REWRITTEN.get(router);
		return terrain != null && function == terrain.vanillaFinalDensity && terrain.finalDensity != null ? terrain.finalDensity : function;
	}

	/** The aquifer settings matching a router from {@link #flatten}, so aquifers fill the swamp's lakes. */
	public static Aquifer.Config aquifers(NoiseRouter router, Aquifer.Config aquifers) {
		SwampyForestTerrain terrain = REWRITTEN.get(router);
		return terrain == null ? aquifers : terrain.rewrite(aquifers);
	}

	private Aquifer.Config rewrite(Aquifer.Config aquifers) {
		if (aquifers != this.aquifersIn) {
			Aquifer.Config out = new Aquifer.Config(aquifers.barrierNoise(), aquifers.fluidLevelFloodednessNoise(),
					aquifers.fluidLevelSpreadNoise(), aquifers.lavaNoise(), aquifers.exclusion(),
					DensityFunctions.lerp(this.weight, this.rule.rewrite(aquifers.surfaceLevel()), DensityFunctions.constant(AQUIFER_SURFACE)));
			this.aquifersOut = out;
			this.aquifersIn = aquifers;
			return out;
		}
		return this.aquifersOut;
	}

	private static DensityFunction flatten(String name, DensityFunction vanilla, DfRewriteRule rule, DensityFunction weight,
			DensityFunction basin, DensityFunction height) {
		return switch (name) {
			// Sink by up to MAX_SINK but never below the plain, and never raise land that is already lower (shores, sea).
			case "offset" -> DensityFunctions.lerp(basin, vanilla, DensityFunctions.min(vanilla,
					DensityFunctions.max(DensityFunctions.constant(PLAIN_OFFSET), vanilla.add(-MAX_SINK))));
			case "factor" -> DensityFunctions.lerp(weight, vanilla, DensityFunctions.max(vanilla, DensityFunctions.constant(MIN_FACTOR)));
			case "jaggedness" -> DensityFunctions.lerp(basin, vanilla, DensityFunctions.zero());
			// Built from the eased offset, factor and jaggedness, then pinned to the plain inside the swamp.
			case "preliminary_surface_level" -> DensityFunctions.lerp(weight, vanilla.rewriteChildren(rule), height);
			default -> vanilla;
		};
	}

	/** The name of a vanilla overworld terrain function this class blends (any overworld preset), else null. */
	private static @Nullable String terrainFunction(Holder<DensityFunction> holder) {
		ResourceKey<DensityFunction> key = holder.unwrapKey().orElse(null);
		if (key == null || !key.identifier().getNamespace().equals("minecraft")) {
			return null;
		}
		String path = key.identifier().getPath();
		int slash = path.indexOf('/');
		if (slash < 0 || !path.startsWith("overworld")) {
			return null;
		}
		String name = path.substring(slash + 1);
		return switch (name) {
			case "offset", "factor", "jaggedness", "preliminary_surface_level" -> name;
			default -> null;
		};
	}

	private static boolean isOverworld(DensityFunction finalDensity) {
		return finalDensity instanceof DensityFunctions.HolderHolder(Holder<DensityFunction> holder)
				&& holder.unwrapKey().map(key -> key.identifier().getPath().startsWith("overworld")).orElse(false);
	}
}
