package com.github.alexthe666.rats.gametest;

import com.github.alexthe666.rats.RatsMod;
import com.github.alexthe666.rats.client.gui.CheeseStaffScreen;
import com.github.alexthe666.rats.client.gui.MobFilterScreen;
import com.github.alexthe666.rats.client.gui.PatrolStaffScreen;
import com.github.alexthe666.rats.client.gui.RadiusStaffScreen;
import com.github.alexthe666.rats.registry.RatsBlockRegistry;
import com.github.alexthe666.rats.registry.RatsEntityRegistry;
import com.github.alexthe666.rats.registry.RatsItemRegistry;
import com.github.alexthe666.rats.server.entity.rat.TamedRat;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Dev-only rendering check, off unless {@code -Drats.portshots=true} ({@code ./gradlew runPortShots}). In a copy of the
 * GameTest world it screenshots every Rats entity, all blocks and items, every screen, the plague hearts, the Synesthesia
 * shader and Ratlantis into {@code run/portshots/screenshots/port/} and quits.
 */
@EventBusSubscriber(modid = RatsMod.MODID, value = Dist.CLIENT)
public final class PortShots {
	private static final boolean ENABLED = Boolean.getBoolean("rats.portshots");
	private static final BlockPos STAGE = new BlockPos(0, 100, -5);

	private record Shot(String name, int delay, Consumer<ServerPlayer> server, Consumer<Minecraft> client) {
	}

	private static final List<Shot> SHOTS = new ArrayList<>();
	private static int ticks = -1;
	private static int wait;
	private static int index;

	private PortShots() {
	}

	@SubscribeEvent
	public static void onClientTick(ClientTickEvent.Post event) {
		if (!ENABLED) {
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();
		minecraft.options.pauseOnLostFocus = false;
		if (minecraft.player == null || minecraft.level == null || minecraft.getSingleplayerServer() == null) {
			return;
		}
		ticks++;
		if (ticks == 40) {
			setUp(minecraft);
		}
		if (ticks < 120) {
			return;
		}
		if (wait > 0) {
			wait--;
			// client-only screens open halfway, once the server's part has arrived
			if (index > 0 && wait == SHOTS.get(index - 1).delay() / 2) {
				SHOTS.get(index - 1).client().accept(minecraft);
			}
			return;
		}
		if (index > 0) {
			Shot taken = SHOTS.get(index - 1);
			Screen screen = minecraft.gui.screen();
			RatsMod.LOGGER.info("[portshots] {} screen={}", taken.name(), screen == null ? "none" : screen.getClass().getSimpleName());
			Screenshot.grab(minecraft.gameDirectory, "port/" + taken.name() + ".png", minecraft.gameRenderer.mainRenderTarget(), 1, message -> {
			});
			if (screen != null) {
				minecraft.player.closeContainer();
				minecraft.gui.setScreen(null);
			}
		}
		if (index >= SHOTS.size()) {
			RatsMod.LOGGER.info("[portshots] done, {} shots", SHOTS.size());
			minecraft.stop();
			return;
		}
		Shot shot = SHOTS.get(index++);
		onServer(minecraft, shot.server());
		wait = shot.delay();
	}

	private static void setUp(Minecraft minecraft) {
		new File(minecraft.gameDirectory, "screenshots/port").mkdirs();
		minecraft.options.setCameraType(CameraType.FIRST_PERSON);
		onServer(minecraft, player -> {
			for (String command : List.of("time set noon", "weather clear", "gamerule spawn_mobs false", "gamemode spectator @a", "tp @a 0.5 101.5 2.0 180 10")) {
				run(player, command);
			}
		});
		add("stage", 40, player -> {
			for (String command : List.of("fill -24 99 -40 24 99 6 minecraft:smooth_stone", "fill -24 100 -40 24 106 6 minecraft:air", "kill @e[type=!player]")) {
				run(player, command);
			}
		});
		entities();
		blocks();
		items();
		screens();
		add("hud_plague", 20, player -> run(player, "effect give @a rats:plague 60 0"));
		add("shader_synesthesia", 60, player -> {
			run(player, "effect clear @a");
			run(player, "effect give @a rats:synesthesia 60 0");
		});
		add("ratlantis", 160, player -> {
			run(player, "effect clear @a");
			run(player, "gamemode spectator @a");
			run(player, "execute in rats:ratlantis run tp @a 40 100 100 180 25");
		});
	}

	private static void entities() {
		for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
			var id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
			if (!id.getNamespace().equals(RatsMod.MODID)) {
				continue;
			}
			add("entity_" + id.getPath(), 10, player -> {
				run(player, "kill @e[type=!player]");
				ServerLevel level = (ServerLevel) player.level();
				Entity entity = type.create(level, EntitySpawnReason.COMMAND);
				if (entity == null) {
					RatsMod.LOGGER.error("[portshots] {} can't be created", id);
					return;
				}
				entity.setNoGravity(true);
				if (entity instanceof Mob mob) {
					mob.setNoAi(true);
					mob.setPersistenceRequired();
				}
				entity.snapTo(0.5, 100, -4.5, 0, 0);
				entity.setYBodyRot(0);
				entity.setYHeadRot(0);
				level.addFreshEntity(entity);
				if (id.getPath().startsWith("rat_mount_")) {
					// a mount without its rat goes away
					spawnRat(player).startRiding(entity, true, false);
				}
				double size = Math.max(0.6, Math.max(entity.getBbWidth(), entity.getBbHeight()));
				look(player, 0.5 + size * 0.9, 100 + entity.getBbHeight() / 2 + size * 0.4, -4.5 + size * 1.5, 0.5, 100 + entity.getBbHeight() / 2, -4.5);
			});
		}
	}

	private static void blocks() {
		List<Block> blocks = BuiltInRegistries.BLOCK.stream().filter(block -> BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(RatsMod.MODID)).toList();
		for (int page = 0; page * 40 < blocks.size(); page++) {
			List<Block> shown = blocks.subList(page * 40, Math.min(blocks.size(), page * 40 + 40));
			add("blocks_" + page, 20, player -> {
				run(player, "kill @e[type=!player]");
				run(player, "fill -24 100 -40 24 106 6 minecraft:air");
				for (int i = 0; i < shown.size(); i++) {
					player.level().setBlock(new BlockPos(i % 10 * 2 - 9, 100, -8 + i / 10 * 2), shown.get(i).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				}
				look(player, 0.5, 107, 4, 0.5, 100, -5);
			});
		}
		add("blocks_clear", 5, player -> run(player, "fill -24 100 -40 24 106 6 minecraft:air"));
	}

	private static void items() {
		List<Item> items = BuiltInRegistries.ITEM.stream().filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(RatsMod.MODID)).toList();
		for (int page = 0; page * 54 < items.size(); page++) {
			List<Item> shown = items.subList(page * 54, Math.min(items.size(), page * 54 + 54));
			int number = page;
			add("items_" + page, 12, player -> {
				SimpleContainer container = new SimpleContainer(54);
				for (int i = 0; i < shown.size(); i++) {
					container.setItem(i, new ItemStack(shown.get(i)));
				}
				player.openMenu(new SimpleMenuProvider((id, inventory, p) -> ChestMenu.sixRows(id, inventory, container), Component.literal("Rats items " + number)));
			});
		}
	}

	private static void screens() {
		add("screen_rat", 16, player -> {
			run(player, "gamemode creative @a");
			TamedRat rat = spawnRat(player);
			rat.tame(player);
			rat.openGUI(player);
		});
		clientScreen("cheese_staff", rat -> new CheeseStaffScreen(rat, STAGE, Direction.UP));
		clientScreen("radius_staff", rat -> new RadiusStaffScreen(rat, STAGE));
		clientScreen("patrol_staff", rat -> new PatrolStaffScreen(rat, STAGE));
		SHOTS.add(new Shot("screen_mob_filter", 16, player -> player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(RatsItemRegistry.RAT_UPGRADE_MOB_FILTER.get())),
				minecraft -> minecraft.gui.setScreen(new MobFilterScreen(InteractionHand.MAIN_HAND))));
		useItem("whitelist", RatsItemRegistry.RAT_UPGRADE_WHITELIST.get());
		useItem("combined", RatsItemRegistry.RAT_UPGRADE_COMBINED.get());
		useItem("jury_rigged", RatsItemRegistry.RAT_UPGRADE_JURY_RIGGED.get());
		block("rat_crafting_table", RatsBlockRegistry.RAT_CRAFTING_TABLE.get());
		block("upgrade_combiner", RatsBlockRegistry.UPGRADE_COMBINER.get());
		block("auto_curdler", RatsBlockRegistry.AUTO_CURDLER.get());
		block("rat_quarry", RatsBlockRegistry.RAT_QUARRY.get());
	}

	private static void clientScreen(String name, Function<TamedRat, Screen> screen) {
		SHOTS.add(new Shot("screen_" + name, 16, PortShots::spawnRat, minecraft -> {
			for (Entity entity : minecraft.level.entitiesForRendering()) {
				if (entity instanceof TamedRat rat) {
					minecraft.gui.setScreen(screen.apply(rat));
					return;
				}
			}
			RatsMod.LOGGER.error("[portshots] no rat for {}", name);
		}));
	}

	private static void useItem(String name, Item item) {
		add("screen_" + name, 16, player -> {
			ItemStack stack = new ItemStack(item);
			player.setItemInHand(InteractionHand.MAIN_HAND, stack);
			stack.use(player.level(), player, InteractionHand.MAIN_HAND);
		});
	}

	private static void block(String name, Block block) {
		add("screen_" + name, 16, player -> {
			player.level().setBlockAndUpdate(STAGE, block.defaultBlockState());
			if (player.level().getBlockEntity(STAGE) instanceof net.minecraft.world.MenuProvider provider) {
				player.openMenu(provider);
			} else {
				player.openMenu(player.level().getBlockState(STAGE).getMenuProvider(player.level(), STAGE));
			}
		});
	}

	private static TamedRat spawnRat(ServerPlayer player) {
		TamedRat rat = RatsEntityRegistry.TAMED_RAT.get().create((ServerLevel) player.level(), EntitySpawnReason.COMMAND);
		rat.setNoAi(true);
		rat.setPersistenceRequired();
		rat.snapTo(0.5, 100, -4.5, 0, 0);
		player.level().addFreshEntity(rat);
		return rat;
	}

	private static void look(ServerPlayer player, double x, double eye, double z, double atX, double atY, double atZ) {
		double dx = atX - x, dy = atY - eye, dz = atZ - z;
		float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
		player.teleportTo((ServerLevel) player.level(), x, eye - player.getEyeHeight(), z, Set.of(), yaw, pitch, true);
	}

	private static void add(String name, int delay, Consumer<ServerPlayer> server) {
		SHOTS.add(new Shot(name, delay, server, minecraft -> {
		}));
	}

	private static void run(ServerPlayer player, String command) {
		var server = ((ServerLevel) player.level()).getServer();
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
	}

	private static void onServer(Minecraft minecraft, Consumer<ServerPlayer> action) {
		IntegratedServer server = minecraft.getSingleplayerServer();
		server.execute(() -> {
			try {
				action.accept(server.getPlayerList().getPlayers().getFirst());
			} catch (RuntimeException e) {
				RatsMod.LOGGER.error("[portshots] server step failed", e);
			}
		});
	}
}
