package com.mackery6969.biomancywaste;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/**
 * Server config (per world: serverconfig/biomancy_waste-server.toml).
 */
public final class WasteConfig {
	private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

	public enum OverflowBehavior {
		/** A full machine dumps sludge into the world and keeps working. */
		LEAK,
		/** A full machine stops crafting until it is drained. */
		CLOG
	}

	static {
		BUILDER.comment("How much sludge (in millibuckets) Biomancy machines produce per finished craft.",
				"sludge per craft = (baseWastePerCraft + nutrientsConsumed * wastePerNutrient) * machine multiplier").push("production");
	}

	public static final ModConfigSpec.DoubleValue BASE_WASTE_PER_CRAFT = BUILDER
			.comment("Flat amount of sludge (mB) every finished craft produces.")
			.defineInRange("baseWastePerCraft", 50.0, 0.0, 100000.0);

	public static final ModConfigSpec.DoubleValue WASTE_PER_NUTRIENT = BUILDER
			.comment("Extra sludge (mB) per nutrient the machine burned for the craft.")
			.defineInRange("wastePerNutrient", 25.0, 0.0, 100000.0);

	public static final ModConfigSpec.DoubleValue DECOMPOSER_MULTIPLIER = BUILDER
			.comment("Multiplier for the Decomposer (biomancy:decomposing recipes).")
			.defineInRange("decomposerMultiplier", 1.0, 0.0, 64.0);

	public static final ModConfigSpec.DoubleValue DIGESTER_MULTIPLIER = BUILDER
			.comment("Multiplier for the Digester (biomancy:digesting recipes).")
			.defineInRange("digesterMultiplier", 1.5, 0.0, 64.0);

	public static final ModConfigSpec.DoubleValue BIO_LAB_MULTIPLIER = BUILDER
			.comment("Multiplier for the Bio-Lab (biomancy:bio_brewing recipes).")
			.defineInRange("bioLabMultiplier", 0.5, 0.0, 64.0);

	public static final ModConfigSpec.DoubleValue BIO_FORGE_MULTIPLIER = BUILDER
			.comment("Multiplier for the Bio-Forge (biomancy:bio_forging recipes).")
			.defineInRange("bioForgeMultiplier", 1.0, 0.0, 64.0);

	public static final ModConfigSpec.DoubleValue OTHER_MULTIPLIER = BUILDER
			.comment("Multiplier for any other Biomancy machine recipe type.")
			.defineInRange("otherMultiplier", 1.0, 0.0, 64.0);

	public static final ModConfigSpec.ConfigValue<List<? extends String>> EXEMPT_RECIPES = BUILDER
			.comment("Recipe ids that never produce sludge, e.g. \"biomancy:decomposing/rotten_flesh\". (Not checked for the Bio-Forge.)")
			.defineListAllowEmpty("exemptRecipes", List.of(), () -> "", o -> o instanceof String);

	static {
		BUILDER.pop().comment("What happens to the sludge once it is inside a machine.").push("storage");
	}

	public static final ModConfigSpec.IntValue WASTE_CAPACITY = BUILDER
			.comment("Sludge (mB) a machine can hold before it overflows.")
			.defineInRange("wasteCapacity", 4000, 1000, 1 << 24);

	public static final ModConfigSpec.IntValue EJECT_INTERVAL = BUILDER
			.comment("Ticks between attempts to push sludge into adjacent fluid handlers (Cloaca, tanks, pipes that accept input).",
					"Pipes can also pull sludge out of any side of the machine at any time.")
			.defineInRange("ejectInterval", 20, 1, 1200);

	public static final ModConfigSpec.EnumValue<OverflowBehavior> OVERFLOW_BEHAVIOR = BUILDER
			.comment("LEAK: a full machine spills a bucket of sludge into the world next to it and keeps working.",
					"CLOG: a full machine stops crafting until it is drained.")
			.defineEnum("overflowBehavior", OverflowBehavior.LEAK);

	static {
		BUILDER.pop().comment("Sludge in the world.").push("sludge");
	}

	public static final ModConfigSpec.DoubleValue SLUDGE_DAMAGE = BUILDER
			.comment("Damage per second dealt to creatures standing in sludge.")
			.defineInRange("damagePerSecond", 2.0, 0.0, 100.0);

	public static final ModConfigSpec.BooleanValue SLUDGE_CORRODES = BUILDER
			.comment("Whether sludge rots nearby blocks: plants and leaves dissolve, grass rots to dirt, dirt to coarse dirt.")
			.define("corrodesEnvironment", true);

	static {
		BUILDER.pop().push("cloaca");
	}

	public static final ModConfigSpec.IntValue CLOACA_CAPACITY = BUILDER
			.comment("Sludge (mB) the Cloaca can hold.")
			.defineInRange("capacity", 8000, 1000, 1 << 24);

	public static final ModConfigSpec.IntValue CLOACA_DIGEST_TIME = BUILDER
			.comment("Ticks per digestion cycle.")
			.defineInRange("digestTime", 100, 1, 72000);

	public static final ModConfigSpec.IntValue CLOACA_DIGEST_AMOUNT = BUILDER
			.comment("Sludge (mB) digested per cycle. Each cycle rolls the biomancy_waste:gameplay/cloaca_digestion loot table once.")
			.defineInRange("digestAmount", 250, 1, 1 << 20);

	static {
		BUILDER.pop();
	}

	static final ModConfigSpec SPEC = BUILDER.build();

	private WasteConfig() {}
}
