package io.github.hellenter.eam.world.weather;

import io.github.hellenter.eam.Eam;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Tells a client which underworld weather is on, so it can draw it where the player stands. Sent on join and whenever
 * an ice storm or the murk starts or ends.
 */
public record UnderworldWeatherPayload(boolean iceStorm, boolean murk) implements CustomPacketPayload {
	public static final Type<UnderworldWeatherPayload> TYPE = new Type<>(Eam.id("underworld_weather"));
	public static final StreamCodec<RegistryFriendlyByteBuf, UnderworldWeatherPayload> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL, UnderworldWeatherPayload::iceStorm,
			ByteBufCodecs.BOOL, UnderworldWeatherPayload::murk,
			UnderworldWeatherPayload::new);

	@Override
	public Type<UnderworldWeatherPayload> type() {
		return TYPE;
	}
}
