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
import net.minecraft.util.DevUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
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
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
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
	/** Gives up after this long, so a stuck run can't keep the window open. */
	private static final long TIME_LIMIT_MS = 5 * 60 * 1000;
	private static long started;
	private static int ticks = -1;
	private static int wait;
	private static int index;
	private static int resumeAt;

	private PortShots() {
	}

	@SubscribeEvent
	public static void onClientTick(ClientTickEvent.Post event) {
		if (!ENABLED) {
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();
		minecraft.options.pauseOnLostFocus = false;
		if (started == 0) {
			started = System.currentTimeMillis();
		}
		if (System.currentTimeMillis() - started > TIME_LIMIT_MS) {
			Screen stuck = minecraft.gui.screen();
			RatsMod.LOGGER.error("[portshots] gave up after shot {} of {}, screen={}", index, SHOTS.size(), stuck == null ? "none" : stuck.getClass().getName());
			minecraft.stop();
			return;
		}
		if (minecraft.player == null || minecraft.level == null || minecraft.getSingleplayerServer() == null) {
			return;
		}
		// checks that only throw in a development environment would end the run on things that work for players
		DevUtil.IS_RUNNING_IN_IDE = false;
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
				try {
					SHOTS.get(index - 1).client().accept(minecraft);
				} catch (RuntimeException e) {
					RatsMod.LOGGER.error("[portshots] client step failed", e);
				}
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
		if (index == 1 && resumeAt > 1) {
			RatsMod.LOGGER.warn("[portshots] resuming after a crash on {}", resumeAt <= SHOTS.size() ? SHOTS.get(resumeAt - 1).name() : "the last shot");
			index = resumeAt;
			if (index >= SHOTS.size()) {
				RatsMod.LOGGER.info("[portshots] done, {} shots", SHOTS.size());
				minecraft.stop();
				return;
			}
		}
		Shot shot = SHOTS.get(index++);
		remember(minecraft, index);
		onServer(minecraft, shot.server());
		wait = shot.delay();
	}

	/** The shot being taken is kept on disk, so the next start goes on behind one that crashed the client. */
	private static void remember(Minecraft minecraft, int shot) {
		try {
			Files.writeString(minecraft.gameDirectory.toPath().resolve("portshots-progress.txt"), Integer.toString(shot));
		} catch (IOException e) {
			RatsMod.LOGGER.error("[portshots] can't save the progress", e);
		}
	}

	private static int remembered(Minecraft minecraft) {
		Path file = minecraft.gameDirectory.toPath().resolve("portshots-progress.txt");
		try {
			return Files.exists(file) ? Integer.parseInt(Files.readString(file).trim()) : 0;
		} catch (IOException e) {
			return 0;
		}
	}

	private static void setUp(Minecraft minecraft) {
		resumeAt = remembered(minecraft);
		new File(minecraft.gameDirectory, "screenshots/port").mkdirs();
		toggleHud(minecraft, false);
		minecraft.options.setCameraType(CameraType.FIRST_PERSON);
		onServer(minecraft, player -> {
			for (String command : List.of("time set noon", "weather clear", "gamerule spawn_mobs false", "gamemode spectator @a", "tp @a 0.5 101.5 2.0 180 10")) {
				run(player, command);
			}
		});
		add("stage", 40, player -> {
			for (String command : List.of("fill -24 99 -40 24 99 6 minecraft:smooth_stone", "fill -24 100 -40 24 106 6 minecraft:air")) {
				run(player, command);
			}
			clear(player);
		});
		// what doesn't draw every entity comes first: a renderer that crashes ends the run
		items();
		screens();
		blocks();
		SHOTS.add(new Shot("hud_plague", 20, player -> {
			clear(player);
			run(player, "gamemode survival @a");
			run(player, "tp @a 0.5 100 2.0 180 10");
			run(player, "effect give @a rats:plague 60 0");
		}, client -> toggleHud(client, true)));
		add("shader_synesthesia", 60, player -> {
			run(player, "effect clear @a");
			run(player, "effect give @a rats:synesthesia 60 0");
		});
		add("ratlantis", 160, player -> {
			run(player, "effect clear @a");
			run(player, "gamemode spectator @a");
			run(player, "execute in rats:ratlantis run tp @a 40 100 100 180 25");
		});
		SHOTS.add(new Shot("back", 100, player -> run(player, "execute in minecraft:overworld run tp @a 0.5 101.5 2.0 180 10"), client -> toggleHud(client, false)));
		hats();
		entities();
	}

	private static void toggleHud(Minecraft minecraft, boolean shown) {
		if (minecraft.gui.hud.isHidden() == shown) {
			minecraft.gui.hud.toggle();
		}
	}

	/** Removes everything at once, without death animations in the next shot. */
	private static void clear(ServerPlayer player) {
		List<Entity> entities = new ArrayList<>();
		((ServerLevel) player.level()).getAllEntities().forEach(entities::add);
		entities.stream().filter(entity -> !(entity instanceof ServerPlayer)).forEach(Entity::discard);
	}

	private static void entities() {
		for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
			var id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
			if (!id.getNamespace().equals(RatsMod.MODID)) {
				continue;
			}
			add("entity_" + id.getPath(), 10, player -> {
				clear(player);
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

	private static void hats() {
		hat("rat", 0.35, player -> spawnRat(player));
		hat("baby_rat", 0.2, player -> {
			TamedRat rat = spawnRat(player);
			rat.setAge(-24000);
			return rat;
		});
		hat("zombie", 1.7, player -> spawn(player, EntityTypes.ZOMBIE));
		hat("armor_stand", 1.7, player -> spawn(player, EntityTypes.ARMOR_STAND));
	}

	private static void hat(String name, double head, Function<ServerPlayer, LivingEntity> wearer) {
		add("hat_" + name, 12, player -> {
			clear(player);
			wearer.apply(player).setItemSlot(EquipmentSlot.HEAD, new ItemStack(RatsItemRegistry.PARTY_HAT.get()));
			look(player, 1.3, 100 + head + 0.3, -3.2, 0.5, 100 + head, -4.5);
		});
	}

	private static LivingEntity spawn(ServerPlayer player, EntityType<? extends LivingEntity> type) {
		LivingEntity entity = type.create((ServerLevel) player.level(), EntitySpawnReason.COMMAND);
		if (entity instanceof Mob mob) {
			mob.setNoAi(true);
		}
		entity.snapTo(0.5, 100, -4.5, 0, 0);
		player.level().addFreshEntity(entity);
		return entity;
	}

	private static void blocks() {
		List<Block> blocks = BuiltInRegistries.BLOCK.stream().filter(block -> BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(RatsMod.MODID)).toList();
		for (int page = 0; page * 40 < blocks.size(); page++) {
			List<Block> shown = blocks.subList(page * 40, Math.min(blocks.size(), page * 40 + 40));
			add("blocks_" + page, 20, player -> {
				clear(player);
				run(player, "gamemode spectator @a");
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
			clear(player);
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
			clear(player);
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
