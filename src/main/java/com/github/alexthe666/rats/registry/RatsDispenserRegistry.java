package com.github.alexthe666.rats.registry;

import com.github.alexthe666.rats.RatsMod;
import com.github.alexthe666.rats.server.block.RatTrapBlock;
import com.github.alexthe666.rats.server.block.RatlanteanAutomatonHeadBlock;
import com.github.alexthe666.rats.server.block.entity.RatTrapBlockEntity;
import com.github.alexthe666.rats.server.entity.misc.PlagueDoctor;
import com.github.alexthe666.rats.server.entity.monster.boss.BlackDeath;
import com.github.alexthe666.rats.server.entity.rat.TamedRat;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DropItemDispenseBehavior;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/**
 * 26.4: DispenserBlock.registerBehavior is gone. An item points to an entry of the minecraft:dispense_behavior datapack
 * registry (data/rats/dispense_behavior) with its DISPENSE_BEHAVIOR component; the entry lists the behaviours to try in
 * order, and this class registers the ones that only Rats has.
 */
public class RatsDispenserRegistry {

	//- rattling gun
	//- plague scythe? idea is it would shoot plague clouds, taking 1 dura per shot
	//- cage deco?

	// 1.21.1 dropped/relocated AbstractProjectileDispenseBehavior. The original 1.20.1 build
	// dispensed CHEESE_CANNONBALL / RAT_CAPTURE_NET / PURIFYING_LIQUID / CRIMSON_FLUID /
	// VIAL_OF_SENTIENCE as projectiles via that helper. They are still functional as throwable
	// items in the player's hand; only the dispenser-block convenience is missing.

	public static final DeferredRegister<MapCodec<? extends DispenseBehavior>> DISPENSE_BEHAVIORS = DeferredRegister.create(Registries.DISPENSE_BEHAVIOR_TYPE, RatsMod.MODID);

	static {
		DISPENSE_BEHAVIORS.register("spawn_ratlantean_automaton", () -> SpawnAutomaton.CODEC);
		DISPENSE_BEHAVIORS.register("apply_ratbow_essence", () -> ApplyRatbowEssence.CODEC);
		DISPENSE_BEHAVIORS.register("dye_rat", () -> DyeRat.CODEC);
		DISPENSE_BEHAVIORS.register("convert_to_plague_doctor", () -> ConvertToPlagueDoctor.CODEC);
		DISPENSE_BEHAVIORS.register("convert_to_black_death", () -> ConvertToBlackDeath.CODEC);
		DISPENSE_BEHAVIORS.register("bait_rat_trap", () -> BaitRatTrap.CODEC);
	}

	private static final ResourceKey<List<DispenseBehavior>> HAT = key("hat");
	private static final ResourceKey<List<DispenseBehavior>> MARBLED_CHEESE_RAT_HEAD = key("marbled_cheese_rat_head");
	private static final ResourceKey<List<DispenseBehavior>> RATBOW_ESSENCE = key("ratbow_essence");
	private static final ResourceKey<List<DispenseBehavior>> DYE = key("dye");
	private static final ResourceKey<List<DispenseBehavior>> PLAGUE_DOCTORATE = key("plague_doctorate");
	private static final ResourceKey<List<DispenseBehavior>> PLAGUE_TOME = key("plague_tome");
	private static final ResourceKey<List<DispenseBehavior>> CHEESE = key("cheese");

	private static ResourceKey<List<DispenseBehavior>> key(String name) {
		return ResourceKey.create(Registries.DISPENSE_BEHAVIOR, Identifier.fromNamespaceAndPath(RatsMod.MODID, name));
	}

	public static void setDispenseBehaviors(ModifyDefaultComponentsEvent event) {
		dispensed(event, RatsItemRegistry.ARCHEOLOGIST_HAT.get(), HAT);
		dispensed(event, RatsItemRegistry.FARMER_HAT.get(), HAT);
		dispensed(event, RatsItemRegistry.FISHERMAN_HAT.get(), HAT);
		dispensed(event, RatsItemRegistry.RAT_FEZ.get(), HAT);
		dispensed(event, RatsItemRegistry.TOP_HAT.get(), HAT);
		dispensed(event, RatsItemRegistry.SANTA_HAT.get(), HAT);
		dispensed(event, RatsItemRegistry.HALO_HAT.get(), HAT);
		dispensed(event, RatsItemRegistry.PARTY_HAT.get(), HAT);
		dispensed(event, RatsItemRegistry.PIRAT_HAT.get(), HAT);
		dispensed(event, RatsItemRegistry.RAT_KING_CROWN.get(), HAT);
		dispensed(event, RatsItemRegistry.PLAGUE_DOCTOR_MASK.get(), HAT);
		dispensed(event, RatsItemRegistry.BLACK_DEATH_MASK.get(), HAT);
		dispensed(event, RatsItemRegistry.EXTERMINATOR_HAT.get(), HAT);
		dispensed(event, RatlantisItemRegistry.AVIATOR_HAT.get(), HAT);
		dispensed(event, RatlantisItemRegistry.GHOST_PIRAT_HAT.get(), HAT);
		dispensed(event, RatlantisItemRegistry.MILITARY_HAT.get(), HAT);

		dispensed(event, RatlantisBlockRegistry.MARBLED_CHEESE_RAT_HEAD.get(), MARBLED_CHEESE_RAT_HEAD);
		dispensed(event, RatsItemRegistry.RATBOW_ESSENCE.get(), RATBOW_ESSENCE);
		dispensed(event, RatsItemRegistry.PLAGUE_DOCTORATE.get(), PLAGUE_DOCTORATE);
		dispensed(event, RatsItemRegistry.PLAGUE_TOME.get(), PLAGUE_TOME);
		dispensed(event, RatsItemRegistry.CHEESE.get(), CHEESE);
		event.modifyMatching((item, components) -> item instanceof DyeItem, (components, context, item) -> components.set(DataComponents.DISPENSE_BEHAVIOR, context.getOrThrow(DYE)));
	}

	private static void dispensed(ModifyDefaultComponentsEvent event, ItemLike item, ResourceKey<List<DispenseBehavior>> behavior) {
		event.modify(item, (components, context, it) -> components.set(DataComponents.DISPENSE_BEHAVIOR, context.getOrThrow(behavior)));
	}

	private static class SpawnAutomaton implements DispenseBehavior {
		private static final MapCodec<SpawnAutomaton> CODEC = MapCodec.unit(new SpawnAutomaton());

		@Override
		public DispenseResult execute(BlockSource source, ItemStack stack) {
			Level level = source.level();
			Direction direction = source.state().getValue(DispenserBlock.FACING);
			BlockPos blockpos = source.pos().relative(direction);
			if (level.isEmptyBlock(blockpos) && RatlanteanAutomatonHeadBlock.canSpawnGolem(level, blockpos)) {
				level.setBlock(blockpos, RatlantisBlockRegistry.MARBLED_CHEESE_RAT_HEAD.get().defaultBlockState().setValue(RatlanteanAutomatonHeadBlock.FACING, direction.getAxis() == Direction.Axis.Y ? Direction.NORTH : direction.getOpposite()), 3);
				level.gameEvent(null, GameEvent.BLOCK_PLACE, blockpos);
				RatlanteanAutomatonHeadBlock.trySpawnGolem(level, blockpos);

				stack.shrink(1);
				return DispenseResult.success(stack);
			}
			return DispenseResult.failure();
		}

		@Override
		public MapCodec<SpawnAutomaton> codec() {
			return CODEC;
		}
	}

	private static class ApplyRatbowEssence implements DispenseBehavior {
		private static final MapCodec<ApplyRatbowEssence> CODEC = MapCodec.unit(new ApplyRatbowEssence());

		@Override
		public DispenseResult execute(BlockSource source, ItemStack stack) {
			BlockPos blockpos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));

			for (TamedRat rat : source.level().getEntitiesOfClass(TamedRat.class, new AABB(blockpos), LivingEntity::isAlive)) {
				if (rat.applySpecialDyeIfPossible(stack)) {
					return DispenseResult.success(stack);
				}
			}
			return DropItemDispenseBehavior.INSTANCE.execute(source, stack);
		}

		@Override
		public void playSuccessSound(BlockSource source) {
			source.level().playSound(null, source.pos(), RatsSoundRegistry.ESSENCE_APPLIED.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
		}

		@Override
		public MapCodec<ApplyRatbowEssence> codec() {
			return CODEC;
		}
	}

	private static class DyeRat implements DispenseBehavior {
		private static final MapCodec<DyeRat> CODEC = MapCodec.unit(new DyeRat());

		@Override
		public DispenseResult execute(BlockSource source, ItemStack stack) {
			BlockPos blockpos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));

			for (TamedRat rat : source.level().getEntitiesOfClass(TamedRat.class, new AABB(blockpos), LivingEntity::isAlive)) {
				if (rat.applyNormalDyeIfPossible(stack)) {
					return DispenseResult.success(stack);
				}
			}
			return DropItemDispenseBehavior.INSTANCE.execute(source, stack);
		}

		@Override
		public void playSuccessSound(BlockSource source) {
			source.level().playSound(null, source.pos(), RatsSoundRegistry.ESSENCE_APPLIED.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
		}

		@Override
		public MapCodec<DyeRat> codec() {
			return CODEC;
		}
	}

	private static class ConvertToPlagueDoctor implements DispenseBehavior {
		private static final MapCodec<ConvertToPlagueDoctor> CODEC = MapCodec.unit(new ConvertToPlagueDoctor());

		@Override
		public DispenseResult execute(BlockSource source, ItemStack stack) {
			BlockPos blockpos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));

			for (Villager villager : source.level().getEntitiesOfClass(Villager.class, new AABB(blockpos), villager -> villager.isAlive() && !villager.isBaby() && (villager.getVillagerData().profession().is(VillagerProfession.NITWIT) || villager.getVillagerData().profession().is(VillagerProfession.NONE)))) {
				PlagueDoctor doctor = new PlagueDoctor(RatsEntityRegistry.PLAGUE_DOCTOR.get(), source.level());
				doctor.copyPosition(villager);
				villager.discard();
				doctor.setWillDespawn(false);
				EventHooks.finalizeMobSpawn(doctor, source.level(), source.level().getCurrentDifficultyAt(source.pos()), EntitySpawnReason.CONVERSION, null);
				source.level().addFreshEntity(doctor);
				doctor.setNoAi(villager.isNoAi());
				if (villager.hasCustomName()) {
					doctor.setCustomName(villager.getCustomName());
				}
				stack.shrink(1);
			}
			return DropItemDispenseBehavior.INSTANCE.execute(source, stack);
		}

		@Override
		public void playSuccessSound(BlockSource source) {
			source.level().playSound(null, source.pos(), RatsSoundRegistry.PLAGUE_DOCTOR_SUMMON.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
		}

		@Override
		public MapCodec<ConvertToPlagueDoctor> codec() {
			return CODEC;
		}
	}

	private static class ConvertToBlackDeath implements DispenseBehavior {
		private static final MapCodec<ConvertToBlackDeath> CODEC = MapCodec.unit(new ConvertToBlackDeath());

		@Override
		public DispenseResult execute(BlockSource source, ItemStack stack) {
			BlockPos blockpos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));

			for (PlagueDoctor doctor : source.level().getEntitiesOfClass(PlagueDoctor.class, new AABB(blockpos), doctor -> doctor.isAlive() && !doctor.isBaby() && !doctor.willDespawn())) {
				BlackDeath death = new BlackDeath(RatsEntityRegistry.BLACK_DEATH.get(), source.level());
				death.copyPosition(doctor);
				doctor.discard();
				EventHooks.finalizeMobSpawn(death, source.level(), source.level().getCurrentDifficultyAt(source.pos()), EntitySpawnReason.CONVERSION, null);
				source.level().addFreshEntity(death);
				death.setNoAi(doctor.isNoAi());
				if (doctor.hasCustomName()) {
					death.setCustomName(doctor.getCustomName());
				}
				for (ServerPlayer player : source.level().getEntitiesOfClass(ServerPlayer.class, new AABB(blockpos).inflate(16.0F))) {
					RatsAdvancementsRegistry.BLACK_DEATH_SUMMONED.get().trigger(player);
				}
			}
			return DropItemDispenseBehavior.INSTANCE.execute(source, stack);
		}

		@Override
		public void playSuccessSound(BlockSource source) {
			source.level().playSound(null, source.pos(), RatsSoundRegistry.BLACK_DEATH_SUMMON.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
		}

		@Override
		public MapCodec<ConvertToBlackDeath> codec() {
			return CODEC;
		}
	}

	private static class BaitRatTrap implements DispenseBehavior {
		private static final MapCodec<BaitRatTrap> CODEC = MapCodec.unit(new BaitRatTrap());

		@Override
		public DispenseResult execute(BlockSource source, ItemStack stack) {
			Level level = source.level();
			Direction direction = source.state().getValue(DispenserBlock.FACING);
			BlockPos blockpos = source.pos().relative(direction);
			if (level.getBlockState(blockpos).is(RatsBlockRegistry.RAT_TRAP.get())) {
				if (level.getBlockEntity(blockpos) instanceof RatTrapBlockEntity trap && trap.getBait().isEmpty() && !level.getBlockState(blockpos).getValue(RatTrapBlock.SHUT)) {
					trap.setBaitStack(stack);
					trap.setChanged();
					level.sendBlockUpdated(blockpos, level.getBlockState(blockpos), level.getBlockState(blockpos), 1);
					stack.shrink(1);
				}
			}

			return DispenseResult.success(stack);
		}

		@Override
		public MapCodec<BaitRatTrap> codec() {
			return CODEC;
		}
	}
}
