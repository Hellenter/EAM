package io.github.hellenter.eam.world.shield;

import io.github.hellenter.eam.mobs.entity.fallenlord.FallenLordLogic;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Whether an entity holds up a heavy shield (adamantium or netherite) towards an attack; see {@link HeavyShieldLogic}. */
public final class HeavyShields {
	private HeavyShields() {
	}

	/** {@code target} holds up a heavy shield, whichever way. */
	public static boolean raised(LivingEntity target) {
		ItemStack shield = target.getItemBlockingWith();
		return shield != null && target.isBlocking() && shield.is(ShieldModule.HEAVY_SHIELDS);
	}

	/** {@code target} holds up a heavy shield towards the point ({@code x}, {@code z}). */
	public static boolean covers(LivingEntity target, double x, double z) {
		return raised(target) && FallenLordLogic.shieldCovers(target.getYHeadRot(), x - target.getX(), z - target.getZ());
	}

	/** {@code target} holds up a heavy shield against something flying at it with motion ({@code vx}, {@code vz}). */
	public static boolean coversFlight(LivingEntity target, double vx, double vz) {
		return raised(target) && FallenLordLogic.shieldCovers(target.getYHeadRot(), -vx, -vz);
	}

	/** {@code target} holds up a heavy shield towards {@code from}. */
	public static boolean covers(LivingEntity target, Entity from) {
		return covers(target, from.getX(), from.getZ());
	}

	/** {@code damage} that goes through {@code target}'s shield, after a heavy shield held towards {@code from}. */
	public static float pierced(LivingEntity target, Entity from, float damage) {
		return HeavyShieldLogic.pierced(damage, covers(target, from));
	}

	/** Magic {@code damage} flying at {@code target} with motion ({@code vx}, {@code vz}), after a heavy shield held against it. */
	public static float magicFlight(LivingEntity target, double vx, double vz, float damage) {
		return HeavyShieldLogic.magic(damage, coversFlight(target, vx, vz));
	}

	/** Magic {@code damage} from {@code from}, after a heavy shield held towards it. */
	public static float magic(LivingEntity target, Entity from, float damage) {
		return HeavyShieldLogic.magic(damage, covers(target, from));
	}
}
