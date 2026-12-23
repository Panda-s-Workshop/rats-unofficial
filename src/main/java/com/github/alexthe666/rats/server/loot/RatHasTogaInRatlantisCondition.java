package com.github.alexthe666.rats.server.loot;

import com.github.alexthe666.rats.registry.RatsLootRegistry;
import com.github.alexthe666.rats.registry.worldgen.RatlantisDimensionRegistry;
import com.github.alexthe666.rats.server.entity.rat.Rat;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import com.mojang.serialization.MapCodec;
import org.jetbrains.annotations.Nullable;

public class RatHasTogaInRatlantisCondition implements LootItemCondition {

	public static final MapCodec<RatHasTogaInRatlantisCondition> CODEC = MapCodec.unit(RatHasTogaInRatlantisCondition::new);

	@Override
	public MapCodec<? extends LootItemCondition> codec() {
		return RatsLootRegistry.HAS_TOGA_AND_IN_RATLANTIS.get();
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
		if (!context.hasParameter(LootContextParams.THIS_ENTITY)) return false;
		return context.getOptional(LootContextParams.THIS_ENTITY) instanceof Rat rat && rat.hasToga() && rat.level().dimension().equals(RatlantisDimensionRegistry.DIMENSION_KEY);
	}
}
