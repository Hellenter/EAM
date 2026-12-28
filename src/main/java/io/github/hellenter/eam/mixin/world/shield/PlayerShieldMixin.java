package io.github.hellenter.eam.mixin.world.shield;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import io.github.hellenter.eam.world.shield.ShieldRepulse;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Tells Repulse who knocked a player's shield out with an axe. */
@Mixin(Player.class)
abstract class PlayerShieldMixin {
	@WrapOperation(method = "blockUsingItem", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/component/BlocksAttacks;disable(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;FLnet/minecraft/world/item/ItemStack;)V"))
	private void eam$rememberDisabler(BlocksAttacks self, ServerLevel level, LivingEntity user, float seconds, ItemStack shield,
			Operation<Void> original, @Local(argsOnly = true) LivingEntity attacker) {
		ShieldRepulse.disabledBy(attacker, () -> original.call(self, level, user, seconds, shield));
	}
}
