package io.github.hellenter.eam.world.shield;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.effects.EnchantmentValueEffect;

import org.apache.commons.lang3.mutable.MutableFloat;

public final class ShieldLogic {
	private ShieldLogic() {
	}

	/** Seconds {@code shield} stays disabled instead of {@code seconds}, after its enchantments' disable time effects. */
	public static float disableSeconds(ItemStack shield, float seconds, RandomSource random) {
		return Math.max(0.0F, apply(shield, ShieldModule.DISABLE_TIME, seconds, random));
	}

	/**
	 * Share of the normal walking speed left while using {@code using} instead of {@code speed}: Onslaught raises it
	 * behind a shield. Other items keep theirs.
	 */
	public static float useSpeed(ItemStack using, float speed, RandomSource random) {
		if (!using.has(DataComponents.BLOCKS_ATTACKS)) {
			return speed;
		}
		return Mth.clamp(apply(using, ShieldModule.USE_SPEED, speed, random), 0.0F, 1.0F);
	}

	/**
	 * Wear of a block that took {@code blocked} damage, {@code wear} by the shield's own rule: Absorption doubles it while
	 * {@code user}'s health is not full, then gives back a share of the blocked damage as health.
	 */
	public static int blockWear(ItemStack shield, LivingEntity user, float blocked, int wear) {
		if (user.level().isClientSide() || blocked <= 0.0F) {
			return wear;
		}
		int result = wear;
		if (user.getHealth() < user.getMaxHealth() && EnchantmentHelper.has(shield, ShieldModule.WOUNDED_WEAR)) {
			result = Math.round(apply(shield, ShieldModule.WOUNDED_WEAR, wear, user.getRandom()));
		}
		if (EnchantmentHelper.has(shield, ShieldModule.BLOCK_HEAL)) {
			float heal = apply(shield, ShieldModule.BLOCK_HEAL, blocked, user.getRandom());
			if (heal > 0.0F) {
				user.heal(heal);
			}
		}
		return Math.max(0, result);
	}

	private static float apply(ItemStack stack, DataComponentType<EnchantmentValueEffect> effect, float value, RandomSource random) {
		MutableFloat result = new MutableFloat(value);
		EnchantmentHelper.runIterationOnItem(stack, (enchantment, level) ->
				enchantment.value().modifyUnfilteredValue(effect, random, level, result));
		return result.floatValue();
	}
}
