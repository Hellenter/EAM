package io.github.hellenter.eam.world.smelting;

import io.github.hellenter.eam.Eam;
import io.github.hellenter.eam.content.furnace.NetherBrickBlastFurnaceBlockEntity;
import io.github.hellenter.eam.content.furnace.ObsidianBlastFurnaceBlockEntity;
import io.github.hellenter.eam.world.mithril.MithrilModule;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlastFurnaceBlockEntity;

/**
 * Furnace heat: what each furnace is hot enough to melt and how much faster the blast furnace upgrades cook cooler inputs.
 * Inputs tagged {@link MithrilModule#OBSIDIAN_FURNACE_ONLY} need the obsidian blast furnace or better, inputs tagged
 * {@link #NETHER_FURNACE_ONLY} the nether brick one; other furnaces find no recipe for them. The rules are in
 * {@link FurnaceHeatLogic}. It comes with the {@code mithril} flag, which brought the first hot furnace.
 */
public final class FurnaceHeatModule {
	/** Furnace inputs that only the nether brick blast furnace is hot enough for: ancient debris and netherite gear. */
	public static final TagKey<Item> NETHER_FURNACE_ONLY = TagKey.create(Registries.ITEM, Eam.id("nether_furnace_only"));

	private static boolean enabled;

	private FurnaceHeatModule() {
	}

	public static void init() {
		enabled = true;
	}

	/** Server, when a furnace looks up a recipe for its input: false when the furnace is not hot enough for it. */
	public static boolean mayCook(AbstractFurnaceBlockEntity furnace, ItemStack input) {
		return !enabled || FurnaceHeatLogic.mayCook(heat(furnace), inputHeat(input));
	}

	/** Server, the cooking time of the furnace's current input: shorter in a blast furnace hotter than the input needs. */
	public static int cookTime(AbstractFurnaceBlockEntity furnace, int original) {
		if (!enabled) {
			return original;
		}
		boolean blast = furnace instanceof BlastFurnaceBlockEntity || furnace instanceof ObsidianBlastFurnaceBlockEntity
				|| furnace instanceof NetherBrickBlastFurnaceBlockEntity;
		return FurnaceHeatLogic.cookTime(original, blast, heat(furnace), inputHeat(furnace.getItem(0)));
	}

	private static int heat(AbstractFurnaceBlockEntity furnace) {
		if (furnace instanceof NetherBrickBlastFurnaceBlockEntity) {
			return FurnaceHeatLogic.NETHER;
		}
		return furnace instanceof ObsidianBlastFurnaceBlockEntity ? FurnaceHeatLogic.OBSIDIAN : 0;
	}

	private static int inputHeat(ItemStack input) {
		return FurnaceHeatLogic.inputHeat(input.is(NETHER_FURNACE_ONLY), input.is(MithrilModule.OBSIDIAN_FURNACE_ONLY));
	}
}
