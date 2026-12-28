package io.github.hellenter.eam.content.furnace;

import io.github.hellenter.eam.content.EamBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.stats.Stats;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BlastFurnaceBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import org.jspecify.annotations.Nullable;

/**
 * A blast furnace of nether bricks over the obsidian one: the hottest furnace. It melts everything the obsidian blast
 * furnace does, faster, and also netherite. See {@link io.github.hellenter.eam.world.smelting.FurnaceHeatModule}.
 */
public class NetherBrickBlastFurnaceBlock extends BlastFurnaceBlock {
	public NetherBrickBlastFurnaceBlock(Properties properties) {
		super(properties);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new NetherBrickBlastFurnaceBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return createFurnaceTicker(level, type, EamBlockEntities.NETHER_BRICK_BLAST_FURNACE);
	}

	@Override
	protected void openContainer(Level level, BlockPos pos, Player player) {
		if (level.getBlockEntity(pos) instanceof NetherBrickBlastFurnaceBlockEntity furnace) {
			player.openMenu((MenuProvider) furnace);
			player.awardStat(Stats.INTERACT_WITH_BLAST_FURNACE);
		}
	}
}
