package io.github.hellenter.eam.content.swamp;

import io.github.hellenter.eam.content.EamItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * The crown of a big swamp shrub: a block of leaves you can push through at half speed, like the small dense shrub.
 * Some bear wolfberries ({@link BerryShrub}), which are poisonous.
 *
 * <p>Leaf tufts stick out of the block on every side. Where the neighbour is leaves too, the tuft would lie in the
 * neighbour's own leaf planes and flicker, so each side has a flag ({@code north} .. {@code down}, true = covered)
 * and the model only draws the tufts of uncovered sides.
 */
public class BigShrubLeavesBlock extends Block {
	public BigShrubLeavesBlock(BlockBehaviour.Properties properties) {
		super(properties);
		BlockState state = this.stateDefinition.any().setValue(BerryShrub.BERRIES, BerryShrub.NONE);
		for (BooleanProperty side : PipeBlock.PROPERTY_BY_DIRECTION.values()) {
			state = state.setValue(side, false);
		}
		this.registerDefaultState(state);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(BerryShrub.BERRIES);
		PipeBlock.PROPERTY_BY_DIRECTION.values().forEach(builder::add);
	}

	/** Whether a neighbour hides this side's leaf tuft: leaves of any kind, or a full solid block. */
	public static boolean covers(BlockState neighbour) {
		return neighbour.getBlock() instanceof BigShrubLeavesBlock || neighbour.getBlock() instanceof DenseShrubBlock
				|| neighbour.is(BlockTags.LEAVES) || neighbour.isSolidRender();
	}

	/** {@code state} with every side's flag read from the neighbours around {@code pos}. */
	public static BlockState withSides(BlockState state, LevelReader level, BlockPos pos) {
		for (Direction direction : Direction.values()) {
			state = state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(direction), covers(level.getBlockState(pos.relative(direction))));
		}
		return state;
	}

	/** Worldgen places without shape updates: sets the side flags of the leaves at {@code pos}, if any. */
	public static void refreshSides(LevelAccessor level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof BigShrubLeavesBlock) {
			BlockState updated = withSides(state, level, pos);
			if (updated != state) {
				level.setBlock(pos, updated, Block.UPDATE_CLIENTS);
			}
		}
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		return withSides(this.defaultBlockState(), context.getLevel(), context.getClickedPos());
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour,
			BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
		return state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(directionToNeighbour), covers(neighbourState));
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier,
			boolean isPrecise) {
		entity.makeStuckInBlock(state, DenseShrubBlock.SLOWDOWN);
	}

	@Override
	protected boolean isRandomlyTicking(BlockState state) {
		return BerryShrub.isRandomlyTicking(state);
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		BerryShrub.randomTick(state, level, pos, random);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		InteractionResult result = BerryShrub.pick(state, level, pos, player, () -> EamItems.WOLFBERRY, 1, 2);
		return result == InteractionResult.PASS ? super.useWithoutItem(state, level, pos, player, hitResult) : result;
	}
}
