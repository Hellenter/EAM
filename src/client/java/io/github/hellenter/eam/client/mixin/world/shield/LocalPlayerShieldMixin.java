package io.github.hellenter.eam.client.mixin.world.shield;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import io.github.hellenter.eam.world.shield.ShieldLogic;

import net.minecraft.client.player.LocalPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Onslaught: the player walks faster behind a raised shield. Movement is the client's, so the speed is applied here. */
@Mixin(LocalPlayer.class)
abstract class LocalPlayerShieldMixin {
	@ModifyReturnValue(method = "itemUseSpeedMultiplier", at = @At("RETURN"))
	private float eam$onslaught(float speed) {
		LocalPlayer self = (LocalPlayer) (Object) this;
		return ShieldLogic.useSpeed(self.getUseItem(), speed, self.getRandom());
	}
}
