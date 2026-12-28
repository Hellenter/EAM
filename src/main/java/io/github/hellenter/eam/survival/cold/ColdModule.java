package io.github.hellenter.eam.survival.cold;

import com.mojang.serialization.Codec;

import io.github.hellenter.eam.Eam;
import io.github.hellenter.eam.dimension.UnderworldDimension;
import io.github.hellenter.eam.world.weather.UnderworldWeatherModule;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Cold of the underworld ice caves. In a cold biome (by id in {@code data/eam/survival/cold.json}) a player slowly
 * chills: frost creeps over the screen and slows the step as in powder snow, and once frozen through the frost hurts.
 * Each piece of warm clothing ({@code eam:warm_clothing}, leather by default) keeps a quarter of the ice caves' cold
 * off; an ice storm brings more cold than a full set keeps off. A lit fire, campfire, lava or other heat source
 * ({@code eam:warming_heat_sources}) close by warms the player up fast.
 */
public final class ColdModule {
	public static final TagKey<Item> WARM_CLOTHING = TagKey.create(Registries.ITEM, Eam.id("warm_clothing"));
	/** Blocks that warm a player nearby; one with a {@code lit} property only while lit. */
	public static final TagKey<Block> HEAT_SOURCES = TagKey.create(Registries.BLOCK, Eam.id("warming_heat_sources"));

	/** Chill points; reset on death. Not synced: the client sees it as vanilla frozen ticks. */
	public static final AttachmentType<Float> CHILL = AttachmentRegistry.create(Eam.id("chill"),
			builder -> builder.persistent(Codec.FLOAT));

	private static final int SECOND = 20;

	private static volatile ColdSettings settings = ColdSettings.DEFAULT;

	private ColdModule() {
	}

	/** Settings load whatever the config says. */
	public static void register() {
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(ColdSettingsLoader.ID, new ColdSettingsLoader());
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(ColdModule::tick);
	}

	static void setSettings(ColdSettings value) {
		settings = value;
	}

	private static void tick(MinecraftServer server) {
		boolean second = server.getTickCount() % SECOND == 0;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			float chill = player.getAttachedOrElse(CHILL, 0.0F);
			if (second && (chill > 0.0F || UnderworldDimension.is(player.level()))) {
				chill = updateChill(player, chill);
			}
			if (chill > 0.0F) {
				applyChill(player, chill);
			}
		}
	}

	private static float updateChill(ServerPlayer player, float chill) {
		ColdSettings settings = ColdModule.settings;
		float next;
		if (player.isCreative() || player.isSpectator() || !player.isAlive()) {
			next = 0.0F;
		} else {
			ServerLevel level = player.level();
			BlockPos pos = player.blockPosition();
			float biomeCold = UnderworldDimension.is(level) ? biomeCold(settings, level, pos) : 0.0F;
			boolean nearHeat = biomeCold > 0.0F && nearHeat(level, pos, settings.heatRadius());
			float change = ColdLogic.change(settings, biomeCold, UnderworldWeatherModule.iceStormAt(level, pos), warmPieces(player), nearHeat);
			next = ColdLogic.chillAfter(settings, chill, change);
		}
		if (next != chill) {
			if (next <= 0.0F) {
				player.removeAttached(CHILL);
			} else {
				player.setAttached(CHILL, next);
			}
		}
		return next;
	}

	/** Holds the vanilla frozen ticks at the chill's level (vanilla thaws them by 2 a tick) and hurts a frozen player. */
	private static void applyChill(ServerPlayer player, float chill) {
		ColdSettings settings = ColdModule.settings;
		int frozen = ColdLogic.frozenTicks(settings, chill, player.getTicksRequiredToFreeze());
		if (player.getTicksFrozen() < frozen) {
			player.setTicksFrozen(frozen);
		}
		// Vanilla hurts a frozen player only while nothing freeze-proof is worn; a storm freezes through leather too.
		if (ColdLogic.frozenThrough(settings, chill) && !player.canFreeze() && !player.isSpectator()
				&& player.tickCount % settings.damageInterval() == 0) {
			player.hurtServer(player.level(), player.damageSources().freeze(), settings.damage());
		}
	}

	private static float biomeCold(ColdSettings settings, ServerLevel level, BlockPos pos) {
		return level.getBiome(pos).unwrapKey()
				.map(key -> settings.biomeCold().getOrDefault(key.identifier().toString(), 0.0F))
				.orElse(0.0F);
	}

	private static int warmPieces(ServerPlayer player) {
		int pieces = 0;
		for (EquipmentSlot slot : EquipmentSlotGroup.ARMOR) {
			if (player.getItemBySlot(slot).is(WARM_CLOTHING)) {
				pieces++;
			}
		}
		return pieces;
	}

	private static boolean nearHeat(ServerLevel level, BlockPos center, int radius) {
		int up = Math.max(1, radius / 2);
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -up, -radius), center.offset(radius, up, radius))) {
			BlockState state = level.getBlockState(pos);
			if (state.is(HEAT_SOURCES) && state.getValueOrElse(BlockStateProperties.LIT, true)) {
				return true;
			}
		}
		return false;
	}
}
