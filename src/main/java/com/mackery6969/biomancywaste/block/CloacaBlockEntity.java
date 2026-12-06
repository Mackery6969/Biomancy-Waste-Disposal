package com.mackery6969.biomancywaste.block;

import com.mackery6969.biomancywaste.BiomancyWaste;
import com.mackery6969.biomancywaste.ModRegistry;
import com.mackery6969.biomancywaste.WasteConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

public class CloacaBlockEntity extends BlockEntity {
	public static final ResourceKey<LootTable> DIGESTION_LOOT = ResourceKey.create(Registries.LOOT_TABLE, BiomancyWaste.id("gameplay/cloaca_digestion"));

	private final ItemStackHandler inventory = new ItemStackHandler(1) {
		@Override
		public boolean isItemValid(int slot, ItemStack stack) {
			return stack.is(ModRegistry.DIGESTIBLE_WASTE);
		}

		@Override
		protected void onContentsChanged(int slot) {
			setChanged();
			if (level != null && !level.isClientSide) level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
		}
	};

	/** What hoppers, pipes and machines see: insert only, so nothing can pull the waste back out. */
	private final IItemHandler externalHandler = new IItemHandler() {
		@Override
		public int getSlots() {return inventory.getSlots();}

		@Override
		public ItemStack getStackInSlot(int slot) {return inventory.getStackInSlot(slot);}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {return inventory.insertItem(slot, stack, simulate);}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {return ItemStack.EMPTY;}

		@Override
		public int getSlotLimit(int slot) {return inventory.getSlotLimit(slot);}

		@Override
		public boolean isItemValid(int slot, ItemStack stack) {return inventory.isItemValid(slot, stack);}
	};

	private int digestProgress;

	public CloacaBlockEntity(BlockPos pos, BlockState state) {
		super(ModRegistry.CLOACA_BLOCK_ENTITY.get(), pos, state);
	}

	public IItemHandler getExternalItemHandler() {
		return externalHandler;
	}

	public ItemStack getStored() {
		return inventory.getStackInSlot(0);
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, CloacaBlockEntity cloaca) {
		if (cloaca.getStored().isEmpty()) {
			if (cloaca.digestProgress != 0) {
				cloaca.digestProgress = 0;
				cloaca.setChanged();
			}
			return;
		}

		cloaca.digestProgress++;
		if (cloaca.digestProgress >= WasteConfig.CLOACA_DIGEST_TIME.getAsInt()) {
			cloaca.digestProgress = 0;
			cloaca.inventory.extractItem(0, 1, false);
			cloaca.excreteByproducts((ServerLevel) level, pos);
		}
		cloaca.setChanged();
	}

	private void excreteByproducts(ServerLevel level, BlockPos pos) {
		level.playSound(null, pos, SoundEvents.SLIME_SQUISH, SoundSource.BLOCKS, 0.6f, 0.8f + level.random.nextFloat() * 0.2f);

		LootTable table = level.getServer().reloadableRegistries().getLootTable(DIGESTION_LOOT);
		LootParams params = new LootParams.Builder(level)
				.withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
				.create(LootContextParamSets.CHEST);

		IItemHandler below = level.getCapability(Capabilities.ItemHandler.BLOCK, pos.below(), Direction.UP);
		for (ItemStack stack : table.getRandomItems(params)) {
			ItemStack remainder = below != null ? ItemHandlerHelper.insertItemStacked(below, stack, false) : stack;
			if (!remainder.isEmpty()) Block.popResourceFromFace(level, pos, Direction.DOWN, remainder);
		}
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		tag.put("Inventory", inventory.serializeNBT(registries));
		tag.putInt("DigestProgress", digestProgress);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
		digestProgress = tag.getInt("DigestProgress");
	}
}
