package com.mackery6969.biomancywaste.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mackery6969.biomancywaste.BiomancyWaste;
import com.mackery6969.biomancywaste.waste.WasteStorage;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.lang.reflect.Field;

/**
 * Bio-Forge crafting happens in its menu when the player takes the result.
 * The {@code bioforge} field's type is a Biomancy class, so it is read reflectively instead of shadowed.
 */
@Pseudo
@Mixin(targets = "com.github.elenterius.biomancy.menu.BioForgeMenu", remap = false)
public abstract class BioForgeMenuMixin {

	@Unique
	private static final ResourceLocation BIO_FORGING = ResourceLocation.fromNamespaceAndPath("biomancy", "bio_forging");

	@Unique
	private static Field biomancyWaste$bioforgeField;

	@Unique
	private @Nullable BlockEntity biomancyWaste$bioforge() {
		try {
			if (biomancyWaste$bioforgeField == null) {
				biomancyWaste$bioforgeField = getClass().getDeclaredField("bioforge");
				biomancyWaste$bioforgeField.setAccessible(true);
			}
			return (BlockEntity) biomancyWaste$bioforgeField.get(this);
		}
		catch (ReflectiveOperationException e) {
			BiomancyWaste.LOGGER.error("Could not read BioForgeMenu.bioforge, Bio-Forge waste is disabled", e);
			return null;
		}
	}

	/** Nutrients are deducted right after the ingredients are consumed: the "craft finished" hook. */
	@ModifyArg(
			method = "consumeCraftingIngredients",
			at = @At(value = "INVOKE", target = "Lcom/github/elenterius/biomancy/api/nutrients/FuelHandler;addFuelAmount(I)V")
	)
	private int biomancyWaste$onCraftCompleted(int fuelDelta) {
		BlockEntity bioforge = biomancyWaste$bioforge();
		if (bioforge != null) WasteStorage.onCraftCompleted(bioforge, null, BIO_FORGING, -fuelDelta);
		return fuelDelta;
	}

	/** In CLOG mode a full Bio-Forge refuses to craft. */
	@ModifyReturnValue(method = "canCraft", at = @At("RETURN"))
	private boolean biomancyWaste$blockWhenClogged(boolean canCraft) {
		if (!canCraft) return false;
		BlockEntity bioforge = biomancyWaste$bioforge();
		return bioforge == null || !WasteStorage.isClogged(bioforge);
	}
}
