package io.github.hellenter.eam.client.datagen;

import io.github.hellenter.eam.world.shield.ShieldModule;

import net.minecraft.core.HolderGetter;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.SetEnchantmentsFunction;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/**
 * The legendary shield enchantments come only from dungeon chests, as books: a rare extra roll in the crypts' deeper
 * chests and in the treasure chests of the King's and the Lost's castles.
 */
final class LegendaryShieldBooks {
	private LegendaryShieldBooks() {
	}

	/** One roll: Absorption, Repulse I or (rarer) Repulse II, out of {@code 5 + empty} weight. */
	static LootPool.Builder pool(HolderGetter<Enchantment> enchantments, int empty) {
		return LootPool.lootPool().setRolls(ContextIntProviders.exactly(1))
				.add(book(enchantments, ShieldModule.ABSORPTION, 1, 2))
				.add(book(enchantments, ShieldModule.REPULSE, 1, 2))
				.add(book(enchantments, ShieldModule.REPULSE, 2, 1))
				.add(EmptyLootItem.emptyItem().setWeight(empty));
	}

	private static LootPoolEntryContainer.Builder<?> book(HolderGetter<Enchantment> enchantments, ResourceKey<Enchantment> enchantment,
			int level, int weight) {
		return LootItem.lootTableItem(Items.BOOK).setWeight(weight)
				.apply(new SetEnchantmentsFunction.Builder().withEnchantment(enchantments.getOrThrow(enchantment),
						ContextIntProviders.exactly(level)));
	}
}
