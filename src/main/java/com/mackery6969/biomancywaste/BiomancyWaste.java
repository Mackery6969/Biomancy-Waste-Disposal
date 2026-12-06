package com.mackery6969.biomancywaste;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(BiomancyWaste.MOD_ID)
public class BiomancyWaste {
	public static final String MOD_ID = "biomancy_waste";
	public static final Logger LOGGER = LogUtils.getLogger();

	public BiomancyWaste(IEventBus modEventBus, ModContainer modContainer) {
		ModRegistry.register(modEventBus);
		modContainer.registerConfig(ModConfig.Type.SERVER, WasteConfig.SPEC);
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}
