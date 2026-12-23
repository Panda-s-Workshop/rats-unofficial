package com.github.alexthe666.rats.server.entity.misc;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.core.registries.BuiltInRegistries;
import com.github.alexthe666.rats.RatConfig;
import com.github.alexthe666.rats.RatsMod;
import com.github.alexthe666.rats.data.tags.RatsEntityTags;
import com.github.alexthe666.rats.registry.*;
import com.github.alexthe666.rats.server.entity.ai.goal.PlagueDoctorFollowGolemGoal;
import com.github.alexthe666.rats.server.entity.monster.boss.BlackDeath;
import com.github.alexthe666.rats.server.entity.projectile.PurifyingLiquid;
import com.github.alexthe666.rats.server.entity.rat.Rat;
import com.github.alexthe666.rats.server.misc.PlagueDoctorTrades;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.monster.illager.Evoker;
import net.minecraft.world.entity.monster.illager.Illusioner;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.entity.monster.illager.Vindicator;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.Objects;
import java.util.function.Predicate;
import net.minecraft.network.syncher.SynchedEntityData;

public class PlagueDoctor extends AbstractVillager implements RangedAttackMob {

	private static final EntityDataAccessor<Boolean> WILL_DESPAWN = SynchedEntityData.defineId(PlagueDoctor.class, EntityDataSerializers.BOOLEAN);
	// 26.1: entity type tags are checked through the registry holder now
	private static final Predicate<LivingEntity> PLAGUE_PREDICATE = entity -> entity != null && (entity.hasEffect(RatsEffectRegistry.PLAGUE) || entity.typeHolder().is(RatsEntityTags.PLAGUE_LEGION) || (entity instanceof Rat rat && rat.hasPlague()));

	private BlockPos wanderTarget;
	private int despawnDelay;
	private boolean eating = false;
	private int munchCounter;
	private boolean restockedToday;

	private int invisPotionCooldown = 0;

	public PlagueDoctor(EntityType<? extends AbstractVillager> type, Level level) {
		super(type, level);
		((GroundPathNavigation) this.getNavigation()).setCanOpenDoors(true);
		this.setCanPickUpLoot(true);
	}


	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));

		this.goalSelector.addGoal(1, new UseItemGoal<>(
			this,
			PotionContents.createItemStack(Items.POTION, Potions.INVISIBILITY),
			RatsSoundRegistry.PLAGUE_DOCTOR_DISAPPEAR.get(),
			doctor -> !this.level().isBrightOutside()
				&& !doctor.isInvisible()
				&& !doctor.isUsingItem()
				&& this.invisPotionCooldown <= 0
		));

		this.goalSelector.addGoal(1, new UseItemGoal<>(
			this,
			new ItemStack(Items.MILK_BUCKET),
			RatsSoundRegistry.PLAGUE_DOCTOR_REAPPEAR.get(),
			doctor -> this.level().isBrightOutside()
				&& doctor.isInvisible()
				&& !doctor.isUsingItem()
				&& this.invisPotionCooldown <= 0
		));

		this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Zombie.class, 8.0F, 1.1D, 1.35D));
		this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Evoker.class, 12.0F, 1.1D, 1.35D));
		this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Vindicator.class, 8.0F, 1.1D, 1.35D));
		this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Vex.class, 8.0F, 1.1D, 1.35D));
		this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Pillager.class, 15.0F, 1.1D, 1.35D));
		this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Illusioner.class, 12.0F, 1.1D, 1.35D));
		this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Zoglin.class, 10.0F, 1.1D, 1.35D));
		this.goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
		this.goalSelector.addGoal(1, new PanicGoal(this, 1.0D));
		this.goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
		this.goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0D, 60, 10.0F));
		this.goalSelector.addGoal(2, new PlagueDoctor.MoveToGoal(this, 2.0D, 1.2D));
		this.goalSelector.addGoal(3, new PlagueDoctorFollowGolemGoal(this));
		this.goalSelector.addGoal(4, new TemptGoal(this, 1.2D, Ingredient.of(Blocks.POPPY), false));
		this.goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 1.0D));
		this.goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 1.0D));
		this.goalSelector.addGoal(9, new InteractGoal(this, Player.class, 3.0F, 1.0F));
		this.goalSelector.addGoal(10, new LookAtPlayerGoal(this, Mob.class, 8.0F));

		// 26.1: target goal selectors are TargetingConditions.Selector (target, level) instead of Predicate<LivingEntity>
		this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, ZombieVillager.class, 0, true, false, (entity, level) -> entity instanceof ZombieVillager villager && villager.isAlive() && !villager.isConverting()));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 0, false, false, (entity, level) -> PLAGUE_PREDICATE.test(entity)));
	}

	@Nullable
	@Override
	public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob mob) {
		return null;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(WILL_DESPAWN, false);
	}

	public boolean willDespawn() {
		return this.getEntityData().get(WILL_DESPAWN) && !this.isPersistenceRequired();
	}

	public void setWillDespawn(boolean despawn) {
		this.getEntityData().set(WILL_DESPAWN, despawn);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, 20.0D)
				.add(Attributes.MOVEMENT_SPEED, 0.25D)
				// 26.1: TemptGoal reads the TEMPT_RANGE attribute; non-Animal mobs must add it themselves.
				.add(Attributes.TEMPT_RANGE, 10.0D);
	}

	@Override
	public void aiStep() {
		super.aiStep();

		if (invisPotionCooldown > 0) {
			invisPotionCooldown--;
		}

		if (this.isUsingItem() && (this.getUseItem().is(Items.POTION) || this.getUseItem().is(Items.MILK_BUCKET))) {
			invisPotionCooldown = 200;
		}

		if (!this.level().isClientSide()) {

			if (this.willDespawn()) {
				this.handleDespawn();
			}

			if (this.getHealth() < this.getMaxHealth()
				&& this.getItemInHand(InteractionHand.MAIN_HAND).has(net.minecraft.core.component.DataComponents.FOOD)
				&& this.getRandom().nextInt(25) == 0) {
				this.eating = true;
			}

			if (!this.willDespawn()) {

				if (this.level().isDarkOutside() && this.restockedToday) {
					this.restockedToday = false;
				}

				boolean hasExhaustedTrades = true;

				for (MerchantOffer offer : this.getOffers()) {
					if (!offer.isOutOfStock()) {
						hasExhaustedTrades = false;
						break;
					}
				}

				if (!this.restockedToday && hasExhaustedTrades && this.level().isBrightOutside()) {
					for (MerchantOffer merchantoffer : this.getOffers()) {
						merchantoffer.resetUses();
					}
					this.restockedToday = true;
				}
			}
		}

		if (this.getTarget() != null && (!this.getTarget().isAlive() || !PLAGUE_PREDICATE.test(this.getTarget()))) {
			this.setTarget(null);
		}

		if (this.eating) {
			ItemStack stack = this.getItemInHand(InteractionHand.MAIN_HAND);

			if (this.tickCount % 4 == 0) {
				this.munchCounter++;
				// 26.1: per-stack eating sound now lives on the CONSUMABLE component
				net.minecraft.world.item.component.Consumable consumable = stack.get(net.minecraft.core.component.DataComponents.CONSUMABLE);
				this.playSound(consumable != null && consumable.sound().isPresent() ? consumable.sound().get().value() : SoundEvents.GENERIC_EAT.value(), 0.75F,
					1.0F + (this.getRandom().nextFloat() - this.getRandom().nextFloat()) * 0.4F);
				this.gameEvent(GameEvent.EAT);
				this.level().broadcastEntityEvent(this, (byte) 77);
			}

			if (this.munchCounter == 10 && stack.has(net.minecraft.core.component.DataComponents.FOOD)) {
				net.minecraft.world.food.FoodProperties food =
					stack.get(net.minecraft.core.component.DataComponents.FOOD);

				if (food != null) {
					this.heal(food.nutrition());

					// 26.1: food effects moved from FoodProperties to the CONSUMABLE component's consume effects
					net.minecraft.world.item.component.Consumable consumable = stack.get(net.minecraft.core.component.DataComponents.CONSUMABLE);
					if (consumable != null) {
						for (net.minecraft.world.item.consume_effects.ConsumeEffect effect : consumable.onConsumeEffects()) {
							if (effect instanceof net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect applied && this.getRandom().nextFloat() < applied.probability()) {
								for (net.minecraft.world.effect.MobEffectInstance instance : applied.effects()) {
									this.addEffect(new net.minecraft.world.effect.MobEffectInstance(instance));
								}
							}
						}
					}
				}

				stack.shrink(1);
				this.munchCounter = 0;
				this.eating = false;
			}
		}
	}

	private void dropItemStack(ItemStack stack) {
		ItemEntity itementity = new ItemEntity(this.level(), this.getX(), this.getY(), this.getZ(), stack);
		this.level().addFreshEntity(itementity);
	}

	private void dropItem(ItemStack stack) {
		if (!stack.isEmpty() && !this.level().isClientSide()) {
			ItemEntity itementity = new ItemEntity(this.level(), this.getX() + this.getLookAngle().x(), this.getY() + 1.0D, this.getZ() + this.getLookAngle().z(), stack);
			itementity.setPickUpDelay(40);
			// 1.21: ItemEntity.setThrower now takes Entity, not UUID.
			itementity.setThrower(this);
			this.level().addFreshEntity(itementity);
		}
	}

	public boolean canHoldItem(ItemStack stack) {
		Item item = stack.getItem();
		ItemStack itemstack = this.getItemBySlot(EquipmentSlot.MAINHAND);
		return itemstack.isEmpty() || (item.components().has(net.minecraft.core.component.DataComponents.FOOD) && !itemstack.has(net.minecraft.core.component.DataComponents.FOOD));
	}

	@Override
	public void handleEntityEvent(byte id) {
		if (id == 77) {
			ItemStack stack = this.getItemBySlot(EquipmentSlot.MAINHAND);
			if (!stack.isEmpty()) {
				for (int i = 0; i < 8; ++i) {
					Vec3 vec3 = new Vec3((this.getRandom().nextFloat() - 0.5D) * 0.1D, Math.random() * 0.1D + 0.1D, 0.0D);
					vec3 = vec3.xRot(-this.getXRot() * Mth.DEG_TO_RAD);
					vec3 = vec3.yRot(-this.getYHeadRot() * Mth.DEG_TO_RAD);
					double d0 = -this.getRandom().nextFloat() * 0.6D - 0.3D;
					Vec3 vec31 = new Vec3((this.getRandom().nextFloat() - 0.5D) * 0.2D, d0, 0.6D);
					vec31 = vec31.xRot(-this.getXRot() * Mth.DEG_TO_RAD);
					vec31 = vec31.yRot(-this.getYHeadRot() * Mth.DEG_TO_RAD);
					vec31 = vec31.add(this.getX(), this.getEyeY(), this.getZ());
					// 26.1: ItemParticleOption takes an ItemStackTemplate instead of an ItemStack
					ItemParticleOption particle = new ItemParticleOption(ParticleTypes.ITEM, net.minecraft.world.item.ItemStackTemplate.fromNonEmptyStack(stack));
					if (this.level() instanceof ServerLevel server)
						server.sendParticles(particle, vec31.x(), vec31.y(), vec31.z(), 1, vec3.x(), vec3.y() + 0.05D, vec3.z(), 0.0D);
					else
						this.level().addParticle(particle, vec31.x(), vec31.y(), vec31.z(), vec3.x(), vec3.y() + 0.05D, vec3.z());
				}
			}
		} else {
			super.handleEntityEvent(id);
		}

	}

	@Override
	public void addAdditionalSaveData(ValueOutput compound) {
		super.addAdditionalSaveData(compound);
		compound.putInt("DespawnDelay", this.despawnDelay);
		compound.putBoolean("WillDespawn", this.willDespawn());
		compound.putBoolean("RestockedToday", this.restockedToday);
		compound.storeNullable("WanderTarget", BlockPos.CODEC, this.wanderTarget);
	}

	@Override
	public void readAdditionalSaveData(ValueInput compound) {
		super.readAdditionalSaveData(compound);
		this.despawnDelay = compound.getIntOr("DespawnDelay", 0);
		this.setWillDespawn(compound.getBooleanOr("WillDespawn", false));
		this.restockedToday = compound.getBooleanOr("RestockedToday", false);
		this.wanderTarget = compound.read("WanderTarget", BlockPos.CODEC).orElse(null);

		this.setAge(Math.max(0, this.getAge()));
	}

	@Override
	public boolean removeWhenFarAway(double distanceToClosestPlayer) {
		return false;
	}

	public void setDespawnDelay(int delay) {
		this.despawnDelay = delay;
	}

	private void handleDespawn() {
		if (this.willDespawn() && !this.isTrading() && --this.despawnDelay <= 0) {
			this.playSound(RatsSoundRegistry.PLAGUE_DOCTOR_DISAPPEAR.get());
			this.discard();
		}
	}

	@Override
	public int getAmbientSoundInterval() {
		return 400;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return this.isTrading() ? SoundEvents.VILLAGER_TRADE : SoundEvents.VILLAGER_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.VILLAGER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.VILLAGER_DEATH;
	}

	// 26.1: LivingEntity.getDrinkingSound(ItemStack) hook was removed (drink sounds come from the CONSUMABLE component);
	// the custom disappear/reappear sounds are still played by the UseItemGoals registered above.

	@Override
	public void performRangedAttack(LivingEntity target, float distanceFactor) {
		double d0 = target.getY() + (double) target.getEyeHeight() - 1.1D;
		double d1 = target.getX() + target.getDeltaMovement().x() - this.getX();
		double d2 = d0 - this.getY();
		double d3 = target.getZ() + target.getDeltaMovement().z() - this.getZ();
		float f = Mth.sqrt((float) (d1 * d1 + d3 * d3));
		PurifyingLiquid entitypotion = new PurifyingLiquid(this.level(), this, false);
		entitypotion.setXRot(entitypotion.getXRot() + 20.0F);
		entitypotion.shoot(d1, d2 + (double) (f * 0.2F), d3, 0.75F, 8.0F);
		this.level().playSound(null, this.getX(), this.getY(), this.getZ(), RatsSoundRegistry.PLAGUE_DOCTOR_THROW.get(), this.getSoundSource(), 1.0F, 0.8F + this.getRandom().nextFloat() * 0.4F);
		this.level().addFreshEntity(entitypotion);
	}

	@Override
	public void thunderHit(ServerLevel level, LightningBolt lightning) {
		if (RatConfig.blackDeathLightning) {
			if (this.isAlive() && level.getCurrentDifficultyAt(this.blockPosition()).getDifficulty() != Difficulty.PEACEFUL) {
				BlackDeath death = new BlackDeath(RatsEntityRegistry.BLACK_DEATH.get(), level);
				death.snapTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot());
				EventHooks.finalizeMobSpawn(death, level, level.getCurrentDifficultyAt(this.blockPosition()), EntitySpawnReason.CONVERSION, null);
				death.setNoAi(this.isNoAi());
				if (!this.getMainHandItem().isEmpty()) {
					this.spawnAtLocation(level, this.getMainHandItem());
				}
				if (this.hasCustomName()) {
					death.setCustomName(this.getCustomName());
				}
				level.addFreshEntity(death);
				for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, new AABB(death.blockPosition()).inflate(16.0D))) {
					RatsAdvancementsRegistry.BLACK_DEATH_SUMMONED.get().trigger(player);
				}
				this.discard();
			}
		}
	}

	@Override
	protected void rewardTradeXp(MerchantOffer offer) {
		if (offer.shouldRewardExp()) {
			this.level().addFreshEntity(new ExperienceOrb(this.level(), this.getX(), this.getY() + 0.5D, this.getZ(), offer.getXp()));
		}
	}

	@Nullable
	public BlockPos getWanderTarget() {
		return wanderTarget;
	}

	public void setWanderTarget(@Nullable BlockPos blockpos1) {
		this.wanderTarget = blockpos1;
	}

	public class MoveToGoal extends Goal {
		final PlagueDoctor plagueDoctor;
		final double range;
		final double speed;

		MoveToGoal(PlagueDoctor doctor, double followRange, double speedModifier) {
			this.plagueDoctor = doctor;
			this.range = followRange;
			this.speed = speedModifier;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		public void stop() {
			this.plagueDoctor.setWanderTarget(null);
			PlagueDoctor.this.getNavigation().stop();
		}

		public boolean canUse() {
			BlockPos blockpos = this.plagueDoctor.getWanderTarget();
			return blockpos != null && this.isInRange(blockpos, this.range);
		}

		public void tick() {
			BlockPos blockpos = this.plagueDoctor.getWanderTarget();
			if (blockpos != null && PlagueDoctor.this.getNavigation().isDone()) {
				if (this.isInRange(blockpos, 10.0D)) {
					Vec3 vec3d = (new Vec3((double) blockpos.getX() - this.plagueDoctor.getX(), (double) blockpos.getY() - this.plagueDoctor.getY(), (double) blockpos.getZ() - this.plagueDoctor.getZ())).normalize();
					Vec3 vec3d1 = vec3d.scale(10.0D).add(this.plagueDoctor.getX(), this.plagueDoctor.getY(), this.plagueDoctor.getZ());
					PlagueDoctor.this.getNavigation().moveTo(vec3d1.x, vec3d1.y, vec3d1.z, this.speed);
				} else {
					PlagueDoctor.this.getNavigation().moveTo(blockpos.getX(), blockpos.getY(), blockpos.getZ(), this.speed);
				}
			}

		}

		private boolean isInRange(BlockPos pos, double range) {
			return !pos.closerToCenterThan(this.plagueDoctor.position(), range);
		}
	}

	@Override
	public boolean showProgressBar() {
		return false;
	}

	// 26.1: vanilla's VillagerTrades.ItemListing plumbing was replaced by data-driven TradeSets;
	// the mod keeps programmatic trades via PlagueDoctorTrades.ItemListing and this local helper.
	private void addOffersFromItemListings(MerchantOffers offers, PlagueDoctorTrades.ItemListing[] listings, int maxNumbers) {
		java.util.Set<Integer> set = new java.util.HashSet<>();
		if (listings.length > maxNumbers) {
			while (set.size() < maxNumbers) {
				set.add(this.getRandom().nextInt(listings.length));
			}
		} else {
			for (int i = 0; i < listings.length; i++) {
				set.add(i);
			}
		}

		for (Integer index : set) {
			MerchantOffer offer = listings[index].getOffer(this, this.getRandom());
			if (offer != null) {
				offers.add(offer);
			}
		}
	}

	@Override
	protected void updateTrades(ServerLevel level) {
		PlagueDoctorTrades.ItemListing[] level1 = PlagueDoctorTrades.PLAGUE_DOCTOR_TRADES.get(1);
		PlagueDoctorTrades.ItemListing[] level2 = PlagueDoctorTrades.PLAGUE_DOCTOR_TRADES.get(2);
		// Defensive guard: avoid Random.nextInt(0) if either tier is missing or empty.
		if (level1 == null || level2 == null || level2.length == 0) {
			return;
		}
		MerchantOffers merchantoffers = this.getOffers();
		this.addOffersFromItemListings(merchantoffers, level1, 5);
		int i = this.getRandom().nextInt(level2.length);
		int j = this.getRandom().nextInt(level2.length);
		int k = this.getRandom().nextInt(level2.length);
			int rolls = 0;
			while ((j == i) && rolls < 100) {
				j = this.getRandom().nextInt(level2.length);
				rolls++;
			}
			rolls = 0;
			while ((k == i || k == j) && rolls < 100) {
				k = this.getRandom().nextInt(level2.length);
				rolls++;
			}
			PlagueDoctorTrades.ItemListing rareTrade1 = level2[i];
			PlagueDoctorTrades.ItemListing rareTrade2 = level2[j];
			PlagueDoctorTrades.ItemListing rareTrade3 = level2[k];
			MerchantOffer merchantoffer1 = rareTrade1.getOffer(this, this.getRandom());
			if (merchantoffer1 != null) {
				merchantoffers.add(merchantoffer1);
			}
			MerchantOffer merchantoffer2 = rareTrade2.getOffer(this, this.getRandom());
			if (merchantoffer2 != null) {
				merchantoffers.add(merchantoffer2);
			}
			MerchantOffer merchantoffer3 = rareTrade3.getOffer(this, this.getRandom());
			if (merchantoffer3 != null) {
				merchantoffers.add(merchantoffer3);
			}

		if (!RatsMod.RATLANTIS_DATAPACK_ENABLED && this.willDespawn()) {
			merchantoffers.add(PlagueDoctorTrades.COMBINER_TRADE.getOffer(this, this.getRandom()));
			merchantoffers.add(PlagueDoctorTrades.SEPARATOR_TRADE.getOffer(this, this.getRandom()));
			merchantoffers.add(PlagueDoctorTrades.UPGRADE_COMBINED_TRADE.getOffer(this, this.getRandom()));
		}
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack itemstack = player.getItemInHand(hand);
		if (itemstack.is(RatsItemRegistry.PLAGUE_TOME.get())) {
			if (!this.isBaby() && this.level() instanceof ServerLevel serverLevel) {
				BlackDeath death = new BlackDeath(RatsEntityRegistry.BLACK_DEATH.get(), serverLevel);
				death.snapTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot());
				EventHooks.finalizeMobSpawn(death, serverLevel, serverLevel.getCurrentDifficultyAt(death.blockPosition()), EntitySpawnReason.TRIGGERED, null);
				if (this.hasCustomName()) {
					death.setCustomName(this.getCustomName());
				}
				if (!this.getMainHandItem().isEmpty()) {
					this.spawnAtLocation(serverLevel, this.getMainHandItem());
				}
				this.level().addFreshEntity(death);
				RatsAdvancementsRegistry.BLACK_DEATH_SUMMONED.get().trigger((ServerPlayer) player);
				this.level().playSound(null, this.blockPosition(), RatsSoundRegistry.BLACK_DEATH_SUMMON.get(), SoundSource.HOSTILE, 1.5F, 1.0F);
				this.discard();
				if (!player.isCreative()) {
					itemstack.shrink(1);
				}
				return InteractionResult.SUCCESS;
			}
		} else if (!itemstack.is(Items.VILLAGER_SPAWN_EGG) && !itemstack.is(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(RatsMod.MODID, "plague_doctor_spawn_egg"))) &&
				this.isAlive() && !this.isTrading() && !this.isBaby()) {
			if (hand == InteractionHand.MAIN_HAND) {
				player.awardStat(Stats.TALKED_TO_VILLAGER);
			}
			// AbstractVillager.getOffers() throws on the client when offers haven't been synced yet.
			// Defer the empty-offers check and trade-screen open to the server; the client just returns SUCCESS
			// so the interaction packet flows to the server.
			if (this.level().isClientSide()) {
				return InteractionResult.SUCCESS;
			}
			if (this.getOffers().isEmpty()) {
				return super.mobInteract(player, hand);
			}
			this.setTradingPlayer(player);
			this.openTradingScreen(player, this.getDisplayName(), 1);
			return InteractionResult.SUCCESS;
		}
		return super.mobInteract(player, hand);
	}
}
