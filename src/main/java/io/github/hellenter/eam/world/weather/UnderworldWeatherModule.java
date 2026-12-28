package io.github.hellenter.eam.world.weather;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.hellenter.eam.Eam;
import io.github.hellenter.eam.dimension.UnderworldDimension;
import io.github.hellenter.eam.world.weather.UnderworldWeatherLogic.Phase;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/**
 * Weather of the underworld. Ice storms sweep the ice and frozen caves: snow blows sideways, the view closes in and
 * the cold bites twice as hard. The murk settles over the stone wastes, mushroom forest and lake caves: a thick haze of
 * dust, spores or damp mist. Each comes and goes on its own clock, saved on the underworld; the biomes are the tags
 * {@code eam:ice_storm_biomes} and {@code eam:murk_biomes}, the times are in {@code data/eam/events/underworld_weather.json}.
 * Clients draw it themselves from what {@link UnderworldWeatherPayload} tells them. Ops use
 * {@code /eam weather [ice_storm|murk] [start|stop]}.
 */
public final class UnderworldWeatherModule {
	public static final TagKey<Biome> ICE_STORM_BIOMES = TagKey.create(Registries.BIOME, Eam.id("ice_storm_biomes"));
	public static final TagKey<Biome> MURK_BIOMES = TagKey.create(Registries.BIOME, Eam.id("murk_biomes"));

	/** Both clocks, stored on the underworld level. */
	public record State(Phase iceStorm, Phase murk) {
		static final State NONE = new State(Phase.UNROLLED, Phase.UNROLLED);
		private static final Codec<Phase> PHASE = RecordCodecBuilder.create(instance -> instance.group(
				Codec.BOOL.fieldOf("active").forGetter(Phase::active),
				Codec.INT.fieldOf("seconds_left").forGetter(Phase::secondsLeft)
		).apply(instance, Phase::new));
		static final Codec<State> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				PHASE.optionalFieldOf("ice_storm", Phase.UNROLLED).forGetter(State::iceStorm),
				PHASE.optionalFieldOf("murk", Phase.UNROLLED).forGetter(State::murk)
		).apply(instance, State::new));
	}

	public static final AttachmentType<State> STATE = AttachmentRegistry.create(Eam.id("underworld_weather"),
			builder -> builder.persistent(State.CODEC));

	private static final int SECOND = 20;

	private static volatile UnderworldWeatherSettings settings = UnderworldWeatherSettings.DEFAULT;
	private static boolean enabled;
	private static volatile boolean iceStorm;
	private static volatile boolean murk;

	private UnderworldWeatherModule() {
	}

	/** The payload and settings exist whatever the config says, so client and server always match. */
	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(UnderworldWeatherPayload.TYPE, UnderworldWeatherPayload.STREAM_CODEC);
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(UnderworldWeatherSettingsLoader.ID, new UnderworldWeatherSettingsLoader());
	}

	public static void init() {
		enabled = true;
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % SECOND == 0) {
				update(server);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			iceStorm = false;
			murk = false;
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sync(handler.player));
		CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> registerCommand(dispatcher));
	}

	static void setSettings(UnderworldWeatherSettings value) {
		settings = value;
	}

	private static void update(MinecraftServer server) {
		ServerLevel level = server.getLevel(UnderworldDimension.LEVEL);
		if (level == null) {
			return;
		}
		State state = level.getAttachedOrElse(STATE, State.NONE);
		State next = new State(UnderworldWeatherLogic.step(state.iceStorm(), settings.iceStorm(), level.getRandom()::nextInt),
				UnderworldWeatherLogic.step(state.murk(), settings.murk(), level.getRandom()::nextInt));
		level.setAttached(STATE, next);
		publish(server, next);
	}

	private static void publish(MinecraftServer server, State state) {
		boolean storm = state.iceStorm().active();
		boolean haze = state.murk().active();
		if (storm == iceStorm && haze == murk) {
			return;
		}
		iceStorm = storm;
		murk = haze;
		Eam.LOGGER.info("Underworld weather: ice storm {}, murk {}", storm, haze);
		server.getPlayerList().getPlayers().forEach(UnderworldWeatherModule::sync);
	}

	private static void sync(ServerPlayer player) {
		if (ServerPlayNetworking.canSend(player, UnderworldWeatherPayload.TYPE)) {
			ServerPlayNetworking.send(player, new UnderworldWeatherPayload(iceStorm, murk));
		}
	}

	/** True while an ice storm blows at {@code pos}: the storm is up and the spot is in an ice storm biome. */
	public static boolean iceStormAt(Level level, BlockPos pos) {
		return enabled && iceStorm && UnderworldDimension.is(level) && level.getBiome(pos).is(ICE_STORM_BIOMES);
	}

	/** True while the murk hangs at {@code pos}. */
	public static boolean murkAt(Level level, BlockPos pos) {
		return enabled && murk && UnderworldDimension.is(level) && level.getBiome(pos).is(MURK_BIOMES);
	}

	// --- Command ---

	private static void registerCommand(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal(Eam.MOD_ID)
				.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
				.then(Commands.literal("weather")
						.executes(context -> status(context.getSource()))
						.then(Commands.literal("ice_storm")
								.then(Commands.literal("start").executes(context -> set(context.getSource(), true, true)))
								.then(Commands.literal("stop").executes(context -> set(context.getSource(), true, false))))
						.then(Commands.literal("murk")
								.then(Commands.literal("start").executes(context -> set(context.getSource(), false, true)))
								.then(Commands.literal("stop").executes(context -> set(context.getSource(), false, false))))));
	}

	private static int set(CommandSourceStack source, boolean storm, boolean start) {
		MinecraftServer server = source.getServer();
		ServerLevel level = server.getLevel(UnderworldDimension.LEVEL);
		if (level == null) {
			return 0;
		}
		State state = level.getAttachedOrElse(STATE, State.NONE);
		State next = storm
				? new State(UnderworldWeatherLogic.start(start, settings.iceStorm(), level.getRandom()::nextInt), state.murk())
				: new State(state.iceStorm(), UnderworldWeatherLogic.start(start, settings.murk(), level.getRandom()::nextInt));
		level.setAttached(STATE, next);
		publish(server, next);
		return status(source);
	}

	private static int status(CommandSourceStack source) {
		ServerLevel level = source.getServer().getLevel(UnderworldDimension.LEVEL);
		State state = level == null ? State.NONE : level.getAttachedOrElse(STATE, State.NONE);
		source.sendSuccess(() -> Component.translatable("commands.eam.underworld_weather.status",
				phase(state.iceStorm()), phase(state.murk())), false);
		return 1;
	}

	private static Component phase(Phase phase) {
		int seconds = Math.max(0, phase.secondsLeft());
		return Component.translatable(phase.active() ? "commands.eam.underworld_weather.on" : "commands.eam.underworld_weather.off",
				seconds / 60, seconds % 60);
	}
}
