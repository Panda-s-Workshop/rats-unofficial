package com.github.alexthe666.rats.server.items;

import com.github.alexthe666.rats.RatsMod;
import com.github.alexthe666.rats.registry.RatlantisBlockRegistry;
import com.github.alexthe666.rats.server.block.CustomItemRarity;
import com.github.alexthe666.rats.server.block.WearableOnHead;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.Block;

public class RatsBlockItem extends BlockItem {

	public RatsBlockItem(Block block, Properties properties) {
		super(block, applyRarity(block, properties));
	}

	// 1.21.1: Item.getRarity(stack) override gone — rarity now lives in the RARITY data component,
	// which we bake in via Properties at construction.
	private static Properties applyRarity(Block block, Properties properties) {
		if (block instanceof CustomItemRarity rarity) {
			properties = properties.rarity(rarity.getRarity());
		}
		if (block instanceof WearableOnHead) {
			properties = wornOnHead(properties);
		}
		return properties;
	}

	// 26.4: IItemExtension.getEquipmentSlot is gone, so the slot an item shift-clicks into comes from the EQUIPPABLE
	// component. Not swappable and silent: using the item in hand does not put it on, as before.
	public static Properties wornOnHead(Properties properties) {
		return properties.component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD).noEquidSound().setSwappable(false).build());
	}

	// 1.21.1: Item.canEquip is replaced by IItemExtension.canEquip(ItemStack, EquipmentSlot, LivingEntity).
	@Override
	public boolean canEquip(ItemStack stack, EquipmentSlot armorType, LivingEntity entity) {
		return this.getBlock() instanceof WearableOnHead && armorType == EquipmentSlot.HEAD;
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (this.getBlock() == RatlantisBlockRegistry.CHUNKY_CHEESE_TOKEN.get() && !RatsMod.RATLANTIS_DATAPACK_ENABLED) {
			return InteractionResult.PASS;
		}
		return super.useOn(context);
	}

	// 26.1: Item#initializeClient and IClientItemExtensions#getCustomRenderer are gone. The custom item
	// renderer is now RatsBEWLR (a SpecialModelRenderer) swapped in for these block items during
	// ModelEvent.ModifyBakingResult on the client — see com.github.alexthe666.rats.client.render.RatsBEWLR.
}
