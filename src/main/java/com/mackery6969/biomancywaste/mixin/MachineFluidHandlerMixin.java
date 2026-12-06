package com.mackery6969.biomancywaste.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mackery6969.biomancywaste.waste.MachineFluidHandler;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Biomancy registers each machine's fluid capability as {@code (be, side) -> be.getFluidConsumer()}.
 * Wrapping that getter lets pipes drain sludge from any side while nutrients can still be piped in.
 */
@Pseudo
@Mixin(targets = {
		"com.github.elenterius.biomancy.block.decomposer.DecomposerBlockEntity",
		"com.github.elenterius.biomancy.block.digester.DigesterBlockEntity",
		"com.github.elenterius.biomancy.block.biolab.BioLabBlockEntity",
		"com.github.elenterius.biomancy.block.bioforge.BioForgeBlockEntity"
}, remap = false)
public abstract class MachineFluidHandlerMixin {

	@Unique
	private MachineFluidHandler biomancyWaste$fluidHandler;

	@ModifyReturnValue(method = "getFluidConsumer()Lnet/neoforged/neoforge/fluids/capability/IFluidHandler;", at = @At("RETURN"))
	private IFluidHandler biomancyWaste$wrapFluidHandler(IFluidHandler nutrients) {
		if (biomancyWaste$fluidHandler == null) {
			biomancyWaste$fluidHandler = new MachineFluidHandler((BlockEntity) (Object) this, nutrients);
		}
		return biomancyWaste$fluidHandler;
	}
}
