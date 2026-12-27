package io.github.hellenter.eam.client.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import io.github.hellenter.eam.Eam;
import io.github.hellenter.eam.content.EamBlocks;
import io.github.hellenter.eam.content.EamItems;
import io.github.hellenter.eam.content.feeder.FeederBlock;
import io.github.hellenter.eam.content.feeder.FeederLogic;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiPartGenerator;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Feeder models, drawn lying along X with the back wall on the north and turned or mirrored for the other ways: a
 * trough on legs with a tall back wall, a low front lip and end walls on the sides not joined to another feeder, and a
 * heap of feed that rises as it fills. A free end stands on two legs; where two feeders join, the one on the east
 * stands two legs right on the seam, so a trough of one has four legs and each further block adds two in the middle.
 * Multipart, so a joined row reads as one long trough. The wooden feeders are made of planks of their wood; the metal
 * one, of galvanized sheet on slimmer legs. All woods share the oak feeder's shapes and only change its textures.
 *
 * <p>No two boxes overlap or share a face plane facing the same way where they meet: such faces flicker.
 */
final class FeederModels {
	private static final String FEED = "eam:block/feeder_feed";

	/** Feed heap height per {@link FeederBlock#FILL} step, in pixels. */
	private static final double FEED_STEP = 1.5;
	private static final double FLOOR = 4.0;
	private static final double BACK_TOP = 15.0;
	private static final double FRONT_TOP = 9.0;
	/** Outer side of the back and front walls. */
	private static final double OUTER = 1.0;

	/**
	 * How one feeder is built.
	 *
	 * @param wall  thickness of the walls and the floor
	 * @param leg   thickness of a leg
	 * @param body  texture of the trough
	 * @param legs  texture of the legs
	 */
	private record Style(String name, Block block, Item item, double wall, double leg, String body, String legs) {
		double floorTop() {
			return FLOOR + wall;
		}

		double innerBack() {
			return OUTER + wall;
		}

		double innerFront() {
			return 16 - OUTER - wall;
		}
	}

	/**
	 * One wooden feeder: its block and item, the planks it is crafted from and the wood its textures are named after
	 * ({@code eam:block/<wood>_feeder_planks} and {@code _post}, recoloured from the oak ones).
	 */
	record Wood(String wood, Block block, Item item, Item planks) {
		String name() {
			return BuiltInRegistries.BLOCK.getKey(block).getPath();
		}
	}

	/** Every wooden feeder, oak first; the oak one is plain {@code feeder}. */
	static final List<Wood> WOODS = woods();

	private static List<Wood> woods() {
		List<Item> planks = List.of(Items.OAK_PLANKS, Items.SPRUCE_PLANKS, Items.BIRCH_PLANKS, Items.JUNGLE_PLANKS, Items.ACACIA_PLANKS,
				Items.DARK_OAK_PLANKS, Items.MANGROVE_PLANKS, Items.CHERRY_PLANKS, Items.PALE_OAK_PLANKS, Items.BAMBOO_PLANKS,
				Items.CRIMSON_PLANKS, Items.WARPED_PLANKS, Items.POPLAR_PLANKS);
		if (planks.size() != EamBlocks.WOODEN_FEEDERS.size()) throw new IllegalStateException("A wooden feeder without planks");
		List<Wood> woods = new ArrayList<>();
		for (int i = 0; i < planks.size(); i++) {
			String wood = BuiltInRegistries.ITEM.getKey(planks.get(i)).getPath().replace("_planks", "");
			woods.add(new Wood(wood, EamBlocks.WOODEN_FEEDERS.get(i), EamItems.WOODEN_FEEDERS.get(i), planks.get(i)));
		}
		return List.copyOf(woods);
	}

	private static final Style WOOD = new Style("feeder", EamBlocks.FEEDER, EamItems.FEEDER, 2, 3,
			"eam:block/oak_feeder_planks", "eam:block/oak_feeder_post");
	private static final Style METAL = new Style("metal_feeder", EamBlocks.METAL_FEEDER, EamItems.METAL_FEEDER, 1, 2,
			"eam:block/metal_feeder_trough", "eam:block/metal_feeder_bars");

	private FeederModels() {
	}

	static void generate(BlockModelGenerators generators) {
		for (Wood wood : WOODS) {
			if (wood.block == WOOD.block) {
				generate(generators, WOOD, WOOD);
			} else {
				Style style = new Style(wood.name(), wood.block, wood.item, WOOD.wall, WOOD.leg, "eam:block/" + wood.wood + "_feeder_planks",
						"eam:block/" + wood.wood + "_feeder_post");
				generate(generators, style, WOOD);
			}
		}
		generate(generators, METAL, METAL);
	}

	/**
	 * The block state and models of {@code style}. Its shapes are those of {@code shapes}: when that is another feeder, its
	 * models are children of the other's that only change the textures.
	 */
	private static void generate(BlockModelGenerators generators, Style style, Style shapes) {
		ModelSink sink = (suffix, elements) -> {
			Identifier id = id(style, suffix);
			generators.modelOutput.accept(id, () -> style == shapes ? model(style, elements.get()) : retextured(style, id(shapes, suffix)));
			return id;
		};
		MultiPartGenerator blockState = MultiPartGenerator.multiPart(style.block);
		Identifier body = sink.accept("_body", () -> bodyElements(shapes, false));
		Identifier bodyMirrored = sink.accept("_body_mirrored", () -> bodyElements(shapes, true));
		Identifier single = sink.accept("", () -> {
			JsonArray elements = bodyElements(shapes, false);
			elements.addAll(endElements(shapes, false, false));
			elements.addAll(endElements(shapes, true, false));
			return elements;
		});
		// Legs on the seam with the feeder to the west; the same both ways across, the legs stand under both long walls.
		Identifier seam = sink.accept("_seam", () -> seamLegs(shapes));
		for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
			blockState.with(BlockModelGenerators.condition().term(FeederBlock.AXIS, axis).term(FeederBlock.NEGATIVE, true), turned(seam, axis));
		}

		for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
			for (boolean backPositive : new boolean[] {false, true}) {
				// Turned a quarter, the north back wall of the X model ends up east: positive across a Z trough.
				boolean mirrored = backPositive == (axis == Direction.Axis.X);
				blockState.with(BlockModelGenerators.condition().term(FeederBlock.AXIS, axis).term(FeederBlock.BACK_POSITIVE, backPositive),
						turned(mirrored ? bodyMirrored : body, axis));
				for (boolean positive : new boolean[] {false, true}) {
					String suffix = "_end_" + (positive ? "positive" : "negative") + (mirrored ? "_mirrored" : "");
					Identifier end = axis == Direction.Axis.X ? sink.accept(suffix, () -> endElements(shapes, positive, mirrored)) : id(style, suffix);
					blockState.with(BlockModelGenerators.condition().term(FeederBlock.AXIS, axis).term(FeederBlock.BACK_POSITIVE, backPositive)
							.term(positive ? FeederBlock.POSITIVE : FeederBlock.NEGATIVE, false), turned(end, axis));
				}
			}
		}
		for (int fill = 1; fill <= FeederLogic.MAX_FILL; fill++) {
			for (boolean negative : new boolean[] {false, true}) {
				for (boolean positive : new boolean[] {false, true}) {
					double height = fill * FEED_STEP;
					// The feed looks the same in every wood: all wooden feeders use the oak one's.
					String suffix = "_feed_" + fill + (negative ? "_n" : "") + (positive ? "_p" : "");
					Identifier model = id(shapes, suffix);
					// Inside an end wall the feed stops at it; between joined feeders it runs on.
					double from = negative ? 0 : shapes.wall;
					double to = positive ? 16 : 16 - shapes.wall;
					if (style == shapes) generators.modelOutput.accept(model, () -> model(style, array(box(from, style.floorTop(), style.innerBack(), to,
							style.floorTop() + height, style.innerFront(), "#feed"))));
					for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
						blockState.with(BlockModelGenerators.condition().term(FeederBlock.AXIS, axis).term(FeederBlock.FILL, fill)
								.term(FeederBlock.NEGATIVE, negative).term(FeederBlock.POSITIVE, positive), turned(model, axis));
					}
				}
			}
		}
		generators.blockStateOutput.accept(blockState);
		generators.registerSimpleItemModel(style.item, single);
	}

	/** Puts a model of a feeder, built of the given elements, under the feeder's name and {@code suffix}. */
	@FunctionalInterface
	private interface ModelSink {
		Identifier accept(String suffix, Supplier<JsonArray> elements);
	}

	private static Identifier id(Style style, String suffix) {
		return Eam.id("block/" + style.name + suffix);
	}

	/** A child of {@code parent} with {@code style}'s textures. */
	private static JsonObject retextured(Style style, Identifier parent) {
		JsonObject model = new JsonObject();
		model.addProperty("parent", parent.toString());
		model.add("textures", textures(style));
		return model;
	}

	/** Lying along Z is the X model turned a quarter clockwise, which takes its west end north. */
	private static MultiVariant turned(Identifier model, Direction.Axis axis) {
		MultiVariant variant = BlockModelGenerators.plainVariant(model);
		return axis == Direction.Axis.Z ? variant.with(BlockModelGenerators.Y_ROT_90) : variant;
	}

	/**
	 * The floor, the tall back wall and the low front lip, with the back wall on the north, or on the south when
	 * {@code mirrored}. The floor lies between the walls rather than under them.
	 */
	private static JsonArray bodyElements(Style style, boolean mirrored) {
		JsonArray elements = new JsonArray();
		elements.add(box(0, FLOOR, style.innerBack(), 16, style.floorTop(), style.innerFront(), "#body", mirrored));
		elements.add(box(0, FLOOR, OUTER, 16, BACK_TOP, style.innerBack(), "#body", mirrored));
		elements.add(box(0, FLOOR, style.innerFront(), 16, FRONT_TOP, 16 - OUTER, "#body", mirrored));
		return elements;
	}

	/**
	 * The end wall at the west ({@code positive} false) or east end, between the long walls above the floor, stepping
	 * down from the back wall to the front lip, mirrored like the body, and the two legs under that end.
	 */
	private static JsonArray endElements(Style style, boolean positive, boolean mirrored) {
		double from = positive ? 16 - style.wall : 0;
		double to = from + style.wall;
		double middle = 8.0;
		JsonArray elements = new JsonArray();
		elements.add(box(from, style.floorTop(), style.innerBack(), to, BACK_TOP - 2, middle, "#body", mirrored));
		elements.add(box(from, style.floorTop(), middle, to, FRONT_TOP + 1, style.innerFront(), "#body", mirrored));
		elements.addAll(legs(style, positive ? 16 - 1 - style.leg : 1));
		return elements;
	}

	/**
	 * Two legs centred on the west edge, half in the block to the west: the middle legs of a joined trough. Their
	 * textures are mapped as if they stood in the middle of the block, since a face outside the block has no texture of
	 * its own there.
	 */
	private static JsonArray seamLegs(Style style) {
		JsonArray elements = new JsonArray();
		for (JsonElement element : legs(style, -style.leg / 2)) {
			JsonObject leg = element.getAsJsonObject();
			JsonArray from = leg.getAsJsonArray("from");
			JsonArray to = leg.getAsJsonArray("to");
			double[] uvFrom = {from.get(0).getAsDouble() + 8, from.get(1).getAsDouble(), from.get(2).getAsDouble()};
			double[] uvTo = {to.get(0).getAsDouble() + 8, to.get(1).getAsDouble(), to.get(2).getAsDouble()};
			for (Direction direction : Direction.values()) {
				leg.getAsJsonObject("faces").getAsJsonObject(direction.getSerializedName()).add("uv", uv(direction, uvFrom, uvTo));
			}
			elements.add(leg);
		}
		return elements;
	}

	/** The texture area vanilla maps a face of the box {@code from}-{@code to} to when the model gives none. */
	private static JsonArray uv(Direction direction, double[] from, double[] to) {
		double[] uv = switch (direction) {
			case DOWN -> new double[] {from[0], 16 - to[2], to[0], 16 - from[2]};
			case UP -> new double[] {from[0], from[2], to[0], to[2]};
			case NORTH -> new double[] {16 - to[0], 16 - to[1], 16 - from[0], 16 - from[1]};
			case SOUTH -> new double[] {from[0], 16 - to[1], to[0], 16 - from[1]};
			case WEST -> new double[] {from[2], 16 - to[1], to[2], 16 - from[1]};
			case EAST -> new double[] {16 - to[2], 16 - to[1], 16 - from[2], 16 - from[1]};
		};
		JsonArray array = new JsonArray();
		for (double value : uv) array.add(value);
		return array;
	}

	/** Two legs under the back and front walls, from {@code x} along the trough. */
	private static JsonArray legs(Style style, double x) {
		JsonArray elements = new JsonArray();
		elements.add(box(x, 0, OUTER, x + style.leg, FLOOR, OUTER + style.leg, "#legs"));
		elements.add(box(x, 0, 16 - OUTER - style.leg, x + style.leg, FLOOR, 16 - OUTER, "#legs"));
		return elements;
	}

	private static JsonObject textures(Style style) {
		JsonObject textures = new JsonObject();
		textures.addProperty("particle", style.body);
		textures.addProperty("body", style.body);
		textures.addProperty("legs", style.legs);
		textures.addProperty("feed", FEED);
		return textures;
	}

	private static JsonObject model(Style style, JsonArray elements) {
		JsonObject model = new JsonObject();
		model.addProperty("parent", "minecraft:block/block");
		model.add("textures", textures(style));
		model.add("elements", elements);
		return model;
	}

	private static JsonArray array(JsonObject element) {
		JsonArray elements = new JsonArray();
		elements.add(element);
		return elements;
	}

	/** A box, with its Z range mirrored across the middle of the block when {@code mirrored}. */
	private static JsonObject box(double x1, double y1, double z1, double x2, double y2, double z2, String texture, boolean mirrored) {
		return mirrored ? box(x1, y1, 16 - z2, x2, y2, 16 - z1, texture) : box(x1, y1, z1, x2, y2, z2, texture);
	}

	static JsonObject box(double x1, double y1, double z1, double x2, double y2, double z2, String texture) {
		JsonObject faces = new JsonObject();
		for (Direction direction : Direction.values()) {
			JsonObject face = new JsonObject();
			face.addProperty("texture", texture);
			faces.add(direction.getSerializedName(), face);
		}
		JsonObject element = new JsonObject();
		element.add("from", vector(x1, y1, z1));
		element.add("to", vector(x2, y2, z2));
		element.add("faces", faces);
		return element;
	}

	static JsonArray vector(double x, double y, double z) {
		JsonArray vector = new JsonArray();
		vector.add(x);
		vector.add(y);
		vector.add(z);
		return vector;
	}
}
