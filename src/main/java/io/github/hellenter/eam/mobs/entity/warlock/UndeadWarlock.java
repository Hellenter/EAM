package io.github.hellenter.eam.mobs.entity.warlock;

import io.github.hellenter.eam.content.EamEntities;
import io.github.hellenter.eam.content.EamParticles;
import io.github.hellenter.eam.content.EamSounds;
import io.github.hellenter.eam.mobs.entity.bat.VampireBat;
import io.github.hellenter.eam.mobs.entity.bat.VampireBatModule;
import io.github.hellenter.eam.mobs.entity.cavalry.LostCavalryman;
import io.github.hellenter.eam.mobs.entity.lost.CommanderTargetGoal;
import io.github.hellenter.eam.mobs.entity.lost.Lost;
import io.github.hellenter.eam.mobs.entity.lost.LostCommander;
import io.github.hellenter.eam.mobs.entity.lost.LostRole;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The undead warlock: one of the Lost who kept his mind, in a black torn robe and a long cloak over chainmail. He walks
 * with big squads of the Lost and fights from a distance: red homing missiles, a gust that throws a player who came
 * too close back, Speed or Strength for the Lost around him, and now and then a flock of vampire bats. Numbers are in
 * {@code data/eam/mobs/undead_warlock.json}.
 */
public class UndeadWarlock extends Monster {
	private static final EntityDataAccessor<Byte> DATA_SPELL = SynchedEntityData.defineId(UndeadWarlock.class, EntityDataSerializers.BYTE);
	/** Squad mates and allies further away than this are not counted. */
	static final double SQUAD_RANGE = 32.0;
	private static final int SHARE_INTERVAL = 20;
	/** Ghost flame tints of his blessing: pale blue for Speed, crimson for Strength. */
	private static final ColorParticleOption HASTE_FLAME = ColorParticleOption.create(EamParticles.WARLOCK_SOUL, 0xFF9FD8FF);
	private static final ColorParticleOption MIGHT_FLAME = ColorParticleOption.create(EamParticles.WARLOCK_SOUL, 0xFFFF5A5A);
	/** Grey-violet flame rising off his raised hands while he calls the bats. */
	private static final ColorParticleOption DUSK_FLAME = ColorParticleOption.create(EamParticles.WARLOCK_SOUL, 0xFF9A82B8);

	private final int[] cooldowns = new int[WarlockSpell.values().length];
	/** The leader of the squad he walks with; {@code null} on his own. */
	private @Nullable UUID leader;
	/** Ticks into the current spell, counted on both sides. */
	private int castTick;
	private int combatTicks;
	private int shareRefresh;
	/** Lost who fell near him in this fight, newest last; not saved. */
	private final List<Fallen> fallen = new ArrayList<>();
	/** Lost he has raised in this fight. */
	private int raisedThisFight;
	/** Where the Lost he is raising now lies. */
	private @Nullable Fallen raising;
	/** Bats he called and Lost he blessed: when he falls his bats scatter and his blessing leaves them. Not saved. */
	private final Set<UUID> calledBats = new HashSet<>();
	private final Set<UUID> blessed = new HashSet<>();
	private boolean crumbled;

	/** A Lost who fell near him: where, in what role, and on what game tick. */
	private record Fallen(Vec3 pos, LostRole role, long time) {
	}

	public UndeadWarlock(EntityType<? extends UndeadWarlock> type, Level level) {
		super(type, level);
		xpReward = 20;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, UndeadWarlockSettings.DEFAULT.health())
				.add(Attributes.MOVEMENT_SPEED, 0.25)
				.add(Attributes.FOLLOW_RANGE, 32.0)
				// The chainmail under the robe.
				.add(Attributes.ARMOR, 4.0)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.1);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_SPELL, (byte) 0);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(2, new WarlockCastGoal(this));
		goalSelector.addGoal(4, new WarlockFollowLeaderGoal(this));
		goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
		goalSelector.addGoal(6, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new CommanderTargetGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this, Lost.class, LostCavalryman.class, UndeadWarlock.class));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
		targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
	}

	/** He never turns on a player who carries the commander's horn. */
	@Override
	public boolean canAttack(LivingEntity target) {
		return super.canAttack(target) && !LostCommander.commands(target);
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
			@Nullable SpawnGroupData groupData) {
		AttributeInstance health = getAttribute(Attributes.MAX_HEALTH);
		if (health != null) {
			health.setBaseValue(UndeadWarlockModule.settings().health());
			setHealth(getMaxHealth());
		}
		return super.finalizeSpawn(level, difficulty, reason, groupData);
	}

	/** Joins the squad of this leader. */
	void follow(Lost squadLeader) {
		leader = squadLeader.getUUID();
	}

	/** The leader of his squad, if alive and near. */
	@Nullable Lost leaderNearby() {
		if (leader == null || !(level() instanceof ServerLevel level)) {
			return null;
		}
		return level.getEntity(leader) instanceof Lost lost && lost.isAlive() && distanceToSqr(lost) < SQUAD_RANGE * SQUAD_RANGE ? lost : null;
	}

	// ---- Spells ----

	public WarlockSpell spell() {
		return WarlockSpell.byId(entityData.get(DATA_SPELL));
	}

	/** Ticks into the current spell, with the partial tick for smooth gestures. */
	public float castTime(float partialTicks) {
		return spell() == WarlockSpell.NONE ? 0.0F : castTick + partialTicks;
	}

	int castTick() {
		return castTick;
	}

	void startSpell(WarlockSpell spell) {
		entityData.set(DATA_SPELL, (byte) spell.ordinal());
		castTick = 0;
		SoundEvent sound = switch (spell) {
			case MISSILES -> SoundEvents.EVOKER_PREPARE_ATTACK;
			case WIND -> SoundEvents.BREEZE_INHALE;
			case BUFF -> SoundEvents.EVOKER_PREPARE_WOLOLO;
			case BATS -> SoundEvents.EVOKER_PREPARE_SUMMON;
			case BLINK -> SoundEvents.ILLUSIONER_PREPARE_BLINDNESS;
			case RAISE -> SoundEvents.EVOKER_PREPARE_SUMMON;
			case NONE -> null;
		};
		if (sound != null) {
			playSound(sound, 1.0F, spell == WarlockSpell.RAISE ? 0.5F : 0.75F);
		}
		if (spell == WarlockSpell.RAISE) {
			raising = freshestFallen();
		}
	}

	void endSpell(int cooldown, int gap) {
		WarlockSpell spell = spell();
		cooldowns[spell.ordinal()] = cooldown;
		for (WarlockSpell other : WarlockSpell.values()) {
			cooldowns[other.ordinal()] = Math.max(cooldowns[other.ordinal()], gap);
		}
		entityData.set(DATA_SPELL, (byte) 0);
		castTick = 0;
		raising = null;
	}

	/** Which spells are off cooldown, by ordinal. */
	boolean[] readySpells() {
		boolean[] ready = new boolean[cooldowns.length];
		for (int i = 0; i < cooldowns.length; i++) {
			ready[i] = cooldowns[i] <= 0;
		}
		// The bats come only once the fight has gone on a while.
		ready[WarlockSpell.BATS.ordinal()] &= combatTicks >= UndeadWarlockModule.settings().bats().firstDelay();
		return ready;
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (DATA_SPELL.equals(accessor)) {
			castTick = 0;
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide() && isDeadOrDying()) {
			ashParticles();
			return;
		}
		WarlockSpell spell = spell();
		if (spell == WarlockSpell.NONE) {
			return;
		}
		castTick++;
		if (level().isClientSide()) {
			castParticles(spell);
		}
	}

	/** His hands glow while he casts, each spell its own way: glyphs and crimson motes, curling wind, ghost flame, dusk. */
	private void castParticles(WarlockSpell spell) {
		float yaw = yBodyRot * Mth.DEG_TO_RAD;
		double forwardX = -Mth.sin(yaw);
		double forwardZ = Mth.cos(yaw);
		if (spell == WarlockSpell.BLINK) {
			// Crimson smoke wraps him from the feet up.
			for (int i = 0; i < 3; i++) {
				double angle = random.nextDouble() * Mth.TWO_PI;
				level().addParticle(EamParticles.WARLOCK_SHADOW, getX() + Math.cos(angle) * 0.5, getY() + random.nextDouble() * 2.0 * castTick / 8.0,
						getZ() + Math.sin(angle) * 0.5, 0.0, 0.02, 0.0);
			}
			level().addParticle(EamParticles.WARLOCK_SPARK, getX(), getY() + random.nextDouble() * 2.0, getZ(), random.nextGaussian() * 0.04, 0.03,
					random.nextGaussian() * 0.04);
			return;
		}
		boolean raised = spell == WarlockSpell.BUFF || spell == WarlockSpell.BATS;
		for (int side = -1; side <= 1; side += 2) {
			if (spell == WarlockSpell.MISSILES && side < 0) {
				continue;
			}
			double x = getX() + forwardX * 0.6 - forwardZ * 0.4 * side;
			double z = getZ() + forwardZ * 0.6 + forwardX * 0.4 * side;
			double y = getY() + (raised ? 2.4 : spell == WarlockSpell.RAISE ? 1.0 : 1.5);
			double jx = x + random.nextGaussian() * 0.08;
			double jy = y + random.nextGaussian() * 0.08;
			double jz = z + random.nextGaussian() * 0.08;
			switch (spell) {
				case MISSILES -> {
					level().addParticle(EamParticles.WARLOCK_SPARK, jx, jy, jz, 0.0, 0.01, 0.0);
					if (castTick % 4 == 0) {
						level().addParticle(EamParticles.WARLOCK_RUNE, jx, jy + 0.1, jz, 0.0, 0.02, 0.0);
					}
				}
				case WIND -> {
					// Air drawn into his palms before the gust.
					if (random.nextInt(2) == 0) {
						double ox = random.nextGaussian() * 0.6;
						double oy = random.nextGaussian() * 0.4;
						double oz = random.nextGaussian() * 0.6;
						level().addParticle(EamParticles.WARLOCK_GUST, x + ox, y + oy, z + oz, -ox * 0.12, -oy * 0.12, -oz * 0.12);
					}
				}
				case BUFF -> {
					level().addParticle(castTick < spell.release() ? MIGHT_FLAME : HASTE_FLAME, jx, jy, jz, 0.0, 0.03, 0.0);
					if (castTick % 5 == 0) {
						level().addParticle(EamParticles.WARLOCK_RUNE, jx, jy + 0.2, jz, 0.0, 0.03, 0.0);
					}
				}
				case BATS -> {
					level().addParticle(DUSK_FLAME, jx, jy, jz, 0.0, 0.02, 0.0);
					if (random.nextInt(3) == 0) {
						level().addParticle(EamParticles.WARLOCK_SHADOW, jx, jy + 0.3, jz, 0.0, 0.02, 0.0);
					}
				}
				case RAISE -> {
					// Dusk flame drips from his lowered palms toward the ground.
					level().addParticle(DUSK_FLAME, jx, jy, jz, 0.0, -0.03, 0.0);
					if (castTick % 6 == 0) {
						level().addParticle(EamParticles.WARLOCK_RUNE, jx, jy - 0.2, jz, 0.0, -0.02, 0.0);
					}
				}
				case BLINK, NONE -> {
				}
			}
		}
	}

	/** Dying, he crumbles: ash flakes fall off all of him, and a last ember now and then. */
	private void ashParticles() {
		for (int i = 0; i < 4; i++) {
			level().addParticle(EamParticles.WARLOCK_ASH, getX() + random.nextGaussian() * 0.3, getY() + random.nextDouble() * getBbHeight(),
					getZ() + random.nextGaussian() * 0.3, random.nextGaussian() * 0.02, 0.0, random.nextGaussian() * 0.02);
		}
		if (random.nextInt(3) == 0) {
			level().addParticle(EamParticles.WARLOCK_SPARK, getX() + random.nextGaussian() * 0.3, getY() + random.nextDouble() * getBbHeight(),
					getZ() + random.nextGaussian() * 0.3, 0.0, 0.02, 0.0);
		}
	}

	/** The point in front of his right hand, where his missiles start. */
	Vec3 castingHand() {
		float yaw = yBodyRot * Mth.DEG_TO_RAD;
		double forwardX = -Mth.sin(yaw);
		double forwardZ = Mth.cos(yaw);
		return new Vec3(getX() + forwardX * 0.8 + forwardZ * 0.35, getY() + 1.6, getZ() + forwardZ * 0.8 - forwardX * 0.35);
	}

	/** Missile {@code index} of {@code count}, fanned out sideways and upward, curving in on the target. */
	void fireMissile(LivingEntity target, int index, int count, UndeadWarlockSettings.Missiles settings) {
		Vec3 from = castingHand();
		Vec3 toTarget = target.getBoundingBox().getCenter().subtract(from).normalize();
		float spread = (index - (count - 1) / 2.0F) * 35.0F * Mth.DEG_TO_RAD;
		Vec3 direction = toTarget.yRot(spread).add(0.0, 0.5, 0.0).normalize().scale(settings.speed());
		MagicMissile missile = new MagicMissile(level(), this, target, from, direction, settings);
		level().addFreshEntity(missile);
		playSound(SoundEvents.ILLUSIONER_CAST_SPELL, 1.0F, 1.3F + random.nextFloat() * 0.2F);
	}

	/** A gust in front of him: everything not undead in it is thrown back and a little up. */
	void gust(ServerLevel level, UndeadWarlockSettings.Wind wind) {
		Vec3 look = getLookAngle();
		Vec3 centre = position().add(0.0, 1.0, 0.0);
		List<LivingEntity> caught = level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(wind.reach()),
				entity -> entity != this && entity.isAlive() && !isUndeadAlly(entity) && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(entity)
						&& !LostCommander.commands(entity)
						&& entity.distanceToSqr(this) <= wind.reach() * wind.reach());
		for (LivingEntity entity : caught) {
			double dx = entity.getX() - getX();
			double dz = entity.getZ() - getZ();
			if (!UndeadWarlockLogic.inGust(dx, dz, look.x, look.z)) {
				continue;
			}
			Vec3 away = new Vec3(dx, 0.0, dz);
			away = away.lengthSqr() < 1.0E-4 ? new Vec3(look.x, 0.0, look.z) : away;
			double resist = 1.0 - entity.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
			if (wind.damage() > 0.0F) {
				entity.hurtServer(level, damageSources().mobAttack(this), wind.damage());
			}
			Vec3 push = away.normalize().scale(wind.push() * resist).add(0.0, wind.lift() * resist, 0.0);
			entity.setDeltaMovement(entity.getDeltaMovement().scale(0.2).add(push));
			entity.needsSync = true;
			entity.syncVelocity = true;
		}
		// The wave rolls out in front of him.
		Vec3 flat = new Vec3(look.x, 0.0, look.z).normalize();
		for (int i = 0; i < 36; i++) {
			// Strokes of wind fanned out over the gust's cone, flying out from his palms.
			double angle = (random.nextDouble() - 0.5) * 1.6;
			Vec3 dir = flat.yRot((float) angle);
			double speed = 0.45 + random.nextDouble() * 0.35;
			double y = centre.y + random.nextGaussian() * 0.35;
			level.sendParticles(EamParticles.WARLOCK_GUST, centre.x + dir.x * 0.6, y, centre.z + dir.z * 0.6, 0, dir.x, 0.04, dir.z, speed);
		}
		level.playSound(null, getX(), getY(), getZ(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.HOSTILE, 1.2F, 0.7F);
	}

	/** The Lost near him that have neither Speed nor Strength. */
	List<Lost> unbuffedLost(ServerLevel level, double radius) {
		return level.getEntitiesOfClass(Lost.class, getBoundingBox().inflate(radius),
				lost -> lost.isAlive() && !lost.hasEffect(MobEffects.SPEED) && !lost.hasEffect(MobEffects.STRENGTH));
	}

	/** Speed I for Lost far from the target, so they close in, Strength I for those already fighting. */
	void buff(ServerLevel level, LivingEntity target, UndeadWarlockSettings.Buff buff) {
		List<Lost> allies = level.getEntitiesOfClass(Lost.class, getBoundingBox().inflate(buff.radius()), Lost::isAlive);
		if (allies.isEmpty()) {
			return;
		}
		double distance = 0.0;
		for (Lost lost : allies) {
			distance += lost.distanceTo(target);
		}
		boolean haste = UndeadWarlockLogic.haste(distance / allies.size());
		for (Lost lost : allies) {
			lost.addEffect(new MobEffectInstance(haste ? MobEffects.SPEED : MobEffects.STRENGTH, buff.duration(), 0), this);
			blessed.add(lost.getUUID());
			level.sendParticles(haste ? HASTE_FLAME : MIGHT_FLAME, lost.getX(), lost.getY() + 1.0, lost.getZ(), 14, 0.3, 0.6, 0.3, 0.02);
			level.sendParticles(EamParticles.WARLOCK_RUNE, lost.getX(), lost.getY() + 2.2, lost.getZ(), 2, 0.2, 0.1, 0.2, 0.01);
		}
		level.playSound(null, getX(), getY(), getZ(), SoundEvents.ILLUSIONER_PREPARE_MIRROR, SoundSource.HOSTILE, 1.0F, 0.7F);
	}

	/** Vampire bats near him, already flying. */
	int batsNearby(ServerLevel level) {
		return level.getEntitiesOfClass(VampireBat.class, getBoundingBox().inflate(SQUAD_RANGE)).size();
	}

	/** A flock of vampire bats bursts out of the dark above him and goes for the target. */
	void summonBats(ServerLevel level, LivingEntity target, UndeadWarlockSettings.Bats bats) {
		int count = UndeadWarlockLogic.flockSize(bats.min(), bats.max(), random.nextDouble());
		Vec3 above = position().add(0.0, getBbHeight() + 0.8, 0.0);
		List<VampireBat> flock = VampireBatModule.summon(level, above, target, count);
		for (VampireBat bat : flock) {
			calledBats.add(bat.getUUID());
		}
		if (!flock.isEmpty()) {
			level.sendParticles(EamParticles.WARLOCK_SHADOW, above.x, above.y, above.z, 24, 0.6, 0.4, 0.6, 0.03);
			level.sendParticles(DUSK_FLAME, above.x, above.y, above.z, 8, 0.5, 0.3, 0.5, 0.02);
			level.playSound(null, above.x, above.y, above.z, EamSounds.VAMPIRE_BAT_SWARM, SoundSource.HOSTILE, 1.2F, 1.0F);
		}
	}

	// ---- Shadow step ----

	/** He sinks into crimson smoke and steps out of it on solid ground some way off, away from {@code target}. */
	void blink(ServerLevel level, LivingEntity target, UndeadWarlockSettings.Blink blink) {
		Vec3 from = position();
		Vec3 to = blinkSpot(level, target, blink);
		if (to == null) {
			return;
		}
		shadowPuff(level, from);
		teleportTo(to.x, to.y, to.z);
		getNavigation().stop();
		shadowPuff(level, to);
		level.playSound(null, from.x, from.y, from.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.9F, 0.45F);
		level.playSound(null, to.x, to.y, to.z, SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 1.2F, 0.5F);
	}

	private @Nullable Vec3 blinkSpot(ServerLevel level, LivingEntity target, UndeadWarlockSettings.Blink blink) {
		double awayX = getX() - target.getX();
		double awayZ = getZ() - target.getZ();
		for (int attempt = 0; attempt < 14; attempt++) {
			double[] offset = UndeadWarlockLogic.blinkOffset(awayX, awayZ, attempt, random.nextDouble(), blink.minDistance(), blink.maxDistance());
			BlockPos column = BlockPos.containing(getX() + offset[0], getY(), getZ() + offset[1]);
			for (int dy = 3; dy >= -4; dy--) {
				BlockPos pos = column.above(dy);
				BlockPos below = pos.below();
				if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP) && level.getFluidState(pos).isEmpty()
						&& level.noCollision(this, getType().getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))) {
					return Vec3.atBottomCenterOf(pos);
				}
			}
		}
		return null;
	}

	private static void shadowPuff(ServerLevel level, Vec3 at) {
		level.sendParticles(EamParticles.WARLOCK_SHADOW, at.x, at.y + 1.0, at.z, 18, 0.35, 0.6, 0.35, 0.02);
		level.sendParticles(EamParticles.WARLOCK_SPARK, at.x, at.y + 1.0, at.z, 10, 0.3, 0.6, 0.3, 0.06);
	}

	// ---- Raising the fallen ----

	/** A Lost fell near him: while he fights, he may raise him. Raised ones stay dead. */
	void noteFallen(Lost lost, UndeadWarlockSettings.Raise raise) {
		if (lost.raised() || getTarget() == null || distanceToSqr(lost) > raise.radius() * raise.radius()) {
			return;
		}
		fallen.add(new Fallen(lost.position(), lost.role(), level().getGameTime()));
		if (fallen.size() > 8) {
			fallen.remove(0);
		}
	}

	/** Whether he may raise a fallen Lost now: one lies near, fresh enough, and he has not raised his share this fight. */
	boolean canRaise(UndeadWarlockSettings.Raise raise) {
		return raisedThisFight < raise.perFight() && freshestFallen() != null;
	}

	private @Nullable Fallen freshestFallen() {
		UndeadWarlockSettings.Raise raise = UndeadWarlockModule.settings().raise();
		long now = level().getGameTime();
		fallen.removeIf(body -> now - body.time() > raise.corpseTicks());
		Fallen best = null;
		for (Fallen body : fallen) {
			if (body.pos().distanceToSqr(position()) <= raise.radius() * raise.radius()) {
				best = body;
			}
		}
		return best;
	}

	/** One tick of the raising: the ground stirs where the dead man lies, and on the spell's tick he gets up. */
	void raiseTick(ServerLevel level, int tick, UndeadWarlockSettings.Raise raise) {
		Fallen body = raising;
		if (body == null) {
			return;
		}
		Vec3 at = body.pos();
		if (tick % 3 == 0) {
			level.sendParticles(DUSK_FLAME, at.x, at.y + 0.1, at.z, 3, 0.4, 0.05, 0.4, 0.01);
			level.sendParticles(EamParticles.WARLOCK_SHADOW, at.x, at.y + 0.2, at.z, 1, 0.3, 0.05, 0.3, 0.01);
		}
		if (tick != WarlockSpell.RAISE.release()) {
			return;
		}
		fallen.remove(body);
		raising = null;
		Lost risen = EamEntities.LOST.create(level, EntitySpawnReason.MOB_SUMMONED);
		if (risen == null) {
			return;
		}
		risen.snapTo(at.x, at.y, at.z, random.nextFloat() * 360.0F, 0.0F);
		if (!level.noCollision(risen)) {
			return;
		}
		UUID squad = leader != null ? leader : getUUID();
		risen.finalizeSpawn(level, level.getCurrentDifficultyAt(risen.blockPosition()), EntitySpawnReason.MOB_SUMMONED,
				Lost.garrison(UndeadWarlockLogic.raisedRole(body.role()), squad));
		risen.markRaised(UndeadWarlockLogic.raisedHealth(risen.getMaxHealth(), raise.healthFraction()));
		LivingEntity target = getTarget();
		if (target != null) {
			risen.setTarget(target);
		}
		level.addFreshEntityWithPassengers(risen);
		raisedThisFight++;
		level.sendParticles(EamParticles.WARLOCK_SHADOW, at.x, at.y + 0.8, at.z, 20, 0.4, 0.6, 0.4, 0.03);
		level.sendParticles(DUSK_FLAME, at.x, at.y + 0.5, at.z, 12, 0.3, 0.6, 0.3, 0.03);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.HOSTILE, 1.0F, 0.6F);
	}

	/** A blow breaks the raising: the dark spills out of his hands and the dead man stays down for now. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt && isAlive() && spell() == WarlockSpell.RAISE) {
			Fallen body = raising;
			if (body != null) {
				level.sendParticles(EamParticles.WARLOCK_BURST, body.pos().x, body.pos().y + 0.3, body.pos().z, 1, 0.0, 0.0, 0.0, 0.0);
			}
			level.sendParticles(EamParticles.WARLOCK_SMOKE, getX(), getY() + 1.0, getZ(), 8, 0.3, 0.3, 0.3, 0.03);
			level.playSound(null, getX(), getY(), getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 1.2F, 1.4F);
			UndeadWarlockSettings settings = UndeadWarlockModule.settings();
			endSpell(settings.raise().interruptedCooldown(), settings.spellGap());
		}
		return hurt;
	}

	// ---- Death ----

	/** He crumbles to ash: his bats scatter and his blessing leaves the Lost. */
	@Override
	public void die(DamageSource source) {
		super.die(source);
		if (!crumbled && isDeadOrDying() && level() instanceof ServerLevel level) {
			crumbled = true;
			crumble(level);
		}
	}

	private void crumble(ServerLevel level) {
		level.sendParticles(EamParticles.WARLOCK_ASH, getX(), getY() + 1.0, getZ(), 40, 0.35, 0.7, 0.35, 0.02);
		level.sendParticles(EamParticles.WARLOCK_SHADOW, getX(), getY() + 1.0, getZ(), 10, 0.3, 0.6, 0.3, 0.02);
		level.playSound(null, getX(), getY(), getZ(), SoundEvents.SAND_BREAK, SoundSource.HOSTILE, 1.0F, 0.6F);
		for (UUID id : calledBats) {
			if (level.getEntity(id) instanceof VampireBat bat && bat.isAlive()) {
				bat.scatter(position());
			}
		}
		calledBats.clear();
		int duration = UndeadWarlockModule.settings().buff().duration();
		for (UUID id : blessed) {
			if (level.getEntity(id) instanceof Lost lost && lost.isAlive()) {
				boolean lifted = dispel(lost, MobEffects.SPEED, duration) | dispel(lost, MobEffects.STRENGTH, duration);
				if (lifted) {
					level.sendParticles(EamParticles.WARLOCK_SMOKE, lost.getX(), lost.getY() + 1.2, lost.getZ(), 5, 0.25, 0.4, 0.25, 0.01);
				}
			}
		}
		blessed.clear();
	}

	/** Takes off his blessing: an effect no longer than his own, so a stronger or longer one from elsewhere stays. */
	private static boolean dispel(Lost lost, Holder<MobEffect> effect, int duration) {
		MobEffectInstance instance = lost.getEffect(effect);
		if (instance == null || instance.getAmplifier() > 0 || instance.getDuration() > duration) {
			return false;
		}
		return lost.removeEffect(effect);
	}

	private static boolean isUndeadAlly(LivingEntity entity) {
		return entity instanceof Lost || entity instanceof UndeadWarlock || entity instanceof VampireBat;
	}

	// ---- Squad ----

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		for (int i = 0; i < cooldowns.length; i++) {
			if (cooldowns[i] > 0) {
				cooldowns[i]--;
			}
		}
		LivingEntity target = getTarget();
		combatTicks = target != null && target.isAlive() ? combatTicks + 1 : 0;
		if (combatTicks == 0) {
			raisedThisFight = 0;
			fallen.clear();
		}
		if (--shareRefresh <= 0) {
			shareRefresh = SHARE_INTERVAL;
			shareTarget(level);
		}
	}

	/** He fights whom the Lost around him fight, and they fight whom he fights. */
	private void shareTarget(ServerLevel level) {
		List<Lost> near = level.getEntitiesOfClass(Lost.class, getBoundingBox().inflate(SQUAD_RANGE), Lost::isAlive);
		LivingEntity own = getTarget();
		if (own == null || !own.isAlive()) {
			for (Lost lost : near) {
				LivingEntity target = lost.getTarget();
				if (target != null && target.isAlive() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(target)) {
					setTarget(target);
					return;
				}
			}
			return;
		}
		if (EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(own)) {
			for (Lost lost : near) {
				LivingEntity target = lost.getTarget();
				if (target == null || !target.isAlive()) {
					lost.setTarget(own);
				}
			}
		}
	}

	// ---- Saving ----

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.storeNullable("Leader", UUIDUtil.CODEC, leader);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		leader = input.read("Leader", UUIDUtil.CODEC).orElse(null);
	}

	// ---- Sounds: a husk's, deep and hoarse ----

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.HUSK_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.HUSK_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.HUSK_DEATH;
	}

	@Override
	public float getVoicePitch() {
		return super.getVoicePitch() * 0.7F;
	}
}
