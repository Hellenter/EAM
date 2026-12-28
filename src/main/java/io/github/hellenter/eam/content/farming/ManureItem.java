package io.github.hellenter.eam.content.farming;

import io.github.hellenter.eam.world.farming.WitheringModule;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.FarmlandBlock;

/**
 * Manure from livestock fertilises like bone meal: a crop it is spread on grows faster, and a withered one comes back to
 * life. It can be spread on the crop or on the farmland under it.
 */
public class ManureItem extends Item {
	public ManureItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		BlockPos pos = context.getClickedPos();
		if (context.getLevel().getBlockState(pos).getBlock() instanceof FarmlandBlock) pos = pos.above();
		return WitheringModule.spreadManure(context.getLevel(), pos, context.getItemInHand(), context.getPlayer())
				? InteractionResult.SUCCESS
				: InteractionResult.PASS;
	}
}
