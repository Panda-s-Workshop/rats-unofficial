package com.github.alexthe666.rats;

import net.minecraft.core.registries.BuiltInRegistries;
import com.github.alexthe666.rats.registry.*;
import com.github.alexthe666.rats.registry.worldgen.RatlantisFeatureRegistry;
import com.github.alexthe666.rats.server.message.RatsNetworkHandler;
import com.google.common.collect.Maps;
import com.mojang.datafixers.util.Pair;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.ProcessorLists;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.behavior.GiveGiftToHero;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.Compostable;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;

@Mod(RatsMod.MODID)
public class RatsMod {
	public static final Logger LOGGER = LogManager.getLogger();
	public static final String MODID = "rats";
	// 1.21: Rarity is a closed enum — reuse vanilla EPIC for the "special" Ratlantis tier.
	public static final Rarity RATLANTIS_SPECIAL = Rarity.EPIC;
	// 1.21: MobCategory is also a closed enum; rats spawn under the CREATURE category. The biome JSON
	// no longer uses a custom "rats" category — entries were merged into the "creature" array.
	public static final MobCategory RATS = MobCategory.CREATURE;

	public static final BlockSetType PIRAT_WOOD_SET = new BlockSetType(
		true, true, true,
		net.minecraft.world.level.block.state.properties.BlockSetType.PressurePlateSensitivity.EVERYTHING,
		BlockSoundSets.NETHER_WOOD,
		SoundEvents.NETHER_WOOD_DOOR_CLOSE, SoundEvents.NETHER_WOOD_DOOR_OPEN,
		SoundEvents.NETHER_WOOD_TRAPDOOR_CLOSE, SoundEvents.NETHER_WOOD_TRAPDOOR_OPEN,
		SoundEvents.NETHER_WOOD_PRESSURE_PLATE_CLICK_OFF, SoundEvents.NETHER_WOOD_PRESSURE_PLATE_CLICK_ON,
		SoundEvents.NETHER_WOOD_BUTTON_CLICK_OFF, SoundEvents.NETHER_WOOD_BUTTON_CLICK_ON);
	public static final WoodType PIRAT_WOOD_TYPE = new WoodType(Identifier.fromNamespaceAndPath(MODID, "pirat").toString(), PIRAT_WOOD_SET, BlockSoundSets.NETHER_WOOD, BlockSoundSets.NETHER_WOOD_HANGING_SIGN, SoundEvents.NETHER_WOOD_FENCE_GATE_CLOSE, SoundEvents.NETHER_WOOD_FENCE_GATE_OPEN);

	// 26.1: gamerules are registry objects; construct the instances here and register them through
	// the mod-bus DeferredRegister below (calling GameRules.registerBoolean at class-init hits a frozen registry).
	public static final GameRule<Boolean> SPAWN_RATS = makeBooleanRule(GameRuleCategory.SPAWNING, true);
	public static final GameRule<Boolean> SPAWN_PIPERS = makeBooleanRule(GameRuleCategory.SPAWNING, true);
	public static final GameRule<Boolean> SPAWN_PLAGUE_DOCTORS = makeBooleanRule(GameRuleCategory.SPAWNING, true);
	public static final net.neoforged.neoforge.registries.DeferredRegister<GameRule<?>> GAME_RULES = net.neoforged.neoforge.registries.DeferredRegister.create(Registries.GAME_RULE, MODID);
	static {
		GAME_RULES.register("do_rat_spawning", () -> SPAWN_RATS);
		GAME_RULES.register("do_piper_spawning", () -> SPAWN_PIPERS);
		GAME_RULES.register("do_plague_doctor_spawning", () -> SPAWN_PLAGUE_DOCTORS);
	}

	private static GameRule<Boolean> makeBooleanRule(GameRuleCategory category, boolean defaultValue) {
		return new GameRule<>(category, net.minecraft.world.level.gamerules.GameRuleType.BOOL,
				net.minecraft.commands.arguments.BooleanArgument.INSTANCE,
				net.minecraft.world.level.gamerules.GameRuleTypeVisitor::visitBoolean,
				com.mojang.serialization.Codec.BOOL, b -> b ? 1 : 0, defaultValue,
				net.minecraft.world.flag.FeatureFlagSet.of());
	}

	public static boolean ICEANDFIRE_LOADED;
	public static boolean RATLANTIS_DATAPACK_ENABLED = false;
	// Pack id assigned by AddPackFindersEvent#addPackFinders: "mod/" + the pack location Identifier.
	public static final String RATLANTIS_PACK_ID = "mod/" + MODID + ":data/minecraft/datapacks/ratlantis";
	public static final List<Item> RATLANTIS_ITEMS = new ArrayList<>();
	private static final List<Pair<String, Component>> MOB_CACHE = new ArrayList<>();

	public RatsMod(IEventBus bus, net.neoforged.fml.ModContainer container) {
		ICEANDFIRE_LOADED = ModList.get().isLoaded("iceandfire");
		container.registerConfig(ModConfig.Type.CLIENT, ConfigHolder.CLIENT_SPEC);
		// 26.3: FML renamed COMMON to LOCAL (loaded on each side, not synced), which is what COMMON was.
		container.registerConfig(ModConfig.Type.LOCAL, ConfigHolder.SERVER_SPEC);
		//melk
		NeoForgeMod.enableMilkFluid();

		bus.addListener((net.neoforged.neoforge.registries.NewRegistryEvent event) -> event.register(RatVariantRegistry.RAT_VARIANT_REGISTRY));
		RatVariantRegistry.RAT_VARIANTS.register(bus);
		GAME_RULES.register(bus);

		
		RatsDispenserRegistry.DISPENSE_BEHAVIORS.register(bus);
		RatsBlockRegistry.BLOCKS.register(bus);
		RatsBlockEntityRegistry.BLOCK_ENTITIES.register(bus);
		RatsEntityRegistry.ENTITIES.register(bus);
		RatsItemRegistry.ITEMS.register(bus);
		RatsDataSerializerRegistry.DATA_SERIALIZERS.register(bus);
		RatsEffectRegistry.MOB_EFFECTS.register(bus);
		RatsLootRegistry.CONDITIONS.register(bus);
		RatsLootRegistry.LOOT_MODIFIERS.register(bus);
		RatsMenuRegistry.MENUS.register(bus);
		RatsParticleRegistry.PARTICLES.register(bus);
		RatsVillagerRegistry.POIS.register(bus);
		RatsVillagerRegistry.PROFESSIONS.register(bus);
		RatsRecipeRegistry.RECIPES.register(bus);
		RatsRecipeRegistry.SERIALIZERS.register(bus);
		RatsSoundRegistry.SOUNDS.register(bus);
		RatsAdvancementsRegistry.TRIGGERS.register(bus);
		RatsCreativeTabRegistry.TABS.register(bus);

		RatlantisBlockRegistry.BLOCKS.register(bus);
		RatlantisBlockEntityRegistry.BLOCK_ENTITIES.register(bus);
		RatlantisFeatureRegistry.CARVERS.register(bus);
		RatlantisEntityRegistry.ENTITIES.register(bus);
		RatlantisFeatureRegistry.FEATURES.register(bus);
		RatlantisItemRegistry.ITEMS.register(bus);
		RatlantisFeatureRegistry.PROCESSORS.register(bus);
		RatlantisFeatureRegistry.TRUNK_PLACERS.register(bus);

		com.github.alexthe666.rats.server.capability.SelectedRat.ATTACHMENTS.register(bus);
		bus.addListener(this::reloadConfigs);
		bus.addListener(this::setup);
		bus.addListener(this::setCompostables);
		bus.addListener(RatsDispenserRegistry::setDispenseBehaviors);
		NeoForge.EVENT_BUS.addListener(this::addPetShops);
		bus.addListener(this::addRatlantisDatapack);
	}

	//despite being a builtin datapack, this is still necessary because without it the Ratlantis pack doesn't show up. Whatever.
	public void addRatlantisDatapack(AddPackFindersEvent event) {
		// 26.1: NeoForge's addPackFinders convenience replaces the manual PathPackResources/Pack wiring.
		event.addPackFinders(Identifier.fromNamespaceAndPath(MODID, "data/minecraft/datapacks/ratlantis"),
				PackType.SERVER_DATA, Component.literal("Ratlantis"), PackSource.FEATURE,
				RatConfig.ratlantisEnabledByDefault, Pack.Position.TOP);
	}

	public void reloadConfigs(ModConfigEvent event) {
		if (event.getConfig().getSpec() == ConfigHolder.SERVER_SPEC) {
			RatConfig.bakeServer();
			LOGGER.debug("Reloading Rats Server Config!");
		}
		if (event.getConfig().getSpec() == ConfigHolder.CLIENT_SPEC) {
			RatConfig.bakeClient();
			LOGGER.debug("Reloading Rats Client Config!");
		}
	}

	private void setup(FMLCommonSetupEvent event) {
		RatsAdvancementsRegistry.init();
		RatsUpgradeConflictRegistry.init();
		event.enqueueWork(() -> {
			com.github.alexthe666.rats.compat.RatsCompatBootstrap.init();

			// 26.1: hero-of-the-village gifts are data-driven via the neoforge:raid_hero_gifts data map
			// (data/neoforge/data_maps/villager_profession/raid_hero_gifts.json).

			// 26.1: CauldronInteraction.DYED_ITEM was removed (dyed-item washing is component-driven);
			// party hat washing is handled by the vanilla dyed-item path when the component is present.

			// 26.3: NeoForge fills the flower pot table from every registered FlowerPotBlock with an empty pot,
			// so the potted ratglove and pirat sapling no longer need FlowerPotBlock#addPlant.

			// 26.3: compost chances are the minecraft:compostable item component (see setCompostables below),
			// and axe stripping is the minecraft:block_transformer registry, extended through the
			// neoforge:transformables data map (data/neoforge/data_maps/block/transformables.json).
		});
		//wooooo caches ftw
		if (RATLANTIS_ITEMS.isEmpty()) {
			RatlantisItemRegistry.ITEMS.getEntries().forEach(item -> RATLANTIS_ITEMS.add(item.get()));
		}
	}

	// 26.3: ComposterBlock.add is gone; compost chances are the minecraft:compostable component, whose
	// layer providers are the vanilla compostable/* context int providers (low 30%, low_medium 50%,
	// medium 65%, medium_high 85%, always_add_one 100%).
	private void setCompostables(ModifyDefaultComponentsEvent event) {
		compostable(event, RatsItemRegistry.RAT_NUGGET.get(), ContextIntProviders.COMPOSTABLE_LOW);
		compostable(event, RatlantisBlockRegistry.PIRAT_SAPLING.get(), ContextIntProviders.COMPOSTABLE_LOW);
		compostable(event, RatlantisBlockRegistry.PIRAT_LEAVES.get(), ContextIntProviders.COMPOSTABLE_LOW);
		compostable(event, RatsItemRegistry.CONTAMINATED_FOOD.get(), ContextIntProviders.COMPOSTABLE_LOW_MEDIUM);
		compostable(event, RatlantisBlockRegistry.RATGLOVE_FLOWER.get(), ContextIntProviders.COMPOSTABLE_MEDIUM);
		compostable(event, RatlantisItemRegistry.RATGLOVE_PETALS.get(), ContextIntProviders.COMPOSTABLE_MEDIUM);
		compostable(event, RatsItemRegistry.POTATO_PANCAKE.get(), ContextIntProviders.COMPOSTABLE_MEDIUM_HIGH);
		compostable(event, RatsItemRegistry.HERB_BUNDLE.get(), ContextIntProviders.COMPOSTABLE_MEDIUM_HIGH);
		compostable(event, RatsItemRegistry.CONFIT_BYALDI.get(), ContextIntProviders.COMPOSTABLE_ALWAYS_ADD_ONE);
		compostable(event, RatsItemRegistry.POTATO_KNISHES.get(), ContextIntProviders.COMPOSTABLE_ALWAYS_ADD_ONE);
	}

	private static void compostable(ModifyDefaultComponentsEvent event, ItemLike item, ResourceKey<ContextIntProvider> layers) {
		event.modify(item, (components, context, it) -> components.set(DataComponents.COMPOSTABLE, new Compostable(layers)));
	}

	//code take from TelepathicGrunt's gist: https://gist.github.com/TelepathicGrunt/4fdbc445ebcbcbeb43ac748f4b18f342
	//1.18.2 version used and modified so it works in 1.19.4
	public void addPetShops(ServerAboutToStartEvent event) {
		Registry<StructureTemplatePool> templatePoolRegistry = event.getServer().registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL);
		Registry<StructureProcessorList> processorListRegistry = event.getServer().registryAccess().lookupOrThrow(Registries.PROCESSOR_LIST);

		if (RatConfig.villagePetShops) {
			this.addBuildingToPool(templatePoolRegistry, processorListRegistry, Identifier.parse("minecraft:village/plains/houses"), "rats:pet_shops/plains", RatConfig.villagePetShopWeight, ProcessorLists.MOSSIFY_10_PERCENT);
			this.addBuildingToPool(templatePoolRegistry, processorListRegistry, Identifier.parse("minecraft:village/snowy/houses"), "rats:pet_shops/snowy", RatConfig.villagePetShopWeight, ProcessorLists.EMPTY);
			this.addBuildingToPool(templatePoolRegistry, processorListRegistry, Identifier.parse("minecraft:village/savanna/houses"), "rats:pet_shops/savanna", RatConfig.villagePetShopWeight, ProcessorLists.EMPTY);
			this.addBuildingToPool(templatePoolRegistry, processorListRegistry, Identifier.parse("minecraft:village/taiga/houses"), "rats:pet_shops/taiga", RatConfig.villagePetShopWeight, ProcessorLists.MOSSIFY_10_PERCENT);
			this.addBuildingToPool(templatePoolRegistry, processorListRegistry, Identifier.parse("minecraft:village/desert/houses"), "rats:pet_shops/desert", RatConfig.villagePetShopWeight, ProcessorLists.EMPTY);

			this.addBuildingToPool(templatePoolRegistry, processorListRegistry, Identifier.parse("minecraft:village/plains/zombie/houses"), "rats:pet_shops/zombie_plains", RatConfig.zombieVillagePetShopWeight, ProcessorLists.ZOMBIE_PLAINS);
			this.addBuildingToPool(templatePoolRegistry, processorListRegistry, Identifier.parse("minecraft:village/snowy/zombie/houses"), "rats:pet_shops/zombie_snowy", RatConfig.zombieVillagePetShopWeight, ProcessorLists.ZOMBIE_SNOWY);
			this.addBuildingToPool(templatePoolRegistry, processorListRegistry, Identifier.parse("minecraft:village/savanna/zombie/houses"), "rats:pet_shops/zombie_savanna", RatConfig.zombieVillagePetShopWeight, ProcessorLists.ZOMBIE_SAVANNA);
			this.addBuildingToPool(templatePoolRegistry, processorListRegistry, Identifier.parse("minecraft:village/taiga/zombie/houses"), "rats:pet_shops/zombie_taiga", RatConfig.zombieVillagePetShopWeight, ProcessorLists.ZOMBIE_TAIGA);
			this.addBuildingToPool(templatePoolRegistry, processorListRegistry, Identifier.parse("minecraft:village/desert/zombie/houses"), "rats:pet_shops/zombie_desert", RatConfig.zombieVillagePetShopWeight, ProcessorLists.ZOMBIE_DESERT);
		}

		if (RatConfig.villageGarbageHeaps) {
			this.addBuildingToPool(templatePoolRegistry, processorListRegistry, Identifier.parse("minecraft:village/plains/houses"), "rats:garbage_heaps/plains", RatConfig.villageGarbageHeapWeight, ProcessorLists.MOSSIFY_10_PERCENT);
			this.addBuildingToPool(templatePoolRegistry, processorListRegistry, Identifier.parse("minecraft:village/snowy/houses"), "rats:garbage_heaps/snowy", RatConfig.villageGarbageHeapWeight, ProcessorLists.EMPTY);
			this.addBuildingToPool(templatePoolRegistry, processorListRegistry, Identifier.parse("minecraft:village/savanna/houses"), "rats:garbage_heaps/savanna", RatConfig.villageGarbageHeapWeight, ProcessorLists.EMPTY);
			this.addBuildingToPool(templatePoolRegistry, processorListRegistry, Identifier.parse("minecraft:village/taiga/houses"), "rats:garbage_heaps/taiga", RatConfig.villageGarbageHeapWeight, ProcessorLists.MOSSIFY_10_PERCENT);
			this.addBuildingToPool(templatePoolRegistry, processorListRegistry, Identifier.parse("minecraft:village/desert/houses"), "rats:garbage_heaps/desert", RatConfig.villageGarbageHeapWeight, ProcessorLists.EMPTY);

			this.addBuildingToPool(templatePoolRegistry, processorListRegistry, Identifier.parse("minecraft:village/plains/zombie/houses"), "rats:garbage_heaps/plains", RatConfig.zombieVillageGarbageHeapWeight, ProcessorLists.ZOMBIE_PLAINS);
			this.addBuildingToPool(templatePoolRegistry, processorListRegistry, Identifier.parse("minecraft:village/snowy/zombie/houses"), "rats:garbage_heaps/snowy", RatConfig.zombieVillageGarbageHeapWeight, ProcessorLists.ZOMBIE_SNOWY);
			this.addBuildingToPool(templatePoolRegistry, processorListRegistry, Identifier.parse("minecraft:village/savanna/zombie/houses"), "rats:garbage_heaps/savanna", RatConfig.zombieVillageGarbageHeapWeight, ProcessorLists.ZOMBIE_SAVANNA);
			this.addBuildingToPool(templatePoolRegistry, processorListRegistry, Identifier.parse("minecraft:village/taiga/zombie/houses"), "rats:garbage_heaps/taiga", RatConfig.zombieVillageGarbageHeapWeight, ProcessorLists.ZOMBIE_TAIGA);
			this.addBuildingToPool(templatePoolRegistry, processorListRegistry, Identifier.parse("minecraft:village/desert/zombie/houses"), "rats:garbage_heaps/desert", RatConfig.zombieVillageGarbageHeapWeight, ProcessorLists.ZOMBIE_DESERT);
		}
	}

	//code take from TelepathicGrunt's gist: https://gist.github.com/TelepathicGrunt/4fdbc445ebcbcbeb43ac748f4b18f342
	//1.18.2 version used, and modified, so it works in 1.19.4
	//additions: a StructureProcessorList parameter to allow us to add a processor. (original code always used an empty processor, but some houses actually use processors)
	private void addBuildingToPool(Registry<StructureTemplatePool> templatePoolRegistry, Registry<StructureProcessorList> processorListRegistry, Identifier poolRL, String nbtPieceRL, int weight, ResourceKey<StructureProcessorList> processor) {
		Holder<StructureProcessorList> emptyProcessorList = processorListRegistry.getOrThrow(processor);

		StructureTemplatePool pool = templatePoolRegistry.getValue(poolRL);
		if (pool == null) return;

		SinglePoolElement piece = SinglePoolElement.legacy(nbtPieceRL, emptyProcessorList).apply(StructureTemplatePool.Projection.RIGID);

		for (int i = 0; i < weight; i++) {
			pool.templates.add(piece);
		}

		List<Pair<StructurePoolElement, Integer>> listOfPieceEntries = new ArrayList<>(pool.rawTemplates);
		listOfPieceEntries.add(new Pair<>(piece, weight));
		pool.rawTemplates = listOfPieceEntries;
		LOGGER.debug("Rats: Successfully added {} to village pool {}", nbtPieceRL, poolRL.toString());
	}

	public static List<Pair<String, Component>> getCachedMobList(@Nullable Level level) {
		if (level != null && MOB_CACHE.isEmpty()) {
			List<Pair<String, Component>> unsortedCache = new ArrayList<>();
			for (var entry : BuiltInRegistries.ENTITY_TYPE.entrySet()) {
				try {
					Entity entity = entry.getValue().create(level, net.minecraft.world.entity.EntitySpawnReason.LOAD);
					if (entry.getValue() == EntityTypes.PLAYER || entity instanceof Mob) {
						unsortedCache.add(Pair.of(entry.getKey().identifier().toString(), entry.getValue().getDescription()));
					}
				} catch (NullPointerException e) {
					RatsMod.LOGGER.error("Couldnt cache an instance of the mob {}", entry.getKey().identifier(), e);
				}
			}
			MOB_CACHE.addAll(unsortedCache.stream().sorted(Comparator.comparing(o -> o.getSecond().getString())).toList());
			LOGGER.debug("Cached {} mob ids for later use.", MOB_CACHE.size());
		}
		return MOB_CACHE;
	}
}
