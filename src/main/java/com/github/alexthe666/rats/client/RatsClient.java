package com.github.alexthe666.rats.client;

import com.github.alexthe666.rats.RatsMod;
import com.github.alexthe666.rats.client.registry.RatsClientRegistries;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/** Client-only half of {@link RatsMod}: the client registries need the mod bus while the mod is constructed. */
@Mod(value = RatsMod.MODID, dist = Dist.CLIENT)
public class RatsClient {

	public RatsClient(IEventBus bus) {
		RatsClientRegistries.register(bus);
	}
}
