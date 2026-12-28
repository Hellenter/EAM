package io.github.hellenter.eam.world.farming;

import io.github.hellenter.eam.Eam;
import io.github.hellenter.eam.content.EamItems;
import io.github.hellenter.eam.content.EamParticles;
import io.github.hellenter.eam.content.farming.WitheredCropBlock;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

import org.jspecify.annotations.Nullable;

/**
 * Crops short of light or water wither, and withered ones left so die; bone meal or manure revives them. Grown-up
 * livestock now and then drop manure. Numbers are in {@code data/eam/farming/growth.json}.
 */
public final class WitheringModule {
	/** Animals that drop manure when grown up. */
	public static final TagKey<EntityType<?>> MANURE_ANIMALS = TagKey.create(Registries.ENTITY_TYPE, Eam.id("manure_animals"));
	/** How often the manure drop is rolled for every animal, in ticks. */
	private static final int MANURE_CHECK_PERIOD = 100;

	private static boolean withering;

	private WitheringModule() {
	}

	public static void initWithering() {
		withering = true;
	}

	public static void initManure() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.getGameTime() % MANURE_CHECK_PERIOD == 0) dropManure(level);
		});
	}

	/**
	 * A crop's random tick: it may wither if short of light or water. True if it withered, and then it does not grow
	 * this tick.
	 */
	public static boolean tryWither(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (!withering) return false;
		WitheredCropBlock withered = WitheredCropBlock.of(state.getBlock());
		if (withered == null || !isStressed(level, pos) || random.nextDouble() >= FarmingModule.settings().witherChance()) return false;
		level.setBlock(pos, withered.witheredFrom(state), Block.UPDATE_ALL);
		level.playSound(null, pos, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 0.5F, 0.6F);
		return true;
	}

	/** A withered crop's random tick: still short of light or water, it may die. */
	public static void witheredTick(ServerLevel level, BlockPos pos, RandomSource random) {
		if (!withering || !isStressed(level, pos) || random.nextDouble() >= FarmingModule.settings().deathChance()) return;
		level.removeBlock(pos, false);
		level.playSound(null, pos, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 0.6F, 0.5F);
		level.sendParticles(EamParticles.MANURE_CRUMB, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 6, 0.25, 0.1, 0.25, 0.04);
	}

	/** Bone meal or manure on a withered crop: it comes back to life at the age it withered at. */
	public static void revive(ServerLevel level, BlockPos pos, BlockState state) {
		if (!(state.getBlock() instanceof WitheredCropBlock withered)) return;
		level.setBlock(pos, withered.revived(state), Block.UPDATE_ALL);
		level.sendParticles(EamParticles.REVIVE_LEAF, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 8, 0.3, 0.15, 0.3, 0.02);
	}

	/**
	 * Manure spread on the plant at {@code pos}: works like bone meal (the crop's growth boost, or a withered crop's
	 * revival). True if it was used.
	 */
	public static boolean spreadManure(Level level, BlockPos pos, ItemStack stack, @Nullable Player player) {
		if (!BoneMealItem.growCrop(stack, level, pos)) return false;
		if (level instanceof ServerLevel server) {
			stack.causeUseVibration(player, GameEvent.ITEM_INTERACT_FINISH);
			server.playSound(null, pos, SoundEvents.MUD_PLACE, SoundSource.BLOCKS, 0.8F, 1.2F);
			server.sendParticles(EamParticles.MANURE_CRUMB, pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, 8, 0.3, 0.05, 0.3, 0.03);
		}
		return true;
	}

	private static boolean isStressed(ServerLevel level, BlockPos pos) {
		BlockState soil = level.getBlockState(pos.below());
		int moisture = soil.getValueOrElse(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE);
		return FarmingLogic.isStressed(level.getRawBrightness(pos, 0), moisture, FarmingModule.settings().witherMinLight());
	}

	private static void dropManure(ServerLevel level) {
		double chance = FarmingLogic.chancePerCheck(MANURE_CHECK_PERIOD, FarmingModule.settings().manureInterval());
		for (Entity entity : level.getAllEntities()) {
			if (!(entity instanceof Animal animal) || animal.isBaby() || !animal.isAlive() || !animal.is(MANURE_ANIMALS)) continue;
			if (animal.getRandom().nextDouble() >= chance) continue;
			animal.spawnAtLocation(level, new ItemStack(EamItems.MANURE));
			animal.playSound(SoundEvents.MUD_PLACE, 0.6F, 0.8F + animal.getRandom().nextFloat() * 0.2F);
		}
	}
}
