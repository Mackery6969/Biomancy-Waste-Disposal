package com.mackery6969.biomancywaste;

import com.mackery6969.biomancywaste.block.CloacaBlock;
import com.mackery6969.biomancywaste.block.CloacaBlockEntity;
import com.mackery6969.biomancywaste.block.SludgeBlock;
import com.mojang.serialization.Codec;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public final class ModRegistry {
	private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(BiomancyWaste.MOD_ID);
	private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(BiomancyWaste.MOD_ID);
	private static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, BiomancyWaste.MOD_ID);
	private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, BiomancyWaste.MOD_ID);
	private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, BiomancyWaste.MOD_ID);
	private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, BiomancyWaste.MOD_ID);
	private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, BiomancyWaste.MOD_ID);

	// ---- Sludge (the waste fluid) ----
	public static final DeferredHolder<FluidType, FluidType> SLUDGE_TYPE = FLUID_TYPES.register("sludge", () -> new FluidType(FluidType.Properties.create()
			.descriptionId("fluid_type.biomancy_waste.sludge")
			.density(1400)
			.viscosity(4000)
			.motionScale(0.003)
			.canSwim(false)
			.canDrown(true)
			.sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
			.sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));

	public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> SLUDGE = FLUIDS.register("sludge", () -> new BaseFlowingFluid.Source(ModRegistry.SLUDGE_PROPERTIES));
	public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_SLUDGE = FLUIDS.register("flowing_sludge", () -> new BaseFlowingFluid.Flowing(ModRegistry.SLUDGE_PROPERTIES));

	public static final DeferredBlock<SludgeBlock> SLUDGE_BLOCK = BLOCKS.register("sludge", () -> new SludgeBlock(SLUDGE.get(),
			BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).mapColor(MapColor.TERRACOTTA_BROWN)));
	public static final DeferredItem<BucketItem> SLUDGE_BUCKET = ITEMS.register("sludge_bucket", () -> new BucketItem(SLUDGE.get(),
			new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

	private static final BaseFlowingFluid.Properties SLUDGE_PROPERTIES = new BaseFlowingFluid.Properties(SLUDGE_TYPE, SLUDGE, FLOWING_SLUDGE)
			.bucket(SLUDGE_BUCKET)
			.block(SLUDGE_BLOCK)
			.slopeFindDistance(2)
			.levelDecreasePerBlock(2)
			.tickRate(30);

	// ---- Cloaca ----
	public static final DeferredBlock<CloacaBlock> CLOACA = BLOCKS.register("cloaca", () -> new CloacaBlock(
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_PINK)
					.strength(3f, 3f)
					.sound(SoundType.SLIME_BLOCK)));
	public static final DeferredItem<BlockItem> CLOACA_ITEM = ITEMS.registerSimpleBlockItem(CLOACA);

	@SuppressWarnings("DataFlowIssue")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CloacaBlockEntity>> CLOACA_BLOCK_ENTITY = BLOCK_ENTITIES.register("cloaca",
			() -> BlockEntityType.Builder.of(CloacaBlockEntity::new, CLOACA.get()).build(null));

	// ---- Data Attachments ----
	/**
	 * Millibuckets of sludge stored inside a Biomancy machine. Attached to the machine's block entity and saved with it.
	 */
	public static final Supplier<AttachmentType<Integer>> STORED_WASTE = ATTACHMENTS.register("stored_waste",
			() -> AttachmentType.builder(() -> 0).serialize(Codec.INT).build());

	// ---- Creative Tab ----
	public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
			.title(Component.translatable("itemGroup.biomancy_waste"))
			.icon(() -> SLUDGE_BUCKET.get().getDefaultInstance())
			.displayItems((params, output) -> {
				output.accept(CLOACA_ITEM.get());
				output.accept(SLUDGE_BUCKET.get());
			})
			.build());

	private ModRegistry() {}

	static void register(IEventBus modEventBus) {
		FLUID_TYPES.register(modEventBus);
		FLUIDS.register(modEventBus);
		BLOCKS.register(modEventBus);
		ITEMS.register(modEventBus);
		BLOCK_ENTITIES.register(modEventBus);
		ATTACHMENTS.register(modEventBus);
		TABS.register(modEventBus);
		modEventBus.addListener(ModRegistry::registerCapabilities);
	}

	private static void registerCapabilities(RegisterCapabilitiesEvent event) {
		event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CLOACA_BLOCK_ENTITY.get(), (cloaca, side) -> cloaca.getExternalFluidHandler());
	}
}
