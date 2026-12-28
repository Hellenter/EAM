package io.github.hellenter.eam.mixin.world.shield;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import io.github.hellenter.eam.world.shield.ShieldLogic;
import io.github.hellenter.eam.world.shield.ShieldRepulse;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Every way a shield gets disabled (axes, our mobs and bosses) goes through {@code BlocksAttacks.disable}; every
 * blocked hit wears the shield in {@code hurtBlockingItem}.
 */
@Mixin(BlocksAttacks.class)
abstract class BlocksAttacksMixin {
	@WrapOperation(method = "disable", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/component/BlocksAttacks;disableBlockingForTicks(F)I"))
	private int eam$shortenDisable(BlocksAttacks self, float baseSeconds, Operation<Integer> original,
			@Local(argsOnly = true) ServerLevel level, @Local(argsOnly = true) LivingEntity user,
			@Local(argsOnly = true) ItemStack blockingWith) {
		int ticks = original.call(self, ShieldLogic.disableSeconds(blockingWith, baseSeconds, level.getRandom()));
		if (ticks > 0) {
			ShieldRepulse.onKnockedOut(level, user, blockingWith);
		}
		return ticks;
	}

	@ModifyExpressionValue(method = "hurtBlockingItem", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/component/BlocksAttacks$ItemDamageFunction;apply(F)I"))
	private int eam$absorb(int wear, @Local(argsOnly = true) ItemStack item, @Local(argsOnly = true) LivingEntity user,
			@Local(argsOnly = true) float damage) {
		return ShieldLogic.blockWear(item, user, damage, wear);
	}
}
