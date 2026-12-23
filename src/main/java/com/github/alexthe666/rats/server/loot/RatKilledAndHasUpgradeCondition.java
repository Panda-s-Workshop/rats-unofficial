package com.github.alexthe666.rats.server.loot;

import com.github.alexthe666.rats.registry.RatsLootRegistry;
import com.github.alexthe666.rats.server.entity.mount.RatMountBase;
import com.github.alexthe666.rats.server.entity.rat.TamedRat;
import com.github.alexthe666.rats.server.misc.RatUpgradeUtils;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import com.mojang.serialization.MapCodec;
import org.jetbrains.annotations.Nullable;

public record RatKilledAndHasUpgradeCondition(Item upgrade) implements LootItemCondition {

	public static final MapCodec<RatKilledAndHasUpgradeCondition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			BuiltInRegistries.ITEM.byNameCodec().fieldOf("upgrade").forGetter(RatKilledAndHasUpgradeCondition::upgrade)
	).apply(instance, RatKilledAndHasUpgradeCondition::new));

	@Override
	public MapCodec<? extends LootItemCondition> codec() {
		return RatsLootRegistry.KILLER_HAS_UPGRADE.get();
	}

	@Override
	public void validate(ValidationContext context) {
	}

	// 26.4: null = not known before the loot table runs.
	@Override
	@Nullable
	public Boolean constantValue(LootItemCondition.ConstantConditionEvaluationContext context) {
		return null;
	}

	@Override
	public boolean test(LootContext context) {
		if (!context.hasParameter(LootContextParams.ATTACKING_ENTITY)) return false;
		if (context.getOptional(LootContextParams.ATTACKING_ENTITY) instanceof RatMountBase base) {
			return base.getRat() != null && RatUpgradeUtils.hasUpgrade(base.getRat(), this.upgrade());
		}
		return context.getOptional(LootContextParams.ATTACKING_ENTITY) instanceof TamedRat rat && RatUpgradeUtils.hasUpgrade(rat, this.upgrade());
	}

	public static LootItemCondition.Builder hasUpgrade(Item upgrade) {
		return () -> new RatKilledAndHasUpgradeCondition(upgrade);
	}
}
