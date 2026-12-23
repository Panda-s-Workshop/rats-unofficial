package com.github.alexthe666.rats.gametest;

import com.github.alexthe666.rats.RatsMod;
import com.github.alexthe666.rats.registry.RatsBlockRegistry;
import com.github.alexthe666.rats.registry.RatsEntityRegistry;
import com.github.alexthe666.rats.registry.RatsItemRegistry;
import com.github.alexthe666.rats.server.block.RatTrapBlock;
import com.github.alexthe666.rats.server.block.entity.RatTrapBlockEntity;
import com.github.alexthe666.rats.server.entity.misc.PlagueDoctor;
import com.github.alexthe666.rats.server.entity.monster.boss.BlackDeath;
import com.github.alexthe666.rats.server.entity.rat.Rat;
import com.github.alexthe666.rats.server.entity.rat.RatCommand;
import com.github.alexthe666.rats.server.entity.rat.TamedRat;
import com.github.alexthe666.rats.server.inventory.RatCraftingTableMenu;
import com.github.alexthe666.rats.server.inventory.RatMenu;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityProcessor;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/** Dev-only GameTests for what the 26.4 port rewrote: taming, orders, the rat's menu, saving, dispensers and spawn eggs. */
@EventBusSubscriber(modid = RatsMod.MODID)
public final class RatsPortGameTests {

	private static final Identifier ARENA = Identifier.fromNamespaceAndPath(RatsMod.MODID, "arena");
	private static final BlockPos MIDDLE = new BlockPos(2, 1, 2);
	private static final BlockPos DISPENSER = new BlockPos(1, 1, 2);
	private static final Map<String, Consumer<GameTestHelper>> TESTS = new LinkedHashMap<>();

	static {
		TESTS.put("tame_with_cheese", RatsPortGameTests::tameWithCheese);
		TESTS.put("orders", RatsPortGameTests::orders);
		TESTS.put("gather_order", RatsPortGameTests::gatherOrder);
		TESTS.put("inventory_menu", RatsPortGameTests::inventoryMenu);
		TESTS.put("orders_and_inventory_save_reload", RatsPortGameTests::saveReload);
		TESTS.put("crafting_table_menu", RatsPortGameTests::craftingTableMenu);
		TESTS.put("spawn_eggs", RatsPortGameTests::spawnEggs);
		TESTS.put("structures_load", RatsPortGameTests::structuresLoad);
		TESTS.put("dispense_hat", helper -> dispense(helper, new ItemStack(RatsItemRegistry.TOP_HAT.get()), () -> helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, MIDDLE).setCanPickUpLoot(true),
				() -> helper.assertTrue(helper.findOneEntity(EntityTypes.ZOMBIE).getItemBySlot(EquipmentSlot.HEAD).is(RatsItemRegistry.TOP_HAT.get()), "the zombie wears the hat"), 0));
		TESTS.put("dispense_hat_at_nothing", helper -> dispense(helper, new ItemStack(RatsItemRegistry.TOP_HAT.get()), () -> {
		}, () -> helper.assertItemEntityNotPresent(RatsItemRegistry.TOP_HAT.get()), 1));
		TESTS.put("dispense_dye", helper -> dispense(helper, new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace("red_dye")), 2), () -> stillRat(helper), () -> {
			TamedRat rat = helper.findOneEntity(RatsEntityRegistry.TAMED_RAT.get());
			helper.assertTrue(rat.isDyed(), "the rat is dyed");
			helper.assertValueEqual(rat.getDyeColor(), 14, "dye colour");
		}, 1));
		TESTS.put("dispense_dye_at_nothing", helper -> dispense(helper, new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace("red_dye")), 2), () -> {
		}, () -> helper.assertItemEntityPresent(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace("red_dye"))), 1));
		TESTS.put("dispense_ratbow_essence", helper -> dispense(helper, new ItemStack(RatsItemRegistry.RATBOW_ESSENCE.get()), () -> stillRat(helper), () ->
				helper.assertValueEqual(helper.findOneEntity(RatsEntityRegistry.TAMED_RAT.get()).getDyeColor(), 100, "special dye"), 0));
		TESTS.put("dispense_plague_doctorate", helper -> dispense(helper, new ItemStack(RatsItemRegistry.PLAGUE_DOCTORATE.get()), () -> helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, MIDDLE), () -> {
			helper.assertEntityPresent(RatsEntityRegistry.PLAGUE_DOCTOR.get());
			helper.assertEntityNotPresent(EntityTypes.VILLAGER);
		}, 0));
		TESTS.put("dispense_plague_tome", helper -> dispense(helper, new ItemStack(RatsItemRegistry.PLAGUE_TOME.get()), () -> {
			PlagueDoctor doctor = helper.spawnWithNoFreeWill(RatsEntityRegistry.PLAGUE_DOCTOR.get(), MIDDLE);
			doctor.setWillDespawn(false);
		}, () -> {
			helper.assertEntityPresent(RatsEntityRegistry.BLACK_DEATH.get());
			helper.assertEntityNotPresent(RatsEntityRegistry.PLAGUE_DOCTOR.get());
			helper.getEntities(RatsEntityRegistry.BLACK_DEATH.get()).forEach(BlackDeath::discard);
		}, 0));
		TESTS.put("dispense_cheese", helper -> dispense(helper, new ItemStack(RatsItemRegistry.CHEESE.get(), 2), () -> helper.setBlock(MIDDLE, RatsBlockRegistry.RAT_TRAP.get()), () -> {
			helper.assertFalse(helper.getBlockState(MIDDLE).getValue(RatTrapBlock.SHUT), "the trap is still open");
			helper.assertTrue(helper.getBlockEntity(MIDDLE, RatTrapBlockEntity.class).getBait().is(RatsItemRegistry.CHEESE.get()), "the trap is baited");
		}, 1));
	}

	private RatsPortGameTests() {
	}

	private static Identifier id(String name) {
		return Identifier.fromNamespaceAndPath(RatsMod.MODID, name);
	}

	@SubscribeEvent
	public static void registerFunctions(RegisterEvent event) {
		TESTS.forEach((name, test) -> event.register(Registries.TEST_FUNCTION, id(name), () -> test));
	}

	@SubscribeEvent
	public static void registerTests(RegisterGameTestsEvent event) {
		Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(id("port"));
		TESTS.keySet().forEach(name -> event.registerTest(id(name), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(name)), new TestData<>(environment, ARENA, 400, 0, true))));
	}

	private static ServerPlayer player(GameTestHelper helper) {
		// Like GameTestHelper.makeMockServerPlayerInLevel, but in survival and with a connection that accepts NeoForge
		// payloads. A subclass, because NeoForge expects a config sync entry for a plain ServerPlayer.
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "rats-test-player"), false);
		ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), cookie.gameProfile(), cookie.clientInformation()) {
		};
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		NetworkRegistry.configureMockConnection(connection);
		helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1, 1.5)));
		return player;
	}

	private static TamedRat stillRat(GameTestHelper helper) {
		return helper.spawnWithNoFreeWill(RatsEntityRegistry.TAMED_RAT.get(), MIDDLE);
	}

	private static TamedRat ownedRat(GameTestHelper helper, ServerPlayer owner) {
		TamedRat rat = helper.spawn(RatsEntityRegistry.TAMED_RAT.get(), MIDDLE);
		rat.tame(owner);
		return rat;
	}

	private static void remove(GameTestHelper helper, ServerPlayer player) {
		helper.getLevel().getServer().getPlayerList().remove(player);
	}

	private static void tameWithCheese(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		Rat wild = helper.spawn(RatsEntityRegistry.RAT.get(), MIDDLE);
		wild.setPlagued(false);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(RatsItemRegistry.CREATIVE_CHEESE.get()));
		helper.assertTrue(wild.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction(), "the rat takes the cheese");
		TamedRat rat = helper.findOneEntity(RatsEntityRegistry.TAMED_RAT.get());
		helper.assertTrue(wild.isRemoved(), "the wild rat is gone");
		helper.assertTrue(rat.isTame() && rat.isOwnedBy(player), "the rat belongs to the player");
		helper.assertValueEqual(rat.getCommand(), RatCommand.SIT, "first order");
		helper.assertValueEqual(rat.getColorVariant(), wild.getColorVariant(), "colour variant");
		remove(helper, player);
		helper.succeed();
	}

	private static void orders(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		TamedRat rat = ownedRat(helper, player);
		for (RatCommand command : RatCommand.values()) {
			helper.assertTrue(rat.onHearFlute(player, command), "the rat hears " + command);
			helper.assertValueEqual(rat.getCommand(), command, "order");
			helper.assertValueEqual(rat.isOrderedToSit(), command == RatCommand.SIT, "sits on " + command);
		}
		remove(helper, player);
		helper.succeed();
	}

	/** With a Cheese Staff deposit point, a gathering rat brings what lies around to the chest. */
	private static void gatherOrder(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		TamedRat rat = ownedRat(helper, player);
		BlockPos chest = new BlockPos(0, 1, 0);
		helper.setBlock(chest, Blocks.CHEST);
		rat.setDepositPos(GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(chest)));
		rat.setCommand(RatCommand.GATHER);
		helper.spawnItem(Items.DIAMOND, new BlockPos(3, 1, 3));
		helper.succeedWhen(() -> {
			helper.assertContainerContains(chest, Items.DIAMOND);
			remove(helper, player);
		});
	}

	private static void inventoryMenu(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		TamedRat rat = ownedRat(helper, player);
		player.getInventory().setItem(9, new ItemStack(RatsItemRegistry.RAT_UPGRADE_SPEED.get()));
		player.getInventory().setItem(10, new ItemStack(RatsItemRegistry.PARTY_HAT.get()));
		rat.openGUI(player);
		helper.assertTrue(player.containerMenu instanceof RatMenu, "the rat's menu is open, got " + player.containerMenu);
		RatMenu menu = (RatMenu) player.containerMenu;
		for (int i = 0; i < menu.slots.size(); i++) {
			if (menu.slots.get(i).container == player.getInventory() && menu.slots.get(i).hasItem()) {
				menu.quickMoveStack(player, i);
			}
		}
		helper.assertTrue(rat.getItemBySlot(EquipmentSlot.HEAD).is(RatsItemRegistry.PARTY_HAT.get()), "the party hat is on the rat's head");
		helper.assertTrue(rat.getInventory().hasAnyMatching(stack -> stack.is(RatsItemRegistry.RAT_UPGRADE_SPEED.get())), "the rat has the upgrade");
		helper.assertValueEqual(player.getEquipmentSlotForItem(new ItemStack(RatsItemRegistry.PARTY_HAT.get())), EquipmentSlot.HEAD, "party hat slot");
		player.closeContainer();
		remove(helper, player);
		helper.succeed();
	}

	private static void saveReload(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		TamedRat rat = ownedRat(helper, player);
		rat.setCommand(RatCommand.HARVEST);
		rat.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.WHEAT, 7));
		rat.setItemSlot(EquipmentSlot.HEAD, new ItemStack(RatsItemRegistry.RAT_FEZ.get()));
		rat.setItemSlot(EquipmentSlot.CHEST, new ItemStack(RatsItemRegistry.RAT_UPGRADE_SPEED.get()));
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		helper.assertTrue(rat.save(output), "the rat saves");
		rat.discard();
		Entity loaded = EntityType.loadEntityRecursive(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), output.buildResult()), helper.getLevel(), EntitySpawnReason.LOAD, EntityProcessor.NOP);
		helper.assertTrue(loaded instanceof TamedRat, "the rat loads, got " + loaded);
		TamedRat back = (TamedRat) loaded;
		helper.assertTrue(back.isOwnedBy(player), "owner");
		helper.assertValueEqual(back.getCommand(), RatCommand.HARVEST, "order");
		helper.assertValueEqual(back.getColorVariant(), rat.getColorVariant(), "colour variant");
		helper.assertTrue(back.getMainHandItem().is(Items.WHEAT) && back.getMainHandItem().getCount() == 7, "held item");
		helper.assertTrue(back.getItemBySlot(EquipmentSlot.HEAD).is(RatsItemRegistry.RAT_FEZ.get()), "hat");
		helper.assertTrue(back.getItemBySlot(EquipmentSlot.CHEST).is(RatsItemRegistry.RAT_UPGRADE_SPEED.get()), "upgrade");
		back.discard();
		remove(helper, player);
		helper.succeed();
	}

	private static void craftingTableMenu(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		helper.setBlock(MIDDLE, RatsBlockRegistry.RAT_CRAFTING_TABLE.get());
		helper.useBlock(MIDDLE, player);
		helper.assertTrue(player.containerMenu instanceof RatCraftingTableMenu, "the rat crafting table's menu is open, got " + player.containerMenu);
		player.closeContainer();
		remove(helper, player);
		helper.succeed();
	}

	/** Every Rats spawn egg spawns something when used on a block and has the spawn egg dispenser behaviour. */
	private static void spawnEggs(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		int eggs = 0;
		for (Item item : BuiltInRegistries.ITEM) {
			Identifier key = BuiltInRegistries.ITEM.getKey(item);
			if (!key.getNamespace().equals(RatsMod.MODID) || !key.getPath().endsWith("_spawn_egg")) continue;
			ItemStack stack = new ItemStack(item);
			helper.assertTrue(stack.get(DataComponents.DISPENSE_BEHAVIOR) != null && stack.get(DataComponents.DISPENSE_BEHAVIOR).unwrapKey().orElseThrow().identifier().getPath().equals("spawn_egg"), key + " dispenses as a spawn egg");
			player.setItemInHand(InteractionHand.MAIN_HAND, stack);
			helper.placeAt(player, stack, new BlockPos(2, 0, 2), Direction.UP);
			var spawned = helper.getLevel().getEntitiesOfClass(Mob.class, helper.getBoundsWithPadding(), mob -> BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getNamespace().equals(RatsMod.MODID));
			helper.assertFalse(spawned.isEmpty(), key + " spawns its mob");
			spawned.forEach(Entity::discard);
			eggs++;
		}
		helper.assertTrue(eggs > 10, "there are spawn eggs, got " + eggs);
		remove(helper, player);
		helper.succeed();
	}

	/** Every structure file of the mod loads with its own blocks: one in the wrong format would silently be all air. */
	private static void structuresLoad(GameTestHelper helper) {
		var manager = helper.getLevel().getStructureTemplateManager();
		var ids = manager.listTemplates().filter(id -> id.getNamespace().equals(RatsMod.MODID) && !id.equals(ARENA)).toList();
		helper.assertTrue(ids.size() >= 37, "the mod's structures are there, got " + ids.size());
		for (Identifier id : ids) {
			CompoundTag saved = manager.get(id).orElseThrow().save(new CompoundTag());
			long solid = saved.getListOrEmpty("palette").compoundStream().filter(state -> !state.getStringOr("id", "minecraft:air").equals("minecraft:air")).count();
			helper.assertTrue(solid > 0, id + " has blocks, got a palette of " + solid);
		}
		helper.succeed();
	}

	/** Fires a dispenser once at the block east of it, then runs the check. {@code left} is what stays in the dispenser. */
	private static void dispense(GameTestHelper helper, ItemStack stack, Runnable setup, Runnable check, int left) {
		helper.setBlock(DISPENSER, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.EAST));
		helper.getBlockEntity(DISPENSER, DispenserBlockEntity.class).setItem(4, stack);
		setup.run();
		helper.pulseRedstone(DISPENSER.west(), 2);
		helper.runAfterDelay(10, () -> {
			check.run();
			helper.assertValueEqual(helper.getBlockEntity(DISPENSER, DispenserBlockEntity.class).getItem(4).getCount(), left, "items left in the dispenser");
			helper.succeed();
		});
	}
}
