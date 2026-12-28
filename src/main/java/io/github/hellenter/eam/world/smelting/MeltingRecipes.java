package io.github.hellenter.eam.world.smelting;

import io.github.hellenter.eam.Eam;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;

/**
 * Melting metal armor back into nuggets: blasting and smelting recipes whose result count drops with the input's wear,
 * from the result's count for a new piece to {@code worn_count} for a nearly broken one ({@link MeltingLogic}). Which
 * furnace is hot enough is the input's heat tag, as for ores ({@link FurnaceHeatModule}). Recipes:
 * {@code data/eam/recipe/melting/}.
 */
public final class MeltingRecipes {
	private MeltingRecipes() {
	}

	/** The serializers must be known even with modules off, or the recipe files fail to parse. */
	public static void register() {
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Eam.id("blast_melting"), Blast.SERIALIZER);
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Eam.id("melting"), Furnace.SERIALIZER);
	}

	/** Nuggets from melting {@code input}: {@code result} for a new piece, down to {@code worn} for a worn-out one. */
	static ItemStack melt(ItemStackTemplate result, int worn, SingleRecipeInput input) {
		ItemStack piece = input.item();
		ItemStack nuggets = result.create();
		nuggets.setCount(MeltingLogic.yield(result.count(), worn, piece.getDamageValue(), piece.getMaxDamage()));
		return nuggets;
	}

	private interface Factory<T> {
		T create(Recipe.CommonInfo commonInfo, AbstractCookingRecipe.CookingBookInfo bookInfo, Ingredient ingredient,
				ItemStackTemplate result, float experience, int cookingTime, int worn);
	}

	private interface Melting {
		Recipe.CommonInfo commonInfo();

		AbstractCookingRecipe.CookingBookInfo bookInfo();

		Ingredient ingredient();

		ItemStackTemplate template();

		float xp();

		int ticks();

		int worn();
	}

	private static <T extends Melting> MapCodec<T> mapCodec(Factory<T> factory) {
		return RecordCodecBuilder.mapCodec(i -> i.group(
				Recipe.CommonInfo.MAP_CODEC.forGetter(Melting::commonInfo),
				AbstractCookingRecipe.CookingBookInfo.MAP_CODEC.forGetter(Melting::bookInfo),
				Ingredient.CODEC.fieldOf("ingredient").forGetter(Melting::ingredient),
				ItemStackTemplate.CODEC.fieldOf("result").forGetter(Melting::template),
				Codec.FLOAT.optionalFieldOf("experience", 0.0F).forGetter(Melting::xp),
				Codec.INT.fieldOf("cookingtime").forGetter(Melting::ticks),
				Codec.INT.fieldOf("worn_count").forGetter(Melting::worn)
		).apply(i, factory::create));
	}

	private static <T extends Melting> StreamCodec<RegistryFriendlyByteBuf, T> streamCodec(Factory<T> factory) {
		return StreamCodec.composite(
				Recipe.CommonInfo.STREAM_CODEC, Melting::commonInfo,
				AbstractCookingRecipe.CookingBookInfo.STREAM_CODEC, Melting::bookInfo,
				Ingredient.CONTENTS_STREAM_CODEC, Melting::ingredient,
				ItemStackTemplate.STREAM_CODEC, Melting::template,
				ByteBufCodecs.FLOAT, Melting::xp,
				ByteBufCodecs.INT, Melting::ticks,
				ByteBufCodecs.VAR_INT, Melting::worn,
				factory::create);
	}

	/** Melting in the blast furnace and its upgrades. */
	public static class Blast extends BlastingRecipe implements Melting {
		public static final MapCodec<Blast> MAP_CODEC = mapCodec(Blast::new);
		public static final StreamCodec<RegistryFriendlyByteBuf, Blast> STREAM_CODEC = streamCodec(Blast::new);
		public static final RecipeSerializer<Blast> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

		private final int worn;

		public Blast(Recipe.CommonInfo commonInfo, AbstractCookingRecipe.CookingBookInfo bookInfo, Ingredient ingredient,
				ItemStackTemplate result, float experience, int cookingTime, int worn) {
			super(commonInfo, bookInfo, ingredient, result, experience, cookingTime);
			this.worn = worn;
		}

		@Override
		public ItemStack assemble(SingleRecipeInput input) {
			return melt(result(), worn, input);
		}

		@Override
		@SuppressWarnings("unchecked")
		public RecipeSerializer<BlastingRecipe> getSerializer() {
			return (RecipeSerializer<BlastingRecipe>) (RecipeSerializer<?>) SERIALIZER;
		}

		@Override
		public Recipe.CommonInfo commonInfo() {
			return commonInfo;
		}

		@Override
		public AbstractCookingRecipe.CookingBookInfo bookInfo() {
			return bookInfo;
		}

		@Override
		public Ingredient ingredient() {
			return input();
		}

		@Override
		public ItemStackTemplate template() {
			return result();
		}

		@Override
		public float xp() {
			return experience();
		}

		@Override
		public int ticks() {
			return cookingTime();
		}

		@Override
		public int worn() {
			return worn;
		}
	}

	/** Melting in the plain furnace, for metals it melts: copper, silver, gold. */
	public static class Furnace extends SmeltingRecipe implements Melting {
		public static final MapCodec<Furnace> MAP_CODEC = mapCodec(Furnace::new);
		public static final StreamCodec<RegistryFriendlyByteBuf, Furnace> STREAM_CODEC = streamCodec(Furnace::new);
		public static final RecipeSerializer<Furnace> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

		private final int worn;

		public Furnace(Recipe.CommonInfo commonInfo, AbstractCookingRecipe.CookingBookInfo bookInfo, Ingredient ingredient,
				ItemStackTemplate result, float experience, int cookingTime, int worn) {
			super(commonInfo, bookInfo, ingredient, result, experience, cookingTime);
			this.worn = worn;
		}

		@Override
		public ItemStack assemble(SingleRecipeInput input) {
			return melt(result(), worn, input);
		}

		@Override
		@SuppressWarnings("unchecked")
		public RecipeSerializer<SmeltingRecipe> getSerializer() {
			return (RecipeSerializer<SmeltingRecipe>) (RecipeSerializer<?>) SERIALIZER;
		}

		@Override
		public Recipe.CommonInfo commonInfo() {
			return commonInfo;
		}

		@Override
		public AbstractCookingRecipe.CookingBookInfo bookInfo() {
			return bookInfo;
		}

		@Override
		public Ingredient ingredient() {
			return input();
		}

		@Override
		public ItemStackTemplate template() {
			return result();
		}

		@Override
		public float xp() {
			return experience();
		}

		@Override
		public int ticks() {
			return cookingTime();
		}

		@Override
		public int worn() {
			return worn;
		}
	}
}
