package com.mackery6969.biomancywaste.block;

import com.mackery6969.biomancywaste.BiomancyWaste;
import com.mackery6969.biomancywaste.WasteConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

/**
 * Sludge in the world: half-digested organic waste, as corrosive as stomach acid.
 * Digests whatever stands in it and slowly rots the blocks around it.
 */
public class SludgeBlock extends LiquidBlock {
	public static final ResourceKey<DamageType> DAMAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE, BiomancyWaste.id("sludge"));
	/** Blocks next to sludge that die and disappear (plants, leaves, ...). */
	public static final TagKey<Block> DISSOLVES_IN_SLUDGE = BlockTags.create(BiomancyWaste.id("dissolves_in_sludge"));

	public SludgeBlock(FlowingFluid fluid, Properties properties) {
		super(fluid, properties);
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
		super.entityInside(state, level, pos, entity);
		if (level.isClientSide || !(entity instanceof LivingEntity living)) return;
		if (living.tickCount % 20 != 0) return;

		float damage = WasteConfig.SLUDGE_DAMAGE.get().floatValue();
		if (damage > 0) {
			DamageSource source = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE_TYPE));
			living.hurt(source, damage);
		}
		living.addEffect(new MobEffectInstance(MobEffects.HUNGER, 100, 1));
	}

	@Override
	protected boolean isRandomlyTicking(BlockState state) {
		return true;
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		super.randomTick(state, level, pos, random);
		if (!WasteConfig.SLUDGE_CORRODES.getAsBoolean()) return;

		// corrode one random neighbor per random tick
		BlockPos target = pos.relative(Direction.getRandom(random));
		BlockState targetState = level.getBlockState(target);
		BlockState corroded = corrode(targetState);
		if (corroded == null) return;

		level.setBlockAndUpdate(target, corroded);
		level.playSound(null, target, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.3f, 1.6f + random.nextFloat() * 0.3f);
		level.levelEvent(2001, target, Block.getId(targetState)); // break particles
	}

	/**
	 * @return what the block rots into, or null if sludge doesn't affect it
	 */
	private static BlockState corrode(BlockState state) {
		if (state.is(DISSOLVES_IN_SLUDGE)) return Blocks.AIR.defaultBlockState();
		if (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.PODZOL) || state.is(Blocks.MYCELIUM)
				|| state.is(Blocks.FARMLAND) || state.is(Blocks.MOSS_BLOCK) || state.is(Blocks.ROOTED_DIRT)) {
			return Blocks.DIRT.defaultBlockState();
		}
		if (state.is(Blocks.DIRT)) return Blocks.COARSE_DIRT.defaultBlockState();
		return null;
	}
}
