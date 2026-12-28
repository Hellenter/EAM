package io.github.hellenter.eam.world.shield;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.hellenter.eam.content.EamParticles;
import io.github.hellenter.eam.survival.death.DeathModule;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.phys.Vec3;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;

/**
 * Repulse: when a shield with it is knocked out, it throws back those in front of its holder and the one who knocked it
 * out, and hurts them. Bosses are hurt but not moved. It then rests a while, longer after a player knocked the shield
 * out than after a mob.
 */
public final class ShieldRepulse {
	/** Who is knocking a shield out right now, when the game says so (a player's or mob's axe). */
	private static final ThreadLocal<LivingEntity> DISABLER = new ThreadLocal<>();

	private ShieldRepulse() {
	}

	/**
	 * The {@code eam:shield_repulse} effect.
	 *
	 * @param radius         blocks in front of the holder that are pushed
	 * @param arc            degrees of the arc in front of the holder's view that is pushed
	 * @param attackerRange  the one who knocked the shield out is pushed from this far, in any direction
	 * @param distance       blocks the push throws a target back, by level
	 * @param damage         damage to each target, by level
	 * @param playerCooldown ticks before it works again after a player knocked the shield out
	 * @param mobCooldown    the same after a mob
	 */
	public record Settings(float radius, float arc, float attackerRange, LevelBasedValue distance, LevelBasedValue damage,
			int playerCooldown, int mobCooldown) {
		public static final Codec<Settings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.floatRange(0.0F, 16.0F).fieldOf("radius").forGetter(Settings::radius),
				Codec.floatRange(0.0F, 360.0F).fieldOf("arc").forGetter(Settings::arc),
				Codec.floatRange(0.0F, 16.0F).fieldOf("attacker_range").forGetter(Settings::attackerRange),
				LevelBasedValue.CODEC.fieldOf("distance").forGetter(Settings::distance),
				LevelBasedValue.CODEC.fieldOf("damage").forGetter(Settings::damage),
				Codec.intRange(0, 24000).fieldOf("player_cooldown").forGetter(Settings::playerCooldown),
				Codec.intRange(0, 24000).fieldOf("mob_cooldown").forGetter(Settings::mobCooldown)
		).apply(instance, Settings::new));
	}

	/** Runs {@code disable}, which knocks a shield out, remembering that {@code attacker} did it. */
	public static <T> T disabledBy(LivingEntity attacker, Supplier<T> disable) {
		LivingEntity previous = DISABLER.get();
		DISABLER.set(attacker);
		try {
			return disable.get();
		} finally {
			DISABLER.set(previous);
		}
	}

	/** {@code user}'s shield was just knocked out: Repulse throws back those around, if it has it and it is ready. */
	public static void onKnockedOut(ServerLevel level, LivingEntity user, ItemStack shield) {
		if (!EnchantmentHelper.has(shield, ShieldModule.REPULSE_EFFECT)) {
			return;
		}
		long now = level.getGameTime();
		Long ready = user.getAttached(ShieldModule.REPULSE_READY);
		if (ready != null && now < ready) {
			return;
		}
		EnchantmentHelper.runIterationOnItem(shield, (enchantment, enchantmentLevel) -> {
			Settings settings = enchantment.value().effects().get(ShieldModule.REPULSE_EFFECT);
			if (settings != null) {
				LivingEntity attacker = attacker(level, user, settings);
				repulse(level, user, attacker, settings, enchantmentLevel);
				user.setAttached(ShieldModule.REPULSE_READY,
						now + (attacker instanceof Player ? settings.playerCooldown() : settings.mobCooldown()));
			}
		});
	}

	/** Who knocked the shield out: as the game said, or else the nearest mob within reach that is after {@code user}. */
	private static @Nullable LivingEntity attacker(ServerLevel level, LivingEntity user, Settings settings) {
		LivingEntity known = DISABLER.get();
		if (known != null) {
			return known;
		}
		return level.getEntitiesOfClass(Mob.class, user.getBoundingBox().inflate(settings.attackerRange()),
						mob -> mob.isAlive() && mob.getTarget() == user)
				.stream().min(Comparator.comparingDouble(mob -> mob.distanceToSqr(user))).orElse(null);
	}

	private static void repulse(ServerLevel level, LivingEntity user, @Nullable LivingEntity attacker, Settings settings, int enchantmentLevel) {
		List<LivingEntity> targets = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class,
				user.getBoundingBox().inflate(settings.radius()),
				target -> target != user && target.isAlive() && hostile(user, target)
						&& ShieldRepulseLogic.inFront(user.getYHeadRot(), target.getX() - user.getX(), target.getZ() - user.getZ(), settings.arc())
						&& target.distanceTo(user) <= settings.radius() + target.getBbWidth() / 2.0F));
		if (attacker != null && attacker != user && attacker.isAlive() && !targets.contains(attacker)
				&& attacker.distanceTo(user) <= settings.attackerRange() + attacker.getBbWidth() / 2.0F) {
			targets.add(attacker);
		}
		float damage = settings.damage().calculate(enchantmentLevel);
		double speed = ShieldRepulseLogic.pushSpeed(settings.distance().calculate(enchantmentLevel));
		DamageSource source = user instanceof Player player ? level.damageSources().playerAttack(player) : level.damageSources().mobAttack(user);
		for (LivingEntity target : targets) {
			target.hurtServer(level, source, damage);
			if (!target.is(DeathModule.BOSSES)) {
				Vec3 away = new Vec3(target.getX() - user.getX(), 0.0, target.getZ() - user.getZ());
				away = away.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0.0F, user.getYHeadRot()) : away.normalize();
				double resist = 1.0 - Mth.clamp(target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0.0, 1.0);
				target.setDeltaMovement(away.x * speed * resist, ShieldRepulseLogic.LIFT * resist, away.z * speed * resist);
				target.needsSync = true;
			}
		}
		Vec3 look = Vec3.directionFromRotation(0.0F, user.getYHeadRot());
		for (int i = 0; i < 12; i++) {
			double side = (i - 5.5) / 5.5;
			Vec3 at = user.position().add(look.scale(0.9)).add(-look.z * side * 1.2, 0.6 + (i % 3) * 0.35, look.x * side * 1.2);
			level.sendParticles(EamParticles.SHIELD_REPULSE, at.x, at.y, at.z, 1, look.x * 0.4, 0.0, look.z * 0.4, 0.15);
		}
		level.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.SHIELD_BLOCK.value(), user.getSoundSource(), 1.2F, 0.5F);
		level.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, user.getSoundSource(), 1.0F, 0.7F);
	}

	/** Who Repulse throws back: monsters, mobs after the holder and other players, never the holder's own pets. */
	private static boolean hostile(LivingEntity user, LivingEntity target) {
		if (target instanceof OwnableEntity pet && pet.getOwner() == user) {
			return false;
		}
		if (target instanceof Player other) {
			return !other.isSpectator() && !other.isCreative() && (!(user instanceof Player player) || player.canHarmPlayer(other));
		}
		return target instanceof Enemy || target instanceof Mob mob && mob.getTarget() == user;
	}
}
