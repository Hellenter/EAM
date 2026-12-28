package io.github.hellenter.eam.client.datagen;

import com.google.gson.JsonObject;

import io.github.hellenter.eam.content.EamItems;

import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

import java.util.List;

/**
 * The metal shields: the vanilla shield's plate and handle as plain model elements over a 64x64 texture in the vanilla
 * shield layout, so no special renderer is needed. While raised they take the vanilla blocking poses.
 */
final class MetalShieldModels {
	private MetalShieldModels() {
	}

	static void generate(ItemModelGenerators generators) {
		for (Item item : List.of(EamItems.ANCIENT_METAL_SHIELD, EamItems.MITHRIL_SHIELD, EamItems.ADAMANTIUM_SHIELD,
				EamItems.NETHERITE_SHIELD)) {
			Identifier model = ModelLocationUtils.getModelLocation(item);
			Identifier blocking = ModelLocationUtils.getModelLocation(item, "_blocking");
			generators.modelOutput.accept(model, () -> FallenLordItemModels.shieldModel(model));
			generators.modelOutput.accept(blocking, () -> blockingModel(model));
			generators.itemModelOutput.accept(item, ItemModelUtils.conditional(ItemModelUtils.isUsingItem(),
					ItemModelUtils.plainModel(blocking), ItemModelUtils.plainModel(model)));
		}
	}

	/** The shield's own model held up: the vanilla shield_blocking poses. */
	private static JsonObject blockingModel(Identifier parent) {
		JsonObject model = new JsonObject();
		model.addProperty("parent", parent.toString());
		JsonObject display = new JsonObject();
		display.add("thirdperson_righthand", FallenLordItemModels.transform(new double[] {45, 155, 0}, new double[] {-3.49, 11, -2}, 1));
		display.add("thirdperson_lefthand", FallenLordItemModels.transform(new double[] {45, 155, 0}, new double[] {11.51, 7, 2.5}, 1));
		display.add("firstperson_righthand", FallenLordItemModels.transform(new double[] {0, 180, -5}, new double[] {-15, 3.25, -11}, 1.25));
		display.add("firstperson_lefthand", FallenLordItemModels.transform(new double[] {0, 180, -5}, new double[] {5, 5, -11}, 1.25));
		display.add("gui", FallenLordItemModels.transform(new double[] {15, -25, -5}, new double[] {2, 3, 0}, 0.65));
		model.add("display", display);
		return model;
	}
}
