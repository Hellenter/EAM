package io.github.hellenter.eam.mixin.world.smelting;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import io.github.hellenter.eam.world.smelting.FurnaceHeatModule;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

/**
 * Furnace heat: a furnace finds no recipe for an input it is not hot enough for (mithril, netherite), and the blast
 * furnace upgrades cook cooler inputs faster.
 */
@Mixin(AbstractFurnaceBlockEntity.class)
abstract class AbstractFurnaceBlockEntityMixin {
	@WrapOperation(method = "serverTick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/crafting/RecipeManager$CachedCheck;getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/server/level/ServerLevel;)Ljava/util/Optional;"))
	private static Optional<RecipeHolder<?>> eam$hotEnough(RecipeManager.CachedCheck<?, ?> check, RecipeInput input,
			ServerLevel level, Operation<Optional<RecipeHolder<?>>> original, ServerLevel tickLevel, BlockPos pos, BlockState state,
			AbstractFurnaceBlockEntity furnace) {
		return FurnaceHeatModule.mayCook(furnace, input.getItem(0)) ? original.call(check, input, level) : Optional.empty();
	}

	@ModifyReturnValue(method = "getTotalCookTime(Lnet/minecraft/world/item/crafting/RecipeHolder;Lnet/minecraft/world/level/block/entity/AbstractFurnaceBlockEntity;)I",
			at = @At("RETURN"))
	private static int eam$hotterIsFaster(int original, RecipeHolder<? extends AbstractCookingRecipe> recipe, AbstractFurnaceBlockEntity furnace) {
		return FurnaceHeatModule.cookTime(furnace, original);
	}
}
