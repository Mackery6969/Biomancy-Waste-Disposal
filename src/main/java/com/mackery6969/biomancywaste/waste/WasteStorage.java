package com.mackery6969.biomancywaste.waste;

import com.mackery6969.biomancywaste.ModRegistry;
import com.mackery6969.biomancywaste.WasteConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Sludge bookkeeping for Biomancy machines (millibuckets stored in a data attachment).
 * Called from the mixins in {@code com.mackery6969.biomancywaste.mixin}.
 */
public final class WasteStorage {
	private static final DustParticleOptions SLUDGE_PARTICLE = new DustParticleOptions(new Vector3f(0.4f, 0.36f, 0.12f), 1.2f);

	private WasteStorage() {}

	public static int get(BlockEntity machine) {
		return machine.getData(ModRegistry.STORED_WASTE);
	}

	public static void set(BlockEntity machine, int amount) {
		machine.setData(ModRegistry.STORED_WASTE, Math.max(0, amount));
		machine.setChanged();
	}

	public static int capacity() {
		return WasteConfig.WASTE_CAPACITY.getAsInt();
	}

	public static boolean isFull(BlockEntity machine) {
		return get(machine) >= capacity();
	}

	/** Only true in CLOG mode: the machine refuses to craft. */
	public static boolean isClogged(BlockEntity machine) {
		return WasteConfig.OVERFLOW_BEHAVIOR.get() == WasteConfig.OverflowBehavior.CLOG && isFull(machine);
	}

	/**
	 * Called when a machine finished a craft and burned {@code nutrientsConsumed} nutrients for it.
	 *
	 * @param recipeId   the recipe's id, or null if unknown (exemptions are then not checked)
	 * @param recipeType the recipe type's id, e.g. {@code biomancy:decomposing}
	 */
	public static void onCraftCompleted(BlockEntity machine, @Nullable ResourceLocation recipeId, @Nullable ResourceLocation recipeType, int nutrientsConsumed) {
		if (recipeId != null && WasteConfig.EXEMPT_RECIPES.get().contains(recipeId.toString())) return;

		double waste = (WasteConfig.BASE_WASTE_PER_CRAFT.getAsDouble() + Math.max(0, nutrientsConsumed) * WasteConfig.WASTE_PER_NUTRIENT.getAsDouble())
				* multiplierFor(recipeType);
		int amount = (int) Math.round(waste);
		// stored sludge may exceed the capacity by one craft; it overflows on the next tick
		if (amount > 0) set(machine, get(machine) + amount);
	}

	private static double multiplierFor(@Nullable ResourceLocation type) {
		if (type == null) return WasteConfig.OTHER_MULTIPLIER.getAsDouble();
		return switch (type.toString()) {
			case "biomancy:decomposing" -> WasteConfig.DECOMPOSER_MULTIPLIER.getAsDouble();
			case "biomancy:digesting" -> WasteConfig.DIGESTER_MULTIPLIER.getAsDouble();
			case "biomancy:bio_brewing" -> WasteConfig.BIO_LAB_MULTIPLIER.getAsDouble();
			case "biomancy:bio_forging" -> WasteConfig.BIO_FORGE_MULTIPLIER.getAsDouble();
			default -> WasteConfig.OTHER_MULTIPLIER.getAsDouble();
		};
	}

	/** Drains sludge out of a machine (pipes, pumps, the push logic). */
	public static FluidStack drain(BlockEntity machine, int maxAmount, IFluidHandler.FluidAction action) {
		int amount = Math.min(maxAmount, get(machine));
		if (amount <= 0) return FluidStack.EMPTY;
		if (action.execute()) set(machine, get(machine) - amount);
		return new FluidStack(ModRegistry.SLUDGE.get(), amount);
	}

	/**
	 * Runs every server tick of a machine: periodically pushes sludge out and handles overflow.
	 */
	public static void tick(BlockEntity machine, ServerLevel level) {
		BlockPos pos = machine.getBlockPos();
		// spread machines over the interval instead of all of them ejecting on the same tick
		if ((level.getGameTime() + pos.hashCode()) % WasteConfig.EJECT_INTERVAL.getAsInt() != 0) return;
		if (get(machine) <= 0) return;

		pushIntoNeighbors(machine, level, pos);

		if (!isFull(machine)) return;

		if (WasteConfig.OVERFLOW_BEHAVIOR.get() == WasteConfig.OverflowBehavior.LEAK && leak(machine, level, pos)) return;

		// clogged (or nowhere to leak): bubble and gurgle
		level.sendParticles(SLUDGE_PARTICLE, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 6, 0.25, 0.05, 0.25, 0);
		if (level.random.nextInt(4) == 0) {
			level.playSound(null, pos, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.BLOCKS, 0.5f, 0.5f);
		}
	}

	private static void pushIntoNeighbors(BlockEntity machine, ServerLevel level, BlockPos pos) {
		for (Direction direction : Direction.values()) {
			int stored = get(machine);
			if (stored <= 0) return;

			BlockPos neighborPos = pos.relative(direction);
			if (level.getBlockEntity(neighborPos) instanceof WasteProducer) continue; // don't feed machines into each other

			IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, neighborPos, direction.getOpposite());
			if (handler == null) continue;

			int filled = handler.fill(new FluidStack(ModRegistry.SLUDGE.get(), stored), IFluidHandler.FluidAction.EXECUTE);
			if (filled > 0) set(machine, stored - filled);
		}
	}

	/**
	 * Spills one bucket of sludge into a free spot next to the machine (above first, then the sides).
	 *
	 * @return true if it leaked
	 */
	private static boolean leak(BlockEntity machine, ServerLevel level, BlockPos pos) {
		for (Direction direction : new Direction[]{Direction.UP, Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
			BlockPos target = pos.relative(direction);
			BlockState state = level.getBlockState(target);
			if (!state.canBeReplaced() || !state.getFluidState().isEmpty() && !state.getFluidState().is(ModRegistry.SLUDGE.get())) continue;
			if (state.getFluidState().isSource()) continue;

			level.setBlockAndUpdate(target, ModRegistry.SLUDGE.get().defaultFluidState().createLegacyBlock());
			level.playSound(null, target, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.8f, 0.6f);
			set(machine, get(machine) - FluidType.BUCKET_VOLUME);
			return true;
		}
		return false;
	}
}
