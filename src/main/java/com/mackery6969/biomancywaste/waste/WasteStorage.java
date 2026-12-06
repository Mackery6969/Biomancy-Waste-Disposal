package com.mackery6969.biomancywaste.waste;

import com.mackery6969.biomancywaste.ModRegistry;
import com.mackery6969.biomancywaste.WasteConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.joml.Vector3f;

/**
 * All waste bookkeeping for Biomancy machines. Called from {@code BiomancyMachineMixin}.
 */
public final class WasteStorage {
	private static final DustParticleOptions SLUDGE_PARTICLE = new DustParticleOptions(new Vector3f(0.35f, 0.3f, 0.12f), 1.2f);

	private WasteStorage() {}

	public static int get(BlockEntity machine) {
		return machine.getData(ModRegistry.STORED_WASTE);
	}

	public static void set(BlockEntity machine, int amount) {
		machine.setData(ModRegistry.STORED_WASTE, Math.max(0, amount));
		machine.setChanged();
	}

	public static boolean isClogged(BlockEntity machine) {
		return get(machine) >= WasteConfig.MAX_STORED_WASTE.getAsInt();
	}

	/**
	 * Called when a machine finished a craft and burned {@code nutrientsConsumed} nutrients for it.
	 */
	public static void onCraftCompleted(BlockEntity machine, RecipeHolder<?> recipe, int nutrientsConsumed) {
		if (WasteConfig.EXEMPT_RECIPES.get().contains(recipe.id().toString())) return;

		double waste = (WasteConfig.BASE_WASTE_PER_CRAFT.getAsDouble() + Math.max(0, nutrientsConsumed) * WasteConfig.WASTE_PER_NUTRIENT.getAsDouble())
				* multiplierFor(recipe);
		if (waste <= 0) return;

		// round randomly so fractional amounts still add up correctly on average
		int units = (int) waste;
		if (machine.getLevel() != null && machine.getLevel().random.nextDouble() < waste - units) units++;
		if (units > 0) set(machine, get(machine) + units);
	}

	private static double multiplierFor(RecipeHolder<?> recipe) {
		ResourceLocation type = BuiltInRegistries.RECIPE_TYPE.getKey(recipe.value().getType());
		if (type == null) return WasteConfig.OTHER_MULTIPLIER.getAsDouble();
		return switch (type.toString()) {
			case "biomancy:decomposing" -> WasteConfig.DECOMPOSER_MULTIPLIER.getAsDouble();
			case "biomancy:digesting" -> WasteConfig.DIGESTER_MULTIPLIER.getAsDouble();
			case "biomancy:bio_brewing" -> WasteConfig.BIO_LAB_MULTIPLIER.getAsDouble();
			default -> WasteConfig.OTHER_MULTIPLIER.getAsDouble();
		};
	}

	/**
	 * Runs every server tick of a machine: periodically pushes waste out and shows that a machine is clogged.
	 */
	public static void tick(BlockEntity machine, ServerLevel level) {
		BlockPos pos = machine.getBlockPos();
		// spread machines over the interval instead of all of them ejecting on the same tick
		if ((level.getGameTime() + pos.hashCode()) % WasteConfig.EJECT_INTERVAL.getAsInt() != 0) return;

		int stored = get(machine);
		int perItem = WasteConfig.WASTE_PER_ITEM.getAsInt();
		if (stored < perItem) return;

		int ejected = ejectIntoNeighbors(level, pos, stored / perItem);
		stored -= ejected * perItem;

		if (stored >= WasteConfig.MAX_STORED_WASTE.getAsInt()) {
			if (WasteConfig.SPILL_WHEN_CLOGGED.getAsBoolean()) {
				int count = Math.min(stored / perItem, ModRegistry.ORGANIC_WASTE.get().getDefaultMaxStackSize());
				Block.popResourceFromFace(level, pos, Direction.UP, new ItemStack(ModRegistry.ORGANIC_WASTE.get(), count));
				level.playSound(null, pos, SoundEvents.SLIME_SQUISH, SoundSource.BLOCKS, 0.8f, 0.6f);
				stored -= count * perItem;
			}
			else {
				level.sendParticles(SLUDGE_PARTICLE, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 6, 0.25, 0.05, 0.25, 0);
				if (level.random.nextInt(4) == 0) {
					level.playSound(null, pos, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.BLOCKS, 0.5f, 0.5f);
				}
			}
		}

		if (stored != get(machine)) set(machine, stored);
	}

	/**
	 * @return how many waste items were accepted by neighbors
	 */
	private static int ejectIntoNeighbors(ServerLevel level, BlockPos pos, int maxItems) {
		int ejected = 0;
		for (Direction direction : Direction.values()) {
			if (ejected >= maxItems) break;

			BlockPos neighborPos = pos.relative(direction);
			if (!level.getBlockState(neighborPos).is(ModRegistry.ACCEPTS_WASTE)) continue;

			IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, neighborPos, direction.getOpposite());
			if (handler == null) continue;

			int count = Math.min(maxItems - ejected, ModRegistry.ORGANIC_WASTE.get().getDefaultMaxStackSize());
			ItemStack remainder = ItemHandlerHelper.insertItemStacked(handler, new ItemStack(ModRegistry.ORGANIC_WASTE.get(), count), false);
			ejected += count - remainder.getCount();
		}
		return ejected;
	}

}
