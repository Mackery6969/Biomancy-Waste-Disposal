package com.mackery6969.biomancywaste.gametest;

import com.mackery6969.biomancywaste.BiomancyWaste;
import com.mackery6969.biomancywaste.ModRegistry;
import com.mackery6969.biomancywaste.WasteConfig;
import com.mackery6969.biomancywaste.block.CloacaBlockEntity;
import com.mackery6969.biomancywaste.waste.WasteProducer;
import com.mackery6969.biomancywaste.waste.WasteStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Integration tests against the real Biomancy machines. Run with {@code ./gradlew runGameTestServer}
 * (needs the Biomancy port + GeckoLib jars in ./libs).
 */
@GameTestHolder(BiomancyWaste.MOD_ID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = BiomancyWaste.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class WasteGameTests {
	private static final BlockPos MACHINE = new BlockPos(2, 1, 2);
	private static final BlockPos BESIDE = MACHINE.east();

	@SubscribeEvent
	static void register(RegisterGameTestsEvent event) {
		event.register(WasteGameTests.class);
	}

	private static Block biomancyBlock(String path) {
		return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("biomancy", path));
	}

	private static ItemStack biomancyItem(String path, int count) {
		return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("biomancy", path)), count);
	}

	private static BlockEntity placeDecomposer(GameTestHelper helper) {
		helper.setBlock(MACHINE, biomancyBlock("decomposer"));
		BlockEntity machine = helper.getBlockEntity(MACHINE);
		helper.assertTrue(machine instanceof WasteProducer, "mixin was not applied to Biomancy's MachineBlockEntity");
		return machine;
	}

	private static IItemHandler machineSide(GameTestHelper helper, Direction side) {
		return helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(MACHINE), side);
	}

	private static void loadDecomposer(GameTestHelper helper) {
		machineSide(helper, Direction.UP).insertItem(0, new ItemStack(Items.ROTTEN_FLESH, 8), false);
		machineSide(helper, Direction.NORTH).insertItem(0, biomancyItem("nutrient_paste", 16), false);
	}

	private static boolean hasOutput(GameTestHelper helper) {
		IItemHandler output = machineSide(helper, Direction.DOWN);
		for (int i = 0; i < output.getSlots(); i++) {
			if (!output.getStackInSlot(i).isEmpty()) return true;
		}
		return false;
	}

	@GameTest(template = "empty", timeoutTicks = 400)
	public static void craftingProducesWaste(GameTestHelper helper) {
		BlockEntity machine = placeDecomposer(helper);
		loadDecomposer(helper);
		helper.succeedWhen(() -> {
			helper.assertTrue(hasOutput(helper), "decomposer has not crafted yet");
			helper.assertTrue(WasteStorage.get(machine) > 0, "craft produced no waste");
		});
	}

	@GameTest(template = "empty", timeoutTicks = 100)
	public static void wasteIsEjectedIntoCloaca(GameTestHelper helper) {
		BlockEntity machine = placeDecomposer(helper);
		helper.setBlock(BESIDE, ModRegistry.CLOACA.get());
		int perItem = WasteConfig.WASTE_PER_ITEM.getAsInt();
		WasteStorage.set(machine, perItem * 3 + 1);

		helper.succeedWhen(() -> {
			CloacaBlockEntity cloaca = (CloacaBlockEntity) helper.getBlockEntity(BESIDE);
			helper.assertTrue(cloaca.getStored().getCount() == 3, "cloaca should hold 3 waste, has " + cloaca.getStored().getCount());
			helper.assertTrue(WasteStorage.get(machine) == 1, "machine should keep the remainder, has " + WasteStorage.get(machine));
		});
	}

	@GameTest(template = "empty", timeoutTicks = 400)
	public static void cloggedMachineStopsUntilDrained(GameTestHelper helper) {
		BlockEntity machine = placeDecomposer(helper);
		WasteStorage.set(machine, WasteConfig.MAX_STORED_WASTE.getAsInt());
		loadDecomposer(helper);

		// clogged with nowhere to put waste: nothing gets crafted
		helper.runAtTickTime(120, () -> {
			helper.assertFalse(hasOutput(helper), "clogged decomposer crafted anyway");
			helper.setBlock(BESIDE, ModRegistry.CLOACA.get());
		});
		// once the waste is drained into the cloaca, crafting resumes
		helper.succeedWhen(() -> {
			helper.assertTrue(helper.getTick() > 120, "waiting for the clogged phase to finish");
			helper.assertTrue(hasOutput(helper), "decomposer did not resume after draining");
		});
	}

	@GameTest(template = "empty", timeoutTicks = 300)
	public static void cloacaDigestsWaste(GameTestHelper helper) {
		helper.setBlock(MACHINE, ModRegistry.CLOACA.get());
		CloacaBlockEntity cloaca = (CloacaBlockEntity) helper.getBlockEntity(MACHINE);
		cloaca.getExternalItemHandler().insertItem(0, new ItemStack(ModRegistry.ORGANIC_WASTE.get(), 2), false);
		helper.assertTrue(cloaca.getExternalItemHandler().extractItem(0, 1, false).isEmpty(), "cloaca must not allow extraction");
		helper.succeedWhen(() -> helper.assertTrue(cloaca.getStored().isEmpty(), "cloaca has not digested its waste"));
	}
}
