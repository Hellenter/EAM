package io.github.hellenter.eam.world.swamp;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.Interval;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

/**
 * A 2D density function: how strongly a column belongs to a swamp ({@link SwampyForestLogic#weight}), 0 to 1, or with
 * {@code basin} how strongly the land around it sinks toward the swamp plain ({@link SwampyForestLogic#basin}). It reads
 * the overworld's own climate functions, like the biome choice does, so the flat ground lines up with the swamp biomes.
 */
public record SwampyFlatness(DensityFunction temperature, DensityFunction vegetation, DensityFunction continents, DensityFunction erosion,
		DensityFunction ridges, boolean basin) implements DensityFunction {
	public static final MapCodec<SwampyFlatness> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			DensityFunction.CODEC.fieldOf("temperature").forGetter(SwampyFlatness::temperature),
			DensityFunction.CODEC.fieldOf("vegetation").forGetter(SwampyFlatness::vegetation),
			DensityFunction.CODEC.fieldOf("continents").forGetter(SwampyFlatness::continents),
			DensityFunction.CODEC.fieldOf("erosion").forGetter(SwampyFlatness::erosion),
			DensityFunction.CODEC.fieldOf("ridges").forGetter(SwampyFlatness::ridges),
			Codec.BOOL.optionalFieldOf("basin", false).forGetter(SwampyFlatness::basin))
			.apply(i, SwampyFlatness::new));

	@Override
	public DensitySampler compileSampler(DensityFunction.CompileContext context) {
		return new Sampler(this.temperature.compileSampler(context), this.vegetation.compileSampler(context),
				this.continents.compileSampler(context), this.erosion.compileSampler(context), this.ridges.compileSampler(context), this.basin);
	}

	@Override
	public DensityFunction rewriteChildren(DfRewriteRule rule) {
		DensityFunction temperature = rule.rewrite(this.temperature);
		DensityFunction vegetation = rule.rewrite(this.vegetation);
		DensityFunction continents = rule.rewrite(this.continents);
		DensityFunction erosion = rule.rewrite(this.erosion);
		DensityFunction ridges = rule.rewrite(this.ridges);
		return temperature == this.temperature && vegetation == this.vegetation && continents == this.continents
				&& erosion == this.erosion && ridges == this.ridges
				? this : new SwampyFlatness(temperature, vegetation, continents, erosion, ridges, this.basin);
	}

	@Override
	public Interval range() {
		return Interval.of(0.0F, 1.0F);
	}

	@Override
	public @DensityFunction.Axes int domainAxes() {
		return AXIS_X | AXIS_Z;
	}

	@Override
	public MapCodec<SwampyFlatness> codec() {
		return CODEC;
	}

	private record Sampler(DensitySampler temperature, DensitySampler vegetation, DensitySampler continents, DensitySampler erosion,
			DensitySampler ridges, boolean basin) implements DensitySampler {
		@Override
		public float sampleValue(SamplerContext context, int blockX, int blockY, int blockZ) {
			SwampyForestLogic.Climate climate = new SwampyForestLogic.Climate() {
				@Override
				public float temperature(int x, int z) {
					return Sampler.this.temperature.sampleValue(context, x, 0, z);
				}

				@Override
				public float humidity(int x, int z) {
					return Sampler.this.vegetation.sampleValue(context, x, 0, z);
				}

				@Override
				public float continents(int x, int z) {
					return Sampler.this.continents.sampleValue(context, x, 0, z);
				}

				@Override
				public float relief(int x, int z) {
					return VanillaRelief.height(Sampler.this.continents.sampleValue(context, x, 0, z),
							Sampler.this.erosion.sampleValue(context, x, 0, z), Sampler.this.ridges.sampleValue(context, x, 0, z));
				}
			};
			return this.basin ? SwampyForestLogic.basin(climate, blockX, blockZ) : SwampyForestLogic.weight(climate, blockX, blockZ);
		}

		@Override
		public void sampleVolume(SamplerContext context, DensityBuffer outputBuffer, DensityVolume volume) {
			DensitySampler.sampleVolumeNaive(context, outputBuffer, volume, this);
		}
	}
}
