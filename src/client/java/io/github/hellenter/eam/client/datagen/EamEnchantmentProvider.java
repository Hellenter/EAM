package io.github.hellenter.eam.client.datagen;

import io.github.hellenter.eam.content.arrows.ArrowRecoveryModule;
import io.github.hellenter.eam.world.farming.HarvestModule;
import io.github.hellenter.eam.world.shield.ShieldModule;
import io.github.hellenter.eam.world.shield.ShieldRepulse;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricDynamicRegistryProvider;

import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.AddValue;
import net.minecraft.world.item.enchantment.effects.MultiplyValue;

import java.util.concurrent.CompletableFuture;

/** Our enchantments. Their effects are code, keyed by the enchantment: see {@link ArrowRecoveryModule}, {@link ShieldModule} and {@link HarvestModule}. */
public class EamEnchantmentProvider extends FabricDynamicRegistryProvider {
	public EamEnchantmentProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	public static void bootstrap(BootstrapContext<Enchantment> context) {
		HolderGetter<Item> items = context.lookup(Registries.ITEM);
		HolderGetter<Enchantment> enchantments = context.lookup(Registries.ENCHANTMENT);
		// Bow only, three levels, as rare and as costly as Punch.
		context.register(ArrowRecoveryModule.ARROW_RECOVERY, Enchantment.enchantment(Enchantment.definition(
						context.lookup(Registries.ITEM).getOrThrow(ItemTags.BOW_ENCHANTABLE), 2, 3,
						Enchantment.dynamicCost(12, 20), Enchantment.dynamicCost(37, 20), 4, EquipmentSlotGroup.MAINHAND))
				.build(ArrowRecoveryModule.ARROW_RECOVERY.identifier()));
		// Shield only, three levels, as common and as cheap as Unbreaking. Each level takes 12.5% off the time the shield
		// stays disabled, counted from the full time: 87.5%, 75%, 62.5%. Onslaught excludes it.
		context.register(ShieldModule.LIGHT_AS_A_FEATHER, Enchantment.enchantment(Enchantment.definition(
						items.getOrThrow(ShieldModule.ENCHANTABLE), 5, 3,
						Enchantment.dynamicCost(5, 8), Enchantment.dynamicCost(55, 8), 2, EquipmentSlotGroup.HAND))
				.exclusiveWith(enchantments.getOrThrow(ShieldModule.MOBILITY_EXCLUSIVE))
				.withSpecialEffect(ShieldModule.DISABLE_TIME, new MultiplyValue(LevelBasedValue.perLevel(0.875F, -0.125F)))
				.build(ShieldModule.LIGHT_AS_A_FEATHER.identifier()));
		// Shield only, three levels, a little rarer. Behind a raised shield the player walks at 20% of the normal speed;
		// each level adds 20% of it: 40%, 60%, 80%. Light as a Feather excludes it.
		context.register(ShieldModule.ONSLAUGHT, Enchantment.enchantment(Enchantment.definition(
						items.getOrThrow(ShieldModule.ENCHANTABLE), 2, 3,
						Enchantment.dynamicCost(10, 10), Enchantment.dynamicCost(60, 10), 4, EquipmentSlotGroup.HAND))
				.exclusiveWith(enchantments.getOrThrow(ShieldModule.MOBILITY_EXCLUSIVE))
				.withSpecialEffect(ShieldModule.USE_SPEED, new AddValue(LevelBasedValue.perLevel(0.2F)))
				.build(ShieldModule.ONSLAUGHT.identifier()));
		// Legendary, found only as books in dungeon chests; one legendary enchantment per shield. A blocked hit gives back
		// 15% of the damage it blocked as health, and while the holder is hurt each block wears the shield twice as much.
		context.register(ShieldModule.ABSORPTION, legendary(Enchantment.enchantment(Enchantment.definition(
						items.getOrThrow(ShieldModule.ENCHANTABLE), 1, 1,
						Enchantment.constantCost(25), Enchantment.constantCost(75), 8, EquipmentSlotGroup.HAND))
				.exclusiveWith(enchantments.getOrThrow(ShieldModule.LEGENDARY))
				.withSpecialEffect(ShieldModule.BLOCK_HEAL, new MultiplyValue(LevelBasedValue.constant(0.15F)))
				.withSpecialEffect(ShieldModule.WOUNDED_WEAR, new MultiplyValue(LevelBasedValue.constant(2.0F)))
				.build(ShieldModule.ABSORPTION.identifier())));
		// Legendary, two levels. When the shield is knocked out it throws back whoever is within 2 blocks in a 210 degree
		// arc in front of the holder's view, and the one who knocked it out from up to 5 blocks: 3 blocks back and 4
		// damage, at level two 4 blocks and 6 damage. Bosses take the damage but do not move. It rests 12 s after a
		// player knocked the shield out, 10 s after a mob.
		context.register(ShieldModule.REPULSE, legendary(Enchantment.enchantment(Enchantment.definition(
						items.getOrThrow(ShieldModule.ENCHANTABLE), 1, 2,
						Enchantment.dynamicCost(25, 10), Enchantment.dynamicCost(75, 10), 8, EquipmentSlotGroup.HAND))
				.exclusiveWith(enchantments.getOrThrow(ShieldModule.LEGENDARY))
				.withSpecialEffect(ShieldModule.REPULSE_EFFECT, new ShieldRepulse.Settings(2.0F, 210.0F, 5.0F,
						LevelBasedValue.perLevel(3.0F, 1.0F), LevelBasedValue.perLevel(4.0F, 2.0F), 240, 200))
				.build(ShieldModule.REPULSE.identifier())));
		// Hoe only, two levels, as rare and as costly as Fortune. Each level adds up to one more item to each stack of
		// produce from a ripe crop.
		context.register(HarvestModule.HARVEST, Enchantment.enchantment(Enchantment.definition(
						context.lookup(Registries.ITEM).getOrThrow(ItemTags.HOES), 2, 2,
						Enchantment.dynamicCost(15, 9), Enchantment.dynamicCost(65, 9), 4, EquipmentSlotGroup.MAINHAND))
				.withSpecialEffect(HarvestModule.HARVEST_BONUS, new AddValue(LevelBasedValue.perLevel(1.0F)))
				.build(HarvestModule.HARVEST.identifier()));
	}

	/** A legendary enchantment's name shows gold in tooltips. */
	private static Enchantment legendary(Enchantment enchantment) {
		return new Enchantment(enchantment.description().copy().withStyle(ChatFormatting.GOLD), enchantment.definition(),
				enchantment.exclusiveSet(), enchantment.effects());
	}

	@Override
	protected void configure(HolderLookup.Provider registries, Entries entries) {
		entries.add(registries.lookupOrThrow(Registries.ENCHANTMENT), ArrowRecoveryModule.ARROW_RECOVERY);
		entries.add(registries.lookupOrThrow(Registries.ENCHANTMENT), ShieldModule.LIGHT_AS_A_FEATHER);
		entries.add(registries.lookupOrThrow(Registries.ENCHANTMENT), ShieldModule.ONSLAUGHT);
		entries.add(registries.lookupOrThrow(Registries.ENCHANTMENT), ShieldModule.ABSORPTION);
		entries.add(registries.lookupOrThrow(Registries.ENCHANTMENT), ShieldModule.REPULSE);
		entries.add(registries.lookupOrThrow(Registries.ENCHANTMENT), HarvestModule.HARVEST);
	}

	@Override
	public String getName() {
		return "EAM enchantments";
	}
}
