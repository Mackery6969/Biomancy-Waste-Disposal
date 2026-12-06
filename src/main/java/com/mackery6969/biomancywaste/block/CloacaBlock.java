package com.mackery6969.biomancywaste.block;

import com.mackery6969.biomancywaste.ModRegistry;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidUtil;
import org.jetbrains.annotations.Nullable;

/**
 * A fleshy disposal block. Sludge is pumped or poured into it; it slowly digests the sludge
 * and excretes byproducts (loot table {@code biomancy_waste:gameplay/cloaca_digestion}) below itself.
 */
public class CloacaBlock extends BaseEntityBlock {
	public static final MapCodec<CloacaBlock> CODEC = simpleCodec(CloacaBlock::new);

	public CloacaBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return CODEC;
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new CloacaBlockEntity(pos, state);
	}

	@Override
	public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide ? null : createTickerHelper(type, ModRegistry.CLOACA_BLOCK_ENTITY.get(), CloacaBlockEntity::serverTick);
	}

	/** Buckets of sludge (or any fluid container item) can be emptied into it. */
	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection())) {
			return ItemInteractionResult.sidedSuccess(level.isClientSide);
		}
		return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
	}

	/** Empty hand: report how full it is. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!level.isClientSide && level.getBlockEntity(pos) instanceof CloacaBlockEntity cloaca) {
			player.displayClientMessage(Component.translatable("message.biomancy_waste.cloaca.contents", cloaca.getStoredAmount(), cloaca.getCapacity()), true);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		if (level.getBlockEntity(pos) instanceof CloacaBlockEntity cloaca) {
			if (cloaca.getStoredAmount() <= 0) return 0;
			return 1 + Math.round(14f * cloaca.getStoredAmount() / cloaca.getCapacity());
		}
		return 0;
	}
}
