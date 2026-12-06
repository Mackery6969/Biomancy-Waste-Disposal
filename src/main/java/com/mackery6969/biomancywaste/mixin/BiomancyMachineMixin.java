package com.mackery6969.biomancywaste.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mackery6969.biomancywaste.waste.WasteProducer;
import com.mackery6969.biomancywaste.waste.WasteStorage;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hooks Biomancy's shared machine base class (Decomposer, Digester, Bio-Lab).
 * <p>
 * Targets are given as strings so this addon compiles without Biomancy on the classpath.
 * They must match {@code com.github.elenterius.biomancy.block.base.MachineBlockEntity#serverTick(ServerLevel)}
 * in the port.
 */
@Pseudo
@Mixin(targets = "com.github.elenterius.biomancy.block.base.MachineBlockEntity", remap = false)
public abstract class BiomancyMachineMixin implements WasteProducer {

	@Unique
	private BlockEntity biomancyWaste$self() {
		return (BlockEntity) (Object) this;
	}

	/** Push sludge out / handle overflow before the machine does its own work. */
	@Inject(method = "serverTick(Lnet/minecraft/server/level/ServerLevel;)V", at = @At("HEAD"))
	private void biomancyWaste$tickWaste(ServerLevel level, CallbackInfo ci) {
		WasteStorage.tick(biomancyWaste$self(), level);
	}

	/** In CLOG mode a full machine behaves as if its output were full, so it won't start or continue a craft. */
	@ModifyExpressionValue(
			method = "serverTick(Lnet/minecraft/server/level/ServerLevel;)V",
			at = @At(value = "INVOKE", target = "Lcom/github/elenterius/biomancy/block/base/MachineBlockEntity;doesRecipeResultFitIntoOutputInv(Lnet/minecraft/world/item/crafting/RecipeHolder;Lnet/minecraft/world/item/ItemStack;)Z")
	)
	private boolean biomancyWaste$blockWhenClogged(boolean resultFits) {
		return resultFits && !WasteStorage.isClogged(biomancyWaste$self());
	}

	/** Fuel is only deducted after a successful craft, so this is the "craft finished" hook. */
	@ModifyArg(
			method = "serverTick(Lnet/minecraft/server/level/ServerLevel;)V",
			at = @At(value = "INVOKE", target = "Lcom/github/elenterius/biomancy/api/nutrients/FuelHandler;addFuelAmount(I)V")
	)
	private int biomancyWaste$onCraftCompleted(int fuelDelta, @Local RecipeHolder<?> recipe) {
		WasteStorage.onCraftCompleted(biomancyWaste$self(), recipe.id(), BuiltInRegistries.RECIPE_TYPE.getKey(recipe.value().getType()), -fuelDelta);
		return fuelDelta;
	}
}
