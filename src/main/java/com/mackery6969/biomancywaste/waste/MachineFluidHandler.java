package com.mackery6969.biomancywaste.waste;

import com.mackery6969.biomancywaste.ModRegistry;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Replaces the fluid handler a Biomancy machine exposes on every side:
 * filling still goes into the machine's nutrient tank, draining pulls sludge out.
 * This is what Create pumps, Mekanism pipes etc. see.
 */
public final class MachineFluidHandler implements IFluidHandler {
	private final BlockEntity machine;
	private final IFluidHandler nutrients;

	public MachineFluidHandler(BlockEntity machine, IFluidHandler nutrients) {
		this.machine = machine;
		this.nutrients = nutrients;
	}

	private int wasteTank() {
		return nutrients.getTanks();
	}

	@Override
	public int getTanks() {
		return nutrients.getTanks() + 1;
	}

	@Override
	public FluidStack getFluidInTank(int tank) {
		if (tank != wasteTank()) return nutrients.getFluidInTank(tank);
		int stored = WasteStorage.get(machine);
		return stored > 0 ? new FluidStack(ModRegistry.SLUDGE.get(), stored) : FluidStack.EMPTY;
	}

	@Override
	public int getTankCapacity(int tank) {
		if (tank != wasteTank()) return nutrients.getTankCapacity(tank);
		return Math.max(WasteStorage.capacity(), WasteStorage.get(machine));
	}

	@Override
	public boolean isFluidValid(int tank, FluidStack stack) {
		// nothing can be pumped into the waste tank
		return tank != wasteTank() && nutrients.isFluidValid(tank, stack);
	}

	@Override
	public int fill(FluidStack resource, FluidAction action) {
		return nutrients.fill(resource, action);
	}

	@Override
	public FluidStack drain(FluidStack resource, FluidAction action) {
		if (resource.isEmpty() || !resource.is(ModRegistry.SLUDGE.get())) return nutrients.drain(resource, action);
		return WasteStorage.drain(machine, resource.getAmount(), action);
	}

	@Override
	public FluidStack drain(int maxDrain, FluidAction action) {
		return WasteStorage.drain(machine, maxDrain, action);
	}
}
