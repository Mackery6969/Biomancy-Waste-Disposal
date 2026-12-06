package com.mackery6969.biomancywaste;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/**
 * Server config (per world: serverconfig/biomancy_waste-server.toml).
 */
public final class WasteConfig {
	private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

	static {
		BUILDER.comment("How much waste Biomancy machines produce per finished craft.",
				"waste units per craft = (baseWastePerCraft + nutrientsConsumed * wastePerNutrient) * machine multiplier").push("production");
	}

	public static final ModConfigSpec.DoubleValue BASE_WASTE_PER_CRAFT = BUILDER
			.comment("Flat amount of waste units every finished craft produces.")
			.defineInRange("baseWastePerCraft", 2.0, 0.0, 1024.0);

	public static final ModConfigSpec.DoubleValue WASTE_PER_NUTRIENT = BUILDER
			.comment("Extra waste units per nutrient the machine burned for the craft.")
			.defineInRange("wastePerNutrient", 1.0, 0.0, 1024.0);

	public static final ModConfigSpec.DoubleValue DECOMPOSER_MULTIPLIER = BUILDER
			.comment("Multiplier for the Decomposer (biomancy:decomposing recipes).")
			.defineInRange("decomposerMultiplier", 1.0, 0.0, 64.0);

	public static final ModConfigSpec.DoubleValue DIGESTER_MULTIPLIER = BUILDER
			.comment("Multiplier for the Digester (biomancy:digesting recipes).")
			.defineInRange("digesterMultiplier", 1.5, 0.0, 64.0);

	public static final ModConfigSpec.DoubleValue BIO_LAB_MULTIPLIER = BUILDER
			.comment("Multiplier for the Bio-Lab (biomancy:bio_brewing recipes).")
			.defineInRange("bioLabMultiplier", 0.5, 0.0, 64.0);

	public static final ModConfigSpec.DoubleValue OTHER_MULTIPLIER = BUILDER
			.comment("Multiplier for any other Biomancy machine recipe type.")
			.defineInRange("otherMultiplier", 1.0, 0.0, 64.0);

	public static final ModConfigSpec.ConfigValue<List<? extends String>> EXEMPT_RECIPES = BUILDER
			.comment("Recipe ids that never produce waste, e.g. \"biomancy_waste:decomposing/organic_waste\".")
			.defineListAllowEmpty("exemptRecipes", List.of(), () -> "", o -> o instanceof String);

	static {
		BUILDER.pop().comment("What happens to the waste once it is inside a machine.").push("storage");
	}

	public static final ModConfigSpec.IntValue WASTE_PER_ITEM = BUILDER
			.comment("Waste units that make up one Organic Waste item.")
			.defineInRange("wastePerItem", 8, 1, 1024);

	public static final ModConfigSpec.IntValue MAX_STORED_WASTE = BUILDER
			.comment("Waste units a machine can hold. A machine at or above this amount is clogged and stops crafting.")
			.defineInRange("maxStoredWaste", 32, 1, 1 << 20);

	public static final ModConfigSpec.IntValue EJECT_INTERVAL = BUILDER
			.comment("Ticks between attempts to push waste into adjacent blocks tagged #biomancy_waste:accepts_waste.")
			.defineInRange("ejectInterval", 20, 1, 1200);

	public static final ModConfigSpec.BooleanValue SPILL_WHEN_CLOGGED = BUILDER
			.comment("If true, a clogged machine with nowhere to push waste vomits it onto the ground instead of stopping.")
			.define("spillWhenClogged", false);

	static {
		BUILDER.pop().push("cloaca");
	}

	public static final ModConfigSpec.IntValue CLOACA_DIGEST_TIME = BUILDER
			.comment("Ticks the Cloaca needs to digest one Organic Waste item.")
			.defineInRange("digestTime", 100, 1, 72000);

	static {
		BUILDER.pop();
	}

	static final ModConfigSpec SPEC = BUILDER.build();

	private WasteConfig() {}
}
