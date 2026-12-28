package io.github.hellenter.eam.content.shield;

import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.BlocksAttacks;

import java.util.List;
import java.util.Optional;

/**
 * Shields of the metals stronger than iron. They block like the vanilla shield (it lasts 336 blocks) and last as much
 * longer as their metal's armor does over iron's: durability multiplier 15 for iron, 24 ancient metal, 33 mithril,
 * 37 adamantium, and netherite gear lasts three times adamantium's.
 */
public final class MetalShields {
	private static final int VANILLA_SHIELD = 336;
	private static final int IRON_ARMOR = 15;

	public static final int ANCIENT_METAL_DURABILITY = durability(24);
	public static final int MITHRIL_DURABILITY = durability(33);
	public static final int ADAMANTIUM_DURABILITY = durability(37);
	public static final int NETHERITE_DURABILITY = ADAMANTIUM_DURABILITY * 3;

	/** As enchantable as the vanilla shield gets in EAM. */
	private static final int ENCHANTABILITY = 15;

	private MetalShields() {
	}

	/** Rounded to tens: 540, 740, 830. */
	static int durability(int armorMultiplier) {
		return Math.round(VANILLA_SHIELD * armorMultiplier / (float) IRON_ARMOR / 10.0F) * 10;
	}

	/** The vanilla shield's components with this metal's durability and repair item, and no banner on it. */
	public static Item.Properties properties(int durability, TagKey<Item> repairItems) {
		return new Item.Properties()
				.durability(durability)
				.repairable(repairItems)
				.enchantable(ENCHANTABILITY)
				.equippableUnswappable(EquipmentSlot.OFFHAND)
				.delayedComponent(DataComponents.BLOCKS_ATTACKS, context -> new BlocksAttacks(
						0.25F,
						1.0F,
						List.of(new BlocksAttacks.DamageReduction(90.0F, Optional.empty(), 0.0F, 1.0F)),
						new BlocksAttacks.ItemDamageFunction(3.0F, 1.0F, 1.0F),
						Optional.of(context.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)),
						Optional.of(SoundEvents.SHIELD_BLOCK),
						Optional.of(SoundEvents.SHIELD_BREAK)))
				.component(DataComponents.BREAK_SOUND, SoundEvents.SHIELD_BREAK);
	}
}
