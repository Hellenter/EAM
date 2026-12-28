package io.github.hellenter.eam.world.weather;

import io.github.hellenter.eam.Eam;

import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.Map;

/** Reads {@code data/eam/events/underworld_weather.json} on every datapack (re)load. */
final class UnderworldWeatherSettingsLoader extends SimpleJsonResourceReloadListener<UnderworldWeatherSettings> {
	static final Identifier ID = Eam.id("underworld_weather_settings");
	static final Identifier SETTINGS = Eam.id("underworld_weather");

	UnderworldWeatherSettingsLoader() {
		super(UnderworldWeatherSettings.CODEC, FileToIdConverter.json("events"));
	}

	@Override
	protected void apply(Map<Identifier, UnderworldWeatherSettings> files, ResourceManager manager, ProfilerFiller profiler) {
		UnderworldWeatherModule.setSettings(files.getOrDefault(SETTINGS, UnderworldWeatherSettings.DEFAULT));
	}
}
