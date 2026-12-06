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
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

public class CloacaBlockEntity extends BlockEntity {
	public static final ResourceKey<LootTable> DIGESTION_LOOT = ResourceKey.create(Registries.LOOT_TABLE, BiomancyWaste.id("gameplay/cloaca_digestion"));

	private final FluidTank tank = new FluidTank(8000, stack -> stack.is(ModRegistry.SLUDGE.get())) {
		@Override
		protected void onContentsChanged() {
			setChanged();
			if (level != null && !level.isClientSide) level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
		}
	};

	/** What pipes, pumps and buckets see: fill only, nothing can pull the sludge back out. */
	private final IFluidHandler externalHandler = new IFluidHandler() {
		@Override
		public int getTanks() {return 1;}

		@Override
		public FluidStack getFluidInTank(int t) {return tank.getFluid();}

		@Override
		public int getTankCapacity(int t) {return tank.getCapacity();}

		@Override
		public boolean isFluidValid(int t, FluidStack stack) {return tank.isFluidValid(stack);}

		@Override
		public int fill(FluidStack resource, FluidAction action) {return tank.fill(resource, action);}

		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {return FluidStack.EMPTY;}

		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {return FluidStack.EMPTY;}
	};

	private int digestProgress;

	public CloacaBlockEntity(BlockPos pos, BlockState state) {
		super(ModRegistry.CLOACA_BLOCK_ENTITY.get(), pos, state);
	}

	public IFluidHandler getExternalFluidHandler() {
		return externalHandler;
	}

	public int getStoredAmount() {
		return tank.getFluidAmount();
	}

	public int getCapacity() {
		return tank.getCapacity();
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, CloacaBlockEntity cloaca) {
		// server config isn't available client-side, so the capacity is applied here rather than in the constructor
		int capacity = WasteConfig.CLOACA_CAPACITY.getAsInt();
		if (cloaca.tank.getCapacity() != capacity) cloaca.tank.setCapacity(capacity);

		if (cloaca.tank.isEmpty()) {
			if (cloaca.digestProgress != 0) {
				cloaca.digestProgress = 0;
				cloaca.setChanged();
			}
			return;
		}

		cloaca.digestProgress++;
		if (cloaca.digestProgress >= WasteConfig.CLOACA_DIGEST_TIME.getAsInt()) {
			cloaca.digestProgress = 0;
			cloaca.tank.drain(WasteConfig.CLOACA_DIGEST_AMOUNT.getAsInt(), IFluidHandler.FluidAction.EXECUTE);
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
		tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
		tag.putInt("DigestProgress", digestProgress);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		tank.readFromNBT(registries, tag.getCompound("Tank"));
		digestProgress = tag.getInt("DigestProgress");
	}
}
