package io.github.hellenter.eam.world.shield;

import io.github.hellenter.eam.Eam;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantable;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.effects.EnchantmentValueEffect;

/**
 * Shields can be enchanted at the table. Their own enchantments work through effect components, so their numbers are in
 * the enchantment JSON:
 * <ul>
 * <li>Light as a Feather shortens the time a shield stays disabled after an axe or a boss knocks it out
 * ({@code eam:shield_disable_time});</li>
 * <li>Onslaught lets its holder walk faster behind it ({@code eam:shield_use_speed}); the two exclude each other;</li>
 * <li>the legendary Absorption, found only in dungeons, heals for a share of each blocked hit
 * ({@code eam:shield_block_heal}) and wears the shield faster while its holder is hurt ({@code eam:shield_wounded_wear});</li>
 * <li>the legendary Repulse throws back those in front when the shield is knocked out ({@code eam:shield_repulse}).</li>
 * </ul>
 * A shield takes one legendary enchantment at most.
 */
public final class ShieldModule {
	public static final ResourceKey<Enchantment> LIGHT_AS_A_FEATHER = key("light_as_a_feather");
	public static final ResourceKey<Enchantment> ONSLAUGHT = key("onslaught");
	public static final ResourceKey<Enchantment> ABSORPTION = key("absorption");
	public static final ResourceKey<Enchantment> REPULSE = key("repulse");

	/** Items the shield enchantments go on. */
	public static final TagKey<Item> ENCHANTABLE = TagKey.create(Registries.ITEM, Eam.id("enchantable/shield"));
	/** Shields made of metals stronger than iron. */
	public static final TagKey<Item> METAL_SHIELDS = TagKey.create(Registries.ITEM, Eam.id("metal_shields"));

	/** Adamantium and netherite shields, which stand up to the strongest attacks better: see {@link HeavyShieldLogic}. */
	public static final TagKey<Item> HEAVY_SHIELDS = TagKey.create(Registries.ITEM, Eam.id("heavy_shields"));

	/** Light as a Feather and Onslaught: a shield gets one of them. */
	public static final TagKey<Enchantment> MOBILITY_EXCLUSIVE = TagKey.create(Registries.ENCHANTMENT, Eam.id("exclusive_set/shield_mobility"));
	/** The legendary shield enchantments: a shield gets one of them. */
	public static final TagKey<Enchantment> LEGENDARY = TagKey.create(Registries.ENCHANTMENT, Eam.id("exclusive_set/legendary_shield"));

	/** Changes the seconds a shield stays disabled; vanilla's value effects (add, multiply, set) work on it. */
	public static final DataComponentType<EnchantmentValueEffect> DISABLE_TIME = valueEffect("shield_disable_time");
	/** Changes the walking speed behind a raised shield, a share of the normal speed (vanilla 0.2). */
	public static final DataComponentType<EnchantmentValueEffect> USE_SPEED = valueEffect("shield_use_speed");
	/** Turns the damage a shield blocked into the health it gives back. */
	public static final DataComponentType<EnchantmentValueEffect> BLOCK_HEAL = valueEffect("shield_block_heal");
	/** Changes the wear of a block while the holder's health is not full. */
	public static final DataComponentType<EnchantmentValueEffect> WOUNDED_WEAR = valueEffect("shield_wounded_wear");
	/** Throws back those in front when the shield is knocked out. */
	public static final DataComponentType<ShieldRepulse.Settings> REPULSE_EFFECT = Registry.register(
			BuiltInRegistries.ENCHANTMENT_EFFECT_COMPONENT_TYPE, Eam.id("shield_repulse"),
			DataComponentType.<ShieldRepulse.Settings>builder().persistent(ShieldRepulse.Settings.CODEC).build());

	/** Game time from which Repulse works again for this holder. Not saved: a cooldown of seconds. */
	public static final AttachmentType<Long> REPULSE_READY = AttachmentRegistry.create(Eam.id("shield_repulse_ready"));

	/** As enchantable as wooden tools: a shield is mostly planks. */
	private static final int ENCHANTABILITY = 15;

	private ShieldModule() {
	}

	private static ResourceKey<Enchantment> key(String name) {
		return ResourceKey.create(Registries.ENCHANTMENT, Eam.id(name));
	}

	private static DataComponentType<EnchantmentValueEffect> valueEffect(String name) {
		return Registry.register(BuiltInRegistries.ENCHANTMENT_EFFECT_COMPONENT_TYPE, Eam.id(name),
				DataComponentType.<EnchantmentValueEffect>builder().persistent(EnchantmentValueEffect.CODEC).build());
	}

	/** The effect components are registered whatever the config says, so the enchantments always load. */
	public static void register() {
	}

	public static void init() {
		DefaultItemComponentEvents.MODIFY.register(context -> context.modify(item -> item == Items.SHIELD,
				(builder, item) -> builder.set(DataComponents.ENCHANTABLE, new Enchantable(ENCHANTABILITY))));
	}
}
