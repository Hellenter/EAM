package io.github.hellenter.eam.client.mixin.survival.cold;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import io.github.hellenter.eam.client.survival.cold.FrostOverlay;

import net.minecraft.client.gui.Hud;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Hud.class)
abstract class FrostOverlayMixin {
	/** The frost creeping over the screen is fainter, so the cold caves stay visible through it. */
	@ModifyExpressionValue(method = "extractCameraOverlays",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getPercentFrozen()F"))
	private float eam$frostAlpha(float original) {
		return FrostOverlay.alpha(original);
	}
}
