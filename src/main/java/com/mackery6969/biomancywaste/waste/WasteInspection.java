package com.mackery6969.biomancywaste.waste;

import com.mackery6969.biomancywaste.BiomancyWaste;
import com.mackery6969.biomancywaste.WasteConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Sneak + right-click a Biomancy machine with an empty hand to see how much waste it holds.
 */
@EventBusSubscriber(modid = BiomancyWaste.MOD_ID)
public final class WasteInspection {
	private WasteInspection() {}

	@SubscribeEvent
	static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
		Player player = event.getEntity();
		if (event.getHand() != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()) return;

		BlockEntity blockEntity = event.getLevel().getBlockEntity(event.getPos());
		if (!(blockEntity instanceof WasteProducer)) return;

		// handled on both sides so the machine's menu doesn't open
		event.setCanceled(true);
		event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
		if (event.getLevel().isClientSide) return;

		int stored = WasteStorage.get(blockEntity);
		int max = WasteConfig.MAX_STORED_WASTE.getAsInt();
		Component message = WasteStorage.isClogged(blockEntity)
				? Component.translatable("message.biomancy_waste.machine.clogged", stored, max).withStyle(ChatFormatting.RED)
				: Component.translatable("message.biomancy_waste.machine.waste", stored, max);
		player.displayClientMessage(message, true);
	}
}
