package com.github.alexthe666.rats.client.registry;

import com.github.alexthe666.rats.RatsMod;
import com.github.alexthe666.rats.client.gui.*;
import com.github.alexthe666.rats.client.model.RatsModelLayers;
import com.github.alexthe666.rats.client.model.entity.PiratBoatModel;
import com.github.alexthe666.rats.client.particle.*;
import com.github.alexthe666.rats.client.render.RatsBEWLR;
import com.github.alexthe666.rats.client.render.RatsItemProperties;
import com.github.alexthe666.rats.client.render.RatsNuggetTintSource;
import com.github.alexthe666.rats.client.render.RatsSpawnEggTintSource;
import com.github.alexthe666.rats.client.render.block.*;
import com.github.alexthe666.rats.client.render.entity.*;
import com.github.alexthe666.rats.registry.*;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 26.4: renderers, menu screens, particle providers and the item model types are client-side registries now, so they
 * are deferred registers instead of the register events that ModClientEvents used to listen to.
 */
public class RatsClientRegistries {

	private static final DependentDeferredRegister.EntityRenderers ENTITY_RENDERERS = DependentDeferredRegister.createEntityRenderers(RatsMod.MODID);
	private static final DependentDeferredRegister.BlockEntityRenderers BLOCK_ENTITY_RENDERERS = DependentDeferredRegister.createBlockEntityRenderers(RatsMod.MODID);
	private static final DependentDeferredRegister.MenuScreen MENU_SCREENS = DependentDeferredRegister.createMenuScreens(RatsMod.MODID);
	private static final DependentDeferredRegister.ParticleProviders PARTICLE_PROVIDERS = DependentDeferredRegister.createParticleProviders(RatsMod.MODID);
	private static final DeferredRegister<MapCodec<? extends RangeSelectItemModelProperty>> RANGE_PROPERTIES = DeferredRegister.create(ClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, RatsMod.MODID);
	private static final DeferredRegister<MapCodec<? extends ConditionalItemModelProperty>> CONDITIONAL_PROPERTIES = DeferredRegister.create(ClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE, RatsMod.MODID);
	private static final DeferredRegister<MapCodec<? extends SpecialModelRenderer.Unbaked<?>>> SPECIAL_MODEL_RENDERERS = DeferredRegister.create(ClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, RatsMod.MODID);
	private static final DeferredRegister<MapCodec<? extends ItemTintSource>> ITEM_TINT_SOURCES = DeferredRegister.create(ClientRegistries.ITEM_TINT_SOURCE_TYPE, RatsMod.MODID);

	public static void register(IEventBus bus) {
		ENTITY_RENDERERS.register(bus);
		BLOCK_ENTITY_RENDERERS.register(bus);
		MENU_SCREENS.register(bus);
		PARTICLE_PROVIDERS.register(bus);
		RANGE_PROPERTIES.register(bus);
		CONDITIONAL_PROPERTIES.register(bus);
		SPECIAL_MODEL_RENDERERS.register(bus);
		ITEM_TINT_SOURCES.register(bus);
	}

	static {
		// 26.1: ItemProperties was replaced by data-driven item model properties (assets/rats/items/*.json);
		// the code-side predicates live in RatsItemProperties.
		RANGE_PROPERTIES.register("rat_count", () -> RatsItemProperties.RatCount.MAP_CODEC);
		RANGE_PROPERTIES.register("glint_type", () -> RatsItemProperties.GlintType.MAP_CODEC);
		CONDITIONAL_PROPERTIES.register("soul", () -> RatsItemProperties.DemonSoul.MAP_CODEC);

		// 26.1: builtin/entity item models are gone; block-entity items (rat trap, trash can, auto curdler,
		// rat head, ratlantis portal) render through the rats:block_entity special model type instead.
		SPECIAL_MODEL_RENDERERS.register("block_entity", () -> RatsBEWLR.Unbaked.MAP_CODEC);

		ITEM_TINT_SOURCES.register("spawn_egg_layer", () -> RatsSpawnEggTintSource.MAP_CODEC);
		ITEM_TINT_SOURCES.register("nugget", () -> RatsNuggetTintSource.MAP_CODEC);
	}

	static {
		MENU_SCREENS.registerScreen(RatsMenuRegistry.RAT_CRAFTING_TABLE_CONTAINER, RatCraftingTableScreen::new);
		MENU_SCREENS.registerScreen(RatsMenuRegistry.RAT_UPGRADE_CONTAINER, RatUpgradeScreen::new);
		MENU_SCREENS.registerScreen(RatsMenuRegistry.RAT_UPGRADE_JR_CONTAINER, JuryRiggedRatUpgradeScreen::new);
		MENU_SCREENS.registerScreen(RatsMenuRegistry.UPGRADE_COMBINER_CONTAINER, UpgradeCombinerScreen::new);
		MENU_SCREENS.registerScreen(RatsMenuRegistry.AUTO_CURDLER_CONTAINER, AutoCurdlerScreen::new);
	}

	static {
		ENTITY_RENDERERS.registerRenderer(RatsEntityRegistry.RAT, RatRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatsEntityRegistry.TAMED_RAT, TamedRatRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatsEntityRegistry.PIED_PIPER, PiedPiperRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatsEntityRegistry.THROWN_BLOCK, ThrownBlockRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatsEntityRegistry.PLAGUE_DOCTOR, PlagueDoctorRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatsEntityRegistry.PURIFYING_LIQUID, ThrownItemRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatsEntityRegistry.BLACK_DEATH, BlackDeathRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatsEntityRegistry.PLAGUE_CLOUD, context -> new RatlateanSpiritRenderer<>(context, true));
		ENTITY_RENDERERS.registerRenderer(RatsEntityRegistry.PLAGUE_BEAST, PlagueBeastRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatsEntityRegistry.PLAGUE_SHOT, PlagueShotRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatsEntityRegistry.RAT_CAPTURE_NET, ThrownItemRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatsEntityRegistry.RAT_DRAGON_FIRE, NothingRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatsEntityRegistry.RAT_ARROW, RatArrowRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatsEntityRegistry.RAT_MOUNT_GOLEM, RatGolemMountRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatsEntityRegistry.RAT_MOUNT_CHICKEN, RatChickenMountRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatsEntityRegistry.RAT_MOUNT_BEAST, RatBeastMountRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatsEntityRegistry.RAT_KING, RatKingRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatsEntityRegistry.RAT_SHOT, RatShotRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatsEntityRegistry.DEMON_RAT, DemonRatRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatsEntityRegistry.RAT_STRIDER_MOUNT, RatStriderMountRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatsEntityRegistry.SMALL_ARROW, SmallArrowRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.DUTCHRAT, DutchratRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.DUTCHRAT_SWORD, DutchratSwordRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.RATFISH, RatfishRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.RATTLING_GUN, RattlingGunRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.RATTLING_GUN_BULLET, RattlingGunBulletRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.RATLANTEAN_RATBOT, RatlanteanRatbotRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.PIRAT, PiratRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.RAT_MOUNT_AUTOMATON, RatAutomatonMountRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.GHOST_PIRAT, GhostPiratRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.RAT_BARON, RatBaronRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.RAT_BARON_PLANE, RatBaronPlaneRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.RAT_MOUNT_BIPLANE, RatBiplaneMountRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.RAT_PROTECTOR, RatProtectorRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.RATLANTIS_ARROW, RatlantisArrowRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.RATLANTEAN_SPIRIT, context -> new RatlateanSpiritRenderer<>(context, false));
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.RATLANTEAN_FLAME, ThrownItemRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.RATLANTEAN_AUTOMATON, RatlanteanAutomatonRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.RATLANTEAN_AUTOMATON_BEAM, GolemBeamRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.FERAL_RATLANTEAN, FeralRatlanteanRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.NEO_RATLANTEAN, NeoRatlanteanRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.LASER_BEAM, LaserBeamRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.LASER_PORTAL, LaserPortalRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.VIAL_OF_SENTIENCE, ThrownItemRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.PIRAT_BOAT, context -> new PiratBoatRenderer(context, new PiratBoatModel(context.bakeLayer(RatsModelLayers.PIRAT_BOAT))));
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.CHEESE_CANNONBALL, ThrownItemRenderer::new);
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.BOAT, context -> new PiratWoodBoatRenderer(context, false));
		ENTITY_RENDERERS.registerRenderer(RatlantisEntityRegistry.CHEST_BOAT, context -> new PiratWoodBoatRenderer(context, true));

		BLOCK_ENTITY_RENDERERS.registerRenderer(RatsBlockEntityRegistry.RAT_HOLE, RatHoleRenderer::new);
		BLOCK_ENTITY_RENDERERS.registerRenderer(RatsBlockEntityRegistry.RAT_TRAP, RatTrapRenderer::new);
		BLOCK_ENTITY_RENDERERS.registerRenderer(RatsBlockEntityRegistry.AUTO_CURDLER, AutoCurdlerRenderer::new);
		BLOCK_ENTITY_RENDERERS.registerRenderer(RatsBlockEntityRegistry.RAT_CAGE_DECORATED, DecoratedRatCageRenderer::new);
		BLOCK_ENTITY_RENDERERS.registerRenderer(RatsBlockEntityRegistry.RAT_CAGE_BREEDING_LANTERN, DecoratedRatCageRenderer::new);
		BLOCK_ENTITY_RENDERERS.registerRenderer(RatsBlockEntityRegistry.RAT_CAGE_WHEEL, DecoratedRatCageRenderer::new);
		BLOCK_ENTITY_RENDERERS.registerRenderer(RatsBlockEntityRegistry.UPGRADE_COMBINER, UpgradeCombinerRenderer::new);
		BLOCK_ENTITY_RENDERERS.registerRenderer(RatsBlockEntityRegistry.UPGRADE_SEPERATOR, UpgradeSeparatorRenderer::new);
		BLOCK_ENTITY_RENDERERS.registerRenderer(RatsBlockEntityRegistry.TRASH_CAN, TrashCanRenderer::new);
		BLOCK_ENTITY_RENDERERS.registerRenderer(RatlantisBlockEntityRegistry.RATLANTIS_PORTAL, RatlantisPortalRenderer::new);
		BLOCK_ENTITY_RENDERERS.registerRenderer(RatlantisBlockEntityRegistry.DUTCHRAT_BELL, DutchratBellRenderer::new);
		BLOCK_ENTITY_RENDERERS.registerRenderer(RatlantisBlockEntityRegistry.AUTOMATON_HEAD, RatlanteanAutomatonHeadRenderer::new);
		BLOCK_ENTITY_RENDERERS.registerRenderer(RatlantisBlockEntityRegistry.TOKEN, RatlantisTokenRenderer::new);
		BLOCK_ENTITY_RENDERERS.registerRenderer(RatlantisBlockEntityRegistry.PIRAT_SIGN, PiratSignRenderer::new);
		BLOCK_ENTITY_RENDERERS.registerRenderer(RatlantisBlockEntityRegistry.PIRAT_HANGING_SIGN, PiratHangingSignRenderer::new);
	}

	static {
		PARTICLE_PROVIDERS.registerSpriteRegistration(RatsParticleRegistry.BLACK_DEATH, BlackDeathParticle.Provider::new);
		PARTICLE_PROVIDERS.registerSpriteRegistration(RatsParticleRegistry.DUTCHRAT_SMOKE, DutchratSmokeParticle.Provider::new);
		PARTICLE_PROVIDERS.registerSpriteRegistration(RatsParticleRegistry.FLEA, FleaParticle.Provider::new);
		PARTICLE_PROVIDERS.registerSpriteRegistration(RatsParticleRegistry.FLY, FlyParticle.Provider::new);
		PARTICLE_PROVIDERS.registerSpriteRegistration(RatsParticleRegistry.LIGHTNING, LightningParticle.Provider::new);
		PARTICLE_PROVIDERS.registerSpriteRegistration(RatsParticleRegistry.MILK_BUBBLE, MilkBubbleParticle.Provider::new);
		PARTICLE_PROVIDERS.registerSpriteRegistration(RatsParticleRegistry.PIRAT_GHOST, PiratGhostParticle.Provider::new);
		PARTICLE_PROVIDERS.registerSpriteRegistration(RatsParticleRegistry.RAT_GHOST, RatGhostParticle.Provider::new);
		PARTICLE_PROVIDERS.registerSpriteRegistration(RatsParticleRegistry.RAT_KING_SMOKE, RatKingSmokeParticle.Provider::new);
		PARTICLE_PROVIDERS.registerProvider(RatsParticleRegistry.RUNNING_RAT, RunningRatParticle.Provider::new);
		PARTICLE_PROVIDERS.registerSpriteRegistration(RatsParticleRegistry.SALIVA, SalivaParticle.Provider::new);
		PARTICLE_PROVIDERS.registerSpriteRegistration(RatsParticleRegistry.UPGRADE_COMBINER, UpgradeCombinerParticle.Provider::new);
	}
}
