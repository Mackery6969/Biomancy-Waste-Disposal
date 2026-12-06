package com.mackery6969.biomancywaste;

import com.mackery6969.biomancywaste.block.CloacaBlock;
import com.mackery6969.biomancywaste.block.CloacaBlockEntity;
import com.mojang.serialization.Codec;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public final class ModRegistry {
	private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(BiomancyWaste.MOD_ID);
	private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(BiomancyWaste.MOD_ID);
	private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, BiomancyWaste.MOD_ID);
	private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, BiomancyWaste.MOD_ID);
	private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, BiomancyWaste.MOD_ID);

	// ---- Items ----
	public static final DeferredItem<Item> ORGANIC_WASTE = ITEMS.registerSimpleItem("organic_waste");

	// ---- Blocks ----
	public static final DeferredBlock<CloacaBlock> CLOACA = BLOCKS.register("cloaca", () -> new CloacaBlock(
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_PINK)
					.strength(3f, 3f)
					.sound(SoundType.SLIME_BLOCK)));
	public static final DeferredItem<BlockItem> CLOACA_ITEM = ITEMS.registerSimpleBlockItem(CLOACA);

	// ---- Block Entities ----
	@SuppressWarnings("DataFlowIssue")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CloacaBlockEntity>> CLOACA_BLOCK_ENTITY = BLOCK_ENTITIES.register("cloaca",
			() -> BlockEntityType.Builder.of(CloacaBlockEntity::new, CLOACA.get()).build(null));

	// ---- Data Attachments ----
	/**
	 * Waste units stored inside a Biomancy machine. Attached to the machine's block entity and saved with it.
	 */
	public static final Supplier<AttachmentType<Integer>> STORED_WASTE = ATTACHMENTS.register("stored_waste",
			() -> AttachmentType.builder(() -> 0).serialize(Codec.INT).build());

	// ---- Creative Tab ----
	public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
			.title(Component.translatable("itemGroup.biomancy_waste"))
			.icon(() -> ORGANIC_WASTE.get().getDefaultInstance())
			.displayItems((params, output) -> {
				output.accept(CLOACA_ITEM.get());
				output.accept(ORGANIC_WASTE.get());
			})
			.build());

	// ---- Tags ----
	/** Blocks Biomancy machines are allowed to push their waste into. */
	public static final TagKey<Block> ACCEPTS_WASTE = BlockTags.create(BiomancyWaste.id("accepts_waste"));
	/** Items the Cloaca can digest. */
	public static final TagKey<Item> DIGESTIBLE_WASTE = ItemTags.create(BiomancyWaste.id("digestible_waste"));

	private ModRegistry() {}

	static void register(IEventBus modEventBus) {
		BLOCKS.register(modEventBus);
		ITEMS.register(modEventBus);
		BLOCK_ENTITIES.register(modEventBus);
		ATTACHMENTS.register(modEventBus);
		TABS.register(modEventBus);
		modEventBus.addListener(ModRegistry::registerCapabilities);
	}

	private static void registerCapabilities(RegisterCapabilitiesEvent event) {
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CLOACA_BLOCK_ENTITY.get(), (cloaca, side) -> cloaca.getExternalItemHandler());
	}
}
