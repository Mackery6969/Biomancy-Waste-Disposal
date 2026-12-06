package com.mackery6969.biomancywaste.client;

import com.mackery6969.biomancywaste.BiomancyWaste;
import com.mackery6969.biomancywaste.ModRegistry;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = BiomancyWaste.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
	private static final ResourceLocation STILL = BiomancyWaste.id("block/sludge_still");
	private static final ResourceLocation FLOWING = BiomancyWaste.id("block/sludge_flow");

	private ClientSetup() {}

	@SubscribeEvent
	static void registerClientExtensions(RegisterClientExtensionsEvent event) {
		event.registerFluidType(new IClientFluidTypeExtensions() {
			@Override
			public ResourceLocation getStillTexture() {
				return STILL;
			}

			@Override
			public ResourceLocation getFlowingTexture() {
				return FLOWING;
			}
		}, ModRegistry.SLUDGE_TYPE.get());
	}
}
