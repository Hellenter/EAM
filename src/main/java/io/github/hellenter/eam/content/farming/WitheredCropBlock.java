package io.github.hellenter.eam.content.farming;

import io.github.hellenter.eam.world.farming.WitheringModule;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.HashMap;
import java.util.Map;

/**
 * A crop that withered for want of light or water. It does not grow; bone meal or manure brings it back to life at the
 * age it had, and left short of light or water it dies. Broken, it gives back one seed.
 */
public class WitheredCropBlock extends VegetationBlock implements BonemealableBlock {
	public static final IntegerProperty AGE = BlockStateProperties.AGE_7;
	private static final VoxelShape[] SHAPES = Block.boxes(7, age -> Block.column(16.0, 0.0, 2 + age));
	private static final Map<Block, WitheredCropBlock> BY_LIVING = new HashMap<>();

	private final CropBlock living;

	public WitheredCropBlock(CropBlock living, BlockBehaviour.Properties properties) {
		super(properties);
		this.living = living;
		BY_LIVING.put(living, this);
		registerDefaultState(stateDefinition.any().setValue(AGE, 0));
	}

	/** The withered form of {@code crop}, or null if that crop does not wither. */
	public static WitheredCropBlock of(Block crop) {
		return BY_LIVING.get(crop);
	}

	/** The crop this withered from. */
	public CropBlock living() {
		return living;
	}

	/** The withered form of a living crop at its age. */
	public BlockState witheredFrom(BlockState crop) {
		return defaultBlockState().setValue(AGE, Math.min(7, living.getAge(crop)));
	}

	/** The living crop back at the age it withered at. */
	public BlockState revived(BlockState state) {
		return living.getStateForAge(Math.min(living.getMaxAge(), state.getValue(AGE)));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AGE);
	}

	@Override
	protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
		return state.is(BlockTags.SUPPORTS_CROPS);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES[state.getValue(AGE)];
	}

	@Override
	protected boolean isRandomlyTicking(BlockState state) {
		return true;
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		WitheringModule.witheredTick(level, pos, random);
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return new ItemStack(living.asItem());
	}

	@Override
	public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, BonemealSource source) {
		return true;
	}

	@Override
	public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
		return true;
	}

	@Override
	public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
		WitheringModule.revive(level, pos, state);
	}
}
