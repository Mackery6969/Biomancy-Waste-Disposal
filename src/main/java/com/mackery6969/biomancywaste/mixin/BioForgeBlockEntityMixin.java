package com.mackery6969.biomancywaste.mixin;

import com.mackery6969.biomancywaste.waste.WasteProducer;
import com.mackery6969.biomancywaste.waste.WasteStorage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The Bio-Forge doesn't extend Biomancy's MachineBlockEntity (players craft in its menu), so it gets its own tick hook.
 * The craft hook lives in {@link BioForgeMenuMixin}.
 */
@Pseudo
@Mixin(targets = "com.github.elenterius.biomancy.block.bioforge.BioForgeBlockEntity", remap = false)
public abstract class BioForgeBlockEntityMixin implements WasteProducer {

	@Inject(method = "serverTick(Lnet/minecraft/server/level/ServerLevel;)V", at = @At("HEAD"))
	private void biomancyWaste$tickWaste(ServerLevel level, CallbackInfo ci) {
		WasteStorage.tick((BlockEntity) (Object) this, level);
	}
}
