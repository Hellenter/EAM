package io.github.hellenter.eam.client.mixin.world.weather;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;

import io.github.hellenter.eam.client.world.weather.UnderworldWeatherFx;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FogRenderer.class)
abstract class WeatherFogMixin {
	/** Underworld weather closes in and tints the fog. */
	@ModifyReturnValue(method = "setupFog", at = @At("RETURN"))
	private FogData eam$underworldWeather(FogData fog, @Local(argsOnly = true) Camera camera) {
		return UnderworldWeatherFx.applyFog(fog, camera);
	}
}
