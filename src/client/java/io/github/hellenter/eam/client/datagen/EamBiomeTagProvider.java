package io.github.hellenter.eam.client.datagen;

import io.github.hellenter.eam.mobs.entity.duergar.DuergarModule;
import io.github.hellenter.eam.world.structures.village.DuergarVillage;
import io.github.hellenter.eam.mobs.entity.frozen.FrozenCorpseModule;
import io.github.hellenter.eam.mobs.entity.lost.LostModule;
import io.github.hellenter.eam.content.EamWorldgen;
import io.github.hellenter.eam.dimension.UnderworldDimension;
import io.github.hellenter.eam.world.weather.UnderworldWeatherModule;
import io.github.hellenter.eam.survival.thirst.ThirstModule;
import io.github.hellenter.eam.world.structures.mine.UnderworldMine;
import io.github.hellenter.eam.world.structures.castle.CastleModule;
import io.github.hellenter.eam.world.structures.koscheicastle.KoscheiCastleModule;
import io.github.hellenter.eam.world.structures.lostcastle.LostCastleModule;
import io.github.hellenter.eam.world.structures.outpost.OutpostModule;
import io.github.hellenter.eam.world.swamp.SwampyForestBiomes;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;

import io.github.hellenter.eam.mobs.entity.bat.VampireBatModule;
import io.github.hellenter.eam.mobs.entity.boar.BoarModule;
import io.github.hellenter.eam.mobs.entity.shambler.ShamblerModule;
import io.github.hellenter.eam.mobs.entity.ram.CaveRamModule;
import io.github.hellenter.eam.mobs.entity.beetle.EmberBeetleModule;
import io.github.hellenter.eam.mobs.entity.lurker.SwampLurkerModule;
import io.github.hellenter.eam.mobs.entity.spider.SpiderModule;
import io.github.hellenter.eam.mobs.entity.warg.WargModule;
import io.github.hellenter.eam.mobs.entity.leshy.LeshyModule;
import io.github.hellenter.eam.mobs.entity.wight.WightModule;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

import java.util.concurrent.CompletableFuture;

public class EamBiomeTagProvider extends FabricTagsProvider<Biome> {
	public EamBiomeTagProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, Registries.BIOME, registries);
	}

	@Override
	protected void addTags(HolderLookup.Provider registries) {
		builder(OutpostModule.HAS_OUTPOST)
				.add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.FOREST, Biomes.FLOWER_FOREST, Biomes.BIRCH_FOREST,
						Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.DAPPLED_FOREST, Biomes.DARK_FOREST);
		builder(CastleModule.HAS_CASTLE).addTag(OutpostModule.HAS_OUTPOST);
		builder(KoscheiCastleModule.HAS_CASTLE).add(UnderworldDimension.ICE_CAVES);
		// Underworld weather: ice storms over the cold caves, the murk over the wastes, mushrooms and lakes.
		builder(UnderworldWeatherModule.ICE_STORM_BIOMES).add(UnderworldDimension.ICE_CAVES, UnderworldDimension.FROZEN_CAVES);
		builder(UnderworldWeatherModule.MURK_BIOMES).add(UnderworldDimension.STONE_WASTES, UnderworldDimension.MUSHROOM_FOREST,
				UnderworldDimension.LAKE_CAVES);
		builder(LostCastleModule.HAS_CASTLE).add(UnderworldDimension.STONE_WASTES);
		builder(SwampyForestBiomes.IS_SWAMPY_FOREST)
				.add(SwampyForestBiomes.SWAMPY_FOREST, SwampyForestBiomes.SWAMPY_LAKES, SwampyForestBiomes.SWAMPY_HUMMOCKS);
		// Temperate land biomes a swampy forest region takes over; rivers, beaches, oceans, mountains and caves stay.
		builder(SwampyForestBiomes.REPLACEABLE)
				.add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.FOREST, Biomes.FLOWER_FOREST, Biomes.BIRCH_FOREST,
						Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.DAPPLED_FOREST, Biomes.DARK_FOREST, Biomes.SWAMP, Biomes.MEADOW, Biomes.TAIGA,
						Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA, Biomes.SAVANNA,
						// The terrain under a region is flattened whatever the biome, so every land biome there becomes swamp
						// too: rivers, hills and the odd hotter or colder patch. Oceans, beaches and caves stay.
						Biomes.RIVER, Biomes.FROZEN_RIVER, Biomes.STONY_SHORE, Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_FOREST,
						Biomes.WINDSWEPT_GRAVELLY_HILLS, Biomes.GROVE, Biomes.SNOWY_SLOPES, Biomes.JAGGED_PEAKS, Biomes.STONY_PEAKS,
						Biomes.FROZEN_PEAKS, Biomes.CHERRY_GROVE, Biomes.PALE_GARDEN, Biomes.JUNGLE, Biomes.SPARSE_JUNGLE,
						Biomes.BAMBOO_JUNGLE, Biomes.MANGROVE_SWAMP, Biomes.DESERT, Biomes.BADLANDS, Biomes.ERODED_BADLANDS,
						Biomes.WOODED_BADLANDS, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA, Biomes.SNOWY_PLAINS,
						Biomes.SNOWY_TAIGA, Biomes.ICE_SPIKES);
		builder(BiomeTags.IS_OVERWORLD).addTag(SwampyForestBiomes.IS_SWAMPY_FOREST);
		builder(UnderworldWorldgen.IS_UNDERWORLD).addAll(UnderworldDimension.BIOMES);
		// Not the ice caves: one huge hall would leave the mine hanging in the air.
		builder(UnderworldMine.HAS_MINE).add(UnderworldDimension.LAVA_CAVES, UnderworldDimension.BURNT_MUSHROOM_FOREST,
				UnderworldDimension.MUSHROOM_FOREST, UnderworldDimension.STONE_WASTES, UnderworldDimension.UNDERGROUND_FOREST,
				UnderworldDimension.LAKE_CAVES, UnderworldDimension.RIVER_CAVES, UnderworldDimension.FROZEN_CAVES);
		builder(UnderworldWorldgen.LAVA_LAKES).add(UnderworldDimension.LAVA_CAVES, UnderworldDimension.BURNT_MUSHROOM_FOREST,
				UnderworldDimension.DEPTHS);
		builder(UnderworldWorldgen.FROZEN_LAKES).add(UnderworldDimension.ICE_CAVES, UnderworldDimension.FROZEN_CAVES);
		builder(BiomeTags.IS_FOREST).add(SwampyForestBiomes.SWAMPY_FOREST);
		builder(BiomeTags.ALLOWS_SURFACE_SLIME_SPAWNS).addTag(SwampyForestBiomes.IS_SWAMPY_FOREST);
		builder(BiomeTags.WATER_ON_MAP_OUTLINES).addTag(SwampyForestBiomes.IS_SWAMPY_FOREST);
		builder(ThirstModule.DIRTY_WATER)
				.forceAddTag(BiomeTags.IS_JUNGLE)
				.add(Biomes.SWAMP, Biomes.MANGROVE_SWAMP)
				.addTag(SwampyForestBiomes.IS_SWAMPY_FOREST);
		builder(SwampLurkerModule.SPAWNS_IN)
				.add(Biomes.SWAMP, Biomes.MANGROVE_SWAMP)
				.addTag(SwampyForestBiomes.IS_SWAMPY_FOREST);
		// Renegade duergar squads roam every part of the upper underworld.
		builder(DuergarModule.RENEGADES_SPAWN_IN).addAll(UnderworldDimension.UPPER_BIOMES);
		// Ram riders need room to ride: the open stone wastes, mushroom and underground forests and frozen caves.
		builder(DuergarModule.RAM_RIDERS_SPAWN_IN).add(UnderworldDimension.STONE_WASTES, UnderworldDimension.MUSHROOM_FOREST,
				UnderworldDimension.UNDERGROUND_FOREST, UnderworldDimension.FROZEN_CAVES);
		// Each duergar village style stands in its own biome; none in the lava or ice caves.
		builder(DuergarVillage.Style.STONE.biomes()).add(UnderworldDimension.STONE_WASTES);
		builder(DuergarVillage.Style.MUSHROOM.biomes()).add(UnderworldDimension.MUSHROOM_FOREST);
		builder(DuergarVillage.Style.LAKE.biomes()).add(UnderworldDimension.LAKE_CAVES, UnderworldDimension.RIVER_CAVES);
		// Squads of the Lost roam the underworld's upper level, not its depths.
		builder(LostModule.SPAWNS_IN).addAll(UnderworldDimension.UPPER_BIOMES);
		// Stragglers wander alone in the stone wastes.
		builder(LostModule.STRAGGLERS_SPAWN_IN).add(UnderworldDimension.STONE_WASTES);
		// Frozen corpses walk the cold caves only.
		builder(FrozenCorpseModule.SPAWNS_IN).add(UnderworldDimension.FROZEN_CAVES, UnderworldDimension.ICE_CAVES);
		// Wild garlic grows only in forests.
		builder(EamWorldgen.HAS_WILD_GARLIC).forceAddTag(BiomeTags.IS_FOREST);
		// Warg packs hunt the snowy taiga and the snowy groves above it.
		builder(WargModule.SPAWNS_IN).add(Biomes.SNOWY_TAIGA, Biomes.GROVE);
		// Underground boar herds graze the underworld's lake and river caves and its forest.
		builder(BoarModule.SPAWNS_IN).add(UnderworldDimension.LAKE_CAVES, UnderworldDimension.RIVER_CAVES, UnderworldDimension.UNDERGROUND_FOREST);
		// Mushroom shamblers stand among the mushrooms of the mushroom forest, their smoldering kin in the burnt one.
		builder(ShamblerModule.SPAWNS_IN).add(UnderworldDimension.MUSHROOM_FOREST);
		builder(ShamblerModule.SMOLDERING_SPAWNS_IN).add(UnderworldDimension.BURNT_MUSHROOM_FOREST);
		// Cave rams keep to the rocky and cold caves: the stone wastes and the frozen and ice caves.
		builder(EmberBeetleModule.SPAWNS_IN).add(UnderworldDimension.BURNT_MUSHROOM_FOREST, UnderworldDimension.LAVA_CAVES);
		builder(CaveRamModule.SPAWNS_IN).add(UnderworldDimension.STONE_WASTES, UnderworldDimension.FROZEN_CAVES, UnderworldDimension.ICE_CAVES);
		// The leshy haunts forests and taiga; the spawn rules keep it to one region in four, among the trees.
		builder(LeshyModule.SPAWNS_IN)
				.forceAddTag(BiomeTags.IS_FOREST)
				.forceAddTag(BiomeTags.IS_TAIGA)
				.addTag(SwampyForestBiomes.IS_SWAMPY_FOREST);
		builder(WightModule.SPAWNS_IN)
				.forceAddTag(BiomeTags.IS_JUNGLE)
				.add(Biomes.SWAMP, Biomes.MANGROVE_SWAMP)
				.addTag(SwampyForestBiomes.IS_SWAMPY_FOREST);
		// Wood spiders spawn wherever trees grow thick; the spawn rules still want a tree right next to them.
		builder(SpiderModule.WOOD_SPIDERS_SPAWN_IN)
				.forceAddTag(BiomeTags.IS_FOREST)
				.forceAddTag(BiomeTags.IS_TAIGA)
				.forceAddTag(BiomeTags.IS_JUNGLE)
				.add(Biomes.SWAMP, Biomes.MANGROVE_SWAMP)
				.addTag(SwampyForestBiomes.IS_SWAMPY_FOREST);
		// Vampire bat flocks hunt the whole upper underworld, not the depths below the deep bedrock.
		builder(VampireBatModule.SPAWNS_IN).addAll(UnderworldDimension.UPPER_BIOMES);
		builder(SpiderModule.BLACK_WIDOWS_SPAWN_IN)
				.forceAddTag(BiomeTags.IS_JUNGLE)
				.add(Biomes.DARK_FOREST, Biomes.PALE_GARDEN);
		builder(EamWorldgen.HAS_FOREST_PEBBLES)
				.forceAddTag(BiomeTags.IS_FOREST)
				.add(SwampyForestBiomes.SWAMPY_HUMMOCKS)
				.forceAddTag(BiomeTags.IS_TAIGA);
		builder(EamWorldgen.HAS_MOUNTAIN_PEBBLES)
				.forceAddTag(BiomeTags.IS_MOUNTAIN)
				.forceAddTag(BiomeTags.IS_HILL);
		builder(EamWorldgen.HAS_SHORE_PEBBLES)
				.add(Biomes.STONY_SHORE);
		builder(EamWorldgen.HAS_SILVER_ORE)
				.forceAddTag(BiomeTags.IS_OVERWORLD);
		builder(EamWorldgen.HAS_MOUNTAIN_SILVER_ORE)
				.forceAddTag(BiomeTags.IS_MOUNTAIN)
				.forceAddTag(BiomeTags.IS_HILL);
		builder(EamWorldgen.HAS_MITHRIL_ORE)
				.forceAddTag(BiomeTags.IS_OVERWORLD);
		builder(EamWorldgen.HAS_RICH_MITHRIL_ORE)
				.forceAddTag(BiomeTags.IS_MOUNTAIN)
				.add(SwampyForestBiomes.SWAMPY_FOREST)
				.add(SwampyForestBiomes.SWAMPY_LAKES)
				.add(SwampyForestBiomes.SWAMPY_HUMMOCKS);
		// Grassland, savannas, jungles, swamps and banks: half the forest's pebbles. No biome here is in a pebble tag above.
		builder(EamWorldgen.HAS_OPEN_PEBBLES)
				.add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.SWAMP, Biomes.BEACH, Biomes.RIVER)
				.forceAddTag(BiomeTags.IS_SAVANNA)
				.forceAddTag(BiomeTags.IS_JUNGLE)
				.add(SwampyForestBiomes.SWAMPY_FOREST, SwampyForestBiomes.SWAMPY_LAKES);
		builder(EamWorldgen.HAS_DRY_PEBBLES)
				.add(Biomes.DESERT)
				.forceAddTag(BiomeTags.IS_BADLANDS);
		// Wooded biomes: a stick try in every chunk, kept only next to a tree trunk.
		builder(EamWorldgen.HAS_GROUND_STICKS)
				.forceAddTag(BiomeTags.IS_FOREST)
				.forceAddTag(BiomeTags.IS_TAIGA)
				.forceAddTag(BiomeTags.IS_JUNGLE)
				.add(Biomes.SWAMP, Biomes.MANGROVE_SWAMP, Biomes.WINDSWEPT_FOREST)
				.addTag(SwampyForestBiomes.IS_SWAMPY_FOREST);
		// Open biomes with a lone tree here and there: half the tries.
		builder(EamWorldgen.HAS_SPARSE_GROUND_STICKS)
				.add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW, Biomes.CHERRY_GROVE, Biomes.SNOWY_PLAINS)
				.add(Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_GRAVELLY_HILLS, Biomes.WOODED_BADLANDS)
				.add(Biomes.RIVER, Biomes.FROZEN_RIVER, Biomes.BEACH, Biomes.SNOWY_BEACH, Biomes.STONY_SHORE)
				.forceAddTag(BiomeTags.IS_SAVANNA);
		// Treeless dry land: twigs beside dead bushes.
		builder(EamWorldgen.HAS_DRY_GROUND_STICKS)
				.add(Biomes.DESERT)
				.forceAddTag(BiomeTags.IS_BADLANDS);
	}
}
