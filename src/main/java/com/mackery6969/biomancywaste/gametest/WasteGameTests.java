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
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

import java.lang.reflect.Method;
import java.util.List;

/**
 * Integration tests against the real Biomancy machines. Run with {@code ./gradlew runGameTestServer}
 * (needs the Biomancy port + GeckoLib jars in ./libs).
 */
@GameTestHolder(BiomancyWaste.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WasteGameTests {
	private static final BlockPos MACHINE = new BlockPos(2, 1, 2);
	private static final BlockPos BESIDE = MACHINE.east();
	private static final IFluidHandler.FluidAction EXECUTE = IFluidHandler.FluidAction.EXECUTE;

	@EventBusSubscriber(modid = BiomancyWaste.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
	static final class Registration {
		@SubscribeEvent
		static void register(RegisterGameTestsEvent event) {
			event.register(WasteGameTests.class);
		}
	}

	// ---- helpers ----

	private static Block biomancyBlock(String path) {
		return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("biomancy", path));
	}

	private static ItemStack biomancyItem(String path, int count) {
		return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("biomancy", path)), count);
	}

	private static BlockEntity placeMachine(GameTestHelper helper, String machine) {
		helper.setBlock(MACHINE, biomancyBlock(machine));
		BlockEntity blockEntity = helper.getBlockEntity(MACHINE);
		helper.assertTrue(blockEntity instanceof WasteProducer, "mixin was not applied to " + machine);
		return blockEntity;
	}

	private static IItemHandler items(GameTestHelper helper, Direction side) {
		return helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(MACHINE), side);
	}

	private static IFluidHandler fluids(GameTestHelper helper, BlockPos pos, Direction side) {
		return helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(pos), side);
	}

	private static void loadDecomposer(GameTestHelper helper) {
		items(helper, Direction.UP).insertItem(0, new ItemStack(Items.ROTTEN_FLESH, 8), false);
		items(helper, Direction.NORTH).insertItem(0, biomancyItem("nutrient_paste", 16), false);
	}

	private static boolean hasOutput(GameTestHelper helper) {
		IItemHandler output = items(helper, Direction.DOWN);
		for (int i = 0; i < output.getSlots(); i++) {
			if (!output.getStackInSlot(i).isEmpty()) return true;
		}
		return false;
	}

	// ---- production ----

	@GameTest(template = "empty", timeoutTicks = 400)
	public static void decomposerCraftProducesSludge(GameTestHelper helper) {
		BlockEntity machine = placeMachine(helper, "decomposer");
		loadDecomposer(helper);
		helper.succeedWhen(() -> {
			helper.assertTrue(hasOutput(helper), "decomposer has not crafted yet");
			helper.assertTrue(WasteStorage.get(machine) > 0, "craft produced no sludge");
		});
	}

	@GameTest(template = "empty")
	public static void bioForgeCraftProducesSludge(GameTestHelper helper) throws ReflectiveOperationException {
		BlockEntity bioforge = placeMachine(helper, "bio_forge");
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);

		Class<?> menuClass = Class.forName("com.github.elenterius.biomancy.menu.BioForgeMenu");
		Method create = menuClass.getMethod("createServerMenu", int.class, Inventory.class, bioforge.getClass());
		Object menu = create.invoke(null, 0, player.getInventory(), bioforge);

		@SuppressWarnings("unchecked")
		RecipeType<Recipe<?>> type = (RecipeType<Recipe<?>>) BuiltInRegistries.RECIPE_TYPE.get(ResourceLocation.fromNamespaceAndPath("biomancy", "bio_forging"));
		List<? extends RecipeHolder<?>> recipes = helper.getLevel().getRecipeManager().getAllRecipesFor((RecipeType) type);
		helper.assertTrue(!recipes.isEmpty(), "no bio_forging recipes loaded");
		Recipe<?> recipe = recipes.getFirst().value();

		Method consume = null;
		for (Method method : menuClass.getDeclaredMethods()) {
			if (method.getName().equals("consumeCraftingIngredients")) consume = method;
		}
		helper.assertTrue(consume != null, "BioForgeMenu.consumeCraftingIngredients not found");
		consume.setAccessible(true);
		consume.invoke(menu, player.getInventory(), recipe);

		helper.assertTrue(WasteStorage.get(bioforge) > 0, "Bio-Forge craft produced no sludge");
		helper.succeed();
	}

	// ---- moving sludge ----

	@GameTest(template = "empty", timeoutTicks = 100)
	public static void sludgeIsPushedIntoCloaca(GameTestHelper helper) {
		BlockEntity machine = placeMachine(helper, "decomposer");
		helper.setBlock(BESIDE, ModRegistry.CLOACA.get());
		WasteStorage.set(machine, 1500);

		helper.succeedWhen(() -> {
			CloacaBlockEntity cloaca = (CloacaBlockEntity) helper.getBlockEntity(BESIDE);
			helper.assertTrue(cloaca.getStoredAmount() >= 1250, "cloaca should have received the sludge, has " + cloaca.getStoredAmount());
			helper.assertTrue(WasteStorage.get(machine) == 0, "machine should be empty, has " + WasteStorage.get(machine));
		});
	}

	@GameTest(template = "empty")
	public static void pipesCanDrainSludgeAndStillFillNutrients(GameTestHelper helper) {
		for (String name : List.of("decomposer", "digester", "bio_lab", "bio_forge")) {
			BlockEntity machine = placeMachine(helper, name);
			WasteStorage.set(machine, 1000);

			IFluidHandler handler = fluids(helper, MACHINE, Direction.WEST);
			helper.assertTrue(handler != null, name + " exposes no fluid handler");

			FluidStack drained = handler.drain(400, EXECUTE);
			helper.assertTrue(drained.is(ModRegistry.SLUDGE.get()) && drained.getAmount() == 400, name + ": drain(int) returned " + drained);
			drained = handler.drain(new FluidStack(ModRegistry.SLUDGE.get(), 100), EXECUTE);
			helper.assertTrue(drained.getAmount() == 100, name + ": drain(FluidStack) returned " + drained);
			helper.assertTrue(WasteStorage.get(machine) == 500, name + ": expected 500 mB left, has " + WasteStorage.get(machine));

			helper.assertTrue(handler.fill(new FluidStack(ModRegistry.SLUDGE.get(), 1000), EXECUTE) == 0, name + ": accepted sludge as input");
			helper.setBlock(MACHINE, Blocks.AIR);
		}
		helper.succeed();
	}

	@GameTest(template = "empty", timeoutTicks = 300)
	public static void cloacaDigestsSludge(GameTestHelper helper) {
		helper.setBlock(MACHINE, ModRegistry.CLOACA.get());
		IFluidHandler handler = fluids(helper, MACHINE, Direction.UP);
		helper.assertTrue(handler.fill(new FluidStack(ModRegistry.SLUDGE.get(), 500), EXECUTE) == 500, "cloaca did not accept sludge");
		helper.assertTrue(handler.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 500), EXECUTE) == 0, "cloaca accepted water");
		helper.assertTrue(handler.drain(100, EXECUTE).isEmpty(), "cloaca must not allow draining");
		CloacaBlockEntity cloaca = (CloacaBlockEntity) helper.getBlockEntity(MACHINE);
		helper.succeedWhen(() -> helper.assertTrue(cloaca.getStoredAmount() == 0, "cloaca has not digested its sludge"));
	}

	// ---- overflow ----

	@GameTest(template = "empty", timeoutTicks = 100)
	public static void fullMachineLeaksIntoWorld(GameTestHelper helper) {
		BlockEntity machine = placeMachine(helper, "decomposer");
		WasteStorage.set(machine, WasteStorage.capacity() + 200);
		helper.succeedWhen(() -> {
			helper.assertBlockPresent(ModRegistry.SLUDGE_BLOCK.get(), MACHINE.above());
			helper.assertTrue(WasteStorage.get(machine) == WasteStorage.capacity() - 800, "leak should remove one bucket");
		});
	}

	@BeforeBatch(batch = "clog")
	public static void enableClogMode(ServerLevel level) {
		WasteConfig.OVERFLOW_BEHAVIOR.set(WasteConfig.OverflowBehavior.CLOG);
	}

	@AfterBatch(batch = "clog")
	public static void restoreLeakMode(ServerLevel level) {
		WasteConfig.OVERFLOW_BEHAVIOR.set(WasteConfig.OverflowBehavior.LEAK);
	}

	@GameTest(template = "empty", timeoutTicks = 400, batch = "clog")
	public static void cloggedMachineStopsUntilDrained(GameTestHelper helper) {
		BlockEntity machine = placeMachine(helper, "decomposer");
		WasteStorage.set(machine, WasteStorage.capacity());
		loadDecomposer(helper);

		// clogged with nowhere to put sludge: nothing gets crafted and nothing leaks
		helper.runAtTickTime(120, () -> {
			helper.assertFalse(hasOutput(helper), "clogged decomposer crafted anyway");
			helper.assertBlockNotPresent(ModRegistry.SLUDGE_BLOCK.get(), MACHINE.above());
			helper.setBlock(BESIDE, ModRegistry.CLOACA.get());
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(helper.getTick() > 120, "waiting for the clogged phase to finish");
			helper.assertTrue(hasOutput(helper), "decomposer did not resume after draining");
		});
	}

	// ---- sludge in the world ----

	@GameTest(template = "empty")
	public static void sludgeRotsSurroundingBlocks(GameTestHelper helper) {
		BlockPos center = MACHINE;
		for (Direction direction : Direction.values()) {
			helper.setBlock(center.relative(direction), direction == Direction.UP ? Blocks.OAK_LEAVES : Blocks.GRASS_BLOCK);
		}
		helper.setBlock(center, ModRegistry.SLUDGE_BLOCK.get());

		BlockPos absolute = helper.absolutePos(center);
		BlockState sludge = helper.getLevel().getBlockState(absolute);
		for (int i = 0; i < 200; i++) {
			sludge.randomTick(helper.getLevel(), absolute, helper.getLevel().random);
		}

		helper.assertBlockPresent(Blocks.AIR, center.above()); // leaves dissolved
		helper.assertBlockPresent(Blocks.COARSE_DIRT, center.below()); // grass -> dirt -> coarse dirt
		helper.succeed();
	}

	@GameTest(template = "empty", timeoutTicks = 100)
	public static void sludgeDigestsCreatures(GameTestHelper helper) {
		helper.setBlock(MACHINE.below(), Blocks.STONE);
		helper.setBlock(MACHINE, ModRegistry.SLUDGE_BLOCK.get());
		Pig pig = helper.spawn(EntityType.PIG, MACHINE);
		float startHealth = pig.getHealth();
		helper.succeedWhen(() -> helper.assertTrue(pig.getHealth() < startHealth, "pig in sludge took no damage"));
	}
}
